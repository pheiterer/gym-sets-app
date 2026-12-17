package com.example.wearostrainingmanagement.data.muscles

import java.time.LocalDate

/**
 * When a muscle group was last trained. [previous] is kept so that unmarking
 * a group on the same day restores the date it had before.
 */
data class TrainingRecord(
    val last: LocalDate? = null,
    val previous: LocalDate? = null,
) {
    fun isTrainedOn(day: LocalDate): Boolean = last == day

    /** Marks the group as trained on [today], or undoes today's mark. */
    fun toggle(today: LocalDate): TrainingRecord =
        if (last == today) TrainingRecord(last = previous, previous = null)
        else TrainingRecord(last = today, previous = last)
}
