package dev.tmp.handback.domain.engine

import dev.tmp.handback.domain.event.AfterPhotoAdded
import dev.tmp.handback.domain.event.AfterPhotoRemoved
import dev.tmp.handback.domain.event.AnchorMoved
import dev.tmp.handback.domain.event.AnchorPlaced
import dev.tmp.handback.domain.event.AnchorRemoved
import dev.tmp.handback.domain.event.BundleCreated
import dev.tmp.handback.domain.event.BundleRemoved
import dev.tmp.handback.domain.event.CloseMode
import dev.tmp.handback.domain.event.CountChanged
import dev.tmp.handback.domain.event.CountOp
import dev.tmp.handback.domain.event.Event
import dev.tmp.handback.domain.event.HostReviewSet
import dev.tmp.handback.domain.event.ItemAdded
import dev.tmp.handback.domain.event.ItemEdited
import dev.tmp.handback.domain.event.ItemField
import dev.tmp.handback.domain.event.ItemRemoved
import dev.tmp.handback.domain.event.ItemSplit
import dev.tmp.handback.domain.event.ItemUnsplit
import dev.tmp.handback.domain.event.JobClosed
import dev.tmp.handback.domain.event.JobCreated
import dev.tmp.handback.domain.event.JobRenamed
import dev.tmp.handback.domain.event.JobReopened
import dev.tmp.handback.domain.event.LandmarksSet
import dev.tmp.handback.domain.event.NoteAdded
import dev.tmp.handback.domain.event.NoteRemoved
import dev.tmp.handback.domain.event.PrivacySet
import dev.tmp.handback.domain.event.QuantityChanged
import dev.tmp.handback.domain.event.RoomAdded
import dev.tmp.handback.domain.event.RoomRemoved
import dev.tmp.handback.domain.event.RoomRenamed
import dev.tmp.handback.domain.event.ViewAdded
import dev.tmp.handback.domain.event.ViewRelabeled
import dev.tmp.handback.domain.event.ViewRemoved
import dev.tmp.handback.domain.event.ViewReplaced
import dev.tmp.handback.domain.event.ViewReplacementReverted
import dev.tmp.handback.domain.event.ZoneAdded
import dev.tmp.handback.domain.event.ZoneRemoved
import dev.tmp.handback.domain.event.ZoneRenamed
import dev.tmp.handback.domain.model.AfterPhoto
import dev.tmp.handback.domain.model.Anchor
import dev.tmp.handback.domain.model.Bundle
import dev.tmp.handback.domain.model.Closure
import dev.tmp.handback.domain.model.Counts
import dev.tmp.handback.domain.model.Item
import dev.tmp.handback.domain.model.ItemGroup
import dev.tmp.handback.domain.model.ItemKind
import dev.tmp.handback.domain.model.JobState
import dev.tmp.handback.domain.model.Note
import dev.tmp.handback.domain.model.RefView
import dev.tmp.handback.domain.model.Room
import dev.tmp.handback.domain.model.ViewRevision
import dev.tmp.handback.domain.model.Zone

/** Typed, locale-neutral domain errors. The UI maps codes to translated messages. */
sealed class DomainError(val code: String) {
    data object NotCreated : DomainError("not_created")
    data object AlreadyCreated : DomainError("already_created")
    data object JobIsClosed : DomainError("job_closed")
    data object JobIsOpen : DomainError("job_open")
    data class NotFound(val what: String, val id: String) : DomainError("not_found")
    data object BlankName : DomainError("blank_name")
    data class InvalidQuantity(val qty: Int) : DomainError("invalid_quantity")
    /** Asked to move more units than are available in the source bucket. */
    data class NotEnough(val available: Int, val asked: Int) : DomainError("not_enough")
    /** New required quantity is below what is already returned or blocked. */
    data class BelowAccounted(val accounted: Int, val asked: Int) : DomainError("below_accounted")
    data object TaskQuantity : DomainError("task_quantity")
    data object SplitSumMismatch : DomainError("split_sum")
    data object SplitHasCounts : DomainError("split_has_counts")
    data object PendingRemain : DomainError("pending_remain")
    data object BlockedRemain : DomainError("blocked_remain")
    data object AcknowledgeMismatch : DomainError("acknowledge_mismatch")
    data object NothingBlocked : DomainError("nothing_blocked")
    data object EmptyJob : DomainError("empty_job")
    data object NotEmpty : DomainError("not_empty")
    data object InvalidCoordinates : DomainError("invalid_coordinates")
    data object StaleRevision : DomainError("stale_revision")
    data object CompensationInvalid : DomainError("compensation_invalid")
    data object NothingToUndo : DomainError("nothing_to_undo")
    data object Conflict : DomainError("conflict")
}

class DomainException(val error: DomainError) : RuntimeException(error.toString())

sealed class Applied {
    data class Ok(val state: JobState) : Applied()
    /** Same event id already applied: retry-safe no-op. */
    data class Duplicate(val state: JobState) : Applied()
    data class Rejected(val error: DomainError) : Applied()
}

object Reducer {

    fun replay(jobId: String, events: List<Event>): JobState {
        var s = JobState(jobId = jobId)
        for (e in events) {
            when (val r = apply(s, e)) {
                is Applied.Ok -> s = r.state
                is Applied.Duplicate -> s = r.state
                is Applied.Rejected -> throw DomainException(r.error)
            }
        }
        return s
    }

    fun apply(state: JobState, e: Event): Applied {
        if (e.id in state.appliedEventIds) return Applied.Duplicate(state)
        if (e.id.isBlank()) return Applied.Rejected(DomainError.Conflict)
        return try {
            Applied.Ok(applyChecked(state, e))
        } catch (x: DomainException) {
            Applied.Rejected(x.error)
        } catch (x: IllegalArgumentException) {
            Applied.Rejected(DomainError.Conflict)
        }
    }

    private fun fail(err: DomainError): Nothing = throw DomainException(err)

    private fun applyChecked(s0: JobState, e: Event): JobState {
        if (e !is JobCreated && !s0.created) fail(DomainError.NotCreated)
        val comp = e.compensates
        if (comp != null) {
            if (comp !in s0.appliedEventIds || comp in s0.compensatedIds) fail(DomainError.CompensationInvalid)
        }
        // While closed, only reopening (or undoing the close) is allowed.
        if (s0.isClosed && e !is JobReopened) fail(DomainError.JobIsClosed)

        val s = mutate(s0, e)
        return s.copy(
            appliedEventIds = s.appliedEventIds + e.id,
            compensatedIds = if (comp != null) s.compensatedIds + comp else s.compensatedIds,
            log = s.log + e.id,
        )
    }

    private fun name(n: String): String = n.trim().also { if (it.isEmpty()) fail(DomainError.BlankName) }

    private fun item(s: JobState, id: String): Item = s.items[id]?.takeIf { !it.removed } ?: fail(DomainError.NotFound("item", id))
    private fun room(s: JobState, id: String): Room = s.rooms[id]?.takeIf { !it.removed } ?: fail(DomainError.NotFound("room", id))
    private fun view(s: JobState, id: String): RefView = s.views[id]?.takeIf { !it.removed } ?: fail(DomainError.NotFound("view", id))

    private fun checkCoord(x: Double, y: Double) {
        if (!x.isFinite() || !y.isFinite() || x !in 0.0..1.0 || y !in 0.0..1.0) fail(DomainError.InvalidCoordinates)
    }

    private fun checkDest(s: JobState, roomId: String?, zoneId: String?) {
        if (roomId != null) room(s, roomId)
        if (zoneId != null) {
            val z = s.zones[zoneId]?.takeIf { !it.removed } ?: fail(DomainError.NotFound("zone", zoneId))
            if (roomId != null && z.roomId != roomId) fail(DomainError.Conflict)
        }
    }

    private fun mutate(s: JobState, e: Event): JobState = when (e) {
        is JobCreated -> {
            if (s.created) fail(DomainError.AlreadyCreated)
            s.copy(title = e.title.trim(), kind = e.kind, createdAt = e.at, created = true)
        }
        is JobRenamed -> s.copy(title = name(e.to))
        is RoomAdded -> {
            if (s.rooms.containsKey(e.roomId)) fail(DomainError.Conflict)
            s.copy(rooms = s.rooms + (e.roomId to Room(e.roomId, name(e.name), e.order)))
        }
        is RoomRenamed -> s.copy(rooms = s.rooms + (e.roomId to room(s, e.roomId).copy(name = name(e.to))))
        is RoomRemoved -> {
            val r = s.rooms[e.roomId] ?: fail(DomainError.NotFound("room", e.roomId))
            if (e.restore) {
                if (!r.removed) fail(DomainError.Conflict)
                s.copy(rooms = s.rooms + (r.id to r.copy(removed = false)))
            } else {
                if (r.removed) fail(DomainError.Conflict)
                val used = s.items.values.any { !it.removed && it.destRoomId == r.id } ||
                    s.views.values.any { !it.removed && it.roomId == r.id }
                if (used) fail(DomainError.NotEmpty)
                s.copy(rooms = s.rooms + (r.id to r.copy(removed = true)))
            }
        }
        is ZoneAdded -> {
            room(s, e.roomId)
            if (s.zones.containsKey(e.zoneId)) fail(DomainError.Conflict)
            s.copy(zones = s.zones + (e.zoneId to Zone(e.zoneId, e.roomId, name(e.name), e.order)))
        }
        is ZoneRenamed -> {
            val z = s.zones[e.zoneId]?.takeIf { !it.removed } ?: fail(DomainError.NotFound("zone", e.zoneId))
            s.copy(zones = s.zones + (z.id to z.copy(name = name(e.to))))
        }
        is ZoneRemoved -> {
            val z = s.zones[e.zoneId] ?: fail(DomainError.NotFound("zone", e.zoneId))
            if (e.restore) {
                if (!z.removed) fail(DomainError.Conflict)
                s.copy(zones = s.zones + (z.id to z.copy(removed = false)))
            } else {
                if (z.removed) fail(DomainError.Conflict)
                if (s.items.values.any { !it.removed && it.destZoneId == z.id } || s.views.values.any { !it.removed && it.zoneId == z.id }) fail(DomainError.NotEmpty)
                s.copy(zones = s.zones + (z.id to z.copy(removed = true)))
            }
        }
        is ViewAdded -> {
            checkDest(s, e.roomId, e.zoneId)
            if (s.views.containsKey(e.viewId)) fail(DomainError.Conflict)
            s.copy(views = s.views + (e.viewId to RefView(e.viewId, e.roomId, e.zoneId, e.label.trim(), listOf(ViewRevision(1, e.photo)))))
        }
        is ViewRelabeled -> s.copy(views = s.views + (e.viewId to view(s, e.viewId).copy(label = e.to.trim())))
        is ViewRemoved -> {
            val v = s.views[e.viewId] ?: fail(DomainError.NotFound("view", e.viewId))
            if (e.restore == !v.removed) fail(DomainError.Conflict)
            if (!e.restore && s.anchorsOnView(v.id).isNotEmpty()) fail(DomainError.NotEmpty)
            s.copy(views = s.views + (v.id to v.copy(removed = !e.restore)))
        }
        is ViewReplaced -> {
            val v = view(s, e.viewId)
            if (e.revision != v.current.revision + 1) fail(DomainError.StaleRevision)
            val flagged = s.anchors.mapValues { (_, a) ->
                if (a.viewId == v.id && !a.removed && a.revision < e.revision) a.copy(needsRemap = true) else a
            }
            s.copy(views = s.views + (v.id to v.copy(revisions = v.revisions + ViewRevision(e.revision, e.photo))), anchors = flagged)
        }
        is ViewReplacementReverted -> {
            val v = view(s, e.viewId)
            if (v.current.revision != e.revision || v.revisions.size < 2) fail(DomainError.CompensationInvalid)
            if (s.anchors.values.any { it.viewId == v.id && !it.removed && it.revision == e.revision }) fail(DomainError.CompensationInvalid)
            val remaining = v.revisions.dropLast(1)
            val currentRev = remaining.last().revision
            val restored = s.anchors.mapValues { (_, a) -> if (a.viewId == v.id) a.copy(needsRemap = a.revision != currentRev) else a }
            s.copy(views = s.views + (v.id to v.copy(revisions = remaining)), anchors = restored)
        }
        is ItemAdded -> {
            if (s.items.containsKey(e.itemId)) fail(DomainError.Conflict)
            if (e.kind == ItemKind.TASK && e.required != 1) fail(DomainError.TaskQuantity)
            if (e.required < 1) fail(DomainError.InvalidQuantity(e.required))
            checkDest(s, e.destRoomId, e.destZoneId)
            if (s.items.values.any { it.number == e.number } || s.groups.values.any { it.number == e.number }) fail(DomainError.Conflict)
            val it = Item(e.itemId, e.number, name(e.label), e.kind, Counts(e.required), e.destRoomId, e.destZoneId, e.destNote.trim(), detect = e.detect)
            val withItem = s.copy(items = s.items + (e.itemId to it))
            val a = e.anchor
            if (a == null) withItem else placeAnchor(withItem, a.anchorId, it.id, a.viewId, a.revision, a.x, a.y, a.region)
        }
        is ItemEdited -> {
            val it = item(s, e.itemId)
            val v = e.to
            val updated = when (e.field) {
                ItemField.LABEL -> it.copy(label = name(v ?: ""))
                ItemField.DEST_ROOM -> { checkDest(s, v, null); it.copy(destRoomId = v, destZoneId = if (v != it.destRoomId) null else it.destZoneId) }
                ItemField.DEST_ZONE -> { checkDest(s, it.destRoomId, v); it.copy(destZoneId = v) }
                ItemField.DEST_NOTE -> it.copy(destNote = v?.trim() ?: "")
                ItemField.SOURCE_NOTE -> it.copy(sourceNote = v?.trim() ?: "")
                ItemField.BOX_NOTE -> it.copy(boxNote = v?.trim() ?: "")
                ItemField.SOURCE_PHOTO -> it.copy(sourcePhotoId = v)
                ItemField.DETAIL_PHOTO -> it.copy(detailPhotoId = v)
            }
            s.copy(items = s.items + (it.id to updated))
        }
        is QuantityChanged -> {
            val it = item(s, e.itemId)
            if (it.kind == ItemKind.TASK) fail(DomainError.TaskQuantity)
            if (e.to < 1) fail(DomainError.InvalidQuantity(e.to))
            if (it.counts.required != e.from) fail(DomainError.Conflict)
            if (e.to < it.counts.accounted) fail(DomainError.BelowAccounted(it.counts.accounted, e.to))
            if (it.groupId != null) fail(DomainError.Conflict) // group parts change through split/unsplit only
            s.copy(items = s.items + (it.id to it.copy(counts = it.counts.copy(required = e.to))))
        }
        is ItemRemoved -> {
            val it = s.items[e.itemId] ?: fail(DomainError.NotFound("item", e.itemId))
            if (e.restore) {
                if (!it.removed) fail(DomainError.Conflict)
                s.copy(
                    items = s.items + (it.id to it.copy(removed = false)),
                    anchors = s.anchors.mapValues { (id, a) -> if (id in e.anchorIds) a.copy(removed = false) else a },
                )
            } else {
                if (it.removed) fail(DomainError.Conflict)
                if (it.groupId != null) fail(DomainError.Conflict)
                val live = s.anchorsOf(it.id).map { a -> a.id }.toSet()
                if (live != e.anchorIds.toSet()) fail(DomainError.Conflict)
                s.copy(
                    items = s.items + (it.id to it.copy(removed = true)),
                    anchors = s.anchors.mapValues { (id, a) -> if (id in live) a.copy(removed = true) else a },
                )
            }
        }
        is CountChanged -> applyCount(s, e)
        is NoteAdded -> {
            val it = item(s, e.itemId)
            if (e.text.isBlank()) fail(DomainError.BlankName)
            if (it.notes.any { n -> n.id == e.noteId }) fail(DomainError.Conflict)
            s.copy(items = s.items + (it.id to it.copy(notes = it.notes + Note(e.noteId, e.text.trim(), e.private))))
        }
        is NoteRemoved -> {
            val it = item(s, e.itemId)
            val notes = if (e.restore) {
                if (it.notes.any { n -> n.id == e.noteId }) fail(DomainError.Conflict)
                it.notes + Note(e.noteId, e.text, e.private)
            } else {
                if (it.notes.none { n -> n.id == e.noteId }) fail(DomainError.NotFound("note", e.noteId))
                it.notes.filter { n -> n.id != e.noteId }
            }
            s.copy(items = s.items + (it.id to it.copy(notes = notes)))
        }
        is HostReviewSet -> {
            val it = item(s, e.itemId)
            if (it.hostReview != e.from) fail(DomainError.Conflict)
            s.copy(items = s.items + (it.id to it.copy(hostReview = e.to)))
        }
        is ItemSplit -> {
            val src = item(s, e.sourceItemId)
            if (src.kind != ItemKind.PHYSICAL || src.groupId != null) fail(DomainError.Conflict)
            if (src.counts.accounted > 0) fail(DomainError.SplitHasCounts)
            if (e.parts.size < 2 || e.parts.any { p -> p.qty < 1 }) fail(DomainError.InvalidQuantity(0))
            if (e.parts.sumOf { p -> p.qty } != src.counts.required) fail(DomainError.SplitSumMismatch)
            if (s.groups.containsKey(e.groupId)) fail(DomainError.Conflict)
            var items = s.items + (src.id to src.copy(removed = true))
            for (p in e.parts) {
                checkDest(s, p.destRoomId, p.destZoneId)
                if (items.containsKey(p.itemId)) fail(DomainError.Conflict)
                items = items + (p.itemId to Item(p.itemId, p.number, src.label, ItemKind.PHYSICAL, Counts(p.qty), p.destRoomId, p.destZoneId, p.destNote.trim(),
                    sourceNote = src.sourceNote, boxNote = src.boxNote, detailPhotoId = src.detailPhotoId, groupId = e.groupId))
            }
            // Anchors of the source move to the first part so the pins stay meaningful until re-pinned.
            val firstPart = e.parts.first().itemId
            val anchors = s.anchors.mapValues { (_, a) -> if (a.itemId == src.id) a.copy(itemId = firstPart) else a }
            val group = ItemGroup(e.groupId, src.number, src.label, src.counts.required, e.parts.map { p -> p.itemId })
            s.copy(items = items, anchors = anchors, groups = s.groups + (group.id to group))
        }
        is ItemUnsplit -> {
            val g = s.groups[e.groupId]?.takeIf { !it.removed } ?: fail(DomainError.NotFound("group", e.groupId))
            val members = g.memberIds.map { item(s, it) }
            if (members.any { it.counts.accounted > 0 }) fail(DomainError.SplitHasCounts)
            val src = s.items[e.sourceItemId] ?: fail(DomainError.NotFound("item", e.sourceItemId))
            var items = s.items + (src.id to src.copy(removed = false))
            for (m in members) items = items + (m.id to m.copy(removed = true))
            val anchors = s.anchors.mapValues { (_, a) -> if (a.itemId in g.memberIds) a.copy(itemId = src.id) else a }
            s.copy(items = items, anchors = anchors, groups = s.groups + (g.id to g.copy(removed = true)))
        }
        is AnchorPlaced -> placeAnchor(s, e.anchorId, e.itemId, e.viewId, e.revision, e.x, e.y, e.region)
        is AnchorMoved -> {
            val a = s.anchors[e.anchorId]?.takeIf { !it.removed } ?: fail(DomainError.NotFound("anchor", e.anchorId))
            checkCoord(e.toX, e.toY)
            val v = view(s, a.viewId)
            if (v.revisions.none { it.revision == e.toRevision }) fail(DomainError.StaleRevision)
            // An explicit move onto the current revision is the human remap; moving back restores the old flag.
            val needsRemap = if (e.compensates != null) e.fromNeedsRemap else e.toRevision != v.current.revision
            s.copy(anchors = s.anchors + (a.id to a.copy(revision = e.toRevision, x = e.toX, y = e.toY, needsRemap = needsRemap)))
        }
        is AnchorRemoved -> {
            val a = s.anchors[e.anchorId] ?: fail(DomainError.NotFound("anchor", e.anchorId))
            if (e.restore == !a.removed) fail(DomainError.Conflict)
            if (e.restore) item(s, a.itemId)
            s.copy(anchors = s.anchors + (a.id to a.copy(removed = !e.restore)))
        }
        is BundleCreated -> {
            if (s.bundles.containsKey(e.bundleId)) fail(DomainError.Conflict)
            if (e.itemIds.isEmpty() || e.itemIds.toSet().size != e.itemIds.size) fail(DomainError.Conflict)
            e.itemIds.forEach { item(s, it) }
            s.copy(bundles = s.bundles + (e.bundleId to Bundle(e.bundleId, name(e.name), e.itemIds)))
        }
        is BundleRemoved -> {
            val b = s.bundles[e.bundleId] ?: fail(DomainError.NotFound("bundle", e.bundleId))
            if (e.restore == !b.removed) fail(DomainError.Conflict)
            s.copy(bundles = s.bundles + (b.id to b.copy(removed = !e.restore)))
        }
        is AfterPhotoAdded -> {
            val v = view(s, e.viewId)
            if (s.afterPhotos.containsKey(e.photo.photoId)) fail(DomainError.Conflict)
            if (v.revisions.none { it.revision == e.revision }) fail(DomainError.StaleRevision)
            s.copy(afterPhotos = s.afterPhotos + (e.photo.photoId to AfterPhoto(e.photo, v.id, e.revision)))
        }
        is AfterPhotoRemoved -> {
            val a = s.afterPhotos[e.photoId] ?: fail(DomainError.NotFound("after", e.photoId))
            if (e.restore == !a.removed) fail(DomainError.Conflict)
            s.copy(afterPhotos = s.afterPhotos + (e.photoId to a.copy(removed = !e.restore)))
        }
        is LandmarksSet -> {
            val a = s.afterPhotos[e.photoId]?.takeIf { !it.removed } ?: fail(DomainError.NotFound("after", e.photoId))
            if (a.landmarks != e.from) fail(DomainError.Conflict)
            s.copy(afterPhotos = s.afterPhotos + (e.photoId to a.copy(landmarks = e.to)))
        }
        is PrivacySet -> {
            val current = s.privacy[e.photoId] ?: dev.tmp.handback.domain.model.PrivacyEdit()
            if (current != e.from) fail(DomainError.Conflict)
            s.copy(privacy = s.privacy + (e.photoId to e.to))
        }
        is JobClosed -> applyClose(s, e)
        is JobReopened -> {
            if (!s.isClosed) fail(DomainError.JobIsOpen)
            val expected = if (e.previousMode == CloseMode.ALL_RETURNED) Closure.CLOSED_ALL_RETURNED else Closure.CLOSED_WITH_EXCEPTIONS
            if (s.closure != expected) fail(DomainError.Conflict)
            s.copy(closure = Closure.OPEN)
        }
    }

    private fun placeAnchor(s: JobState, anchorId: String, itemId: String, viewId: String, revision: Int, x: Double, y: Double, region: dev.tmp.handback.domain.model.NRect?): JobState {
        val it = item(s, itemId)
        val v = view(s, viewId)
        checkCoord(x, y)
        if (revision != v.current.revision) fail(DomainError.StaleRevision)
        if (s.anchors.containsKey(anchorId)) fail(DomainError.Conflict)
        return s.copy(anchors = s.anchors + (anchorId to Anchor(anchorId, it.id, v.id, revision, x, y, region)))
    }

    private fun applyCount(s0: JobState, e: CountChanged): JobState {
        if (e.entries.isEmpty()) fail(DomainError.InvalidQuantity(0))
        var s = s0
        for (entry in e.entries) s = applyCountEntry(s, entry)
        return s
    }

    private fun applyCountEntry(s: JobState, e: dev.tmp.handback.domain.event.CountEntry): JobState {
        val it = item(s, e.itemId)
        if (e.qty < 1) fail(DomainError.InvalidQuantity(e.qty))
        val c = it.counts
        val next: Counts = when (e.op) {
            CountOp.RETURN -> { need(c.pending, e.qty); c.copy(returned = c.returned + e.qty) }
            CountOp.UNRETURN -> { need(c.returned, e.qty); c.copy(returned = c.returned - e.qty) }
            CountOp.BLOCK -> { need(c.pending, e.qty); c.copy(blocked = c.blocked + e.qty) }
            CountOp.UNBLOCK -> { need(c.blocked, e.qty); c.copy(blocked = c.blocked - e.qty) }
            CountOp.RECOVER -> { need(c.blocked, e.qty); c.copy(blocked = c.blocked - e.qty, returned = c.returned + e.qty) }
            CountOp.UNRECOVER -> { need(c.returned, e.qty); c.copy(blocked = c.blocked + e.qty, returned = c.returned - e.qty) }
        }
        val reasons = when {
            next.blocked == 0 -> emptyList()
            e.op == CountOp.BLOCK || e.op == CountOp.UNRECOVER -> it.blockReasons + (e.reason?.trim().orEmpty())
            (e.op == CountOp.UNBLOCK || e.op == CountOp.RECOVER) && e.reason != null -> it.blockReasons.toMutableList().also { l -> l.remove(e.reason.trim()) }
            else -> it.blockReasons
        }
        return s.copy(items = s.items + (it.id to it.copy(counts = next, blockReasons = reasons.filter { r -> r.isNotEmpty() })))
    }

    private fun need(available: Int, asked: Int) {
        if (asked > available) fail(DomainError.NotEnough(available, asked))
    }

    private fun applyClose(s: JobState, e: JobClosed): JobState {
        val live = s.liveItems
        if (live.isEmpty()) fail(DomainError.EmptyJob)
        if (live.any { it.counts.pending > 0 }) fail(DomainError.PendingRemain)
        val blockedIds = live.filter { it.counts.blocked > 0 }.map { it.id }.toSet()
        return when (e.mode) {
            CloseMode.ALL_RETURNED -> {
                if (blockedIds.isNotEmpty()) fail(DomainError.BlockedRemain)
                s.copy(closure = Closure.CLOSED_ALL_RETURNED)
            }
            CloseMode.WITH_EXCEPTIONS -> {
                if (blockedIds.isEmpty()) fail(DomainError.NothingBlocked)
                if (e.acknowledgedBlocked.toSet() != blockedIds) fail(DomainError.AcknowledgeMismatch)
                s.copy(closure = Closure.CLOSED_WITH_EXCEPTIONS)
            }
        }
    }
}
