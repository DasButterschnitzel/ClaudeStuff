package dev.tmp.handback.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class MotionMode { SYSTEM, REDUCE }
enum class OverviewMode { AUTO, FLAT }

data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    /** Calm high-contrast dark mode with larger controls for restoring in dim rooms. */
    val evening: Boolean = false,
    val motion: MotionMode = MotionMode.SYSTEM,
    val overview: OverviewMode = OverviewMode.AUTO,
    val exampleSeeded: Boolean = false,
)

private val Context.store: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {
    private object K {
        val theme = stringPreferencesKey("theme")
        val evening = booleanPreferencesKey("evening")
        val motion = stringPreferencesKey("motion")
        val overview = stringPreferencesKey("overview")
        val example = booleanPreferencesKey("example_seeded")
    }

    val settings: Flow<AppSettings> = context.store.data.map { p ->
        AppSettings(
            theme = p[K.theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            evening = p[K.evening] ?: false,
            motion = p[K.motion]?.let { runCatching { MotionMode.valueOf(it) }.getOrNull() } ?: MotionMode.SYSTEM,
            overview = p[K.overview]?.let { runCatching { OverviewMode.valueOf(it) }.getOrNull() } ?: OverviewMode.AUTO,
            exampleSeeded = p[K.example] ?: false,
        )
    }

    suspend fun setTheme(v: ThemeMode) = context.store.edit { it[K.theme] = v.name }
    suspend fun setEvening(v: Boolean) = context.store.edit { it[K.evening] = v }
    suspend fun setMotion(v: MotionMode) = context.store.edit { it[K.motion] = v.name }
    suspend fun setOverview(v: OverviewMode) = context.store.edit { it[K.overview] = v.name }
    suspend fun setExampleSeeded(v: Boolean) = context.store.edit { it[K.example] = v }
    suspend fun reset() = context.store.edit { it.clear() }
}
