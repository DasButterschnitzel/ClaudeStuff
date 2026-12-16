package dev.tmp.handback.ui.screens

import dev.tmp.handback.ui.components.Choice
import dev.tmp.handback.ui.components.ChoiceRow
import android.graphics.Matrix
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.tmp.handback.R
import dev.tmp.handback.data.JobDoc
import dev.tmp.handback.domain.geometry.Affine
import dev.tmp.handback.domain.geometry.Alignment as Align
import dev.tmp.handback.domain.geometry.AlignmentQuality
import dev.tmp.handback.domain.geometry.AlignmentResult
import dev.tmp.handback.domain.geometry.Pt
import dev.tmp.handback.domain.geometry.Viewport
import dev.tmp.handback.domain.model.AfterPhoto
import dev.tmp.handback.domain.model.LandmarkPair
import dev.tmp.handback.domain.model.PhotoRef
import dev.tmp.handback.ui.JobViewModel
import dev.tmp.handback.ui.UiMessage
import dev.tmp.handback.ui.components.Banner
import dev.tmp.handback.ui.components.Gap
import dev.tmp.handback.ui.components.HIcons
import dev.tmp.handback.ui.components.PhotoCanvas
import dev.tmp.handback.ui.components.PinUi
import dev.tmp.handback.ui.components.PinState
import dev.tmp.handback.ui.components.RowGap
import dev.tmp.handback.ui.components.ZoomState
import dev.tmp.handback.ui.components.rememberPhoto
import dev.tmp.handback.ui.components.rememberPhotoSource
import dev.tmp.handback.ui.components.rememberZoom
import dev.tmp.handback.ui.msg
import dev.tmp.handback.ui.theme.Brand
import dev.tmp.handback.ui.theme.LocalDimens
import dev.tmp.handback.ui.theme.LocalStatus
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max

enum class CompareMode { SIDE, WIPE, FADE }

/** Result of checking whether two photos can honestly be overlaid. */
sealed class Overlay {
    /** Maps after-normalized → reference-normalized. */
    data class Ok(val afterToRef: Affine, val quality: AlignmentQuality?) : Overlay()
    data class No(val reason: Int) : Overlay()
}

fun overlayFor(ref: PhotoRef, after: AfterPhoto): Overlay {
    val refAspect = ref.width.toDouble() / ref.height
    val afterAspect = after.photo.width.toDouble() / after.photo.height
    if (abs(refAspect - afterAspect) / refAspect > 0.03) return Overlay.No(R.string.align_poor)
    if (after.landmarks.size < 2) return Overlay.Ok(Affine.IDENTITY, null)
    return when (val r = Align.fit(after.landmarks.map { Pt(it.refX, it.refY) to Pt(it.afterX, it.afterY) }, refAspect)) {
        is AlignmentResult.Fit -> if (r.quality == AlignmentQuality.POOR) Overlay.No(R.string.align_poor)
        else r.transform.invert()?.let { Overlay.Ok(it, r.quality) } ?: Overlay.No(R.string.align_unstable)
        is AlignmentResult.Rejected -> Overlay.No(
            when (r.reason) {
                AlignmentResult.Reason.TOO_FEW_PAIRS -> R.string.align_too_few
                AlignmentResult.Reason.COINCIDENT -> R.string.align_coincident
                AlignmentResult.Reason.MIRRORED -> R.string.align_mirrored
                AlignmentResult.Reason.UNSTABLE -> R.string.align_unstable
            }
        )
    }
}

@Composable
fun CompareTab(vm: JobViewModel, doc: JobDoc) {
    val s = doc.state
    val scope = rememberCoroutineScope()
    val dimens = LocalDimens.current
    val views = s.liveRooms.flatMap { s.viewsOf(it.id) }
    fun afterOf(v: String) = s.afterPhotos.values.filter { it.viewId == v && !it.removed }.lastOrNull()
    var viewId by rememberSaveable { mutableStateOf(views.firstOrNull { afterOf(it.id) != null }?.id ?: views.firstOrNull()?.id) }
    if (viewId == null || views.none { it.id == viewId }) viewId = views.firstOrNull()?.id
    val view = viewId?.let { s.views[it] }
    var mode by rememberSaveable { mutableStateOf(CompareMode.WIPE) }
    var wipe by rememberSaveable { mutableFloatStateOf(0.5f) }
    var fade by rememberSaveable { mutableFloatStateOf(0.5f) }
    var aligning by rememberSaveable { mutableStateOf(false) }
    var suggestFor by rememberSaveable { mutableStateOf<String?>(null) }
    val source = rememberPhotoSource(maxMany = 1, onMessage = { m -> vm.say(UiMessage { m }) }) { uris, cleanup ->
        scope.launch {
            val v = viewId
            vm.importPhoto(uris.first())?.let { p ->
                // Line the photos up and suggest counts straight away.
                if (v != null && vm.runAwait(msg(R.string.action_done, undo = true)) { e, d -> e.addAfterPhoto(d.state, v, p) } == null) suggestFor = p.photoId
            }
            cleanup()
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            views.forEach { v -> FilterChip(v.id == viewId, { viewId = v.id; aligning = false }, { Text(v.label) }) }
        }
        if (view == null) { Banner(stringResource(R.string.mark_no_photo_room)); return@Column }
        val after = afterOf(view.id)
        if (after == null) {
            Gap()
            Text(stringResource(R.string.compare_need_after), style = MaterialTheme.typography.bodyLarge)
            Gap()
            if (source.canTake) Button(onClick = source.take, enabled = !s.isClosed, modifier = Modifier.fillMaxWidth().heightIn(min = dimens.bigButton),
                colors = ButtonDefaults.buttonColors(containerColor = Brand.Marker, contentColor = Brand.Ink)) {
                Icon(HIcons.Camera, null); RowGap(8); Text(stringResource(R.string.compare_take_after))
            }
            Gap(8)
            OutlinedButton(onClick = source.pick, enabled = !s.isClosed, modifier = Modifier.fillMaxWidth().heightIn(min = dimens.touch)) {
                Icon(HIcons.Image, null); RowGap(8); Text(stringResource(R.string.compare_pick_after))
            }
            Gap()
            Text(stringResource(R.string.compare_disclaimer), style = MaterialTheme.typography.bodySmall)
            return@Column
        }
        val ref = view.current.photo
        if (aligning) {
            AlignEditor(vm, ref, after, onDone = { aligning = false })
            return@Column
        }
        val overlay = overlayFor(ref, after)
        val effective = if (overlay is Overlay.No) CompareMode.SIDE else mode
        val blinkSource = remember { MutableInteractionSource() }
        val blinking by blinkSource.collectIsPressedAsState()
        Gap(4)
        ChoiceRow(
            CompareMode.entries.map { m ->
                Choice(
                    stringResource(when (m) { CompareMode.SIDE -> R.string.compare_mode_side; CompareMode.WIPE -> R.string.compare_mode_wipe; CompareMode.FADE -> R.string.compare_mode_fade }),
                    enabled = overlay is Overlay.Ok || m == CompareMode.SIDE,
                )
            },
            selected = CompareMode.entries.indexOf(effective),
            onSelect = { mode = CompareMode.entries[it] },
            fill = true,
        )
        Gap(8)
        when (overlay) {
            is Overlay.No -> Banner(stringResource(overlay.reason), warn = true)
            is Overlay.Ok -> overlay.quality?.let { q ->
                Banner(stringResource(when (q) { AlignmentQuality.GOOD -> R.string.align_good; AlignmentQuality.ROUGH -> R.string.align_rough; AlignmentQuality.POOR -> R.string.align_poor }))
            }
        }
        Gap(8)
        val zoom = rememberZoom(view.id, after.photo.photoId, effective)
        if (effective == CompareMode.SIDE) {
            val landscape = LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp
            val zoomB = rememberZoom(view.id, after.photo.photoId, "b")
            val a: @Composable (Modifier) -> Unit = { m ->
                Column(m) {
                    Text(stringResource(R.string.compare_reference), style = MaterialTheme.typography.labelLarge)
                    PhotoCanvas(if (blinking) after.photo else ref, emptyList(), zoom, stringResource(R.string.cd_reference_photo, view.label),
                        Modifier.fillMaxWidth().aspectRatio(aspectOf(ref)))
                }
            }
            val b: @Composable (Modifier) -> Unit = { m ->
                Column(m) {
                    Text(stringResource(R.string.compare_after), style = MaterialTheme.typography.labelLarge)
                    PhotoCanvas(if (blinking) ref else after.photo, emptyList(), zoomB, stringResource(R.string.cd_after_photo, view.label),
                        Modifier.fillMaxWidth().aspectRatio(aspectOf(after.photo)))
                }
            }
            if (landscape || isWide()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { a(Modifier.weight(1f)); b(Modifier.weight(1f)) }
            else Column { a(Modifier.fillMaxWidth()); Gap(8); b(Modifier.fillMaxWidth()) }
        } else {
            val ok = overlay as Overlay.Ok
            CompareCanvas(ref, after.photo, ok.afterToRef, effective, wipe, fade, blinking, zoom, onWipe = { wipe = it },
                description = stringResource(R.string.cd_reference_photo, view.label),
                modifier = Modifier.fillMaxWidth().aspectRatio(aspectOf(ref)))
            Gap(8)
            if (effective == CompareMode.WIPE) {
                Text(stringResource(R.string.compare_wipe_handle), style = MaterialTheme.typography.labelMedium)
                Slider(wipe, { wipe = it }, modifier = Modifier.semantics { contentDescription = "" })
            } else {
                Text(stringResource(R.string.compare_fade_amount), style = MaterialTheme.typography.labelMedium)
                Slider(fade, { fade = it })
            }
        }
        Gap(8)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            // Blink only while deliberately pressed: no automatic flashing, also with reduced motion.
            Button(onClick = {}, interactionSource = blinkSource, modifier = Modifier.heightIn(min = dimens.touch)) { Text(stringResource(R.string.compare_blink)) }
            FilledTonalButton(onClick = { aligning = true }, enabled = !s.isClosed, modifier = Modifier.heightIn(min = dimens.touch)) { Text(stringResource(R.string.compare_align)) }
        }
        Gap(8)
        Button(onClick = { suggestFor = after.photo.photoId }, enabled = !s.isClosed, modifier = Modifier.fillMaxWidth().heightIn(min = dimens.bigButton),
            colors = ButtonDefaults.buttonColors(containerColor = Brand.Marker, contentColor = Brand.Ink)) {
            Icon(HIcons.Auto, null); RowGap(8); Text(stringResource(R.string.compare_suggest))
        }
        TextButton(onClick = { vm.run(msg(R.string.deleted, undo = true)) { e, d -> e.removeAfterPhoto(d.state, after.photo.photoId) } }, enabled = !s.isClosed) {
            Text(stringResource(R.string.compare_remove_after))
        }
        Text(stringResource(R.string.compare_disclaimer), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Gap(24)
    }
    val sv = viewId
    suggestFor?.let { pid -> if (sv != null) SuggestSheet(vm, s, sv, pid, onDismiss = { suggestFor = null }) else suggestFor = null }
}

fun aspectOf(p: PhotoRef) = (p.width.toFloat() / p.height).coerceIn(0.5f, 2f)

private fun Affine.toMatrix() = Matrix().apply { setValues(floatArrayOf(a.toFloat(), c.toFloat(), tx.toFloat(), b.toFloat(), d.toFloat(), ty.toFloat(), 0f, 0f, 1f)) }

/** Reference photo with the after photo mapped into its frame through the landmark fit, then wiped or faded. */
@Composable
fun CompareCanvas(
    ref: PhotoRef, after: PhotoRef, afterToRef: Affine, mode: CompareMode, wipe: Float, fade: Float, blink: Boolean, zoom: ZoomState,
    onWipe: (Float) -> Unit, description: String, modifier: Modifier = Modifier,
) {
    val status = LocalStatus.current
    BoxWithConstraints(modifier.clip(MaterialTheme.shapes.medium).background(Color(0xFF0B1416))) {
        val vw = constraints.maxWidth.toDouble(); val vh = constraints.maxHeight.toDouble()
        val maxSide = max(vw, vh).toInt().coerceIn(512, 2048)
        val (refBmp, _) = rememberPhoto(ref.photoId, maxSide)
        val (afterBmp, _) = rememberPhoto(after.photoId, maxSide)
        val base = Viewport(ref.width, ref.height, vw, vh)
        val vp = base.copy(zoom = zoom.zoom, panX = zoom.panX, panY = zoom.panY)
        val paint = remember { Paint(Paint.FILTER_BITMAP_FLAG) }
        Canvas(
            Modifier.fillMaxSize().semantics { contentDescription = description }.pointerInput(mode) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (mode == CompareMode.WIPE) onWipe((down.position.x / size.width).coerceIn(0f, 1f))
                    do {
                        val ev = awaitPointerEvent()
                        val pressed = ev.changes.filter { it.pressed }
                        if (pressed.size >= 2) {
                            zoom.transform(base, ev.calculateCentroid(), ev.calculatePan(), ev.calculateZoom().toDouble())
                            ev.changes.forEach { it.consume() }
                        } else if (pressed.size == 1) {
                            if (mode == CompareMode.WIPE) onWipe((pressed[0].position.x / size.width).coerceIn(0f, 1f))
                            pressed[0].consume()
                        }
                    } while (ev.changes.any { it.pressed })
                }
            },
        ) {
            val nc = drawContext.canvas.nativeCanvas
            fun refMatrix(img: ImageBitmap) = vp.matrix.after(Affine.scale(ref.width.toDouble() / img.width, ref.height.toDouble() / img.height)).toMatrix()
            fun afterMatrix(img: ImageBitmap) = vp.matrix.after(Affine.scale(ref.width.toDouble(), ref.height.toDouble())).after(afterToRef)
                .after(Affine.scale(1.0 / img.width, 1.0 / img.height)).toMatrix()
            refBmp?.let { if (!blink) { paint.alpha = 255; nc.drawBitmap(it.asAndroidBitmap(), refMatrix(it), paint) } }
            afterBmp?.let { img ->
                when {
                    blink -> { paint.alpha = 255; nc.drawBitmap(img.asAndroidBitmap(), afterMatrix(img), paint) }
                    mode == CompareMode.FADE -> { paint.alpha = (fade * 255).toInt(); nc.drawBitmap(img.asAndroidBitmap(), afterMatrix(img), paint); paint.alpha = 255 }
                    mode == CompareMode.WIPE -> {
                        val x = (wipe * size.width)
                        nc.save(); nc.clipRect(x, 0f, size.width, size.height)
                        paint.alpha = 255; nc.drawBitmap(img.asAndroidBitmap(), afterMatrix(img), paint)
                        nc.restore()
                        drawLine(Color.White, Offset(x, 0f), Offset(x, size.height), 4.dp.toPx())
                        drawCircle(Color.White, 16.dp.toPx(), Offset(x, size.height / 2))
                        drawCircle(status.marker, 13.dp.toPx(), Offset(x, size.height / 2))
                    }
                    else -> {}
                }
            }
        }
        if (zoom.zoomed) FilledTonalButton(onClick = { zoom.reset() }, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) { Text(stringResource(R.string.reset_zoom)) }
    }
}

/** Tap the same fixed point in both photos, pair by pair. Two pairs fit; more pairs estimate the mismatch. */
@Composable
private fun AlignEditor(vm: JobViewModel, ref: PhotoRef, after: AfterPhoto, onDone: () -> Unit) {
    val pairs = remember { mutableStateListOf<LandmarkPair>().apply { addAll(after.landmarks) } }
    var pendingRef by remember { mutableStateOf<Pt?>(null) }
    val zr = rememberZoom("align-ref"); val za = rememberZoom("align-after")
    val k = pairs.size + 1
    fun pin(i: Int, x: Double, y: Double) = PinUi("lm$i", "lm$i", i, "", x, y, null, PinState.OPEN, 0, false)
    Text(stringResource(R.string.compare_align_explain), style = MaterialTheme.typography.bodyMedium)
    Gap(8)
    Text(stringResource(if (pendingRef == null) R.string.compare_align_ref else R.string.compare_align_after, k), style = MaterialTheme.typography.titleMedium)
    Gap(6)
    val refPins = pairs.mapIndexed { i, p -> pin(i + 1, p.refX, p.refY) } + listOfNotNull(pendingRef?.let { pin(k, it.x, it.y) })
    PhotoCanvas(ref, refPins, zr, stringResource(R.string.compare_reference), Modifier.fillMaxWidth().aspectRatio(aspectOf(ref)),
        dim = pendingRef != null, onTap = { p -> if (pendingRef == null) pendingRef = p })
    Gap(8)
    PhotoCanvas(after.photo, pairs.mapIndexed { i, p -> pin(i + 1, p.afterX, p.afterY) }, za, stringResource(R.string.compare_after),
        Modifier.fillMaxWidth().aspectRatio(aspectOf(after.photo)), dim = pendingRef == null,
        onTap = { p -> pendingRef?.let { r -> pairs.add(LandmarkPair(r.x, r.y, p.x, p.y)); pendingRef = null } })
    Gap(8)
    val preview = if (pairs.size >= 2) Align.fit(pairs.map { Pt(it.refX, it.refY) to Pt(it.afterX, it.afterY) }, ref.width.toDouble() / ref.height) else null
    preview?.let { r ->
        Banner(stringResource(when (r) {
            is AlignmentResult.Fit -> when (r.quality) { AlignmentQuality.GOOD -> R.string.align_good; AlignmentQuality.ROUGH -> R.string.align_rough; AlignmentQuality.POOR -> R.string.align_poor }
            is AlignmentResult.Rejected -> when (r.reason) {
                AlignmentResult.Reason.TOO_FEW_PAIRS -> R.string.align_too_few; AlignmentResult.Reason.COINCIDENT -> R.string.align_coincident
                AlignmentResult.Reason.MIRRORED -> R.string.align_mirrored; AlignmentResult.Reason.UNSTABLE -> R.string.align_unstable
            }
        }), warn = r !is AlignmentResult.Fit || r.quality == AlignmentQuality.POOR)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = {
            vm.run(msg(R.string.action_done, undo = true)) { e, d -> e.setLandmarks(d.state, after.photo.photoId, pairs.toList()) }
            onDone()
        }, enabled = pairs.size >= 2 || pairs.isEmpty() && after.landmarks.isNotEmpty()) { Text(stringResource(R.string.compare_align_apply)) }
        TextButton(onClick = { pairs.clear(); pendingRef = null }) { Text(stringResource(R.string.compare_align_clear)) }
        TextButton(onClick = onDone) { Text(stringResource(R.string.action_cancel)) }
    }
}
