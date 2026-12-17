package com.example.wearostrainingmanagement.data.muscles

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FakeMuscleStore(initial: Map<MuscleGroup, MuscleHistory> = emptyMap()) : MuscleStore {
    val saved = initial.toMutableMap()
    override fun load() = saved.toMap()
    override fun save(group: MuscleGroup, history: MuscleHistory) {
        saved[group] = history
    }
}

class MuscleRepositoryTest {

    private val today = LocalDate.of(2026, 12, 17)

    @Test
    fun `recording a block saves sets for every target`() {
        val store = FakeMuscleStore()
        val repository = MuscleRepository(store) { today }

        repository.recordBlock(MuscleTargets(MuscleGroup.CHEST, setOf(MuscleGroup.TRICEPS)), sets = 3)

        assertEquals(listOf(DayLog(today, 6)), store.saved[MuscleGroup.CHEST]?.days)
        assertEquals(listOf(DayLog(today, 3)), store.saved[MuscleGroup.TRICEPS]?.days)
        assertEquals(store.saved, repository.histories.value)
    }

    @Test
    fun `a block with no sets records nothing`() {
        val store = FakeMuscleStore()
        MuscleRepository(store) { today }.recordBlock(MuscleTargets(MuscleGroup.BACK), sets = 0)
        assertTrue(store.saved.isEmpty())
    }

    @Test
    fun `two blocks on the same day add up`() {
        val repository = MuscleRepository(FakeMuscleStore()) { today }
        repository.recordBlock(MuscleTargets(MuscleGroup.BACK), sets = 4)
        repository.recordBlock(MuscleTargets(MuscleGroup.BACK, setOf(MuscleGroup.BICEPS)), sets = 3)

        assertEquals(DayLog(today, 14), repository.histories.value[MuscleGroup.BACK]?.days?.single())
        assertEquals(DayLog(today, 3), repository.histories.value[MuscleGroup.BICEPS]?.days?.single())
    }
}
