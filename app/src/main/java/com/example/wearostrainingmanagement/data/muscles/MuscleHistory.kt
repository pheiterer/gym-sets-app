package com.example.wearostrainingmanagement.data.muscles

import java.time.LocalDate

/**
 * One day a muscle was trained. Sets are stored in halves because a muscle
 * worked as a secondary target counts as half a set. Zero means it was
 * marked by hand without sets.
 */
data class DayLog(val date: LocalDate, val halfSets: Int)

/** Every day a muscle was trained, newest first, at most one entry per day. */
data class MuscleHistory(val days: List<DayLog> = emptyList()) {

    val last: LocalDate? get() = days.firstOrNull()?.date

    fun isTrainedOn(day: LocalDate): Boolean = days.any { it.date == day }

    /** Half sets done from [from] to [to], both inclusive. */
    fun halfSetsBetween(from: LocalDate, to: LocalDate): Int =
        days.filter { it.date in from..to }.sumOf { it.halfSets }

    /**
     * Marks [today] by hand, or undoes today entirely, sets included, so the
     * previous date shows again.
     */
    fun toggle(today: LocalDate): MuscleHistory =
        if (isTrainedOn(today)) copy(days = days.filterNot { it.date == today })
        else withDay(DayLog(today, 0))

    /** Adds [halfSets] to [today], creating the day if needed. */
    fun add(today: LocalDate, halfSets: Int): MuscleHistory {
        val existing = days.firstOrNull { it.date == today }?.halfSets ?: 0
        return withDay(DayLog(today, existing + halfSets))
    }

    private fun withDay(day: DayLog): MuscleHistory = copy(
        days = (days.filterNot { it.date == day.date } + day)
            .sortedByDescending { it.date }
            .take(MAX_DAYS)
    )

    companion object {
        /** Keeps storage small; well over a year of training for one muscle. */
        const val MAX_DAYS = 200
    }
}

/** The muscles a block of sets is for: one primary, any number of secondaries. */
data class MuscleTargets(
    val primary: MuscleGroup,
    val secondary: Set<MuscleGroup> = emptySet(),
) {
    init {
        require(primary !in secondary) { "Primary muscle can't also be secondary" }
    }

    /** Primary muscles get full sets, secondary ones half. */
    fun halfSetsFor(sets: Int): Map<MuscleGroup, Int> =
        mapOf(primary to sets * 2) + secondary.associateWith { sets }
}
