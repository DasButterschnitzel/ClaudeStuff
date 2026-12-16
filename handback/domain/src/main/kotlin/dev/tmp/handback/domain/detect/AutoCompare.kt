package dev.tmp.handback.domain.detect

import dev.tmp.handback.domain.geometry.Affine
import dev.tmp.handback.domain.geometry.Pt
import dev.tmp.handback.domain.model.ItemKind
import dev.tmp.handback.domain.model.JobState
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Suggestions from one after photo of one angle. Nothing here is a verification: the detector can miss or invent
 * things, so every suggestion is shown to the user and only their confirmation changes a count.
 */
object AutoCompare {

    enum class Kind {
        /** Counted objects of the item's class in its area: suggests raising "returned" to [Finding.seen]. */
        SEEN,
        /** Fewer seen than already marked as returned: shown, never applied automatically. */
        FEWER_THAN_MARKED,
        /** An item without a detector class whose area looks unchanged. A hint, not pre-selected. */
        LOOKS_UNCHANGED,
        /** An item without a detector class whose area looks changed. */
        LOOKS_CHANGED,
    }

    data class Finding(
        val itemId: String,
        val kind: Kind,
        /** Estimated objects of the class in the item's area (SEEN / FEWER_THAN_MARKED), else 0. */
        val seen: Int,
        /** Returned count the user would get by accepting; equals the current value for hints. */
        val suggestedReturned: Int,
        /** Where they were seen, in after-photo coordinates. */
        val boxes: List<Box>,
        /** Pre-selected in the review sheet. */
        val preselect: Boolean,
    )

    data class Report(val findings: List<Finding>, val changes: List<Box>, val unmatched: List<Detection>)

    fun compare(
        state: JobState,
        viewId: String,
        refToAfter: Affine,
        afterDets: List<Detection>,
        changeMap: ChangeMap?,
        refDets: List<Detection> = emptyList(),
    ): Report {
        val view = state.views[viewId] ?: return Report(emptyList(), emptyList(), afterDets)
        val anchors = state.anchorsOnView(viewId).filter { it.revision == view.current.revision }
        val used = BooleanArray(afterDets.size)
        val findings = mutableListOf<Finding>()
        val items = anchors.mapNotNull { a -> state.items[a.itemId]?.takeIf { !it.removed && it.kind == ItemKind.PHYSICAL }?.let { it to a } }
            .groupBy({ it.first }, { it.second })
            .entries.sortedBy { it.key.number }
        // Detected items first, so a class item claims its objects before anything else is judged.
        for ((item, its) in items.filter { it.key.detect != null }) {
            val label = item.detect!!
            val refAreas = its.map { a -> (a.region?.let { Box.of(it) } ?: around(a.x, a.y)).grow(0.12) }
            val areas = refAreas.map { mapBox(it, refToAfter) }
            val hits = afterDets.indices.filter { i ->
                !used[i] && afterDets[i].label == label && areas.any { it.contains(afterDets[i].box.cx, afterDets[i].box.cy) }
            }
            hits.forEach { used[it] = true }
            // The detector misses objects hidden behind others the same way in both photos, so the after count is
            // scaled by how many of the required objects it found in the reference photo.
            val refSeen = refDets.count { d -> d.label == label && refAreas.any { it.contains(d.box.cx, d.box.cy) } }
            val est = if (refSeen > 0 && refSeen < item.counts.required) (hits.size.toDouble() * item.counts.required / refSeen + 1e-9).toInt() else hits.size  // rounded down
            val seen = min(est, item.counts.required - item.counts.blocked)
            val boxes = hits.map { afterDets[it].box }
            findings += when {
                seen > item.counts.returned -> Finding(item.id, Kind.SEEN, seen, seen, boxes, preselect = true)
                seen < item.counts.returned -> Finding(item.id, Kind.FEWER_THAN_MARKED, seen, item.counts.returned, boxes, preselect = false)
                else -> continue
            }
        }
        if (changeMap != null) for ((item, its) in items.filter { it.key.detect == null && it.key.counts.pending > 0 }) {
            val change = its.maxOf { a -> changeMap.changeIn(a.region?.let { Box.of(it) } ?: around(a.x, a.y)) }
            if (change.isNaN()) continue
            findings += if (change < 0.25) Finding(item.id, Kind.LOOKS_UNCHANGED, 0, item.counts.returned, emptyList(), preselect = false)
            else Finding(item.id, Kind.LOOKS_CHANGED, 0, item.counts.returned, emptyList(), preselect = false)
        }
        val unmatched = afterDets.filterIndexed { i, _ -> !used[i] }
        return Report(findings, changeMap?.regions().orEmpty(), unmatched)
    }

    private fun around(x: Double, y: Double) = Box(x - 0.05, y - 0.05, x + 0.05, y + 0.05)

    fun mapBox(b: Box, m: Affine): Box {
        val ps = listOf(Pt(b.l, b.t), Pt(b.r, b.t), Pt(b.l, b.b), Pt(b.r, b.b)).map { m.map(it) }
        return Box(ps.minOf { it.x }, ps.minOf { it.y }, ps.maxOf { it.x }, ps.maxOf { it.y })
    }
}

/**
 * Where the after photo differs from the reference, block by block on edge images, after alignment.
 * Catches what the detector has no class for (a flip chart that is gone, a box left behind).
 */
class ChangeMap private constructor(private val cols: Int, private val rows: Int, private val change: FloatArray) {

    /** Mean change (0 same … 1 different) of the blocks under [b] (reference coordinates); NaN outside the overlap. */
    fun changeIn(b: Box): Double {
        var s = 0.0; var n = 0
        val c0 = (b.l * cols).toInt().coerceIn(0, cols - 1); val c1 = (b.r * cols).toInt().coerceIn(0, cols - 1)
        val r0 = (b.t * rows).toInt().coerceIn(0, rows - 1); val r1 = (b.b * rows).toInt().coerceIn(0, rows - 1)
        for (r in r0..r1) for (c in c0..c1) { val v = change[r * cols + c]; if (!v.isNaN()) { s += v; n++ } }
        return if (n == 0) Double.NaN else s / n
    }

    /** Connected groups of strongly changed blocks (at least two), as reference-coordinate boxes. */
    fun regions(threshold: Float = 0.6f): List<Box> {
        val seen = BooleanArray(cols * rows)
        val out = mutableListOf<Box>()
        for (start in change.indices) {
            if (seen[start] || !(change[start] >= threshold)) continue
            val stack = ArrayDeque(listOf(start)); seen[start] = true
            var c0 = cols; var c1 = -1; var r0 = rows; var r1 = -1; var n = 0
            while (stack.isNotEmpty()) {
                val i = stack.removeLast(); n++
                val c = i % cols; val r = i / cols
                c0 = min(c0, c); c1 = max(c1, c); r0 = min(r0, r); r1 = max(r1, r)
                for ((dc, dr) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) {
                    val nc = c + dc; val nr = r + dr
                    if (nc in 0 until cols && nr in 0 until rows) {
                        val j = nr * cols + nc
                        if (!seen[j] && change[j] >= threshold) { seen[j] = true; stack.addLast(j) }
                    }
                }
            }
            if (n >= 2) out += Box(c0.toDouble() / cols, r0.toDouble() / rows, (c1 + 1.0) / cols, (r1 + 1.0) / rows)
        }
        return out.sortedByDescending { it.area }
    }

    companion object {
        /**
         * [refToAfter] from [AutoAlign]. Blocks where neither photo has structure (bare wall, floor) count as
         * unchanged; a block where one photo has structure and the other has none counts as changed.
         */
        fun of(ref: Gray, after: Gray, refToAfter: Affine, width: Int = 160, cols: Int = 20): ChangeMap {
            val r = ref.scaledTo(width).gradient(); val a = after.scaledTo(width).gradient()
            val rows = max(1, (cols * r.h.toDouble() / r.w).toInt())
            val bw = r.w.toDouble() / cols; val bh = r.h.toDouble() / rows
            val energy = r.px.average().toFloat().coerceAtLeast(1e-4f)
            val out = FloatArray(cols * rows) { Float.NaN }
            for (br in 0 until rows) for (bc in 0 until cols) {
                var n = 0; var sr = 0.0; var sa = 0.0; var srr = 0.0; var saa = 0.0; var sra = 0.0; var total = 0
                for (y in (br * bh).toInt() until ((br + 1) * bh).toInt()) for (x in (bc * bw).toInt() until ((bc + 1) * bw).toInt()) {
                    total++
                    val q = refToAfter.map(Pt((x + 0.5) / r.w, (y + 0.5) / r.h))
                    val v = a.sample(q.x * a.w - 0.5, q.y * a.h - 0.5)
                    if (v.isNaN()) continue
                    val u = r[x, y].toDouble()
                    n++; sr += u; sa += v; srr += u * u; saa += v * v; sra += u * v
                }
                if (n < total * 0.7 || n < 4) continue
                val mr = sr / n; val ma = sa / n
                val textured = 1.5 * energy
                val rTex = mr > textured; val aTex = ma > textured
                out[br * cols + bc] = when {
                    !rTex && !aTex -> 0f
                    rTex != aTex -> (abs01(mr - ma) / max(mr, ma)).toFloat().coerceIn(0.6f, 1f)
                    else -> {
                        val vr = srr - sr * sr / n; val va = saa - sa * sa / n
                        if (vr <= 1e-9 || va <= 1e-9) 0f
                        else ((1 - (sra - sr * sa / n) / sqrt(vr * va)) / 1.4).toFloat().coerceIn(0f, 1f)
                    }
                }
            }
            return ChangeMap(cols, rows, out)
        }

        private fun abs01(v: Double) = if (v < 0) -v else v
    }
}
