package com.example.wearostrainingmanagement.data.session

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * One gym visit. It is made of blocks (a run of N sets with rests); the first
 * block of the day starts it and later blocks join it.
 *
 * Times are wall-clock millis.
 */
data class WorkoutSession(
    val startedAt: Long,
    /** When the last block ended, or null while the first block is still going. */
    val lastBlockEndedAt: Long?,
    val blockInProgress: Boolean,
)

/** Keeps the open session across process death, so a later launch can close it. */
interface SessionStore {
    fun load(): WorkoutSession?
    fun save(session: WorkoutSession?)
}

/** The exercise recorded by the system (Health Services on the watch). */
interface ExerciseController {
    /** Starts recording. Returns false if it can't (no permission, no support). */
    suspend fun start(): Boolean

    /** Called when a block ends, so the recorded active time stops there. */
    suspend fun pause()

    /** Called when a later block joins the session. */
    suspend fun resume()

    /**
     * Ends the recording. [endTimeMillis] is when the workout really ended
     * (usually the last block's end), which can be in the past.
     */
    suspend fun end(endTimeMillis: Long)
}

/** Wakes the app at [atMillis] to end an idle session, even if it was closed. */
interface IdleAlarm {
    fun schedule(atMillis: Long)
    fun cancel()
}

/**
 * Session rules, kept free of Android so they can be tested with a fake clock:
 *
 * - a block starts a session if none is open, otherwise it joins the open one;
 * - [idleTimeoutMillis] after a block ends with no new block, the session ends
 *   at that block's end time;
 * - a session left open by a killed process is ended at its last block's end
 *   the next time the process starts ([recoverStaleSession]).
 */
class WorkoutSessionTracker(
    private val store: SessionStore,
    private val exercise: ExerciseController,
    private val alarm: IdleAlarm,
    private val clock: () -> Long = System::currentTimeMillis,
    val idleTimeoutMillis: Long = DEFAULT_IDLE_TIMEOUT_MILLIS,
) {
    private val mutex = Mutex()
    private var recovered = false

    private val _session = MutableStateFlow<WorkoutSession?>(null)

    /** The open session of this process, or null. */
    val session: StateFlow<WorkoutSession?> = _session.asStateFlow()

    /**
     * Ends a session this tracker didn't open: one saved by an earlier process
     * that was killed before it could end it. Runs once; every other call
     * runs it first too, so the order of calls at startup doesn't matter.
     */
    suspend fun recoverStaleSession() = mutex.withLock { recoverIfNeeded() }

    /** A block started. Returns true if it is part of a session. */
    suspend fun onBlockStarted(): Boolean = mutex.withLock {
        recoverIfNeeded()
        var current = _session.value
        if (current != null && isIdleExpired(current)) {
            // The alarm hasn't fired yet (it is inexact), but the old visit is over.
            endLocked(current, current.lastBlockEndedAt!!)
            current = null
        }
        when {
            current == null -> {
                if (!exercise.start()) return@withLock false
                update(WorkoutSession(startedAt = clock(), lastBlockEndedAt = null, blockInProgress = true))
            }
            !current.blockInProgress -> {
                exercise.resume()
                update(current.copy(blockInProgress = true))
            }
            // Already in a block: nothing changes.
        }
        alarm.cancel()
        true
    }

    /** A block ended: all sets done, stopped early, or the app was closed mid-block. */
    suspend fun onBlockEnded() = mutex.withLock {
        recoverIfNeeded()
        val current = _session.value ?: return@withLock
        if (!current.blockInProgress) return@withLock
        exercise.pause()
        val now = clock()
        update(current.copy(lastBlockEndedAt = now, blockInProgress = false))
        alarm.schedule(now + idleTimeoutMillis)
    }

    /** The user ended the workout. */
    suspend fun endSession() = mutex.withLock {
        recoverIfNeeded()
        val current = _session.value ?: return@withLock
        val endAt = if (current.blockInProgress) clock() else current.lastBlockEndedAt ?: clock()
        endLocked(current, endAt)
    }

    /**
     * Ends the session if it has been idle for [idleTimeoutMillis]. If it is
     * idle but not due yet, re-arms the alarm. Returns true if it ended.
     */
    suspend fun endIfIdle(): Boolean = mutex.withLock {
        recoverIfNeeded()
        val current = _session.value ?: return@withLock false
        val endedAt = current.lastBlockEndedAt
        if (current.blockInProgress || endedAt == null) return@withLock false
        if (isIdleExpired(current)) {
            endLocked(current, endedAt)
            true
        } else {
            alarm.schedule(endedAt + idleTimeoutMillis)
            false
        }
    }

    /** When the open session will end on its own, or null if it won't. */
    fun idleDeadline(): Long? {
        val current = _session.value ?: return null
        if (current.blockInProgress) return null
        return current.lastBlockEndedAt?.plus(idleTimeoutMillis)
    }

    private suspend fun recoverIfNeeded() {
        if (recovered) return
        recovered = true
        val stale = store.load() ?: return
        // Only one process can have written it, and it is gone.
        endLocked(stale, stale.lastBlockEndedAt ?: stale.startedAt)
    }

    private fun isIdleExpired(session: WorkoutSession): Boolean {
        val endedAt = session.lastBlockEndedAt ?: return false
        return !session.blockInProgress && clock() - endedAt >= idleTimeoutMillis
    }

    private suspend fun endLocked(session: WorkoutSession, endAt: Long) {
        exercise.end(endAt.coerceAtLeast(session.startedAt))
        alarm.cancel()
        update(null)
    }

    private fun update(session: WorkoutSession?) {
        store.save(session)
        _session.value = session
    }

    companion object {
        const val DEFAULT_IDLE_TIMEOUT_MILLIS = 20 * 60 * 1000L
    }
}
