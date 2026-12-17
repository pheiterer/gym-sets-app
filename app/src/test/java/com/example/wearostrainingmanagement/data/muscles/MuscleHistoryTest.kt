package com.example.wearostrainingmanagement.data.muscles

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MuscleHistoryTest {

    private val today = LocalDate.of(2026, 12, 17)

    @Test
    fun `adding sets on the same day accumulates them`() {
        val history = MuscleHistory().add(today, 6).add(today, 3)
        assertEquals(listOf(DayLog(today, 9)), history.days)
    }

    @Test
    fun `days stay newest first`() {
        val history = MuscleHistory()
            .add(today.minusDays(5), 4)
            .add(today, 2)
            .add(today.minusDays(2), 2)
        assertEquals(
            listOf(today, today.minusDays(2), today.minusDays(5)),
            history.days.map { it.date }
        )
        assertEquals(today, history.last)
    }

    @Test
    fun `toggle marks today by hand and undoing restores the previous date`() {
        val lastWeek = today.minusDays(7)
        val history = MuscleHistory().add(lastWeek, 6)

        val marked = history.toggle(today)
        assertTrue(marked.isTrainedOn(today))
        assertEquals(DayLog(today, 0), marked.days.first())

        val undone = marked.toggle(today)
        assertFalse(undone.isTrainedOn(today))
        assertEquals(lastWeek, undone.last)
    }

    @Test
    fun `undoing today also removes its sets`() {
        val history = MuscleHistory().add(today, 6).toggle(today)
        assertTrue(history.days.isEmpty())
    }

    @Test
    fun `sums half sets in a date range`() {
        val history = MuscleHistory()
            .add(today, 6)
            .add(today.minusDays(6), 3)
            .add(today.minusDays(7), 8)
        assertEquals(9, history.halfSetsBetween(today.minusDays(6), today))
    }

    @Test
    fun `keeps at most MAX_DAYS days`() {
        var history = MuscleHistory()
        repeat(MuscleHistory.MAX_DAYS + 5) { history = history.add(today.minusDays(it.toLong()), 2) }
        assertEquals(MuscleHistory.MAX_DAYS, history.days.size)
        assertEquals(today, history.last)
    }

    @Test
    fun `primary gets full sets and secondary half`() {
        val targets = MuscleTargets(MuscleGroup.CHEST, setOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS))
        assertEquals(
            mapOf(MuscleGroup.CHEST to 8, MuscleGroup.TRICEPS to 4, MuscleGroup.SHOULDERS to 4),
            targets.halfSetsFor(4)
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `primary can't also be secondary`() {
        MuscleTargets(MuscleGroup.CHEST, setOf(MuscleGroup.CHEST))
    }
}
