package dev.tmp.handback.domain

import dev.tmp.handback.domain.geometry.Affine
import dev.tmp.handback.domain.geometry.Alignment
import dev.tmp.handback.domain.geometry.AlignmentQuality
import dev.tmp.handback.domain.geometry.AlignmentResult
import dev.tmp.handback.domain.geometry.ExifOrientation
import dev.tmp.handback.domain.geometry.PinLayout
import dev.tmp.handback.domain.geometry.Pt
import dev.tmp.handback.domain.geometry.PxRect
import dev.tmp.handback.domain.geometry.Viewport
import dev.tmp.handback.domain.model.PhotoRef
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GeometryTest {
    private fun near(a: Double, b: Double, eps: Double = 1e-9) = assertTrue(abs(a - b) < eps, "$a != $b")

    @Test
    fun `brief fixture - 4000x3000 in 1000x1000 and 1600x900`() {
        val v1 = Viewport(4000, 3000, 1000.0, 1000.0)
        // Occupies y = 125 .. 875.
        near(v1.normalizedToScreen(Pt(0.0, 0.0)).y, 125.0)
        near(v1.normalizedToScreen(Pt(1.0, 1.0)).y, 875.0)
        val tap = v1.screenToNormalized(Pt(250.0, 500.0))
        assertNotNull(tap); near(tap.x, 0.25); near(tap.y, 0.5)
        val v2 = Viewport(4000, 3000, 1600.0, 900.0)
        val p = v2.normalizedToScreen(tap)
        near(p.x, 500.0); near(p.y, 450.0)
        // Letterbox tap is rejected.
        assertNull(v1.screenToNormalized(Pt(250.0, 50.0)))
    }

    @Test
    fun `portrait image, zoom and pan stay exact inverses`() {
        val rnd = Random(7)
        repeat(500) {
            val v = Viewport(3000, 4000, 300.0 + rnd.nextDouble() * 1800, 300.0 + rnd.nextDouble() * 1800,
                zoom = 1 + rnd.nextDouble() * 5, panX = rnd.nextDouble(-400.0, 400.0), panY = rnd.nextDouble(-400.0, 400.0))
            val n = Pt(rnd.nextDouble(), rnd.nextDouble())
            val back = v.screenToNormalized(v.normalizedToScreen(n))
            assertNotNull(back); near(back.x, n.x, 1e-9); near(back.y, n.y, 1e-9)
        }
    }

    @Test
    fun `tablet rotation keeps the anchor on the same object`() {
        val anchor = Pt(0.62, 0.31)
        val portrait = Viewport(4000, 3000, 1200.0, 1920.0, zoom = 2.0, panX = 100.0)
        val landscape = Viewport(4000, 3000, 1920.0, 1200.0, zoom = 2.0, panX = 100.0)
        val sp = portrait.normalizedToScreen(anchor); val sl = landscape.normalizedToScreen(anchor)
        near(portrait.screenToNormalized(sp)!!.x, anchor.x); near(landscape.screenToNormalized(sl)!!.y, anchor.y)
    }

    @Test
    fun `crop shows a sub-rectangle and rejects taps outside it`() {
        val crop = PxRect(1000.0, 500.0, 3000.0, 2000.0)
        val v = Viewport(4000, 3000, 1000.0, 1000.0, crop = crop)
        // The crop's top-left maps to the letterboxed origin: 2000x1500 into 1000x1000 → scale 0.5, y offset 125.
        val tl = v.normalizedToScreen(Pt(0.25, 500.0 / 3000))
        near(tl.x, 0.0); near(tl.y, 125.0)
        // Screen centre is the crop centre: (2000, 1250) px → (0.5, 1250/3000).
        val inside = v.screenToNormalized(Pt(500.0, 500.0))!!
        near(inside.x, 0.5); near(inside.y, 1250.0 / 3000)
        assertNull(v.screenToNormalized(Pt(500.0, 100.0)))
    }

    @Test
    fun `singular states ignore input`() {
        assertNull(Viewport(4000, 3000, 0.0, 0.0).screenToNormalized(Pt(0.0, 0.0)))
        assertNull(Affine(1.0, 2.0, 2.0, 4.0, 0.0, 0.0).invert())
        assertNull(Viewport(4000, 3000, 1000.0, 1000.0, zoom = 0.0).screenToNormalized(Pt(500.0, 500.0)))
    }

    @Test
    fun `all eight EXIF orientations including mirrors map corners correctly`() {
        val w = 400; val h = 300
        // Expected upright position of the raw top-left pixel corner for each orientation.
        val expectTopLeft = mapOf(1 to Pt(0.0, 0.0), 2 to Pt(400.0, 0.0), 3 to Pt(400.0, 300.0), 4 to Pt(0.0, 300.0),
            5 to Pt(0.0, 0.0), 6 to Pt(300.0, 0.0), 7 to Pt(300.0, 400.0), 8 to Pt(0.0, 400.0))
        for (o in 1..8) {
            val m = ExifOrientation.rawToUpright(o, w, h)
            val (uw, uh) = ExifOrientation.uprightSize(o, w, h)
            val tl = m.map(Pt(0.0, 0.0)); val e = expectTopLeft.getValue(o)
            near(tl.x, e.x); near(tl.y, e.y)
            // Every raw corner lands on an upright corner, and the map is a bijection on the image box.
            for (c in listOf(Pt(0.0, 0.0), Pt(w.toDouble(), 0.0), Pt(0.0, h.toDouble()), Pt(w.toDouble(), h.toDouble()))) {
                val u = m.map(c)
                assertTrue((u.x == 0.0 || u.x == uw.toDouble()) && (u.y == 0.0 || u.y == uh.toDouble()), "o=$o corner $c → $u")
            }
            assertEquals(ExifOrientation.isMirrored(o), m.det < 0, "mirror flag o=$o")
            assertNotNull(m.invert())
        }
        assertEquals(setOf(2, 4, 5, 7), (1..8).filter { ExifOrientation.rawToUpright(it, w, h).det < 0 }.toSet())
    }

    @Test
    fun `replaced reference flags old anchors for remapping instead of moving them`() {
        val j = JobH(); val h = j.h
        val before = h.state.anchorsOf(j.chairs).first { it.viewId == j.stage }
        h.ok(h.engine.replaceView(h.state, j.stage, PhotoRef("p-stage-2", 4032, 3024)))
        val after = h.state.anchors.getValue(before.id)
        assertTrue(after.needsRemap); assertEquals(before.x, after.x); assertEquals(before.y, after.y); assertEquals(1, after.revision)
        assertEquals(2, h.state.views.getValue(j.stage).current.revision)
        // Human remap clears the flag.
        h.ok(h.engine.moveAnchor(h.state, before.id, 0.27, 0.52))
        h.state.anchors.getValue(before.id).let { assertEquals(2, it.revision); assertTrue(!it.needsRemap) }
        // Undo the remap restores the flag exactly.
        h.ok(h.engine.undo(h.state, h.events))
        assertTrue(h.state.anchors.getValue(before.id).needsRemap)
    }

    @Test
    fun `job imported on a different screen keeps normalized anchors`() {
        val j = JobH()
        val a = j.h.state.anchorsOf(j.chairs).first { it.viewId == j.stage }
        val phone = Viewport(4000, 3000, 1080.0, 1700.0)
        val tablet = Viewport(4000, 3000, 2560.0, 1500.0, zoom = 1.5)
        val pn = phone.screenToNormalized(phone.normalizedToScreen(Pt(a.x, a.y)))!!
        val tn = tablet.screenToNormalized(tablet.normalizedToScreen(Pt(a.x, a.y)))!!
        near(pn.x, tn.x); near(pn.y, tn.y)
    }

    @Test
    fun `alignment recovers translation rotation and uniform scale`() {
        val truth = Affine.similarity(1.12, Math.toRadians(4.0), 0.03, -0.02)
        val ref = listOf(Pt(0.1, 0.1), Pt(0.9, 0.15), Pt(0.5, 0.8), Pt(0.2, 0.7))
        val pairs = ref.map { val inv = truth.invert()!!; inv.map(it) to it }
        val fit = assertIs<AlignmentResult.Fit>(Alignment.fit(pairs))
        near(fit.scale, 1.12, 1e-9); near(fit.rotationDeg, 4.0, 1e-9)
        assertEquals(AlignmentQuality.GOOD, fit.quality); assertEquals(2, fit.checkPoints)
    }

    @Test
    fun `alignment rejects coincident, mirrored and unstable fits and reports poor matches`() {
        assertEquals(AlignmentResult.Reason.TOO_FEW_PAIRS, (Alignment.fit(listOf(Pt(0.1, 0.1) to Pt(0.1, 0.1))) as AlignmentResult.Rejected).reason)
        assertEquals(AlignmentResult.Reason.COINCIDENT, (Alignment.fit(listOf(Pt(0.5, 0.5) to Pt(0.2, 0.2), Pt(0.52, 0.51) to Pt(0.8, 0.8))) as AlignmentResult.Rejected).reason)
        val mirrored = listOf(Pt(0.1, 0.2), Pt(0.8, 0.3), Pt(0.4, 0.9), Pt(0.7, 0.75)).map { Pt(1 - it.x, it.y) to it }
        assertEquals(AlignmentResult.Reason.MIRRORED, (Alignment.fit(mirrored) as AlignmentResult.Rejected).reason)
        val huge = listOf(Pt(0.45, 0.45) to Pt(0.0, 0.0), Pt(0.6, 0.45) to Pt(1.0, 0.0), Pt(0.45, 0.6) to Pt(0.0, 1.0))
        assertEquals(AlignmentResult.Reason.UNSTABLE, (Alignment.fit(huge) as AlignmentResult.Rejected).reason)
        // A perspective-like distortion cannot be explained by a similarity: flagged so the UI offers side-by-side.
        val persp = listOf(Pt(0.1, 0.1) to Pt(0.3, 0.1), Pt(0.9, 0.1) to Pt(0.7, 0.1), Pt(0.9, 0.9) to Pt(0.95, 0.9), Pt(0.1, 0.9) to Pt(0.05, 0.9))
        val f = assertIs<AlignmentResult.Fit>(Alignment.fit(persp))
        assertEquals(AlignmentQuality.POOR, f.quality)
    }

    @Test
    fun `crowded pins get offsets with leader lines and never overlap`() {
        val pts = List(8) { Pt(500.0 + it, 500.0) }
        val placed = PinLayout.layout(pts, 24.0, PxRect(0.0, 0.0, 1000.0, 1000.0))
        assertEquals(pts, placed.map { it.anchor })
        assertTrue(placed.drop(1).all { it.leader })
        for (i in placed.indices) for (k in i + 1 until placed.size) {
            assertTrue(hypot(placed[i].marker.x - placed[k].marker.x, placed[i].marker.y - placed[k].marker.y) >= 48.0)
        }
    }
}
