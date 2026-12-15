package dev.tmp.handback.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.tmp.handback.R
import dev.tmp.handback.domain.archive.ArchiveKind
import dev.tmp.handback.domain.archive.Snapshot
import dev.tmp.handback.domain.archive.SnapshotOptions
import dev.tmp.handback.domain.engine.RandomIds
import dev.tmp.handback.domain.engine.SystemClock
import dev.tmp.handback.domain.model.Closure
import dev.tmp.handback.domain.model.PrivacyEdit
import dev.tmp.handback.domain.query.JobStatus
import dev.tmp.handback.domain.query.Queries
import dev.tmp.handback.export.AndroidHandoffStrings
import dev.tmp.handback.ui.AppViewModel
import dev.tmp.handback.ui.LocalGraph
import dev.tmp.handback.ui.Navigator
import dev.tmp.handback.ui.Route
import dev.tmp.handback.ui.components.Banner
import dev.tmp.handback.ui.components.CheckRow
import dev.tmp.handback.ui.components.ConfirmDialog
import dev.tmp.handback.ui.components.Gap
import dev.tmp.handback.ui.components.HIcons
import dev.tmp.handback.ui.components.Panel
import dev.tmp.handback.ui.components.PhotoCanvas
import dev.tmp.handback.ui.components.RowGap
import dev.tmp.handback.ui.components.SectionTitle
import dev.tmp.handback.ui.components.rememberZoom
import dev.tmp.handback.ui.msg
import dev.tmp.handback.ui.theme.Brand
import dev.tmp.handback.ui.theme.LocalDimens
import kotlinx.coroutines.launch

/** Opaque black-outs and crop for one photo. The editor shows exactly the pixels a shared job file contains. */
@Composable
fun PrivacyEditScreen(nav: Navigator, route: Route.Privacy) {
    val snackbar = remember { SnackbarHostState() }
    val graph = LocalGraph.current
    AppScaffold(stringResource(R.string.privacy_title), nav, snackbar) { pad ->
        WithJob(nav, route.jobId, snackbar) { vm, doc ->
            val s = doc.state
            val ref = remember(route.photoId) { graph.photos.ref(route.photoId) }
            val edit = s.privacy[route.photoId] ?: PrivacyEdit()
            var crop by rememberSaveable { mutableStateOf(false) }
            var preview by remember { mutableStateOf<ImageBitmap?>(null) }
            var shared by remember { mutableStateOf<ImageBitmap?>(null) }
            var showPreview by rememberSaveable { mutableStateOf(false) }
            LaunchedEffect(edit) { preview = graph.exporter.preview(s, route.photoId, fullFrame = true)?.asImageBitmap() }
            val zoom = rememberZoom(route.photoId)
            Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp).widthIn(max = 900.dp)) {
                Text(stringResource(R.string.privacy_explain), style = MaterialTheme.typography.bodyMedium)
                Gap(8)
                if (ref == null) { Banner(stringResource(R.string.photo_unavailable), warn = true); return@Column }
                PhotoCanvas(ref, emptyList(), zoom, stringResource(R.string.privacy_title),
                    Modifier.fillMaxWidth().aspectRatio((ref.width.toFloat() / ref.height).coerceIn(0.5f, 2f)),
                    areaMode = true, imageOverride = preview,
                    onArea = { r ->
                        val next = if (crop) edit.copy(crop = r) else edit.copy(masks = edit.masks + r)
                        vm.run(msg(R.string.action_done, undo = true)) { e, d -> e.setPrivacy(d.state, route.photoId, next) }
                    })
                Gap(8)
                Text(stringResource(R.string.privacy_drag_hint), style = MaterialTheme.typography.bodySmall)
                Gap(8)
                SingleChoiceSegmentedButtonRow {
                    SegmentedButton(!crop, { crop = false }, SegmentedButtonDefaults.itemShape(0, 2), icon = { Icon(HIcons.Mask, null) }) { Text(stringResource(R.string.privacy_mask)) }
                    SegmentedButton(crop, { crop = true }, SegmentedButtonDefaults.itemShape(1, 2), icon = { Icon(HIcons.Crop, null) }) { Text(stringResource(R.string.privacy_crop)) }
                }
                Gap(8)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { vm.run(msg(R.string.action_done, undo = true)) { e, d -> e.setPrivacy(d.state, route.photoId, PrivacyEdit()) } },
                        enabled = edit.masks.isNotEmpty() || edit.crop != null) { Text(stringResource(R.string.privacy_clear)) }
                    Button(onClick = {
                        showPreview = true
                        shared = null
                    }) { Icon(HIcons.Eye, null); RowGap(6); Text(stringResource(R.string.privacy_preview)) }
                }
            }
            if (showPreview) {
                LaunchedEffect(Unit) { shared = graph.exporter.preview(s, route.photoId, fullFrame = false)?.asImageBitmap() }
                AlertDialog(
                    onDismissRequest = { showPreview = false },
                    title = { Text(stringResource(R.string.privacy_preview_title)) },
                    text = {
                        shared?.let { Image(it, stringResource(R.string.privacy_preview), contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth()) }
                            ?: CircularProgressIndicator()
                    },
                    confirmButton = { TextButton(onClick = { showPreview = false }) { Text(stringResource(R.string.action_close)) } },
                )
            }
        }
    }
}

@Composable
fun CloseScreen(app: AppViewModel, nav: Navigator, route: Route.Close) {
    val snackbar = remember { SnackbarHostState() }
    val graph = LocalGraph.current
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    AppScaffold(stringResource(R.string.close_title), nav, snackbar) { pad ->
        WithJob(nav, route.jobId, snackbar) { vm, doc ->
            val s = doc.state
            val sum = Queries.summary(s)
            val dimens = LocalDimens.current
            var ack by rememberSaveable { mutableStateOf(false) }
            var template by rememberSaveable { mutableStateOf(false) }
            var delete by rememberSaveable { mutableStateOf(false) }
            Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp).widthIn(max = 840.dp)) {
                Text(stringResource(AndroidHandoffStrings.statusRes(sum.status)), style = MaterialTheme.typography.headlineSmall)
                SectionTitle(stringResource(R.string.close_review))
                Panel {
                    Column {
                        Text(stringResource(R.string.doc_totals, sum.unitsReturned, sum.unitsRequired, sum.unitsBlocked, sum.unitsPending), style = MaterialTheme.typography.bodyLarge)
                        if (sum.tasksTotal > 0) Text(stringResource(R.string.doc_tasks, sum.tasksDone, sum.tasksTotal, sum.tasksBlocked), style = MaterialTheme.typography.bodyLarge)
                        Gap(6)
                        Queries.roomSummaries(s).forEach { r ->
                            val name = r.roomId?.let { s.rooms[it]?.name } ?: stringResource(R.string.unplaced)
                            Text("$name: " + stringResource(R.string.counts_back, r.done, r.total) +
                                (if (r.blocked > 0) " · " + pluralStringResource(R.plurals.missing_count, r.blocked, r.blocked) else "") +
                                (if (r.left > 0) " · " + pluralStringResource(R.plurals.left_count, r.left, r.left) else ""), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                Gap()
                when {
                    s.closure != Closure.OPEN -> {
                        Banner(stringResource(if (s.closure == Closure.CLOSED_ALL_RETURNED) R.string.closed_all else R.string.closed_exceptions))
                        Gap(8)
                        OutlinedButton(onClick = { vm.run(msg(R.string.reopen, undo = true)) { e, d -> e.reopen(d.state) } }, modifier = Modifier.fillMaxWidth().heightIn(min = dimens.touch)) {
                            Text(stringResource(R.string.reopen))
                        }
                    }
                    sum.status == JobStatus.EMPTY -> Banner(stringResource(R.string.close_empty))
                    sum.status == JobStatus.STILL_OPEN -> {
                        Banner(pluralStringResource(R.plurals.close_still_open, sum.left, sum.left))
                        Gap(8)
                        FilledTonalButton(onClick = { nav.go(Route.Job(s.jobId, Route.TAB_RESTORE)) }) { Text(stringResource(R.string.tab_restore)) }
                    }
                    sum.status == JobStatus.READY_ALL_RETURNED -> Button(
                        onClick = { vm.run(msg(R.string.closed_all, undo = true)) { e, d -> e.closeAllReturned(d.state) } },
                        modifier = Modifier.fillMaxWidth().heightIn(min = dimens.bigButton),
                        colors = ButtonDefaults.buttonColors(containerColor = Brand.Marker, contentColor = Brand.Ink),
                    ) { Text(stringResource(R.string.close_all_returned), style = MaterialTheme.typography.titleMedium) }
                    sum.status == JobStatus.READY_WITH_EXCEPTIONS -> {
                        val blocked = s.liveItems.filter { it.counts.blocked > 0 }
                        Text(stringResource(R.string.close_blocked_list), style = MaterialTheme.typography.titleMedium)
                        blocked.forEach { b ->
                            Text("#${b.number} ${b.label}: " + pluralStringResource(R.plurals.missing_count, b.counts.blocked, b.counts.blocked) +
                                b.blockReasons.filter { it.isNotBlank() }.joinToString("; ").let { if (it.isEmpty()) "" else " · $it" }, style = MaterialTheme.typography.bodyLarge)
                        }
                        CheckRow(stringResource(R.string.close_ack), ack, { ack = it })
                        Button(
                            onClick = { vm.run(msg(R.string.closed_exceptions, undo = true)) { e, d -> e.closeWithExceptions(d.state, blocked.map { it.id }) } },
                            enabled = ack, modifier = Modifier.fillMaxWidth().heightIn(min = dimens.bigButton),
                        ) { Text(stringResource(R.string.close_with_exceptions), style = MaterialTheme.typography.titleMedium) }
                    }
                }
                Gap()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { nav.go(Route.Job(s.jobId, Route.TAB_COMPARE)) }) { Text(stringResource(R.string.close_final_compare)) }
                    OutlinedButton(onClick = { nav.go(Route.Job(s.jobId, Route.TAB_HANDOVER)) }) { Text(stringResource(R.string.close_preview)) }
                }
                SectionTitle(stringResource(R.string.template_save))
                Text(stringResource(R.string.template_explain), style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = { template = true }, enabled = sum.status != JobStatus.EMPTY) { Text(stringResource(R.string.template_save)) }
                SectionTitle(stringResource(R.string.delete_job))
                Text(stringResource(R.string.delete_job_explain), style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = { delete = true }) { Text(stringResource(R.string.delete_job), color = MaterialTheme.colorScheme.error) }
                Gap(24)
            }
            if (template) {
                var name by rememberSaveable { mutableStateOf(s.liveRooms.firstOrNull()?.name ?: s.title) }
                var reuse by rememberSaveable { mutableStateOf(true) }
                AlertDialog(
                    onDismissRequest = { template = false },
                    title = { Text(stringResource(R.string.template_save)) },
                    text = {
                        Column {
                            OutlinedTextField(name, { name = it.take(80) }, label = { Text(stringResource(R.string.template_name)) }, singleLine = true)
                            CheckRow(stringResource(R.string.template_reuse_images), reuse, { reuse = it })
                            Text(stringResource(R.string.template_explain), style = MaterialTheme.typography.bodySmall)
                        }
                    },
                    confirmButton = {
                        TextButton(enabled = name.isNotBlank(), onClick = {
                            template = false
                            scope.launch {
                                val events = Snapshot.build(s, SnapshotOptions.template(name.trim(), reuse), RandomIds, SystemClock)
                                graph.repo.createFromEvents(events)
                                vm.say(msg(R.string.template_saved))
                            }
                        }) { Text(stringResource(R.string.action_save)) }
                    },
                    dismissButton = { TextButton(onClick = { template = false }) { Text(stringResource(R.string.action_cancel)) } },
                )
            }
            if (delete) ConfirmDialog(stringResource(R.string.delete_job), stringResource(R.string.delete_job_explain), stringResource(R.string.action_delete),
                destructive = true, onDismiss = { delete = false }, onConfirm = {
                    scope.launch { app.deleteJob(route.jobId); nav.dropJob(route.jobId); app.say(msg(R.string.deleted)) }
                })
        }
    }
}

@Composable
fun CheckScreen(nav: Navigator, route: Route.Check) {
    val snackbar = remember { SnackbarHostState() }
    val ctx = LocalContext.current
    AppScaffold(stringResource(R.string.check_title), nav, snackbar) { pad ->
        WithJob(nav, route.jobId, snackbar) { _, doc ->
            val s = doc.state
            val issues = Queries.beforeWeStart(s)
            Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp).widthIn(max = 840.dp)) {
                if (issues.isEmpty()) Banner(stringResource(R.string.check_ok))
                issues.forEach { i ->
                    val item = when (i) {
                        is Queries.Issue.ItemWithoutPlace -> s.items[i.itemId]
                        is Queries.Issue.AnchorNeedsRemap -> s.items[i.itemId]
                        is Queries.Issue.PossibleDuplicate -> s.items[i.itemId]
                        else -> null
                    }
                    val text = when (i) {
                        Queries.Issue.NoRooms -> stringResource(R.string.issue_no_rooms)
                        Queries.Issue.NoItems -> stringResource(R.string.issue_no_items)
                        is Queries.Issue.RoomWithoutPhoto -> stringResource(R.string.issue_room_no_photo, s.rooms[i.roomId]?.name ?: "")
                        is Queries.Issue.ViewWithoutLabel -> stringResource(R.string.issue_view_no_label)
                        is Queries.Issue.ItemWithoutPlace -> stringResource(R.string.issue_item_no_place, item?.number ?: 0, item?.label ?: "")
                        is Queries.Issue.AnchorNeedsRemap -> stringResource(R.string.issue_remap, item?.number ?: 0, item?.label ?: "")
                        is Queries.Issue.PossibleDuplicate -> stringResource(R.string.issue_duplicate, item?.number ?: 0, s.items[i.otherId]?.number ?: 0)
                    }
                    Panel(Modifier.padding(vertical = 4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            if (item != null) TextButton(onClick = { nav.go(Route.Item(s.jobId, item.id)) }) { Text(stringResource(R.string.action_edit)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ImportScreen(app: AppViewModel, nav: Navigator, route: Route.ImportFile) {
    val snackbar = remember { SnackbarHostState() }
    val graph = LocalGraph.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val staged = graph.importer.get(route.stagingId)
    var busy by remember { mutableStateOf(false) }
    AppScaffold(stringResource(R.string.import_title), nav, snackbar) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp).widthIn(max = 720.dp)) {
            if (staged == null) {
                // Staging lives in memory; after a restart the file must be chosen again.
                Banner(stringResource(R.string.import_failed_corrupt), warn = true)
                TextButton(onClick = { nav.back() }) { Text(stringResource(R.string.action_back)) }
                return@Column
            }
            val m = staged.archive.manifest
            val sum = Queries.summary(staged.archive.state)
            Text(m.title, style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(if (m.kind == ArchiveKind.SHAREABLE) R.string.import_kind_share else R.string.import_kind_backup), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.import_created, absoluteTime(ctx, m.createdAt)), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.import_version, m.appVersion, m.schemaVersion), style = MaterialTheme.typography.bodyMedium)
            Gap(8)
            Text(stringResource(R.string.doc_totals, sum.unitsReturned, sum.unitsRequired, sum.unitsBlocked, sum.unitsPending), style = MaterialTheme.typography.bodyLarge)
            Gap()
            Banner(stringResource(R.string.snapshot_warning))
            Gap()
            if (busy) CircularProgressIndicator() else {
                Button(onClick = {
                    busy = true
                    scope.launch {
                        val id = app.commitArchive(route.stagingId)
                        busy = false
                        if (id != null) { nav.replace(Route.Job(id, Route.TAB_RESTORE)); app.say(msg(R.string.import_done)) }
                        else app.say(msg(R.string.import_failed_corrupt))
                    }
                }, modifier = Modifier.fillMaxWidth().heightIn(min = LocalDimens.current.bigButton)) { Text(stringResource(R.string.import_as_new)) }
                TextButton(onClick = { graph.importer.discard(route.stagingId); nav.back() }) { Text(stringResource(R.string.action_cancel)) }
            }
        }
    }
}
