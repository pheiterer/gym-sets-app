package com.example.wearostrainingmanagement.data.muscles

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** How long ago a group was trained, bucketed for a short label on the watch. */
sealed interface LastTrained {
    data object Never : LastTrained
    data object Today : LastTrained
    data object Yesterday : LastTrained
    data class DaysAgo(val days: Int) : LastTrained
    data class On(val date: LocalDate) : LastTrained

    /** Traffic-light bucket used to color each group. */
    val recency: Recency
        get() = when (this) {
            Today, Yesterday -> Recency.FRESH
            is DaysAgo -> if (days <= FRESH_DAYS) Recency.FRESH else Recency.DUE
            Never, is On -> Recency.OVERDUE
        }

    companion object {
        /** Up to this many days we say "N days ago"; beyond it we show the date. */
        const val MAX_DAYS_AGO = 6

        /** Trained within this many days counts as fresh. */
        const val FRESH_DAYS = 3

        fun of(last: LocalDate?, today: LocalDate): LastTrained {
            if (last == null) return Never
            val days = ChronoUnit.DAYS.between(last, today)
            return when {
                days < 0L -> On(last) // clock moved back; just show the date
                days == 0L -> Today
                days == 1L -> Yesterday
                days <= MAX_DAYS_AGO -> DaysAgo(days.toInt())
                else -> On(last)
            }
        }
    }
}

enum class Recency { FRESH, DUE, OVERDUE }
