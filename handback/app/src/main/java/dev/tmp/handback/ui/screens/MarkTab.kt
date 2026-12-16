package dev.tmp.handback.ui.screens

import dev.tmp.handback.ui.components.Choice
import dev.tmp.handback.ui.components.ChoiceRow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.tmp.handback.R
import dev.tmp.handback.data.JobDoc
import dev.tmp.handback.domain.engine.Engine
import dev.tmp.handback.domain.geometry.Pt
import dev.tmp.handback.domain.model.Item
import dev.tmp.handback.domain.model.ItemKind
import dev.tmp.handback.domain.model.JobState
import dev.tmp.handback.domain.model.NRect
import dev.tmp.handback.domain.model.PhotoRef
import dev.tmp.handback.domain.query.Queries
import dev.tmp.handback.ui.JobViewModel
import dev.tmp.handback.ui.Navigator
import dev.tmp.handback.ui.Route
import dev.tmp.handback.ui.components.ConfirmDialog
import dev.tmp.handback.ui.components.Gap
import dev.tmp.handback.ui.components.HIcons
import dev.tmp.handback.ui.components.NumberBadge
import dev.tmp.handback.ui.components.PhotoCanvas
import dev.tmp.handback.ui.components.PinUi
import dev.tmp.handback.ui.components.QuantityField
import dev.tmp.handback.ui.components.RowGap
import dev.tmp.handback.ui.components.TextDialog
import dev.tmp.handback.ui.components.pinState
import dev.tmp.handback.ui.components.rememberPhotoSource
import dev.tmp.handback.ui.components.rememberZoom
import dev.tmp.handback.ui.msg
import dev.tmp.handback.ui.theme.Brand
import dev.tmp.handback.ui.theme.LocalDimens
import kotlinx.coroutines.launch

fun pinsFor(s: JobState, viewId: String, showAll: Boolean = true, selected: String? = null, only: String? = null): List<PinUi> =
    s.anchorsOnView(viewId).mapNotNull { a ->
        val it = s.items[a.itemId]?.takeIf { i -> !i.removed } ?: return@mapNotNull null
        if (only != null && it.id != only) return@mapNotNull null
        if (!showAll && it.counts.pending == 0 && it.id != selected) return@mapNotNull null
        PinUi(a.id, it.id, it.number, it.label, a.x, a.y, a.region, it.counts.pinState(), it.counts.pending, a.needsRemap, it.id == selected)
    }.sortedBy { it.number }

fun placeName(s: JobState, item: Item, ctx: android.content.Context): String {
    val room = item.destRoomId?.let { s.rooms[it]?.name }
    val zone = item.destZoneId?.let { s.zones[it]?.name }
    return when {
        room != null && zone != null -> ctx.getString(R.string.room_zone, room, zone)
        room != null -> room
        else -> ctx.getString(R.string.unplaced)
    }
}

/** Where a new mark goes: a point or an area on a view. */
data class PendingMark(val viewId: String, val x: Double, val y: Double, val region: NRect?)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarkTab(vm: JobViewModel, doc: JobDoc, nav: Navigator) {
    val s = doc.state
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val rooms = s.liveRooms
    var roomId by rememberSaveable { mutableStateOf(rooms.firstOrNull()?.id) }
    if (roomId == null || rooms.none { it.id == roomId }) roomId = rooms.firstOrNull()?.id
    val views = roomId?.let { s.viewsOf(it) }.orEmpty()
    var viewId by rememberSaveable { mutableStateOf(views.firstOrNull()?.id) }
    if (viewId == null || views.none { it.id == viewId }) viewId = views.firstOrNull()?.id
    val view = viewId?.let { s.views[it] }
    var area by rememberSaveable { mutableStateOf(false) }
    var showAll by rememberSaveable { mutableStateOf(true) }
    var pendingX by rememberSaveable { mutableStateOf<List<Double>?>(null) }
    var noPhotoEditor by rememberSaveable { mutableStateOf(false) }
    var addRoom by rememberSaveable { mutableStateOf(false) }
    var angleSheet by rememberSaveable { mutableStateOf<String?>(null) } // "new" or "replace:<viewId>"
    var renameView by rememberSaveable { mutableStateOf(false) }
    var removeView by rememberSaveable { mutableStateOf(false) }
    var pinMenu by rememberSaveable { mutableStateOf<String?>(null) }
    var moving by rememberSaveable { mutableStateOf<String?>(null) }
    var detectFor by rememberSaveable { mutableStateOf<String?>(null) }
    val zoom = rememberZoom(viewId)
    val closed = s.isClosed

    val pending = pendingX?.let { v -> PendingMark(viewId ?: "", v[0], v[1], if (v.size == 6) NRect(v[2], v[3], v[4], v[5]) else null) }

    val photoPane: @Composable (Modifier, Boolean) -> Unit = { m, fill ->
        Column(m) {
            if (view == null) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.mark_no_photo_room), style = MaterialTheme.typography.bodyLarge)
                    Gap()
                    Button(onClick = { angleSheet = "new" }, enabled = !closed) { Icon(HIcons.Camera, null); RowGap(8); Text(stringResource(R.string.add_angle)) }
                }
            } else {
                val pins = pinsFor(s, view.id, showAll)
                PhotoCanvas(
                    photo = view.current.photo, pins = pins, zoom = zoom,
                    contentDescription = stringResource(R.string.cd_reference_photo, view.label),
                    modifier = if (fill) Modifier.fillMaxWidth().weight(1f, fill = true).heightIn(min = 240.dp)
                    else Modifier.fillMaxWidth().aspectRatio((view.current.photo.width.toFloat() / view.current.photo.height).coerceIn(0.66f, 1.6f)),
                    areaMode = area && moving == null,
                    onTap = if (closed) null else { p: Pt ->
                        val mv = moving
                        if (mv != null) {
                            moving = null
                            vm.run(msg(R.string.action_done, undo = true)) { e, d -> e.moveAnchor(d.state, mv, p.x, p.y) }
                        } else if (!area) pendingX = listOf(p.x, p.y)
                    },
                    onArea = if (closed) null else { r: NRect -> pendingX = listOf((r.l + r.r) / 2, (r.t + r.b) / 2, r.l, r.t, r.r, r.b) },
                    onPinClick = { p -> pinMenu = p.anchorId },
                )
                Gap(8)
                Text(
                    if (moving != null) stringResource(R.string.mark_needs_remap) else stringResource(if (area) R.string.mark_hint_area else R.string.mark_hint),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Gap(8)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    ChoiceRow(
                        listOf(Choice(stringResource(R.string.mark_mode_point), HIcons.Point), Choice(stringResource(R.string.mark_mode_area), HIcons.Area)),
                        selected = if (area) 1 else 0,
                        onSelect = { area = it == 1 },
                    )
                    RowGap(8)
                    FilterChip(selected = showAll, onClick = { showAll = !showAll }, label = { Text(stringResource(if (showAll) R.string.show_all else R.string.show_open)) })
                    RowGap(8)
                    AssistChip(onClick = { detectFor = view.id }, enabled = !closed, label = { Text(stringResource(R.string.detect_action)) },
                        leadingIcon = { Icon(HIcons.Auto, null) })
                }
            }
        }
    }

    val listPane: @Composable (Modifier) -> Unit = { m ->
        Column(m) {
            if (view != null) {
                val pins = pinsFor(s, view.id, true)
                Text(pluralStringResource(R.plurals.marks_on_photo, pins.size, pins.size), style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() })
                if (pins.isEmpty()) Text(stringResource(R.string.mark_none), style = MaterialTheme.typography.bodyMedium)
                pins.distinctBy { it.itemId }.forEach { p ->
                    val item = s.items[p.itemId] ?: return@forEach
                    ItemLine(s, item, onClick = { nav.go(Route.Item(s.jobId, item.id)) })
                }
                Gap(8)
                Row {
                    TextButton(onClick = { renameView = true }, enabled = !closed) { Text(stringResource(R.string.rename_angle)) }
                    TextButton(onClick = { angleSheet = "replace:${view.id}" }, enabled = !closed) { Text(stringResource(R.string.replace_photo)) }
                    TextButton(onClick = { removeView = true }, enabled = !closed) { Text(stringResource(R.string.remove_angle)) }
                }
            }
            val unpinned = s.liveItems.filter { it.destRoomId == roomId && s.anchorsOf(it.id).isEmpty() }
            if (unpinned.isNotEmpty()) {
                Gap(8)
                Text(stringResource(R.string.mark_without_photo), style = MaterialTheme.typography.titleSmall)
                unpinned.forEach { ItemLine(s, it) { nav.go(Route.Item(s.jobId, it.id)) } }
            }
            Gap(8)
            OutlinedButton(onClick = { noPhotoEditor = true }, enabled = !closed, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(HIcons.Add, null); RowGap(8); Text(stringResource(R.string.mark_without_photo))
            }
            Gap(24)
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        // Rooms and angles
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            rooms.forEach { r -> FilterChip(selected = r.id == roomId, onClick = { roomId = r.id }, label = { Text(r.name) }) }
            AssistChip(onClick = { addRoom = true }, enabled = !closed, label = { Text(stringResource(R.string.add_room)) }, leadingIcon = { Icon(HIcons.Add, null) })
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            views.forEach { v -> FilterChip(selected = v.id == viewId, onClick = { viewId = v.id }, label = { Text(v.label) }) }
            if (roomId != null) AssistChip(onClick = { angleSheet = "new" }, enabled = !closed, label = { Text(stringResource(R.string.add_angle)) }, leadingIcon = { Icon(HIcons.Camera, null) })
        }
        if (isExpanded()) {
            Row(Modifier.fillMaxSize()) {
                photoPane(Modifier.weight(0.62f).fillMaxHeight().padding(end = 12.dp), true)
                listPane(Modifier.weight(0.38f).fillMaxHeight().verticalScroll(rememberScrollState()))
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                photoPane(Modifier.fillMaxWidth(), false)
                Gap()
                listPane(Modifier.fillMaxWidth())
            }
        }
    }

    if (addRoom) TextDialog(stringResource(R.string.add_room), stringResource(R.string.room_name), onDismiss = { addRoom = false },
        onConfirm = { n -> vm.run { e, d -> e.addRoom(d.state, n) } })
    if (renameView && view != null) TextDialog(stringResource(R.string.rename_angle), stringResource(R.string.angle_label), initial = view.label,
        onDismiss = { renameView = false }, onConfirm = { n -> vm.run { e, d -> e.relabelView(d.state, view.id, n) } })
    if (removeView && view != null) ConfirmDialog(stringResource(R.string.remove_angle), view.label, stringResource(R.string.action_delete), destructive = true,
        onDismiss = { removeView = false }, onConfirm = { vm.run(msg(R.string.deleted, undo = true)) { e, d -> e.removeView(d.state, view.id) } })
    angleSheet?.let { mode ->
        AngleSheet(vm, replace = mode.startsWith("replace:"), onDismiss = { angleSheet = null }) { label, photos ->
            val rid = roomId ?: return@AngleSheet
            scope.launch {
                if (mode.startsWith("replace:")) {
                    val vid = mode.removePrefix("replace:")
                    photos.firstOrNull()?.let { p -> vm.runAwait(msg(R.string.action_done, undo = true)) { e, d -> e.replaceView(d.state, vid, p) } }
                } else {
                    photos.forEachIndexed { i, p ->
                        val lbl = if (i == 0) label else "$label ${i + 1}"
                        val newId = java.util.UUID.randomUUID().toString()
                        if (vm.runAwait { e, d -> e.addView(d.state, rid, null, lbl, p, newId) } == null && i == 0) {
                            viewId = newId
                            // Offer the detector's proposals right away; on devices without it nothing pops up.
                            if (vm.graph.assist.available()) detectFor = newId
                        }
                    }
                }
                angleSheet = null
            }
        }
    }
    pinMenu?.let { anchorId ->
        val a = s.anchors[anchorId]
        val item = a?.let { s.items[it.itemId] }
        if (a == null || item == null) { pinMenu = null; return@let }
        AlertDialog(
            onDismissRequest = { pinMenu = null },
            title = { Text("#${item.number} ${item.label}") },
            text = {
                Column {
                    TextButton(onClick = { pinMenu = null; nav.go(Route.Item(s.jobId, item.id)) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_edit)) }
                    TextButton(onClick = { pinMenu = null; moving = anchorId }, enabled = !closed, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.mark_move)) }
                    TextButton(onClick = { pinMenu = null; vm.run(msg(R.string.deleted, undo = true)) { e, d -> e.removeAnchor(d.state, anchorId) } },
                        enabled = !closed, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.mark_remove)) }
                }
            },
            confirmButton = { TextButton(onClick = { pinMenu = null }) { Text(stringResource(R.string.action_close)) } },
        )
    }
    if (pending != null && view != null) {
        ItemEditorSheet(vm, s, roomId, pending.copy(viewId = view.id), onDismiss = { pendingX = null })
    }
    if (noPhotoEditor) ItemEditorSheet(vm, s, roomId, null, onDismiss = { noPhotoEditor = false })
    detectFor?.let { vid -> DetectSheet(vm, s, vid, onDismiss = { detectFor = null }) }
}

@Composable
fun ItemLine(s: JobState, item: Item, trailing: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val main: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NumberBadge(item)
            RowGap(12)
            Column {
                Text(item.label, style = MaterialTheme.typography.titleMedium)
                val counts = if (item.kind == ItemKind.TASK) stringResource(
                    when { item.counts.returned > 0 -> R.string.counts_task_done; item.counts.blocked > 0 -> R.string.counts_task_blocked; else -> R.string.counts_task_open }
                ) else stringResource(R.string.counts_back, item.counts.returned, item.counts.required) +
                    if (item.counts.blocked > 0) " · " + pluralStringResource(R.plurals.missing_count, item.counts.blocked, item.counts.blocked) else ""
                Text(counts, style = MaterialTheme.typography.bodyMedium,
                    color = if (item.counts.blocked > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                val where = listOfNotNull(placeName(s, item, ctx).takeIf { item.kind == ItemKind.PHYSICAL }, item.destNote.takeIf { it.isNotBlank() }).joinToString(" · ")
                if (where.isNotEmpty()) Text(where, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (item.sourceNote.isNotBlank()) Text(stringResource(R.string.now_at, item.sourceNote), style = MaterialTheme.typography.bodySmall)
                if (item.boxNote.isNotBlank()) Text(stringResource(R.string.in_box, item.boxNote), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    val gap = with(androidx.compose.ui.platform.LocalDensity.current) { 8.dp.roundToPx() }
    // The action sits beside the text while it needs at most 40 % of the row; a wider one (a long "Mark done" in
    // de, ka, el, hy, ...) goes below the text, end-aligned, so the name keeps the full width and no word is split.
    androidx.compose.ui.layout.Layout(
        content = { main(); if (trailing != null) Box { trailing() } },
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(onClick = onClick).padding(vertical = 6.dp),
    ) { ms, c ->
        val w = c.maxWidth
        val loose = c.copy(minWidth = 0, minHeight = 0)
        if (ms.size < 2) {
            val m = ms[0].measure(loose)
            val h = maxOf(m.height, c.minHeight)
            return@Layout layout(w, h) { m.placeRelative(0, (h - m.height) / 2) }
        }
        val beside = ms[1].maxIntrinsicWidth(c.maxHeight) <= w * 0.4f
        if (beside) {
            val t = ms[1].measure(loose.copy(maxWidth = (w * 0.4f).toInt()))
            val m = ms[0].measure(loose.copy(maxWidth = (w - t.width - gap).coerceAtLeast(0)))
            val h = maxOf(m.height, t.height, c.minHeight)
            layout(w, h) { m.placeRelative(0, (h - m.height) / 2); t.placeRelative(w - t.width, (h - t.height) / 2) }
        } else {
            val m = ms[0].measure(loose)
            val t = ms[1].measure(loose)
            val h = maxOf(m.height + gap + t.height, c.minHeight)
            layout(w, h) { m.placeRelative(0, 0); t.placeRelative(w - t.width, m.height + gap) }
        }
    }
}

/** New item (optionally pinned) or link of an existing item to this angle instead of a duplicate. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ItemEditorSheet(vm: JobViewModel, s: JobState, roomId: String?, mark: PendingMark?, onDismiss: () -> Unit) {
    var label by rememberSaveable { mutableStateOf("") }
    var qty by rememberSaveable { mutableIntStateOf(1) }
    var task by rememberSaveable { mutableStateOf(false) }
    var destRoom by rememberSaveable { mutableStateOf(roomId) }
    var destZone by rememberSaveable { mutableStateOf<String?>(null) }
    var note by rememberSaveable { mutableStateOf("") }
    var duplicate by rememberSaveable { mutableStateOf<String?>(null) }
    var addZone by rememberSaveable { mutableStateOf(false) }
    var labelError by rememberSaveable { mutableStateOf(false) }
    val dimens = LocalDimens.current
    val linkable = if (mark == null) emptyList() else s.liveItems.filter { it.kind == ItemKind.PHYSICAL && s.anchorsOf(it.id).none { a -> a.viewId == mark.viewId } &&
        (it.destRoomId == roomId || s.anchorsOf(it.id).any { a -> s.views[a.viewId]?.roomId == roomId }) }

    fun link(itemId: String) {
        val m = mark ?: return
        val n = s.items[itemId]?.number ?: 0
        vm.run(msg(R.string.item_linked, n, undo = true)) { e, d -> e.pinExisting(d.state, itemId, Engine.Pin(m.viewId, m.x, m.y, m.region)) }
        onDismiss()
    }

    fun add() {
        val kind = if (task || mark == null && task) ItemKind.TASK else ItemKind.PHYSICAL
        val pin = mark?.let { Engine.Pin(it.viewId, it.x, it.y, it.region) }
        val q = if (kind == ItemKind.TASK) 1 else qty
        vm.run(msg(R.string.item_added, s.nextNumber, undo = true)) { e, d ->
            e.addItem(d.state, label.trim(), kind, q, if (kind == ItemKind.TASK) null else destRoom, if (kind == ItemKind.TASK) null else destZone, note.trim(), pin)
        }
        onDismiss()
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text(stringResource(R.string.item_new), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            if (mark != null) {
                Gap(8)
                Text(stringResource(R.string.item_reuse), style = MaterialTheme.typography.titleSmall)
                if (linkable.isEmpty()) Text(stringResource(R.string.item_reuse_none), style = MaterialTheme.typography.bodySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    linkable.forEach { it ->
                        AssistChip(onClick = { link(it.id) }, label = { Text(stringResource(R.string.item_link, it.number, it.label)) }, leadingIcon = { Icon(HIcons.Link, null) })
                    }
                }
            }
            Gap()
            if (mark == null) {
                FilterChip(selected = task, onClick = { task = !task }, label = { Text(stringResource(R.string.item_is_task)) })
                if (task) Text(stringResource(R.string.task_explain), style = MaterialTheme.typography.bodySmall)
            }
            OutlinedTextField(label, { label = it.take(80); labelError = false }, label = { Text(stringResource(R.string.item_label)) },
                placeholder = { Text(stringResource(if (task) R.string.task_hint else R.string.item_label_hint)) },
                isError = labelError, supportingText = { if (labelError) Text(stringResource(R.string.item_label_required)) },
                singleLine = true, modifier = Modifier.fillMaxWidth())
            if (!task) {
                Gap(8)
                QuantityField(qty, { qty = it }, stringResource(R.string.item_qty))
                Gap()
                Text(stringResource(R.string.item_dest_room), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    s.liveRooms.forEach { r -> FilterChip(selected = destRoom == r.id, onClick = { destRoom = r.id; destZone = null }, label = { Text(r.name) }) }
                }
                destRoom?.let { rid ->
                    Text(stringResource(R.string.item_dest_zone), style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = destZone == null, onClick = { destZone = null }, label = { Text(stringResource(R.string.no_zone)) })
                        s.zonesOf(rid).forEach { z -> FilterChip(selected = destZone == z.id, onClick = { destZone = z.id }, label = { Text(z.name) }) }
                        AssistChip(onClick = { addZone = true }, label = { Text(stringResource(R.string.add_zone)) }, leadingIcon = { Icon(HIcons.Add, null) })
                    }
                }
                OutlinedTextField(note, { note = it.take(200) }, label = { Text(stringResource(R.string.item_dest_note)) },
                    placeholder = { Text(stringResource(R.string.item_dest_note_hint)) }, modifier = Modifier.fillMaxWidth())
            }
            Gap(20)
            Button(
                onClick = {
                    if (label.isBlank()) { labelError = true; return@Button }
                    val dup = if (task) emptyList() else Queries.likelyDuplicates(s, label, destRoom)
                    if (dup.isNotEmpty()) duplicate = dup.first().id else add()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = dimens.bigButton),
                colors = ButtonDefaults.buttonColors(containerColor = Brand.Marker, contentColor = Brand.Ink),
            ) { Text(stringResource(R.string.action_add)) }
        }
    }
    duplicate?.let { id ->
        val other = s.items[id]
        if (other == null) { duplicate = null; return@let }
        AlertDialog(
            onDismissRequest = { duplicate = null },
            text = { Text(stringResource(R.string.item_duplicate, other.number, other.label)) },
            confirmButton = {
                if (mark != null) TextButton(onClick = { duplicate = null; link(id) }) { Text(stringResource(R.string.item_link_instead)) }
            },
            dismissButton = { TextButton(onClick = { duplicate = null; add() }) { Text(stringResource(R.string.item_add_anyway)) } },
        )
    }
    if (addZone) destRoom?.let { rid ->
        TextDialog(stringResource(R.string.add_zone), stringResource(R.string.zone_name), onDismiss = { addZone = false }, onConfirm = { n ->
            val zid = java.util.UUID.randomUUID().toString()
            vm.run { e, d -> e.addZone(d.state, rid, n, zid) }
            destZone = zid
        })
    }
}

/** Label presets plus camera or picker. Several pictures from the picker become several angles. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AngleSheet(vm: JobViewModel, replace: Boolean, onDismiss: () -> Unit, onPhotos: (String, List<PhotoRef>) -> Unit) {
    val scope = rememberCoroutineScope()
    val presets = listOf(R.string.angle_from_stage, R.string.angle_facing_entrance, R.string.angle_from_door, R.string.angle_from_window, R.string.angle_other).map { stringResource(it) }
    var label by rememberSaveable { mutableStateOf(presets[0]) }
    var busy by remember { mutableStateOf(false) }
    val dimens = LocalDimens.current
    val source = rememberPhotoSource(maxMany = if (replace) 1 else 8, onMessage = { m -> vm.say(dev.tmp.handback.ui.UiMessage { m }) }) { uris, cleanup ->
        busy = true
        scope.launch {
            val refs = vm.importPhotos(uris)
            cleanup()
            busy = false
            if (refs.isNotEmpty()) onPhotos(label.ifBlank { presets[0] }, refs)
        }
    }
    ModalBottomSheet(onDismissRequest = { if (!busy) onDismiss() }) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text(stringResource(if (replace) R.string.replace_photo else R.string.add_angle), style = MaterialTheme.typography.titleLarge)
            if (replace) Text(stringResource(R.string.replace_photo_explain), style = MaterialTheme.typography.bodyMedium)
            else {
                Gap(8)
                Text(stringResource(R.string.angle_question), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { p -> FilterChip(selected = label == p, onClick = { label = p }, label = { Text(p) }) }
                }
                OutlinedTextField(label, { label = it.take(60) }, label = { Text(stringResource(R.string.angle_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            Gap()
            if (busy) Row(verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(); RowGap(); Text(stringResource(R.string.importing)) }
            else {
                if (source.canTake) {
                    Button(onClick = source.take, modifier = Modifier.fillMaxWidth().heightIn(min = dimens.bigButton),
                        colors = ButtonDefaults.buttonColors(containerColor = Brand.Marker, contentColor = Brand.Ink)) {
                        Icon(HIcons.Camera, null); RowGap(8); Text(stringResource(R.string.photo_take))
                    }
                    Gap(8)
                }
                OutlinedButton(onClick = source.pickMany, modifier = Modifier.fillMaxWidth().heightIn(min = dimens.touch)) {
                    Icon(HIcons.Image, null); RowGap(8); Text(stringResource(if (replace) R.string.photo_pick else R.string.photo_pick_many))
                }
            }
        }
    }
}
