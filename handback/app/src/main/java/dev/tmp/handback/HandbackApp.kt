package dev.tmp.handback

import android.app.Application
import android.content.ComponentCallbacks2
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class HandbackApp : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val graph: AppGraph by lazy { AppGraph(this) }

    override fun onCreate() {
        super.onCreate()
        appScope.launch(Dispatchers.IO) {
            // Leftovers from an interrupted import, capture or export are removed on the next start.
            graph.photos.cleanTemporary(olderThanMs = 60 * 60_000L)
            runCatching { graph.photos.collectGarbage() }
            graph.repo.refreshList()
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) graph.photos.trimMemory()
    }
}
