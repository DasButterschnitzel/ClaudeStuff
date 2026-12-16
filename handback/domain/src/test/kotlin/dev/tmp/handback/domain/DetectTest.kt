package dev.tmp.handback.domain

import dev.tmp.handback.domain.detect.AutoAlign
import dev.tmp.handback.domain.detect.AutoCompare
import dev.tmp.handback.domain.detect.Box
import dev.tmp.handback.domain.detect.ChangeMap
import dev.tmp.handback.domain.detect.Detection
import dev.tmp.handback.domain.detect.Gray
import dev.tmp.handback.domain.detect.Merge
import dev.tmp.handback.domain.detect.Proposals
import dev.tmp.handback.domain.detect.Tiling
import dev.tmp.handback.domain.engine.Engine
import dev.tmp.handback.domain.geometry.Alignment
import dev.tmp.handback.domain.geometry.AlignmentResult
import dev.tmp.handback.domain.geometry.Pt
import dev.tmp.handback.domain.model.PhotoRef
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Object detection pipeline on the synthetic example hall. Detector output comes from the real model, recorded
 * once (resources/detect/example-detections.json); merge, proposals, alignment and suggestions run here.
 * Ground truth by looking at the renders: the reference has 12 chairs in two rows and one folding table; the
 * after photo is taken from a different spot, shows 9 chairs in place, a stack of chairs by the wall and the table.
 */
class DetectTest {
    private val raw = Json.parseToJsonElement(javaClass.getResource("/detect/example-detections.json")!!.readText()).jsonObject["photos"]!!.jsonObject

    private fun dets(name: String) = raw[name]!!.jsonObject["raw"]!!.jsonArray.map { e ->
        val o = e.jsonObject; val b = o["box"]!!.jsonArray.map { it.jsonPrimitive.double }
        Detection(o["label"]!!.jsonPrimitive.content, o["score"]!!.jsonPrimitive.double, Box(b[0], b[1], b[2], b[3]))
    }

    private fun gray(name: String): Gray {
        val img = ImageIO.read(File("../app/src/main/assets/example/$name"))
        val px = FloatArray(img.width * img.height)
        for (y in 0 until img.height) for (x in 0 until img.width) {
            val c = img.getRGB(x, y)
            px[y * img.width + x] = (0.299f * (c shr 16 and 255) + 0.587f * (c shr 8 and 255) + 0.114f * (c and 255)) / 255f
        }
        return Gray(img.width, img.height, px).scaledTo(400)
    }

    @Test fun tilesCoverTheImageWithOverlap() {
        val t = Tiling.tiles(1600, 1200)
        assertEquals(7, t.size)
        for (x in listOf(0.01, 0.33, 0.5, 0.66, 0.99)) for (y in listOf(0.01, 0.5, 0.99)) assertTrue(t.drop(1).any { it.contains(x, y) })
    }

    @Test fun proposalsCountTheChairs() {
        val p = Proposals.of(Merge.merge(dets("hall-stage.jpg"), Tiling.tiles(1600, 1200)))
        println("stage proposals: " + p.joinToString { "${it.label}×${it.count}" })
        assertEquals("chair", p.first().label)
        // Two rows of chairs hide each other: the detector finds most, not all. The count is a proposal the user edits.
        assertTrue(p.first().count in 9..12, "chairs proposed: ${p.first().count}")
        assertTrue(p.any { it.label == "dining table" && it.count == 1 })
        val after = Proposals.of(Merge.merge(dets("hall-stage-after.jpg"), Tiling.tiles(1600, 1200)))
        println("after proposals: " + after.joinToString { "${it.label}×${it.count}" })
    }

    @Test fun alignsTheAfterPhotoWithoutLandmarks() {
        val ref = gray("hall-stage.jpg"); val after = gray("hall-stage-after.jpg")
        val t0 = System.nanoTime()
        val r = assertNotNull(AutoAlign.align(ref, after, Merge.merge(dets("hall-stage.jpg"), Tiling.tiles(1600, 1200)), Merge.merge(dets("hall-stage-after.jpg"), Tiling.tiles(1600, 1200))))
        println("align: score=%.3f overlap=%.2f scale=%.3f deg=%.2f objects=%s in %d ms".format(r.score, r.overlap, r.scale, r.degrees, r.fromObjects, (System.nanoTime() - t0) / 1_000_000))
        // The folding table is in both photos: its reference box must land on its after box.
        val refTable = Merge.merge(dets("hall-stage.jpg"), Tiling.tiles(1600, 1200)).single { it.label == "dining table" }.box
        val afterTable = Merge.merge(dets("hall-stage-after.jpg"), Tiling.tiles(1600, 1200)).filter { it.label == "dining table" }.maxBy { it.score }.box
        val mapped = AutoCompare.mapBox(refTable, r.refToAfter)
        assertTrue(mapped.iou(afterTable) > 0.5, "table maps onto table: iou=${mapped.iou(afterTable)}")
        // Ground truth from the renderer (objects.json). The camera moved, so no similarity fits every depth;
        // what matters is the floor where things stand: objects that stayed put must line up, the moved one not.
        val truth = Json.parseToJsonElement(File("../app/src/main/assets/example/objects.json").readText()).jsonObject["images"]!!.jsonArray
        fun pts(file: String) = truth.map { it.jsonObject }.single { it["file"]!!.jsonPrimitive.content == file }["objects"]!!.jsonArray
            .map { it.jsonObject }.filter { it["visible"]?.jsonPrimitive?.content == "true" }
            .associate { it["id"]!!.jsonPrimitive.content to Pt(it["x"]!!.jsonPrimitive.double, it["y"]!!.jsonPrimitive.double) }
        val oa = pts("hall-stage.jpg"); val ob = pts("hall-stage-after.jpg")
        val objErr = oa.keys.intersect(ob.keys).associateWith { k -> val q = r.refToAfter.map(oa.getValue(k)); kotlin.math.hypot(q.x - ob.getValue(k).x, q.y - ob.getValue(k).y) }
        println("object errors: " + objErr.entries.joinToString { "%s=%.4f".format(it.key, it.value) })
        assertTrue(objErr.values.count { it < 0.015 } >= 10, "objects that stayed put line up within 1.5 % of the image")
        assertTrue(objErr.getValue("chair-9") > 0.1, "the chair that was moved does not line up")
        // The derived landmarks reproduce the transform through the normal landmark alignment.
        val lm = AutoAlign.landmarks(r.refToAfter)
        assertEquals(3, lm.size)
        val fit = Alignment.fit(lm.map { Pt(it.refX, it.refY) to Pt(it.afterX, it.afterY) }, 4.0 / 3.0)
        assertTrue(fit is AlignmentResult.Fit)
        val p = Pt(0.4, 0.6)
        assertTrue(abs((fit as AlignmentResult.Fit).transform.map(p).x - r.refToAfter.map(p).x) < 0.005)
    }

    @Test fun refusesAPhotoOfSomethingElse() {
        val ref = gray("hall-stage.jpg")
        val flipped = Gray(ref.w, ref.h, FloatArray(ref.w * ref.h) { i -> ref.px[(ref.h - 1 - i / ref.w) * ref.w + (i % ref.w)] })
        assertNull(AutoAlign.align(ref, flipped))
    }

    @Test fun suggestsReturnedChairsAndHighlightsChanges() {
        val h = Harness(Engine(SeqIds(), FixedClock()))
        h.ok(h.engine.createJob("j", "Hall"))
        val room = h.ok(h.engine.addRoom(h.state, "Hall")).state.liveRooms.single().id
        h.ok(h.engine.addView(h.state, room, null, "From the stage", PhotoRef("p", 1600, 1200)))
        val view = h.state.views.keys.single()
        val proposals = Proposals.of(Merge.merge(dets("hall-stage.jpg"), Tiling.tiles(1600, 1200)))
        h.ok(h.engine.addDetected(h.state, view, proposals.map { p ->
            Engine.DetectedSpec(p.label, p.label, p.count, p.anchor.cx, p.anchor.cy, p.region.toNRect())
        }))
        var chairs = h.state.liveItems.first { it.detect == "chair" }
        // The user corrects the proposed count to the real 12 before saving.
        h.ok(h.engine.setQuantity(h.state, chairs.id, 12))
        chairs = h.state.items[chairs.id]!!

        val ref = gray("hall-stage.jpg"); val after = gray("hall-stage-after.jpg")
        val afterDets = Merge.merge(dets("hall-stage-after.jpg"), Tiling.tiles(1600, 1200))
        val r = assertNotNull(AutoAlign.align(ref, after, Merge.merge(dets("hall-stage.jpg"), Tiling.tiles(1600, 1200)), afterDets))
        val map = ChangeMap.of(ref, after, r.refToAfter)
        val refDets = Merge.merge(dets("hall-stage.jpg"), Tiling.tiles(1600, 1200))
        val report = AutoCompare.compare(h.state, view, r.refToAfter, afterDets, map, refDets)
        println("findings: " + report.findings.joinToString { "${h.state.items[it.itemId]!!.label}:${it.kind}:${it.seen}" } + "; changes=${report.changes.joinToString { "[%.2f %.2f %.2f %.2f]".format(it.l, it.t, it.r, it.b) }} unmatched=" + report.unmatched.joinToString { it.label })
        val c = report.findings.single { it.itemId == chairs.id }
        assertEquals(AutoCompare.Kind.SEEN, c.kind)
        // Truth is 9 chairs back in place; the estimate must be close and short of "all back".
        assertTrue(c.seen in 8..9, "estimated ${c.seen}")
        assertTrue(c.preselect)
        assertTrue(report.changes.isNotEmpty())

        // Accepting applies through the normal count path and keeps the invariant.
        h.ok(h.engine.setReturnedExactly(h.state, chairs.id, c.suggestedReturned))
        val after2 = h.state.items[chairs.id]!!.counts
        assertEquals(c.seen, after2.returned); assertEquals(12 - c.seen, after2.pending)
        // A second look at the same photo suggests nothing new for the chairs.
        assertTrue(AutoCompare.compare(h.state, view, r.refToAfter, afterDets, map, refDets).findings.none { it.itemId == chairs.id })
    }
}
