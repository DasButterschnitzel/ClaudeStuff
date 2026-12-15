package dev.tmp.handback.domain.query

import dev.tmp.handback.domain.model.Closure
import dev.tmp.handback.domain.model.Item
import dev.tmp.handback.domain.model.ItemKind
import dev.tmp.handback.domain.model.JobState
import java.text.Normalizer

/** Overall state used everywhere a status is shown. EMPTY never displays a percentage. */
enum class JobStatus { EMPTY, STILL_OPEN, READY_ALL_RETURNED, READY_WITH_EXCEPTIONS, CLOSED_ALL_RETURNED, CLOSED_WITH_EXCEPTIONS }

data class Summary(
    val unitsRequired: Int,
    val unitsReturned: Int,
    val unitsBlocked: Int,
    val unitsPending: Int,
    val tasksTotal: Int,
    val tasksDone: Int,
    val tasksBlocked: Int,
    val tasksOpen: Int,
    val itemsWithPending: Int,
    val itemsBlocked: Int,
    val hostReview: Int,
    val status: JobStatus,
) {
    /** Physical units plus open tasks: the single "N left" number. */
    val left: Int get() = unitsPending + tasksOpen
    /** Percent of physical units returned, or null when there is nothing to count. Never 100 for an empty job. */
    val percentReturned: Int? get() = if (unitsRequired == 0) null else (unitsReturned * 100) / unitsRequired
}

object Queries {

    fun summary(s: JobState): Summary {
        val live = s.liveItems
        val phys = live.filter { it.kind == ItemKind.PHYSICAL }
        val tasks = live.filter { it.kind == ItemKind.TASK }
        val req = phys.sumOf { it.counts.required }
        val ret = phys.sumOf { it.counts.returned }
        val blk = phys.sumOf { it.counts.blocked }
        val pend = phys.sumOf { it.counts.pending }
        val tDone = tasks.count { it.counts.returned == 1 }
        val tBlocked = tasks.count { it.counts.blocked == 1 }
        val tOpen = tasks.count { it.counts.pending == 1 }
        val anyBlocked = blk + tBlocked > 0
        val status = when {
            live.isEmpty() -> JobStatus.EMPTY
            s.closure == Closure.CLOSED_ALL_RETURNED -> JobStatus.CLOSED_ALL_RETURNED
            s.closure == Closure.CLOSED_WITH_EXCEPTIONS -> JobStatus.CLOSED_WITH_EXCEPTIONS
            pend + tOpen > 0 -> JobStatus.STILL_OPEN
            anyBlocked -> JobStatus.READY_WITH_EXCEPTIONS
            else -> JobStatus.READY_ALL_RETURNED
        }
        return Summary(req, ret, blk, pend, tasks.size, tDone, tBlocked, tOpen,
            live.count { it.counts.pending > 0 }, live.count { it.counts.blocked > 0 }, live.count { it.hostReview }, status)
    }

    data class RoomSummary(val roomId: String?, val left: Int, val blocked: Int, val done: Int, val total: Int)

    fun roomSummaries(s: JobState): List<RoomSummary> {
        val byRoom = s.liveItems.groupBy { it.destRoomId }
        val ordered = s.liveRooms.map { it.id as String? } + (if (byRoom.containsKey(null)) listOf(null) else emptyList())
        return ordered.map { rid ->
            val items = byRoom[rid].orEmpty()
            RoomSummary(rid, items.sumOf { it.counts.pending }, items.sumOf { it.counts.blocked }, items.sumOf { it.counts.returned }, items.sumOf { it.counts.required })
        }
    }

    enum class Filter { OUTSTANDING, BLOCKED, ALL }

    /**
     * Restore order: destination room order, then zone order, then item number. Items without a destination
     * come last. OUTSTANDING lists pending work; BLOCKED lists exceptions; ALL keeps finished items visible.
     */
    fun restoreList(s: JobState, filter: Filter): List<Item> {
        val roomOrder = s.liveRooms.mapIndexed { i, r -> r.id to i }.toMap()
        val zoneOrder = s.zones.values.associate { it.id to it.order }
        return s.liveItems
            .filter {
                when (filter) {
                    Filter.OUTSTANDING -> it.counts.pending > 0
                    Filter.BLOCKED -> it.counts.blocked > 0
                    Filter.ALL -> true
                }
            }
            .sortedWith(compareBy<Item>(
                { roomOrder[it.destRoomId] ?: Int.MAX_VALUE },
                { it.destZoneId?.let { z -> zoneOrder[z] } ?: Int.MAX_VALUE },
                { it.number },
            ))
    }

    fun fold(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase().trim()

    /** Search by label, destination, temporary notes, item number ("12" or "#12"), room or zone name. */
    fun search(s: JobState, query: String): List<Item> {
        val q = fold(query)
        if (q.isEmpty()) return emptyList()
        val number = q.removePrefix("#").toIntOrNull()
        return s.liveItems.filter { item ->
            if (number != null && item.number == number) return@filter true
            val hay = listOf(
                item.label, item.destNote, item.sourceNote, item.boxNote,
                item.destRoomId?.let { s.rooms[it]?.name }.orEmpty(),
                item.destZoneId?.let { s.zones[it]?.name }.orEmpty(),
            ).joinToString(" ") { fold(it) }
            q.split(Regex("\\s+")).all { token -> hay.contains(token) }
        }
    }

    /** Existing items in the same destination room whose label is the same or one edit away. */
    fun likelyDuplicates(s: JobState, label: String, destRoomId: String?): List<Item> {
        val f = fold(label)
        if (f.isEmpty()) return emptyList()
        return s.liveItems.filter { it.destRoomId == destRoomId && it.kind == ItemKind.PHYSICAL }.filter {
            val g = fold(it.label)
            g == f || (f.length >= 5 && g.length >= 5 && levenshtein(f, g) <= 1)
        }
    }

    fun levenshtein(a: String, b: String): Int {
        val prev = IntArray(b.length + 1) { it }
        val cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            }
            System.arraycopy(cur, 0, prev, 0, cur.size)
        }
        return prev[b.length]
    }

    sealed class Issue(val code: String) {
        data class RoomWithoutPhoto(val roomId: String) : Issue("room_no_photo")
        data class ViewWithoutLabel(val viewId: String) : Issue("view_no_label")
        data class ItemWithoutPlace(val itemId: String) : Issue("item_no_place")
        data class AnchorNeedsRemap(val anchorId: String, val itemId: String) : Issue("anchor_remap")
        data class PossibleDuplicate(val itemId: String, val otherId: String) : Issue("duplicate")
        data object NoRooms : Issue("no_rooms")
        data object NoItems : Issue("no_items")
    }

    /**
     * "Before we start" check: unnamed or uncaptured areas, items with no destination, pins that need remapping,
     * likely duplicates. A photo-free task is fine on its own: it never implies a photo proves completion.
     */
    fun beforeWeStart(s: JobState): List<Issue> {
        val out = ArrayList<Issue>()
        if (s.liveRooms.isEmpty()) out += Issue.NoRooms
        if (s.liveItems.isEmpty()) out += Issue.NoItems
        for (r in s.liveRooms) {
            val hasPhysical = s.liveItems.any { it.destRoomId == r.id && it.kind == ItemKind.PHYSICAL }
            if (s.viewsOf(r.id).isEmpty() && hasPhysical) out += Issue.RoomWithoutPhoto(r.id)
            for (v in s.viewsOf(r.id)) if (v.label.isBlank()) out += Issue.ViewWithoutLabel(v.id)
        }
        for (it in s.liveItems) {
            if (it.kind == ItemKind.PHYSICAL && it.destRoomId == null && it.destNote.isBlank() && s.anchorsOf(it.id).isEmpty()) out += Issue.ItemWithoutPlace(it.id)
        }
        for (a in s.anchors.values) if (!a.removed && a.needsRemap && s.items[a.itemId]?.removed == false) out += Issue.AnchorNeedsRemap(a.id, a.itemId)
        val seen = HashSet<String>()
        for (it in s.liveItems) {
            for (d in likelyDuplicates(s, it.label, it.destRoomId)) {
                if (d.id != it.id && seen.add(listOf(it.id, d.id).sorted().joinToString())) out += Issue.PossibleDuplicate(it.id, d.id)
            }
        }
        return out
    }
}
