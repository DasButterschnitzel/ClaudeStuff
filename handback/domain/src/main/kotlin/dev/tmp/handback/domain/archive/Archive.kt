package dev.tmp.handback.domain.archive

import dev.tmp.handback.domain.engine.DomainException
import dev.tmp.handback.domain.engine.Reducer
import dev.tmp.handback.domain.event.Event
import dev.tmp.handback.domain.event.EventJson
import dev.tmp.handback.domain.model.JobState
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.text.Normalizer
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Serializable
enum class ArchiveKind { SHAREABLE, PRIVATE_BACKUP }

@Serializable
data class ArchivePhoto(val id: String, val file: String, val sha256: String, val bytes: Long)

@Serializable
data class ArchiveManifest(
    val format: String = FORMAT,
    val schemaVersion: Int = SCHEMA_VERSION,
    val kind: ArchiveKind,
    val createdAt: Long,
    val appVersion: String,
    val title: String,
    val eventCount: Int,
    val photos: List<ArchivePhoto>,
    /** Human-readable reminder stored in the file itself. */
    val notice: String = "Snapshot. Changes made on two phones do not sync.",
) {
    companion object {
        const val FORMAT = "handback-job"
        const val SCHEMA_VERSION = 1
    }
}

data class ArchiveLimits(
    val maxArchiveBytes: Long = 512L * 1024 * 1024,
    val maxEntries: Int = 2_000,
    val maxEntryBytes: Long = 48L * 1024 * 1024,
    val maxJsonBytes: Long = 8L * 1024 * 1024,
    val maxTotalBytes: Long = 1024L * 1024 * 1024,
    val maxEvents: Int = 200_000,
)

enum class ArchiveError {
    TOO_LARGE, TOO_MANY_ENTRIES, BAD_PATH, DUPLICATE_NAME, UNEXPECTED_ENTRY, BAD_SIGNATURE,
    MISSING_MANIFEST, MISSING_EVENTS, BAD_MANIFEST, UNSUPPORTED_VERSION, BAD_EVENTS, CHECKSUM_MISMATCH,
    MISSING_PHOTO, UNREFERENCED_PHOTO, CORRUPT, OUT_OF_SPACE,
}

class ArchiveException(val error: ArchiveError, message: String = error.name) : Exception(message)

data class ValidatedArchive(
    val manifest: ArchiveManifest,
    val events: List<Event>,
    /** Validated photo files in the caller's staging directory, by photo id. */
    val photos: Map<String, File>,
    val state: JobState,
)

object ArchiveFormat {

    private val json = Json { ignoreUnknownKeys = false; encodeDefaults = true }
    private val eventsSerializer = ListSerializer(Event.serializer())
    private val photoName = Regex("^photos/([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})\\.(jpg|png)$")
    /** Fixed entry time so archives don't leak edit times beyond the explicit manifest field. */
    private const val ENTRY_TIME = 315532800000L // 1980-01-01T00:00:00Z

    fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    data class PhotoSource(val id: String, val ext: String, val bytes: ByteArray)

    fun write(out: OutputStream, kind: ArchiveKind, title: String, appVersion: String, createdAt: Long, events: List<Event>, photos: List<PhotoSource>) {
        val sorted = photos.sortedBy { it.id }
        val manifest = ArchiveManifest(
            kind = kind, createdAt = createdAt, appVersion = appVersion, title = title, eventCount = events.size,
            photos = sorted.map { ArchivePhoto(it.id, "photos/${it.id}.${it.ext}", sha256(it.bytes), it.bytes.size.toLong()) },
        )
        // The caller owns [out] (it may still need to sync it), so the zip is finished, not closed.
        val zip = ZipOutputStream(out)
        fun put(name: String, data: ByteArray) {
            val e = ZipEntry(name); e.time = ENTRY_TIME
            zip.putNextEntry(e); zip.write(data); zip.closeEntry()
        }
        put("manifest.json", json.encodeToString(ArchiveManifest.serializer(), manifest).toByteArray())
        put("events.json", EventJson.json.encodeToString(eventsSerializer, events).toByteArray())
        for (p in sorted) put("photos/${p.id}.${p.ext}", p.bytes)
        zip.finish()
        zip.flush()
    }

    /** Validates entry names before anything is written. Rejects traversal, absolute and odd paths. */
    fun checkName(raw: String): String {
        val n = Normalizer.normalize(raw, Normalizer.Form.NFC)
        if (n.isEmpty() || n.length > 120) throw ArchiveException(ArchiveError.BAD_PATH)
        if (n.startsWith("/") || n.contains("\\") || n.contains("..") || n.contains(":") || n.contains("//") || n.any { it.code < 0x20 || it.code == 0x7f }) throw ArchiveException(ArchiveError.BAD_PATH)
        if (n != "manifest.json" && n != "events.json" && !photoName.matches(n)) throw ArchiveException(ArchiveError.UNEXPECTED_ENTRY, n)
        return n
    }

    fun hasValidSignature(ext: String, head: ByteArray): Boolean = when (ext) {
        "jpg" -> head.size >= 3 && head[0] == 0xFF.toByte() && head[1] == 0xD8.toByte() && head[2] == 0xFF.toByte()
        "png" -> head.size >= 8 && head.copyOfRange(0, 8).contentEquals(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
        else -> false
    }

    /**
     * Streams and validates an archive. Nothing outside [staging] is touched; the caller imports the
     * returned events as a new job in one transaction and deletes [staging] on any failure.
     */
    fun read(input: InputStream, staging: File, limits: ArchiveLimits = ArchiveLimits()): ValidatedArchive {
        require(staging.isDirectory)
        val counted = CountingInput(input, limits.maxArchiveBytes)
        val seen = HashSet<String>()
        var manifestBytes: ByteArray? = null
        var eventsBytes: ByteArray? = null
        val photoFiles = LinkedHashMap<String, File>()
        val photoHashes = HashMap<String, String>()
        var total = 0L
        var entries = 0
        try {
            ZipInputStream(counted).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    entries++
                    if (entries > limits.maxEntries) throw ArchiveException(ArchiveError.TOO_MANY_ENTRIES)
                    if (entry.isDirectory) throw ArchiveException(ArchiveError.UNEXPECTED_ENTRY, entry.name)
                    val name = checkName(entry.name)
                    if (!seen.add(name.lowercase())) throw ArchiveException(ArchiveError.DUPLICATE_NAME, name)
                    val cap = if (name.endsWith(".json")) limits.maxJsonBytes else limits.maxEntryBytes
                    val m = photoName.matchEntire(name)
                    if (m == null) {
                        val bytes = readBounded(zip, cap)
                        total += bytes.size
                        if (name == "manifest.json") manifestBytes = bytes else eventsBytes = bytes
                    } else {
                        val (pid, ext) = m.destructured
                        val target = File(staging, "$pid.$ext")
                        val digest = MessageDigest.getInstance("SHA-256")
                        var written = 0L
                        val head = ByteArray(8); var headLen = 0
                        target.outputStream().use { os ->
                            val buf = ByteArray(64 * 1024)
                            while (true) {
                                val r = zip.read(buf)
                                if (r < 0) break
                                written += r
                                if (written > cap || total + written > limits.maxTotalBytes) throw ArchiveException(ArchiveError.TOO_LARGE)
                                if (headLen < 8) { val k = minOf(8 - headLen, r); System.arraycopy(buf, 0, head, headLen, k); headLen += k }
                                digest.update(buf, 0, r)
                                os.write(buf, 0, r)
                            }
                        }
                        total += written
                        if (!hasValidSignature(ext, head.copyOf(headLen))) throw ArchiveException(ArchiveError.BAD_SIGNATURE, name)
                        photoFiles[pid] = target
                        photoHashes[pid] = digest.digest().joinToString("") { "%02x".format(it) }
                    }
                    if (total > limits.maxTotalBytes) throw ArchiveException(ArchiveError.TOO_LARGE)
                }
            }
        } catch (e: ArchiveException) {
            throw e
        } catch (e: java.util.zip.ZipException) {
            throw ArchiveException(ArchiveError.CORRUPT, e.message ?: "zip")
        } catch (e: java.io.EOFException) {
            throw ArchiveException(ArchiveError.CORRUPT, "truncated")
        } catch (e: java.io.IOException) {
            if (counted.exceeded) throw ArchiveException(ArchiveError.TOO_LARGE)
            val msg = e.message.orEmpty()
            if (msg.contains("ENOSPC") || msg.contains("No space", ignoreCase = true)) throw ArchiveException(ArchiveError.OUT_OF_SPACE)
            throw ArchiveException(ArchiveError.CORRUPT, msg)
        }
        if (counted.exceeded) throw ArchiveException(ArchiveError.TOO_LARGE)
        val mb = manifestBytes ?: throw ArchiveException(ArchiveError.MISSING_MANIFEST)
        val eb = eventsBytes ?: throw ArchiveException(ArchiveError.MISSING_EVENTS)
        val manifest = try { json.decodeFromString(ArchiveManifest.serializer(), mb.decodeToString(throwOnInvalidSequence = true)) } catch (e: Exception) { throw ArchiveException(ArchiveError.BAD_MANIFEST) }
        if (manifest.format != ArchiveManifest.FORMAT) throw ArchiveException(ArchiveError.BAD_MANIFEST)
        if (manifest.schemaVersion != ArchiveManifest.SCHEMA_VERSION) throw ArchiveException(ArchiveError.UNSUPPORTED_VERSION)
        val events = try { EventJson.json.decodeFromString(eventsSerializer, eb.decodeToString(throwOnInvalidSequence = true)) } catch (e: Exception) { throw ArchiveException(ArchiveError.BAD_EVENTS) }
        if (events.size > limits.maxEvents || events.size != manifest.eventCount) throw ArchiveException(ArchiveError.BAD_EVENTS)
        // Manifest and photo entries must agree exactly.
        val listed = manifest.photos.associateBy { it.id }
        if (listed.size != manifest.photos.size) throw ArchiveException(ArchiveError.DUPLICATE_NAME)
        for ((pid, file) in photoFiles) {
            val entry = listed[pid] ?: throw ArchiveException(ArchiveError.UNREFERENCED_PHOTO, pid)
            if (entry.file != "photos/${file.name}" || entry.sha256 != photoHashes[pid] || entry.bytes != file.length()) throw ArchiveException(ArchiveError.CHECKSUM_MISMATCH, pid)
        }
        for (p in manifest.photos) if (p.id !in photoFiles) throw ArchiveException(ArchiveError.MISSING_PHOTO, p.id)
        val referenced = Snapshot.referencedPhotos(events)
        for (pid in photoFiles.keys) if (pid !in referenced) throw ArchiveException(ArchiveError.UNREFERENCED_PHOTO, pid)
        // Replaying validates every event against the domain rules (counts, references, invariants).
        val state = try { Reducer.replay("import", events) } catch (e: DomainException) { throw ArchiveException(ArchiveError.BAD_EVENTS, e.error.code) }
        if (!state.created) throw ArchiveException(ArchiveError.BAD_EVENTS)
        return ValidatedArchive(manifest, events, photoFiles, state)
    }

    private fun readBounded(input: InputStream, cap: Long): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var n = 0L
        while (true) {
            val r = input.read(buf)
            if (r < 0) break
            n += r
            if (n > cap) throw ArchiveException(ArchiveError.TOO_LARGE)
            out.write(buf, 0, r)
        }
        return out.toByteArray()
    }

    private class CountingInput(private val inner: InputStream, private val limit: Long) : InputStream() {
        var count = 0L; var exceeded = false
        private fun add(n: Int) { if (n > 0) { count += n; if (count > limit) { exceeded = true; throw java.io.IOException("archive too large") } } }
        override fun read(): Int = inner.read().also { if (it >= 0) add(1) }
        override fun read(b: ByteArray, off: Int, len: Int): Int = inner.read(b, off, len).also { add(it) }
        override fun close() = inner.close()
    }
}
