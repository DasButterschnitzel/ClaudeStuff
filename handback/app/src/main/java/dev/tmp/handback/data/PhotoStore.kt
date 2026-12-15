package dev.tmp.handback.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.StatFs
import android.util.LruCache
import androidx.exifinterface.media.ExifInterface
import dev.tmp.handback.domain.archive.ArchiveFormat
import dev.tmp.handback.domain.export.MetadataStripper
import dev.tmp.handback.domain.export.Raster
import dev.tmp.handback.domain.geometry.ExifOrientation
import dev.tmp.handback.domain.model.PhotoRef
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.UUID
import kotlin.math.max

/**
 * Private, scoped photo storage. Every imported picture is decoded with a bounded sample size, normalized once
 * to its upright orientation (including mirrored EXIF orientations), flattened onto an opaque background and
 * re-encoded as a JPEG without any metadata. The user's original file is only ever read, never modified.
 * Identical pictures are stored once and shared between jobs through reference counting.
 */
class PhotoStore(private val context: Context, private val db: Db) {

    enum class Failure { ACCESS_LOST, NOT_AN_IMAGE, DAMAGED, TOO_LARGE, NO_SPACE, UNSUPPORTED }

    sealed class Imported {
        data class Ok(val ref: PhotoRef) : Imported()
        data class Failed(val why: Failure) : Imported()
    }

    val photosDir: File get() = File(context.filesDir, "photos").apply { mkdirs() }
    private val thumbsDir: File get() = File(context.cacheDir, "thumbs").apply { mkdirs() }
    val tmpDir: File get() = File(context.cacheDir, "tmp").apply { mkdirs() }
    val cameraDir: File get() = File(context.cacheDir, "camera").apply { mkdirs() }
    val shareDir: File get() = File(context.cacheDir, "share").apply { mkdirs() }

    private val cache = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 6).toInt().coerceAtLeast(8 shl 20)) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }

    fun file(photoId: String) = File(photosDir, "$photoId.jpg")

    fun ref(photoId: String): PhotoRef? =
        db.readableDatabase.rawQuery("SELECT width, height FROM photo WHERE id = ?", arrayOf(photoId)).use { c ->
            if (c.moveToFirst()) PhotoRef(photoId, c.getInt(0), c.getInt(1)) else null
        }
    fun exists(photoId: String) = file(photoId).isFile

    fun hasSpace(minBytes: Long = MIN_FREE_BYTES): Boolean = try {
        StatFs(context.filesDir.path).availableBytes >= minBytes
    } catch (e: IllegalArgumentException) { true }

    /** Copies a picker or camera result into private storage. A later revoked grant cannot affect the job. */
    suspend fun importUri(uri: Uri): Imported = withContext(Dispatchers.IO) {
        if (!hasSpace()) return@withContext Imported.Failed(Failure.NO_SPACE)
        val tmp = File(tmpDir, "in-${UUID.randomUUID()}.bin")
        try {
            val input: InputStream = try {
                context.contentResolver.openInputStream(uri)
            } catch (e: SecurityException) { null } catch (e: FileNotFoundException) { null } catch (e: IllegalArgumentException) { null }
                ?: return@withContext Imported.Failed(Failure.ACCESS_LOST)
            // Providers can fail in arbitrary ways mid-read (revoked grant, provider crash); none may lose the job.
            val fits = try { input.use { copyBounded(it, tmp, MAX_INPUT_BYTES) } } catch (e: IOException) { throw e } catch (e: RuntimeException) {
                return@withContext Imported.Failed(Failure.ACCESS_LOST)
            }
            if (!fits) return@withContext Imported.Failed(Failure.TOO_LARGE)
            importFile(tmp)
        } catch (e: IOException) {
            Imported.Failed(if (isNoSpace(e)) Failure.NO_SPACE else Failure.ACCESS_LOST)
        } finally {
            tmp.delete()
        }
    }

    suspend fun importStream(open: () -> InputStream): Imported = withContext(Dispatchers.IO) {
        if (!hasSpace()) return@withContext Imported.Failed(Failure.NO_SPACE)
        val tmp = File(tmpDir, "in-${UUID.randomUUID()}.bin")
        try {
            val fits = open().use { copyBounded(it, tmp, MAX_INPUT_BYTES) }
            if (!fits) Imported.Failed(Failure.TOO_LARGE) else importFile(tmp)
        } catch (e: IOException) {
            Imported.Failed(if (isNoSpace(e)) Failure.NO_SPACE else Failure.ACCESS_LOST)
        } finally { tmp.delete() }
    }

    /** Blocking: normalizes [src] into storage. Call on an IO thread. */
    fun importFile(src: File): Imported {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(src.path, bounds)
        val rawW = bounds.outWidth; val rawH = bounds.outHeight
        if (rawW <= 0 || rawH <= 0) {
            val head = src.inputStream().use { s -> ByteArray(16).also { s.read(it) } }
            val heif = String(head, 4, 4, Charsets.ISO_8859_1) == "ftyp"
            return Imported.Failed(
                when {
                    heif && Build.VERSION.SDK_INT < 28 -> Failure.UNSUPPORTED
                    looksLikeImage(head) -> Failure.DAMAGED
                    else -> Failure.NOT_AN_IMAGE
                }
            )
        }
        val orientation = try {
            ExifInterface(src).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } catch (e: Exception) { ExifInterface.ORIENTATION_NORMAL }.let { if (it in 1..8) it else 1 }

        var sample = 1
        while (max(rawW, rawH) / (sample * 2) >= MAX_SIDE) sample *= 2
        var decoded: Bitmap? = null
        var attempts = 0
        while (decoded == null && attempts < 4) {
            try {
                decoded = BitmapFactory.decodeFile(src.path, BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                })
                if (decoded == null) return Imported.Failed(Failure.DAMAGED)
            } catch (e: OutOfMemoryError) {
                sample *= 2; attempts++
            }
        }
        var bmp = decoded ?: return Imported.Failed(Failure.TOO_LARGE)
        try {
            val longest = max(bmp.width, bmp.height)
            if (longest > MAX_SIDE) {
                val s = MAX_SIDE.toFloat() / longest
                val scaled = Bitmap.createScaledBitmap(bmp, (bmp.width * s).toInt().coerceAtLeast(1), (bmp.height * s).toInt().coerceAtLeast(1), true)
                if (scaled !== bmp) bmp.recycle()
                bmp = scaled
            }
            if (orientation != ExifInterface.ORIENTATION_NORMAL) {
                val a = ExifOrientation.rawToUpright(orientation, bmp.width, bmp.height)
                val m = Matrix().apply {
                    setValues(floatArrayOf(a.a.toFloat(), a.c.toFloat(), a.tx.toFloat(), a.b.toFloat(), a.d.toFloat(), a.ty.toFloat(), 0f, 0f, 1f))
                }
                val upright = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
                if (upright !== bmp) bmp.recycle()
                bmp = upright
            }
            // Flatten transparency onto white so every stored picture is opaque.
            val opaque = Bitmap.createBitmap(bmp.width, bmp.height, Bitmap.Config.ARGB_8888)
            Canvas(opaque).apply { drawColor(Color.WHITE); drawBitmap(bmp, 0f, 0f, null) }
            bmp.recycle()
            bmp = opaque
            val out = ByteArrayOutputStream()
            if (!bmp.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) return Imported.Failed(Failure.DAMAGED)
            val bytes = MetadataStripper.strip(out.toByteArray())
            return store(bytes, bmp.width, bmp.height)
        } catch (e: OutOfMemoryError) {
            return Imported.Failed(Failure.TOO_LARGE)
        } catch (e: IOException) {
            return Imported.Failed(if (isNoSpace(e)) Failure.NO_SPACE else Failure.DAMAGED)
        } finally {
            bmp.recycle()
        }
    }

    private fun store(bytes: ByteArray, w: Int, h: Int): Imported {
        val sha = ArchiveFormat.sha256(bytes)
        db.readableDatabase.rawQuery("SELECT id, width, height FROM photo WHERE sha256 = ?", arrayOf(sha)).use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0)
                if (exists(id)) return Imported.Ok(PhotoRef(id, c.getInt(1), c.getInt(2)))
            }
        }
        val id = UUID.randomUUID().toString()
        val part = File(photosDir, ".$id.part")
        FileOutputStream(part).use { o -> o.write(bytes); o.fd.sync() }
        if (!part.renameTo(file(id))) { part.delete(); throw IOException("rename failed") }
        db.writableDatabase.insertOrThrow("photo", null, ContentValues().apply {
            put("id", id); put("ext", "jpg"); put("width", w); put("height", h)
            put("bytes", bytes.size.toLong()); put("sha256", sha); put("created_at", System.currentTimeMillis())
        })
        return Imported.Ok(PhotoRef(id, w, h))
    }

    /** Display decode, subsampled so the longest side is at least [maxSide] but never the full original. */
    suspend fun bitmap(photoId: String, maxSide: Int): Bitmap? = withContext(Dispatchers.IO) { bitmapBlocking(photoId, maxSide) }

    /** The decoded bitmap if it is already in memory, without touching storage. */
    fun cached(photoId: String, maxSide: Int): Bitmap? = cache.get("$photoId@$maxSide")?.takeIf { !it.isRecycled }

    fun bitmapBlocking(photoId: String, maxSide: Int): Bitmap? {
        val key = "$photoId@$maxSide"
        cache.get(key)?.let { if (!it.isRecycled) return it }
        val f = file(photoId)
        if (!f.isFile) return null
        val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, b)
        if (b.outWidth <= 0) return null
        var sample = 1
        while (max(b.outWidth, b.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val bmp = try {
            BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample })
        } catch (e: OutOfMemoryError) {
            cache.evictAll(); null
        } ?: return null
        cache.put(key, bmp)
        return bmp
    }

    /** Sharper pixels for a zoomed-in part of a photo, decoded tile-wise from the stored file. */
    suspend fun region(photoId: String, rect: Rect, maxSide: Int): Bitmap? = withContext(Dispatchers.IO) {
        val f = file(photoId)
        if (!f.isFile || rect.width() <= 0 || rect.height() <= 0) return@withContext null
        try {
            @Suppress("DEPRECATION")
            val dec = if (Build.VERSION.SDK_INT >= 31) BitmapRegionDecoder.newInstance(f.path) else BitmapRegionDecoder.newInstance(f.path, false)
            try {
                var sample = 1
                while (max(rect.width(), rect.height()) / (sample * 2) >= maxSide) sample *= 2
                dec?.decodeRegion(rect, BitmapFactory.Options().apply { inSampleSize = sample })
            } finally { dec?.recycle() }
        } catch (e: IOException) { null } catch (e: OutOfMemoryError) { null } catch (e: IllegalArgumentException) { null }
    }

    suspend fun thumb(photoId: String): Bitmap? = withContext(Dispatchers.IO) {
        val key = "$photoId@thumb"
        cache.get(key)?.let { return@withContext it }
        val tf = File(thumbsDir, "${photoId}_$THUMB.jpg")
        val bmp = if (tf.isFile) BitmapFactory.decodeFile(tf.path) else {
            val src = bitmapBlocking(photoId, THUMB * 2) ?: return@withContext null
            val s = THUMB.toFloat() / max(src.width, src.height)
            val t = Bitmap.createScaledBitmap(src, (src.width * s).toInt().coerceAtLeast(1), (src.height * s).toInt().coerceAtLeast(1), true)
            try { FileOutputStream(tf).use { t.compress(Bitmap.CompressFormat.JPEG, 80, it) } } catch (e: IOException) { tf.delete() }
            t
        }
        bmp?.also { cache.put(key, it) }
    }

    /** Opaque pixel copy for exports. Exports are made from these safe copies, never from stored files. */
    fun raster(photoId: String, maxSide: Int): Raster? {
        val bmp = bitmapBlocking(photoId, maxSide) ?: return null
        val px = IntArray(bmp.width * bmp.height)
        bmp.getPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
        return Raster(bmp.width, bmp.height, px).forceOpaque()
    }

    fun forget(photoId: String) {
        cache.snapshot().keys.filter { it.startsWith(photoId) }.forEach { cache.remove(it) }
        thumbsDir.listFiles()?.filter { it.name.startsWith(photoId) }?.forEach { it.delete() }
    }

    fun trimMemory() = cache.evictAll()

    /**
     * Deletes photos that no job references any more (with their thumbnails and cached copies). Photos imported
     * in the last [graceMs] are kept so an import in progress is never collected.
     */
    fun collectGarbage(graceMs: Long = 10 * 60_000L): Int {
        val cutoff = System.currentTimeMillis() - graceMs
        val dead = ArrayList<String>()
        db.readableDatabase.rawQuery(
            "SELECT id FROM photo WHERE created_at < ? AND id NOT IN (SELECT photo_id FROM photo_ref)", arrayOf(cutoff.toString())
        ).use { c -> while (c.moveToNext()) dead += c.getString(0) }
        for (id in dead) {
            file(id).delete(); forget(id)
            db.writableDatabase.delete("photo", "id = ?", arrayOf(id))
        }
        val known = HashSet<String>()
        db.readableDatabase.rawQuery("SELECT id FROM photo", null).use { c -> while (c.moveToNext()) known += c.getString(0) }
        photosDir.listFiles()?.forEach { f ->
            val id = f.name.removeSuffix(".jpg")
            if (f.name.startsWith(".") || id !in known) { if (f.lastModified() < cutoff) f.delete() }
        }
        return dead.size
    }

    /** Clears temporary copies left by an interrupted import, camera capture or export. */
    fun cleanTemporary(olderThanMs: Long = 0) {
        val cutoff = System.currentTimeMillis() - olderThanMs
        for (dir in listOf(tmpDir, cameraDir, shareDir)) dir.listFiles()?.forEach { if (it.lastModified() <= cutoff) it.deleteRecursively() }
    }

    companion object {
        const val MAX_SIDE = 3072
        const val THUMB = 320
        const val JPEG_QUALITY = 88
        const val MAX_INPUT_BYTES = 80L * 1024 * 1024
        const val MIN_FREE_BYTES = 48L * 1024 * 1024

        fun copyBounded(input: InputStream, to: File, cap: Long): Boolean {
            var total = 0L
            FileOutputStream(to).use { out ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > cap) return false
                    out.write(buf, 0, n)
                }
            }
            return true
        }

        fun isNoSpace(e: IOException): Boolean = (e.message ?: "").contains("ENOSPC") || (e.message ?: "").contains("No space left")

        fun looksLikeImage(h: ByteArray): Boolean =
            (h[0] == 0xFF.toByte() && h[1] == 0xD8.toByte()) ||
                (h[0] == 0x89.toByte() && h[1] == 'P'.code.toByte()) ||
                (String(h, 0, 4, Charsets.ISO_8859_1) == "RIFF") ||
                (String(h, 0, 3, Charsets.ISO_8859_1) == "GIF") ||
                (String(h, 4, 4, Charsets.ISO_8859_1) == "ftyp")
    }
}
