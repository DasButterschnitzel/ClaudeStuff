package dev.tmp.handback.domain.archive

import dev.tmp.handback.domain.engine.Clock
import dev.tmp.handback.domain.engine.IdGen
import dev.tmp.handback.domain.event.AfterPhotoAdded
import dev.tmp.handback.domain.event.AnchorPlaced
import dev.tmp.handback.domain.event.BundleCreated
import dev.tmp.handback.domain.event.CloseMode
import dev.tmp.handback.domain.event.CountChanged
import dev.tmp.handback.domain.event.CountEntry
import dev.tmp.handback.domain.event.CountOp
import dev.tmp.handback.domain.event.Event
import dev.tmp.handback.domain.event.HostReviewSet
import dev.tmp.handback.domain.event.ItemAdded
import dev.tmp.handback.domain.event.ItemEdited
import dev.tmp.handback.domain.event.ItemField
import dev.tmp.handback.domain.event.ItemSplit
import dev.tmp.handback.domain.event.JobClosed
import dev.tmp.handback.domain.event.JobCreated
import dev.tmp.handback.domain.event.LandmarksSet
import dev.tmp.handback.domain.event.NoteAdded
import dev.tmp.handback.domain.event.PrivacySet
import dev.tmp.handback.domain.event.RoomAdded
import dev.tmp.handback.domain.event.SplitPart
import dev.tmp.handback.domain.event.ViewAdded
import dev.tmp.handback.domain.event.ViewReplaced
import dev.tmp.handback.domain.event.ZoneAdded
import dev.tmp.handback.domain.model.Closure
import dev.tmp.handback.domain.model.Item
import dev.tmp.handback.domain.model.JobKind
import dev.tmp.handback.domain.model.JobState
import dev.tmp.handback.domain.model.PrivacyEdit

/**
 * Rebuilds a job as a fresh, minimal event list: no history, no old timestamps, new event ids.
 * Used for archives (a new snapshot on another phone) and venue templates (counts and private data reset).
 */
data class SnapshotOptions(
    val title: String,
    val kind: JobKind = JobKind.JOB,
    val keepCounts: Boolean = true,
    val keepPrivateNotes: Boolean = false,
    val keepSharedNotes: Boolean = true,
    val keepTemporaryChanges: Boolean = true,
    val keepHostReview: Boolean = true,
    val keepAfterPhotos: Boolean = true,
    val keepPrivacyEdits: Boolean = false,
    val keepClosure: Boolean = true,
    val keepImages: Boolean = true,
    val keepBundles: Boolean = true,
    val fromTemplateTitle: String? = null,
) {
    companion object {
        /** Everything, including private notes and export masks. For the user's own private backup. */
        fun privateBackup(title: String) = SnapshotOptions(title, keepPrivateNotes = true, keepPrivacyEdits = true)
        /** For a helper's phone: private notes removed; images are replaced by flattened safe copies by the caller. */
        fun shareable(title: String) = SnapshotOptions(title, keepPrivateNotes = false, keepPrivacyEdits = false)
        /**
         * Venue template: layout, items, quantities and destinations only. Counts, exceptions, notes, temporary
         * changes, review flags, after photos, bundles and closure never carry into the next event.
         */
        fun template(venueName: String, reuseImages: Boolean) = SnapshotOptions(
            venueName, kind = JobKind.TEMPLATE, keepCounts = false, keepPrivateNotes = false, keepSharedNotes = false,
            keepTemporaryChanges = false, keepHostReview = false, keepAfterPhotos = false, keepPrivacyEdits = false,
            keepClosure = false, keepImages = reuseImages, keepBundles = false,
        )
        fun jobFromTemplate(jobTitle: String, templateTitle: String, reuseImages: Boolean) =
            template(jobTitle, reuseImages).copy(kind = JobKind.JOB, fromTemplateTitle = templateTitle)
    }
}

object Snapshot {

    fun build(s: JobState, o: SnapshotOptions, ids: IdGen, clock: Clock): List<Event> {
        val t = clock.now()
        fun id() = ids.next()
        val out = ArrayList<Event>()
        out += JobCreated(id(), t, o.title, o.kind, o.fromTemplateTitle)

        val rooms = s.liveRooms
        for ((i, r) in rooms.withIndex()) out += RoomAdded(id(), t, r.id, r.name, i)
        for (r in rooms) for ((i, z) in s.zonesOf(r.id).withIndex()) out += ZoneAdded(id(), t, z.id, r.id, z.name, i)
        val liveRoomIds = rooms.map { it.id }.toSet()
        val liveZoneIds = s.zones.values.filter { !it.removed }.map { it.id }.toSet()
        fun roomOk(r: String?) = r?.takeIf { it in liveRoomIds }
        fun zoneOk(z: String?) = z?.takeIf { it in liveZoneIds }

        // Items: plain items directly; groups as source item + split so numbers and group totals survive.
        val live = s.liveItems
        val grouped = live.filter { it.groupId != null }.groupBy { it.groupId!! }
        for (it in live.filter { it.groupId == null }) out += itemAdded(id(), t, it, it.number, it.counts.required, roomOk(it.destRoomId), zoneOk(it.destZoneId))
        for ((gid, members) in grouped) {
            val g = s.groups[gid] ?: continue
            val src = members.first()
            val sourceId = id()
            out += ItemAdded(id(), t, sourceId, g.number, g.label, src.kind, members.sumOf { it.counts.required }, null, null, "")
            out += ItemSplit(id(), t, sourceId, gid, members.sortedBy { it.number }.map { m ->
                SplitPart(m.id, m.number, m.counts.required, roomOk(m.destRoomId), zoneOk(m.destZoneId), m.destNote)
            })
        }
        for (it in live) {
            if (o.keepTemporaryChanges) {
                if (it.sourceNote.isNotEmpty()) out += ItemEdited(id(), t, it.id, ItemField.SOURCE_NOTE, null, it.sourceNote)
                if (it.boxNote.isNotEmpty()) out += ItemEdited(id(), t, it.id, ItemField.BOX_NOTE, null, it.boxNote)
                if (o.keepImages && it.sourcePhotoId != null) out += ItemEdited(id(), t, it.id, ItemField.SOURCE_PHOTO, null, it.sourcePhotoId)
            }
            if (o.keepImages && it.detailPhotoId != null) out += ItemEdited(id(), t, it.id, ItemField.DETAIL_PHOTO, null, it.detailPhotoId)
        }

        if (o.keepImages) {
            for (r in rooms) for (v in s.viewsOf(r.id)) {
                val anchors = s.anchorsOnView(v.id).filter { s.items[it.itemId]?.removed == false }
                for ((idx, rev) in v.revisions.withIndex()) {
                    out += if (idx == 0) ViewAdded(id(), t, v.id, v.roomId, zoneOk(v.zoneId), v.label, rev.photo)
                    else ViewReplaced(id(), t, v.id, rev.revision, rev.photo)
                    for (a in anchors.filter { it.revision == rev.revision }) {
                        out += AnchorPlaced(id(), t, a.id, a.itemId, v.id, rev.revision, a.x, a.y, a.region)
                    }
                }
            }
        }

        if (o.keepCounts) {
            val entries = ArrayList<CountEntry>()
            for (it in live) {
                if (it.counts.returned > 0) entries += CountEntry(it.id, CountOp.RETURN, it.counts.returned)
                if (it.counts.blocked > 0) {
                    val reasons = it.blockReasons
                    // Keep reasons readable: first unit carries the joined reasons, the rest none.
                    entries += CountEntry(it.id, CountOp.BLOCK, it.counts.blocked, reasons.joinToString("; ").ifEmpty { null })
                }
            }
            if (entries.isNotEmpty()) out += CountChanged(id(), t, entries)
        }
        for (it in live) {
            for (n in it.notes) {
                if ((n.private && o.keepPrivateNotes) || (!n.private && o.keepSharedNotes)) out += NoteAdded(id(), t, it.id, n.id, n.text, n.private)
            }
            if (o.keepHostReview && it.hostReview) out += HostReviewSet(id(), t, it.id, false, true)
        }
        if (o.keepBundles) {
            for (b in s.bundles.values.filter { !it.removed }) {
                val members = b.itemIds.filter { s.items[it]?.removed == false }
                if (members.isNotEmpty()) out += BundleCreated(id(), t, b.id, b.name, members)
            }
        }
        if (o.keepImages && o.keepAfterPhotos) {
            for (a in s.afterPhotos.values.filter { !it.removed }) {
                val v = s.views[a.viewId]?.takeIf { !it.removed } ?: continue
                if (v.revisions.none { it.revision == a.revision }) continue
                out += AfterPhotoAdded(id(), t, a.viewId, a.revision, a.photo)
                if (a.landmarks.isNotEmpty()) out += LandmarksSet(id(), t, a.photo.photoId, emptyList(), a.landmarks)
            }
        }
        if (o.keepImages && o.keepPrivacyEdits) {
            for ((pid, edit) in s.privacy) if (edit != PrivacyEdit()) out += PrivacySet(id(), t, pid, PrivacyEdit(), edit)
        }
        if (o.keepCounts && o.keepClosure && s.closure != Closure.OPEN) {
            val blocked = live.filter { it.counts.blocked > 0 }.map { it.id }
            out += JobClosed(id(), t, if (s.closure == Closure.CLOSED_ALL_RETURNED) CloseMode.ALL_RETURNED else CloseMode.WITH_EXCEPTIONS, blocked)
        }
        return out
    }

    private fun itemAdded(eid: String, t: Long, it: Item, number: Int, qty: Int, room: String?, zone: String?) =
        ItemAdded(eid, t, it.id, number, it.label, it.kind, qty, room, zone, it.destNote, detect = it.detect)

    /** Photo ids referenced by a snapshot event list (what an archive must carry). */
    fun referencedPhotos(events: List<Event>): Set<String> {
        val out = LinkedHashSet<String>()
        for (e in events) when (e) {
            is ViewAdded -> out += e.photo.photoId
            is ViewReplaced -> out += e.photo.photoId
            is AfterPhotoAdded -> out += e.photo.photoId
            is ItemEdited -> if ((e.field == ItemField.DETAIL_PHOTO || e.field == ItemField.SOURCE_PHOTO) && e.to != null) out += e.to
            else -> {}
        }
        return out
    }
}
