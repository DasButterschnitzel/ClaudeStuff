package dev.tmp.handback

import android.content.Context
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckPreset
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckResult.AccessibilityCheckResultType
import com.google.android.apps.common.testing.accessibility.framework.Parameters
import com.google.android.apps.common.testing.accessibility.framework.uielement.AccessibilityHierarchyAndroid
import com.google.android.apps.common.testing.accessibility.framework.utils.contrast.BitmapImage
import dev.tmp.handback.ui.HandbackRoot
import dev.tmp.handback.ui.Route
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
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
import java.util.Locale

/**
 * Accessibility evidence from the real Compose UI (Robolectric native graphics, not a device; no TalkBack):
 * every main screen under 200% font, dark theme and the en-XA / ar-XB pseudolocales, each run through
 * Google's Accessibility Test Framework (touch target, contrast against the rendered pixels, labels, clipping...).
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
                findings = atf(activity, bmp!!)
            }
            File(outDir, "$id.png").outputStream().use { bmp!!.compress(Bitmap.CompressFormat.PNG, 100, it) }
            report += id to findings!!
        } finally {
            scenario.close()
        }
    }

    private fun atf(activity: ComponentActivity, shot: Bitmap): JsonArray {
        val root = activity.window.decorView
        val hierarchy = AccessibilityHierarchyAndroid.newBuilder(root).build()
        val params = Parameters().apply { putScreenCapture(BitmapImage(shot)) }
        val checks = AccessibilityCheckPreset.getAccessibilityHierarchyChecksForPreset(AccessibilityCheckPreset.LATEST)
        val elements = hierarchy.activeWindow.allViews.size
        return buildJsonArray {
            add(buildJsonObject { put("elements", elements); put("checks", checks.size) })
            for (check in checks) {
                for (r in check.runCheckOnHierarchy(hierarchy, null, params)) {
                    if (r.type != AccessibilityCheckResultType.ERROR && r.type != AccessibilityCheckResultType.WARNING) continue
                    val el = r.element
                    add(buildJsonObject {
                        put("type", r.type.name)
                        put("check", check.javaClass.simpleName)
                        put("message", r.getMessage(Locale.ENGLISH).toString())
                        if (el != null) {
                            put("class", el.className?.toString() ?: "")
                            put("text", el.text?.toString() ?: "")
                            put("contentDescription", el.contentDescription?.toString() ?: "")
                            el.boundsInScreen?.let { b -> put("bounds", JsonPrimitive("${b.left},${b.top},${b.right},${b.bottom}")) }
                        }
                    })
                }
            }
        }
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
            put("engine", "Accessibility Test Framework 4.1.1, preset LATEST, on Robolectric native graphics (not a device, no TalkBack)")
            put("screens", buildJsonObject { report.forEach { (k, v) -> put(k, v) } })
        }
        File(outRoot, "$name.json").writeText(json.toString())
    }
}
