package dev.tmp.handback.domain.archive

import dev.tmp.handback.domain.event.AfterPhotoAdded
import dev.tmp.handback.domain.event.AfterPhotoRemoved
import dev.tmp.handback.domain.event.Event
import dev.tmp.handback.domain.event.ItemEdited
import dev.tmp.handback.domain.event.ItemField
import dev.tmp.handback.domain.event.LandmarksSet
import dev.tmp.handback.domain.event.PrivacySet
import dev.tmp.handback.domain.event.ViewAdded
import dev.tmp.handback.domain.event.ViewReplaced
import dev.tmp.handback.domain.model.PhotoRef

/**
 * Rewrites every photo reference in an event list. Used when an archive is imported: each archived photo is
 * re-normalized into local storage under a fresh id (and possibly new pixel size), so the imported snapshot
 * never shares or overwrites a photo of an existing job. Normalized anchor coordinates stay valid because the
 * aspect ratio is preserved.
 */
object PhotoRemap {
    fun remap(events: List<Event>, map: Map<String, PhotoRef>): List<Event> = events.map { e ->
        fun id(x: String?): String? = x?.let { map[it]?.photoId ?: it }
        fun ref(r: PhotoRef): PhotoRef = map[r.photoId] ?: r
        when (e) {
            is ViewAdded -> e.copy(photo = ref(e.photo))
            is ViewReplaced -> e.copy(photo = ref(e.photo))
            is ItemEdited ->
                if (e.field == ItemField.SOURCE_PHOTO || e.field == ItemField.DETAIL_PHOTO) e.copy(from = id(e.from), to = id(e.to)) else e
            is AfterPhotoAdded -> e.copy(photo = ref(e.photo))
            is AfterPhotoRemoved -> e.copy(photoId = id(e.photoId)!!)
            is LandmarksSet -> e.copy(photoId = id(e.photoId)!!)
            is PrivacySet -> e.copy(photoId = id(e.photoId)!!)
            else -> e
        }
    }
}
