package dev.tmp.handback.data

import dev.tmp.handback.AppGraph
import dev.tmp.handback.R
import dev.tmp.handback.domain.engine.CommandResult
import dev.tmp.handback.domain.engine.Engine
import dev.tmp.handback.domain.engine.Outcome
import dev.tmp.handback.domain.event.Event
import dev.tmp.handback.domain.event.ItemField
import dev.tmp.handback.domain.model.ItemKind
import dev.tmp.handback.domain.model.JobKind
import dev.tmp.handback.domain.model.JobState
import dev.tmp.handback.domain.model.LandmarkPair
import dev.tmp.handback.domain.model.NRect
import dev.tmp.handback.domain.model.PhotoRef
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.UUID

/** Accumulates the events of several engine commands into one creation. Fails fast on a domain error. */
class Chain(var state: JobState) {
    val events = ArrayList<Event>()
    fun step(o: Outcome): Chain {
        when (o) {
            is Outcome.Ok -> { state = o.result.state; events += o.result.events }
            is Outcome.Err -> throw IllegalStateException(o.error.toString())
        }
        return this
    }
    fun result(): Outcome = Outcome.Ok(CommandResult(state, events))
}

/**
 * Seeds the editable example hall from the bundled synthetic photos (no people, addresses or branding).
 * Positions come from the renderer's ground truth (assets/example/objects.json). Text uses the current
 * app language. Re-seeding creates a new example job; it never modifies an existing one.
 */
class ExampleSeeder(private val graph: AppGraph) {

    data class Pt(val x: Double, val y: Double)

    /**
     * Visible objects and landmarks of one image from objects.json (schema handback.example.objects/1):
     * `images[]` entries with `file`, `objects[]` and `landmarks[]`, each with `id`, normalized `x`/`y` (null when
     * out of frame or absent) and `visible`. Hidden or absent things are left out, so no pin lands on a wall.
     */
    private fun objects(image: String): Map<String, Pt> {
        val text = runCatching { graph.app.assets.open("example/objects.json").bufferedReader().use { it.readText() } }.getOrNull() ?: return emptyMap()
        val root = runCatching { Json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return emptyMap()
        val img = (root["images"] as? JsonArray)?.firstOrNull { (it as? JsonObject)?.get("file")?.jsonPrimitive?.contentOrNull == image } as? JsonObject
            ?: return emptyMap()
        val out = LinkedHashMap<String, Pt>()
        for (key in listOf("objects", "landmarks")) {
            for (el in (img[key] as? JsonArray).orEmpty()) {
                val o = el as? JsonObject ?: continue
                val id = o["id"]?.jsonPrimitive?.contentOrNull ?: continue
                val x = o["x"]?.jsonPrimitive?.doubleOrNull ?: continue
                val y = o["y"]?.jsonPrimitive?.doubleOrNull ?: continue
                val visible = o["visible"]?.jsonPrimitive?.booleanOrNull ?: false
                if (visible && x in 0.0..1.0 && y in 0.0..1.0) out[id] = Pt(x, y)
            }
        }
        return out
    }

    private suspend fun photo(name: String): PhotoRef? =
        (runCatching { graph.photos.importStream { graph.app.assets.open("example/$name") } }.getOrNull() as? PhotoStore.Imported.Ok)?.ref

    private fun region(points: List<Pt>, pad: Double): NRect? {
        if (points.isEmpty()) return null
        val l = (points.minOf { it.x } - pad).coerceIn(0.0, 1.0); val r = (points.maxOf { it.x } + pad).coerceIn(0.0, 1.0)
        val t = (points.minOf { it.y } - pad).coerceIn(0.0, 1.0); val b = (points.maxOf { it.y } + pad).coerceIn(0.0, 1.0)
        return if (l < r && t < b) NRect(l, t, r, b) else null
    }

    private fun centre(points: List<Pt>) = Pt(points.sumOf { it.x } / points.size, points.sumOf { it.y } / points.size)

    suspend fun seed(): String {
        val r = graph.app.resources
        val stage = photo("hall-stage.jpg")
        val entrance = photo("hall-entrance.jpg")
        val after = photo("hall-stage-after.jpg")
        val stageObj = objects("hall-stage.jpg")
        val entranceObj = objects("hall-entrance.jpg")
        val afterObj = objects("hall-stage-after.jpg")

        val job = graph.repo.createJob(r.getString(R.string.example_title), JobKind.JOB) { e: Engine, s0 ->
            val c = Chain(s0)
            val room = UUID.randomUUID().toString(); val zone = UUID.randomUUID().toString()
            c.step(e.addRoom(c.state, r.getString(R.string.example_room), room))
            c.step(e.addZone(c.state, room, r.getString(R.string.example_zone_seating), zone))
            val vStage = UUID.randomUUID().toString(); val vEntrance = UUID.randomUUID().toString()
            if (stage != null) c.step(e.addView(c.state, room, null, r.getString(R.string.angle_from_stage), stage, vStage))
            if (entrance != null) c.step(e.addView(c.state, room, null, r.getString(R.string.angle_facing_entrance), entrance, vEntrance))

            val chairs = UUID.randomUUID().toString(); val signs = UUID.randomUUID().toString(); val table = UUID.randomUUID().toString()
            fun chairPts(m: Map<String, Pt>) = (1..12).mapNotNull { m["chair-$it"] }
            val stageChairs = chairPts(stageObj)
            val chairPin = if (stage != null && stageChairs.isNotEmpty()) centre(stageChairs).let { p ->
                Engine.Pin(vStage, p.x, p.y, region(stageChairs, 0.03))
            } else null
            c.step(e.addItem(c.state, r.getString(R.string.example_chairs), ItemKind.PHYSICAL, 12, room, zone, r.getString(R.string.example_chairs_dest), chairPin, chairs))
            val entranceChairs = chairPts(entranceObj)
            if (entrance != null && entranceChairs.isNotEmpty()) centre(entranceChairs).let { p ->
                c.step(e.pinExisting(c.state, chairs, Engine.Pin(vEntrance, p.x, p.y, region(entranceChairs, 0.03))))
            }
            val signPin = (stageObj["sign-entrance"] ?: stageObj["sign-stage"])?.takeIf { stage != null }?.let { Engine.Pin(vStage, it.x, it.y) }
            c.step(e.addItem(c.state, r.getString(R.string.example_signs), ItemKind.PHYSICAL, 2, room, null, r.getString(R.string.example_signs_dest), signPin, signs))
            (entranceObj["sign-stage"] ?: entranceObj["sign-entrance"])?.takeIf { entrance != null }?.let {
                c.step(e.pinExisting(c.state, signs, Engine.Pin(vEntrance, it.x, it.y)))
            }
            val tablePin = stageObj["table"]?.takeIf { stage != null }?.let { Engine.Pin(vStage, it.x, it.y) }
            c.step(e.addItem(c.state, r.getString(R.string.example_table), ItemKind.PHYSICAL, 1, room, null, r.getString(R.string.example_table_dest), tablePin, table))
            c.step(e.addItem(c.state, r.getString(R.string.example_key_task), ItemKind.TASK, 1, null, null, ""))
            c.step(e.edit(c.state, chairs, ItemField.SOURCE_NOTE, r.getString(R.string.example_chairs_now)))

            if (stage != null && after != null) {
                c.step(e.addAfterPhoto(c.state, vStage, after))
                val pairs = (1..4).mapNotNull { k ->
                    val a = stageObj["lm-$k"]; val b = afterObj["lm-$k"]
                    if (a != null && b != null) LandmarkPair(a.x, a.y, b.x, b.y) else null
                }
                if (pairs.size >= 2) c.step(e.setLandmarks(c.state, after.photoId, pairs))
            }
            c.result()
        }
        val id = job.getOrThrow()
        graph.repo.markExample(id)
        return id
    }
}
