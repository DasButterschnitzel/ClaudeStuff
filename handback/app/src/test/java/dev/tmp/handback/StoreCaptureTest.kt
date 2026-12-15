package dev.tmp.handback

import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import dev.tmp.handback.data.ExampleSeeder
import dev.tmp.handback.domain.engine.Engine
import dev.tmp.handback.domain.engine.Outcome
import dev.tmp.handback.domain.model.ItemKind
import dev.tmp.handback.domain.model.JobState
import dev.tmp.handback.ui.HandbackRoot
import dev.tmp.handback.ui.Route
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowStatFs
import java.io.File

/**
 * Store screenshots rendered from the real app UI with Robolectric native graphics (not a device or emulator).
 * One run per Play locale from -Phandback.captureLocales=en-US,de-DE (default en-US). Output:
 * evidence/raw/<play>/phone-0N.png (1080x1920) and tablet-0N.png (1920x1080).
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(sdk = [35], application = HandbackApp::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StoreCaptureTest(private val play: String) {

    companion object {
        // The parameter factory runs outside the Robolectric sandbox, where org.json is only the android.jar stub.
        private val registry: List<JsonObject> by lazy {
            val f = generateSequence(File("").absoluteFile) { it.parentFile }.map { File(it, "tools/l10n/registry.json") }.first { it.exists() }
            Json.parseToJsonElement(f.readText()).jsonObject.getValue("locales").jsonArray.map { it.jsonObject }
        }

        private fun JsonObject.str(key: String) = getValue(key).jsonPrimitive.content

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun locales(): List<Array<Any>> {
            val raw = System.getProperty("handback.locales").orEmpty().ifBlank { "en-US" }
            val all = registry.map { it.str("play") }
            val wanted = if (raw == "all") all else raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            wanted.forEach { w -> require(w in all) { "unknown Play locale $w" } }
            return wanted.map { arrayOf<Any>(it) }
        }

        fun entry(play: String): JsonObject = registry.first { it.str("play") == play }

        /** Resource qualifier for a Play code, taken from the registry's res dir so shared dirs (es-US -> b+es+419) resolve as on a device. */
        fun qualifier(play: String): String = entry(play).str("res").removePrefix("values").removePrefix("-").ifEmpty { "en-rUS" }
    }

    @get:Rule val compose = createEmptyComposeRule()

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val outDir: File by lazy {
        File(System.getProperty("handback.captureOut") ?: "build/captures", play).apply { mkdirs() }
    }

    /** Qualifier order follows the Android table: locale, layout direction, size, orientation, night mode, density. */
    private fun configure(size: String, density: String) {
        val rtl = entry(play).str("dir") == "rtl"
        RuntimeEnvironment.setQualifiers("${qualifier(play)}${if (rtl) "-ldrtl" else "-ldltr"}-$size-notnight-$density")
    }

    private fun seed(graph: AppGraph): Pair<String, JobState> = runBlocking {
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
        // The "4 left" moment of the promo: 9 of 12 chairs and the table back, one sign missing, the key task still open.
        run { e, s -> e.setReturnedExactly(s, chairs, 9) }
        run { e, s -> e.returnAll(s, table) }
        run { e, s -> e.returnOne(s, signs) }
        run { e, s -> e.block(s, signs, 1, ctx.getString(R.string.example_sign_reason)) }
        val state = graph.repo.observe(id).value!!.state
        check(dev.tmp.handback.domain.query.Queries.summary(state).left == 4) { "store seed must read 4 left" }
        check(key.isNotEmpty())
        id to state
    }

    private fun settle() {
        repeat(6) {
            compose.waitForIdle()
            Thread.sleep(150)
            compose.mainClock.advanceTimeBy(250)
        }
        compose.waitForIdle()
    }

    private fun shot(name: String, start: Route, graph: AppGraph, before: () -> Unit = {}) {
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { it.setContent { HandbackRoot(graph, start) } }
            settle()
            before()
            settle()
            var bmp: Bitmap? = null
            scenario.onActivity { activity -> bmp = pixelCopy(activity) }
            File(outDir, "$name.png").outputStream().use { bmp!!.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } finally {
            scenario.close()
        }
    }

    /**
     * Copies the whole window through PixelCopy (Robolectric renders it with the hardware renderer when
     * robolectric.pixelCopyRenderMode=hardware). captureToImage() waits for a redraw that never comes under the paused looper.
     */
    private fun pixelCopy(activity: ComponentActivity): Bitmap {
        val decor = activity.window.decorView
        val out = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
        var result = -1
        PixelCopy.request(activity.window, out, { result = it }, Handler(Looper.getMainLooper()))
        shadowOf(Looper.getMainLooper()).idle()
        check(result == PixelCopy.SUCCESS) { "PixelCopy failed: $result" }
        return out
    }

    private fun click(res: Int) {
        compose.onNodeWithText(ctx.getString(res), useUnmergedTree = true).performClick()
    }

    @Test fun phone() {
        configure("w360dp-h640dp-port", "xxhdpi")
        val graph = AppGraph(ctx, "capture-phone-$play.db")
        val (id, s) = seed(graph)
        val chairs = s.liveItems.first { it.number == 1 }.id
        val signs = s.liveItems.first { it.number == 2 }.id
        shot("phone-01", Route.Job(id, Route.TAB_RESTORE), graph)
        shot("phone-02", Route.Job(id, Route.TAB_MARK), graph)
        shot("phone-03", Route.Item(id, chairs), graph)
        shot("phone-04", Route.Job(id, Route.TAB_COMPARE), graph) { click(R.string.compare_mode_wipe) }
        shot("phone-05", Route.Item(id, signs), graph)
        shot("phone-06", Route.Job(id, Route.TAB_HANDOVER), graph)
        graph.db.close()
    }

    /**
     * Real app states for the promo beats (-Phandback.capturePromo=true): 4 left -> chairs back -> key task done and
     * the missing sign recovered -> aligned comparison -> closed hand-over. Each state is reached through the engine,
     * exactly as a user's taps would; nothing is drawn into the screens afterwards.
     */
    @Test fun promo() {
        assumeTrue(System.getProperty("handback.capturePromo", "false") == "true")
        configure("w360dp-h640dp-port", "xxhdpi")
        val graph = AppGraph(ctx, "capture-promo-$play.db")
        val (id, s) = seed(graph)
        val chairs = s.liveItems.first { it.number == 1 }.id
        val signs = s.liveItems.first { it.number == 2 }.id
        val key = s.liveItems.first { it.kind == ItemKind.TASK }.id
        fun step(cmd: (Engine, JobState) -> Outcome) = runBlocking { check(graph.repo.execute(id) { e, d -> cmd(e, d.state) } == null) }
        shot("promo-01", Route.Job(id, Route.TAB_RESTORE), graph)
        step { e, st -> e.setReturnedExactly(st, chairs, 12) }
        shot("promo-02", Route.Job(id, Route.TAB_RESTORE), graph)
        step { e, st -> e.returnAll(st, key) }
        step { e, st -> e.recover(st, signs, 1) }
        shot("promo-03", Route.Job(id, Route.TAB_RESTORE), graph)
        shot("promo-04", Route.Job(id, Route.TAB_COMPARE), graph) { click(R.string.compare_mode_wipe) }
        step { e, st -> e.closeAllReturned(st) }
        shot("promo-05", Route.Job(id, Route.TAB_HANDOVER), graph)
        graph.db.close()
    }

    @Test fun tablet() {
        assumeTrue(System.getProperty("handback.captureTablet", "true") == "true")
        configure("w960dp-h540dp-land", "xhdpi")
        val graph = AppGraph(ctx, "capture-tablet-$play.db")
        val (id, _) = seed(graph)
        shot("tablet-01", Route.Job(id, Route.TAB_RESTORE), graph)
        shot("tablet-02", Route.Job(id, Route.TAB_COMPARE), graph)
        // Robolectric has no WebView, so the native overview is captured; the 3D view has its own Chromium evidence.
        runBlocking { graph.settings.setOverview(dev.tmp.handback.data.OverviewMode.FLAT) }
        shot("tablet-03", Route.Overview(id), graph)
        runBlocking { graph.settings.setOverview(dev.tmp.handback.data.OverviewMode.AUTO) }
        shot("tablet-04", Route.Job(id, Route.TAB_HANDOVER), graph)
        graph.db.close()
    }
}
