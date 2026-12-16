package dev.tmp.handback

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tmp.handback.ui.components.NavLabel
import dev.tmp.handback.ui.components.breaksBetweenWords
import dev.tmp.handback.ui.components.linesFit
import dev.tmp.handback.ui.components.HIcons
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Bottom-navigation labels of every app language on a 360 dp phone: no word broken, no ellipsis at 100 % font. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], application = HandbackApp::class, qualifiers = "w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NavLabelTest {
    @get:Rule val rule = createComposeRule()

    @Test fun labelsFitInEveryLanguage() {
        val res = RuntimeEnvironment.getApplication().resources
        val ids = listOf(R.string.tab_mark, R.string.tab_restore, R.string.tab_compare, R.string.tab_handover)
        val langs = res.assets.locales.filter { it.isNotBlank() }.map { java.util.Locale.forLanguageTag(it) }.distinctBy { it.toLanguageTag() }
        val labels = langs.map { loc ->
            val cfg = android.content.res.Configuration(res.configuration).apply { setLocale(loc) }
            val r = RuntimeEnvironment.getApplication().createConfigurationContext(cfg).resources
            loc.toLanguageTag() to ids.map { r.getString(it) }
        }.distinctBy { it.second }
        val problems = mutableListOf<String>()
        var current by androidx.compose.runtime.mutableStateOf(labels.first().second)
        rule.setContent {
            NavigationBar { current.forEach { l -> NavigationBarItem(selected = false, onClick = {}, icon = { Icon(HIcons.Point, null) }, label = { NavLabel(l) }) } }
        }
        for ((tag, set) in labels) {
            current = set
            rule.waitForIdle()
            for (l in set) {
                val results = mutableListOf<TextLayoutResult>()
                rule.onNodeWithText(l, useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
                val r = results.first()
                val ell = r.lineCount > 0 && r.isLineEllipsized(r.lineCount - 1)
                val size = r.layoutInput.style.fontSize.value
                if (ell || !linesFit(r, r.size.width.toFloat()) || !breaksBetweenWords(l, r)) problems += "$tag '$l' ${size}sp lines=${r.lineCount} ellipsis=$ell"
                else if (size < 12f) println("NAVLABEL $tag '$l' shrunk to ${size}sp, lines=${r.lineCount}")
            }
        }
        println("NAVLABEL checked ${labels.size} label sets")
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }
}
