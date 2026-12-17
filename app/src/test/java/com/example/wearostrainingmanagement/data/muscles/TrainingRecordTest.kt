package com.example.wearostrainingmanagement.data.muscles

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TrainingRecordTest {

    private val today = LocalDate.of(2026, 12, 17)

    @Test
    fun `marking a never trained group records today`() {
        val record = TrainingRecord().toggle(today)

        assertEquals(TrainingRecord(last = today, previous = null), record)
        assertTrue(record.isTrainedOn(today))
    }

    @Test
    fun `marking keeps the old date so it can be restored`() {
        val lastWeek = today.minusDays(7)

        val record = TrainingRecord(last = lastWeek).toggle(today)

        assertEquals(TrainingRecord(last = today, previous = lastWeek), record)
    }

    @Test
    fun `unmarking on the same day restores the previous date`() {
        val lastWeek = today.minusDays(7)

        val record = TrainingRecord(last = lastWeek).toggle(today).toggle(today)

        assertEquals(TrainingRecord(last = lastWeek, previous = null), record)
        assertFalse(record.isTrainedOn(today))
    }

    @Test
    fun `unmarking a group trained for the first time clears it`() {
        val record = TrainingRecord().toggle(today).toggle(today)

        assertEquals(TrainingRecord(), record)
    }

    @Test
    fun `marking again on a later day moves the date forward`() {
        val yesterday = today.minusDays(1)

        val record = TrainingRecord().toggle(yesterday).toggle(today)

        assertEquals(TrainingRecord(last = today, previous = yesterday), record)
    }
}
