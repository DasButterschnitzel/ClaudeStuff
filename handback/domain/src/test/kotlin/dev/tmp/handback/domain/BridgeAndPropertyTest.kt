package dev.tmp.handback.domain

import dev.tmp.handback.domain.bridge.BridgeProtocol
import dev.tmp.handback.domain.bridge.BridgeProtocol.Parsed
import dev.tmp.handback.domain.bridge.BridgeProtocol.Reject
import dev.tmp.handback.domain.engine.Outcome
import dev.tmp.handback.domain.engine.Reducer
import dev.tmp.handback.domain.event.CountOp
import dev.tmp.handback.domain.export.Bidi
import dev.tmp.handback.domain.export.HLine
import dev.tmp.handback.domain.export.HandoffBuilder
import dev.tmp.handback.domain.export.HandoffStrings
import dev.tmp.handback.domain.export.TextSummary
import dev.tmp.handback.domain.query.JobStatus
import dev.tmp.handback.domain.query.Queries
import dev.tmp.handback.domain.query.Summary
import org.junit.Test
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class BridgeAndPropertyTest {
    private val origin = "https://appassets.androidplatform.net"
    private val labels = BridgeProtocol.Labels("Done", "left", "blocked")

    @Test
    fun `bridge accepts only well-formed, current, allow-listed messages`() {
        val j = JobH()
        var t = 0L
        val gate = BridgeProtocol.Gate(origin, ratePerSec = 10.0, burst = 5.0) { t }
        val scene = BridgeProtocol.scene(j.h.state, 1, rtl = false, reducedMotion = false, reducedTier = false, dark = false, labels = labels, unplacedName = "Unplaced")
        gate.publish(scene)
        assertEquals(3, scene.tokens.size)
        val ok = gate.accept("""{"v":1,"type":"select","rev":1,"token":"${j.chairs}"}""", origin, true)
        assertIs<Parsed.Ok>(ok)
        fun reason(raw: String, o: String = origin, main: Boolean = true) = (gate.accept(raw, o, main) as Parsed.Rejected).reason
        assertEquals(Reject.BAD_ORIGIN, reason("""{"v":1,"type":"ready","rev":1}""", "https://evil.example"))
        assertEquals(Reject.BAD_ORIGIN, reason("""{"v":1,"type":"ready","rev":1}""", origin, false))
        assertEquals(Reject.UNKNOWN_TOKEN, reason("""{"v":1,"type":"select","rev":1,"token":"00000000-0000-4000-8000-999999999999"}"""))
        assertEquals(Reject.BAD_SHAPE, reason("""{"v":1,"type":"select","rev":1,"token":"${j.chairs}","js":"alert(1)"}"""))
        t += 1_000_000_000L
        assertEquals(Reject.STALE, reason("""{"v":1,"type":"select","rev":2,"token":"${j.chairs}"}"""))
        assertEquals(Reject.UNKNOWN_TYPE, reason("""{"v":1,"type":"eval","rev":1}"""))
        assertEquals(Reject.BAD_VERSION, reason("""{"v":2,"type":"ready","rev":1}"""))
        assertEquals(Reject.BAD_REV, reason("""{"v":1,"type":"ready","rev":1.5}"""))
        t += 1_000_000_000L
        assertEquals(Reject.TOO_LARGE, reason("{" + "\"a\":1,".repeat(200) + "}"))
        assertEquals(Reject.NOT_JSON, reason("[1,2"))
        // Rate limit: burst of 5 then refused.
        t += 10_000_000_000L
        val results = (0 until 8).map { gate.accept("""{"v":1,"type":"ready","rev":1}""", origin, true) }
        assertTrue(results.take(5).all { it is Parsed.Ok }); assertTrue(results.drop(5).all { (it as Parsed.Rejected).reason == Reject.RATE_LIMITED })
        // Revisions only increase.
        kotlin.test.assertFailsWith<IllegalArgumentException> { gate.publish(scene.copy(rev = 1)) }
        // Scene carries no notes, photos or people.
        val json = BridgeProtocol.encode(scene)
        assertFalse(json.contains("p-stage")); assertFalse(json.contains("Under the window"))
        // The page requires the exact key set, version included.
        val keys = kotlinx.serialization.json.Json.parseToJsonElement(json).let { it as kotlinx.serialization.json.JsonObject }.keys
        assertEquals(setOf("v", "rev", "dir", "reducedMotion", "tier", "dark", "zones", "tokens", "labels"), keys)
        assertTrue(json.startsWith("{\"v\":1,"))
    }

    @Test
    fun `random command sequences never break the count invariant and replay is idempotent`() {
        val rnd = Random(42)
        repeat(60) {
            val j = JobH(); val h = j.h; val e = h.engine
            val ids = listOf(j.chairs, j.signs, j.table)
            repeat(80) {
                val id = ids[rnd.nextInt(ids.size)]
                val o: Outcome = when (rnd.nextInt(8)) {
                    0 -> e.returnOne(h.state, id)
                    1 -> e.count(h.state, id, CountOp.entries[rnd.nextInt(CountOp.entries.size)], 1 + rnd.nextInt(4))
                    2 -> e.block(h.state, id, 1 + rnd.nextInt(2), "r")
                    3 -> e.recover(h.state, id, 1)
                    4 -> e.setQuantity(h.state, id, 1 + rnd.nextInt(14))
                    5 -> e.undo(h.state, h.events)
                    6 -> e.setReturnedExactly(h.state, id, rnd.nextInt(14))
                    else -> e.returnAll(h.state, id)
                }
                if (o is Outcome.Ok) { h.state = o.result.state; h.events += o.result.events }
                for (it in h.state.liveItems) with(it.counts) {
                    assertTrue(returned >= 0 && blocked >= 0 && pending >= 0 && returned + blocked + pending == required)
                }
            }
            // Replaying the whole log twice (duplicates) yields the same state.
            val once = Reducer.replay("job-h", h.events)
            val twice = Reducer.replay("job-h", h.events + h.events.shuffled(rnd))
            assertEquals(once, twice)
            assertEquals(h.state, once)
        }
    }

    private object En : HandoffStrings {
        override fun heading(title: String) = "Handback: ${Bidi.isolate(title)}"
        override fun status(status: JobStatus) = status.name
        override fun draftNotice(left: Int) = "DRAFT - $left left"
        override fun totals(s: Summary) = "Returned ${s.unitsReturned} of ${s.unitsRequired}, blocked ${s.unitsBlocked}, left ${s.unitsPending}"
        override fun tasks(s: Summary) = if (s.tasksTotal == 0) null else "Tasks ${s.tasksDone}/${s.tasksTotal}"
        override fun room(name: String?) = "Room: ${name ?: "-"}"
        override fun zone(name: String) = "Zone: $name"
        override fun line(l: HLine) = "[${if (l.pending == 0) "x" else " "}] #${l.number} ${l.label} ${l.returned}/${l.required}"
        override fun destination(note: String) = "goes: $note"
        override fun nowAt(note: String) = "now: $note"
        override fun inBox(note: String) = "box: $note"
        override fun blocked(l: HLine) = "#${l.number} blocked ${l.blocked}: ${l.blockReasons.joinToString()}"
        override fun note(text: String) = "note: $text"
        override fun exceptionsHeading() = "Exceptions"
        override fun hostReviewHeading() = "For the host"
        override fun footer() = "Made with Handback. Not a legal record."
    }

    @Test
    fun `text summary is complete, privacy-first and marks drafts`() {
        val j = JobH(); val h = j.h; val e = h.engine
        h.ok(e.setReturnedExactly(h.state, j.chairs, 9)); h.ok(e.returnAll(h.state, j.table)); h.ok(e.block(h.state, j.signs, 1, "Missing"))
        h.ok(e.addNote(h.state, j.chairs, "Private phone 0170", private = true))
        val text = TextSummary.format(HandoffBuilder.build(h.state), En)
        assertTrue(text.contains("DRAFT - 4 left")); assertTrue(text.contains("#1 Chairs 9/12")); assertTrue(text.contains("#2 blocked 1: Missing"))
        assertFalse(text.contains("0170")); assertFalse(text.contains("p-stage"))
        assertEquals(JobStatus.STILL_OPEN, Queries.summary(h.state).status)
    }

    @Test
    fun `bidi isolation only where right-to-left text is involved`() {
        assertEquals("Hall", Bidi.isolate("Hall"))
        assertEquals("\u2068Hall\u2069", Bidi.isolate("Hall", rtlContext = true))
        assertEquals("\u2068\u05D0\u05D5\u05DC\u05DD 2\u2069", Bidi.isolate("\u05D0\u05D5\u05DC\u05DD 2"))
        assertEquals("\u2068\u0642\u0627\u0639\u0629\u2069", Bidi.isolate("\u0642\u0627\u0639\u0629"))
    }
}
