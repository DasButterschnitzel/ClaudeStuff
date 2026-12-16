package dev.tmp.handback.domain

import dev.tmp.handback.domain.archive.ArchiveError
import dev.tmp.handback.domain.archive.ArchiveException
import dev.tmp.handback.domain.archive.ArchiveFormat
import dev.tmp.handback.domain.archive.ArchiveKind
import dev.tmp.handback.domain.archive.ArchiveLimits
import dev.tmp.handback.domain.archive.Snapshot
import dev.tmp.handback.domain.archive.SnapshotOptions
import dev.tmp.handback.domain.engine.Reducer
import dev.tmp.handback.domain.event.EventJson
import dev.tmp.handback.domain.model.JobKind
import dev.tmp.handback.domain.model.PhotoRef
import dev.tmp.handback.domain.query.Queries
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ArchiveTest {
    private val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte()) + ByteArray(200) { it.toByte() }
    private fun staging(): File = Files.createTempDirectory("hb-stage").toFile()

    /** Job H with photos that have UUID ids, as the app stores them. */
    private fun jobWithPhotos(): Pair<JobH, Map<String, ByteArray>> {
        val j = JobH()
        val h = j.h
        val p1 = "11111111-1111-4111-8111-111111111111"; val p2 = "22222222-2222-4222-8222-222222222222"
        h.ok(h.engine.replaceView(h.state, j.stage, PhotoRef(p1, 4000, 3000)))
        h.ok(h.engine.replaceView(h.state, j.entrance, PhotoRef(p2, 3000, 4000)))
        h.ok(h.engine.returnAll(h.state, j.table))
        h.ok(h.engine.block(h.state, j.signs, 1, "Missing"))
        h.ok(h.engine.addNote(h.state, j.chairs, "Ask Sam about the stack", private = true))
        h.ok(h.engine.addNote(h.state, j.chairs, "Stack in fives", private = false))
        return j to mapOf(p1 to jpeg, p2 to jpeg, "p-stage" to jpeg, "p-entrance" to jpeg)
    }

    @Test
    fun `round trip produces a new snapshot without private notes or history`() {
        val (j, photos) = jobWithPhotos()
        // Drop the pre-UUID revision-1 photos by building on a job whose only photos are UUIDs.
        val h = Harness(); h.ok(h.engine.createJob("x", "Hall"))
        val room = h.ok(h.engine.addRoom(h.state, "Hall")).state.liveRooms.single().id
        val pid = "33333333-3333-4333-8333-333333333333"
        h.ok(h.engine.addView(h.state, room, null, "From the stage", PhotoRef(pid, 400, 300)))
        val view = h.state.views.keys.single()
        h.ok(h.engine.addItem(h.state, "Chairs", dev.tmp.handback.domain.model.ItemKind.PHYSICAL, 12, room, null, "Window", dev.tmp.handback.domain.engine.Engine.Pin(view, 0.2, 0.3)))
        val chairs = h.state.liveItems.single().id
        h.ok(h.engine.setReturnedExactly(h.state, chairs, 9))
        h.ok(h.engine.addNote(h.state, chairs, "private: host phone number", private = true))
        h.ok(h.engine.addNote(h.state, chairs, "Stack in fives", private = false))
        val events = Snapshot.build(h.state, SnapshotOptions.shareable("Hall (snapshot)"), SeqIds(5000), FixedClock())
        val bytes = ByteArrayOutputStream().also { ArchiveFormat.write(it, ArchiveKind.SHAREABLE, "Hall (snapshot)", "1.0.0", 1L, events, listOf(ArchiveFormat.PhotoSource(pid, "jpg", jpeg))) }.toByteArray()
        val v = ArchiveFormat.read(bytes.inputStream(), staging())
        assertEquals(9, v.state.items.getValue(chairs).counts.returned)
        assertEquals(listOf("Stack in fives"), v.state.items.getValue(chairs).notes.map { it.text })
        assertFalse(String(bytes, Charsets.ISO_8859_1).contains("host phone"))
        assertEquals(setOf(pid), v.photos.keys)
        // Independent of the original: original state untouched, new event ids.
        assertTrue(v.events.none { it.id in h.state.appliedEventIds })
        assertEquals(1, v.manifest.createdAt); assertEquals(ArchiveKind.SHAREABLE, v.manifest.kind)
        assertEquals(j.h.state.title, "Job H") // unrelated job untouched
        assertTrue(photos.isNotEmpty())
    }

    private fun zip(vararg entries: Pair<String, ByteArray>): ByteArray = ByteArrayOutputStream().also { bos ->
        ZipOutputStream(bos).use { z -> for ((n, b) in entries) { z.putNextEntry(ZipEntry(n)); z.write(b); z.closeEntry() } }
    }.toByteArray()

    private fun expect(err: ArchiveError, bytes: ByteArray, limits: ArchiveLimits = ArchiveLimits()) {
        val e = assertFailsWith<ArchiveException> { ArchiveFormat.read(bytes.inputStream(), staging(), limits) }
        assertEquals(err, e.error, e.message)
    }

    @Test
    fun `hostile and damaged archives are rejected before import`() {
        val ok = "{}".toByteArray()
        expect(ArchiveError.BAD_PATH, zip("../evil.json" to ok))
        expect(ArchiveError.BAD_PATH, zip("/etc/passwd" to ok))
        expect(ArchiveError.BAD_PATH, zip("photos\\x.jpg" to ok))
        expect(ArchiveError.UNEXPECTED_ENTRY, zip("photos/notauuid.jpg" to jpeg))
        expect(ArchiveError.UNEXPECTED_ENTRY, zip("payload.sh" to ok))
        // ZipOutputStream refuses duplicates, so write a distinct name and patch it to collide (same length).
        val dup = zip("manifest.json" to ok, "manifesX.json" to ok).let { b ->
            String(b, Charsets.ISO_8859_1).replace("manifesX.json", "manifest.json").toByteArray(Charsets.ISO_8859_1)
        }
        expect(ArchiveError.DUPLICATE_NAME, dup)
        expect(ArchiveError.BAD_SIGNATURE, zip("photos/33333333-3333-4333-8333-333333333333.jpg" to "GIF89a....".toByteArray()))
        expect(ArchiveError.MISSING_MANIFEST, zip("events.json" to "[]".toByteArray()))
        expect(ArchiveError.BAD_MANIFEST, zip("manifest.json" to "not json".toByteArray(), "events.json" to "[]".toByteArray()))
        // Garbage after a zip signature yields no readable entries: rejected as having no manifest.
        expect(ArchiveError.MISSING_MANIFEST, "PK\u0003\u0004garbage-truncated".toByteArray())
        // A real archive cut off in the middle of a compressed photo is corrupt.
        val big = ByteArray(400_000) { (it * 31 % 251).toByte() }
        val full = zip("manifest.json" to ok, "photos/33333333-3333-4333-8333-333333333333.jpg" to (jpeg + big))
        expect(ArchiveError.CORRUPT, full.copyOfRange(0, full.size / 2))
        // Expansion bomb: tiny compressed, huge uncompressed.
        expect(ArchiveError.TOO_LARGE, zip("photos/33333333-3333-4333-8333-333333333333.jpg" to (jpeg + ByteArray(3_000_000))), ArchiveLimits(maxEntryBytes = 1_000_000))
        expect(ArchiveError.TOO_LARGE, zip("events.json" to ByteArray(100_000) { ' '.code.toByte() }), ArchiveLimits(maxJsonBytes = 10_000))
        expect(ArchiveError.TOO_MANY_ENTRIES, zip(*(0 until 5).map { "photos/3333333$it-3333-4333-8333-333333333333.jpg" to jpeg }.toTypedArray()), ArchiveLimits(maxEntries = 3))
    }

    @Test
    fun `manifest, checksums, schema version and event validity are enforced`() {
        val h = Harness(); h.ok(h.engine.createJob("x", "Hall"))
        val events = Snapshot.build(h.state, SnapshotOptions.privateBackup("Hall"), SeqIds(9000), FixedClock())
        val good = ByteArrayOutputStream().also { ArchiveFormat.write(it, ArchiveKind.PRIVATE_BACKUP, "Hall", "1.0.0", 1L, events, emptyList()) }.toByteArray()
        ArchiveFormat.read(good.inputStream(), staging())
        val manifest = "{\"format\":\"handback-job\",\"schemaVersion\":99,\"kind\":\"SHAREABLE\",\"createdAt\":1,\"appVersion\":\"x\",\"title\":\"t\",\"eventCount\":0,\"photos\":[]}"
        expect(ArchiveError.UNSUPPORTED_VERSION, zip("manifest.json" to manifest.toByteArray(), "events.json" to "[]".toByteArray()))
        val m1 = manifest.replace("99", "1")
        // Event that violates domain rules (count before job creation).
        val bad = "[{\"t\":\"count\",\"id\":\"e1\",\"at\":1,\"entries\":[{\"itemId\":\"i\",\"op\":\"RETURN\",\"qty\":5}]}]"
        expect(ArchiveError.BAD_EVENTS, zip("manifest.json" to m1.replace("\"eventCount\":0", "\"eventCount\":1").toByteArray(), "events.json" to bad.toByteArray()))
        // Photo present but not listed / checksum wrong.
        val pid = "44444444-4444-4444-8444-444444444444"
        expect(ArchiveError.UNREFERENCED_PHOTO, zip("manifest.json" to m1.toByteArray(), "events.json" to "[]".toByteArray(), "photos/$pid.jpg" to jpeg))
        val m2 = m1.replace("\"photos\":[]", "\"photos\":[{\"id\":\"$pid\",\"file\":\"photos/$pid.jpg\",\"sha256\":\"00\",\"bytes\":${jpeg.size}}]")
        expect(ArchiveError.CHECKSUM_MISMATCH, zip("manifest.json" to m2.toByteArray(), "events.json" to "[]".toByteArray(), "photos/$pid.jpg" to jpeg))
        expect(ArchiveError.MISSING_PHOTO, zip("manifest.json" to m2.toByteArray(), "events.json" to "[]".toByteArray()))
    }

    @Test
    fun `template resets counts and drops private, temporary and after-event data`() {
        val j = JobH(); val h = j.h; val e = h.engine
        h.ok(e.returnAll(h.state, j.chairs)); h.ok(e.block(h.state, j.signs, 1, "Lost"))
        h.ok(e.addNote(h.state, j.chairs, "Ask Dana (host) for the key", private = true))
        h.ok(e.addNote(h.state, j.chairs, "Stack in fives", private = false))
        h.ok(e.edit(h.state, j.table, dev.tmp.handback.domain.event.ItemField.SOURCE_NOTE, "Moved backstage"))
        h.ok(e.setHostReview(h.state, j.signs, true))
        h.ok(e.addAfterPhoto(h.state, j.stage, PhotoRef("after-1", 4000, 3000)))
        h.ok(e.createBundle(h.state, "Cupboard run", listOf(j.signs, j.table)))
        val clock = FixedClock(2_000_000_000_000L)
        for (reuse in listOf(true, false)) {
            val tpl = Snapshot.build(h.state, SnapshotOptions.template("Community hall", reuse), SeqIds(), clock)
            val s = Reducer.replay("tpl", tpl)
            assertEquals(JobKind.TEMPLATE, s.kind); assertEquals("Community hall", s.title)
            val sum = Queries.summary(s)
            assertEquals(15, sum.unitsRequired); assertEquals(0, sum.unitsReturned); assertEquals(0, sum.unitsBlocked)
            assertTrue(s.liveItems.all { it.notes.isEmpty() && it.sourceNote.isEmpty() && !it.hostReview && it.blockReasons.isEmpty() })
            assertTrue(s.afterPhotos.isEmpty()); assertTrue(s.bundles.isEmpty())
            assertTrue(tpl.all { it.at >= 2_000_000_000_000L }, "old timestamps leaked")
            val json = tpl.joinToString { EventJson.encode(it) }
            assertFalse(json.contains("Dana")); assertFalse(json.contains("Lost")); assertFalse(json.contains("backstage")); assertFalse(json.contains("Job H"))
            if (reuse) assertEquals(2, s.views.size) else { assertTrue(s.views.isEmpty()); assertTrue(s.anchors.isEmpty()) }
            // New job from the template.
            val job = Reducer.replay("job2", Snapshot.build(s, SnapshotOptions.jobFromTemplate("Spring fair", "Community hall", reuse), SeqIds(500), clock))
            assertEquals(JobKind.JOB, job.kind); assertEquals(15, Queries.summary(job).unitsPending)
        }
    }
}
