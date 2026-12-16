package dev.tmp.handback.export

import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.TextUtils
import dev.tmp.handback.BuildConfig
import dev.tmp.handback.R
import dev.tmp.handback.data.JobDoc
import dev.tmp.handback.data.PhotoStore
import dev.tmp.handback.domain.archive.ArchiveFormat
import dev.tmp.handback.domain.archive.ArchiveKind
import dev.tmp.handback.domain.archive.Snapshot
import dev.tmp.handback.domain.archive.SnapshotOptions
import dev.tmp.handback.domain.engine.RandomIds
import dev.tmp.handback.domain.engine.SystemClock
import dev.tmp.handback.domain.export.Bidi
import dev.tmp.handback.domain.export.HLine
import dev.tmp.handback.domain.export.Handoff
import dev.tmp.handback.domain.export.HandoffBuilder
import dev.tmp.handback.domain.export.HandoffStrings
import dev.tmp.handback.domain.export.MetadataStripper
import dev.tmp.handback.domain.export.PdfWriter
import dev.tmp.handback.domain.export.Raster
import dev.tmp.handback.domain.export.SafeCopy
import dev.tmp.handback.domain.export.TextSummary
import dev.tmp.handback.domain.model.ItemKind
import dev.tmp.handback.domain.model.JobState
import dev.tmp.handback.domain.model.PrivacyEdit
import dev.tmp.handback.domain.query.JobStatus
import dev.tmp.handback.domain.query.Summary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/** Hand-over wording from Android resources, so PDF and text summary follow the app language. */
class AndroidHandoffStrings(private val r: Resources) : HandoffStrings {
    private val rtl = r.configuration.layoutDirection == android.view.View.LAYOUT_DIRECTION_RTL
    private fun iso(s: String) = Bidi.isolate(s, rtl)
    override fun heading(title: String) = r.getString(R.string.doc_heading, iso(title))
    override fun status(status: JobStatus) = r.getString(statusRes(status))
    override fun draftNotice(left: Int) = r.getString(R.string.doc_draft, r.getQuantityString(R.plurals.left_count, left, left))
    override fun totals(s: Summary) = r.getString(R.string.doc_totals, s.unitsReturned, s.unitsRequired, s.unitsBlocked, s.unitsPending)
    override fun tasks(s: Summary) = if (s.tasksTotal == 0) null else r.getString(R.string.doc_tasks, s.tasksDone, s.tasksTotal, s.tasksBlocked)
    override fun room(name: String?) = name?.let { iso(it) } ?: r.getString(R.string.doc_room_none)
    override fun zone(name: String) = iso(name)
    override fun line(l: HLine): String = if (l.kind == ItemKind.TASK) {
        val st = when { l.returned > 0 -> R.string.counts_task_done; l.blocked > 0 -> R.string.counts_task_blocked; else -> R.string.counts_task_open }
        r.getString(R.string.doc_line_task, l.number, iso(l.label), r.getString(st))
    } else {
        val c = r.getString(R.string.counts_back, l.returned, l.required) +
            if (l.blocked > 0) " · " + r.getQuantityString(R.plurals.missing_count, l.blocked, l.blocked) else ""
        r.getString(R.string.doc_line, l.number, iso(l.label), c)
    }
    override fun destination(note: String) = r.getString(R.string.doc_destination, iso(note))
    override fun nowAt(note: String) = r.getString(R.string.doc_now_at, iso(note))
    override fun inBox(note: String) = r.getString(R.string.doc_in_box, iso(note))
    override fun blocked(l: HLine): String {
        val why = l.blockReasons.filter { it.isNotBlank() }.joinToString("; ") { iso(it) }.ifEmpty { r.getString(R.string.doc_reason_none) }
        return if (l.kind == ItemKind.TASK) r.getString(R.string.doc_blocked_task, l.number, iso(l.label), why)
        else r.getString(R.string.doc_blocked, l.number, iso(l.label), l.blocked, why)
    }
    override fun note(text: String) = r.getString(R.string.doc_note, iso(text))
    override fun exceptionsHeading() = r.getString(R.string.doc_exceptions)
    override fun hostReviewHeading() = r.getString(R.string.doc_host_review)
    override fun footer() = r.getString(R.string.doc_footer)

    companion object {
        fun statusRes(s: JobStatus) = when (s) {
            JobStatus.EMPTY -> R.string.status_empty
            JobStatus.STILL_OPEN -> R.string.status_open
            JobStatus.READY_ALL_RETURNED -> R.string.status_ready
            JobStatus.READY_WITH_EXCEPTIONS -> R.string.status_ready_exceptions
            JobStatus.CLOSED_ALL_RETURNED -> R.string.status_closed_all
            JobStatus.CLOSED_WITH_EXCEPTIONS -> R.string.status_closed_exceptions
        }
    }
}

sealed class ExportResult {
    data class Ok(val file: File) : ExportResult()
    data class Failed(val noSpace: Boolean) : ExportResult()
}

/**
 * Every export is written to a temporary file and renamed only when complete, so an interrupted export never
 * leaves a half-written file behind. All pixels come from privacy-safe copies.
 */
class Exporter(private val context: Context, private val photos: PhotoStore) {

    private fun res(): Resources = context.resources
    private fun locale(): Locale = res().configuration.locales[0]
    private fun rtl(): Boolean = TextUtils.getLayoutDirectionFromLocale(locale()) == android.view.View.LAYOUT_DIRECTION_RTL

    fun text(state: JobState): String = TextSummary.format(HandoffBuilder.build(state), AndroidHandoffStrings(res()))

    private fun safeName(title: String, ext: String): String {
        val base = title.replace(Regex("[^\\p{L}\\p{N} _-]"), "").trim().take(40).ifEmpty { "handback" }
        return "$base.$ext"
    }

    private inline fun atomically(name: String, write: (FileOutputStream) -> Unit): ExportResult {
        val dir = File(photos.shareDir, System.nanoTime().toString()).apply { mkdirs() }
        val part = File(dir, ".$name.part")
        val target = File(dir, name)
        return try {
            if (!photos.hasSpace(16L * 1024 * 1024)) return ExportResult.Failed(noSpace = true)
            FileOutputStream(part).use { write(it); it.fd.sync() }
            if (!part.renameTo(target)) throw IOException("rename")
            ExportResult.Ok(target)
        } catch (e: IOException) {
            part.delete(); dir.delete()
            ExportResult.Failed(PhotoStore.isNoSpace(e))
        } catch (e: OutOfMemoryError) {
            part.delete(); dir.delete()
            ExportResult.Failed(false)
        }
    }

    suspend fun pdf(state: JobState, withPhotos: Boolean): ExportResult = withContext(Dispatchers.Default) {
        val h = HandoffBuilder.build(state)
        val renderer = ChecklistRenderer(res(), AndroidHandoffStrings(res()), rtl(), withPhotos) { photoId, maxSide ->
            photos.raster(photoId, maxSide)?.let { SafeCopy.make(it, state.privacy[photoId] ?: PrivacyEdit(), maxSide) }
        }
        val pages = renderer.paginate(state, h)
        atomically(safeName(state.title, "pdf")) { out ->
            PdfWriter.write(out, pages.size, { i -> PdfWriter.Page(renderer.render(pages, i)) }, state.title, locale().toLanguageTag())
        }
    }

    /** Pixels exactly as they would leave the phone, for the privacy preview. */
    suspend fun preview(state: JobState, photoId: String, fullFrame: Boolean): Bitmap? = withContext(Dispatchers.Default) {
        val src = photos.raster(photoId, 1600) ?: return@withContext null
        val edit = state.privacy[photoId] ?: PrivacyEdit()
        val safe = if (fullFrame) SafeCopy.makeFullFrame(src, edit, 1600) else SafeCopy.make(src, edit, 1600)
        toBitmap(safe)
    }

    suspend fun archive(doc: JobDoc, kind: ArchiveKind): ExportResult = withContext(Dispatchers.Default) {
        val s = doc.state
        val opts = if (kind == ArchiveKind.SHAREABLE) SnapshotOptions.shareable(s.title) else SnapshotOptions.privateBackup(s.title)
        val events = Snapshot.build(s, opts, RandomIds, SystemClock)
        val ids = Snapshot.referencedPhotos(events)
        val sources = ArrayList<ArchiveFormat.PhotoSource>()
        for (id in ids) {
            val bytes = if (kind == ArchiveKind.SHAREABLE) {
                val src = photos.raster(id, PhotoStore.MAX_SIDE) ?: continue
                encodeJpeg(SafeCopy.makeFullFrame(src, s.privacy[id] ?: PrivacyEdit(), 2048))
            } else {
                photos.file(id).takeIf { it.isFile }?.readBytes()?.let { MetadataStripper.strip(it) } ?: continue
            }
            sources += ArchiveFormat.PhotoSource(id, "jpg", bytes)
        }
        val available = sources.map { it.id }.toSet()
        // A photo that can no longer be read is left out; its items stay as photo-free lines.
        val usable = if (available.containsAll(ids)) events else Snapshot.build(s, opts.copy(keepImages = false), RandomIds, SystemClock)
        val photosOut = if (usable === events) sources else emptyList()
        atomically(safeName(s.title, "handback")) { out ->
            ArchiveFormat.write(out, kind, s.title, BuildConfig.VERSION_NAME, System.currentTimeMillis(), usable, photosOut)
        }
    }

    companion object {
        fun toBitmap(r: Raster): Bitmap = Bitmap.createBitmap(r.pixels, r.width, r.height, Bitmap.Config.ARGB_8888)

        fun encodeJpeg(r: Raster, quality: Int = 86): ByteArray {
            val bmp = toBitmap(r)
            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, quality, out)
            bmp.recycle()
            return MetadataStripper.strip(out.toByteArray())
        }

        fun fromBitmap(b: Bitmap): Raster {
            val px = IntArray(b.width * b.height)
            b.getPixels(px, 0, b.width, 0, 0, b.width, b.height)
            return Raster(b.width, b.height, px).forceOpaque()
        }
    }
}

/**
 * Lays out the hand-over checklist on A4 pages at 150 dpi using the platform text engine (all scripts, RTL,
 * bidi isolation), then rasterizes each page. Thumbnails are cut from privacy-safe copies only.
 */
class ChecklistRenderer(
    private val r: Resources,
    private val t: AndroidHandoffStrings,
    private val rtl: Boolean,
    private val withPhotos: Boolean,
    private val safeRaster: (String, Int) -> Raster?,
) {
    private val w = 1240; private val h = 1754; private val m = 96
    private val ink = 0xFF172B30.toInt(); private val grey = 0xFF55656A.toInt(); private val marker = 0xFFF4C84C.toInt()
    private val red = 0xFFB3412E.toInt()
    private val dir = if (rtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR

    private fun paint(size: Float, bold: Boolean = false, color: Int = ink) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size; this.color = color; typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }
    private val pTitle = paint(46f, true); private val pH2 = paint(34f, true); private val pH3 = paint(28f, true)
    private val pBody = paint(26f); private val pBodyBold = paint(26f, true); private val pSmall = paint(22f, color = grey)

    private fun layout(text: CharSequence, p: TextPaint, width: Int): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, p, width).setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(dir).setLineSpacing(4f, 1f).setIncludePad(false).build()

    abstract class Block(val height: Int) { abstract fun draw(c: Canvas, y: Int) }

    private inner class TextBlock(val l: StaticLayout, val gapAfter: Int, val band: Int? = null) : Block(l.height + gapAfter + (if (band != null) 24 else 0)) {
        override fun draw(c: Canvas, y: Int) {
            var top = y
            if (band != null) {
                c.drawRect(m.toFloat(), y.toFloat(), (w - m).toFloat(), (y + l.height + 24).toFloat(), Paint().apply { color = band })
                top += 12
            }
            c.save(); c.translate((m + if (band != null) 16 else 0).toFloat(), top.toFloat()); l.draw(c); c.restore()
        }
    }

    private inner class RuleBlock : Block(18) {
        override fun draw(c: Canvas, y: Int) {
            c.drawRect(m.toFloat(), (y + 6).toFloat(), (w - m).toFloat(), (y + 8).toFloat(), Paint().apply { color = 0xFFD9D1BF.toInt() })
        }
    }

    private inner class LineBlock(val line: HLine, val main: StaticLayout, val details: StaticLayout?, val thumb: Bitmap?) :
        Block(max(main.height + (details?.height ?: 0) + 8, if (thumb != null) THUMB_H else 0) + 22) {
        override fun draw(c: Canvas, y: Int) {
            val box = 32
            val boxX = if (rtl) w - m - box else m
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = ink }
            val rect = RectF(boxX.toFloat(), (y + 2).toFloat(), (boxX + box).toFloat(), (y + 2 + box).toFloat())
            val allBack = line.pending == 0 && line.blocked == 0
            when {
                allBack -> {
                    c.drawRect(rect, Paint().apply { color = ink })
                    val check = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 5f; color = Color.WHITE; strokeCap = Paint.Cap.ROUND }
                    c.drawLine(rect.left + 7, rect.centerY(), rect.left + 14, rect.bottom - 8, check)
                    c.drawLine(rect.left + 14, rect.bottom - 8, rect.right - 6, rect.top + 8, check)
                }
                line.blocked > 0 && line.pending == 0 -> {
                    c.drawRect(rect, stroke.apply { color = red })
                    c.drawLine(rect.left + 8, rect.centerY(), rect.right - 8, rect.centerY(), stroke.apply { strokeWidth = 5f })
                }
                else -> c.drawRect(rect, stroke)
            }
            val textW = textWidth(thumb != null)
            val textX = if (rtl) w - m - box - 20 - textW else m + box + 20
            c.save(); c.translate(textX.toFloat(), y.toFloat()); main.draw(c)
            details?.let { c.translate(0f, (main.height + 8).toFloat()); it.draw(c) }
            c.restore()
            thumb?.let {
                val tx = if (rtl) m else w - m - THUMB_W
                val dst = RectF(tx.toFloat(), y.toFloat(), (tx + THUMB_W).toFloat(), (y + THUMB_H).toFloat())
                c.drawBitmap(it, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
                c.drawRect(dst, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = 0xFFD9D1BF.toInt() })
            }
        }
    }

    private fun textWidth(hasThumb: Boolean) = w - 2 * m - 52 - if (hasThumb) THUMB_W + 24 else 0

    data class Placed(val block: Block, val y: Int)

    fun paginate(s: JobState, h: Handoff): List<List<Placed>> {
        val blocks = ArrayList<Block>()
        val full = w - 2 * m
        blocks += TextBlock(layout(t.heading(h.title), pTitle, full), 10)
        blocks += TextBlock(layout(t.status(h.summary.status), pH3, full), 6)
        if (h.draft) blocks += TextBlock(layout(t.draftNotice(h.summary.left), pBodyBold, full - 32), 14, band = marker)
        blocks += TextBlock(layout(t.totals(h.summary), pBody, full), 4)
        t.tasks(h.summary)?.let { blocks += TextBlock(layout(it, pBody, full), 4) }
        blocks += RuleBlock()
        val thumbs = ThumbCache(s)
        fun lineBlock(l: HLine): Block {
            val thumb = if (withPhotos) thumbs.forLine(l) else null
            val tw = textWidth(thumb != null)
            val detail = buildList {
                if (l.destNote.isNotEmpty()) add(t.destination(l.destNote))
                if (l.sourceNote.isNotEmpty()) add(t.nowAt(l.sourceNote))
                if (l.boxNote.isNotEmpty()) add(t.inBox(l.boxNote))
                if (l.blocked > 0) add(t.blocked(l))
                l.sharedNotes.forEach { add(t.note(it)) }
            }.joinToString("\n")
            return LineBlock(l, layout(t.line(l), pBodyBold, tw), if (detail.isEmpty()) null else layout(detail, pSmall, tw), thumb)
        }
        for (room in h.rooms) {
            blocks += TextBlock(layout(t.room(room.name), pH2, full), 10)
            for (z in room.zones) {
                z.name?.let { blocks += TextBlock(layout(t.zone(it), pH3, full), 8) }
                z.lines.forEach { blocks += lineBlock(it) }
            }
        }
        if (h.exceptions.isNotEmpty()) {
            blocks += RuleBlock()
            blocks += TextBlock(layout(t.exceptionsHeading(), pH2, full), 10)
            h.exceptions.forEach { blocks += TextBlock(layout(t.blocked(it), pBody, full), 10) }
        }
        if (h.hostReview.isNotEmpty()) {
            blocks += RuleBlock()
            blocks += TextBlock(layout(t.hostReviewHeading(), pH2, full), 10)
            h.hostReview.forEach { blocks += TextBlock(layout(t.line(it), pBody, full), 10) }
        }
        blocks += RuleBlock()
        blocks += TextBlock(layout(t.footer(), pSmall, full), 0)

        val pages = ArrayList<List<Placed>>()
        var cur = ArrayList<Placed>()
        var y = m
        val bottom = this.h - m - 60
        for (b in blocks) {
            if (y + b.height > bottom && cur.isNotEmpty()) { pages += cur; cur = ArrayList(); y = m }
            cur += Placed(b, y); y += b.height
        }
        if (cur.isNotEmpty()) pages += cur
        return pages
    }

    fun render(pages: List<List<Placed>>, index: Int): Raster {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)
        for (p in pages[index]) p.block.draw(c, p.y)
        val footer = layout(r.getString(R.string.doc_page, index + 1, pages.size), pSmall, w - 2 * m)
        c.save(); c.translate(m.toFloat(), (h - m - 20).toFloat()); footer.draw(c); c.restore()
        val raster = Exporter.fromBitmap(bmp)
        bmp.recycle()
        return raster
    }

    /** Cuts a small window around the item's first pin from the safe copy of the photo the pin was placed on. */
    private inner class ThumbCache(val s: JobState) {
        private val safe = HashMap<String, Bitmap?>()
        fun forLine(l: HLine): Bitmap? {
            val anchor = s.anchorsOf(l.itemId).filter { s.views[it.viewId]?.removed == false }.minByOrNull { a -> l.pinnedViews.indexOf(a.viewId).let { if (it < 0) 99 else it } } ?: return null
            val view = s.views[anchor.viewId] ?: return null
            val photo = view.revisions.firstOrNull { it.revision == anchor.revision }?.photo ?: view.current.photo
            val src = safe.getOrPut(photo.photoId) { safeRaster(photo.photoId, 1400)?.let { Exporter.toBitmap(it) } } ?: return null
            val crop = s.privacy[photo.photoId]?.crop
            val ax = if (crop == null) anchor.x else (anchor.x - crop.l) / crop.width
            val ay = if (crop == null) anchor.y else (anchor.y - crop.t) / crop.height
            if (ax !in 0.0..1.0 || ay !in 0.0..1.0) return null
            val ww = min(src.width, (src.width * 0.38).toInt()); val wh = min(src.height, ww * THUMB_H / THUMB_W)
            val left = (ax * src.width - ww / 2).toInt().coerceIn(0, src.width - ww)
            val top = (ay * src.height - wh / 2).toInt().coerceIn(0, src.height - wh)
            val out = Bitmap.createBitmap(THUMB_W, THUMB_H, Bitmap.Config.ARGB_8888)
            val c = Canvas(out)
            c.drawBitmap(src, android.graphics.Rect(left, top, left + ww, top + wh), android.graphics.Rect(0, 0, THUMB_W, THUMB_H), Paint(Paint.FILTER_BITMAP_FLAG))
            val sx = THUMB_W.toFloat() / ww; val sy = THUMB_H.toFloat() / wh
            val px = ((ax * src.width - left) * sx).toFloat(); val py = ((ay * src.height - top) * sy).toFloat()
            val rad = 20f
            c.drawCircle(px, py, rad + 3, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink })
            c.drawCircle(px, py, rad, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = marker })
            val np = paint(22f, true).apply { textAlign = Paint.Align.CENTER }
            c.drawText(l.number.toString(), px, py + 8f, np)
            return out
        }
    }

    companion object {
        const val THUMB_W = 240
        const val THUMB_H = 170
    }
}
