@file:OptIn(ExperimentalMaterial3Api::class)

package dev.tmp.handback.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.tmp.handback.R
import dev.tmp.handback.data.Assist
import dev.tmp.handback.domain.detect.AutoAlign
import dev.tmp.handback.domain.detect.AutoCompare
import dev.tmp.handback.domain.detect.Box as DBox
import dev.tmp.handback.domain.detect.Proposal
import dev.tmp.handback.domain.engine.Engine
import dev.tmp.handback.domain.model.JobState
import dev.tmp.handback.ui.JobViewModel
import dev.tmp.handback.ui.components.Banner
import dev.tmp.handback.ui.components.Gap
import dev.tmp.handback.ui.components.QuantityField
import dev.tmp.handback.ui.msg
import dev.tmp.handback.ui.theme.Brand
import dev.tmp.handback.ui.theme.LocalDimens

/** Localized default item name for a detector class. Explicit so resource shrinking keeps every name. */
@StringRes
fun detectName(label: String): Int = when (label) {
    "chair" -> R.string.det_chair
    "bench" -> R.string.det_bench
    "couch" -> R.string.det_couch
    "dining table" -> R.string.det_dining_table
    "bed" -> R.string.det_bed
    "potted plant" -> R.string.det_potted_plant
    "tv" -> R.string.det_tv
    "laptop" -> R.string.det_laptop
    "keyboard" -> R.string.det_keyboard
    "clock" -> R.string.det_clock
    "vase" -> R.string.det_vase
    "book" -> R.string.det_book
    "bottle" -> R.string.det_bottle
    "wine glass" -> R.string.det_wine_glass
    "cup" -> R.string.det_cup
    "bowl" -> R.string.det_bowl
    "microwave" -> R.string.det_microwave
    "suitcase" -> R.string.det_suitcase
    "backpack" -> R.string.det_backpack
    else -> R.string.det_umbrella
}

private val Found = Color(0xFF2E9E5B)
private val Changed = Color(0xFFF2B705)

/** A stored photo with outlined boxes (normalized coordinates) drawn on top. */
@Composable
fun BoxedPhoto(vm: JobViewModel, photoId: String, aspect: Float, boxes: List<Pair<DBox, Color>>, description: String) {
    val bmp by produceState<android.graphics.Bitmap?>(null, photoId) { value = vm.graph.photos.bitmap(photoId, 1200) }
    Box(Modifier.fillMaxWidth().aspectRatio(aspect.coerceIn(0.5f, 2f))) {
        bmp?.let { b ->
            Image(b.asImageBitmap(), description, contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().drawWithContent {
                    drawContent()
                    val w = 3.dp.toPx()
                    boxes.forEach { (r, c) ->
                        drawRect(c, Offset(r.l.toFloat() * size.width, r.t.toFloat() * size.height),
                            Size(r.w.toFloat() * size.width, r.h.toFloat() * size.height), style = Stroke(w))
                    }
                })
        } ?: CircularProgressIndicator(Modifier.align(Alignment.Center))
    }
}

private class Row0(val p: Proposal, name: String, checked: Boolean) {
    var name by mutableStateOf(name)
    var count by mutableStateOf(p.count)
    var checked by mutableStateOf(checked)
}

/** After a reference photo: what the detector found, as editable item proposals. Nothing is added until confirmed. */
@Composable
fun DetectSheet(vm: JobViewModel, s: JobState, viewId: String, onDismiss: () -> Unit) {
    val view = s.views[viewId] ?: run { onDismiss(); return }
    val photo = view.current.photo
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val dimens = LocalDimens.current
    var state by remember(photo.photoId) { mutableStateOf<List<Proposal>?>(null) }
    var unavailable by remember(photo.photoId) { mutableStateOf(false) }
    val rows = remember(photo.photoId) { mutableStateListOf<Row0>() }
    val names = dev.tmp.handback.domain.detect.Catalog.LABELS.associateWith { stringResource(detectName(it)) }
    LaunchedEffect(photo.photoId) {
        val p = vm.graph.assist.proposals(photo.photoId)
        if (p == null) unavailable = true
        else {
            val present = s.anchorsOnView(viewId).mapNotNull { s.items[it.itemId]?.takeIf { i -> !i.removed }?.detect }.toSet()
            rows.clear()
            p.forEach { rows += Row0(it, names[it.label] ?: it.label, it.preselect && it.label !in present) }
            state = p
        }
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text(stringResource(R.string.detect_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            Gap(8)
            when {
                unavailable -> Banner(stringResource(R.string.detect_unavailable), warn = true)
                state == null -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(24.dp)); Text(stringResource(R.string.detect_running), Modifier.padding(start = 12.dp))
                }
                rows.isEmpty() -> Banner(stringResource(R.string.detect_none))
                else -> {
                    BoxedPhoto(vm, photo.photoId, photo.width.toFloat() / photo.height,
                        rows.filter { it.checked }.flatMap { r -> r.p.boxes.map { it to Found } }, stringResource(R.string.cd_reference_photo, view.label))
                    Gap(8)
                    Text(stringResource(R.string.detect_hint), style = MaterialTheme.typography.bodyMedium)
                    rows.forEach { r ->
                        Gap(8)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(r.checked, { r.checked = it })
                            Column(Modifier.weight(1f)) {
                                OutlinedTextField(r.name, { r.name = it.take(80) }, singleLine = true, enabled = r.checked,
                                    label = { Text(stringResource(R.string.item_label)) }, modifier = Modifier.fillMaxWidth())
                                if (r.checked) QuantityField(r.count, { r.count = it }, stringResource(R.string.item_qty))
                            }
                        }
                    }
                    Gap(16)
                    val chosen = rows.filter { it.checked && it.name.isNotBlank() }
                    Button(
                        onClick = {
                            val specs = chosen.map { r ->
                                Engine.DetectedSpec(r.name.trim(), r.p.label, r.count, r.p.anchor.cx, r.p.anchor.cy, r.p.region.grow(0.03).toNRect())
                            }
                            vm.run(msg(R.string.action_done, undo = true)) { e, d -> e.addDetected(d.state, viewId, specs) }
                            onDismiss()
                        },
                        enabled = chosen.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().heightIn(min = dimens.bigButton),
                        colors = ButtonDefaults.buttonColors(containerColor = Brand.Marker, contentColor = Brand.Ink),
                    ) { Text(pluralStringResource(R.plurals.detect_add, chosen.size, chosen.size)) }
                }
            }
        }
    }
}

/**
 * After an after photo: lines it up with the reference automatically and suggests counts. The landmarks it
 * finds are stored like manual ones (only if the user has set none), so the comparison works right away and
 * can still be corrected with Align.
 */
@Composable
fun SuggestSheet(vm: JobViewModel, s: JobState, viewId: String, afterPhotoId: String, onDismiss: () -> Unit) {
    val view = s.views[viewId] ?: run { onDismiss(); return }
    val after = s.afterPhotos[afterPhotoId] ?: run { onDismiss(); return }
    val dimens = LocalDimens.current
    var analysis by remember(afterPhotoId) { mutableStateOf<Assist.Analysis?>(null) }
    val picked = remember(afterPhotoId) { mutableStateListOf<String>() }
    LaunchedEffect(afterPhotoId) {
        val a = vm.graph.assist.analyse(s, viewId, afterPhotoId)
        a.align?.let { al ->
            val lm = AutoAlign.landmarks(al.refToAfter)
            if (after.landmarks.isEmpty() && lm.size >= 2) vm.runAwait { e, d -> e.setLandmarks(d.state, afterPhotoId, lm) }
        }
        picked.clear(); a.report?.findings?.filter { it.preselect }?.forEach { picked += it.itemId }
        analysis = a
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text(stringResource(R.string.suggest_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            Gap(8)
            val a = analysis
            if (a == null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(24.dp)); Text(stringResource(R.string.suggest_running), Modifier.padding(start = 12.dp))
                }
                return@Column
            }
            val r = a.report
            if (a.align == null || r == null) {
                Banner(stringResource(R.string.suggest_not_aligned), warn = true)
                return@Column
            }
            Banner(stringResource(R.string.suggest_aligned))
            Gap(8)
            val boxes = r.findings.filter { it.kind == AutoCompare.Kind.SEEN || it.kind == AutoCompare.Kind.FEWER_THAN_MARKED }.flatMap { f -> f.boxes.map { it to Found } } +
                r.changes.take(6).map { AutoCompare.mapBox(it, a.align.refToAfter).clamp() to Changed }
            BoxedPhoto(vm, afterPhotoId, after.photo.width.toFloat() / after.photo.height, boxes, stringResource(R.string.cd_after_photo, view.label))
            if (r.changes.isNotEmpty()) {
                Gap(4)
                Text(pluralStringResource(R.plurals.suggest_changes, r.changes.size.coerceAtMost(6), r.changes.size.coerceAtMost(6)), style = MaterialTheme.typography.bodyMedium)
            }
            Gap(8)
            if (r.findings.isEmpty()) Text(stringResource(R.string.suggest_nothing), style = MaterialTheme.typography.bodyLarge)
            r.findings.forEach { f ->
                val item = s.items[f.itemId] ?: return@forEach
                val text = "#${item.number} ${item.label}: " + when (f.kind) {
                    AutoCompare.Kind.SEEN -> stringResource(R.string.suggest_seen, f.seen, item.counts.required)
                    AutoCompare.Kind.FEWER_THAN_MARKED -> stringResource(R.string.suggest_fewer, f.seen, item.counts.required, item.counts.returned)
                    AutoCompare.Kind.LOOKS_UNCHANGED -> stringResource(R.string.suggest_unchanged)
                    AutoCompare.Kind.LOOKS_CHANGED -> stringResource(R.string.suggest_changed)
                }
                val selectable = f.kind == AutoCompare.Kind.SEEN || f.kind == AutoCompare.Kind.LOOKS_UNCHANGED
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Start) {
                    if (selectable) Checkbox(f.itemId in picked, { on -> if (on) picked += f.itemId else picked -= f.itemId })
                    else Gap(0)
                    Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = if (selectable) 0.dp else 12.dp))
                }
            }
            Gap(8)
            Text(stringResource(R.string.suggest_disclaimer), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Gap(16)
            val targets = r.findings.filter { it.itemId in picked }.mapNotNull { f ->
                val item = s.items[f.itemId] ?: return@mapNotNull null
                f.itemId to when (f.kind) {
                    AutoCompare.Kind.SEEN -> f.suggestedReturned
                    else -> item.counts.required - item.counts.blocked
                }
            }.toMap()
            Button(
                onClick = {
                    vm.run(msg(R.string.action_done, undo = true)) { e, d -> e.applySuggestions(d.state, targets) }
                    onDismiss()
                },
                enabled = targets.isNotEmpty() && !s.isClosed,
                modifier = Modifier.fillMaxWidth().heightIn(min = dimens.bigButton),
                colors = ButtonDefaults.buttonColors(containerColor = Brand.Marker, contentColor = Brand.Ink),
            ) { Text(pluralStringResource(R.plurals.suggest_apply, targets.size, targets.size)) }
        }
    }
}
