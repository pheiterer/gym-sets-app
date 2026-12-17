package com.example.wearostrainingmanagement.presentation

import com.example.wearostrainingmanagement.data.muscles.BodyRegion
import com.example.wearostrainingmanagement.data.muscles.MuscleGroup
import com.example.wearostrainingmanagement.data.muscles.MuscleRepository
import com.example.wearostrainingmanagement.data.muscles.TrainingRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MuscleViewModelTest {

    private class FakeMuscleRepository(
        initial: Map<MuscleGroup, TrainingRecord> = emptyMap()
    ) : MuscleRepository {
        val saved = initial.toMutableMap()
        override fun load() = saved.toMap()
        override fun save(group: MuscleGroup, record: TrainingRecord) {
            saved[group] = record
        }
    }

    private var today = LocalDate.of(2026, 12, 17)

    @Test
    fun `toggling marks groups for today and persists them`() {
        val repository = FakeMuscleRepository()
        val viewModel = MuscleViewModel(repository) { today }

        viewModel.toggle(MuscleGroup.CHEST)
        viewModel.toggle(MuscleGroup.BICEPS)

        val state = viewModel.state.value
        assertEquals(listOf(MuscleGroup.CHEST, MuscleGroup.BICEPS), state.trainedToday)
        assertEquals(2, state.trainedTodayIn(BodyRegion.UPPER))
        assertEquals(0, state.trainedTodayIn(BodyRegion.LOWER))
        assertEquals(today, repository.saved[MuscleGroup.CHEST]?.last)
    }

    @Test
    fun `unmarking restores the stored previous date`() {
        val lastWeek = today.minusDays(7)
        val repository = FakeMuscleRepository(mapOf(MuscleGroup.QUADS to TrainingRecord(last = lastWeek)))
        val viewModel = MuscleViewModel(repository) { today }

        viewModel.toggle(MuscleGroup.QUADS)
        viewModel.toggle(MuscleGroup.QUADS)

        assertEquals(lastWeek, viewModel.state.value.recordOf(MuscleGroup.QUADS).last)
        assertEquals(TrainingRecord(last = lastWeek), repository.saved[MuscleGroup.QUADS])
        assertTrue(viewModel.state.value.trainedToday.isEmpty())
    }

    @Test
    fun `refreshToday moves to the next day after midnight`() {
        val viewModel = MuscleViewModel(FakeMuscleRepository()) { today }
        viewModel.toggle(MuscleGroup.CALVES)

        today = today.plusDays(1)
        viewModel.refreshToday()

        assertTrue(viewModel.state.value.trainedToday.isEmpty())
        assertEquals(
            today.minusDays(1),
            viewModel.state.value.recordOf(MuscleGroup.CALVES).last
        )
    }
}
