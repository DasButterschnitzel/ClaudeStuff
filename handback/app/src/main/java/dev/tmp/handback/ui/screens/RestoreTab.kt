@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package dev.tmp.handback.ui.screens

import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.tmp.handback.R
import dev.tmp.handback.data.JobDoc
import dev.tmp.handback.domain.model.Item
import dev.tmp.handback.domain.model.ItemKind
import dev.tmp.handback.domain.query.Queries
import dev.tmp.handback.ui.JobViewModel
import dev.tmp.handback.ui.LocalGraph
import dev.tmp.handback.ui.Navigator
import dev.tmp.handback.ui.Route
import dev.tmp.handback.ui.components.BigLeft
import dev.tmp.handback.ui.components.HIcons
import dev.tmp.handback.ui.components.RowGap
import dev.tmp.handback.ui.msg
import dev.tmp.handback.ui.theme.Brand
import dev.tmp.handback.ui.theme.LocalDimens
import kotlinx.coroutines.launch

@Composable
fun RestoreTab(vm: JobViewModel, doc: JobDoc, nav: Navigator) {
    val s = doc.state
    val ctx = LocalContext.current
    val graph = LocalGraph.current
    val scope = rememberCoroutineScope()
    val dimens = LocalDimens.current
    val settings by graph.settings.settings.collectAsState(initial = null)
    var filter by rememberSaveable { mutableStateOf(Queries.Filter.OUTSTANDING) }
    var query by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val sum = Queries.summary(s)
    val list = if (query.isNotBlank()) Queries.search(s, query) else Queries.restoreList(s, filter)
    val expanded = isExpanded()

    val listPane: @Composable (Modifier) -> Unit = { m ->
        LazyColumn(m, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BigLeft(sum.left, Modifier.weight(1f), caption = stringResource(R.string.restore_caption))
                    IconButton(onClick = { scope.launch { graph.settings.setEvening(settings?.evening != true) } }) {
                        Icon(HIcons.Moon, stringResource(R.string.settings_evening))
                    }
                }
                if (sum.unitsBlocked + sum.tasksBlocked > 0) Text(
                    pluralStringResource(R.plurals.missing_count, sum.unitsBlocked + sum.tasksBlocked, sum.unitsBlocked + sum.tasksBlocked),
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleMedium,
                )
                val searchLabel = stringResource(R.string.action_search)
                OutlinedTextField(query, { query = it.take(60) }, placeholder = { Text(stringResource(R.string.search_hint)) },
                    leadingIcon = { Icon(HIcons.Search, null) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).semantics { contentDescription = searchLabel })
                // Stable filter row: "Show all" is always in the same place.
                // Wraps to a second line when labels are long (pseudolocale, 200 % font) instead of squeezing the last chip.
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(filter == Queries.Filter.OUTSTANDING, { filter = Queries.Filter.OUTSTANDING }, { Text(stringResource(R.string.filter_open)) })
                    FilterChip(filter == Queries.Filter.BLOCKED, { filter = Queries.Filter.BLOCKED }, { Text(stringResource(R.string.filter_missing)) })
                    FilterChip(filter == Queries.Filter.ALL, { filter = Queries.Filter.ALL }, { Text(stringResource(R.string.filter_all)) })
                }
            }
            if (list.isEmpty()) item {
                Text(stringResource(if (query.isNotBlank()) R.string.search_none else R.string.restore_empty_filter),
                    style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 24.dp))
            }
            var lastPlace: String? = null
            list.forEach { item ->
                val place = if (item.kind == ItemKind.TASK) "" else placeName(s, item, ctx)
                if (place != lastPlace && place.isNotEmpty()) {
                    val p = place
                    item(key = "h-$p-${item.id}") {
                        Text(p, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 14.dp, bottom = 2.dp).semantics { heading() })
                    }
                }
                lastPlace = place
                item(key = item.id) {
                    ItemLine(s, item, trailing = { QuickCount(vm, item, s.isClosed) }) {
                        if (expanded) selected = item.id else nav.go(Route.Item(s.jobId, item.id))
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
            val bundles = s.bundles.values.filter { !it.removed }
            if (bundles.isNotEmpty() && query.isBlank()) {
                item { Text(stringResource(R.string.bundles), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp)) }
                items(bundles, key = { "b-" + it.id }) { b ->
                    val members = b.itemIds.mapNotNull { s.items[it] }.filter { !it.removed }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(b.name, style = MaterialTheme.typography.titleSmall)
                            Text(members.joinToString { "#${it.number} ${it.label}" }, style = MaterialTheme.typography.bodySmall)
                        }
                        FilledTonalButton(onClick = { vm.run(msg(R.string.action_done, undo = true)) { e, d -> e.returnBundle(d.state, b.id) } },
                            enabled = !s.isClosed && members.any { it.counts.pending > 0 }) { Text(stringResource(R.string.bundle_return)) }
                    }
                }
            }
            item {
                Text(stringResource(R.string.restore_manual_only), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 20.dp))
            }
        }
    }

    if (expanded) {
        Row(Modifier.fillMaxSize()) {
            listPane(Modifier.weight(0.42f).fillMaxHeight())
            val sel = selected?.let { s.items[it] }?.takeIf { !it.removed } ?: list.firstOrNull()
            Column(Modifier.weight(0.58f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(12.dp)) {
                if (sel != null) ItemPanel(vm, doc, sel, nav)
            }
        }
    } else listPane(Modifier.fillMaxSize())
}

/** Thumb-sized +1 (or "Mark done" for a task) right in the list. */
@Composable
fun QuickCount(vm: JobViewModel, item: Item, closed: Boolean) {
    val dimens = LocalDimens.current
    if (item.counts.pending == 0) return
    val cd = stringResource(R.string.plus_one_cd, item.label)
    if (item.kind == ItemKind.TASK) {
        Button(onClick = { vm.run(msg(R.string.returned_snack, item.number, item.label, undo = true)) { e, d -> e.returnOne(d.state, item.id) } },
            // Capped width: long labels (am, bn, ...) wrap inside the button instead of squeezing the item name.
            enabled = !closed, modifier = Modifier.sizeIn(minHeight = dimens.touch, maxWidth = 148.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Brand.Marker, contentColor = Brand.Ink)) {
            Text(stringResource(R.string.task_done), textAlign = TextAlign.Center)
        }
    } else {
        Button(
            onClick = { vm.run(msg(R.string.counts_back, item.counts.returned + 1, item.counts.required, undo = true)) { e, d -> e.returnOne(d.state, item.id) } },
            enabled = !closed,
            modifier = Modifier.sizeIn(minWidth = dimens.bigButton, minHeight = dimens.touch).semantics { contentDescription = cd },
            colors = ButtonDefaults.buttonColors(containerColor = Brand.Marker, contentColor = Brand.Ink),
        ) {
            // "+1" is a number with a sign: keep it left-to-right so RTL layouts do not show "1+".
            Text(stringResource(R.string.plus_one), style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Ltr), fontWeight = FontWeight.Bold)
        }
    }
    RowGap(4)
}
