package dev.tmp.handback.domain.export

import dev.tmp.handback.domain.model.NRect
import dev.tmp.handback.domain.model.PrivacyEdit
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * Opaque RGB raster (ARGB ints, alpha forced to 0xFF). Export images are built only from this type, so
 * redaction is applied to the pixels themselves: there is no layer, mask object or metadata to undo it.
 */
class Raster(val width: Int, val height: Int, val pixels: IntArray = IntArray(width * height) { WHITE }) {
    init {
        require(width > 0 && height > 0 && pixels.size == width * height) { "bad raster size" }
    }

    operator fun get(x: Int, y: Int) = pixels[y * width + x]
    operator fun set(x: Int, y: Int, argb: Int) { pixels[y * width + x] = argb or OPAQUE }

    fun copy() = Raster(width, height, pixels.copyOf())

    fun fillRect(x0: Int, y0: Int, x1: Int, y1: Int, argb: Int) {
        val l = x0.coerceIn(0, width); val r = x1.coerceIn(0, width)
        val t = y0.coerceIn(0, height); val b = y1.coerceIn(0, height)
        val c = argb or OPAQUE
        for (y in t until b) java.util.Arrays.fill(pixels, y * width + l, y * width + r, c)
    }

    /** Pixel bounds of a normalized rect, expanded outward so a mask always covers partial edge pixels. */
    fun bounds(r: NRect): IntArray = intArrayOf(
        floor(r.l * width).toInt(), floor(r.t * height).toInt(), ceil(r.r * width).toInt(), ceil(r.b * height).toInt(),
    )

    fun crop(r: NRect): Raster {
        val (l, t, rr, b) = bounds(r).let { arrayOf(it[0], it[1], it[2], it[3]) }
        val w = max(1, min(rr, width) - l); val h = max(1, min(b, height) - t)
        val out = IntArray(w * h)
        for (y in 0 until h) System.arraycopy(pixels, (t + y) * width + l, out, y * w, w)
        return Raster(w, h, out)
    }

    /** Box-filter downscale so the longest side is at most [maxSide]. Never upscales. */
    fun downscale(maxSide: Int): Raster {
        val longest = max(width, height)
        if (longest <= maxSide) return copy()
        val s = maxSide.toDouble() / longest
        val nw = max(1, (width * s).toInt()); val nh = max(1, (height * s).toInt())
        val out = IntArray(nw * nh)
        for (y in 0 until nh) {
            val sy0 = (y * height) / nh; val sy1 = max(sy0 + 1, ((y + 1) * height) / nh)
            for (x in 0 until nw) {
                val sx0 = (x * width) / nw; val sx1 = max(sx0 + 1, ((x + 1) * width) / nw)
                var r = 0L; var g = 0L; var bl = 0L; var n = 0L
                for (yy in sy0 until sy1) for (xx in sx0 until sx1) {
                    val p = pixels[yy * width + xx]
                    r += (p shr 16) and 0xFF; g += (p shr 8) and 0xFF; bl += p and 0xFF; n++
                }
                out[y * nw + x] = OPAQUE or ((r / n).toInt() shl 16) or ((g / n).toInt() shl 8) or (bl / n).toInt()
            }
        }
        return Raster(nw, nh, out)
    }

    /** Copies [src] into this raster at (x, y), clipped. */
    fun blit(src: Raster, x: Int, y: Int) {
        for (sy in 0 until src.height) {
            val ty = y + sy
            if (ty < 0 || ty >= height) continue
            val sx0 = max(0, -x); val sx1 = min(src.width, width - x)
            if (sx1 <= sx0) continue
            System.arraycopy(src.pixels, sy * src.width + sx0, pixels, ty * width + x + sx0, sx1 - sx0)
        }
    }

    fun forceOpaque(): Raster { for (i in pixels.indices) pixels[i] = pixels[i] or OPAQUE; return this }

    companion object {
        const val OPAQUE = 0xFF000000.toInt()
        const val WHITE = 0xFFFFFFFF.toInt()
        /** Privacy patch colour: the brand ink, fully opaque. */
        const val PATCH = 0xFF172B30.toInt()
    }
}

/**
 * The only path from a stored photo to exported pixels: masks are painted first (on the full image, so a
 * crop can't move a mask off its target), then the crop, then the downscale. The source raster is not modified.
 */
object SafeCopy {
    fun make(source: Raster, edit: PrivacyEdit, maxSide: Int): Raster {
        val work = source.copy().forceOpaque()
        for (m in edit.masks) {
            val b = work.bounds(m)
            work.fillRect(b[0], b[1], b[2], b[3], Raster.PATCH)
        }
        val cropped = edit.crop?.let { work.crop(it) } ?: work
        return cropped.downscale(maxSide)
    }

    /**
     * Same privacy guarantee but keeps the full frame, so normalized pin coordinates stay valid in a shared job
     * file: everything outside the crop is painted over instead of being cut away.
     */
    fun makeFullFrame(source: Raster, edit: PrivacyEdit, maxSide: Int): Raster {
        val work = source.copy().forceOpaque()
        for (m in edit.masks) {
            val b = work.bounds(m)
            work.fillRect(b[0], b[1], b[2], b[3], Raster.PATCH)
        }
        edit.crop?.let { c ->
            // Inner bounds rounded inward so no pixel outside the crop survives.
            val l = kotlin.math.ceil(c.l * work.width).toInt(); val t = kotlin.math.ceil(c.t * work.height).toInt()
            val r = kotlin.math.floor(c.r * work.width).toInt(); val b = kotlin.math.floor(c.b * work.height).toInt()
            work.fillRect(0, 0, work.width, t, Raster.PATCH)
            work.fillRect(0, b, work.width, work.height, Raster.PATCH)
            work.fillRect(0, t, l, b, Raster.PATCH)
            work.fillRect(r, t, work.width, b, Raster.PATCH)
        }
        return work.downscale(maxSide)
    }
}
