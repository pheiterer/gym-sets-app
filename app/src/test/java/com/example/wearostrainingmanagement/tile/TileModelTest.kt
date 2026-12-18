package com.example.wearostrainingmanagement.tile

import com.example.wearostrainingmanagement.data.muscles.DailyPlan
import com.example.wearostrainingmanagement.data.muscles.DayLog
import com.example.wearostrainingmanagement.data.muscles.MuscleGroup
import com.example.wearostrainingmanagement.data.muscles.MuscleHistory
import com.example.wearostrainingmanagement.data.muscles.MuscleTargets
import com.example.wearostrainingmanagement.data.muscles.Recency
import com.example.wearostrainingmanagement.data.workout.LastBlock
import com.example.wearostrainingmanagement.data.workout.WorkoutStatus
import com.example.wearostrainingmanagement.presentation.MuscleUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TileModelTest {

    private val today = LocalDate.of(2026, 12, 17)
    private val now = 1_000_000L
    private val chest = MuscleTargets(MuscleGroup.CHEST, setOf(MuscleGroup.TRICEPS))
    private val block = LastBlock(sets = 3, restMillis = 60_000L, targets = chest)

    /** Every muscle trained [daysAgo] days ago, except those listed in [overrides]. */
    private fun muscles(
        daysAgo: Long = 1,
        overrides: Map<MuscleGroup, Long?> = emptyMap(),
        plan: List<MuscleGroup>? = null,
    ) = MuscleUiState(
        today = today,
        histories = MuscleGroup.entries.associateWith { group ->
            val days = if (group in overrides) overrides[group] else daysAgo
            MuscleHistory(listOfNotNull(days?.let { DayLog(today.minusDays(it), 2) }))
        },
        plan = plan?.let { DailyPlan(today, it) },
    )

    @Test
    fun `idle shows today's plan first with its recency`() {
        val model = tileModelOf(
            WorkoutStatus.Idle, block,
            muscles(overrides = mapOf(MuscleGroup.BACK to 5L), plan = listOf(MuscleGroup.BACK)),
            now,
        )
        assertEquals(TileModel.Idle(MuscleGroup.BACK, Recency.DUE, block), model)
    }

    @Test
    fun `idle without a plan shows the longest-waiting suggestion`() {
        val model = tileModelOf(
            WorkoutStatus.Idle, block,
            muscles(overrides = mapOf(MuscleGroup.QUADS to null, MuscleGroup.ABS to 5L)),
            now,
        ) as TileModel.Idle
        assertEquals(MuscleGroup.QUADS, model.muscle)
        assertEquals(Recency.OVERDUE, model.recency)
    }

    @Test
    fun `idle with nothing due and no block shows no muscle and no block`() {
        val model = tileModelOf(WorkoutStatus.Idle, null, muscles(), now)
        assertEquals(TileModel.Idle(null, null, null), model)
    }

    @Test
    fun `running rest counts down to its deadline`() {
        val status = WorkoutStatus.Resting(
            set = 2, totalSets = 3, restMillis = 60_000L, targets = chest,
            deadlineEpochMillis = now + 42_000L, pausedRemainingMillis = 0L,
        )
        val model = tileModelOf(status, block, muscles(), now) as TileModel.Resting
        assertEquals(MuscleGroup.CHEST, model.primary)
        assertEquals(2, model.set)
        assertEquals(3, model.totalSets)
        assertEquals(now + 42_000L, model.deadlineEpochMillis)
        assertEquals(42_000L, model.remainingMillis)
        assertTrue(model.isRunning)
        assertFalse(model.isFinalCountdown)
    }

    @Test
    fun `the last ten seconds of a running rest are the final countdown`() {
        val status = WorkoutStatus.Resting(2, 3, 60_000L, chest, now + 9_000L, 0L)
        val model = tileModelOf(status, block, muscles(), now) as TileModel.Resting
        assertTrue(model.isFinalCountdown)
    }

    @Test
    fun `a running rest past its deadline shows zero`() {
        val status = WorkoutStatus.Resting(2, 3, 60_000L, chest, now - 5_000L, 0L)
        val model = tileModelOf(status, block, muscles(), now) as TileModel.Resting
        assertEquals(0L, model.remainingMillis)
        assertFalse(model.isFinalCountdown)
    }

    @Test
    fun `paused rest keeps its time and is never the final countdown`() {
        val status = WorkoutStatus.Resting(1, 3, 60_000L, null, null, 5_000L)
        val model = tileModelOf(status, block, muscles(), now) as TileModel.Resting
        assertFalse(model.isRunning)
        assertNull(model.primary)
        assertEquals(5_000L, model.remainingMillis)
        assertFalse(model.isFinalCountdown)
    }

    @Test
    fun `completed shows the muscle, sets and the next suggestion that wasn't trained`() {
        val state = muscles(
            overrides = mapOf(MuscleGroup.CHEST to 0L, MuscleGroup.TRICEPS to 0L, MuscleGroup.BACK to 6L),
            plan = listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS, MuscleGroup.BACK),
        )
        val model = tileModelOf(WorkoutStatus.Completed(chest, 3, now - 1_000L), block, state, now)
        assertEquals(
            TileModel.Completed(
                muscle = MuscleGroup.CHEST,
                sets = 3,
                nextSuggestion = MuscleGroup.BACK,
                showUntilEpochMillis = now - 1_000L + TileModel.COMPLETED_SHOW_MILLIS,
                next = TileModel.Idle(MuscleGroup.CHEST, Recency.FRESH, block),
            ),
            model,
        )
    }

    @Test
    fun `completed goes back to idle after a few seconds`() {
        val completedAt = now - TileModel.COMPLETED_SHOW_MILLIS
        val model = tileModelOf(WorkoutStatus.Completed(chest, 3, completedAt), block, muscles(), now)
        assertTrue(model is TileModel.Idle)
    }

    @Test
    fun `blocks read as sets times rest`() {
        assertEquals("3 × 1:00", formatBlock(block))
        assertEquals("4 × 1:30", formatBlock(LastBlock(4, 90_000L, null)))
        assertEquals("0:01", formatRest(1L))
        assertEquals("0:00", formatRest(-5L))
    }
}
