package com.example.wearostrainingmanagement.data.muscles

import java.time.LocalDate

/**
 * Muscles the user plans to train on [date], picked on the first open of the
 * day. An empty plan still counts: the user was asked and chose nothing.
 */
data class DailyPlan(val date: LocalDate, val muscles: List<MuscleGroup>) {
    fun isFor(day: LocalDate): Boolean = date == day
}
