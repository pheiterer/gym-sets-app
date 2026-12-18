package com.example.wearostrainingmanagement.data.workout

import com.example.wearostrainingmanagement.data.muscles.MuscleTargets

/** The block the user last started, so the tile can start it again in one tap. */
data class LastBlock(
    val sets: Int,
    val restMillis: Long,
    val targets: MuscleTargets?,
)

/**
 * What the timer is doing right now, as seen from outside the app: the tile
 * and the complication. Times are wall-clock epoch millis because the tile
 * renderer counts down against the platform clock.
 */
sealed interface WorkoutStatus {

    data object Idle : WorkoutStatus

    data class Resting(
        val set: Int,
        val totalSets: Int,
        val restMillis: Long,
        val targets: MuscleTargets?,
        /** When the running rest ends; null while paused. */
        val deadlineEpochMillis: Long?,
        /** Rest left when paused; ignored while running. */
        val pausedRemainingMillis: Long,
    ) : WorkoutStatus {
        val isRunning: Boolean get() = deadlineEpochMillis != null

        fun remainingMillis(nowEpochMillis: Long): Long =
            deadlineEpochMillis?.let { (it - nowEpochMillis).coerceAtLeast(0L) }
                ?: pausedRemainingMillis
    }

    data class Completed(
        val targets: MuscleTargets?,
        val sets: Int,
        val atEpochMillis: Long,
    ) : WorkoutStatus
}
