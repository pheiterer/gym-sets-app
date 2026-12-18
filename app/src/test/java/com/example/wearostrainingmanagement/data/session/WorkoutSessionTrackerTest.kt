package com.example.wearostrainingmanagement.data.session

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutSessionTrackerTest {

    private class FakeStore(var saved: WorkoutSession? = null) : SessionStore {
        override fun load() = saved
        override fun save(session: WorkoutSession?) {
            saved = session
        }
    }

    private class FakeExercise(var canStart: Boolean = true) : ExerciseController {
        val calls = mutableListOf<String>()
        val endTimes = mutableListOf<Long>()
        override suspend fun start(): Boolean {
            calls += "start"
            return canStart
        }
        override suspend fun pause() { calls += "pause" }
        override suspend fun resume() { calls += "resume" }
        override suspend fun end(endTimeMillis: Long) {
            calls += "end"
            endTimes += endTimeMillis
        }
    }

    private class FakeAlarm : IdleAlarm {
        var scheduledAt: Long? = null
        override fun schedule(atMillis: Long) { scheduledAt = atMillis }
        override fun cancel() { scheduledAt = null }
    }

    private var now = 1_000_000L
    private val store = FakeStore()
    private val exercise = FakeExercise()
    private val alarm = FakeAlarm()
    private val minute = 60_000L
    private val timeout = 20 * minute

    private fun tracker(store: SessionStore = this.store) =
        WorkoutSessionTracker(store, exercise, alarm, clock = { now }, idleTimeoutMillis = timeout)

    @Test
    fun `first block starts the exercise and a session`() = runTest {
        val tracker = tracker()

        assertTrue(tracker.onBlockStarted())

        assertEquals(listOf("start"), exercise.calls)
        assertEquals(WorkoutSession(now, null, blockInProgress = true), tracker.session.value)
        assertEquals(tracker.session.value, store.saved)
    }

    @Test
    fun `ending a block pauses the exercise and arms the idle alarm`() = runTest {
        val tracker = tracker()
        tracker.onBlockStarted()
        now += 5 * minute

        tracker.onBlockEnded()

        assertEquals(listOf("start", "pause"), exercise.calls)
        assertEquals(now, tracker.session.value?.lastBlockEndedAt)
        assertFalse(tracker.session.value!!.blockInProgress)
        assertEquals(now + timeout, alarm.scheduledAt)
        assertEquals(now + timeout, tracker.idleDeadline())
    }

    @Test
    fun `a later block joins the open session`() = runTest {
        val tracker = tracker()
        val start = now
        tracker.onBlockStarted()
        now += 5 * minute
        tracker.onBlockEnded()
        now += 19 * minute

        assertTrue(tracker.onBlockStarted())

        assertEquals(listOf("start", "pause", "resume"), exercise.calls)
        assertEquals(start, tracker.session.value?.startedAt)
        assertTrue(tracker.session.value!!.blockInProgress)
        assertNull(alarm.scheduledAt)
        assertNull(tracker.idleDeadline())
    }

    @Test
    fun `idle check before the timeout keeps the session and re-arms the alarm`() = runTest {
        val tracker = tracker()
        tracker.onBlockStarted()
        tracker.onBlockEnded()
        val blockEnd = now
        alarm.cancel()
        now += timeout - 1

        assertFalse(tracker.endIfIdle())

        assertTrue(tracker.session.value != null)
        assertEquals(blockEnd + timeout, alarm.scheduledAt)
    }

    @Test
    fun `idle for 20 minutes ends the session at the last block's end`() = runTest {
        val tracker = tracker()
        tracker.onBlockStarted()
        now += 5 * minute
        tracker.onBlockEnded()
        val blockEnd = now
        now += timeout

        assertTrue(tracker.endIfIdle())

        assertEquals(listOf(blockEnd), exercise.endTimes)
        assertNull(tracker.session.value)
        assertNull(store.saved)
        assertNull(alarm.scheduledAt)
    }

    @Test
    fun `a late alarm still ends at the last block's end`() = runTest {
        val tracker = tracker()
        tracker.onBlockStarted()
        tracker.onBlockEnded()
        val blockEnd = now
        now += 3 * timeout

        tracker.endIfIdle()

        assertEquals(listOf(blockEnd), exercise.endTimes)
    }

    @Test
    fun `idle check does nothing while a block runs`() = runTest {
        val tracker = tracker()
        tracker.onBlockStarted()
        now += 2 * timeout

        assertFalse(tracker.endIfIdle())
        assertTrue(tracker.session.value!!.blockInProgress)
    }

    @Test
    fun `a block after the timeout ends the old session and starts a new one`() = runTest {
        val tracker = tracker()
        tracker.onBlockStarted()
        tracker.onBlockEnded()
        val blockEnd = now
        now += timeout + minute

        assertTrue(tracker.onBlockStarted())

        assertEquals(listOf("start", "pause", "end", "start"), exercise.calls)
        assertEquals(listOf(blockEnd), exercise.endTimes)
        assertEquals(now, tracker.session.value?.startedAt)
    }

    @Test
    fun `ending the workout after a block uses the block's end`() = runTest {
        val tracker = tracker()
        tracker.onBlockStarted()
        now += 5 * minute
        tracker.onBlockEnded()
        val blockEnd = now
        now += minute

        tracker.endSession()

        assertEquals(listOf(blockEnd), exercise.endTimes)
        assertNull(tracker.session.value)
        assertNull(alarm.scheduledAt)
    }

    @Test
    fun `ending the workout mid-block uses now`() = runTest {
        val tracker = tracker()
        tracker.onBlockStarted()
        now += 5 * minute

        tracker.endSession()

        assertEquals(listOf(now), exercise.endTimes)
    }

    @Test
    fun `no session when the exercise can't start`() = runTest {
        exercise.canStart = false
        val tracker = tracker()

        assertFalse(tracker.onBlockStarted())
        tracker.onBlockEnded()
        tracker.endSession()

        assertNull(tracker.session.value)
        assertEquals(listOf("start"), exercise.calls)
        assertNull(alarm.scheduledAt)
    }

    @Test
    fun `block end and idle check without a session do nothing`() = runTest {
        val tracker = tracker()

        tracker.onBlockEnded()
        assertFalse(tracker.endIfIdle())

        assertTrue(exercise.calls.isEmpty())
    }

    @Test
    fun `a session left by a killed process is ended at its last block's end`() = runTest {
        val blockEnd = now - 3 * minute
        val stale = FakeStore(WorkoutSession(now - 30 * minute, blockEnd, blockInProgress = false))
        val tracker = tracker(stale)

        tracker.recoverStaleSession()

        assertEquals(listOf("end"), exercise.calls)
        assertEquals(listOf(blockEnd), exercise.endTimes)
        assertNull(stale.saved)
        assertNull(tracker.session.value)
    }

    @Test
    fun `recovery runs once, before the first block of the new process`() = runTest {
        val blockEnd = now - 3 * minute
        val stale = FakeStore(WorkoutSession(now - 30 * minute, blockEnd, blockInProgress = false))
        val tracker = tracker(stale)

        tracker.onBlockStarted()
        tracker.recoverStaleSession()

        assertEquals(listOf("end", "start"), exercise.calls)
        assertEquals(now, tracker.session.value?.startedAt)
    }

    @Test
    fun `a stale session killed in its first block ends at its start`() = runTest {
        val startedAt = now - 10 * minute
        val stale = FakeStore(WorkoutSession(startedAt, null, blockInProgress = true))

        tracker(stale).recoverStaleSession()

        assertEquals(listOf(startedAt), exercise.endTimes)
    }
}
