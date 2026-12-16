package dev.tmp.handback

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import androidx.test.core.app.ApplicationProvider
import dev.tmp.handback.data.ArchiveImporter
import dev.tmp.handback.data.PhotoStore
import dev.tmp.handback.domain.archive.ArchiveKind
import dev.tmp.handback.domain.archive.Snapshot
import dev.tmp.handback.domain.archive.SnapshotOptions
import dev.tmp.handback.domain.engine.Engine
import dev.tmp.handback.domain.engine.Outcome
import dev.tmp.handback.domain.engine.RandomIds
import dev.tmp.handback.domain.engine.SystemClock
import dev.tmp.handback.domain.export.HandoffBuilder
import dev.tmp.handback.domain.model.Closure
import dev.tmp.handback.domain.model.ItemKind
import dev.tmp.handback.domain.model.JobState
import dev.tmp.handback.domain.model.NRect
import dev.tmp.handback.domain.model.PhotoRef
import dev.tmp.handback.domain.model.PrivacyEdit
import dev.tmp.handback.domain.query.JobStatus
import dev.tmp.handback.domain.query.Queries
import dev.tmp.handback.export.ExportResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowStatFs
import java.io.File
import java.util.zip.ZipFile

/**
 * The riskiest path end to end on real Android code (Robolectric, native graphics): one room, two photos of the
 * same chairs, partial return, switching views, a simulated process restart, an exception export, privacy,
 * archive round trip and template image sharing. Writes reviewable evidence into build/reports/handback/slice.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = HandbackApp::class)
class VerticalSliceTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val out = File(System.getProperty("handback.reportOut") ?: "build/reports/handback", "slice").apply { mkdirs() }
    private val face = Color.rgb(230, 20, 140) // stands in for a face; must never reach a shared file

    @Before fun space() {
        ShadowStatFs.registerStats(ctx.filesDir, 1_000_000, 900_000, 900_000)
        ShadowStatFs.registerStats(ctx.cacheDir, 1_000_000, 900_000, 900_000)
    }

    /** A schematic hall photo: floor, back wall, a row of chairs, and a magenta "face" patch at a known spot. */
    private fun photo(name: String, w: Int, h: Int, chairsAt: Float, withFace: Boolean, gps: Boolean, orientation: Int = ExifInterface.ORIENTATION_NORMAL): File {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(222, 214, 196))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.rgb(150, 120, 90); c.drawRect(0f, h * 0.62f, w.toFloat(), h.toFloat(), p)
        p.color = Color.rgb(40, 70, 90)
        for (i in 0 until 6) {
            val x = w * (0.15f + i * 0.12f); val y = h * chairsAt
            c.drawRect(x, y, x + w * 0.07f, y + h * 0.12f, p)
        }
        if (withFace) { p.color = face; c.drawOval(w * 0.80f, h * 0.20f, w * 0.90f, h * 0.34f, p) }
        val f = File(ctx.cacheDir, "src-$name.jpg")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        val exif = ExifInterface(f)
        if (gps) { exif.setLatLong(52.52, 13.405); exif.setAttribute(ExifInterface.TAG_MAKE, "SyntheticCam") }
        exif.setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
        exif.saveAttributes()
        return f
    }

    private fun ok(r: PhotoStore.Imported): PhotoRef = (r as? PhotoStore.Imported.Ok)?.ref ?: error("import failed: $r")

    private fun run(graph: AppGraph, jobId: String, cmd: (Engine, JobState) -> Outcome) = runBlocking {
        val err = graph.repo.execute(jobId) { e, d -> cmd(e, d.state) }
        assertNull("command failed: $err", err)
    }

    private fun state(graph: AppGraph, jobId: String): JobState = graph.repo.observe(jobId).value!!.state

    @Test fun `riskiest path - two angles, partial return, restart, exception export`() = runBlocking {
        val dbName = "slice-${System.nanoTime()}.db"
        val g1 = AppGraph(ctx, dbName)
        // Two photos of the same chairs from different angles; the second is portrait and stored rotated (EXIF 6).
        val stage = ok(g1.photos.importFile(photo("stage", 1600, 1200, 0.55f, withFace = true, gps = true)))
        val door = ok(g1.photos.importFile(photo("door", 1600, 1200, 0.40f, withFace = false, gps = true, orientation = ExifInterface.ORIENTATION_ROTATE_90)))
        assertEquals("EXIF rotation is applied once at import", 1200 to 1600, door.width to door.height)
        // Location and camera details are gone from the private copy; the source file still has them (never modified).
        assertNull(ExifInterface(g1.photos.file(stage.photoId)).latLong)
        assertNull(ExifInterface(g1.photos.file(stage.photoId)).getAttribute(ExifInterface.TAG_MAKE))
        assertNotNull(ExifInterface(File(ctx.cacheDir, "src-stage.jpg")).latLong)

        var roomId = ""; var viewA = ""; var viewB = ""
        val jobId = g1.repo.createJob("Community hall") { e, s ->
            val r = e.addRoom(s, "Hall") as Outcome.Ok; roomId = r.result.state.liveRooms.first().id
            val a = e.addView(r.result.state, roomId, null, "From the stage", stage) as Outcome.Ok
            viewA = a.result.state.views.keys.first()
            val b = e.addView(a.result.state, roomId, null, "Facing the entrance", door) as Outcome.Ok
            viewB = b.result.state.views.keys.first { it != viewA }
            Outcome.Ok(b.result.copy(events = r.result.events + a.result.events + b.result.events))
        }.getOrThrow()

        run(g1, jobId) { e, s -> e.addItem(s, "Folding chairs", ItemKind.PHYSICAL, 12, roomId, null, "Two rows facing the stage",
            Engine.Pin(viewA, 0.45, 0.6, NRect(0.14, 0.54, 0.83, 0.68))) }
        val chairs = state(g1, jobId).liveItems.first().id
        run(g1, jobId) { e, s -> e.pinExisting(s, chairs, Engine.Pin(viewB, 0.5, 0.45)) }
        run(g1, jobId) { e, s -> e.addItem(s, "Signs", ItemKind.PHYSICAL, 2, roomId, null, "Entrance and stage steps", Engine.Pin(viewB, 0.2, 0.3)) }
        val signs = state(g1, jobId).liveItems.first { it.label == "Signs" }.id
        run(g1, jobId) { e, s -> e.addItem(s, "Table", ItemKind.PHYSICAL, 1, roomId, null, "Right-hand wall", Engine.Pin(viewA, 0.9, 0.7)) }
        val table = state(g1, jobId).liveItems.first { it.label == "Table" }.id
        run(g1, jobId) { e, s -> e.addItem(s, "Return the key to the host", ItemKind.TASK, 1, null, null, "") }
        run(g1, jobId) { e, s -> e.addNote(s, signs, "Host's phone number is on the fridge", private = true) }

        // The same chairs are one item seen from two angles, not two items.
        val s0 = state(g1, jobId)
        assertEquals(1, s0.liveItems.count { it.label == "Folding chairs" })
        assertEquals(setOf(viewA, viewB), s0.anchorsOf(chairs).map { it.viewId }.toSet())

        // Partial return: 9 chairs and the table back, one sign missing.
        run(g1, jobId) { e, s -> e.setReturnedExactly(s, chairs, 9) }
        run(g1, jobId) { e, s -> e.returnAll(s, table) }
        run(g1, jobId) { e, s -> e.block(s, signs, 1, "Not in the cupboard") }
        val s1 = state(g1, jobId)
        val sum1 = Queries.summary(s1)
        assertEquals(listOf(10, 1, 4), listOf(sum1.unitsReturned, sum1.unitsBlocked, sum1.unitsPending))
        assertEquals(JobStatus.STILL_OPEN, sum1.status)

        // Switching views shows the same counts: anchors on either view resolve to the same item.
        val onA = s1.anchorsOnView(viewA).map { s1.items.getValue(it.itemId) }.first { it.id == chairs }
        val onB = s1.anchorsOnView(viewB).map { s1.items.getValue(it.itemId) }.first { it.id == chairs }
        assertEquals(onA.counts, onB.counts); assertEquals(3, onB.counts.pending)

        // Simulated process death: drop every in-memory object and replay from disk with a new graph.
        g1.db.close()
        val g2 = AppGraph(ctx, dbName)
        val doc = g2.repo.load(jobId)!!
        assertEquals(s1.liveItems.map { it.counts }, doc.state.liveItems.map { it.counts })
        assertEquals(s1.anchors, doc.state.anchors)
        g2.repo.refreshList()
        assertEquals(sum1.left, g2.repo.jobs.value.first { it.id == jobId }.left)

        // Exception export: draft while incomplete, lists the missing sign with its reason, excludes private notes.
        val h = HandoffBuilder.build(doc.state)
        assertTrue(h.draft)
        assertEquals(listOf(signs), h.exceptions.map { it.itemId })
        val text = g2.exporter.text(doc.state)
        assertTrue(text, text.contains("Not in the cupboard"))
        assertFalse(text.contains("fridge"))
        val pdf = (g2.exporter.pdf(doc.state, withPhotos = true) as ExportResult.Ok).file
        assertTrue(pdf.readBytes().copyOfRange(0, 5).decodeToString() == "%PDF-")
        pdf.copyTo(File(out, "partial-draft.pdf"), overwrite = true)
        File(out, "partial-summary.txt").writeText(text)

        // Finish: remaining chairs and the task, recover the sign, close with all returned. Replaying is harmless.
        // A retried command (same event ids) is applied once.
        var sent: List<dev.tmp.handback.domain.event.Event> = emptyList()
        assertNull(g2.repo.execute(jobId) { e, d -> e.returnOne(d.state, chairs).also { sent = (it as Outcome.Ok).result.events } })
        val afterOnce = g2.repo.eventCount(jobId)
        assertNull(g2.repo.execute(jobId) { e, d -> e.run(d.state, sent) })
        assertEquals(afterOnce, g2.repo.eventCount(jobId))
        assertEquals(10, state(g2, jobId).items.getValue(chairs).counts.returned)
        run(g2, jobId) { e, s -> e.returnAll(s, chairs) }
        run(g2, jobId) { e, s -> e.returnAll(s, s.liveItems.first { it.kind == ItemKind.TASK }.id) }
        run(g2, jobId) { e, s -> e.recover(s, signs, 1) }
        run(g2, jobId) { e, s -> e.returnAll(s, signs) }
        val s2 = state(g2, jobId)
        assertEquals(JobStatus.READY_ALL_RETURNED, Queries.summary(s2).status)
        run(g2, jobId) { e, s -> e.closeAllReturned(s) }
        assertEquals(Closure.CLOSED_ALL_RETURNED, state(g2, jobId).closure)
        val done = (g2.exporter.pdf(state(g2, jobId), withPhotos = true) as ExportResult.Ok).file
        done.copyTo(File(out, "closed-final.pdf"), overwrite = true)
        g2.db.close()
    }

    @Test fun `privacy - opaque patch and stripped metadata survive every export path`() = runBlocking {
        val g = AppGraph(ctx, "privacy-${System.nanoTime()}.db")
        val ref = ok(g.photos.importFile(photo("privacy", 1600, 1200, 0.55f, withFace = true, gps = true)))
        var viewId = ""
        val jobId = g.repo.createJob("Privacy") { e, s ->
            val r = e.addRoom(s, "Hall") as Outcome.Ok
            val a = e.addView(r.result.state, r.result.state.liveRooms.first().id, null, "From the stage", ref) as Outcome.Ok
            viewId = a.result.state.views.keys.first()
            Outcome.Ok(a.result.copy(events = r.result.events + a.result.events))
        }.getOrThrow()
        run(g, jobId) { e, s -> e.addItem(s, "Chairs", ItemKind.PHYSICAL, 6, s.liveRooms.first().id, null, "", Engine.Pin(viewId, 0.5, 0.6)) }
        run(g, jobId) { e, s -> e.addNote(s, s.liveItems.first().id, "Door code 4711", private = true) }
        // Black out the face (it sits at x 0.80..0.90, y 0.20..0.34) with a margin.
        run(g, jobId) { e, s -> e.setPrivacy(s, ref.photoId, PrivacyEdit(masks = listOf(NRect(0.77, 0.16, 0.93, 0.38)))) }
        val s = state(g, jobId)

        fun faceyPixels(b: Bitmap): Int {
            var n = 0
            val px = IntArray(b.width * b.height); b.getPixels(px, 0, b.width, 0, 0, b.width, b.height)
            for (c in px) if (Color.red(c) > 170 && Color.green(c) < 90 && Color.blue(c) > 90 && Color.blue(c) < 200) n++
            return n
        }
        // Control: the private copy still shows the face (originals are not modified).
        assertTrue(faceyPixels(BitmapFactory.decodeFile(g.photos.file(ref.photoId).path)) > 500)

        // Shareable archive: photo flattened with the patch, no metadata, no private note.
        val share = (g.exporter.archive(g.repo.observe(jobId).value!!, ArchiveKind.SHAREABLE) as ExportResult.Ok).file
        ZipFile(share).use { z ->
            val photos = z.entries().toList().filter { it.name.endsWith(".jpg") }
            assertEquals(1, photos.size)
            val bytes = z.getInputStream(photos.first()).readBytes()
            assertEquals(0, faceyPixels(BitmapFactory.decodeByteArray(bytes, 0, bytes.size)))
            val tmp = File(ctx.cacheDir, "shared-photo.jpg").apply { writeBytes(bytes) }
            assertNull(ExifInterface(tmp).latLong); assertNull(ExifInterface(tmp).getAttribute(ExifInterface.TAG_MAKE))
            val all = z.entries().toList().joinToString("\n") { e -> if (e.name.endsWith(".jpg")) "" else z.getInputStream(e).readBytes().decodeToString() }
            assertFalse(all.contains("4711"))
            tmp.copyTo(File(out, "shared-photo-masked.jpg"), overwrite = true)
        }
        // PDF thumbnails come from the same safe copy. Extract embedded images with poppler when available.
        val pdf = (g.exporter.pdf(s, withPhotos = true) as ExportResult.Ok).file
        pdf.copyTo(File(out, "privacy.pdf"), overwrite = true)
        val pdfimages = File("/usr/bin/pdfimages")
        if (pdfimages.canExecute()) {
            val dir = File(out, "pdf-images").apply { deleteRecursively(); mkdirs() }
            val p = ProcessBuilder(pdfimages.path, "-png", pdf.path, File(dir, "img").path).redirectErrorStream(true).start()
            assertEquals(0, p.waitFor())
            val imgs = dir.listFiles()!!.filter { it.name.endsWith(".png") }
            assertTrue(imgs.isNotEmpty())
            imgs.forEach { assertEquals("face pixels in ${it.name}", 0, faceyPixels(BitmapFactory.decodeFile(it.path))) }
        }
        // Text summary never carries private notes.
        assertFalse(g.exporter.text(s).contains("4711"))

        // Round trip of the shareable file: a new job, never an overwrite, without the private note.
        val staged = g.importer.stage(Uri.fromFile(share))
        assertTrue("staging: $staged", staged is ArchiveImporter.StageResult.Ok)
        val newId = g.importer.commit((staged as ArchiveImporter.StageResult.Ok).staged.id)!!
        assertNotEquals(jobId, newId)
        val imported = g.repo.load(newId)!!.state
        assertEquals(s.liveItems.map { it.counts }, imported.liveItems.map { it.counts })
        assertTrue(imported.liveItems.all { it.notes.none { n -> n.private } })
        assertEquals(state(g, jobId).title, g.repo.load(jobId)!!.state.title) // original untouched
        g.db.close()
    }

    @Test fun `template keeps shared images alive until its last user is deleted`() = runBlocking {
        val g = AppGraph(ctx, "template-${System.nanoTime()}.db")
        val ref = ok(g.photos.importFile(photo("tpl", 1200, 900, 0.5f, withFace = false, gps = false)))
        val jobId = g.repo.createJob("Venue") { e, s ->
            val r = e.addRoom(s, "Hall") as Outcome.Ok
            val a = e.addView(r.result.state, r.result.state.liveRooms.first().id, null, "From the stage", ref) as Outcome.Ok
            Outcome.Ok(a.result.copy(events = r.result.events + a.result.events))
        }.getOrThrow()
        run(g, jobId) { e, s -> e.addItem(s, "Chairs", ItemKind.PHYSICAL, 6, s.liveRooms.first().id, null, "", Engine.Pin(s.views.keys.first(), 0.5, 0.5)) }
        run(g, jobId) { e, s -> e.returnAll(s, s.liveItems.first().id) }
        val events = Snapshot.build(state(g, jobId), SnapshotOptions.template("Venue", reuseImages = true), RandomIds, SystemClock)
        val templateId = g.repo.createFromEvents(events)
        val tpl = g.repo.load(templateId)!!.state
        assertEquals(0, tpl.liveItems.first().counts.returned)

        g.repo.delete(jobId)
        g.photos.collectGarbage(graceMs = 0)
        assertTrue("template still uses the photo", g.photos.file(ref.photoId).exists())

        g.repo.delete(templateId)
        g.photos.collectGarbage(graceMs = 0)
        assertFalse("no job uses it any more", g.photos.file(ref.photoId).exists())
        g.db.close()
    }

    @Test fun `damaged, empty and oversized inputs fail cleanly without leftovers`() = runBlocking {
        val g = AppGraph(ctx, "bad-${System.nanoTime()}.db")
        val damaged = File(ctx.cacheDir, "damaged.jpg").apply { writeBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte()) + ByteArray(200) { 7 }) }
        assertTrue(g.photos.importFile(damaged) is PhotoStore.Imported.Failed)
        val text = File(ctx.cacheDir, "notes.txt").apply { writeText("not an image") }
        assertEquals(PhotoStore.Failure.NOT_AN_IMAGE, (g.photos.importFile(text) as PhotoStore.Imported.Failed).why)
        // Revoked or missing grant: the URI can no longer be opened.
        val gone = g.photos.importUri(Uri.parse("content://dev.tmp.handback.missing/photo/1"))
        assertEquals(PhotoStore.Failure.ACCESS_LOST, (gone as PhotoStore.Imported.Failed).why)
        // Low space: refuse before copying anything.
        ShadowStatFs.registerStats(ctx.filesDir, 1_000_000, 1, 1)
        val low = g.photos.importUri(Uri.fromFile(text))
        assertEquals(PhotoStore.Failure.NO_SPACE, (low as PhotoStore.Imported.Failed).why)
        // Corrupt archive.
        val junk = File(ctx.cacheDir, "junk.handback").apply { writeBytes(ByteArray(4096) { (it * 31).toByte() }) }
        assertTrue(g.importer.stage(Uri.fromFile(junk)) is ArchiveImporter.StageResult.Failed)
        assertTrue(File(ctx.cacheDir, "tmp").listFiles().orEmpty().none { it.name.endsWith(".part") })
        g.db.close()
    }
}
