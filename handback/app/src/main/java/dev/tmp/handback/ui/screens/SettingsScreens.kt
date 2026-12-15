package dev.tmp.handback.ui.screens

import android.text.format.Formatter
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tmp.handback.R
import dev.tmp.handback.data.MotionMode
import dev.tmp.handback.data.OverviewMode
import dev.tmp.handback.data.ThemeMode
import dev.tmp.handback.ui.AppLocales
import dev.tmp.handback.ui.AppViewModel
import dev.tmp.handback.ui.LocalGraph
import dev.tmp.handback.ui.Navigator
import dev.tmp.handback.ui.Route
import dev.tmp.handback.ui.components.ConfirmDialog
import dev.tmp.handback.ui.components.Gap
import dev.tmp.handback.ui.components.Illustration
import dev.tmp.handback.ui.components.SectionTitle
import dev.tmp.handback.ui.msg
import dev.tmp.handback.ui.theme.LocalDimens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@Composable
fun SettingsScreen(app: AppViewModel, nav: Navigator) {
    val snackbar = remember { SnackbarHostState() }
    val graph = LocalGraph.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by app.settings.collectAsStateWithLifecycle()
    val s = settings ?: return
    var langDialog by rememberSaveable { mutableStateOf(false) }
    var deleteAll by rememberSaveable { mutableStateOf(false) }
    var storage by remember { mutableLongStateOf(-1L) }
    LaunchedEffect(Unit) {
        storage = withContext(Dispatchers.IO) { dirSize(ctx.filesDir) + dirSize(ctx.cacheDir) + dirSize(ctx.getDatabasePath("x").parentFile) }
    }
    val version = remember {
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "?"
    }
    val current = AppCompatDelegate.getApplicationLocales().takeIf { !it.isEmpty }?.get(0)
    CollectMessages(app.messages, snackbar)
    AppScaffold(stringResource(R.string.settings_title), nav, snackbar) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).widthIn(max = 720.dp)) {
            SettingRow(stringResource(R.string.settings_language), current?.let { displayName(it) } ?: stringResource(R.string.settings_language_system)) { langDialog = true }
            SectionTitle(stringResource(R.string.settings_theme))
            listOf(ThemeMode.SYSTEM to R.string.settings_theme_system, ThemeMode.LIGHT to R.string.settings_theme_light, ThemeMode.DARK to R.string.settings_theme_dark).forEach { (mode, label) ->
                Row(Modifier.fillMaxWidth().heightIn(min = LocalDimens.current.touch)
                    .selectable(s.theme == mode, role = Role.RadioButton) { scope.launch { graph.settings.setTheme(mode) } },
                    verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(s.theme == mode, onClick = null)
                    Text(stringResource(label), Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodyLarge)
                }
            }
            HorizontalDivider()
            SwitchRow(stringResource(R.string.settings_evening), stringResource(R.string.settings_evening_sub), s.evening) { v -> scope.launch { graph.settings.setEvening(v) } }
            SwitchRow(stringResource(R.string.settings_motion), stringResource(R.string.settings_motion_sub), s.motion == MotionMode.REDUCE) { v ->
                scope.launch { graph.settings.setMotion(if (v) MotionMode.REDUCE else MotionMode.SYSTEM) }
            }
            SwitchRow(stringResource(R.string.settings_overview), stringResource(R.string.settings_overview_sub), s.overview == OverviewMode.AUTO) { v ->
                scope.launch { graph.settings.setOverview(if (v) OverviewMode.AUTO else OverviewMode.FLAT) }
            }
            HorizontalDivider()
            SettingRow(stringResource(R.string.settings_example), null) { app.restoreExample() }
            SettingRow(stringResource(R.string.settings_help), null) { nav.go(Route.Help) }
            SettingRow(stringResource(R.string.settings_privacy), null) { nav.go(Route.PrivacyPolicy) }
            SettingRow(stringResource(R.string.settings_licenses), null) { nav.go(Route.Licenses) }
            HorizontalDivider()
            SettingRow(stringResource(R.string.settings_reset), null) { app.resetSettings() }
            SettingRow(stringResource(R.string.settings_delete_all), stringResource(R.string.settings_delete_all_explain), destructive = true) { deleteAll = true }
            Gap()
            Text(stringResource(R.string.settings_offline), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.settings_version, version), style = MaterialTheme.typography.bodySmall)
            if (storage >= 0) Text(stringResource(R.string.settings_storage, Formatter.formatShortFileSize(ctx, storage)), style = MaterialTheme.typography.bodySmall)
            Gap(24)
        }
    }
    if (langDialog) {
        AlertDialog(
            onDismissRequest = { langDialog = false },
            title = { Text(stringResource(R.string.settings_language)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    // Each language in its own name, alphabetically by that name.
                    val options = listOf<String?>(null) + AppLocales.TAGS.sortedBy { displayName(Locale.forLanguageTag(it)).lowercase(Locale.ROOT) }
                    options.forEach { tag ->
                        val selected = if (tag == null) current == null else current?.toLanguageTag() == tag
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected, role = Role.RadioButton) {
                            langDialog = false
                            AppCompatDelegate.setApplicationLocales(if (tag == null) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag))
                        }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected, onClick = null)
                            Text(tag?.let { displayName(Locale.forLanguageTag(it)) } ?: stringResource(R.string.settings_language_system), Modifier.padding(start = 12.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { langDialog = false }) { Text(stringResource(R.string.action_close)) } },
        )
    }
    if (deleteAll) ConfirmDialog(stringResource(R.string.settings_delete_all), stringResource(R.string.settings_delete_all_explain), stringResource(R.string.action_delete),
        destructive = true, onDismiss = { deleteAll = false }, onConfirm = {
            deleteAll = false
            scope.launch { app.deleteAll(); nav.home(); app.say(msg(R.string.settings_delete_all_done)) }
        })
}

/** A language's own name ("Deutsch"), with the region when the bare language would be ambiguous. */
private fun displayName(l: Locale): String = l.getDisplayName(l).replaceFirstChar { if (it.isLowerCase()) it.titlecase(l) else it.toString() }

private fun dirSize(f: File?): Long = f?.walkTopDown()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L

@Composable
private fun SettingRow(title: String, sub: String?, destructive: Boolean = false, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().heightIn(min = LocalDimens.current.touch).clickable(role = Role.Button, onClick = onClick).padding(vertical = 12.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground)
        if (sub != null) Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SwitchRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = LocalDimens.current.touch).toggleable(checked, role = Role.Switch, onValueChange = onChange).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked, onCheckedChange = null)
    }
}

@Composable
fun HelpScreen(nav: Navigator) {
    val snackbar = remember { SnackbarHostState() }
    val sections = listOf(
        R.string.help_mark_title to R.string.help_mark_body,
        R.string.help_move_title to R.string.help_move_body,
        R.string.help_restore_title to R.string.help_restore_body,
        R.string.help_compare_title to R.string.help_compare_body,
        R.string.help_handover_title to R.string.help_handover_body,
        R.string.help_close_title to R.string.help_close_body,
    )
    AppScaffold(stringResource(R.string.help_title), nav, snackbar) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp).widthIn(max = 720.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)) {
            sections.forEachIndexed { i, (t, b) ->
                Row(verticalAlignment = Alignment.Top) {
                    Illustration(i, Modifier.size(96.dp))
                    Column(Modifier.padding(start = 16.dp)) {
                        Text(stringResource(t), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                        Gap(4)
                        Text(stringResource(b), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun PrivacyPolicyScreen(nav: Navigator) {
    val snackbar = remember { SnackbarHostState() }
    AppScaffold(stringResource(R.string.privacy_page_title), nav, snackbar) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp).widthIn(max = 720.dp)) {
            Text(stringResource(R.string.privacy_page_body), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
fun LicensesScreen(nav: Navigator) {
    val snackbar = remember { SnackbarHostState() }
    val ctx = LocalContext.current
    var text by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        text = withContext(Dispatchers.IO) { runCatching { ctx.assets.open("licenses.txt").bufferedReader().use { it.readText() } }.getOrDefault("") }
    }
    AppScaffold(stringResource(R.string.licenses_title), nav, snackbar) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text(text, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
        }
    }
}

