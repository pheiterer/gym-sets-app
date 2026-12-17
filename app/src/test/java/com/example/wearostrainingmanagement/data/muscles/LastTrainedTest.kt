package com.example.wearostrainingmanagement.data.muscles

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class LastTrainedTest {

    private val today = LocalDate.of(2026, 12, 17)

    @Test
    fun `buckets dates into short labels`() {
        assertEquals(LastTrained.Never, LastTrained.of(null, today))
        assertEquals(LastTrained.Today, LastTrained.of(today, today))
        assertEquals(LastTrained.Yesterday, LastTrained.of(today.minusDays(1), today))
        assertEquals(LastTrained.DaysAgo(2), LastTrained.of(today.minusDays(2), today))
        assertEquals(LastTrained.DaysAgo(6), LastTrained.of(today.minusDays(6), today))
    }

    @Test
    fun `shows the date after a week`() {
        val date = today.minusDays(7)
        assertEquals(LastTrained.On(date), LastTrained.of(date, today))
    }

    @Test
    fun `shows the date when it is in the future`() {
        val date = today.plusDays(1)
        assertEquals(LastTrained.On(date), LastTrained.of(date, today))
    }

    @Test
    fun `counts days across month and year boundaries`() {
        val newYear = LocalDate.of(2027, 1, 2)
        assertEquals(LastTrained.DaysAgo(3), LastTrained.of(LocalDate.of(2026, 12, 30), newYear))
    }

    @Test
    fun `colors groups by how recently they were trained`() {
        fun recency(daysAgo: Long?) =
            LastTrained.of(daysAgo?.let { today.minusDays(it) }, today).recency

        assertEquals(Recency.FRESH, recency(0))
        assertEquals(Recency.FRESH, recency(1))
        assertEquals(Recency.FRESH, recency(3))
        assertEquals(Recency.DUE, recency(4))
        assertEquals(Recency.DUE, recency(6))
        assertEquals(Recency.OVERDUE, recency(7))
        assertEquals(Recency.OVERDUE, recency(null))
    }
}
