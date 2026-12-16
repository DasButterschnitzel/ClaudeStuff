package dev.tmp.handback.ui.screens

import dev.tmp.handback.ui.components.NavLabel
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tmp.handback.R
import dev.tmp.handback.data.JobDoc
import dev.tmp.handback.ui.AppViewModel
import dev.tmp.handback.ui.JobViewModel
import dev.tmp.handback.ui.LocalGraph
import dev.tmp.handback.ui.Navigator
import dev.tmp.handback.ui.Route
import dev.tmp.handback.ui.components.Banner
import dev.tmp.handback.ui.components.ConfirmDialog
import dev.tmp.handback.ui.components.HIcons
import dev.tmp.handback.ui.components.TextDialog
import dev.tmp.handback.ui.jobViewModel
import dev.tmp.handback.ui.msg
import kotlinx.coroutines.launch

/** Loads the job's view model and shows loading, missing and unreadable states honestly. */
@Composable
fun WithJob(nav: Navigator, jobId: String, snackbar: SnackbarHostState, content: @Composable (JobViewModel, JobDoc) -> Unit) {
    val graph = LocalGraph.current
    val vm = jobViewModel(graph, jobId)
    val doc by vm.doc.collectAsStateWithLifecycle()
    val missing by vm.missing.collectAsStateWithLifecycle()
    val unreadable by vm.unreadable.collectAsStateWithLifecycle()
    CollectMessages(vm.messages, snackbar) { vm.undo() }
    when {
        missing -> LaunchedEffect(Unit) { nav.dropJob(jobId) }
        unreadable -> Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center) {
            Banner(stringResource(R.string.error_generic), warn = true)
            TextButton(onClick = { vm.unreadable.value = false; vm.reload() }) { Text(stringResource(R.string.action_retry)) }
        }
        doc == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        else -> content(vm, doc!!)
    }
}

@Composable
fun JobScreen(app: AppViewModel, nav: Navigator, route: Route.Job) {
    val snackbar = remember { SnackbarHostState() }
    var tab by rememberSaveable(route.jobId) { mutableIntStateOf(route.tab) }
    val graph = LocalGraph.current
    val vm = jobViewModel(graph, route.jobId)
    val docNow by vm.doc.collectAsStateWithLifecycle()
    var menu by remember { mutableStateOf(false) }
    var rename by rememberSaveable { mutableStateOf(false) }
    var delete by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val wide = isWide()
    val tabs = listOf(
        Triple(Route.TAB_MARK, R.string.tab_mark, HIcons.Point),
        Triple(Route.TAB_RESTORE, R.string.tab_restore, HIcons.Check),
        Triple(Route.TAB_COMPARE, R.string.tab_compare, HIcons.Eye),
        Triple(Route.TAB_HANDOVER, R.string.tab_handover, HIcons.Share),
    )
    AppScaffold(
        title = docNow?.state?.title ?: "",
        nav = nav, snackbar = snackbar,
        actions = {
            val canUndo = docNow?.let { vm.graph.repo.engine.undoTarget(it.state, it.history) != null } == true
            IconButton(onClick = { vm.undo() }, enabled = canUndo) { Icon(HIcons.Undo, stringResource(R.string.action_undo)) }
            IconButton(onClick = { nav.go(Route.Overview(route.jobId)) }) { Icon(HIcons.Cube, stringResource(R.string.job_menu_overview)) }
            Box {
                IconButton(onClick = { menu = true }) { Icon(HIcons.More, stringResource(R.string.action_more)) }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.job_menu_before_start)) }, onClick = { menu = false; nav.go(Route.Check(route.jobId)) })
                    DropdownMenuItem(text = { Text(stringResource(R.string.job_menu_close)) }, onClick = { menu = false; nav.go(Route.Close(route.jobId)) })
                    DropdownMenuItem(text = { Text(stringResource(R.string.job_menu_rename)) }, onClick = { menu = false; rename = true })
                    DropdownMenuItem(text = { Text(stringResource(R.string.job_menu_delete)) }, onClick = { menu = false; delete = true })
                }
            }
        },
        bottomBar = {
            if (!wide) NavigationBar {
                tabs.forEach { (t, label, icon) ->
                    NavigationBarItem(selected = tab == t, onClick = { tab = t }, icon = { Icon(icon, null) }, label = { NavLabel(stringResource(label)) })
                }
            }
        },
    ) { pad ->
        Row(Modifier.fillMaxSize().padding(pad)) {
            if (wide) NavigationRail {
                tabs.forEach { (t, label, icon) ->
                    NavigationRailItem(selected = tab == t, onClick = { tab = t }, icon = { Icon(icon, null) }, label = { Text(stringResource(label)) })
                }
            }
            Box(Modifier.weight(1f).fillMaxSize()) {
                WithJob(nav, route.jobId, snackbar) { jvm, doc ->
                    Column(Modifier.fillMaxSize()) {
                        if (doc.state.isClosed) ClosedBanner(jvm)
                        Box(Modifier.weight(1f)) {
                            when (tab) {
                                Route.TAB_MARK -> MarkTab(jvm, doc, nav)
                                Route.TAB_RESTORE -> RestoreTab(jvm, doc, nav)
                                Route.TAB_COMPARE -> CompareTab(jvm, doc)
                                else -> HandoverTab(jvm, doc, nav)
                            }
                        }
                    }
                }
            }
        }
    }
    if (rename) docNow?.let { d ->
        TextDialog(stringResource(R.string.rename_job), stringResource(R.string.new_job_name), initial = d.state.title,
            onConfirm = { t -> vm.run { e, doc -> e.renameJob(doc.state, t) } }, onDismiss = { rename = false })
    }
    if (delete) docNow?.let { d ->
        ConfirmDialog(stringResource(R.string.delete_job), stringResource(R.string.delete_job_explain), stringResource(R.string.action_delete),
            destructive = true, onDismiss = { delete = false }, onConfirm = {
                scope.launch { app.deleteJob(route.jobId); nav.dropJob(route.jobId); app.say(msg(R.string.deleted)) }
            })
    }
}

@Composable
private fun ClosedBanner(vm: JobViewModel) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.job_closed_banner), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            // Long labels ("Повторно отваряне на проекта") wrap instead of squeezing the banner text to a column.
            TextButton(onClick = { vm.run { e, d -> e.reopen(d.state) } }, modifier = Modifier.widthIn(max = 168.dp)) {
                Text(stringResource(R.string.reopen), textAlign = TextAlign.Center)
            }
        }
    }
}

data class TabSpec(val id: Int, val label: Int, val icon: ImageVector)
