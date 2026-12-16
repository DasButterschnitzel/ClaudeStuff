package dev.tmp.handback.ui.screens

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import dev.tmp.handback.R
import dev.tmp.handback.data.JobDoc
import dev.tmp.handback.domain.archive.ArchiveKind
import dev.tmp.handback.domain.export.HandoffBuilder
import dev.tmp.handback.domain.model.JobState
import dev.tmp.handback.export.AndroidHandoffStrings
import dev.tmp.handback.export.ExportResult
import dev.tmp.handback.ui.JobViewModel
import dev.tmp.handback.ui.LocalGraph
import dev.tmp.handback.ui.Navigator
import dev.tmp.handback.ui.Route
import dev.tmp.handback.ui.UiMessage
import dev.tmp.handback.ui.components.Banner
import dev.tmp.handback.ui.components.Gap
import dev.tmp.handback.ui.components.HIcons
import dev.tmp.handback.ui.components.Panel
import dev.tmp.handback.ui.components.RowGap
import dev.tmp.handback.ui.components.SectionTitle
import dev.tmp.handback.ui.msg
import kotlinx.coroutines.launch
import java.io.File

fun shareFile(ctx: Context, file: File, mime: String) {
    val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", file)
    val send = Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    try { ctx.startActivity(Intent.createChooser(send, null)) } catch (e: ActivityNotFoundException) {}
}

fun shareText(ctx: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    try { ctx.startActivity(Intent.createChooser(send, null)) } catch (e: ActivityNotFoundException) {}
}

/** Every photo an export could include: reference revisions, after photos and detail photos. */
fun exportablePhotos(s: JobState): List<Pair<String, String>> = buildList {
    s.liveRooms.forEach { r -> s.viewsOf(r.id).forEach { v -> add(v.current.photo.photoId to v.label) } }
    s.afterPhotos.values.filter { !it.removed }.forEach { a -> add(a.photo.photoId to (s.views[a.viewId]?.label ?: "")) }
    s.liveItems.forEach { i -> i.detailPhotoId?.let { add(it to i.label) } }
}.distinctBy { it.first }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HandoverTab(vm: JobViewModel, doc: JobDoc, nav: Navigator) {
    val s = doc.state
    val ctx = LocalContext.current
    val graph = LocalGraph.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf<String?>(null) }
    var withPhotos by rememberSaveable { mutableStateOf(true) }
    var pendingSave by rememberSaveable { mutableStateOf<String?>(null) }
    val handoff = HandoffBuilder.build(s)
    val text = remember(doc) { graph.exporter.text(s) }

    val saveAs = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        val f = pendingSave?.let(::File); pendingSave = null
        if (uri != null && f != null && f.isFile) scope.launch {
            val ok = runCatching { ctx.contentResolver.openOutputStream(uri)?.use { o -> f.inputStream().use { it.copyTo(o) } } != null }.getOrDefault(false)
            vm.say(msg(if (ok) R.string.export_saved else R.string.export_failed))
        }
    }

    fun run(key: String, block: suspend () -> ExportResult, then: (File) -> Unit) {
        busy = key
        scope.launch {
            when (val r = block()) {
                is ExportResult.Ok -> then(r.file)
                is ExportResult.Failed -> vm.say(msg(if (r.noSpace) R.string.export_no_space else R.string.export_failed))
            }
            busy = null
        }
    }

    @Composable
    fun Actions(key: String, mime: String, make: suspend () -> ExportResult) {
        if (busy == key) Row(verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(28.dp)); RowGap(); Text(stringResource(R.string.export_saving)) }
        else FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { run(key, make) { f -> shareFile(ctx, f, mime) } }, enabled = busy == null, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(HIcons.Share, null); RowGap(6); Text(stringResource(R.string.action_share))
            }
            OutlinedButton(onClick = { run(key, make) { f -> pendingSave = f.path; saveAs.launch(f.name) } }, enabled = busy == null, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(HIcons.File, null); RowGap(6); Text(stringResource(R.string.save_to_files))
            }
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).widthIn(max = 840.dp)) {
        Text(stringResource(AndroidHandoffStrings.statusRes(handoff.summary.status)), style = MaterialTheme.typography.headlineSmall)
        if (handoff.draft && handoff.summary.left > 0) Text(pluralStringResource(R.plurals.pdf_draft_note, handoff.summary.left, handoff.summary.left), style = MaterialTheme.typography.bodyMedium)
        Gap()
        Panel {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) { Icon(HIcons.Doc, null); RowGap(8); Text(stringResource(R.string.pdf_checklist), style = MaterialTheme.typography.titleMedium) }
                Text(stringResource(R.string.pdf_checklist_sub), style = MaterialTheme.typography.bodyMedium)
                // The whole row is the switch, so TalkBack reads the label with the state (the bare Switch had no label).
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .toggleable(withPhotos, role = Role.Switch, onValueChange = { withPhotos = it })) {
                    Text(stringResource(R.string.pdf_with_photos), Modifier.weight(1f)); Switch(withPhotos, onCheckedChange = null)
                }
                Actions("pdf", "application/pdf") { graph.exporter.pdf(s, withPhotos) }
            }
        }
        Gap()
        Panel {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) { Icon(HIcons.Text, null); RowGap(8); Text(stringResource(R.string.text_summary), style = MaterialTheme.typography.titleMedium) }
                Text(stringResource(R.string.text_summary_sub), style = MaterialTheme.typography.bodyMedium)
                Gap(8)
                Box(Modifier.fillMaxWidth().heightIn(max = 220.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                    Text(text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.verticalScroll(rememberScrollState()).padding(10.dp))
                }
                Gap(8)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { shareText(ctx, text) }) { Icon(HIcons.Share, null); RowGap(6); Text(stringResource(R.string.action_share)) }
                    OutlinedButton(onClick = {
                        (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText(s.title, text))
                        vm.say(msg(R.string.copied))
                    }) { Text(stringResource(R.string.action_copy)) }
                }
            }
        }
        Gap()
        Panel {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) { Icon(HIcons.File, null); RowGap(8); Text(stringResource(R.string.archive_share), style = MaterialTheme.typography.titleMedium) }
                Text(stringResource(R.string.archive_share_sub), style = MaterialTheme.typography.bodyMedium)
                Gap(8)
                Actions("share", "application/zip") { graph.exporter.archive(doc, ArchiveKind.SHAREABLE) }
            }
        }
        Gap()
        Panel {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) { Icon(HIcons.Lock, null); RowGap(8); Text(stringResource(R.string.archive_backup), style = MaterialTheme.typography.titleMedium) }
                Text(stringResource(R.string.archive_backup_sub), style = MaterialTheme.typography.bodyMedium)
                Gap(8)
                Actions("backup", "application/zip") { graph.exporter.archive(doc, ArchiveKind.PRIVATE_BACKUP) }
            }
        }
        Gap()
        Banner(stringResource(R.string.snapshot_warning))
        SectionTitle(stringResource(R.string.privacy_title))
        Text(stringResource(R.string.privacy_explain), style = MaterialTheme.typography.bodyMedium)
        Gap(8)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            exportablePhotos(s).forEach { (id, label) ->
                val edited = s.privacy[id]?.let { it.masks.isNotEmpty() || it.crop != null } == true
                Column(Modifier.widthIn(max = 120.dp).clickable { nav.go(Route.Privacy(s.jobId, id)) }) {
                    Thumb(id, Modifier.size(110.dp))
                    Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    if (edited) Text(stringResource(R.string.privacy_mask), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
        Gap()
        FilledTonalButton(onClick = { nav.go(Route.Close(s.jobId)) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(stringResource(R.string.job_menu_close)) }
        Gap(24)
    }
}

@Composable
fun Thumb(photoId: String, modifier: Modifier = Modifier) {
    val graph = LocalGraph.current
    var img by remember(photoId) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(photoId) { img = graph.photos.thumb(photoId)?.asImageBitmap() }
    Box(modifier.clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
        img?.let { Image(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) } ?: Icon(HIcons.Image, null)
    }
}
