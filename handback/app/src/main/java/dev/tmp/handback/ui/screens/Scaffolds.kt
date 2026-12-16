package dev.tmp.handback.ui.screens

import android.content.Context
import android.text.format.DateUtils
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import dev.tmp.handback.R
import dev.tmp.handback.ui.Navigator
import dev.tmp.handback.ui.UiMessage
import dev.tmp.handback.ui.components.HIcons
import kotlinx.coroutines.flow.SharedFlow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(
    title: String,
    nav: Navigator?,
    snackbar: SnackbarHostState,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    floating: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    if (nav?.canGoBack == true) IconButton(onClick = { nav.back() }) { Icon(HIcons.Back, stringResource(R.string.action_back)) }
                },
                actions = actions,
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = bottomBar,
        floatingActionButton = floating,
        containerColor = MaterialTheme.colorScheme.background,
        content = content,
    )
}

/** Shows messages; an Undo action appends a compensating event through [onUndo]. */
@Composable
fun CollectMessages(flow: SharedFlow<UiMessage>, snackbar: SnackbarHostState, onUndo: () -> Unit = {}) {
    val ctx = LocalContext.current
    val undo = stringResource(R.string.action_undo)
    LaunchedEffect(flow) {
        flow.collect { m ->
            val r = snackbar.showSnackbar(m.render(ctx), actionLabel = if (m.undo) undo else null,
                duration = if (m.undo) SnackbarDuration.Long else SnackbarDuration.Short, withDismissAction = !m.undo)
            if (r == SnackbarResult.ActionPerformed) onUndo()
        }
    }
}

@Composable
fun isWide(): Boolean = LocalConfiguration.current.screenWidthDp >= 600

@Composable
fun isExpanded(): Boolean = LocalConfiguration.current.screenWidthDp >= 840

fun relativeTime(ctx: Context, t: Long): String =
    DateUtils.getRelativeDateTimeString(ctx, t, DateUtils.MINUTE_IN_MILLIS, DateUtils.WEEK_IN_MILLIS, 0).toString()

fun absoluteTime(ctx: Context, t: Long): String =
    DateUtils.formatDateTime(ctx, t, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_SHOW_YEAR)
