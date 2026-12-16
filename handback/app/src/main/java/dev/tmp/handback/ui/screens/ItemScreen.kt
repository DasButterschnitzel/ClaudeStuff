package dev.tmp.handback.ui.screens

import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tmp.handback.R
import dev.tmp.handback.data.Chain
import dev.tmp.handback.data.JobDoc
import dev.tmp.handback.domain.engine.PartSpec
import dev.tmp.handback.domain.event.ItemField
import dev.tmp.handback.domain.geometry.Pt
import dev.tmp.handback.domain.model.Item
import dev.tmp.handback.domain.model.ItemKind
import dev.tmp.handback.domain.model.JobState
import dev.tmp.handback.ui.JobViewModel
import dev.tmp.handback.ui.LocalGraph
import dev.tmp.handback.ui.Navigator
import dev.tmp.handback.ui.Route
import dev.tmp.handback.ui.components.CheckRow
import dev.tmp.handback.ui.components.ConfirmDialog
import dev.tmp.handback.ui.components.Gap
import dev.tmp.handback.ui.components.HIcons
import dev.tmp.handback.ui.components.NumberBadge
import dev.tmp.handback.ui.components.Panel
import dev.tmp.handback.ui.components.PhotoCanvas
import dev.tmp.handback.ui.components.QuantityField
import dev.tmp.handback.ui.components.RowGap
import dev.tmp.handback.ui.components.SectionTitle
import dev.tmp.handback.ui.components.rememberPhotoSource
import dev.tmp.handback.ui.components.rememberZoom
import dev.tmp.handback.ui.msg
import dev.tmp.handback.ui.theme.Brand
import dev.tmp.handback.ui.theme.LocalDimens
import kotlinx.coroutines.launch

@Composable
fun ItemScreen(nav: Navigator, route: Route.Item) {
    val snackbar = remember { SnackbarHostState() }
    val graph = LocalGraph.current
    val vm = dev.tmp.handback.ui.jobViewModel(graph, route.jobId)
    val doc by vm.doc.collectAsStateWithLifecycle()
    val item = doc?.state?.items?.get(route.itemId)
    AppScaffold(item?.let { "#${it.number} ${it.label}" } ?: "", nav, snackbar,
        actions = {
            val canUndo = doc?.let { graph.repo.engine.undoTarget(it.state, it.history) != null } == true
            IconButton(onClick = { vm.undo() }, enabled = canUndo) { Icon(HIcons.Undo, stringResource(R.string.action_undo)) }
        }) { pad ->
        WithJob(nav, route.jobId, snackbar) { jvm, d ->
            val it = d.state.items[route.itemId]
            if (it == null || it.removed) { LaunchedEffect(Unit) { nav.back() }; return@WithJob }
            Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                ItemPanel(jvm, d, it, nav)
            }
        }
    }
}

/** The view to show first: a current, correctly placed pin in the item's destination room wins. */
fun bestAnchor(s: JobState, item: Item) = s.anchorsOf(item.id).filter { s.views[it.viewId]?.removed == false }
    .sortedWith(compareBy({ it.needsRemap }, { s.views[it.viewId]?.roomId != item.destRoomId }, { s.views[it.viewId]?.label }))

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemPanel(vm: JobViewModel, doc: JobDoc, item: Item, nav: Navigator) {
    val s = doc.state
    val ctx = LocalContext.current
    val dimens = LocalDimens.current
    val scope = rememberCoroutineScope()
    val closed = s.isClosed
    val anchors = bestAnchor(s, item)
    var viewId by rememberSaveable(item.id) { mutableStateOf(anchors.firstOrNull()?.viewId) }
    if (viewId != null && anchors.none { it.viewId == viewId }) viewId = anchors.firstOrNull()?.viewId
    var dialog by rememberSaveable(item.id) { mutableStateOf<String?>(null) }
    val c = item.counts

    Gap(8)
    Row(verticalAlignment = Alignment.CenterVertically) {
        NumberBadge(item)
        RowGap(12)
        Column(Modifier.weight(1f)) {
            Text(item.label, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
            if (item.kind == ItemKind.PHYSICAL) Text(stringResource(R.string.goes_to, placeName(s, item, ctx)), style = MaterialTheme.typography.bodyLarge)
            if (item.destNote.isNotBlank()) Text(item.destNote, style = MaterialTheme.typography.bodyMedium)
            item.groupId?.let { g -> s.groups[g]?.let { Text(stringResource(R.string.item_group, it.number, it.label), style = MaterialTheme.typography.bodySmall) } }
        }
    }
    Gap()
    val view = viewId?.let { s.views[it] }
    if (view != null) {
        val anchor = anchors.firstOrNull { it.viewId == view.id }
        val zoom = rememberZoom(item.id, view.id)
        val focus = anchor?.let { a -> a.region?.let { r -> Pt((r.l + r.r) / 2, (r.t + r.b) / 2) } ?: Pt(a.x, a.y) }
        PhotoCanvas(
            photo = view.current.photo, pins = pinsFor(s, view.id, showAll = false, selected = item.id, only = item.id), zoom = zoom,
            contentDescription = stringResource(R.string.cd_reference_photo, view.label),
            modifier = Modifier.fillMaxWidth().aspectRatio((view.current.photo.width.toFloat() / view.current.photo.height).coerceIn(0.66f, 1.6f)),
            focus = focus, focusZoom = if (anchor?.region != null) 1.4 else 2.2,
        )
        if (anchors.size > 1) {
            Gap(6)
            Text(stringResource(R.string.other_angles), style = MaterialTheme.typography.titleSmall)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                anchors.map { it.viewId }.distinct().forEach { v ->
                    FilterChip(selected = v == viewId, onClick = { viewId = v }, label = { Text(s.views[v]?.label ?: "") })
                }
            }
        }
    } else {
        Panel { Text(stringResource(R.string.no_photo_item), style = MaterialTheme.typography.bodyMedium) }
    }
    item.detailPhotoId?.let { DetailPhoto(it, item.label) }

    Gap()
    // Counts
    Panel {
        Column {
            if (item.kind == ItemKind.TASK) {
                Text(stringResource(when { c.returned > 0 -> R.string.counts_task_done; c.blocked > 0 -> R.string.counts_task_blocked; else -> R.string.counts_task_open }),
                    style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.task_explain), style = MaterialTheme.typography.bodySmall)
            } else {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(c.pending.toString(), style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
                    RowGap(8)
                    Text(pluralStringResource(R.plurals.left_count, c.pending, c.pending).replace(c.pending.toString(), "").trim(),
                        style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 8.dp))
                }
                Text(stringResource(R.string.counts_back, c.returned, c.required), style = MaterialTheme.typography.titleMedium)
            }
            if (c.blocked > 0) {
                Text(pluralStringResource(R.plurals.missing_count, c.blocked, c.blocked), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleMedium)
                item.blockReasons.filter { it.isNotBlank() }.forEach { Text(stringResource(R.string.missing_reason, it), style = MaterialTheme.typography.bodyMedium) }
            }
            Gap()
            if (c.pending > 0) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { vm.run(msg(R.string.counts_back, c.returned + 1, c.required, undo = true)) { e, d -> e.returnOne(d.state, item.id) } },
                    enabled = !closed, modifier = Modifier.weight(1f).heightIn(min = dimens.bigButton),
                    colors = ButtonDefaults.buttonColors(containerColor = Brand.Marker, contentColor = Brand.Ink),
                ) {
                    Text(if (item.kind == ItemKind.TASK) stringResource(R.string.task_done) else stringResource(R.string.plus_one),
                        style = MaterialTheme.typography.headlineSmall.copy(textDirection = if (item.kind == ItemKind.TASK) TextDirection.Content else TextDirection.Ltr),
                        textAlign = TextAlign.Center)
                }
                if (item.kind == ItemKind.PHYSICAL && c.pending > 1) FilledTonalButton(
                    onClick = { vm.run(msg(R.string.returned_snack, item.number, item.label, undo = true)) { e, d -> e.returnAll(d.state, item.id) } },
                    enabled = !closed, modifier = Modifier.weight(1f).heightIn(min = dimens.bigButton),
                ) { Text(stringResource(R.string.return_all), style = MaterialTheme.typography.titleMedium) }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (item.kind == ItemKind.PHYSICAL) TextButton(onClick = { dialog = "exact" }, enabled = !closed) { Text(stringResource(R.string.set_exact)) }
                if (c.pending > 0) TextButton(onClick = { dialog = "block" }, enabled = !closed) { Text(stringResource(R.string.block)) }
                if (c.blocked > 0) TextButton(onClick = { dialog = "recover" }, enabled = !closed) { Text(stringResource(R.string.recover)) }
                if (c.blocked > 0) TextButton(onClick = { dialog = "unblock" }, enabled = !closed) { Text(stringResource(R.string.unblock)) }
            }
        }
    }
    Gap()
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = item.hostReview, enabled = !closed, onClick = { vm.run { e, d -> e.setHostReview(d.state, item.id, !item.hostReview) } },
            label = { Text(stringResource(if (item.hostReview) R.string.host_review_on else R.string.host_review)) }, leadingIcon = { Icon(HIcons.Flag, null) })
        FilterChip(selected = false, enabled = !closed, onClick = { dialog = "note" }, label = { Text(stringResource(R.string.note_add)) }, leadingIcon = { Icon(HIcons.Note, null) })
        FilterChip(selected = item.sourceNote.isNotBlank() || item.boxNote.isNotBlank(), enabled = !closed, onClick = { dialog = "temp" },
            label = { Text(stringResource(R.string.temp_section)) }, leadingIcon = { Icon(HIcons.Box, null) })
        DetailPhotoButton(vm, item, closed)
    }
    if (item.sourceNote.isNotBlank() || item.boxNote.isNotBlank()) {
        Gap(8)
        if (item.sourceNote.isNotBlank()) Text(stringResource(R.string.now_at, item.sourceNote), style = MaterialTheme.typography.bodyLarge)
        if (item.boxNote.isNotBlank()) Text(stringResource(R.string.in_box, item.boxNote), style = MaterialTheme.typography.bodyLarge)
    }
    if (item.notes.isNotEmpty()) {
        SectionTitle(stringResource(R.string.notes))
        item.notes.forEach { n ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(n.text, style = MaterialTheme.typography.bodyLarge)
                    if (n.private) Text(stringResource(R.string.note_private_badge), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                }
                IconButton(onClick = { vm.run(msg(R.string.deleted, undo = true)) { e, d -> e.removeNote(d.state, item.id, n.id) } }, enabled = !closed) {
                    Icon(HIcons.Delete, stringResource(R.string.action_delete))
                }
            }
        }
    }
    SectionTitle(stringResource(R.string.action_edit))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { dialog = "edit" }, enabled = !closed) { Icon(HIcons.Edit, null); RowGap(6); Text(stringResource(R.string.item_edit)) }
        if (item.kind == ItemKind.PHYSICAL && c.required > 1 && item.groupId == null)
            OutlinedButton(onClick = { dialog = "split" }, enabled = !closed && c.accounted == 0) { Text(stringResource(R.string.item_split)) }
        OutlinedButton(onClick = { dialog = "bundle" }, enabled = !closed) { Text(stringResource(R.string.bundle_create)) }
        OutlinedButton(onClick = { dialog = "delete" }, enabled = !closed) { Icon(HIcons.Delete, null); RowGap(6); Text(stringResource(R.string.action_delete)) }
    }
    Gap(32)

    when (dialog) {
        "exact" -> QtyDialog(stringResource(R.string.exact_title), c.returned, 0, c.required - c.blocked, onDismiss = { dialog = null }) { n ->
            vm.run(msg(R.string.counts_back, n, c.required, undo = true)) { e, d -> e.setReturnedExactly(d.state, item.id, n) }
        }
        "block" -> BlockDialog(item, onDismiss = { dialog = null }) { n, why ->
            vm.run(msg(R.string.block_title, undo = true)) { e, d -> e.block(d.state, item.id, n, why) }
        }
        "recover" -> QtyDialog(stringResource(R.string.recover_title), c.blocked, 1, c.blocked, onDismiss = { dialog = null }) { n ->
            vm.run(msg(R.string.counts_back, c.returned + n, c.required, undo = true)) { e, d -> e.recover(d.state, item.id, n) }
        }
        "unblock" -> QtyDialog(stringResource(R.string.unblock), c.blocked, 1, c.blocked, onDismiss = { dialog = null }) { n ->
            vm.run(msg(R.string.action_done, undo = true)) { e, d -> e.unblock(d.state, item.id, n) }
        }
        "note" -> NoteDialog(onDismiss = { dialog = null }) { text, private -> vm.run { e, d -> e.addNote(d.state, item.id, text, private) } }
        "temp" -> TempDialog(item, onDismiss = { dialog = null }) { now, box ->
            vm.run { e, d ->
                val ch = Chain(d.state)
                if (now != item.sourceNote) ch.step(e.edit(ch.state, item.id, ItemField.SOURCE_NOTE, now))
                if (box != item.boxNote) ch.step(e.edit(ch.state, item.id, ItemField.BOX_NOTE, box))
                ch.result()
            }
        }
        "edit" -> EditItemDialog(s, item, onDismiss = { dialog = null }) { label, qty, room, zone, note ->
            vm.run { e, d ->
                val ch = Chain(d.state)
                if (label != item.label) ch.step(e.edit(ch.state, item.id, ItemField.LABEL, label))
                if (qty != item.counts.required) ch.step(e.setQuantity(ch.state, item.id, qty))
                if (room != item.destRoomId) ch.step(e.edit(ch.state, item.id, ItemField.DEST_ROOM, room))
                if (zone != item.destZoneId) ch.step(e.edit(ch.state, item.id, ItemField.DEST_ZONE, zone))
                if (note != item.destNote) ch.step(e.edit(ch.state, item.id, ItemField.DEST_NOTE, note))
                ch.result()
            }
        }
        "split" -> SplitDialog(s, item, onDismiss = { dialog = null }) { parts -> vm.run(msg(R.string.action_done, undo = true)) { e, d -> e.split(d.state, item.id, parts) } }
        "bundle" -> BundleDialog(s, item, onDismiss = { dialog = null }) { name, ids -> vm.run(msg(R.string.action_done, undo = true)) { e, d -> e.createBundle(d.state, name, ids) } }
        "delete" -> ConfirmDialog(stringResource(R.string.action_delete), stringResource(R.string.item_delete_confirm, item.number, item.label),
            stringResource(R.string.action_delete), destructive = true, onDismiss = { dialog = null }, onConfirm = {
                vm.run(msg(R.string.item_deleted, item.number, undo = true)) { e, d -> e.removeItem(d.state, item.id) }
            })
    }
}

@Composable
private fun DetailPhoto(photoId: String, label: String) {
    val graph = LocalGraph.current
    var img by remember(photoId) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(photoId) { img = graph.photos.bitmap(photoId, 1024)?.asImageBitmap() }
    Gap(8)
    Text(stringResource(R.string.detail_photo), style = MaterialTheme.typography.titleSmall)
    img?.let {
        Image(it, stringResource(R.string.cd_detail_photo, label), contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp).clip(RoundedCornerShape(12.dp)))
    } ?: Text(stringResource(R.string.photo_unavailable))
}

@Composable
private fun DetailPhotoButton(vm: JobViewModel, item: Item, closed: Boolean) {
    val scope = rememberCoroutineScope()
    val src = rememberPhotoSource(maxMany = 1, onMessage = { m -> vm.say(dev.tmp.handback.ui.UiMessage { m }) }) { uris, cleanup ->
        scope.launch {
            vm.importPhoto(uris.first())?.let { p -> vm.runAwait(msg(R.string.action_done, undo = true)) { e, d -> e.edit(d.state, item.id, ItemField.DETAIL_PHOTO, p.photoId) } }
            cleanup()
        }
    }
    var choose by remember { mutableStateOf(false) }
    FilterChip(selected = item.detailPhotoId != null, enabled = !closed, onClick = { if (src.canTake) choose = true else src.pick() },
        label = { Text(stringResource(R.string.detail_add)) }, leadingIcon = { Icon(HIcons.Camera, null) })
    if (choose) AlertDialog(
        onDismissRequest = { choose = false },
        title = { Text(stringResource(R.string.detail_add)) },
        text = {
            Column {
                TextButton(onClick = { choose = false; src.take() }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.photo_take)) }
                TextButton(onClick = { choose = false; src.pick() }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.photo_pick)) }
            }
        },
        confirmButton = { TextButton(onClick = { choose = false }) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
fun QtyDialog(title: String, initial: Int, min: Int, max: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    var n by rememberSaveable { mutableIntStateOf(initial.coerceIn(min, maxOf(min, max))) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) },
        text = { QuantityField(n, { n = it }, title, min = min, max = maxOf(min, max)) },
        confirmButton = { TextButton(onClick = { onConfirm(n); onDismiss() }) { Text(stringResource(R.string.action_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } })
}

@Composable
private fun BlockDialog(item: Item, onDismiss: () -> Unit, onConfirm: (Int, String) -> Unit) {
    var n by rememberSaveable { mutableIntStateOf(item.counts.pending) }
    var why by rememberSaveable { mutableStateOf("") }
    var err by rememberSaveable { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.block_title)) },
        text = {
            Column {
                if (item.kind == ItemKind.PHYSICAL) QuantityField(n, { n = it }, stringResource(R.string.block_qty), min = 1, max = item.counts.pending)
                Gap(8)
                OutlinedTextField(why, { why = it.take(200); err = false }, label = { Text(stringResource(R.string.block_reason)) },
                    placeholder = { Text(stringResource(R.string.block_reason_hint)) }, isError = err,
                    supportingText = { if (err) Text(stringResource(R.string.block_reason_required)) }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(onClick = { if (why.isBlank()) err = true else { onConfirm(n, why.trim()); onDismiss() } }) { Text(stringResource(R.string.action_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } })
}

@Composable
private fun NoteDialog(onDismiss: () -> Unit, onConfirm: (String, Boolean) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var private by rememberSaveable { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.note_add)) },
        text = {
            Column {
                OutlinedTextField(text, { text = it.take(500) }, label = { Text(stringResource(R.string.note_hint)) }, modifier = Modifier.fillMaxWidth())
                CheckRow(stringResource(R.string.note_private), private, { private = it })
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(text.trim(), private); onDismiss() }, enabled = text.isNotBlank()) { Text(stringResource(R.string.action_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } })
}

@Composable
private fun TempDialog(item: Item, onDismiss: () -> Unit, onConfirm: (String, String) -> Unit) {
    var now by rememberSaveable { mutableStateOf(item.sourceNote) }
    var box by rememberSaveable { mutableStateOf(item.boxNote) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.temp_section)) },
        text = {
            Column {
                OutlinedTextField(now, { now = it.take(200) }, label = { Text(stringResource(R.string.temp_now_at)) },
                    placeholder = { Text(stringResource(R.string.temp_now_at_hint)) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(box, { box = it.take(120) }, label = { Text(stringResource(R.string.temp_box)) },
                    placeholder = { Text(stringResource(R.string.temp_box_hint)) }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(now.trim(), box.trim()); onDismiss() }) { Text(stringResource(R.string.action_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditItemDialog(s: JobState, item: Item, onDismiss: () -> Unit, onConfirm: (String, Int, String?, String?, String) -> Unit) {
    var label by rememberSaveable { mutableStateOf(item.label) }
    var qty by rememberSaveable { mutableIntStateOf(item.counts.required) }
    var room by rememberSaveable { mutableStateOf(item.destRoomId) }
    var zone by rememberSaveable { mutableStateOf(item.destZoneId) }
    var note by rememberSaveable { mutableStateOf(item.destNote) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.item_edit)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(label, { label = it.take(80) }, label = { Text(stringResource(R.string.item_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (item.kind == ItemKind.PHYSICAL) {
                    Gap(8)
                    QuantityField(qty, { qty = it }, stringResource(R.string.item_qty), min = 1)
                    if (qty < item.counts.accounted) Text(stringResource(R.string.qty_below_accounted, item.counts.accounted), color = MaterialTheme.colorScheme.error)
                    Gap(8)
                    Text(stringResource(R.string.item_dest_room), style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        s.liveRooms.forEach { r -> FilterChip(room == r.id, { room = r.id; zone = null }, { Text(r.name) }) }
                    }
                    room?.let { rid ->
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(zone == null, { zone = null }, { Text(stringResource(R.string.no_zone)) })
                            s.zonesOf(rid).forEach { z -> FilterChip(zone == z.id, { zone = z.id }, { Text(z.name) }) }
                        }
                    }
                    OutlinedTextField(note, { note = it.take(200) }, label = { Text(stringResource(R.string.item_dest_note)) }, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(label.trim(), qty, room, zone, note.trim()); onDismiss() },
                enabled = label.isNotBlank() && qty >= item.counts.accounted) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SplitDialog(s: JobState, item: Item, onDismiss: () -> Unit, onConfirm: (List<PartSpec>) -> Unit) {
    val total = item.counts.required
    val qtys = remember { mutableStateListOf(total - total / 2, total / 2) }
    val rooms = remember { mutableStateListOf(item.destRoomId, item.destRoomId) }
    val sum = qtys.sum()
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.item_split)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.item_split_explain, total))
                qtys.indices.forEach { i ->
                    Gap(8)
                    QuantityField(qtys[i], { qtys[i] = it }, stringResource(R.string.item_split_part, i + 1), min = 1, max = total)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        s.liveRooms.forEach { r -> FilterChip(rooms[i] == r.id, { rooms[i] = r.id }, { Text(r.name) }) }
                    }
                }
                if (qtys.size < 4) TextButton(onClick = { qtys.add(1); rooms.add(item.destRoomId) }) { Text(stringResource(R.string.action_add)) }
                Text(stringResource(R.string.item_split_sum, sum, total), color = if (sum == total) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(qtys.indices.map { PartSpec(qtys[it], rooms[it], null, item.destNote) }); onDismiss() }, enabled = sum == total) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } })
}

@Composable
private fun BundleDialog(s: JobState, item: Item, onDismiss: () -> Unit, onConfirm: (String, List<String>) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    val chosen = remember { mutableStateListOf(item.id) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.bundle_create)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(name, { name = it.take(60) }, label = { Text(stringResource(R.string.bundle_name)) },
                    placeholder = { Text(stringResource(R.string.bundle_name_hint)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(stringResource(R.string.bundle_members), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
                s.liveItems.filter { it.kind == ItemKind.PHYSICAL }.forEach { it ->
                    CheckRow("#${it.number} ${it.label}", it.id in chosen, { on -> if (on) chosen.add(it.id) else chosen.remove(it.id) })
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(name.trim(), chosen.toList()); onDismiss() }, enabled = name.isNotBlank() && chosen.isNotEmpty()) { Text(stringResource(R.string.action_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } })
}
