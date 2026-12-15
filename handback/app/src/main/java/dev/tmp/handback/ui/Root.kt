package dev.tmp.handback.ui

import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tmp.handback.AppGraph
import dev.tmp.handback.data.MotionMode
import dev.tmp.handback.ui.screens.CheckScreen
import dev.tmp.handback.ui.screens.CloseScreen
import dev.tmp.handback.ui.screens.HelpScreen
import dev.tmp.handback.ui.screens.HomeScreen
import dev.tmp.handback.ui.screens.ImportScreen
import dev.tmp.handback.ui.screens.ItemScreen
import dev.tmp.handback.ui.screens.JobScreen
import dev.tmp.handback.ui.screens.LicensesScreen
import dev.tmp.handback.ui.screens.NewJobScreen
import dev.tmp.handback.ui.screens.OverviewScreen
import dev.tmp.handback.ui.screens.PickJobScreen
import dev.tmp.handback.ui.screens.PrivacyEditScreen
import dev.tmp.handback.ui.screens.PrivacyPolicyScreen
import dev.tmp.handback.ui.screens.SettingsScreen
import dev.tmp.handback.ui.theme.HandbackTheme

@Composable
fun systemReducedMotion(): Boolean {
    val cr = LocalContext.current.contentResolver
    return remember { Settings.Global.getFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

@Composable
fun HandbackRoot(graph: AppGraph, start: Route? = null) {
    CompositionLocalProvider(LocalGraph provides graph) {
        val app = appViewModel(graph)
        val settings by app.settings.collectAsStateWithLifecycle()
        val s = settings ?: return@CompositionLocalProvider
        val reduce = s.motion == MotionMode.REDUCE || systemReducedMotion()
        HandbackTheme(s.theme, s.evening, reduce) {
            val nav = rememberNavigator()
            if (start != null && nav.stack.size == 1 && nav.current == Route.Home && start != Route.Home) nav.go(start)
            BackHandler(enabled = nav.canGoBack) { nav.back() }
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                AnimatedContent(
                    targetState = nav.current,
                    transitionSpec = { if (reduce) fadeIn(tween(0)) togetherWith fadeOut(tween(0)) else fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
                    label = "nav",
                ) { route ->
                    Box(Modifier.fillMaxSize()) {
                        when (route) {
                            Route.Home -> HomeScreen(app, nav)
                            Route.PickJob -> PickJobScreen(app, nav)
                            is Route.NewJob -> NewJobScreen(app, nav, route)
                            is Route.Job -> JobScreen(app, nav, route)
                            is Route.Item -> ItemScreen(nav, route)
                            is Route.Overview -> OverviewScreen(app, nav, route)
                            is Route.Close -> CloseScreen(app, nav, route)
                            is Route.Privacy -> PrivacyEditScreen(nav, route)
                            is Route.Check -> CheckScreen(nav, route)
                            is Route.ImportFile -> ImportScreen(app, nav, route)
                            Route.Settings -> SettingsScreen(app, nav)
                            Route.Help -> HelpScreen(nav)
                            Route.PrivacyPolicy -> PrivacyPolicyScreen(nav)
                            Route.Licenses -> LicensesScreen(nav)
                        }
                    }
                }
            }
        }
    }
}
