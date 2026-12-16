package dev.tmp.handback.domain.detect

import dev.tmp.handback.domain.geometry.Affine
import dev.tmp.handback.domain.model.LandmarkPair
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Grey image, luminance 0..1, row-major. The app fills it from a downscaled bitmap; tests from JPEG files. */
class Gray(val w: Int, val h: Int, val px: FloatArray) {
    init { require(w > 0 && h > 0 && px.size == w * h) { "bad gray image" } }
    operator fun get(x: Int, y: Int) = px[y * w + x]

    /** Area-average downscale to [width] (keeps aspect). */
    fun scaledTo(width: Int): Gray {
        if (width >= w) return this
        val nh = max(1, (h.toDouble() * width / w).roundToInt())
        val out = FloatArray(width * nh)
        val fx = w.toDouble() / width; val fy = h.toDouble() / nh
        for (y in 0 until nh) {
            val y0 = (y * fy).toInt(); val y1 = max(y0 + 1, ((y + 1) * fy).toInt().coerceAtMost(h))
            for (x in 0 until width) {
                val x0 = (x * fx).toInt(); val x1 = max(x0 + 1, ((x + 1) * fx).toInt().coerceAtMost(w))
                var s = 0f
                for (yy in y0 until y1) for (xx in x0 until x1) s += px[yy * w + xx]
                out[y * width + x] = s / ((y1 - y0) * (x1 - x0))
            }
        }
        return Gray(width, nh, out)
    }

    /** Sobel gradient magnitude: compares structure (edges of furniture, doors, windows) rather than brightness. */
    fun gradient(): Gray {
        val out = FloatArray(w * h)
        for (y in 1 until h - 1) for (x in 1 until w - 1) {
            val gx = (this[x + 1, y - 1] + 2 * this[x + 1, y] + this[x + 1, y + 1]) - (this[x - 1, y - 1] + 2 * this[x - 1, y] + this[x - 1, y + 1])
            val gy = (this[x - 1, y + 1] + 2 * this[x, y + 1] + this[x + 1, y + 1]) - (this[x - 1, y - 1] + 2 * this[x, y - 1] + this[x + 1, y - 1])
            out[y * w + x] = sqrt(gx * gx + gy * gy)
        }
        return Gray(w, h, out)
    }

    fun sample(x: Double, y: Double): Float {
        val x0 = x.toInt(); val y0 = y.toInt()
        if (x < 0 || y < 0 || x0 >= w - 1 || y0 >= h - 1) return Float.NaN
        val fx = (x - x0).toFloat(); val fy = (y - y0).toFloat()
        val a = this[x0, y0]; val b = this[x0 + 1, y0]; val c = this[x0, y0 + 1]; val d = this[x0 + 1, y0 + 1]
        return (a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy
    }
}

/**
 * Automatic before/after alignment: finds the translation, rotation and uniform scale that map the reference
 * photo onto the after photo, so the comparison lines up without the user placing landmarks. Hypotheses come
 * from matching detected objects and from a coarse search over the whole image; each is refined and scored by
 * the correlation of edge images. Like manual landmarks it is a similarity only: no perspective warp.
 */
object AutoAlign {
    /** Below this edge correlation the photos are treated as different views and nothing is aligned. */
    const val MIN_SCORE = 0.45

    data class Result(
        /** Maps reference normalized coordinates to after normalized coordinates. */
        val refToAfter: Affine,
        val score: Double,
        val overlap: Double,
        val scale: Double,
        val degrees: Double,
        val fromObjects: Boolean,
    )

    /** Similarity in pixel units of one pyramid level: q = [a -b; b a] p + t. */
    private data class Sim(val a: Double, val b: Double, val tx: Double, val ty: Double) {
        fun x(px: Double, py: Double) = a * px - b * py + tx
        fun y(px: Double, py: Double) = b * px + a * py + ty
        fun scaled(f: Double) = Sim(a, b, tx * f, ty * f)
    }

    private class Level(val ref: Gray, val after: Gray)

    fun align(ref: Gray, after: Gray, refDets: List<Detection> = emptyList(), afterDets: List<Detection> = emptyList()): Result? {
        val ra = ref.w.toDouble() / ref.h; val aa = after.w.toDouble() / after.h
        if (abs(ra - aa) / ra > 0.05) return null  // portrait vs landscape: leave it to the user
        val levels = listOf(48, 96, 192).map { Level(ref.scaledTo(it).gradient(), after.scaledTo(it).gradient()) }
        val l0 = levels[0]

        val seeds = mutableListOf<Pair<Sim, Boolean>>()
        objectHypotheses(refDets, afterDets, ra).forEach { n -> seeds += toSim(n, l0) to true }
        coarseSearch(l0).forEach { seeds += it to false }
        if (seeds.isEmpty()) return null

        var best: Triple<Sim, Double, Boolean>? = null
        for ((seed, fromObjects) in seeds) {
            var s = refine(seed, l0, 2.0)
            var f = 1.0
            for (i in 1 until levels.size) {
                val k = levels[i].ref.w.toDouble() / levels[i - 1].ref.w
                f *= k
                s = refine(s.scaled(k), levels[i], 1.0)
            }
            val sc = score(s, levels.last())
            if (best == null || sc > best.second) best = Triple(s, sc, fromObjects)
        }
        val (sim, sc, fromObjects) = best ?: return null
        val top = levels.last()
        val ov = overlap(sim, top)
        if (sc < MIN_SCORE || ov < 0.35) return null
        val n = toNorm(sim, top)
        return Result(n, sc, ov, hypot(sim.a, sim.b), Math.toDegrees(atan2(sim.b, sim.a)), fromObjects)
    }

    private fun toNorm(s: Sim, l: Level): Affine =
        Affine.scale(1.0 / l.after.w, 1.0 / l.after.h)
            .after(Affine(s.a, s.b, -s.b, s.a, s.tx, s.ty))
            .after(Affine.scale(l.ref.w.toDouble(), l.ref.h.toDouble()))

    private fun toSim(n: Affine, l: Level): Sim {
        val m = Affine.scale(l.after.w.toDouble(), l.after.h.toDouble()).after(n).after(Affine.scale(1.0 / l.ref.w, 1.0 / l.ref.h))
        return Sim(m.a, m.b, m.tx, m.ty)
    }

    /** Normalized cross-correlation of the edge images over the overlap, damped when the overlap is small. */
    private fun score(s: Sim, l: Level, step: Int = 1): Double {
        val r = l.ref; val a = l.after
        var n = 0; var sr = 0.0; var sa = 0.0; var srr = 0.0; var saa = 0.0; var sra = 0.0
        var total = 0
        var y = 1
        while (y < r.h - 1) {
            var x = 1
            while (x < r.w - 1) {
                total++
                val v = a.sample(s.x(x.toDouble(), y.toDouble()), s.y(x.toDouble(), y.toDouble()))
                if (!v.isNaN()) {
                    val u = r[x, y].toDouble()
                    n++; sr += u; sa += v; srr += u * u; saa += v * v; sra += u * v
                }
                x += step
            }
            y += step
        }
        if (n < 20 || n < total * 0.3) return -1.0
        val cov = sra - sr * sa / n
        val vr = srr - sr * sr / n; val va = saa - sa * sa / n
        if (vr <= 1e-9 || va <= 1e-9) return -1.0
        val ncc = cov / sqrt(vr * va)
        return ncc * min(1.0, n.toDouble() / total / 0.6)
    }

    private fun overlap(s: Sim, l: Level): Double {
        var inside = 0; var total = 0
        for (y in 0 until l.ref.h step 2) for (x in 0 until l.ref.w step 2) {
            total++
            val qx = s.x(x.toDouble(), y.toDouble()); val qy = s.y(x.toDouble(), y.toDouble())
            if (qx >= 0 && qy >= 0 && qx < l.after.w && qy < l.after.h) inside++
        }
        return inside.toDouble() / total
    }

    /** Brute force over scale, a few rotations and every translation at the coarsest level; keeps distinct maxima. */
    private fun coarseSearch(l: Level): List<Sim> {
        val cxr = l.ref.w / 2.0; val cyr = l.ref.h / 2.0
        val cxa = l.after.w / 2.0; val cya = l.after.h / 2.0
        val found = mutableListOf<Pair<Sim, Double>>()
        val scales = (0..14).map { exp(ln(0.65) + it * (ln(1.55) - ln(0.65)) / 14) }
        val rx = (l.after.w * 0.35).toInt(); val ry = (l.after.h * 0.35).toInt()
        for (s in scales) for (deg in listOf(-6.0, -3.0, 0.0, 3.0, 6.0)) {
            val a = s * cos(Math.toRadians(deg)); val b = s * sin(Math.toRadians(deg))
            for (dy in -ry..ry) for (dx in -rx..rx) {
                // Centre of the reference lands at (cxa + dx, cya + dy).
                val tx = cxa + dx - (a * cxr - b * cyr); val ty = cya + dy - (b * cxr + a * cyr)
                val sim = Sim(a, b, tx, ty)
                val sc = score(sim, l, 2)
                if (sc > 0.1) found += sim to sc
            }
        }
        val picked = mutableListOf<Sim>()
        for ((sim, _) in found.sortedByDescending { it.second }) {
            if (picked.none { close(it, sim, l) }) picked += sim
            if (picked.size >= 6) break
        }
        return picked
    }

    private fun close(p: Sim, q: Sim, l: Level): Boolean {
        val x = l.ref.w / 2.0; val y = l.ref.h / 2.0
        return hypot(p.x(x, y) - q.x(x, y), p.y(x, y) - q.y(x, y)) < 3 && abs(hypot(p.a, p.b) / hypot(q.a, q.b) - 1) < 0.08
    }

    /** Coordinate descent on (a, b, tx, ty), halving the steps. */
    private fun refine(start: Sim, l: Level, tStep: Double): Sim {
        var cur = start; var curScore = score(cur, l)
        var st = tStep; var sa = 0.02
        repeat(5) {
            var improved = true
            var guard = 0
            while (improved && guard++ < 30) {
                improved = false
                for (cand in listOf(
                    cur.copy(tx = cur.tx + st), cur.copy(tx = cur.tx - st), cur.copy(ty = cur.ty + st), cur.copy(ty = cur.ty - st),
                    scaleAbout(cur, 1 + sa, l), scaleAbout(cur, 1 - sa, l), rotateAbout(cur, sa, l), rotateAbout(cur, -sa, l),
                )) {
                    val sc = score(cand, l)
                    if (sc > curScore + 1e-6) { cur = cand; curScore = sc; improved = true }
                }
            }
            st /= 2; sa /= 2
        }
        return cur
    }

    /** Changes scale while keeping where the reference centre lands. */
    private fun scaleAbout(s: Sim, f: Double, l: Level): Sim {
        val x = l.ref.w / 2.0; val y = l.ref.h / 2.0
        val qx = s.x(x, y); val qy = s.y(x, y)
        val a = s.a * f; val b = s.b * f
        return Sim(a, b, qx - (a * x - b * y), qy - (b * x + a * y))
    }

    private fun rotateAbout(s: Sim, rad: Double, l: Level): Sim {
        val x = l.ref.w / 2.0; val y = l.ref.h / 2.0
        val qx = s.x(x, y); val qy = s.y(x, y)
        val c = cos(rad); val n = sin(rad)
        val a = s.a * c - s.b * n; val b = s.a * n + s.b * c
        return Sim(a, b, qx - (a * x - b * y), qy - (b * x + a * y))
    }

    /**
     * Object hypotheses in normalized coordinates: one matched pair (scale from box size, no rotation) or two
     * matched pairs (exact similarity). Ranked by how many reference objects land on a same-class object.
     */
    internal fun objectHypotheses(ref: List<Detection>, after: List<Detection>, aspect: Double): List<Affine> {
        if (ref.isEmpty() || after.isEmpty()) return emptyList()
        val r = ref.sortedByDescending { it.score }.take(30)
        val a = after.sortedByDescending { it.score }.take(30)
        fun iso(b: Box) = doubleArrayOf(b.cx * aspect, b.cy)
        fun size(b: Box) = sqrt(b.w * aspect * b.h)
        val hyps = mutableListOf<Pair<DoubleArray, Int>>()  // (a, b, tx, ty) in iso coords
        fun inliers(h: DoubleArray): Int {
            val s = hypot(h[0], h[1])
            var n = 0
            for (d in r) {
                val p = iso(d.box)
                val qx = h[0] * p[0] - h[1] * p[1] + h[2]; val qy = h[1] * p[0] + h[0] * p[1] + h[3]
                val want = size(d.box) * s
                if (a.any { e -> e.label == d.label && hypot(iso(e.box)[0] - qx, iso(e.box)[1] - qy) < 0.5 * want && size(e.box) / want in 0.6..1.6 }) n++
            }
            return n
        }
        for (d in r) for (e in a) if (d.label == e.label) {
            val s = size(e.box) / size(d.box)
            if (s !in 0.5..2.0) continue
            val p = iso(d.box); val q = iso(e.box)
            val h = doubleArrayOf(s, 0.0, q[0] - s * p[0], q[1] - s * p[1])
            hyps += h to inliers(h)
        }
        for (i in r.indices) for (j in i + 1 until r.size) {
            val p1 = iso(r[i].box); val p2 = iso(r[j].box)
            val dp = hypot(p2[0] - p1[0], p2[1] - p1[1])
            if (dp < 0.08) continue
            for (e1 in a) if (e1.label == r[i].label) for (e2 in a) if (e2 !== e1 && e2.label == r[j].label) {
                val q1 = iso(e1.box); val q2 = iso(e2.box)
                // Complex-number similarity: z' = m z + t.
                val pxv = p2[0] - p1[0]; val pyv = p2[1] - p1[1]; val qxv = q2[0] - q1[0]; val qyv = q2[1] - q1[1]
                val den = pxv * pxv + pyv * pyv
                val ma = (qxv * pxv + qyv * pyv) / den; val mb = (qyv * pxv - qxv * pyv) / den
                val s = hypot(ma, mb)
                if (s !in 0.5..2.0 || abs(atan2(mb, ma)) > Math.toRadians(12.0)) continue
                val sizeRatio = (size(e1.box) / size(r[i].box) + size(e2.box) / size(r[j].box)) / 2
                if (abs(sizeRatio / s - 1) > 0.35) continue
                val h = doubleArrayOf(ma, mb, q1[0] - (ma * p1[0] - mb * p1[1]), q1[1] - (mb * p1[0] + ma * p1[1]))
                hyps += h to inliers(h)
            }
        }
        val minIn = if (r.size >= 3) 2 else 1
        return hyps.filter { it.second >= minIn }.sortedByDescending { it.second }
            .fold(mutableListOf<DoubleArray>()) { acc, (h, _) ->
                if (acc.size < 8 && acc.none { o -> abs(o[2] - h[2]) < 0.03 && abs(o[3] - h[3]) < 0.03 && abs(hypot(o[0], o[1]) / hypot(h[0], h[1]) - 1) < 0.05 }) acc += h
                acc
            }
            .map { h -> Affine.scale(1.0 / aspect, 1.0).after(Affine(h[0], h[1], -h[1], h[0], h[2], h[3])).after(Affine.scale(aspect, 1.0)) }
    }

    /**
     * Turns the transform into three landmark pairs so the existing comparison (and the user) can work with it:
     * the user sees the points and can still drag them. Points are picked well apart and inside both photos.
     */
    fun landmarks(m: Affine): List<LandmarkPair> {
        val grid = listOf(0.2, 0.35, 0.5, 0.65, 0.8)
        val cands = grid.flatMap { x -> grid.map { y -> x to y } }
            .map { (x, y) -> Triple(x, y, m.map(dev.tmp.handback.domain.geometry.Pt(x, y))) }
            .filter { (_, _, q) -> q.x in 0.03..0.97 && q.y in 0.03..0.97 }
        if (cands.size < 3) return emptyList()
        var best: List<Triple<Double, Double, dev.tmp.handback.domain.geometry.Pt>> = emptyList(); var bestArea = -1.0
        for (i in cands.indices) for (j in i + 1 until cands.size) for (k in j + 1 until cands.size) {
            val p = cands[i]; val q = cands[j]; val r = cands[k]
            val area = abs((q.first - p.first) * (r.second - p.second) - (r.first - p.first) * (q.second - p.second))
            if (area > bestArea) { bestArea = area; best = listOf(p, q, r) }
        }
        return best.map { (x, y, q) -> LandmarkPair(x, y, q.x, q.y) }
    }
}
