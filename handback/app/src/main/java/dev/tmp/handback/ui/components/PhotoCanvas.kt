package dev.tmp.handback.ui.components

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tmp.handback.R
import dev.tmp.handback.domain.geometry.Affine
import dev.tmp.handback.domain.geometry.PinLayout
import dev.tmp.handback.domain.geometry.Pt
import dev.tmp.handback.domain.geometry.PxRect
import dev.tmp.handback.domain.geometry.Viewport
import dev.tmp.handback.domain.model.Counts
import dev.tmp.handback.domain.model.NRect
import dev.tmp.handback.domain.model.PhotoRef
import dev.tmp.handback.ui.LocalGraph
import dev.tmp.handback.ui.theme.Brand
import dev.tmp.handback.ui.theme.LocalDimens
import dev.tmp.handback.ui.theme.LocalStatus
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class PinState { OPEN, DONE, BLOCKED }

fun Counts.pinState() = when { pending > 0 -> PinState.OPEN; blocked > 0 -> PinState.BLOCKED; else -> PinState.DONE }

data class PinUi(
    val anchorId: String,
    val itemId: String,
    val number: Int,
    val label: String,
    val x: Double,
    val y: Double,
    val region: NRect?,
    val state: PinState,
    val left: Int,
    val needsRemap: Boolean,
    val selected: Boolean = false,
)

/** Zoom and pan in screen pixels; saved across rotation and process death. */
@Stable
class ZoomState(zoom: Double = 1.0, panX: Double = 0.0, panY: Double = 0.0) {
    var zoom by mutableDoubleStateOf(zoom)
    var panX by mutableDoubleStateOf(panX)
    var panY by mutableDoubleStateOf(panY)
    val zoomed get() = zoom > 1.01

    fun reset() { zoom = 1.0; panX = 0.0; panY = 0.0 }

    fun apply(v: Viewport) { val c = v.clamped(); zoom = c.zoom; panX = c.panX; panY = c.panY }

    /** Zooms about a screen point so that point stays under the finger. */
    fun transform(base: Viewport, centroid: Offset, pan: Offset, k: Double) {
        val cx = base.viewW / 2; val cy = base.viewH / 2
        val nz = (zoom * k).coerceIn(1.0, 8.0); val kk = nz / zoom
        val npx = (centroid.x - cx) * (1 - kk) + kk * panX + pan.x
        val npy = (centroid.y - cy) * (1 - kk) + kk * panY + pan.y
        apply(base.copy(zoom = nz, panX = npx, panY = npy))
    }

    /** Centres a normalized point at the given zoom. */
    fun focus(base: Viewport, p: Pt, z: Double) {
        val q = base.copy(zoom = 1.0, panX = 0.0, panY = 0.0).normalizedToScreen(p)
        apply(base.copy(zoom = z, panX = -z * (q.x - base.viewW / 2), panY = -z * (q.y - base.viewH / 2)))
    }

    companion object {
        val Saver = listSaver<ZoomState, Double>({ listOf(it.zoom, it.panX, it.panY) }, { ZoomState(it[0], it[1], it[2]) })
    }
}

@Composable
fun rememberZoom(vararg keys: Any?) = rememberSaveable(*keys, saver = ZoomState.Saver) { ZoomState() }

/** Loads a display bitmap sized for the view; null while loading or when the file is gone. */
@Composable
fun rememberPhoto(photoId: String?, maxSide: Int): Pair<ImageBitmap?, Boolean> {
    val graph = LocalGraph.current
    // Already-decoded photos show immediately, so coming back to a screen never flashes an empty frame.
    var bmp by remember(photoId, maxSide) { mutableStateOf(photoId?.let { graph.photos.cached(it, maxSide) }?.asImageBitmap()) }
    var missing by remember(photoId, maxSide) { mutableStateOf(false) }
    LaunchedEffect(photoId, maxSide) {
        if (photoId == null) { missing = true; return@LaunchedEffect }
        if (bmp != null) return@LaunchedEffect
        val b = graph.photos.bitmap(photoId, maxSide)
        if (b == null) missing = true else bmp = b.asImageBitmap()
    }
    return bmp to missing
}

/**
 * The reference photo with numbered markers. All mapping goes through one [Viewport] matrix (letterbox, crop,
 * zoom, pan); taps are mapped back through its inverse and ignored outside the image. Markers that would
 * overlap are offset with leader lines. Every marker is also a real accessibility node with a 48dp target.
 */
@Composable
fun PhotoCanvas(
    photo: PhotoRef?,
    pins: List<PinUi>,
    zoom: ZoomState,
    contentDescription: String,
    modifier: Modifier = Modifier,
    areaMode: Boolean = false,
    focus: Pt? = null,
    focusZoom: Double = 2.2,
    dim: Boolean = false,
    imageOverride: ImageBitmap? = null,
    onTap: ((Pt) -> Unit)? = null,
    onArea: ((NRect) -> Unit)? = null,
    onPinClick: ((PinUi) -> Unit)? = null,
) {
    val graph = LocalGraph.current
    val dimens = LocalDimens.current
    val status = LocalStatus.current
    val density = LocalDensity.current
    BoxWithConstraints(modifier.clip(MaterialTheme.shapes.medium).background(Color(0xFF0B1416))) {
        val vw = constraints.maxWidth.toDouble(); val vh = constraints.maxHeight.toDouble()
        if (photo == null || vw <= 0 || vh <= 0) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.photo_unavailable), color = Color.White, style = MaterialTheme.typography.bodyLarge)
            }
            return@BoxWithConstraints
        }
        val maxSide = max(vw, vh).toInt().coerceIn(512, 2048)
        val (loaded, missingLoaded) = rememberPhoto(if (imageOverride != null) null else photo.photoId, maxSide)
        val bmp = imageOverride ?: loaded
        val missing = imageOverride == null && missingLoaded
        val base = Viewport(photo.width, photo.height, vw, vh)
        val vp = base.copy(zoom = zoom.zoom, panX = zoom.panX, panY = zoom.panY)

        LaunchedEffect(focus, vw, vh) { if (focus != null) zoom.focus(base, focus, focusZoom) }

        // Sharper tile for the visible part when zoomed in: decoded from the stored file region by region.
        var tile by remember(photo.photoId) { mutableStateOf<Pair<ImageBitmap, android.graphics.Rect>?>(null) }
        LaunchedEffect(photo.photoId, (vp.zoom * 20).roundToInt(), (vp.panX / 24).roundToInt(), (vp.panY / 24).roundToInt(), vw, vh) {
            if (vp.zoom < 1.8) { tile = null; return@LaunchedEffect }
            delay(140)
            val inv = vp.matrix.after(Affine.scale(photo.width.toDouble(), photo.height.toDouble())).invert() ?: return@LaunchedEffect
            val a = inv.map(Pt(0.0, 0.0)); val b = inv.map(Pt(vw, vh))
            val l = (min(a.x, b.x).coerceIn(0.0, 1.0) * photo.width).toInt(); val r = (max(a.x, b.x).coerceIn(0.0, 1.0) * photo.width).toInt()
            val t = (min(a.y, b.y).coerceIn(0.0, 1.0) * photo.height).toInt(); val bt = (max(a.y, b.y).coerceIn(0.0, 1.0) * photo.height).toInt()
            if (r - l < 8 || bt - t < 8) return@LaunchedEffect
            val rect = Rect(l, t, r, bt)
            graph.photos.region(photo.photoId, rect, maxSide)?.let { tile = it.asImageBitmap() to rect }
        }

        var drag by remember { mutableStateOf<Pair<Offset, Offset>?>(null) }
        val markerR = with(density) { (dimens.marker / 2).toPx() }.toDouble()
        val shown = pins
        val anchorsScreen = shown.map { p -> vp.normalizedToScreen(Pt(p.x, p.y)) }
        val placed = PinLayout.layout(anchorsScreen, markerR, PxRect(0.0, 0.0, vw, vh))

        Canvas(
            Modifier.fillMaxSize()
                .semantics { this.contentDescription = contentDescription }
                .pointerInput(photo.photoId, areaMode, onTap != null) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val start = down.position
                        var multi = false; var moved = false
                        do {
                            val ev = awaitPointerEvent()
                            val pressed = ev.changes.filter { it.pressed }
                            if (pressed.size >= 2) {
                                multi = true; drag = null
                                zoom.transform(base, ev.calculateCentroid(), ev.calculatePan(), ev.calculateZoom().toDouble())
                                ev.changes.forEach { it.consume() }
                            } else if (pressed.size == 1 && !multi) {
                                val ch = pressed[0]
                                if (!moved && (ch.position - start).getDistance() > viewConfiguration.touchSlop) moved = true
                                if (moved) {
                                    if (areaMode && onArea != null) drag = start to ch.position
                                    else if (zoom.zoomed) zoom.transform(base, ch.position, ch.positionChange(), 1.0)
                                    ch.consume()
                                }
                            }
                        } while (ev.changes.any { it.pressed })
                        val d = drag
                        if (!multi && !moved) {
                            vp.screenToNormalized(Pt(start.x.toDouble(), start.y.toDouble()))?.let { onTap?.invoke(it) }
                        } else if (areaMode && d != null && !multi) {
                            val inv = vp.matrix.after(Affine.scale(photo.width.toDouble(), photo.height.toDouble())).invert()
                            if (inv != null) {
                                val p1 = inv.map(Pt(d.first.x.toDouble(), d.first.y.toDouble())); val p2 = inv.map(Pt(d.second.x.toDouble(), d.second.y.toDouble()))
                                val l = min(p1.x, p2.x).coerceIn(0.0, 1.0); val r = max(p1.x, p2.x).coerceIn(0.0, 1.0)
                                val t = min(p1.y, p2.y).coerceIn(0.0, 1.0); val b = max(p1.y, p2.y).coerceIn(0.0, 1.0)
                                if (r - l > 0.02 && b - t > 0.02) onArea?.invoke(NRect(l, t, r, b))
                            }
                        }
                        drag = null
                    }
                },
        ) {
            val tl = vp.normalizedToScreen(Pt(0.0, 0.0)); val br = vp.normalizedToScreen(Pt(1.0, 1.0))
            bmp?.let { img ->
                drawImage(img, dstOffset = IntOffset(tl.x.roundToInt(), tl.y.roundToInt()),
                    dstSize = IntSize((br.x - tl.x).roundToInt(), (br.y - tl.y).roundToInt()))
            }
            tile?.let { (img, rect) ->
                val a = vp.normalizedToScreen(Pt(rect.left.toDouble() / photo.width, rect.top.toDouble() / photo.height))
                val b = vp.normalizedToScreen(Pt(rect.right.toDouble() / photo.width, rect.bottom.toDouble() / photo.height))
                drawImage(img, dstOffset = IntOffset(a.x.roundToInt(), a.y.roundToInt()), dstSize = IntSize((b.x - a.x).roundToInt(), (b.y - a.y).roundToInt()))
            }
            if (dim) drawRect(Color.Black.copy(alpha = 0.35f))
            // Regions first, then leaders, then markers on top.
            shown.forEach { p ->
                p.region?.let { r ->
                    val a = vp.normalizedToScreen(Pt(r.l, r.t)); val b = vp.normalizedToScreen(Pt(r.r, r.b))
                    val c = if (p.state == PinState.OPEN) status.marker else if (p.state == PinState.DONE) status.done else status.missing
                    drawRect(c.copy(alpha = 0.16f), Offset(a.x.toFloat(), a.y.toFloat()), Size((b.x - a.x).toFloat(), (b.y - a.y).toFloat()))
                    drawRect(c, Offset(a.x.toFloat(), a.y.toFloat()), Size((b.x - a.x).toFloat(), (b.y - a.y).toFloat()),
                        style = Stroke(width = 2.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f))))
                }
            }
            placed.forEachIndexed { i, pl ->
                if (pl.leader) {
                    val a = Offset(pl.anchor.x.toFloat(), pl.anchor.y.toFloat()); val m = Offset(pl.marker.x.toFloat(), pl.marker.y.toFloat())
                    drawLine(Color.White, a, m, strokeWidth = 4.dp.toPx())
                    drawLine(Brand.Ink, a, m, strokeWidth = 2.dp.toPx())
                    drawCircle(Brand.Ink, 4.dp.toPx(), a); drawCircle(status.marker, 2.5.dp.toPx(), a)
                }
            }
            placed.forEachIndexed { i, pl -> drawMarker(shown[i], Offset(pl.marker.x.toFloat(), pl.marker.y.toFloat()), markerR.toFloat(), status.marker, status.done, status.missing) }
            drag?.let { (a, b) ->
                val l = min(a.x, b.x); val t = min(a.y, b.y)
                drawRect(status.marker.copy(alpha = 0.2f), Offset(l, t), Size(abs(b.x - a.x), abs(b.y - a.y)))
                drawRect(status.marker, Offset(l, t), Size(abs(b.x - a.x), abs(b.y - a.y)), style = Stroke(width = 3.dp.toPx()))
            }
        }
        if (missing) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.photo_unavailable), color = Color.White, style = MaterialTheme.typography.bodyLarge)
            }
        }
        // Accessible, 48dp+ tap targets on top of the drawn markers.
        val touch = with(density) { dimens.touch.toPx() }
        placed.forEachIndexed { i, pl ->
            val p = shown[i]
            val stateText = stringResource(
                when { p.needsRemap -> R.string.mark_needs_remap; p.state == PinState.DONE -> R.string.overview_done; p.state == PinState.BLOCKED -> R.string.overview_missing; else -> R.string.overview_left }
            )
            val desc = stringResource(R.string.cd_marker, p.number, p.label, if (p.state == PinState.OPEN && !p.needsRemap) "${p.left} $stateText" else stateText)
            Box(
                Modifier
                    .offset { IntOffset((pl.marker.x - touch / 2).roundToInt(), (pl.marker.y - touch / 2).roundToInt()) }
                    .size(dimens.touch)
                    .clip(CircleShape)
                    .semantics { this.contentDescription = desc; role = Role.Button }
                    .clickable(enabled = onPinClick != null) { onPinClick?.invoke(p) },
            )
        }
        if (zoom.zoomed) {
            FilledTonalButton(onClick = { zoom.reset() }, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                Text(stringResource(R.string.reset_zoom))
            }
        }
    }
}

private val numberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }

fun DrawScope.drawMarker(p: PinUi, c: Offset, r: Float, marker: Color, done: Color, missing: Color) {
    val ring = if (p.selected) r * 1.25f else r
    when (p.state) {
        PinState.OPEN -> {
            drawCircle(Color.White, ring + 2.5.dp.toPx(), c)
            drawCircle(Brand.Ink, ring + 1.dp.toPx(), c)
            drawCircle(marker, ring - 1.dp.toPx(), c)
        }
        PinState.DONE -> {
            drawCircle(Color.White, ring + 2.dp.toPx(), c)
            drawCircle(done, ring, c)
        }
        PinState.BLOCKED -> {
            // A clipped square: visibly different from open and done without relying on colour.
            val k = ring * 0.95f; val cut = ring * 0.45f
            val path = Path().apply {
                moveTo(c.x - k, c.y - k); lineTo(c.x + k - cut, c.y - k); lineTo(c.x + k, c.y - k + cut)
                lineTo(c.x + k, c.y + k); lineTo(c.x - k, c.y + k); close()
            }
            drawPath(path, Color.White, style = Stroke(width = 5.dp.toPx()))
            drawPath(path, missing)
        }
    }
    if (p.needsRemap) drawCircle(Color.White, ring + 5.dp.toPx(), c, style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))))
    if (p.selected) drawCircle(Brand.Ink, ring + 4.dp.toPx(), c, style = Stroke(width = 3.dp.toPx()))
    numberPaint.textSize = (if (p.number >= 100) 11 else 14).sp.toPx() * (r / 15.dp.toPx())
    val fill = when (p.state) { PinState.OPEN -> marker; PinState.DONE -> done; PinState.BLOCKED -> missing }
    numberPaint.color = onStatus(fill).toArgb()
    val text = if (p.state == PinState.DONE) "✓" else p.number.toString()
    drawContext.canvas.nativeCanvas.drawText(text, c.x, c.y - (numberPaint.ascent() + numberPaint.descent()) / 2, numberPaint)
}
