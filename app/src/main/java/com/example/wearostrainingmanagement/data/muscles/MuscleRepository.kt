package com.example.wearostrainingmanagement.data.muscles

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate

/**
 * Single source of truth for training history. Screens and the timer both
 * write through here, so whoever reads [histories] always sees the latest.
 */
class MuscleRepository(
    private val store: MuscleStore,
    private val clock: () -> LocalDate = LocalDate::now,
) {
    private val _histories = MutableStateFlow(store.load())
    val histories: StateFlow<Map<MuscleGroup, MuscleHistory>> = _histories.asStateFlow()

    private val _plan = MutableStateFlow(store.loadPlan())

    /** The last saved daily plan; check [DailyPlan.isFor] before using it. */
    val plan: StateFlow<DailyPlan?> = _plan.asStateFlow()

    fun today(): LocalDate = clock()

    /** Saves the muscles planned for today, replacing any earlier plan. */
    fun planToday(muscles: List<MuscleGroup>) {
        val plan = DailyPlan(clock(), muscles.distinct())
        store.savePlan(plan)
        _plan.value = plan
    }

    /** Reads storage again; for tests that rewrite it behind the repository. */
    internal fun reload() {
        _histories.value = store.load()
        _plan.value = store.loadPlan()
    }

    fun toggle(group: MuscleGroup) = update(group) { it.toggle(clock()) }

    /** Records a finished (or interrupted) block. Zero sets records nothing. */
    fun recordBlock(targets: MuscleTargets, sets: Int) {
        if (sets <= 0) return
        val today = clock()
        targets.halfSetsFor(sets).forEach { (group, halfSets) ->
            update(group) { it.add(today, halfSets) }
        }
    }

    private fun update(group: MuscleGroup, change: (MuscleHistory) -> MuscleHistory) {
        _histories.update { current ->
            val updated = change(current[group] ?: MuscleHistory())
            store.save(group, updated)
            current + (group to updated)
        }
    }
}
