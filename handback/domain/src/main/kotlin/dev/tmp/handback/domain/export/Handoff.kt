package dev.tmp.handback.domain.export

import dev.tmp.handback.domain.model.ItemKind
import dev.tmp.handback.domain.model.JobState
import dev.tmp.handback.domain.query.JobStatus
import dev.tmp.handback.domain.query.Queries
import dev.tmp.handback.domain.query.Summary

/** One checklist line. Private notes never enter this model, so no export can leak them. */
data class HLine(
    val itemId: String,
    val number: Int,
    val label: String,
    val kind: ItemKind,
    val required: Int,
    val returned: Int,
    val blocked: Int,
    val pending: Int,
    val destNote: String,
    val sourceNote: String,
    val boxNote: String,
    val blockReasons: List<String>,
    val sharedNotes: List<String>,
    val hostReview: Boolean,
    val groupNumber: Int?,
    /** View ids that carry a pin for this item, in restore order. */
    val pinnedViews: List<String>,
)

data class HZone(val zoneId: String?, val name: String?, val lines: List<HLine>)
data class HRoom(val roomId: String?, val name: String?, val zones: List<HZone>)

data class Handoff(
    val title: String,
    val summary: Summary,
    /** Draft only while something is still left to do (or the job is empty). */
    val draft: Boolean,
    val rooms: List<HRoom>,
    val exceptions: List<HLine>,
    val hostReview: List<HLine>,
)

object HandoffBuilder {
    fun build(s: JobState): Handoff {
        val sum = Queries.summary(s)
        val ordered = Queries.restoreList(s, Queries.Filter.ALL)
        fun line(it: dev.tmp.handback.domain.model.Item) = HLine(
            it.id, it.number, it.label, it.kind, it.counts.required, it.counts.returned, it.counts.blocked, it.counts.pending,
            it.destNote, it.sourceNote, it.boxNote, it.blockReasons, it.notes.filter { n -> !n.private }.map { n -> n.text },
            it.hostReview, it.groupId?.let { g -> s.groups[g]?.number },
            s.anchorsOf(it.id).filter { a -> s.views[a.viewId]?.removed == false }.map { a -> a.viewId }.distinct(),
        )
        val rooms = ordered.groupBy { it.destRoomId }.let { byRoom ->
            val order = s.liveRooms.map { it.id as String? } + listOf(null)
            order.filter { byRoom.containsKey(it) }.map { rid ->
                val items = byRoom.getValue(rid)
                val zones = items.groupBy { it.destZoneId }.map { (zid, list) -> HZone(zid, zid?.let { s.zones[it]?.name }, list.map(::line)) }
                HRoom(rid, rid?.let { s.rooms[it]?.name }, zones)
            }
        }
        val all = ordered.map(::line)
        val draft = sum.status == JobStatus.EMPTY || sum.left > 0
        return Handoff(s.title, sum, draft, rooms, all.filter { it.blocked > 0 }, all.filter { it.hostReview })
    }
}

/** Localized wording supplied by the platform (Android resources). All arguments are already formatted. */
interface HandoffStrings {
    fun heading(title: String): String
    fun status(status: JobStatus): String
    fun draftNotice(left: Int): String
    fun totals(s: Summary): String
    fun tasks(s: Summary): String?
    fun room(name: String?): String
    fun zone(name: String): String
    fun line(l: HLine): String
    fun destination(note: String): String
    fun nowAt(note: String): String
    fun inBox(note: String): String
    fun blocked(l: HLine): String
    fun note(text: String): String
    fun exceptionsHeading(): String
    fun hostReviewHeading(): String
    fun footer(): String
}

object Bidi {
    private const val FSI = '\u2068'
    private const val PDI = '\u2069'

    /** True for characters of right-to-left scripts (Hebrew, Arabic, Syriac, Thaana, N'Ko and their presentation forms). */
    fun isRtl(c: Char): Boolean = c in '\u0590'..'\u08FF' || c in '\uFB1D'..'\uFDFF' || c in '\uFE70'..'\uFEFF'

    /**
     * First-strong isolate around user text so mixed-direction names don't reorder surrounding punctuation.
     * Needed only when right-to-left text is involved; pure left-to-right text stays free of invisible marks,
     * which some older messaging apps draw as boxes.
     */
    fun isolate(s: String, rtlContext: Boolean = false): String =
        if (rtlContext || s.any(::isRtl)) "$FSI$s$PDI" else s
}

/** Privacy-first plain text: no photos, no private notes, no device data. Readable without the app. */
object TextSummary {
    fun format(h: Handoff, t: HandoffStrings): String = buildString {
        appendLine(t.heading(h.title))
        appendLine(t.status(h.summary.status))
        if (h.draft) appendLine(t.draftNotice(h.summary.left))
        appendLine(t.totals(h.summary))
        t.tasks(h.summary)?.let { appendLine(it) }
        for (r in h.rooms) {
            appendLine()
            appendLine(t.room(r.name))
            for (z in r.zones) {
                if (z.name != null) appendLine("  " + t.zone(z.name))
                for (l in z.lines) {
                    appendLine("  " + t.line(l))
                    if (l.destNote.isNotEmpty()) appendLine("      " + t.destination(l.destNote))
                    if (l.sourceNote.isNotEmpty()) appendLine("      " + t.nowAt(l.sourceNote))
                    if (l.boxNote.isNotEmpty()) appendLine("      " + t.inBox(l.boxNote))
                    if (l.blocked > 0) appendLine("      " + t.blocked(l))
                    for (n in l.sharedNotes) appendLine("      " + t.note(n))
                }
            }
        }
        if (h.exceptions.isNotEmpty()) {
            appendLine(); appendLine(t.exceptionsHeading())
            for (l in h.exceptions) appendLine("  " + t.blocked(l))
        }
        if (h.hostReview.isNotEmpty()) {
            appendLine(); appendLine(t.hostReviewHeading())
            for (l in h.hostReview) appendLine("  " + t.line(l))
        }
        appendLine(); append(t.footer())
    }
}
