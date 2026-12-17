package com.example.wearostrainingmanagement.presentation

import com.example.wearostrainingmanagement.data.muscles.BodyRegion
import com.example.wearostrainingmanagement.data.muscles.DailyPlan
import com.example.wearostrainingmanagement.data.muscles.FakeMuscleStore
import com.example.wearostrainingmanagement.data.muscles.MuscleGroup
import com.example.wearostrainingmanagement.data.muscles.MuscleHistory
import com.example.wearostrainingmanagement.data.muscles.MuscleRepository
import com.example.wearostrainingmanagement.data.muscles.MuscleTargets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class MuscleViewModelTest {

    private var today = LocalDate.of(2026, 12, 17)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(
        initial: Map<MuscleGroup, MuscleHistory> = emptyMap(),
        plan: DailyPlan? = null,
    ) = MuscleViewModel(MuscleRepository(FakeMuscleStore(initial, plan)) { today })

    @Test
    fun `toggling marks groups for today`() {
        val viewModel = viewModel()

        viewModel.toggle(MuscleGroup.CHEST)
        viewModel.toggle(MuscleGroup.BICEPS)

        val state = viewModel.state.value
        assertEquals(listOf(MuscleGroup.CHEST, MuscleGroup.BICEPS), state.trainedToday)
        assertEquals(2, state.trainedTodayIn(BodyRegion.UPPER))
        assertEquals(0, state.trainedTodayIn(BodyRegion.LOWER))
    }

    @Test
    fun `unmarking restores the previous date`() {
        val lastWeek = today.minusDays(7)
        val viewModel = viewModel(mapOf(MuscleGroup.QUADS to MuscleHistory().add(lastWeek, 6)))

        viewModel.toggle(MuscleGroup.QUADS)
        viewModel.toggle(MuscleGroup.QUADS)

        assertEquals(lastWeek, viewModel.state.value.historyOf(MuscleGroup.QUADS).last)
        assertTrue(viewModel.state.value.trainedToday.isEmpty())
    }

    @Test
    fun `refreshToday moves to the next day after midnight`() {
        val viewModel = viewModel()
        viewModel.toggle(MuscleGroup.CALVES)

        today = today.plusDays(1)
        viewModel.refreshToday()

        assertTrue(viewModel.state.value.trainedToday.isEmpty())
    }

    @Test
    fun `sets recorded elsewhere show up in the state`() {
        val repository = MuscleRepository(FakeMuscleStore()) { today }
        val viewModel = MuscleViewModel(repository)

        repository.recordBlock(MuscleTargets(MuscleGroup.CHEST, setOf(MuscleGroup.TRICEPS)), 3)

        val state = viewModel.state.value
        assertEquals(6, state.weeklyHalfSets(MuscleGroup.CHEST))
        assertEquals(3, state.weeklyHalfSets(MuscleGroup.TRICEPS))
    }

    @Test
    fun `weekly volume covers the last seven days only`() {
        val history = MuscleHistory().add(today.minusDays(6), 4).add(today.minusDays(7), 10)
        val state = viewModel(mapOf(MuscleGroup.BACK to history)).state.value
        assertEquals(4, state.weeklyHalfSets(MuscleGroup.BACK))
    }

    @Test
    fun `suggests never-trained and oldest due muscles first, skipping fresh ones`() {
        val fresh = MuscleHistory().add(today.minusDays(1), 2)
        val due = MuscleHistory().add(today.minusDays(5), 2)
        val old = MuscleHistory().add(today.minusDays(20), 2)
        val histories = MuscleGroup.entries.associateWith { fresh } +
            mapOf(MuscleGroup.BACK to due, MuscleGroup.QUADS to old)
        assertEquals(
            listOf(MuscleGroup.QUADS, MuscleGroup.BACK),
            viewModel(histories).state.value.suggested
        )

        val withNever = histories - MuscleGroup.CALVES
        assertEquals(
            listOf(MuscleGroup.CALVES, MuscleGroup.QUADS),
            viewModel(withNever).state.value.suggested
        )
    }

    @Test
    fun `asks for a plan until one is saved for today`() {
        val viewModel = viewModel(plan = DailyPlan(today.minusDays(1), listOf(MuscleGroup.BACK)))
        assertTrue(viewModel.state.value.needsDailyPlan)
        assertTrue(viewModel.state.value.plannedToday.isEmpty())

        viewModel.planToday(emptyList())
        assertFalse(viewModel.state.value.needsDailyPlan)

        today = today.plusDays(1)
        viewModel.refreshToday()
        assertTrue(viewModel.state.value.needsDailyPlan)
    }

    @Test
    fun `plan options put overdue muscles first, then due, then fresh`() {
        val fresh = MuscleHistory().add(today.minusDays(1), 2)
        val due = MuscleHistory().add(today.minusDays(5), 2)
        val overdue = MuscleHistory().add(today.minusDays(20), 2)
        val histories = MuscleGroup.entries.associateWith { fresh } + mapOf(
            MuscleGroup.CALVES to due,
            MuscleGroup.SHOULDERS to overdue,
            MuscleGroup.QUADS to MuscleHistory(), // never trained
        )

        val options = viewModel(histories).state.value.planOptions

        assertEquals(MuscleGroup.entries.size, options.size)
        assertEquals(
            listOf(MuscleGroup.QUADS, MuscleGroup.SHOULDERS, MuscleGroup.CALVES),
            options.take(3)
        )
        assertEquals(MuscleGroup.CHEST, options[3]) // fresh ones keep their usual order
    }

    @Test
    fun `the picker lists today's plan first instead of suggestions`() {
        val viewModel = viewModel()
        assertEquals(viewModel.state.value.suggested, viewModel.state.value.pickFirst)

        viewModel.planToday(listOf(MuscleGroup.TRICEPS, MuscleGroup.CHEST))

        assertEquals(listOf(MuscleGroup.TRICEPS, MuscleGroup.CHEST), viewModel.state.value.pickFirst)
        assertEquals(listOf(MuscleGroup.TRICEPS, MuscleGroup.CHEST), viewModel.state.value.plannedToday)
    }

    @Test
    fun `an empty or stale plan falls back to suggestions`() {
        val stale = viewModel(plan = DailyPlan(today.minusDays(1), listOf(MuscleGroup.ABS))).state.value
        assertEquals(stale.suggested, stale.pickFirst)

        val skipped = viewModel(plan = DailyPlan(today, emptyList())).state.value
        assertFalse(skipped.needsDailyPlan)
        assertEquals(skipped.suggested, skipped.pickFirst)
    }
}
