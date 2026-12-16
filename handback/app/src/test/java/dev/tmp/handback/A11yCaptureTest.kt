package dev.tmp.handback

import android.content.Context
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import dev.tmp.handback.ui.HandbackRoot
import dev.tmp.handback.ui.Route
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Accessibility evidence from the real Compose UI (Robolectric native graphics, not a device; no TalkBack):
 * every main screen under 200% font, dark theme and the en-XA / ar-XB pseudolocales, each checked on the Compose
 * semantics tree (see semanticChecks).
 * Results go to evidence/a11y/<config>.json; screenshots to evidence/a11y/<config>/<screen>.png.
 * Run with -Phandback.captureA11y=true. Findings are recorded, not asserted, so the gate reads the full list.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(sdk = [35], application = HandbackApp::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class A11yCaptureTest(private val name: String, private val qualifiers: String, private val fontScale: Float) {

    companion object {
        private const val PHONE = "w360dp-h640dp-port"

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun configs(): List<Array<Any>> = listOf(
            arrayOf("en-US-light", "en-rUS-ldltr-$PHONE-notnight-xxhdpi", 1.0f),
            arrayOf("en-US-font200", "en-rUS-ldltr-$PHONE-notnight-xxhdpi", 2.0f),
            arrayOf("de-DE-font200", "de-rDE-ldltr-$PHONE-notnight-xxhdpi", 2.0f),
            arrayOf("en-US-dark", "en-rUS-ldltr-$PHONE-night-xxhdpi", 1.0f),
            arrayOf("en-XA-pseudo", "en-rXA-ldltr-$PHONE-notnight-xxhdpi", 1.0f),
            arrayOf("ar-XB-pseudo", "ar-rXB-ldrtl-$PHONE-notnight-xxhdpi", 1.0f),
        )
    }

    @get:Rule val compose = createEmptyComposeRule()
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val outRoot = File(System.getProperty("handback.a11yOut") ?: "build/a11y")
    private val outDir by lazy { File(outRoot, name).apply { mkdirs() } }
    private val report = mutableListOf<Pair<String, JsonArray>>()

    private fun settle() {
        repeat(6) {
            compose.waitForIdle()
            Thread.sleep(150)
            compose.mainClock.advanceTimeBy(250)
        }
        compose.waitForIdle()
    }

    private fun screen(id: String, start: Route, graph: AppGraph, before: () -> Unit = {}) {
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { it.setContent { HandbackRoot(graph, start) } }
            settle()
            before()
            settle()
            var bmp: Bitmap? = null
            var findings: JsonArray? = null
            scenario.onActivity { activity ->
                bmp = CaptureSupport.pixelCopy(activity)
            }
            findings = semanticChecks(bmp!!)
            File(outDir, "$id.png").outputStream().use { bmp!!.compress(Bitmap.CompressFormat.PNG, 100, it) }
            report += id to findings!!
        } finally {
            scenario.close()
        }
    }

    /**
     * Checks on the Compose semantics tree, the tree TalkBack reads. (ATF 4.1.1 was tried first: under Robolectric it
     * only saw the View hierarchy, about one element per screen, so its empty result proved nothing and was dropped.)
     * - touch target: every tappable node (merged tree) has touch bounds of at least 48x48 dp
     * - label: every tappable node has a text, content description or state description
     * - text overflow: a text node whose layout overflows; ellipsized lines are recorded as INFO (deliberate truncation)
     * - text contrast: from the rendered pixels inside each text node, against WCAG 4.5:1 (3:1 for large text)
     */
    private fun semanticChecks(shot: Bitmap): JsonArray {
        val density = ctx.resources.displayMetrics.density
        val findings = mutableListOf<kotlinx.serialization.json.JsonObject>()
        fun finding(type: String, check: String, msg: String, node: SemanticsNode, extra: Map<String, String> = emptyMap()) {
            val b = node.boundsInWindow
            findings += buildJsonObject {
                put("type", type); put("check", check); put("message", msg)
                put("text", nodeText(node)); put("bounds", "${b.left.toInt()},${b.top.toInt()},${b.right.toInt()},${b.bottom.toInt()}")
                extra.forEach { (k, v) -> put(k, v) }
            }
        }
        var tappable = 0; var texts = 0; var offscreen = 0
        val win = androidx.compose.ui.geometry.Rect(0f, 0f, shot.width.toFloat(), shot.height.toFloat())
        // Nodes scrolled out of view or not placed have empty or outside bounds; they are not on screen to check.
        fun onScreen(n: SemanticsNode): Boolean = (!n.boundsInWindow.isEmpty && n.boundsInWindow.overlaps(win)).also { if (!it) offscreen++ }
        // Merged tree: what one TalkBack focus stop exposes.
        fun visitMerged(n: SemanticsNode) {
            val c = n.config
            val hidden = c.contains(SemanticsProperties.InvisibleToUser)
            val tap = c.contains(SemanticsActions.OnClick) && !c.contains(SemanticsProperties.Disabled)
            if (tap && !hidden && onScreen(n)) {
                tappable++
                val t = n.touchBoundsInRoot
                val w = t.width / density; val h = t.height / density
                if (w < 47.5f || h < 47.5f) finding("ERROR", "TouchTarget", "touch target ${"%.0f".format(w)}x${"%.0f".format(h)} dp < 48x48 dp", n)
                val desc = c.getOrNull(SemanticsProperties.StateDescription).orEmpty()
                if (nodeText(n).isBlank() && desc.isBlank()) finding("ERROR", "Label", "tappable element without a label", n)
            }
            n.children.forEach { visitMerged(it) }
        }
        // Unmerged tree: individual text layouts.
        fun visitText(n: SemanticsNode) {
            val c = n.config
            if (c.contains(SemanticsActions.GetTextLayoutResult) && !c.contains(SemanticsProperties.InvisibleToUser) && onScreen(n)) {
                val results = mutableListOf<TextLayoutResult>()
                c[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
                results.firstOrNull()?.let { r ->
                    texts++
                    // didOverflowWidth compares the paragraph laid out at the max constraint with the node's own width,
                    // so it is true for most short texts; compare the real line widths instead.
                    val lineTooWide = (0 until r.lineCount).any { r.getLineRight(it) - r.getLineLeft(it) > r.size.width + 1f }
                    if (lineTooWide || r.didOverflowHeight) {
                        val ell = r.lineCount > 0 && r.isLineEllipsized(r.lineCount - 1)
                        finding(if (ell) "INFO" else "ERROR", if (ell) "TextEllipsized" else "TextClipped",
                            if (ell) "text shortened with an ellipsis" else "text cut off (line wider than its box or lines below it)", n)
                    } else if (r.lineCount > 0 && r.isLineEllipsized(r.lineCount - 1)) {
                        finding("INFO", "TextEllipsized", "text shortened with an ellipsis", n)
                    }
                    // A line that ends between two letters of the same word (no hyphenation is enabled in the app).
                    // Only for scripts that separate words with spaces; CJK, Thai, Lao, Khmer, Myanmar break anywhere.
                    val raw = r.layoutInput.text.text
                    val spaced = setOf(Character.UnicodeScript.LATIN, Character.UnicodeScript.CYRILLIC, Character.UnicodeScript.GREEK,
                        Character.UnicodeScript.ARMENIAN, Character.UnicodeScript.GEORGIAN, Character.UnicodeScript.ARABIC, Character.UnicodeScript.HEBREW)
                    val broken = (0 until r.lineCount - 1).mapNotNull { i ->
                        val end = r.getLineEnd(i)
                        if (end in 1 until raw.length && raw[end - 1].isLetter() && raw[end].isLetter() &&
                            Character.UnicodeScript.of(raw[end - 1].code) in spaced) raw.substring(maxOf(0, end - 8), minOf(raw.length, end + 8)) else null
                    }
                    if (broken.isNotEmpty()) finding("ERROR", "WordBroken", "line break inside a word: ${broken.joinToString(" | ") { it.replace('\n', ' ') }}", n)
                    val sp = r.layoutInput.style.fontSize.let { if (it.isSp) it.value else 14f }
                    val bold = (r.layoutInput.style.fontWeight?.weight ?: 400) >= 700
                    val large = sp >= 18f || (bold && sp >= 14f)
                    // Text partly scrolled under a bar is clipped to its visible part; the pixels there belong to the bar.
                    val visible = n.boundsInWindow.height >= 0.6f * r.size.height
                    if (visible) contrast(shot, n.boundsInWindow)?.let { ratio ->
                        val need = if (large) 3.0 else 4.5
                        if (ratio < need) finding("ERROR", "TextContrast", "contrast ${"%.2f".format(ratio)}:1 < $need:1", n,
                            mapOf("fontSp" to "$sp", "large" to "$large"))
                    }
                }
            }
            n.children.forEach { visitText(it) }
        }
        compose.onAllNodes(isRoot(), useUnmergedTree = false).fetchSemanticsNodes().forEach { visitMerged(it) }
        compose.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes().forEach { visitText(it) }
        return buildJsonArray {
            add(buildJsonObject { put("tappable", tappable); put("textNodes", texts); put("offscreenSkipped", offscreen) })
            findings.forEach { add(it) }
        }
    }

    private fun nodeText(n: SemanticsNode): String {
        val c = n.config
        val cd = c.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ").orEmpty()
        val tx = c.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }.orEmpty()
        return listOf(cd, tx).filter { it.isNotBlank() }.joinToString(" | ")
    }

    /**
     * Contrast inside a text node's box: background = most common colour, foreground = the pixel furthest from it in
     * luminance among the 3 % most extreme (anti-aliasing is ignored). Null when the box is too small or uniform.
     */
    private fun contrast(shot: Bitmap, r: androidx.compose.ui.geometry.Rect): Double? {
        val l = r.left.toInt().coerceAtLeast(0); val t = r.top.toInt().coerceAtLeast(0)
        val rr = r.right.toInt().coerceAtMost(shot.width); val bb = r.bottom.toInt().coerceAtMost(shot.height)
        if (rr - l < 4 || bb - t < 4) return null
        val px = IntArray((rr - l) * (bb - t)); shot.getPixels(px, 0, rr - l, l, t, rr - l, bb - t)
        fun lum(c: Int): Double {
            fun ch(v: Int): Double { val s = v / 255.0; return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4) }
            return 0.2126 * ch((c shr 16) and 255) + 0.7152 * ch((c shr 8) and 255) + 0.0722 * ch(c and 255)
        }
        val bg = px.groupBy { it and 0xFFFFFF }.maxBy { it.value.size }.key
        val lb = lum(bg)
        val ls = px.map { lum(it) }.sortedBy { Math.abs(it - lb) }
        val fg = ls[(ls.size * 0.97).toInt().coerceAtMost(ls.size - 1)]
        if (Math.abs(fg - lb) < 1e-3) return null
        val hi = maxOf(fg, lb); val lo = minOf(fg, lb)
        return (hi + 0.05) / (lo + 0.05)
    }

    @Test fun screens() {
        RuntimeEnvironment.setQualifiers(qualifiers)
        RuntimeEnvironment.setFontScale(fontScale)
        val graph = AppGraph(ctx, "a11y-$name.db")
        val (id, s) = CaptureSupport.seed(ctx, graph)
        val chairs = s.liveItems.first { it.number == 1 }.id
        val signs = s.liveItems.first { it.number == 2 }.id
        screen("home", Route.Home, graph)
        screen("restore", Route.Job(id, Route.TAB_RESTORE), graph)
        screen("mark", Route.Job(id, Route.TAB_MARK), graph)
        screen("item-chairs", Route.Item(id, chairs), graph)
        screen("item-signs", Route.Item(id, signs), graph)
        screen("compare-wipe", Route.Job(id, Route.TAB_COMPARE), graph) {
            compose.onNodeWithText(ctx.getString(R.string.compare_mode_wipe), useUnmergedTree = true).performClick()
        }
        screen("handover", Route.Job(id, Route.TAB_HANDOVER), graph)
        screen("close", Route.Close(id), graph)
        screen("settings", Route.Settings, graph)
        graph.db.close()
        val json = buildJsonObject {
            put("config", name)
            put("qualifiers", qualifiers)
            put("fontScale", fontScale)
            put("engine", "Compose semantics checks (touch target, label, text overflow, text contrast from pixels) on Robolectric native graphics; not a device, no TalkBack")
            put("screens", buildJsonObject { report.forEach { (k, v) -> put(k, v) } })
        }
        File(outRoot, "$name.json").writeText(json.toString())
    }
}
