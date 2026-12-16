package dev.tmp.handback.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.util.LruCache
import dev.tmp.handback.domain.detect.AutoAlign
import dev.tmp.handback.domain.detect.AutoCompare
import dev.tmp.handback.domain.detect.Box
import dev.tmp.handback.domain.detect.ChangeMap
import dev.tmp.handback.domain.detect.Detection
import dev.tmp.handback.domain.detect.Gray
import dev.tmp.handback.domain.detect.Merge
import dev.tmp.handback.domain.detect.Proposal
import dev.tmp.handback.domain.detect.Proposals
import dev.tmp.handback.domain.detect.Tiling
import dev.tmp.handback.domain.model.JobState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.tensorflow.lite.Interpreter
import java.io.Closeable
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

/**
 * On-device object detector (EfficientDet-Lite2, COCO classes) run through LiteRT. The model ships in the APK and
 * runs on the CPU; the app has no internet permission, so nothing can leave the phone.
 */
class Detector(context: Context) : Closeable {
    private val interpreter: Interpreter
    private val labels: List<String>
    private val size: Int
    private val input: ByteBuffer
    private val outBoxes: Int; private val outClasses: Int; private val outScores: Int; private val outCount: Int
    private val max: Int

    init {
        val fd = context.assets.openFd(MODEL)
        val model = FileInputStream(fd.fileDescriptor).use { it.channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength) }
        interpreter = Interpreter(model, Interpreter.Options().setNumThreads(Runtime.getRuntime().availableProcessors().coerceIn(1, 4)))
        labels = context.assets.open(LABELS).bufferedReader().readLines().map { it.trim() }
        size = interpreter.getInputTensor(0).shape()[1]
        input = ByteBuffer.allocateDirect(size * size * 3).order(ByteOrder.nativeOrder())
        // Output order differs between exports; go by name suffix (":3" boxes, ":2" classes, ":1" scores, ":0" count), else by shape.
        val outs = (0 until interpreter.outputTensorCount).map { interpreter.getOutputTensor(it) }
        fun byName(suffix: String) = outs.indexOfFirst { it.name().endsWith(suffix) }
        outBoxes = byName(":3").takeIf { it >= 0 } ?: outs.indexOfFirst { it.shape().size == 3 }
        outClasses = byName(":2").takeIf { it >= 0 } ?: 1
        outScores = byName(":1").takeIf { it >= 0 } ?: 2
        outCount = byName(":0").takeIf { it >= 0 } ?: 3
        max = outs[outBoxes].shape()[1]
    }

    /** Whole image plus overlapping tiles ([Tiling]), merged ([Merge]). [bmp] is the upright photo. */
    fun detect(bmp: Bitmap): List<Detection> {
        val tiles = Tiling.tiles(bmp.width, bmp.height)
        val raw = tiles.flatMap { t -> once(bmp, t).map { d -> d.copy(box = d.box.inTile(t)) } }
        return Merge.merge(raw, tiles)
    }

    private fun once(src: Bitmap, tile: Box): List<Detection> {
        val r = Rect((tile.l * src.width).toInt(), (tile.t * src.height).toInt(), (tile.r * src.width).toInt(), (tile.b * src.height).toInt())
        val scaled = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        Canvas(scaled).drawBitmap(src, r, Rect(0, 0, size, size), Paint(Paint.FILTER_BITMAP_FLAG))
        val px = IntArray(size * size)
        scaled.getPixels(px, 0, size, 0, 0, size, size)
        scaled.recycle()
        input.rewind()
        for (c in px) { input.put((c shr 16 and 255).toByte()); input.put((c shr 8 and 255).toByte()); input.put((c and 255).toByte()) }
        input.rewind()
        val boxes = Array(1) { Array(max) { FloatArray(4) } }
        val classes = Array(1) { FloatArray(max) }
        val scores = Array(1) { FloatArray(max) }
        val count = FloatArray(1)
        interpreter.runForMultipleInputsOutputs(arrayOf(input), mapOf(outBoxes to boxes, outClasses to classes, outScores to scores, outCount to count))
        val n = count[0].toInt().coerceIn(0, max)
        return (0 until n).mapNotNull { i ->
            val label = labels.getOrNull(classes[0][i].toInt()) ?: return@mapNotNull null
            val b = boxes[0][i] // ymin, xmin, ymax, xmax
            Detection(label, scores[0][i].toDouble(), Box(b[1].toDouble(), b[0].toDouble(), b[3].toDouble(), b[2].toDouble()))
        }
    }

    override fun close() = interpreter.close()

    companion object {
        const val MODEL = "models/efficientdet_lite2.tflite"
        const val LABELS = "models/coco_labels.txt"
    }
}

/**
 * Glue between photos, the detector and the pure suggestion logic in the domain. One analysis at a time;
 * results are cached per photo so reopening a sheet is instant.
 */
class Assist(private val app: Context, private val photos: PhotoStore) {
    private val lock = Mutex()
    private var detector: Detector? = null
    private var failed = false
    private val dets = LruCache<String, List<Detection>>(24)

    /** False when the native runtime can't load (very old or unusual devices, JVM tests). */
    suspend fun available(): Boolean = lock.withLock { withContext(Dispatchers.Default) { load() != null } }

    private fun load(): Detector? {
        if (failed) return null
        detector?.let { return it }
        return try { Detector(app).also { detector = it } } catch (t: Throwable) { failed = true; null }
    }

    suspend fun detections(photoId: String): List<Detection>? = lock.withLock {
        dets.get(photoId)?.let { return@withLock it }
        withContext(Dispatchers.Default) {
            val d = load() ?: return@withContext null
            val bmp = photos.bitmapBlocking(photoId, 1600) ?: return@withContext null
            d.detect(bmp).also { dets.put(photoId, it) }
        }
    }

    suspend fun proposals(photoId: String): List<Proposal>? = detections(photoId)?.let { Proposals.of(it) }

    data class Analysis(val align: AutoAlign.Result?, val report: AutoCompare.Report?, val detectorAvailable: Boolean)

    /** Aligns the after photo with the angle's reference photo and builds suggestions. */
    suspend fun analyse(state: JobState, viewId: String, afterPhotoId: String): Analysis {
        val view = state.views[viewId] ?: return Analysis(null, null, false)
        val refId = view.current.photo.photoId
        val refDets = detections(refId)
        val afterDets = detections(afterPhotoId)
        return withContext(Dispatchers.Default) {
            val ref = gray(refId); val after = gray(afterPhotoId)
            if (ref == null || after == null) return@withContext Analysis(null, null, refDets != null)
            val al = AutoAlign.align(ref, after, refDets.orEmpty(), afterDets.orEmpty())
                ?: return@withContext Analysis(null, null, refDets != null)
            val map = ChangeMap.of(ref, after, al.refToAfter)
            Analysis(al, AutoCompare.compare(state, viewId, al.refToAfter, afterDets.orEmpty(), map, refDets.orEmpty()), refDets != null)
        }
    }

    private fun gray(photoId: String): Gray? {
        val bmp = photos.bitmapBlocking(photoId, 800) ?: return null
        val w = 400; val h = (bmp.height.toLong() * w / bmp.width).toInt().coerceAtLeast(1)
        val s = Bitmap.createScaledBitmap(bmp, w, h, true)
        val px = IntArray(w * h)
        s.getPixels(px, 0, w, 0, 0, w, h)
        if (s !== bmp) s.recycle()
        return Gray(w, h, FloatArray(w * h) { i -> val c = px[i]; (0.299f * (c shr 16 and 255) + 0.587f * (c shr 8 and 255) + 0.114f * (c and 255)) / 255f })
    }
}
