package dev.tmp.handback.domain

import dev.tmp.handback.domain.engine.Clock
import dev.tmp.handback.domain.engine.CommandResult
import dev.tmp.handback.domain.engine.Engine
import dev.tmp.handback.domain.engine.IdGen
import dev.tmp.handback.domain.engine.Outcome
import dev.tmp.handback.domain.event.Event
import dev.tmp.handback.domain.model.ItemKind
import dev.tmp.handback.domain.model.JobState
import dev.tmp.handback.domain.model.PhotoRef
import java.io.File

class SeqIds(private var n: Long = 0) : IdGen {
    override fun next(): String = "00000000-0000-4000-8000-%012d".format(++n)
}

class FixedClock(var t: Long = 1_765_800_000_000L) : Clock {
    override fun now(): Long = t.also { t += 1000 }
}

/** Mutable harness that mimics the repository: keeps state and the persisted event list. */
class Harness(val engine: Engine = Engine(SeqIds(), FixedClock())) {
    lateinit var state: JobState
    val events = ArrayList<Event>()

    fun ok(o: Outcome): CommandResult {
        if (o is Outcome.Err) throw AssertionError("expected success, got ${o.error}")
        val r = (o as Outcome.Ok).result
        state = r.state; events += r.events
        return r
    }

    fun err(o: Outcome) = (o as? Outcome.Err)?.error ?: throw AssertionError("expected error, got success")
}

fun fixtureOut(): File = File(System.getProperty("handback.fixtureOut") ?: "build/fixtures").also { it.mkdirs() }

/**
 * Required fixture "Job H": one room, two reference angles, a 12-chair item linked to both angles,
 * two signs and one table. Required units: 15.
 */
class JobH {
    val h = Harness()
    val roomId: String
    val stage: String
    val entrance: String
    val chairs: String
    val signs: String
    val table: String

    init {
        h.ok(h.engine.createJob("job-h", "Job H"))
        roomId = h.ok(h.engine.addRoom(h.state, "Hall")).state.liveRooms.single().id
        stage = h.ok(h.engine.addView(h.state, roomId, null, "From the stage", PhotoRef("p-stage", 4000, 3000))).let { h.state.views.keys.single() }
        entrance = h.ok(h.engine.addView(h.state, roomId, null, "Facing the entrance", PhotoRef("p-entrance", 3000, 4000))).let { h.state.views.keys.first { it != stage } }
        chairs = h.ok(h.engine.addItem(h.state, "Chairs", ItemKind.PHYSICAL, 12, roomId, null, "Under the window", Engine.Pin(stage, 0.25, 0.5))).let { h.state.liveItems.last().id }
        h.ok(h.engine.pinExisting(h.state, chairs, Engine.Pin(entrance, 0.7, 0.4)))
        signs = h.ok(h.engine.addItem(h.state, "Signs", ItemKind.PHYSICAL, 2, roomId, null, "In the cupboard", Engine.Pin(stage, 0.8, 0.2))).let { h.state.liveItems.last().id }
        table = h.ok(h.engine.addItem(h.state, "Table", ItemKind.PHYSICAL, 1, roomId, null, "Back to the host", null)).let { h.state.liveItems.last().id }
    }
}
