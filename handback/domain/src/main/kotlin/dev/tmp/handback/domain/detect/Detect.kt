package dev.tmp.handback.domain.detect

import dev.tmp.handback.domain.model.NRect
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Axis-aligned box in normalized upright image coordinates. Unlike [NRect] it may be degenerate while computing. */
data class Box(val l: Double, val t: Double, val r: Double, val b: Double) {
    val w get() = r - l
    val h get() = b - t
    val cx get() = (l + r) / 2
    val cy get() = (t + b) / 2
    val area get() = max(0.0, w) * max(0.0, h)
    fun inter(o: Box) = max(0.0, min(r, o.r) - max(l, o.l)) * max(0.0, min(b, o.b) - max(t, o.t))
    fun iou(o: Box): Double { val i = inter(o); val u = area + o.area - i; return if (u <= 0) 0.0 else i / u }
    fun union(o: Box) = Box(min(l, o.l), min(t, o.t), max(r, o.r), max(b, o.b))
    fun contains(x: Double, y: Double) = x in l..r && y in t..b
    fun grow(f: Double) = Box(l - w * f, t - h * f, r + w * f, b + h * f)
    fun clamp() = Box(l.coerceIn(0.0, 1.0), t.coerceIn(0.0, 1.0), r.coerceIn(0.0, 1.0), b.coerceIn(0.0, 1.0))
    /** Maps a box from a tile back to the full image. */
    fun inTile(tile: Box) = Box(tile.l + l * tile.w, tile.t + t * tile.h, tile.l + r * tile.w, tile.t + b * tile.h)
    fun toNRect(): NRect? = clamp().let { c -> if (c.r - c.l > 1e-4 && c.b - c.t > 1e-4) NRect(c.l, c.t, c.r, c.b) else null }

    companion object { fun of(n: NRect) = Box(n.l, n.t, n.r, n.b) }
}

/** One detector hit; [label] is the detector's English class name ("chair"). */
data class Detection(val label: String, val score: Double, val box: Box)

/**
 * The detector classes the app offers. A general object detector also knows people, vehicles, animals and food;
 * those are never proposed. Everything else the detector misses is covered by the change map instead.
 */
object Catalog {
    val LABELS = listOf(
        "chair", "bench", "couch", "dining table", "bed", "potted plant", "tv", "laptop", "keyboard", "clock",
        "vase", "book", "bottle", "wine glass", "cup", "bowl", "microwave", "suitcase", "backpack", "umbrella",
    )
    /** Movable furniture that is usually what was borrowed or rearranged; other classes start unticked. */
    val FURNITURE = setOf("chair", "bench", "couch", "dining table", "potted plant")
    fun offered(label: String) = label in LABELS
    /** Resource key of the localized item name, e.g. "det_dining_table". */
    fun key(label: String) = "det_" + label.replace(' ', '_')
}

/**
 * The detector sees a small square; far chairs in a hall are only a few pixels there. The image is therefore also
 * run in overlapping tiles and the hits are merged. Deterministic, so the same photo gives the same proposals.
 */
object Tiling {
    const val OVERLAP = 0.2
    fun tiles(width: Int, height: Int): List<Box> {
        val landscape = width >= height
        val cols = if (landscape) 3 else 2
        val rows = if (landscape) 2 else 3
        val tw = 1.0 / (cols - (cols - 1) * OVERLAP)
        val th = 1.0 / (rows - (rows - 1) * OVERLAP)
        val out = mutableListOf(Box(0.0, 0.0, 1.0, 1.0))
        for (r in 0 until rows) for (c in 0 until cols) {
            val l = c * tw * (1 - OVERLAP); val t = r * th * (1 - OVERLAP)
            out += Box(l, t, min(1.0, l + tw), min(1.0, t + th))
        }
        return out
    }
}

object Merge {
    const val MIN_SCORE = 0.30
    const val IOU = 0.5
    const val CONTAIN = 0.75

    /**
     * Class-wise suppression over the full-image and tile hits. A box cut by a tile border is mostly inside the
     * whole-object box, so for cut boxes containment counts as a duplicate too. Uncut boxes only merge on overlap:
     * a chair in the back row sits inside the box of the chair in front of it and is still a chair of its own.
     */
    fun merge(raw: List<Detection>, tiles: List<Box> = emptyList(), minScore: Double = MIN_SCORE): List<Detection> {
        val xs = tiles.flatMap { listOf(it.l, it.r) }.filter { it > 0.001 && it < 0.999 }
        val ys = tiles.flatMap { listOf(it.t, it.b) }.filter { it > 0.001 && it < 0.999 }
        fun cut(b: Box) = xs.any { abs(b.l - it) < 0.01 || abs(b.r - it) < 0.01 } || ys.any { abs(b.t - it) < 0.01 || abs(b.b - it) < 0.01 }
        val kept = mutableListOf<Detection>()
        for (d in raw.filter { Catalog.offered(it.label) && it.score >= minScore }.sortedByDescending { it.score }) {
            val box = d.box.clamp()
            if (box.area <= 0) continue
            val dup = kept.any { k -> k.label == d.label && (k.box.iou(box) > IOU || (cut(box) && k.box.inter(box) / box.area > CONTAIN)) }
            if (!dup) kept += d.copy(box = box)
        }
        return kept
    }
}

/** A proposed item: one class on one photo, with every instance box. */
data class Proposal(val label: String, val boxes: List<Box>, val bestScore: Double = 1.0) {
    val count get() = boxes.size
    /** Ticked in the review sheet: furniture the detector is fairly sure about. */
    val preselect get() = label in Catalog.FURNITURE && bestScore >= 0.5
    val region: Box get() = boxes.reduce { a, b -> a.union(b) }
    /** Pin on the instance nearest the middle of the group, so the marker sits on a real object. */
    val anchor: Box get() {
        val mx = boxes.sumOf { it.cx } / count; val my = boxes.sumOf { it.cy } / count
        return boxes.minBy { (it.cx - mx) * (it.cx - mx) + (it.cy - my) * (it.cy - my) }
    }
}

object Proposals {
    fun of(merged: List<Detection>): List<Proposal> =
        merged.groupBy { it.label }
            .map { (label, ds) -> Proposal(label, ds.sortedWith(compareBy({ it.box.cy }, { it.box.cx })).map { it.box }, ds.maxOf { it.score }) }
            .sortedWith(compareByDescending<Proposal> { it.count }.thenBy { Catalog.LABELS.indexOf(it.label) })
}
