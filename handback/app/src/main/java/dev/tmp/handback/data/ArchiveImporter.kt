package dev.tmp.handback.data

import android.content.Context
import android.net.Uri
import dev.tmp.handback.domain.archive.ArchiveError
import dev.tmp.handback.domain.archive.ArchiveException
import dev.tmp.handback.domain.archive.ArchiveFormat
import dev.tmp.handback.domain.archive.ArchiveLimits
import dev.tmp.handback.domain.archive.PhotoRemap
import dev.tmp.handback.domain.archive.ValidatedArchive
import dev.tmp.handback.domain.model.PhotoRef
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Two-step import: [stage] copies the chosen file into private staging and validates everything (size, paths,
 * names, signatures, checksums, schema, replay) before anything is unpacked into app storage. [commit] then
 * creates a brand-new job; an existing job is never overwritten or merged.
 */
class ArchiveImporter(private val context: Context, private val photos: PhotoStore, private val repo: JobRepository) {

    data class Staged(val id: String, val dir: File, val archive: ValidatedArchive)

    sealed class StageResult {
        data class Ok(val staged: Staged) : StageResult()
        data class Failed(val error: ArchiveError) : StageResult()
    }

    private val staged = ConcurrentHashMap<String, Staged>()
    private val root: File get() = File(context.cacheDir, "import").apply { mkdirs() }

    fun get(id: String): Staged? = staged[id]

    suspend fun stage(uri: Uri, limits: ArchiveLimits = ArchiveLimits()): StageResult = withContext(Dispatchers.IO) {
        if (!photos.hasSpace()) return@withContext StageResult.Failed(ArchiveError.OUT_OF_SPACE)
        val id = UUID.randomUUID().toString()
        val dir = File(root, id).apply { mkdirs() }
        val copy = File(dir, "archive.bin")
        try {
            val input = try { context.contentResolver.openInputStream(uri) } catch (e: SecurityException) { null } catch (e: FileNotFoundException) { null }
                ?: return@withContext StageResult.Failed(ArchiveError.CORRUPT).also { dir.deleteRecursively() }
            val fits = input.use { PhotoStore.copyBounded(it, copy, limits.maxArchiveBytes) }
            if (!fits) { dir.deleteRecursively(); return@withContext StageResult.Failed(ArchiveError.TOO_LARGE) }
            val validated = copy.inputStream().buffered().use { ArchiveFormat.read(it, File(dir, "photos").apply { mkdirs() }, limits) }
            copy.delete()
            val s = Staged(id, dir, validated)
            staged[id] = s
            StageResult.Ok(s)
        } catch (e: ArchiveException) {
            dir.deleteRecursively(); StageResult.Failed(e.error)
        } catch (e: IOException) {
            dir.deleteRecursively(); StageResult.Failed(if (PhotoStore.isNoSpace(e)) ArchiveError.OUT_OF_SPACE else ArchiveError.CORRUPT)
        }
    }

    /** Re-normalizes each photo into local storage under a fresh id, rewrites references, creates a new job. */
    suspend fun commit(id: String): String? = withContext(Dispatchers.IO) {
        val s = staged.remove(id) ?: return@withContext null
        try {
            val map = HashMap<String, PhotoRef>()
            for ((photoId, file) in s.archive.photos) {
                when (val r = photos.importFile(file)) {
                    is PhotoStore.Imported.Ok -> map[photoId] = r.ref
                    is PhotoStore.Imported.Failed -> {} // the item stays usable as a photo-free line
                }
            }
            val events = PhotoRemap.remap(s.archive.events, map)
            val m = s.archive.manifest
            repo.createFromEvents(events, imported = Triple(System.currentTimeMillis(), m.createdAt, m.appVersion))
        } finally {
            s.dir.deleteRecursively()
        }
    }

    fun discard(id: String) { staged.remove(id)?.dir?.deleteRecursively() }
}
