package dev.tmp.handback.domain.engine

import dev.tmp.handback.domain.event.AfterPhotoAdded
import dev.tmp.handback.domain.event.AfterPhotoRemoved
import dev.tmp.handback.domain.event.AnchorMoved
import dev.tmp.handback.domain.event.AnchorPlaced
import dev.tmp.handback.domain.event.AnchorRemoved
import dev.tmp.handback.domain.event.AnchorSpec
import dev.tmp.handback.domain.event.BundleCreated
import dev.tmp.handback.domain.event.BundleRemoved
import dev.tmp.handback.domain.event.CloseMode
import dev.tmp.handback.domain.event.CountChanged
import dev.tmp.handback.domain.event.CountEntry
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
import dev.tmp.handback.domain.event.SplitPart
import dev.tmp.handback.domain.event.ViewAdded
import dev.tmp.handback.domain.event.ViewRelabeled
import dev.tmp.handback.domain.event.ViewRemoved
import dev.tmp.handback.domain.event.ViewReplaced
import dev.tmp.handback.domain.event.ViewReplacementReverted
import dev.tmp.handback.domain.event.ZoneAdded
import dev.tmp.handback.domain.event.ZoneRemoved
import dev.tmp.handback.domain.event.ZoneRenamed
import dev.tmp.handback.domain.model.Closure
import dev.tmp.handback.domain.model.ItemKind
import dev.tmp.handback.domain.model.JobKind
import dev.tmp.handback.domain.model.JobState
import dev.tmp.handback.domain.model.LandmarkPair
import dev.tmp.handback.domain.model.NRect
import dev.tmp.handback.domain.model.PhotoRef
import dev.tmp.handback.domain.model.PrivacyEdit
import java.util.UUID

fun interface IdGen { fun next(): String }
fun interface Clock { fun now(): Long }

object RandomIds : IdGen { override fun next(): String = UUID.randomUUID().toString() }
object SystemClock : Clock { override fun now(): Long = System.currentTimeMillis() }

/** Result of a validated command: the new state plus the events to persist in one transaction. */
data class CommandResult(val state: JobState, val events: List<Event>)

sealed class Outcome {
    data class Ok(val result: CommandResult) : Outcome()
    data class Err(val error: DomainError) : Outcome()
}

data class PartSpec(val qty: Int, val destRoomId: String?, val destZoneId: String?, val destNote: String)

/**
 * Commands. Each command produces events, applies them to a copy of the state and only succeeds if every
 * event validates, so callers can persist [CommandResult.events] atomically.
 */
class Engine(private val ids: IdGen = RandomIds, private val clock: Clock = SystemClock) {

    private fun id() = ids.next()

    fun run(state: JobState, vararg events: Event): Outcome = run(state, events.toList())

    fun run(state: JobState, events: List<Event>): Outcome {
        var s = state
        val applied = ArrayList<Event>()
        for (e in events) {
            when (val r = Reducer.apply(s, e)) {
                is Applied.Ok -> { s = r.state; applied += e }
                is Applied.Duplicate -> s = r.state
                is Applied.Rejected -> return Outcome.Err(r.error)
            }
        }
        return Outcome.Ok(CommandResult(s, applied))
    }

    fun createJob(jobId: String, title: String, kind: JobKind = JobKind.JOB): Outcome =
        run(JobState(jobId = jobId), JobCreated(id(), clock.now(), title, kind))

    fun renameJob(s: JobState, title: String) = run(s, JobRenamed(id(), clock.now(), s.title, title))

    fun addRoom(s: JobState, name: String, roomId: String = id()): Outcome {
        val order = (s.rooms.values.maxOfOrNull { it.order } ?: -1) + 1
        return run(s, RoomAdded(id(), clock.now(), roomId, name, order))
    }

    fun renameRoom(s: JobState, roomId: String, name: String): Outcome {
        val r = s.rooms[roomId] ?: return Outcome.Err(DomainError.NotFound("room", roomId))
        return run(s, RoomRenamed(id(), clock.now(), roomId, r.name, name))
    }

    fun removeRoom(s: JobState, roomId: String) = run(s, RoomRemoved(id(), clock.now(), roomId))

    fun addZone(s: JobState, roomId: String, name: String, zoneId: String = id()): Outcome {
        val order = (s.zones.values.filter { it.roomId == roomId }.maxOfOrNull { it.order } ?: -1) + 1
        return run(s, ZoneAdded(id(), clock.now(), zoneId, roomId, name, order))
    }

    fun renameZone(s: JobState, zoneId: String, name: String): Outcome {
        val z = s.zones[zoneId] ?: return Outcome.Err(DomainError.NotFound("zone", zoneId))
        return run(s, ZoneRenamed(id(), clock.now(), zoneId, z.name, name))
    }

    fun removeZone(s: JobState, zoneId: String) = run(s, ZoneRemoved(id(), clock.now(), zoneId))

    fun addView(s: JobState, roomId: String, zoneId: String?, label: String, photo: PhotoRef, viewId: String = id()) =
        run(s, ViewAdded(id(), clock.now(), viewId, roomId, zoneId, label, photo))

    fun relabelView(s: JobState, viewId: String, label: String): Outcome {
        val v = s.views[viewId] ?: return Outcome.Err(DomainError.NotFound("view", viewId))
        return run(s, ViewRelabeled(id(), clock.now(), viewId, v.label, label))
    }

    fun removeView(s: JobState, viewId: String) = run(s, ViewRemoved(id(), clock.now(), viewId))

    /** New reference photo for the same angle. Existing pins keep their meaning and are flagged for remapping. */
    fun replaceView(s: JobState, viewId: String, photo: PhotoRef): Outcome {
        val v = s.views[viewId] ?: return Outcome.Err(DomainError.NotFound("view", viewId))
        return run(s, ViewReplaced(id(), clock.now(), viewId, v.current.revision + 1, photo))
    }

    fun addItem(
        s: JobState, label: String, kind: ItemKind, qty: Int, destRoomId: String?, destZoneId: String?, destNote: String,
        pin: Pin? = null, itemId: String = id(),
    ): Outcome {
        val anchor = pin?.let { p ->
            val v = s.views[p.viewId] ?: return Outcome.Err(DomainError.NotFound("view", p.viewId))
            AnchorSpec(id(), p.viewId, v.current.revision, p.x, p.y, p.region)
        }
        return run(s, ItemAdded(id(), clock.now(), itemId, s.nextNumber, label, kind, qty, destRoomId, destZoneId, destNote, anchor))
    }

    data class Pin(val viewId: String, val x: Double, val y: Double, val region: NRect? = null)

    /** Accepted suggestions: raises each item's returned count to the given value in one event, so one undo reverts all. */
    fun applySuggestions(s: JobState, returnedTo: Map<String, Int>): Outcome {
        val entries = returnedTo.mapNotNull { (itemId, target) ->
            val it = s.items[itemId] ?: return Outcome.Err(DomainError.NotFound("item", itemId))
            val add = minOf(target, it.counts.required - it.counts.blocked) - it.counts.returned
            if (add > 0) CountEntry(itemId, CountOp.RETURN, add) else null
        }
        if (entries.isEmpty()) return Outcome.Ok(CommandResult(s, emptyList()))
        return run(s, CountChanged(id(), clock.now(), entries))
    }

    /** One accepted detection proposal: name, count and where on the angle. */
    data class DetectedSpec(val label: String, val detect: String, val qty: Int, val x: Double, val y: Double, val region: NRect?)

    /** Adds every accepted proposal as its own numbered item, applied together; undo removes them one at a time. */
    fun addDetected(s: JobState, viewId: String, specs: List<DetectedSpec>): Outcome {
        val v = s.views[viewId] ?: return Outcome.Err(DomainError.NotFound("view", viewId))
        var n = s.nextNumber
        val events = specs.map { sp ->
            ItemAdded(id(), clock.now(), id(), n++, sp.label, ItemKind.PHYSICAL, sp.qty, v.roomId, null, "",
                AnchorSpec(id(), viewId, v.current.revision, sp.x, sp.y, sp.region), detect = sp.detect)
        }
        return run(s, events)
    }

    /** Reuses an existing item on another angle instead of creating a duplicate. */
    fun pinExisting(s: JobState, itemId: String, pin: Pin): Outcome {
        val v = s.views[pin.viewId] ?: return Outcome.Err(DomainError.NotFound("view", pin.viewId))
        return run(s, AnchorPlaced(id(), clock.now(), id(), itemId, pin.viewId, v.current.revision, pin.x, pin.y, pin.region))
    }

    fun moveAnchor(s: JobState, anchorId: String, x: Double, y: Double): Outcome {
        val a = s.anchors[anchorId] ?: return Outcome.Err(DomainError.NotFound("anchor", anchorId))
        val v = s.views[a.viewId] ?: return Outcome.Err(DomainError.NotFound("view", a.viewId))
        return run(s, AnchorMoved(id(), clock.now(), anchorId, a.revision, a.x, a.y, v.current.revision, x, y, a.needsRemap))
    }

    fun removeAnchor(s: JobState, anchorId: String) = run(s, AnchorRemoved(id(), clock.now(), anchorId))

    fun edit(s: JobState, itemId: String, field: ItemField, value: String?): Outcome {
        val it = s.items[itemId] ?: return Outcome.Err(DomainError.NotFound("item", itemId))
        val from = when (field) {
            ItemField.LABEL -> it.label
            ItemField.DEST_ROOM -> it.destRoomId
            ItemField.DEST_ZONE -> it.destZoneId
            ItemField.DEST_NOTE -> it.destNote
            ItemField.SOURCE_NOTE -> it.sourceNote
            ItemField.BOX_NOTE -> it.boxNote
            ItemField.SOURCE_PHOTO -> it.sourcePhotoId
            ItemField.DETAIL_PHOTO -> it.detailPhotoId
        }
        if (from == value) return Outcome.Ok(CommandResult(s, emptyList()))
        return run(s, ItemEdited(id(), clock.now(), itemId, field, from, value))
    }

    fun setQuantity(s: JobState, itemId: String, qty: Int): Outcome {
        val it = s.items[itemId] ?: return Outcome.Err(DomainError.NotFound("item", itemId))
        if (it.counts.required == qty) return Outcome.Ok(CommandResult(s, emptyList()))
        return run(s, QuantityChanged(id(), clock.now(), itemId, it.counts.required, qty))
    }

    fun removeItem(s: JobState, itemId: String) = run(s, ItemRemoved(id(), clock.now(), itemId, false, s.anchorsOf(itemId).map { it.id }))

    fun count(s: JobState, itemId: String, op: CountOp, qty: Int, reason: String? = null) =
        run(s, CountChanged(id(), clock.now(), listOf(CountEntry(itemId, op, qty, reason))))

    fun returnOne(s: JobState, itemId: String) = count(s, itemId, CountOp.RETURN, 1)

    fun returnAll(s: JobState, itemId: String): Outcome {
        val it = s.items[itemId] ?: return Outcome.Err(DomainError.NotFound("item", itemId))
        if (it.counts.pending == 0) return Outcome.Err(DomainError.NotEnough(0, 1))
        return count(s, itemId, CountOp.RETURN, it.counts.pending)
    }

    /** Sets the returned total to an exact number, moving units between pending and returned only. */
    fun setReturnedExactly(s: JobState, itemId: String, returned: Int): Outcome {
        val it = s.items[itemId] ?: return Outcome.Err(DomainError.NotFound("item", itemId))
        val delta = returned - it.counts.returned
        return when {
            returned < 0 -> Outcome.Err(DomainError.InvalidQuantity(returned))
            delta == 0 -> Outcome.Ok(CommandResult(s, emptyList()))
            delta > 0 -> count(s, itemId, CountOp.RETURN, delta)
            else -> count(s, itemId, CountOp.UNRETURN, -delta)
        }
    }

    fun block(s: JobState, itemId: String, qty: Int, reason: String) = count(s, itemId, CountOp.BLOCK, qty, reason)
    fun recover(s: JobState, itemId: String, qty: Int) = count(s, itemId, CountOp.RECOVER, qty)
    fun unblock(s: JobState, itemId: String, qty: Int) = count(s, itemId, CountOp.UNBLOCK, qty)

    /** Returns everything still pending in a bundle as one action (one undo). */
    fun returnBundle(s: JobState, bundleId: String): Outcome {
        val b = s.bundles[bundleId]?.takeIf { !it.removed } ?: return Outcome.Err(DomainError.NotFound("bundle", bundleId))
        val entries = b.itemIds.mapNotNull { iid -> s.items[iid]?.takeIf { !it.removed && it.counts.pending > 0 }?.let { CountEntry(iid, CountOp.RETURN, it.counts.pending) } }
        if (entries.isEmpty()) return Outcome.Err(DomainError.NotEnough(0, 1))
        return run(s, CountChanged(id(), clock.now(), entries))
    }

    fun addNote(s: JobState, itemId: String, text: String, private: Boolean) = run(s, NoteAdded(id(), clock.now(), itemId, id(), text, private))

    fun removeNote(s: JobState, itemId: String, noteId: String): Outcome {
        val n = s.items[itemId]?.notes?.firstOrNull { it.id == noteId } ?: return Outcome.Err(DomainError.NotFound("note", noteId))
        return run(s, NoteRemoved(id(), clock.now(), itemId, noteId, n.text, n.private))
    }

    fun setHostReview(s: JobState, itemId: String, flagged: Boolean): Outcome {
        val it = s.items[itemId] ?: return Outcome.Err(DomainError.NotFound("item", itemId))
        if (it.hostReview == flagged) return Outcome.Ok(CommandResult(s, emptyList()))
        return run(s, HostReviewSet(id(), clock.now(), itemId, it.hostReview, flagged))
    }

    fun split(s: JobState, itemId: String, parts: List<PartSpec>): Outcome {
        var n = s.nextNumber
        val sp = parts.map { SplitPart(id(), n++, it.qty, it.destRoomId, it.destZoneId, it.destNote) }
        return run(s, ItemSplit(id(), clock.now(), itemId, id(), sp))
    }

    fun createBundle(s: JobState, name: String, itemIds: List<String>) = run(s, BundleCreated(id(), clock.now(), id(), name, itemIds))
    fun removeBundle(s: JobState, bundleId: String) = run(s, BundleRemoved(id(), clock.now(), bundleId))

    fun addAfterPhoto(s: JobState, viewId: String, photo: PhotoRef): Outcome {
        val v = s.views[viewId] ?: return Outcome.Err(DomainError.NotFound("view", viewId))
        return run(s, AfterPhotoAdded(id(), clock.now(), viewId, v.current.revision, photo))
    }

    fun removeAfterPhoto(s: JobState, photoId: String) = run(s, AfterPhotoRemoved(id(), clock.now(), photoId))

    fun setLandmarks(s: JobState, photoId: String, pairs: List<LandmarkPair>): Outcome {
        val a = s.afterPhotos[photoId] ?: return Outcome.Err(DomainError.NotFound("after", photoId))
        return run(s, LandmarksSet(id(), clock.now(), photoId, a.landmarks, pairs))
    }

    fun setPrivacy(s: JobState, photoId: String, edit: PrivacyEdit): Outcome =
        run(s, PrivacySet(id(), clock.now(), photoId, s.privacy[photoId] ?: PrivacyEdit(), edit))

    fun closeAllReturned(s: JobState) = run(s, JobClosed(id(), clock.now(), CloseMode.ALL_RETURNED, emptyList()))

    /** Exception closure must name exactly the blocked items the user reviewed. */
    fun closeWithExceptions(s: JobState, acknowledged: List<String>) = run(s, JobClosed(id(), clock.now(), CloseMode.WITH_EXCEPTIONS, acknowledged))

    fun reopen(s: JobState): Outcome = when (s.closure) {
        Closure.OPEN -> Outcome.Err(DomainError.JobIsOpen)
        Closure.CLOSED_ALL_RETURNED -> run(s, JobReopened(id(), clock.now(), CloseMode.ALL_RETURNED))
        Closure.CLOSED_WITH_EXCEPTIONS -> run(s, JobReopened(id(), clock.now(), CloseMode.WITH_EXCEPTIONS))
    }

    /** The newest user action that can still be undone, if any. */
    fun undoTarget(s: JobState, history: List<Event>): Event? =
        history.asReversed().firstOrNull { e ->
            e.id in s.appliedEventIds && e.compensates == null && e.id !in s.compensatedIds && isUndoable(e)
        }

    private fun isUndoable(e: Event) = e !is JobCreated && e !is ItemUnsplit && e !is ViewReplacementReverted

    /** Undo appends a compensating event. It is validated like any other event and may be refused. */
    fun undo(s: JobState, history: List<Event>): Outcome {
        val target = undoTarget(s, history) ?: return Outcome.Err(DomainError.NothingToUndo)
        val c = compensation(s, target) ?: return Outcome.Err(DomainError.CompensationInvalid)
        return when (val r = run(s, c)) {
            is Outcome.Err -> Outcome.Err(DomainError.CompensationInvalid)
            else -> r
        }
    }

    private fun compensation(s: JobState, e: Event): Event? {
        val i = id(); val t = clock.now(); val c = e.id
        return when (e) {
            is JobRenamed -> JobRenamed(i, t, e.to, e.from, c)
            is RoomAdded -> RoomRemoved(i, t, e.roomId, false, c)
            is RoomRenamed -> RoomRenamed(i, t, e.roomId, e.to, e.from, c)
            is RoomRemoved -> RoomRemoved(i, t, e.roomId, !e.restore, c)
            is ZoneAdded -> ZoneRemoved(i, t, e.zoneId, false, c)
            is ZoneRenamed -> ZoneRenamed(i, t, e.zoneId, e.to, e.from, c)
            is ZoneRemoved -> ZoneRemoved(i, t, e.zoneId, !e.restore, c)
            is ViewAdded -> ViewRemoved(i, t, e.viewId, false, c)
            is ViewRelabeled -> ViewRelabeled(i, t, e.viewId, e.to, e.from, c)
            is ViewRemoved -> ViewRemoved(i, t, e.viewId, !e.restore, c)
            is ViewReplaced -> ViewReplacementReverted(i, t, e.viewId, e.revision, emptyList(), c)
            is ItemAdded -> ItemRemoved(i, t, e.itemId, false, s.anchorsOf(e.itemId).map { it.id }, c)
            is ItemEdited -> ItemEdited(i, t, e.itemId, e.field, e.to, e.from, c)
            is QuantityChanged -> QuantityChanged(i, t, e.itemId, e.to, e.from, c)
            is ItemRemoved -> ItemRemoved(i, t, e.itemId, !e.restore, e.anchorIds, c)
            is CountChanged -> CountChanged(i, t, e.entries.asReversed().map { it.copy(op = inverse(it.op)) }, c)
            is NoteAdded -> NoteRemoved(i, t, e.itemId, e.noteId, e.text, e.private, false, c)
            is NoteRemoved -> NoteRemoved(i, t, e.itemId, e.noteId, e.text, e.private, !e.restore, c)
            is HostReviewSet -> HostReviewSet(i, t, e.itemId, e.to, e.from, c)
            is ItemSplit -> ItemUnsplit(i, t, e.sourceItemId, e.groupId, c)
            is AnchorPlaced -> AnchorRemoved(i, t, e.anchorId, false, c)
            is AnchorMoved -> AnchorMoved(i, t, e.anchorId, e.toRevision, e.toX, e.toY, e.fromRevision, e.fromX, e.fromY, e.fromNeedsRemap, c)
            is AnchorRemoved -> AnchorRemoved(i, t, e.anchorId, !e.restore, c)
            is BundleCreated -> BundleRemoved(i, t, e.bundleId, false, c)
            is BundleRemoved -> BundleRemoved(i, t, e.bundleId, !e.restore, c)
            is AfterPhotoAdded -> AfterPhotoRemoved(i, t, e.photo.photoId, false, c)
            is AfterPhotoRemoved -> AfterPhotoRemoved(i, t, e.photoId, !e.restore, c)
            is LandmarksSet -> LandmarksSet(i, t, e.photoId, e.to, e.from, c)
            is PrivacySet -> PrivacySet(i, t, e.photoId, e.to, e.from, c)
            is JobClosed -> JobReopened(i, t, e.mode, c)
            is JobReopened -> JobClosed(i, t, e.previousMode, s.liveItems.filter { it.counts.blocked > 0 }.map { it.id }, c)
            is JobCreated, is ItemUnsplit, is ViewReplacementReverted -> null
        }
    }

    private fun inverse(op: CountOp) = when (op) {
        CountOp.RETURN -> CountOp.UNRETURN
        CountOp.UNRETURN -> CountOp.RETURN
        CountOp.BLOCK -> CountOp.UNBLOCK
        CountOp.UNBLOCK -> CountOp.BLOCK
        CountOp.RECOVER -> CountOp.UNRECOVER
        CountOp.UNRECOVER -> CountOp.RECOVER
    }
}
