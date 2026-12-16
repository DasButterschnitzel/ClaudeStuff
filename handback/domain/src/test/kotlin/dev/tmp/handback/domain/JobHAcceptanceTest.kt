package dev.tmp.handback.domain

import dev.tmp.handback.domain.engine.Applied
import dev.tmp.handback.domain.engine.DomainError
import dev.tmp.handback.domain.engine.Reducer
import dev.tmp.handback.domain.event.EventJson
import dev.tmp.handback.domain.export.HandoffBuilder
import dev.tmp.handback.domain.model.Closure
import dev.tmp.handback.domain.query.JobStatus
import dev.tmp.handback.domain.query.Queries
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Acceptance fixture "Job H" with the exact inputs and expected outputs from the brief. */
class JobHAcceptanceTest {

    @Test
    fun `job H full lifecycle matches the brief`() {
        val j = JobH(); val h = j.h; val e = h.engine
        assertEquals(15, Queries.summary(h.state).unitsRequired)
        // One stable item id across both reference angles.
        assertEquals(setOf(j.stage, j.entrance), h.state.anchorsOf(j.chairs).map { it.viewId }.toSet())

        // 9 chairs and the table returned, one sign blocked, the other pending.
        repeat(5) { h.ok(e.returnOne(h.state, j.chairs)) }
        h.ok(e.setReturnedExactly(h.state, j.chairs, 9))
        h.ok(e.returnAll(h.state, j.table))
        h.ok(e.block(h.state, j.signs, 1, "Missing after the event"))
        Queries.summary(h.state).let {
            assertEquals(10, it.unitsReturned); assertEquals(1, it.unitsBlocked); assertEquals(4, it.unitsPending)
            assertEquals(JobStatus.STILL_OPEN, it.status)
        }
        // Linked views show the same remaining count for the chair item.
        val chairsLeft = h.state.items.getValue(j.chairs).counts.pending
        assertEquals(3, chairsLeft)

        // Return the remaining 3 chairs and the pending sign.
        h.ok(e.returnAll(h.state, j.chairs))
        h.ok(e.returnOne(h.state, j.signs))
        Queries.summary(h.state).let {
            assertEquals(14, it.unitsReturned); assertEquals(1, it.unitsBlocked); assertEquals(0, it.unitsPending)
            assertEquals(JobStatus.READY_WITH_EXCEPTIONS, it.status)
        }

        // Exception closure stays visibly distinct and never turns blocked into returned.
        assertEquals(DomainError.BlockedRemain, h.err(e.closeAllReturned(h.state)))
        assertEquals(DomainError.AcknowledgeMismatch, h.err(e.closeWithExceptions(h.state, emptyList())))
        h.ok(e.closeWithExceptions(h.state, listOf(j.signs)))
        Queries.summary(h.state).let {
            assertEquals(JobStatus.CLOSED_WITH_EXCEPTIONS, it.status)
            assertEquals(14, it.unitsReturned); assertEquals(1, it.unitsBlocked)
        }
        assertEquals(Closure.CLOSED_WITH_EXCEPTIONS, h.state.closure)
        // Exception list export names the sign with its reason.
        HandoffBuilder.build(h.state).exceptions.single().let {
            assertEquals(j.signs, it.itemId); assertEquals(listOf("Missing after the event"), it.blockReasons); assertEquals(false, HandoffBuilder.build(h.state).draft)
        }
        // A closed job refuses count changes until reopened.
        assertEquals(DomainError.JobIsClosed, h.err(e.recover(h.state, j.signs, 1)))

        // Recover the sign to reach 15 of 15.
        h.ok(e.reopen(h.state))
        val recovered = h.ok(e.recover(h.state, j.signs, 1)).events.single()
        Queries.summary(h.state).let { assertEquals(15, it.unitsReturned); assertEquals(0, it.unitsBlocked); assertEquals(JobStatus.READY_ALL_RETURNED, it.status) }
        h.ok(e.closeAllReturned(h.state))

        // Replay the exact same event: retry-safe, 15 stays the maximum.
        val replay = Reducer.apply(h.state, recovered)
        assertIs<Applied.Duplicate>(replay)
        assertEquals(15, Queries.summary(replay.state).unitsReturned)
        assertEquals(15, Queries.summary(Reducer.replay("job-h", h.events + recovered)).unitsReturned)

        // Reopen, undo and restore once more.
        h.ok(e.reopen(h.state))
        h.ok(e.undo(h.state, h.events))          // undoes the reopen → closed again
        assertEquals(Closure.CLOSED_ALL_RETURNED, h.state.closure)
        h.ok(e.undo(h.state, h.events))          // undoes the close → open
        assertEquals(Closure.OPEN, h.state.closure)
        h.ok(e.undo(h.state, h.events))          // undoes the recovery → 14 returned, 1 blocked
        Queries.summary(h.state).let { assertEquals(14, it.unitsReturned); assertEquals(1, it.unitsBlocked) }
        h.ok(e.recover(h.state, j.signs, 1))
        h.ok(e.closeAllReturned(h.state))
        Queries.summary(h.state).let { assertEquals(15, it.unitsReturned); assertEquals(JobStatus.CLOSED_ALL_RETURNED, it.status) }

        // Process restart: serialized log replays to the identical state.
        val restored = Reducer.replay("job-h", h.events.map { EventJson.decode(EventJson.encode(it)) })
        assertEquals(h.state, restored)
    }

    @Test
    fun `counts can never exceed required and the invariant always holds`() {
        val j = JobH(); val h = j.h; val e = h.engine
        assertEquals(DomainError.NotEnough(12, 13), h.err(e.count(h.state, j.chairs, dev.tmp.handback.domain.event.CountOp.RETURN, 13)))
        h.ok(e.block(h.state, j.chairs, 2, "Broken leg"))
        assertEquals(DomainError.NotEnough(10, 11), h.err(e.setReturnedExactly(h.state, j.chairs, 11)))
        // Reducing quantity below the accounted total needs corrections first.
        h.ok(e.setReturnedExactly(h.state, j.chairs, 8))
        assertEquals(DomainError.BelowAccounted(10, 9), h.err(e.setQuantity(h.state, j.chairs, 9)))
        h.ok(e.setReturnedExactly(h.state, j.chairs, 7))
        h.ok(e.setQuantity(h.state, j.chairs, 9))
        for (it in h.state.liveItems) with(it.counts) { assertEquals(required, returned + blocked + pending); assertTrue(pending >= 0) }
    }

    @Test
    fun `empty job never claims completion`() {
        val h = Harness()
        h.ok(h.engine.createJob("empty", "Empty"))
        val s = Queries.summary(h.state)
        assertEquals(JobStatus.EMPTY, s.status)
        assertNull(s.percentReturned)
        assertEquals(DomainError.EmptyJob, h.err(h.engine.closeAllReturned(h.state)))
        assertTrue(HandoffBuilder.build(h.state).draft)
    }

    @Test
    fun `tasks stay separate from physical units`() {
        val j = JobH(); val h = j.h; val e = h.engine
        h.ok(e.addItem(h.state, "Return the key to the host", dev.tmp.handback.domain.model.ItemKind.TASK, 1, j.roomId, null, "", null))
        val s = Queries.summary(h.state)
        assertEquals(15, s.unitsRequired); assertEquals(1, s.tasksTotal); assertEquals(1, s.tasksOpen); assertEquals(16, s.left)
        assertEquals(DomainError.TaskQuantity, h.err(e.addItem(h.state, "Task", dev.tmp.handback.domain.model.ItemKind.TASK, 3, null, null, "", null)))
    }

    @Test
    fun `restore list is outstanding only, sorted by room and zone, show all keeps finished`() {
        val j = JobH(); val h = j.h; val e = h.engine
        val back = h.ok(e.addRoom(h.state, "Backstage")).state.liveRooms.last().id
        val shelf = h.ok(e.addZone(h.state, back, "Shelf")).state.zonesOf(back).single().id
        val first = h.ok(e.addZone(h.state, j.roomId, "Window side")).state.zonesOf(j.roomId).single().id
        h.ok(e.addItem(h.state, "Lamp", dev.tmp.handback.domain.model.ItemKind.PHYSICAL, 1, back, shelf, "", null))
        h.ok(e.edit(h.state, j.table, dev.tmp.handback.domain.event.ItemField.DEST_ZONE, first))
        h.ok(e.returnAll(h.state, j.signs))
        val out = Queries.restoreList(h.state, Queries.Filter.OUTSTANDING).map { it.label }
        assertEquals(listOf("Table", "Chairs", "Lamp"), out)
        assertEquals(4, Queries.restoreList(h.state, Queries.Filter.ALL).size)
    }

    @Test
    fun `undo is validated and compensations are recorded, not deletions`() {
        val j = JobH(); val h = j.h; val e = h.engine
        h.ok(e.returnAll(h.state, j.chairs))
        val before = h.events.size
        h.ok(e.undo(h.state, h.events))
        assertEquals(before + 1, h.events.size)
        assertEquals(0, h.state.items.getValue(j.chairs).counts.returned)
        assertTrue(h.events.last().compensates != null)
    }
}
