package dev.tmp.handback.domain.geometry

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class Pt(val x: Double, val y: Double)

/**
 * 2D affine transform: x' = a·x + c·y + tx, y' = b·x + d·y + ty.
 * One matrix maps image pixels to screen pixels; taps are mapped back with [invert].
 */
data class Affine(val a: Double, val b: Double, val c: Double, val d: Double, val tx: Double, val ty: Double) {
    val det: Double get() = a * d - b * c

    fun map(p: Pt) = Pt(a * p.x + c * p.y + tx, b * p.x + d * p.y + ty)

    /** this ∘ other: apply [other] first, then this. */
    fun after(other: Affine) = Affine(
        a * other.a + c * other.b, b * other.a + d * other.b,
        a * other.c + c * other.d, b * other.c + d * other.d,
        a * other.tx + c * other.ty + tx, b * other.tx + d * other.ty + ty,
    )

    /** Null when the matrix is singular or not finite (e.g. zero-size view); callers must ignore input then. */
    fun invert(): Affine? {
        val dt = det
        if (!dt.isFinite() || abs(dt) < 1e-12 || listOf(a, b, c, d, tx, ty).any { !it.isFinite() }) return null
        val ia = d / dt; val ib = -b / dt; val ic = -c / dt; val id = a / dt
        return Affine(ia, ib, ic, id, -(ia * tx + ic * ty), -(ib * tx + id * ty))
    }

    companion object {
        val IDENTITY = Affine(1.0, 0.0, 0.0, 1.0, 0.0, 0.0)
        fun translate(x: Double, y: Double) = Affine(1.0, 0.0, 0.0, 1.0, x, y)
        fun scale(sx: Double, sy: Double = sx) = Affine(sx, 0.0, 0.0, sy, 0.0, 0.0)
        fun similarity(scale: Double, theta: Double, tx: Double, ty: Double) =
            Affine(scale * cos(theta), scale * sin(theta), -scale * sin(theta), scale * cos(theta), tx, ty)
    }
}

/** Integer rectangle in image pixels (crop). */
data class PxRect(val left: Double, val top: Double, val right: Double, val bottom: Double) {
    val width get() = right - left
    val height get() = bottom - top
}

/**
 * Image-to-screen mapping for a canonical upright image shown fit-centered (letterboxed) in a viewport,
 * optionally cropped, then zoomed about a focus point and panned. Anchors live in normalized image
 * coordinates; [normalizedToScreen] and [screenToNormalized] are exact inverses of each other.
 */
data class Viewport(
    val imageW: Int,
    val imageH: Int,
    val viewW: Double,
    val viewH: Double,
    val crop: PxRect? = null,
    val zoom: Double = 1.0,
    val panX: Double = 0.0,
    val panY: Double = 0.0,
) {
    private val region: PxRect get() = crop ?: PxRect(0.0, 0.0, imageW.toDouble(), imageH.toDouble())

    val fitScale: Double get() {
        val r = region
        if (r.width <= 0 || r.height <= 0 || viewW <= 0 || viewH <= 0) return 0.0
        return min(viewW / r.width, viewH / r.height)
    }

    /** Image pixel → screen pixel. */
    val matrix: Affine get() {
        val r = region
        val s = fitScale
        val ox = (viewW - r.width * s) / 2.0
        val oy = (viewH - r.height * s) / 2.0
        val fit = Affine.translate(ox, oy).after(Affine.scale(s)).after(Affine.translate(-r.left, -r.top))
        // Zoom about the viewport centre, then pan in screen pixels.
        val z = Affine.translate(viewW / 2 + panX, viewH / 2 + panY).after(Affine.scale(zoom)).after(Affine.translate(-viewW / 2, -viewH / 2))
        return z.after(fit)
    }

    /** Normalized [0,1]² → image pixels. */
    private val norm: Affine get() = Affine.scale(imageW.toDouble(), imageH.toDouble())

    fun normalizedToScreen(p: Pt): Pt = matrix.after(norm).map(p)

    /**
     * Screen tap → normalized image point, or null when the tap falls outside the visible image
     * (letterbox bars, outside the crop) or when the transform is singular.
     */
    fun screenToNormalized(screen: Pt): Pt? {
        val inv = matrix.after(norm).invert() ?: return null
        val p = inv.map(screen)
        if (!p.x.isFinite() || !p.y.isFinite()) return null
        if (p.x < 0.0 || p.x > 1.0 || p.y < 0.0 || p.y > 1.0) return null
        val r = region
        val px = p.x * imageW; val py = p.y * imageH
        if (px < r.left || px > r.right || py < r.top || py > r.bottom) return null
        return p
    }

    /** Clamp pan so the zoomed image can't be dragged completely away; returns a corrected viewport. */
    fun clamped(): Viewport {
        val z = zoom.coerceIn(1.0, 8.0)
        val s = fitScale
        val r = region
        val contentW = r.width * s * z; val contentH = r.height * s * z
        val maxX = max(0.0, (contentW - viewW) / 2); val maxY = max(0.0, (contentH - viewH) / 2)
        return copy(zoom = z, panX = panX.coerceIn(-maxX, maxX), panY = panY.coerceIn(-maxY, maxY))
    }
}

/**
 * EXIF orientation (1–8) → transform from raw stored pixels to the canonical upright image.
 * Orientations 2, 4, 5 and 7 are mirrored. Normalization happens once on import.
 */
object ExifOrientation {
    fun uprightSize(orientation: Int, rawW: Int, rawH: Int): Pair<Int, Int> =
        if (orientation in 5..8) rawH to rawW else rawW to rawH

    fun isMirrored(orientation: Int) = orientation in setOf(2, 4, 5, 7)

    /** Maps raw pixel coordinates (pixel-edge convention, 0..W) into upright coordinates. */
    fun rawToUpright(orientation: Int, rawW: Int, rawH: Int): Affine {
        val w = rawW.toDouble(); val h = rawH.toDouble()
        return when (orientation) {
            2 -> Affine(-1.0, 0.0, 0.0, 1.0, w, 0.0)          // mirror horizontal
            3 -> Affine(-1.0, 0.0, 0.0, -1.0, w, h)           // rotate 180
            4 -> Affine(1.0, 0.0, 0.0, -1.0, 0.0, h)          // mirror vertical
            5 -> Affine(0.0, 1.0, 1.0, 0.0, 0.0, 0.0)         // transpose
            6 -> Affine(0.0, 1.0, -1.0, 0.0, h, 0.0)          // rotate 90 CW
            7 -> Affine(0.0, -1.0, -1.0, 0.0, h, w)           // transverse
            8 -> Affine(0.0, -1.0, 1.0, 0.0, 0.0, w)          // rotate 270 CW
            else -> Affine.IDENTITY                            // 1 or unknown/undefined
        }
    }
}

enum class AlignmentQuality { GOOD, ROUGH, POOR }

sealed class AlignmentResult {
    /** [transform] maps normalized after-photo coordinates onto normalized reference coordinates. */
    data class Fit(
        val transform: Affine,
        val scale: Double,
        val rotationDeg: Double,
        val rmsError: Double,
        val checkPoints: Int,
        val quality: AlignmentQuality,
    ) : AlignmentResult()
    data class Rejected(val reason: Reason) : AlignmentResult()
    enum class Reason { TOO_FEW_PAIRS, COINCIDENT, MIRRORED, UNSTABLE }
}

/**
 * User landmark alignment. Two well-separated pairs determine translation, rotation and uniform scale;
 * further pairs act as check points for the visible mismatch. No perspective warp is ever attempted:
 * poor fits are reported so the UI can fall back to honest side-by-side views.
 */
object Alignment {
    const val MIN_SEPARATION = 0.10   // of the unit image diagonal
    const val MIN_SCALE = 0.25
    const val MAX_SCALE = 4.0

    fun fit(pairs: List<Pair<Pt, Pt>>, aspect: Double = 1.0): AlignmentResult {
        if (pairs.size < 2) return AlignmentResult.Rejected(AlignmentResult.Reason.TOO_FEW_PAIRS)
        if (pairs.any { (p, q) -> !p.x.isFinite() || !p.y.isFinite() || !q.x.isFinite() || !q.y.isFinite() }) return AlignmentResult.Rejected(AlignmentResult.Reason.UNSTABLE)
        // Work in an isotropic frame so rotation is meaningful for non-square images.
        val src = pairs.map { Pt(it.first.x * aspect, it.first.y) }
        val dst = pairs.map { Pt(it.second.x * aspect, it.second.y) }
        val diag = hypot(aspect, 1.0)
        if (spread(src) < MIN_SEPARATION * diag || spread(dst) < MIN_SEPARATION * diag) return AlignmentResult.Rejected(AlignmentResult.Reason.COINCIDENT)

        val rot = solve(src, dst, reflect = false) ?: return AlignmentResult.Rejected(AlignmentResult.Reason.UNSTABLE)
        if (pairs.size >= 3) {
            val refl = solve(src, dst, reflect = true)
            if (refl != null && refl.second < 0.5 * rot.second && rot.second > 0.01 * diag) {
                return AlignmentResult.Rejected(AlignmentResult.Reason.MIRRORED)
            }
        }
        val (m, rms) = rot
        val scale = sqrt(abs(m.det))
        if (!scale.isFinite() || scale < MIN_SCALE || scale > MAX_SCALE) return AlignmentResult.Rejected(AlignmentResult.Reason.UNSTABLE)
        val toNorm = Affine.scale(1.0 / aspect, 1.0).after(m).after(Affine.scale(aspect, 1.0))
        val rel = rms / diag
        val quality = when {
            pairs.size < 3 -> AlignmentQuality.ROUGH  // no check points: mismatch cannot be measured
            rel < 0.015 -> AlignmentQuality.GOOD
            rel < 0.04 -> AlignmentQuality.ROUGH
            else -> AlignmentQuality.POOR
        }
        return AlignmentResult.Fit(toNorm, scale, Math.toDegrees(atan2(m.b, m.a)), rel, pairs.size - 2, quality)
    }

    private fun spread(pts: List<Pt>): Double {
        var best = 0.0
        for (i in pts.indices) for (j in i + 1 until pts.size) best = max(best, hypot(pts[i].x - pts[j].x, pts[i].y - pts[j].y))
        return best
    }

    /** Least-squares similarity (optionally with reflection). Returns the matrix and RMS residual. */
    private fun solve(src: List<Pt>, dst: List<Pt>, reflect: Boolean): Pair<Affine, Double>? {
        val n = src.size.toDouble()
        val sp = src.map { if (reflect) Pt(it.x, -it.y) else it }
        val cx = sp.sumOf { it.x } / n; val cy = sp.sumOf { it.y } / n
        val dx = dst.sumOf { it.x } / n; val dy = dst.sumOf { it.y } / n
        var sxx = 0.0; var sxy = 0.0; var norm = 0.0
        for (i in sp.indices) {
            val px = sp[i].x - cx; val py = sp[i].y - cy
            val qx = dst[i].x - dx; val qy = dst[i].y - dy
            sxx += px * qx + py * qy
            sxy += px * qy - py * qx
            norm += px * px + py * py
        }
        if (norm < 1e-12) return null
        val a = sxx / norm; val b = sxy / norm  // scale·cos, scale·sin
        var m = Affine(a, b, -b, a, dx - (a * cx - b * cy), dy - (b * cx + a * cy))
        if (reflect) m = m.after(Affine(1.0, 0.0, 0.0, -1.0, 0.0, 0.0))
        if (m.invert() == null) return null
        var se = 0.0
        for (i in src.indices) {
            val p = m.map(src[i]); se += (p.x - dst[i].x).let { it * it } + (p.y - dst[i].y).let { it * it }
        }
        return m to sqrt(se / n)
    }
}

/**
 * Crowded pins: markers that would overlap are pushed out along fixed directions and get a short leader
 * line back to the exact anchor point. Deterministic for stable layouts and screenshots.
 */
object PinLayout {
    data class Placed(val anchor: Pt, val marker: Pt, val leader: Boolean)

    fun layout(anchors: List<Pt>, radius: Double, bounds: PxRect): List<Placed> {
        val placed = ArrayList<Pt>()
        val out = ArrayList<Placed>()
        val minDist = radius * 2.1
        val dirs = (0 until 12).map { k -> val t = Math.PI * 2 * k / 12 - Math.PI / 2; Pt(cos(t), sin(t)) }
        for (a in anchors) {
            var chosen: Pt? = null
            if (placed.none { hypot(it.x - a.x, it.y - a.y) < minDist }) chosen = a
            var ring = 1
            while (chosen == null && ring <= 6) {
                for (d in dirs) {
                    val c = Pt(a.x + d.x * minDist * ring, a.y + d.y * minDist * ring)
                    val inside = c.x - radius >= bounds.left && c.x + radius <= bounds.right && c.y - radius >= bounds.top && c.y + radius <= bounds.bottom
                    if (inside && placed.none { hypot(it.x - c.x, it.y - c.y) < minDist }) { chosen = c; break }
                }
                ring++
            }
            val m = chosen ?: a
            placed += m
            out += Placed(a, m, m != a)
        }
        return out
    }
}
