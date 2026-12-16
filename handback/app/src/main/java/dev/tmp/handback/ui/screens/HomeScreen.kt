@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package dev.tmp.handback.ui.screens

import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.platform.LocalDensity
import dev.tmp.handback.ui.components.splitCount
import androidx.compose.ui.platform.LocalConfiguration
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
import dev.tmp.handback.data.JobRow
import dev.tmp.handback.domain.archive.ArchiveError
import dev.tmp.handback.domain.archive.Snapshot
import dev.tmp.handback.domain.archive.SnapshotOptions
import dev.tmp.handback.domain.engine.RandomIds
import dev.tmp.handback.domain.engine.SystemClock
import dev.tmp.handback.domain.model.JobKind
import dev.tmp.handback.domain.query.JobStatus
import dev.tmp.handback.data.ArchiveImporter
import dev.tmp.handback.data.Chain
import dev.tmp.handback.data.PhotoStore
import dev.tmp.handback.export.AndroidHandoffStrings
import dev.tmp.handback.ui.AppViewModel
import dev.tmp.handback.ui.LocalGraph
import dev.tmp.handback.ui.Navigator
import dev.tmp.handback.ui.Route
import dev.tmp.handback.ui.UiMessage
import dev.tmp.handback.ui.components.Gap
import dev.tmp.handback.ui.components.HIcons
import dev.tmp.handback.ui.components.Illustration
import dev.tmp.handback.ui.components.RowGap
import dev.tmp.handback.ui.components.SectionTitle
import dev.tmp.handback.ui.components.rememberPhotoSource
import dev.tmp.handback.ui.importFailureText
import dev.tmp.handback.ui.msg
import dev.tmp.handback.ui.theme.Brand
import dev.tmp.handback.ui.theme.LocalDimens
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun HomeScreen(app: AppViewModel, nav: Navigator) {
    val jobs by app.jobs.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    CollectMessages(app.messages, snackbar)
    val openArchive = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            when (val r = app.stageArchive(uri)) {
                is ArchiveImporter.StageResult.Ok -> nav.go(Route.ImportFile(r.staged.id))
                is ArchiveImporter.StageResult.Failed -> app.say(UiMessage { c -> c.getString(archiveErrorText(r.error)) })
            }
        }
    }
    val active = jobs.filter { it.kind == JobKind.JOB }
    val actionsPinned = LocalDensity.current.fontScale < 1.5f && LocalConfiguration.current.screenHeightDp >= 560
    val actionsBlock: @Composable (Modifier) -> Unit = { m ->
        Column(m.padding(horizontal = 16.dp, vertical = 12.dp).widthIn(max = 720.dp).fillMaxWidth()) {
            BigAction(stringResource(R.string.home_remember), stringResource(R.string.home_remember_sub), primary = true) { nav.go(Route.NewJob()) }
            Gap(10)
            BigAction(stringResource(R.string.home_put_back), stringResource(R.string.home_put_back_sub), primary = false) {
                val open = active.filter { it.status != JobStatus.CLOSED_ALL_RETURNED && it.status != JobStatus.CLOSED_WITH_EXCEPTIONS }
                if (open.size == 1) nav.go(Route.Job(open[0].id, Route.TAB_RESTORE)) else nav.go(Route.PickJob)
            }
        }
    }
    val templates = jobs.filter { it.kind == JobKind.TEMPLATE }
    AppScaffold(
        title = stringResource(R.string.app_name), nav = null, snackbar = snackbar,
        actions = {
            IconButton(onClick = { nav.go(Route.Help) }) { Icon(HIcons.Help, stringResource(R.string.home_help)) }
            IconButton(onClick = { nav.go(Route.Settings) }) { Icon(HIcons.Settings, stringResource(R.string.home_settings)) }
        },
        // With large text or little height the two big actions would fill the screen as a fixed bar; they then
        // scroll with the list instead (found at 200 % font by the accessibility captures).
        bottomBar = { if (actionsPinned) Surface(color = MaterialTheme.colorScheme.background) { actionsBlock(Modifier.navigationBarsPadding()) } },
    ) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
            if (!actionsPinned) item { actionsBlock(Modifier) }
            item { SectionTitle(stringResource(R.string.home_jobs)) }
            if (active.isEmpty()) item {
                Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Illustration(0)
                    Gap()
                    Text(stringResource(R.string.home_empty), style = MaterialTheme.typography.bodyLarge)
                    TextButton(onClick = { app.restoreExample() }) { Text(stringResource(R.string.settings_example)) }
                }
            }
            items(active, key = { it.id }) { JobCard(it) { nav.go(Route.Job(it.id, if (it.left > 0 && it.status != JobStatus.EMPTY) Route.TAB_RESTORE else Route.TAB_MARK)) } }
            if (templates.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.home_templates)) }
                items(templates, key = { it.id }) { JobCard(it) { nav.go(Route.NewJob(templateId = it.id)) } }
            }
            item {
                Gap()
                OutlinedButton(onClick = { openArchive.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }) {
                    Icon(HIcons.File, null); RowGap(8); Text(stringResource(R.string.home_import))
                }
                Gap(24)
            }
        }
    }
}

fun archiveErrorText(e: ArchiveError): Int = when (e) {
    ArchiveError.UNSUPPORTED_VERSION -> R.string.import_failed_version
    ArchiveError.TOO_LARGE, ArchiveError.TOO_MANY_ENTRIES -> R.string.import_failed_large
    ArchiveError.BAD_PATH, ArchiveError.DUPLICATE_NAME, ArchiveError.UNEXPECTED_ENTRY, ArchiveError.BAD_SIGNATURE -> R.string.import_failed_unsafe
    ArchiveError.OUT_OF_SPACE -> R.string.export_no_space
    else -> R.string.import_failed_corrupt
}

@Composable
private fun BigAction(title: String, sub: String, primary: Boolean, onClick: () -> Unit) {
    val dimens = LocalDimens.current
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = dimens.bigButton + 8.dp),
        shape = RoundedCornerShape(18.dp),
        colors = when {
            primary -> ButtonDefaults.buttonColors(containerColor = Brand.Marker, contentColor = Brand.Ink)
            MaterialTheme.colorScheme.primary == Brand.Marker -> ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest, contentColor = MaterialTheme.colorScheme.onSurface)
            else -> ButtonDefaults.buttonColors(containerColor = Brand.Ink, contentColor = androidx.compose.ui.graphics.Color.White)
        },
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(sub, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun JobThumb(photoId: String?, modifier: Modifier = Modifier) {
    val graph = LocalGraph.current
    var img by remember(photoId) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(photoId) { img = photoId?.let { graph.photos.thumb(it)?.asImageBitmap() } }
    Box(modifier.size(72.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
        img?.let { Image(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) } ?: Icon(HIcons.Image, null)
    }
}

@Composable
fun JobCard(job: JobRow, onClick: () -> Unit) {
    val ctx = LocalContext.current
    Surface(
        onClick = onClick, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
    ) {
        val stacked = LocalDensity.current.fontScale >= 1.5f   // at large text the count column would squeeze the title
        val count: @Composable () -> Unit = {
            if (job.kind == JobKind.JOB && job.status != JobStatus.EMPTY) {
                Column(horizontalAlignment = if (stacked) Alignment.Start else Alignment.End) {
                    val (number, rest) = splitCount(pluralStringResource(R.plurals.left_count, job.left, job.left), job.left,
                        LocalConfiguration.current.locales[0])
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(number, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        if (stacked) { RowGap(6); Text(rest, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 4.dp)) }
                    }
                    if (!stacked) Text(rest, style = MaterialTheme.typography.bodySmall)
                    if (job.blocked > 0) Text(pluralStringResource(R.plurals.missing_count, job.blocked, job.blocked), color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Row(Modifier.padding(12.dp), verticalAlignment = if (stacked) Alignment.Top else Alignment.CenterVertically) {
            JobThumb(job.coverPhotoId)
            RowGap(14)
            Column(Modifier.weight(1f)) {
                Text(job.title, style = MaterialTheme.typography.titleMedium, maxLines = if (stacked) 4 else 2, overflow = TextOverflow.Ellipsis)
                Text(stringResource(AndroidHandoffStrings.statusRes(job.status)), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (job.example) Badge(stringResource(R.string.badge_example))
                    if (job.kind == JobKind.TEMPLATE) Badge(stringResource(R.string.badge_template))
                    if (job.importedAt != null) Badge(stringResource(R.string.badge_imported))
                }
                Text(stringResource(R.string.updated_at, DateUtils.getRelativeTimeSpanString(job.updatedAt).toString()),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (stacked) { Gap(6); count() }
            }
            if (!stacked) { RowGap(8); count() }
        }
    }
}

@Composable
fun Badge(text: String) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp)) {
        Text(text, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
    }
}

@Composable
fun PickJobScreen(app: AppViewModel, nav: Navigator) {
    val jobs by app.jobs.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val open = jobs.filter { it.kind == JobKind.JOB }
    AppScaffold(stringResource(R.string.home_pick_job), nav, snackbar) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
            if (open.isEmpty()) item { Text(stringResource(R.string.home_empty), style = MaterialTheme.typography.bodyLarge) }
            items(open, key = { it.id }) { JobCard(it) { nav.replace(Route.Job(it.id, Route.TAB_RESTORE)) } }
        }
    }
}

@Composable
fun NewJobScreen(app: AppViewModel, nav: Navigator, route: Route.NewJob) {
    val graph = LocalGraph.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    CollectMessages(app.messages, snackbar)
    val today = remember { DateUtils.formatDateTime(ctx, System.currentTimeMillis(), DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH) }
    val defaultTitle = stringResource(R.string.new_job_default, today)
    val roomDefault = stringResource(R.string.room_default)
    val template = route.templateId?.let { id -> app.jobs.collectAsStateWithLifecycle().value.firstOrNull { it.id == id } }
    val templateTitle = template?.let { stringResource(R.string.template_new_job, it.title) }
    var title by rememberSaveable { mutableStateOf(templateTitle ?: defaultTitle) }
    var room by rememberSaveable { mutableStateOf(roomDefault) }
    val presets = listOf(R.string.angle_from_stage, R.string.angle_facing_entrance, R.string.angle_from_door, R.string.angle_from_window).map { stringResource(it) }
    var angle by rememberSaveable { mutableStateOf(presets[0]) }
    var busy by rememberSaveable { mutableStateOf(false) }

    fun create(photo: dev.tmp.handback.domain.model.PhotoRef?) = scope.launch {
        val r = graph.repo.createJob(title.ifBlank { defaultTitle }) { e, s ->
            val c = Chain(s)
            val roomId = UUID.randomUUID().toString()
            c.step(e.addRoom(c.state, room.ifBlank { roomDefault }, roomId))
            if (photo != null) c.step(e.addView(c.state, roomId, null, angle.ifBlank { presets[0] }, photo))
            c.result()
        }
        busy = false
        r.onSuccess { nav.replace(Route.Job(it, Route.TAB_MARK)) }.onFailure { app.say(msg(R.string.error_generic)) }
    }

    val source = rememberPhotoSource(maxMany = 1, onMessage = { snackbar.let { s -> scope.launch { s.showSnackbar(it) } } }) { uris, cleanup ->
        busy = true
        scope.launch {
            when (val r = graph.photos.importUri(uris.first())) {
                is PhotoStore.Imported.Ok -> create(r.ref)
                is PhotoStore.Imported.Failed -> { busy = false; snackbar.showSnackbar(importFailureText(ctx, r.why)) }
            }
            cleanup()
        }
    }

    AppScaffold(stringResource(if (template != null) R.string.template_start else R.string.home_remember), nav, snackbar) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp).widthIn(max = 720.dp)) {
            OutlinedTextField(title, { title = it.take(80) }, label = { Text(stringResource(R.string.new_job_name)) },
                placeholder = { Text(stringResource(R.string.new_job_name_hint)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            if (template != null) {
                Gap(20)
                Text(stringResource(R.string.template_explain), style = MaterialTheme.typography.bodyMedium)
                Gap(20)
                Button(onClick = {
                    busy = true
                    scope.launch {
                        val doc = graph.repo.load(template.id)
                        if (doc != null) {
                            val events = Snapshot.build(doc.state, SnapshotOptions.jobFromTemplate(title.ifBlank { defaultTitle }, template.title, reuseImages = true), RandomIds, SystemClock)
                            val id = graph.repo.createFromEvents(events)
                            nav.replace(Route.Job(id, Route.TAB_MARK))
                        }
                        busy = false
                    }
                }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = LocalDimens.current.bigButton)) { Text(stringResource(R.string.template_start)) }
                return@Column
            }
            Gap()
            OutlinedTextField(room, { room = it.take(60) }, label = { Text(stringResource(R.string.room_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Gap(20)
            Text(stringResource(R.string.angle_question), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Gap(8)
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { p -> FilterChip(selected = angle == p, onClick = { angle = p }, label = { Text(p) }) }
            }
            OutlinedTextField(angle, { angle = it.take(60) }, label = { Text(stringResource(R.string.angle_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Gap(24)
            if (busy) {
                Row(verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(); RowGap(); Text(stringResource(R.string.importing)) }
            } else {
                if (source.canTake) {
                    Button(onClick = source.take, modifier = Modifier.fillMaxWidth().heightIn(min = LocalDimens.current.bigButton),
                        colors = ButtonDefaults.buttonColors(containerColor = Brand.Marker, contentColor = Brand.Ink)) {
                        Icon(HIcons.Camera, null); RowGap(10)
                        Column { Text(stringResource(R.string.photo_take)); Text(stringResource(R.string.photo_take_sub), style = MaterialTheme.typography.bodySmall) }
                    }
                    Gap(10)
                }
                Button(onClick = source.pick, modifier = Modifier.fillMaxWidth().heightIn(min = LocalDimens.current.bigButton)) {
                    Icon(HIcons.Image, null); RowGap(10); Text(stringResource(R.string.photo_pick))
                }
                Gap(10)
                TextButton(onClick = { busy = true; create(null) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.start_without_photo))
                }
            }
        }
    }
}
