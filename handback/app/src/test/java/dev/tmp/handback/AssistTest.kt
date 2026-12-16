package dev.tmp.handback

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import dev.tmp.handback.data.ExampleSeeder
import dev.tmp.handback.domain.detect.AutoCompare
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowStatFs

/**
 * The app side of the automatic comparison on the example hall: stored photos are decoded, turned into grey
 * images and lined up. Robolectric can't load the native detector, which is exactly the fallback path a device
 * takes when the runtime is missing: alignment and change hints must still work, and nothing may crash.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = HandbackApp::class)
class AssistTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun space() {
        ShadowStatFs.registerStats(ctx.filesDir, 1_000_000, 900_000, 900_000)
        ShadowStatFs.registerStats(ctx.cacheDir, 1_000_000, 900_000, 900_000)
    }

    @Test fun alignsTheExampleWithoutTheDetector() = runBlocking {
        val graph = AppGraph(ctx, "assist.db")
        val jobId = ExampleSeeder(graph).seed()
        val s = graph.repo.load(jobId)!!.state
        val after = s.afterPhotos.values.single()
        assertFalse("detector can't load under Robolectric", graph.assist.available())

        val a = graph.assist.analyse(s, after.viewId, after.photo.photoId)
        val al = assertNotNull(a.align).let { a.align!! }
        assertFalse(al.fromObjects)
        // The example's renderer landmarks are stored on the after photo: the automatic fit must agree with them.
        val lm = after.landmarks
        assertTrue(lm.size >= 2)
        val worst = lm.maxOf { p -> val q = al.refToAfter.map(dev.tmp.handback.domain.geometry.Pt(p.refX, p.refY)); kotlin.math.hypot(q.x - p.afterX, q.y - p.afterY) }
        println("assist: score=%.3f scale=%.3f worst landmark=%.4f findings=%s changes=%d".format(
            al.score, al.scale, worst, a.report!!.findings.joinToString { "${s.items[it.itemId]!!.label}:${it.kind}" }, a.report!!.changes.size))
        assertTrue("within 5 % at the wall landmarks", worst < 0.05)
        // Without detector classes only hints come back, never pre-selected count changes.
        assertTrue(a.report!!.findings.none { it.preselect })
        assertTrue(a.report!!.findings.all { it.kind == AutoCompare.Kind.LOOKS_CHANGED || it.kind == AutoCompare.Kind.LOOKS_UNCHANGED })
        assertEquals(null, graph.assist.proposals(s.views[after.viewId]!!.current.photo.photoId))
    }
}
