package com.example.wearostrainingmanagement.data.muscles

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FakeMuscleStore(
    initial: Map<MuscleGroup, MuscleHistory> = emptyMap(),
    var savedPlan: DailyPlan? = null,
) : MuscleStore {
    val saved = initial.toMutableMap()
    override fun load() = saved.toMap()
    override fun save(group: MuscleGroup, history: MuscleHistory) {
        saved[group] = history
    }
    override fun loadPlan() = savedPlan
    override fun savePlan(plan: DailyPlan) {
        savedPlan = plan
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

    @Test
    fun `planning today saves the plan with today's date`() {
        val store = FakeMuscleStore()
        val repository = MuscleRepository(store) { today }

        repository.planToday(listOf(MuscleGroup.BACK, MuscleGroup.BICEPS, MuscleGroup.BACK))

        val expected = DailyPlan(today, listOf(MuscleGroup.BACK, MuscleGroup.BICEPS))
        assertEquals(expected, store.savedPlan)
        assertEquals(expected, repository.plan.value)
    }

    @Test
    fun `the saved plan is loaded at start and replaced by a new one`() {
        val yesterday = DailyPlan(today.minusDays(1), listOf(MuscleGroup.QUADS))
        val repository = MuscleRepository(FakeMuscleStore(savedPlan = yesterday)) { today }
        assertEquals(yesterday, repository.plan.value)

        repository.planToday(emptyList())
        assertEquals(DailyPlan(today, emptyList()), repository.plan.value)
    }

    @Test
    fun `reload picks up changes made behind the repository`() {
        val store = FakeMuscleStore()
        val repository = MuscleRepository(store) { today }
        store.savedPlan = DailyPlan(today, listOf(MuscleGroup.ABS))
        store.saved[MuscleGroup.ABS] = MuscleHistory().add(today, 2)

        repository.reload()

        assertEquals(store.savedPlan, repository.plan.value)
        assertEquals(store.saved, repository.histories.value)
    }
}
