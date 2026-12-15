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
