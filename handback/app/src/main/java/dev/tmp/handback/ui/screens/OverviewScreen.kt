package dev.tmp.handback.ui.screens

import android.annotation.SuppressLint
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.res.Configuration
import android.graphics.Color as AColor
import android.net.Uri
import android.view.View
import android.webkit.GeolocationPermissions
import android.webkit.JsResult
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.webkit.JavaScriptReplyProxy
import androidx.webkit.WebMessageCompat
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import dev.tmp.handback.R
import dev.tmp.handback.data.OverviewMode
import dev.tmp.handback.domain.bridge.BridgeProtocol
import dev.tmp.handback.domain.model.Item
import dev.tmp.handback.domain.model.ItemKind
import dev.tmp.handback.domain.model.JobState
import dev.tmp.handback.ui.AppViewModel
import dev.tmp.handback.ui.Navigator
import dev.tmp.handback.ui.Route
import dev.tmp.handback.ui.components.Banner
import dev.tmp.handback.ui.components.Gap
import dev.tmp.handback.ui.components.HIcons
import dev.tmp.handback.ui.theme.LocalDimens
import dev.tmp.handback.ui.theme.LocalStatus
import kotlinx.coroutines.delay

/** Why the 3D view is not showing. */
private enum class FlatReason { CHOSEN, SETTING, UNAVAILABLE, FAILED }

/**
 * Overview of every destination with its outstanding count. The 3D tabletop runs in one locked-down WebView;
 * the native flat view below is a complete equivalent and takes over whenever the 3D view can't run.
 */
@Composable
fun OverviewScreen(app: AppViewModel, nav: Navigator, route: Route.Overview) {
    val snackbar = remember { SnackbarHostState() }
    val ctx = LocalContext.current
    val settings by app.settings.collectAsStateWithLifecycle()
    val available = remember { Web3d.available(ctx) }
    var chosenFlat by rememberSaveable { mutableStateOf(false) }
    var failed by rememberSaveable { mutableStateOf(false) }
    var restarts by rememberSaveable { mutableIntStateOf(0) }
    var reducedTier by rememberSaveable { mutableStateOf(false) }
    val reason = when {
        settings?.overview == OverviewMode.FLAT -> FlatReason.SETTING
        !available -> FlatReason.UNAVAILABLE
        failed -> FlatReason.FAILED
        chosenFlat -> FlatReason.CHOSEN
        else -> null
    }
    AppScaffold(stringResource(R.string.overview_title), nav, snackbar) { pad ->
        WithJob(nav, route.jobId, snackbar) { _, doc ->
            val s = doc.state
            val open: (Item) -> Unit = { nav.go(Route.Item(s.jobId, it.id)) }
            Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp)) {
                if (reason != FlatReason.SETTING && reason != FlatReason.UNAVAILABLE && reason != FlatReason.FAILED) {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        SegmentedButton(reason == null, { chosenFlat = false }, SegmentedButtonDefaults.itemShape(0, 2), icon = { Icon(HIcons.Cube, null) }) { Text(stringResource(R.string.overview_3d)) }
                        SegmentedButton(reason == FlatReason.CHOSEN, { chosenFlat = true }, SegmentedButtonDefaults.itemShape(1, 2), icon = { Icon(HIcons.ListView, null) }) { Text(stringResource(R.string.overview_flat)) }
                    }
                    Gap(8)
                }
                when (reason) {
                    FlatReason.UNAVAILABLE -> { Banner(stringResource(R.string.overview_unavailable)); Gap(8) }
                    FlatReason.FAILED -> { Banner(stringResource(R.string.overview_failed), warn = true); Gap(8) }
                    else -> Unit
                }
                if (reason == null) {
                    Overview3D(
                        state = s, reducedTier = reducedTier, attempt = restarts,
                        onSelect = { id -> s.items[id]?.let(open) },
                        onFault = { fault ->
                            when {
                                fault == Web3dFault.FRAME_BUDGET && !reducedTier -> reducedTier = true
                                fault.recoverable && restarts < 1 -> restarts++
                                else -> failed = true
                            }
                        },
                    )
                    Text(stringResource(R.string.overview_schematic), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 8.dp))
                }
                FlatOverview(s, open)
            }
        }
    }
}

enum class Web3dFault(val recoverable: Boolean) { NO_READY(false), NOT_RENDERED(false), WEBGL2(false), CONTEXT_LOST(true), RENDERER_GONE(true), FRAME_BUDGET(false), SCRIPT(false), LOAD_ERROR(false), MEMORY(false) }

object Web3d {
    const val HOST = "appassets.androidplatform.net"
    const val ORIGIN = "https://$HOST"
    const val ENTRY = "$ORIGIN/assets/web3d/index.html"
    /** The only paths the page may load. Everything else, on any host or scheme, gets an empty 403. */
    val ALLOWED = setOf("/assets/web3d/index.html", "/assets/web3d/overview.js", "/assets/web3d/overview.css")

    fun available(ctx: Context): Boolean = runCatching {
        WebViewCompat.getCurrentWebViewPackage(ctx) != null &&
            WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER) &&
            ctx.assets.list("web3d")?.contains("index.html") == true
    }.getOrDefault(false)

    fun originOf(u: Uri): String = "${u.scheme}://${u.host}" + if (u.port > 0) ":${u.port}" else ""

    fun deny(): WebResourceResponse = WebResourceResponse("text/plain", "utf-8", 403, "Forbidden", emptyMap(), java.io.ByteArrayInputStream(ByteArray(0)))

    fun view(cmd: String): String = """{"v":${BridgeProtocol.VERSION},"type":"view","cmd":"$cmd"}"""
}

/** Receives page messages through the session gate and pushes scene revisions back on the reply channel. */
private class BridgeHost(
    private val onReady: () -> Unit,
    private val onRendered: (Int) -> Unit,
    private val onSelect: (String) -> Unit,
    private val onFault: (Web3dFault) -> Unit,
) : WebViewCompat.WebMessageListener {
    val gate = BridgeProtocol.Gate(Web3d.ORIGIN)
    private var reply: JavaScriptReplyProxy? = null
    private var pending: String? = null
    var rev = 0; private set

    override fun onPostMessage(view: WebView, message: WebMessageCompat, sourceOrigin: Uri, isMainFrame: Boolean, replyProxy: JavaScriptReplyProxy) {
        val raw = message.data ?: return
        val p = gate.accept(raw, Web3d.originOf(sourceOrigin), isMainFrame) as? BridgeProtocol.Parsed.Ok ?: return
        when (val m = p.msg) {
            is BridgeProtocol.Inbound.Ready -> { reply = replyProxy; pending?.let { replyProxy.postMessage(it) }; onReady() }
            is BridgeProtocol.Inbound.Rendered -> onRendered(m.rev)
            is BridgeProtocol.Inbound.Select -> onSelect(m.tokenId)
            is BridgeProtocol.Inbound.Faulted -> onFault(
                when (m.fault) {
                    BridgeProtocol.Fault.WEBGL2_UNAVAILABLE -> Web3dFault.WEBGL2
                    BridgeProtocol.Fault.CONTEXT_LOST -> Web3dFault.CONTEXT_LOST
                    BridgeProtocol.Fault.FRAME_BUDGET -> Web3dFault.FRAME_BUDGET
                    BridgeProtocol.Fault.SCRIPT_ERROR -> Web3dFault.SCRIPT
                },
            )
        }
    }

    fun publish(make: (Int) -> BridgeProtocol.SceneState) {
        val scene = make(++rev)
        gate.publish(scene)
        val json = BridgeProtocol.encode(scene)
        pending = json
        runCatching { reply?.postMessage(json) }
    }

    fun command(cmd: String) { runCatching { reply?.postMessage(Web3d.view(cmd)) } }
}

@SuppressLint("SetJavaScriptEnabled", "RequiresFeature")
@Composable
private fun Overview3D(state: JobState, reducedTier: Boolean, attempt: Int, onSelect: (String) -> Unit, onFault: (Web3dFault) -> Unit) {
    val ctx = LocalContext.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val dimens = LocalDimens.current
    val dark = (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    val labels = BridgeProtocol.Labels(stringResource(R.string.overview_done), stringResource(R.string.overview_left), stringResource(R.string.overview_missing))
    val unplaced = stringResource(R.string.unplaced)
    val faultNow by rememberUpdatedState(onFault)
    val selectNow by rememberUpdatedState(onSelect)
    var ready by remember(attempt) { mutableStateOf(false) }
    var renderedRev by remember(attempt) { mutableIntStateOf(0) }
    val host = remember(attempt) {
        BridgeHost(onReady = { ready = true }, onRendered = { renderedRev = it }, onSelect = { selectNow(it) }, onFault = { faultNow(it) })
    }
    var webView by remember(attempt) { mutableStateOf<WebView?>(null) }

    // Push a new revision whenever the counts, direction, theme or tier change.
    LaunchedEffect(host, state, rtl, dark, reducedTier, dimens.reduceMotion) {
        host.publish { rev -> BridgeProtocol.scene(state, rev, rtl, dimens.reduceMotion, reducedTier, dark, labels, unplaced) }
    }
    // Watchdogs: the page must say hello and then confirm it drew the current revision.
    LaunchedEffect(host) { delay(6_000); if (!ready) faultNow(Web3dFault.NO_READY) }
    LaunchedEffect(host, ready, host.rev) {
        if (!ready) return@LaunchedEffect
        val want = host.rev
        delay(5_000)
        if (renderedRev < want) faultNow(Web3dFault.NOT_RENDERED)
    }
    // Pause with the screen; give memory back under pressure.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, webView) {
        val wv = webView
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_PAUSE -> wv?.onPause()
                Lifecycle.Event.ON_RESUME -> wv?.onResume()
                else -> Unit
            }
        }
        lifecycle.addObserver(obs)
        val mem = object : ComponentCallbacks2 {
            override fun onConfigurationChanged(newConfig: Configuration) = Unit
            @Deprecated("Deprecated in Java") override fun onLowMemory() { faultNow(Web3dFault.MEMORY) }
            override fun onTrimMemory(level: Int) {
                @Suppress("DEPRECATION")
                if (level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL) faultNow(Web3dFault.MEMORY)
            }
        }
        ctx.applicationContext.registerComponentCallbacks(mem)
        onDispose { lifecycle.removeObserver(obs); ctx.applicationContext.unregisterComponentCallbacks(mem) }
    }

    val summary = stringResource(R.string.overview_title) + ": " + pluralStringResource(R.plurals.left_count, leftOf(state), leftOf(state))
    Box(Modifier.fillMaxWidth().aspectRatio(1.1f).widthIn(max = 720.dp).semantics { contentDescription = summary }) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { c ->
                val debuggable = (c.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
                WebView.setWebContentsDebuggingEnabled(debuggable)
                val loader = WebViewAssetLoader.Builder().setDomain(Web3d.HOST)
                    .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(c)).build()
                WebView(c).apply {
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                    setBackgroundColor(AColor.TRANSPARENT)
                    isFocusable = false
                    with(settings) {
                        javaScriptEnabled = true
                        allowFileAccess = false
                        allowContentAccess = false
                        domStorageEnabled = false
                        setGeolocationEnabled(false)
                        setSupportMultipleWindows(false)
                        javaScriptCanOpenWindowsAutomatically = false
                        mediaPlaybackRequiresUserGesture = true
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        cacheMode = WebSettings.LOAD_NO_CACHE
                        setSupportZoom(false)
                        builtInZoomControls = false
                    }
                    if (WebViewFeature.isFeatureSupported(WebViewFeature.SAFE_BROWSING_ENABLE)) WebSettingsCompat.setSafeBrowsingEnabled(settings, false)
                    if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) WebSettingsCompat.setAlgorithmicDarkeningAllowed(settings, false)
                    setDownloadListener { _, _, _, _, _ -> }
                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse {
                            val u = request.url
                            if (u.scheme == "https" && u.host == Web3d.HOST && u.port <= 0 && u.path in Web3d.ALLOWED && request.method == "GET") {
                                return loader.shouldInterceptRequest(u) ?: Web3d.deny()
                            }
                            return Web3d.deny()
                        }
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true
                        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                            if (request.isForMainFrame) faultNow(Web3dFault.LOAD_ERROR)
                        }
                        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                            faultNow(Web3dFault.RENDERER_GONE)
                            return true
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onCreateWindow(view: WebView?, isDialog: Boolean, isUserGesture: Boolean, resultMsg: android.os.Message?) = false
                        override fun onShowFileChooser(w: WebView?, cb: ValueCallback<Array<Uri>>?, p: FileChooserParams?) = false
                        override fun onPermissionRequest(request: PermissionRequest) = request.deny()
                        override fun onGeolocationPermissionsShowPrompt(origin: String?, callback: GeolocationPermissions.Callback?) { callback?.invoke(origin, false, false) }
                        override fun onJsAlert(view: WebView?, url: String?, message: String?, result: JsResult): Boolean { result.cancel(); return true }
                        override fun onJsConfirm(view: WebView?, url: String?, message: String?, result: JsResult): Boolean { result.cancel(); return true }
                    }
                    // Registered before the first load, for the fixed origin only.
                    WebViewCompat.addWebMessageListener(this, "HandbackBridge", setOf(Web3d.ORIGIN), host)
                    loadUrl(Web3d.ENTRY)
                    webView = this
                }
            },
            onRelease = { wv ->
                runCatching { WebViewCompat.removeWebMessageListener(wv, "HandbackBridge") }
                wv.stopLoading()
                wv.webChromeClient = null
                wv.destroy()
            },
        )
        Row(Modifier.align(Alignment.BottomCenter).padding(8.dp).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f), RoundedCornerShape(28.dp)),
            horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            listOf(
                Triple("rotateLeft", HIcons.RotateLeft, R.string.overview_rotate_left),
                Triple("zoomOut", HIcons.ZoomOut, R.string.overview_zoom_out),
                Triple("reset", HIcons.Home, R.string.overview_reset),
                Triple("zoomIn", HIcons.ZoomIn, R.string.overview_zoom_in),
                Triple("rotateRight", HIcons.Rotate, R.string.overview_rotate_right),
            ).forEach { (cmd, icon, label) ->
                IconButton(onClick = { host.command(cmd) }, modifier = Modifier.size(dimens.touch)) { Icon(icon, stringResource(label)) }
            }
        }
    }
}

private fun leftOf(s: JobState) = s.liveItems.sumOf { it.counts.pending }

/**
 * Native equivalent of the tabletop: one card per destination with its numbered tokens, a separate tray for
 * finished items and clipped tokens for missing ones. Every token is a 48 dp button with a full description.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlatOverview(s: JobState, onOpen: (Item) -> Unit) {
    val status = LocalStatus.current
    val unplaced = stringResource(R.string.unplaced)
    val places = remember(s) { placesOf(s, unplaced) }
    val done = s.liveItems.filter { it.counts.pending == 0 && it.counts.blocked == 0 }
    Column(Modifier.widthIn(max = 900.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        places.forEach { (name, items) ->
            val open = items.filter { it.counts.pending > 0 || it.counts.blocked > 0 }
            if (open.isEmpty()) return@forEach
            Column(Modifier.fillMaxWidth().background(status.panelDeep, RoundedCornerShape(16.dp)).border(1.dp, status.line, RoundedCornerShape(16.dp)).padding(12.dp)) {
                val left = open.sumOf { it.counts.pending }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).semantics { heading() })
                    if (left > 0) Text(pluralStringResource(R.plurals.left_count, left, left), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Gap(8)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    open.forEach { Token(it, onOpen) }
                }
            }
        }
        if (done.isNotEmpty()) {
            Column(Modifier.fillMaxWidth().border(2.dp, status.done, RoundedCornerShape(16.dp)).padding(12.dp)) {
                Text(stringResource(R.string.overview_done), style = MaterialTheme.typography.titleMedium, color = status.done, modifier = Modifier.semantics { heading() })
                Gap(8)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    done.forEach { Token(it, onOpen) }
                }
            }
        }
        if (s.liveItems.isEmpty()) Text(stringResource(R.string.status_empty), style = MaterialTheme.typography.bodyLarge)
    }
}

private fun placesOf(s: JobState, unplaced: String): List<Pair<String, List<Item>>> {
    val out = LinkedHashMap<String, MutableList<Item>>()
    for (r in s.liveRooms) {
        out.getOrPut(r.name) { mutableListOf() }
        for (z in s.zonesOf(r.id)) out.getOrPut(r.name + " · " + z.name) { mutableListOf() }
    }
    for (it in s.liveItems) {
        val room = it.destRoomId?.let { id -> s.rooms[id] }?.takeIf { r -> !r.removed }
        val zone = it.destZoneId?.let { id -> s.zones[id] }?.takeIf { z -> !z.removed }
        val key = when {
            room == null -> unplaced
            zone != null -> room.name + " · " + zone.name
            else -> room.name
        }
        out.getOrPut(key) { mutableListOf() }.add(it)
    }
    return out.map { it.key to it.value.toList() }
}

@Composable
private fun Token(item: Item, onOpen: (Item) -> Unit) {
    val status = LocalStatus.current
    val c = item.counts
    val blockedOnly = c.pending == 0 && c.blocked > 0
    val finished = c.pending == 0 && c.blocked == 0
    val bg: Color = when { finished -> status.done; blockedOnly -> status.missing; else -> status.marker }
    val fg: Color = when { finished || blockedOnly -> Color.White; else -> status.onMarker }
    val shape = if (blockedOnly) CutCornerShape(topEnd = 14.dp) else CircleShape
    val desc = buildString {
        append("#${item.number} ${item.label}. ")
        append(stringResource(R.string.counts_back, c.returned, c.required))
        if (c.blocked > 0) append(", ").append(pluralStringResource(R.plurals.missing_count, c.blocked, c.blocked))
        if (c.pending > 0) append(", ").append(pluralStringResource(R.plurals.left_count, c.pending, c.pending))
    }
    Column(Modifier.sizeIn(minWidth = 64.dp).clickable(role = Role.Button, onClickLabel = item.label) { onOpen(item) }
        .semantics(mergeDescendants = true) { contentDescription = desc }, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(52.dp).background(bg, shape), contentAlignment = Alignment.Center) {
            Text(if (item.kind == ItemKind.TASK || finished || c.pending == 0) "#${item.number}" else c.pending.toString(),
                color = fg, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        Text("#${item.number} " + item.label, style = MaterialTheme.typography.bodySmall, maxLines = 2, modifier = Modifier.widthIn(max = 96.dp).heightIn(min = 16.dp))
    }
}
