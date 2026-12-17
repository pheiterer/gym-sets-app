package com.example.wearostrainingmanagement.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.wearostrainingmanagement.appContainer
import com.example.wearostrainingmanagement.data.muscles.BodyRegion
import com.example.wearostrainingmanagement.data.muscles.DailyPlan
import com.example.wearostrainingmanagement.data.muscles.LastTrained
import com.example.wearostrainingmanagement.data.muscles.MuscleGroup
import com.example.wearostrainingmanagement.data.muscles.MuscleHistory
import com.example.wearostrainingmanagement.data.muscles.MuscleRepository
import com.example.wearostrainingmanagement.data.muscles.Recency
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class MuscleUiState(
    val today: LocalDate,
    val histories: Map<MuscleGroup, MuscleHistory>,
    val plan: DailyPlan? = null,
) {
    fun historyOf(group: MuscleGroup): MuscleHistory = histories[group] ?: MuscleHistory()

    fun lastTrained(group: MuscleGroup): LastTrained = LastTrained.of(historyOf(group).last, today)

    val trainedToday: List<MuscleGroup>
        get() = MuscleGroup.entries.filter { historyOf(it).isTrainedOn(today) }

    fun trainedTodayIn(region: BodyRegion): Int = trainedToday.count { it.region == region }

    /** Half sets in the last [VOLUME_DAYS] days, today included. */
    fun weeklyHalfSets(group: MuscleGroup): Int =
        historyOf(group).halfSetsBetween(today.minusDays(VOLUME_DAYS - 1L), today)

    /** Muscles that are due or overdue, longest waiting first. */
    val suggested: List<MuscleGroup>
        get() = MuscleGroup.entries
            .filter { lastTrained(it).recency != Recency.FRESH }
            .sortedBy { historyOf(it).last?.toEpochDay() ?: Long.MIN_VALUE }
            .take(MAX_SUGGESTIONS)

    /** True until the user has answered today's "what will you train" screen. */
    val needsDailyPlan: Boolean get() = plan?.isFor(today) != true

    /** Muscles chosen for today, in the order they were picked. */
    val plannedToday: List<MuscleGroup>
        get() = plan?.takeIf { it.isFor(today) }?.muscles.orEmpty()

    /**
     * Muscles shown first in the main-muscle picker: today's plan when there
     * is one, otherwise the longest-waiting suggestions.
     */
    val pickFirst: List<MuscleGroup>
        get() = plannedToday.ifEmpty { suggested }

    /** Options for the daily plan: overdue first, then due, then fresh; longest waiting first. */
    val planOptions: List<MuscleGroup>
        get() = MuscleGroup.entries.sortedWith(
            compareBy<MuscleGroup> { RECENCY_ORDER.indexOf(lastTrained(it).recency) }
                .thenBy { historyOf(it).last?.toEpochDay() ?: Long.MIN_VALUE }
        )

    companion object {
        private val RECENCY_ORDER = listOf(Recency.OVERDUE, Recency.DUE, Recency.FRESH)
        const val VOLUME_DAYS = 7
        const val MAX_SUGGESTIONS = 2
    }
}

class MuscleViewModel(private val repository: MuscleRepository) : ViewModel() {

    private val today = MutableStateFlow(repository.today())

    val state: StateFlow<MuscleUiState> =
        combine(today, repository.histories, repository.plan, ::MuscleUiState)
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                MuscleUiState(today.value, repository.histories.value, repository.plan.value)
            )

    /** Picks up a new day if the app stayed open past midnight. */
    fun refreshToday() {
        today.value = repository.today()
    }

    /** Saves today's plan; an empty list means "nothing planned", and stops asking today. */
    fun planToday(muscles: List<MuscleGroup>) {
        refreshToday()
        repository.planToday(muscles)
    }

    fun toggle(group: MuscleGroup) {
        repository.toggle(group)
        refreshToday()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                MuscleViewModel(this[APPLICATION_KEY]!!.appContainer.muscleRepository)
            }
        }
    }
}
