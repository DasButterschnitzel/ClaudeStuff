package dev.tmp.handback.domain.event

import dev.tmp.handback.domain.model.ItemKind
import dev.tmp.handback.domain.model.JobKind
import dev.tmp.handback.domain.model.LandmarkPair
import dev.tmp.handback.domain.model.NRect
import dev.tmp.handback.domain.model.PhotoRef
import dev.tmp.handback.domain.model.PrivacyEdit
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Immutable job events. Every mutation is one event with a unique id, so replaying the same event is a no-op.
 * Undo never deletes history: it appends a compensating event whose [compensates] names the undone event.
 * Persisted data is locale-neutral: labels are user text, never translated UI strings.
 */
@Serializable
sealed class Event {
    abstract val id: String
    abstract val at: Long
    abstract val compensates: String?
}

@Serializable @SerialName("job_created")
data class JobCreated(override val id: String, override val at: Long, val title: String, val kind: JobKind, val fromTemplateTitle: String? = null, override val compensates: String? = null) : Event()

@Serializable @SerialName("job_renamed")
data class JobRenamed(override val id: String, override val at: Long, val from: String, val to: String, override val compensates: String? = null) : Event()

@Serializable @SerialName("room_added")
data class RoomAdded(override val id: String, override val at: Long, val roomId: String, val name: String, val order: Int, override val compensates: String? = null) : Event()

@Serializable @SerialName("room_renamed")
data class RoomRenamed(override val id: String, override val at: Long, val roomId: String, val from: String, val to: String, override val compensates: String? = null) : Event()

@Serializable @SerialName("room_removed")
data class RoomRemoved(override val id: String, override val at: Long, val roomId: String, val restore: Boolean = false, override val compensates: String? = null) : Event()

@Serializable @SerialName("zone_added")
data class ZoneAdded(override val id: String, override val at: Long, val zoneId: String, val roomId: String, val name: String, val order: Int, override val compensates: String? = null) : Event()

@Serializable @SerialName("zone_renamed")
data class ZoneRenamed(override val id: String, override val at: Long, val zoneId: String, val from: String, val to: String, override val compensates: String? = null) : Event()

@Serializable @SerialName("zone_removed")
data class ZoneRemoved(override val id: String, override val at: Long, val zoneId: String, val restore: Boolean = false, override val compensates: String? = null) : Event()

@Serializable @SerialName("view_added")
data class ViewAdded(override val id: String, override val at: Long, val viewId: String, val roomId: String, val zoneId: String?, val label: String, val photo: PhotoRef, override val compensates: String? = null) : Event()

@Serializable @SerialName("view_relabeled")
data class ViewRelabeled(override val id: String, override val at: Long, val viewId: String, val from: String, val to: String, override val compensates: String? = null) : Event()

@Serializable @SerialName("view_removed")
data class ViewRemoved(override val id: String, override val at: Long, val viewId: String, val restore: Boolean = false, override val compensates: String? = null) : Event()

/** Replaces the reference photo with a new revision. Anchors on older revisions are flagged for human remapping. */
@Serializable @SerialName("view_replaced")
data class ViewReplaced(override val id: String, override val at: Long, val viewId: String, val revision: Int, val photo: PhotoRef, override val compensates: String? = null) : Event()

/** Compensation for [ViewReplaced]: drops that revision and clears the remap flags it caused. */
@Serializable @SerialName("view_replacement_reverted")
data class ViewReplacementReverted(override val id: String, override val at: Long, val viewId: String, val revision: Int, val anchorIds: List<String>, override val compensates: String? = null) : Event()

/** Where a pin goes: canonical upright normalized coordinates on one view revision, optional region. */
@Serializable
data class AnchorSpec(val anchorId: String, val viewId: String, val revision: Int, val x: Double, val y: Double, val region: NRect? = null)

/** Adds an item; the first pin travels in the same event so one undo removes both. */
@Serializable @SerialName("item_added")
data class ItemAdded(
    override val id: String, override val at: Long,
    val itemId: String, val number: Int, val label: String, val kind: ItemKind, val required: Int,
    val destRoomId: String?, val destZoneId: String?, val destNote: String,
    val anchor: AnchorSpec? = null,
    override val compensates: String? = null,
    /** Detector class when the item came from object detection. */
    val detect: String? = null,
) : Event()

/** Field edit with both old and new value so it can be compensated exactly. */
@Serializable
enum class ItemField { LABEL, DEST_ROOM, DEST_ZONE, DEST_NOTE, SOURCE_NOTE, BOX_NOTE, SOURCE_PHOTO, DETAIL_PHOTO }

@Serializable @SerialName("item_edited")
data class ItemEdited(override val id: String, override val at: Long, val itemId: String, val field: ItemField, val from: String?, val to: String?, override val compensates: String? = null) : Event()

@Serializable @SerialName("quantity_changed")
data class QuantityChanged(override val id: String, override val at: Long, val itemId: String, val from: Int, val to: Int, override val compensates: String? = null) : Event()

@Serializable @SerialName("item_removed")
data class ItemRemoved(override val id: String, override val at: Long, val itemId: String, val restore: Boolean = false, val anchorIds: List<String> = emptyList(), override val compensates: String? = null) : Event()

@Serializable
enum class CountOp { RETURN, UNRETURN, BLOCK, UNBLOCK, RECOVER, UNRECOVER }

/**
 * All count changes go through this event.
 * RETURN pending→returned, BLOCK pending→blocked, RECOVER blocked→returned (explicit),
 * UNRETURN/UNBLOCK/UNRECOVER are their exact inverses (used by corrections and undo).
 */
@Serializable
data class CountEntry(val itemId: String, val op: CountOp, val qty: Int, val reason: String? = null)

/** One user action may touch several items (a bundle); all entries apply atomically or not at all. */
@Serializable @SerialName("count")
data class CountChanged(override val id: String, override val at: Long, val entries: List<CountEntry>, override val compensates: String? = null) : Event()

@Serializable @SerialName("note_added")
data class NoteAdded(override val id: String, override val at: Long, val itemId: String, val noteId: String, val text: String, val private: Boolean, override val compensates: String? = null) : Event()

@Serializable @SerialName("note_removed")
data class NoteRemoved(override val id: String, override val at: Long, val itemId: String, val noteId: String, val text: String, val private: Boolean, val restore: Boolean = false, override val compensates: String? = null) : Event()

@Serializable @SerialName("host_review")
data class HostReviewSet(override val id: String, override val at: Long, val itemId: String, val from: Boolean, val to: Boolean, override val compensates: String? = null) : Event()

@Serializable
data class SplitPart(val itemId: String, val number: Int, val qty: Int, val destRoomId: String?, val destZoneId: String?, val destNote: String)

/** Splits one item into a group of parts at several destinations. Sum of parts equals the item's quantity. */
@Serializable @SerialName("item_split")
data class ItemSplit(override val id: String, override val at: Long, val sourceItemId: String, val groupId: String, val parts: List<SplitPart>, override val compensates: String? = null) : Event()

@Serializable @SerialName("item_unsplit")
data class ItemUnsplit(override val id: String, override val at: Long, val sourceItemId: String, val groupId: String, override val compensates: String? = null) : Event()

@Serializable @SerialName("anchor_placed")
data class AnchorPlaced(override val id: String, override val at: Long, val anchorId: String, val itemId: String, val viewId: String, val revision: Int, val x: Double, val y: Double, val region: NRect? = null, override val compensates: String? = null) : Event()

@Serializable @SerialName("anchor_moved")
data class AnchorMoved(override val id: String, override val at: Long, val anchorId: String, val fromRevision: Int, val fromX: Double, val fromY: Double, val toRevision: Int, val toX: Double, val toY: Double, val fromNeedsRemap: Boolean = false, override val compensates: String? = null) : Event()

@Serializable @SerialName("anchor_removed")
data class AnchorRemoved(override val id: String, override val at: Long, val anchorId: String, val restore: Boolean = false, override val compensates: String? = null) : Event()

@Serializable @SerialName("bundle_created")
data class BundleCreated(override val id: String, override val at: Long, val bundleId: String, val name: String, val itemIds: List<String>, override val compensates: String? = null) : Event()

@Serializable @SerialName("bundle_removed")
data class BundleRemoved(override val id: String, override val at: Long, val bundleId: String, val restore: Boolean = false, override val compensates: String? = null) : Event()

@Serializable @SerialName("after_photo_added")
data class AfterPhotoAdded(override val id: String, override val at: Long, val viewId: String, val revision: Int, val photo: PhotoRef, override val compensates: String? = null) : Event()

@Serializable @SerialName("after_photo_removed")
data class AfterPhotoRemoved(override val id: String, override val at: Long, val photoId: String, val restore: Boolean = false, override val compensates: String? = null) : Event()

@Serializable @SerialName("landmarks_set")
data class LandmarksSet(override val id: String, override val at: Long, val photoId: String, val from: List<LandmarkPair>, val to: List<LandmarkPair>, override val compensates: String? = null) : Event()

@Serializable @SerialName("privacy_set")
data class PrivacySet(override val id: String, override val at: Long, val photoId: String, val from: PrivacyEdit, val to: PrivacyEdit, override val compensates: String? = null) : Event()

@Serializable
enum class CloseMode { ALL_RETURNED, WITH_EXCEPTIONS }

/** Closing never converts blocked units into returns. WITH_EXCEPTIONS must acknowledge exactly the blocked items. */
@Serializable @SerialName("job_closed")
data class JobClosed(override val id: String, override val at: Long, val mode: CloseMode, val acknowledgedBlocked: List<String>, override val compensates: String? = null) : Event()

@Serializable @SerialName("job_reopened")
data class JobReopened(override val id: String, override val at: Long, val previousMode: CloseMode, override val compensates: String? = null) : Event()

object EventJson {
    val json: Json = Json {
        classDiscriminator = "t"
        ignoreUnknownKeys = false
        encodeDefaults = false
        explicitNulls = false
    }
    fun encode(e: Event): String = json.encodeToString(Event.serializer(), e)
    fun decode(s: String): Event = json.decodeFromString(Event.serializer(), s)
}
