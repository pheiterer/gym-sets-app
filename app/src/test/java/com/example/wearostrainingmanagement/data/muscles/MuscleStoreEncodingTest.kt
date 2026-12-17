package com.example.wearostrainingmanagement.data.muscles

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class MuscleStoreEncodingTest {

    @Test
    fun `history survives an encode and decode round trip`() {
        val history = MuscleHistory(
            listOf(DayLog(LocalDate.of(2026, 12, 17), 7), DayLog(LocalDate.of(2026, 12, 10), 0))
        )
        val encoded = SharedPrefsMuscleStore.encode(history)
        assertEquals(history, SharedPrefsMuscleStore.decode(encoded))
    }

    @Test
    fun `decoding skips broken entries`() {
        val decoded = SharedPrefsMuscleStore.decode("20000:4;garbage;x:1;20001:2")
        assertEquals(
            listOf(LocalDate.ofEpochDay(20001), LocalDate.ofEpochDay(20000)),
            decoded.days.map { it.date }
        )
    }

    @Test
    fun `empty or missing value is an empty history`() {
        assertEquals(MuscleHistory(), SharedPrefsMuscleStore.decode(null))
        assertEquals(MuscleHistory(), SharedPrefsMuscleStore.decode(""))
    }
}
