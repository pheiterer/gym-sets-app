package com.example.wearostrainingmanagement.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.wearostrainingmanagement.data.muscles.BodyRegion
import com.example.wearostrainingmanagement.data.muscles.MuscleGroup
import com.example.wearostrainingmanagement.data.muscles.MuscleRepository
import com.example.wearostrainingmanagement.data.muscles.SharedPrefsMuscleRepository
import com.example.wearostrainingmanagement.data.muscles.TrainingRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate

data class MuscleUiState(
    val today: LocalDate,
    val records: Map<MuscleGroup, TrainingRecord>,
) {
    fun recordOf(group: MuscleGroup): TrainingRecord = records[group] ?: TrainingRecord()

    val trainedToday: List<MuscleGroup>
        get() = MuscleGroup.entries.filter { recordOf(it).isTrainedOn(today) }

    fun trainedTodayIn(region: BodyRegion): Int = trainedToday.count { it.region == region }
}

class MuscleViewModel(
    private val repository: MuscleRepository,
    private val clock: () -> LocalDate = LocalDate::now,
) : ViewModel() {

    private val _state = MutableStateFlow(MuscleUiState(clock(), repository.load()))
    val state: StateFlow<MuscleUiState> = _state.asStateFlow()

    /** Picks up a new day if the app stayed open past midnight. */
    fun refreshToday() {
        _state.update { it.copy(today = clock()) }
    }

    fun toggle(group: MuscleGroup) {
        val today = clock()
        _state.update { current ->
            val updated = current.recordOf(group).toggle(today)
            repository.save(group, updated)
            MuscleUiState(today, current.records + (group to updated))
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { MuscleViewModel(SharedPrefsMuscleRepository(this[APPLICATION_KEY]!!)) }
        }
    }
}
