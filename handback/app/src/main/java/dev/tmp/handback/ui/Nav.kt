package dev.tmp.handback.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Every destination. Routes are serialized into saved state so the back stack survives process death. */
@Serializable
sealed interface Route {
    @Serializable data object Home : Route
    @Serializable data object PickJob : Route
    @Serializable data class NewJob(val templateId: String? = null) : Route
    @Serializable data class Job(val jobId: String, val tab: Int = TAB_MARK) : Route
    @Serializable data class Item(val jobId: String, val itemId: String) : Route
    @Serializable data class Overview(val jobId: String) : Route
    @Serializable data class Close(val jobId: String) : Route
    @Serializable data class Privacy(val jobId: String, val photoId: String) : Route
    @Serializable data class Check(val jobId: String) : Route
    @Serializable data class ImportFile(val stagingId: String) : Route
    @Serializable data object Settings : Route
    @Serializable data object Help : Route
    @Serializable data object PrivacyPolicy : Route
    @Serializable data object Licenses : Route

    companion object {
        const val TAB_MARK = 0
        const val TAB_RESTORE = 1
        const val TAB_COMPARE = 2
        const val TAB_HANDOVER = 3
    }
}

class Navigator(val stack: SnapshotStateList<Route>) {
    val current: Route get() = stack.last()
    val canGoBack: Boolean get() = stack.size > 1

    fun go(r: Route) { stack.add(r) }
    fun replace(r: Route) { stack[stack.lastIndex] = r }
    fun back() { if (stack.size > 1) stack.removeAt(stack.lastIndex) }
    fun home() { while (stack.size > 1) stack.removeAt(stack.lastIndex) }
    /** Drops every screen that belongs to a deleted job. */
    fun dropJob(jobId: String) {
        stack.removeAll { r ->
            when (r) {
                is Route.Job -> r.jobId == jobId
                is Route.Item -> r.jobId == jobId
                is Route.Overview -> r.jobId == jobId
                is Route.Close -> r.jobId == jobId
                is Route.Privacy -> r.jobId == jobId
                is Route.Check -> r.jobId == jobId
                else -> false
            }
        }
        if (stack.isEmpty()) stack.add(Route.Home)
    }
}

private val routeJson = Json { classDiscriminator = "r" }

val NavSaver: Saver<SnapshotStateList<Route>, List<String>> = Saver(
    save = { list -> list.map { routeJson.encodeToString(Route.serializer(), it) } },
    restore = { saved ->
        mutableStateListOf<Route>().apply {
            saved.forEach { s -> runCatching { routeJson.decodeFromString(Route.serializer(), s) }.getOrNull()?.let(::add) }
            if (isEmpty()) add(Route.Home)
        }
    },
)

@Composable
fun rememberNavigator(): Navigator {
    val stack = rememberSaveable(saver = NavSaver) { mutableStateListOf<Route>(Route.Home) }
    return Navigator(stack)
}
