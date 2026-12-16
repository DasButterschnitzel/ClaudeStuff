package dev.tmp.handback

import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import androidx.activity.ComponentActivity
import dev.tmp.handback.data.ExampleSeeder
import dev.tmp.handback.domain.engine.Engine
import dev.tmp.handback.domain.engine.Outcome
import dev.tmp.handback.domain.model.ItemKind
import dev.tmp.handback.domain.model.JobState
import dev.tmp.handback.domain.query.Queries
import kotlinx.coroutines.runBlocking
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowStatFs

/** Shared by the store and accessibility captures: the same real job state, reached through the engine. */
object CaptureSupport {

    // Hangul is not listed: Android (like CSS word-break: normal) breaks Korean between syllables by default,
    // so a break inside an eojeol is the platform's normal line breaking, not a layout fault.
    private val SPACED = setOf(
        Character.UnicodeScript.LATIN, Character.UnicodeScript.CYRILLIC, Character.UnicodeScript.GREEK, Character.UnicodeScript.ARMENIAN,
        Character.UnicodeScript.GEORGIAN, Character.UnicodeScript.ARABIC, Character.UnicodeScript.HEBREW,
        Character.UnicodeScript.DEVANAGARI, Character.UnicodeScript.BENGALI, Character.UnicodeScript.GURMUKHI, Character.UnicodeScript.GUJARATI,
        Character.UnicodeScript.TAMIL, Character.UnicodeScript.TELUGU, Character.UnicodeScript.KANNADA, Character.UnicodeScript.MALAYALAM,
        Character.UnicodeScript.SINHALA, Character.UnicodeScript.ETHIOPIC,
    )

    /** A letter, or a combining mark / vowel sign that belongs to the letter before it. */
    private fun wordChar(c: Char) = c.isLetter() || Character.getType(c).let { it == Character.NON_SPACING_MARK.toInt() || it == Character.COMBINING_SPACING_MARK.toInt() } || c == '\u200D' || c == '\u200C'

    /**
     * Width of a line from its characters' boxes. getLineLeft/getLineRight are not reliable for RTL lines under
     * Robolectric (they come back as multiples of 128 px), the per-character boxes are.
     */
    fun lineExtent(r: androidx.compose.ui.text.TextLayoutResult, line: Int): Float {
        val start = r.getLineStart(line); val end = r.getLineEnd(line, visibleEnd = true)
        var lo = Float.MAX_VALUE; var hi = -Float.MAX_VALUE
        for (i in start until end) { val b = r.getBoundingBox(i); if (b.width > 0f) { lo = minOf(lo, b.left); hi = maxOf(hi, b.right) } }
        return if (hi > lo) hi - lo else 0f
    }

    private fun rtl(r: androidx.compose.ui.text.TextLayoutResult, line: Int) =
        r.getParagraphDirection(r.getLineStart(line)) == androidx.compose.ui.text.style.ResolvedTextDirection.Rtl

    /**
     * True when an LTR line of [r] is wider than its box. RTL lines are left out: under Robolectric their positions
     * come back as multiples of 128 px (line bounds and character boxes alike) while the pixels show the text whole,
     * so their width cannot be checked here. See [rtlWidthUnverified].
     */
    fun lineTooWide(r: androidx.compose.ui.text.TextLayoutResult): Boolean =
        (0 until r.lineCount).any { !rtl(r, it) && lineExtent(r, it) > r.size.width + 1f }

    /** RTL lines whose reported width exceeds the box: not checkable under Robolectric, to be checked on a device. */
    fun rtlWidthUnverified(r: androidx.compose.ui.text.TextLayoutResult): Boolean =
        (0 until r.lineCount).any { rtl(r, it) && lineExtent(r, it) > r.size.width + 1f }

    /** Line breaks inside a word, for scripts that separate words with spaces (no hyphenation is enabled in the app). */
    fun brokenWords(r: androidx.compose.ui.text.TextLayoutResult): List<String> {
        val raw = r.layoutInput.text.text
        return (0 until r.lineCount - 1).mapNotNull { i ->
            val end = r.getLineEnd(i)
            if (end in 1 until raw.length && wordChar(raw[end - 1]) && wordChar(raw[end]) &&
                raw.substring(maxOf(0, end - 3), minOf(raw.length, end + 3)).any { it.isLetter() && Character.UnicodeScript.of(it.code) in SPACED })
                raw.substring(maxOf(0, end - 8), minOf(raw.length, end + 8)).replace('\n', ' ')
            else null
        }
    }

    /**
     * Text layout problems on the current screen (unmerged semantics tree, on-screen nodes only): words broken across
     * lines and lines wider than their box without an ellipsis.
     */
    fun textIssues(compose: androidx.compose.ui.test.junit4.ComposeTestRule, width: Int, height: Int): List<String> {
        val win = androidx.compose.ui.geometry.Rect(0f, 0f, width.toFloat(), height.toFloat())
        val out = mutableListOf<String>()
        fun visit(n: androidx.compose.ui.semantics.SemanticsNode) {
            val c = n.config
            if (c.contains(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult) && !n.boundsInWindow.isEmpty && n.boundsInWindow.overlaps(win)) {
                val results = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
                c[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action?.invoke(results)
                results.firstOrNull()?.let { r ->
                    val b = n.boundsInWindow
                    val at = "@${b.left.toInt()},${b.top.toInt()},${b.right.toInt()},${b.bottom.toInt()}"
                    brokenWords(r).forEach { out += "WordBroken: $it $at" }
                    val ell = r.lineCount > 0 && r.isLineEllipsized(r.lineCount - 1)
                    val widest = (0 until r.lineCount).maxOfOrNull { lineExtent(r, it) } ?: 0f
                    if (!ell && lineTooWide(r))
                        out += "TextClipped: ${r.layoutInput.text.text.take(40)} line=${"%.1f".format(java.util.Locale.ROOT, widest)} box=${r.size.width} $at"
                }
            }
            n.children.forEach { visit(it) }
        }
        compose.onAllNodes(androidx.compose.ui.test.isRoot(), useUnmergedTree = true).fetchSemanticsNodes().forEach { visit(it) }
        return out
    }

    /** The "4 left" moment: 9 of 12 chairs and the table back, one sign missing, the key task still open. */
    fun seed(ctx: Context, graph: AppGraph): Pair<String, JobState> = runBlocking {
        ShadowStatFs.registerStats(ctx.filesDir, 1_000_000, 900_000, 900_000)
        ShadowStatFs.registerStats(ctx.cacheDir, 1_000_000, 900_000, 900_000)
        graph.settings.setExampleSeeded(true)
        val id = ExampleSeeder(graph).seed()
        val s0 = graph.repo.load(id)!!.state
        val chairs = s0.liveItems.first { it.number == 1 }.id
        val signs = s0.liveItems.first { it.number == 2 }.id
        val table = s0.liveItems.first { it.number == 3 }.id
        val key = s0.liveItems.first { it.kind == ItemKind.TASK }.id
        suspend fun run(cmd: (Engine, JobState) -> Outcome) { check(graph.repo.execute(id) { e, d -> cmd(e, d.state) } == null) }
        run { e, s -> e.setReturnedExactly(s, chairs, 9) }
        run { e, s -> e.returnAll(s, table) }
        run { e, s -> e.returnOne(s, signs) }
        run { e, s -> e.block(s, signs, 1, ctx.getString(R.string.example_sign_reason)) }
        val state = graph.repo.observe(id).value!!.state
        check(Queries.summary(state).left == 4) { "store seed must read 4 left" }
        check(key.isNotEmpty())
        id to state
    }

    /**
     * Copies the whole window through PixelCopy (Robolectric renders it with the hardware renderer when
     * robolectric.pixelCopyRenderMode=hardware). captureToImage() waits for a redraw that never comes under the paused looper.
     */
    fun pixelCopy(activity: ComponentActivity): Bitmap {
        val decor = activity.window.decorView
        val out = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
        var result = -1
        PixelCopy.request(activity.window, out, { result = it }, Handler(Looper.getMainLooper()))
        shadowOf(Looper.getMainLooper()).idle()
        check(result == PixelCopy.SUCCESS) { "PixelCopy failed: $result" }
        return out
    }
}
