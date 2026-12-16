package dev.tmp.handback.domain.model

import kotlinx.serialization.Serializable

/** A job is either a live restoration job or a reusable venue template. */
@Serializable
enum class JobKind { JOB, TEMPLATE }

/** Physical units are counted; tasks are manual checklist lines that never add to unit totals. */
@Serializable
enum class ItemKind { PHYSICAL, TASK }

@Serializable
enum class Closure { OPEN, CLOSED_ALL_RETURNED, CLOSED_WITH_EXCEPTIONS }

/** Normalized rectangle on the canonical upright image, all values in [0,1]. */
@Serializable
data class NRect(val l: Double, val t: Double, val r: Double, val b: Double) {
    init {
        require(l.isFinite() && t.isFinite() && r.isFinite() && b.isFinite()) { "non-finite rect" }
        require(l in 0.0..1.0 && r in 0.0..1.0 && t in 0.0..1.0 && b in 0.0..1.0) { "rect outside image" }
        require(l < r && t < b) { "empty rect" }
    }
    val width get() = r - l
    val height get() = b - t
    fun contains(x: Double, y: Double) = x in l..r && y in t..b
}

@Serializable
data class PhotoRef(val photoId: String, val width: Int, val height: Int) {
    init { require(width > 0 && height > 0) { "photo dimensions must be positive" } }
}

data class Room(val id: String, val name: String, val order: Int, val removed: Boolean = false)

data class Zone(val id: String, val roomId: String, val name: String, val order: Int, val removed: Boolean = false)

data class ViewRevision(val revision: Int, val photo: PhotoRef)

/** A reference angle of a room ("From the stage"). Replacing the photo adds a revision. */
data class RefView(
    val id: String,
    val roomId: String,
    val zoneId: String?,
    val label: String,
    val revisions: List<ViewRevision>,
    val removed: Boolean = false,
) {
    val current: ViewRevision get() = revisions.last()
}

/**
 * Nonnegative integer counts. The invariant returned + blocked + pending = required holds by construction:
 * pending is derived and the constructor rejects any combination that would make it negative.
 */
data class Counts(val required: Int, val returned: Int = 0, val blocked: Int = 0) {
    init {
        require(required >= 1) { "required must be positive" }
        require(returned >= 0 && blocked >= 0) { "counts must be nonnegative" }
        require(returned + blocked <= required) { "accounted exceeds required" }
    }
    val pending: Int get() = required - returned - blocked
    val accounted: Int get() = returned + blocked
}

data class Note(val id: String, val text: String, val private: Boolean)

data class Item(
    val id: String,
    val number: Int,
    val label: String,
    val kind: ItemKind,
    val counts: Counts,
    val destRoomId: String?,
    val destZoneId: String?,
    val destNote: String,
    /** Temporary change: where the thing is right now ("moved backstage"). Separate from the destination. */
    val sourceNote: String = "",
    /** Temporary change: the box or container it was put in. */
    val boxNote: String = "",
    val sourcePhotoId: String? = null,
    val detailPhotoId: String? = null,
    val groupId: String? = null,
    val blockReasons: List<String> = emptyList(),
    val notes: List<Note> = emptyList(),
    val hostReview: Boolean = false,
    val removed: Boolean = false,
    /** Detector class ("chair") when the item was proposed by object detection; used to suggest counts later. */
    val detect: String? = null,
)

/**
 * An item distributed across several destinations. The group stores its total explicitly and every
 * member is a counted item; the group itself is never counted, so parent and child quantities can't be added.
 */
data class ItemGroup(val id: String, val number: Int, val label: String, val total: Int, val memberIds: List<String>, val removed: Boolean = false)

data class Anchor(
    val id: String,
    val itemId: String,
    val viewId: String,
    val revision: Int,
    val x: Double,
    val y: Double,
    val region: NRect? = null,
    val needsRemap: Boolean = false,
    val removed: Boolean = false,
)

/** A local bundle of moves, e.g. "Back to the cupboard". Members keep their own counts. */
data class Bundle(val id: String, val name: String, val itemIds: List<String>, val removed: Boolean = false)

@Serializable
data class LandmarkPair(val refX: Double, val refY: Double, val afterX: Double, val afterY: Double) {
    init {
        require(listOf(refX, refY, afterX, afterY).all { it.isFinite() && it in 0.0..1.0 }) { "landmark outside image" }
    }
}

data class AfterPhoto(
    val photo: PhotoRef,
    val viewId: String,
    val revision: Int,
    val landmarks: List<LandmarkPair> = emptyList(),
    val removed: Boolean = false,
)

/** Export-only privacy edits for one photo: opaque masks and an optional crop. Originals are never modified. */
@Serializable
data class PrivacyEdit(val masks: List<NRect> = emptyList(), val crop: NRect? = null)

data class JobState(
    val jobId: String,
    val title: String = "",
    val kind: JobKind = JobKind.JOB,
    val createdAt: Long = 0,
    val rooms: Map<String, Room> = emptyMap(),
    val zones: Map<String, Zone> = emptyMap(),
    val views: Map<String, RefView> = emptyMap(),
    val items: Map<String, Item> = emptyMap(),
    val groups: Map<String, ItemGroup> = emptyMap(),
    val anchors: Map<String, Anchor> = emptyMap(),
    val bundles: Map<String, Bundle> = emptyMap(),
    val afterPhotos: Map<String, AfterPhoto> = emptyMap(),
    val privacy: Map<String, PrivacyEdit> = emptyMap(),
    val closure: Closure = Closure.OPEN,
    val appliedEventIds: Set<String> = emptySet(),
    val compensatedIds: Set<String> = emptySet(),
    /** Ordered ids of applied events; used by undo to find the latest action. */
    val log: List<String> = emptyList(),
    val created: Boolean = false,
) {
    val liveRooms: List<Room> get() = rooms.values.filter { !it.removed }.sortedBy { it.order }
    fun zonesOf(roomId: String): List<Zone> = zones.values.filter { it.roomId == roomId && !it.removed }.sortedBy { it.order }
    /** Angles of a room in the order they were added (state is rebuilt from the event log, so the order is stable). */
    fun viewsOf(roomId: String): List<RefView> = views.values.filter { it.roomId == roomId && !it.removed }
    val liveItems: List<Item> get() = items.values.filter { !it.removed }.sortedBy { it.number }
    fun anchorsOf(itemId: String): List<Anchor> = anchors.values.filter { it.itemId == itemId && !it.removed }
    fun anchorsOnView(viewId: String): List<Anchor> = anchors.values.filter { it.viewId == viewId && !it.removed }
    val nextNumber: Int get() = ((items.values.map { it.number }) + groups.values.map { it.number }).maxOrNull()?.plus(1) ?: 1
    val isClosed: Boolean get() = closure != Closure.OPEN
}
