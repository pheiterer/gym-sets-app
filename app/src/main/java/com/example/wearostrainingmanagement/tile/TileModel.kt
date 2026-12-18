package com.example.wearostrainingmanagement.tile

import com.example.wearostrainingmanagement.data.muscles.MuscleGroup
import com.example.wearostrainingmanagement.data.muscles.Recency
import com.example.wearostrainingmanagement.data.workout.LastBlock
import com.example.wearostrainingmanagement.data.workout.WorkoutStatus
import com.example.wearostrainingmanagement.presentation.MuscleUiState

/** What the tile shows, independent of how it is drawn. */
sealed interface TileModel {

    /** Nothing running: what to train next and a button to repeat the last block. */
    data class Idle(
        val muscle: MuscleGroup?,
        val recency: Recency?,
        val lastBlock: LastBlock?,
    ) : TileModel

    data class Resting(
        val primary: MuscleGroup?,
        val set: Int,
        val totalSets: Int,
        val restMillis: Long,
        /** Wall-clock end of the running rest; null while paused. */
        val deadlineEpochMillis: Long?,
        /** Rest left right now; the renderer counts down from it while running. */
        val remainingMillis: Long,
    ) : TileModel {
        val isRunning: Boolean get() = deadlineEpochMillis != null
        val isFinalCountdown: Boolean
            get() = isRunning && remainingMillis in 1..FINAL_COUNTDOWN_MILLIS
    }

    /** Just finished a block. Shown until [showUntilEpochMillis], then [next]. */
    data class Completed(
        val muscle: MuscleGroup?,
        val sets: Int,
        val nextSuggestion: MuscleGroup?,
        val showUntilEpochMillis: Long,
        val next: Idle,
    ) : TileModel

    companion object {
        const val FINAL_COUNTDOWN_MILLIS = 10_000L
        const val COMPLETED_SHOW_MILLIS = 6_000L
    }
}

/** Maps the app state to what the tile shows at [nowEpochMillis]. */
fun tileModelOf(
    status: WorkoutStatus,
    lastBlock: LastBlock?,
    muscles: MuscleUiState,
    nowEpochMillis: Long,
): TileModel {
    val idle = idleModel(lastBlock, muscles)
    return when (status) {
        WorkoutStatus.Idle -> idle
        is WorkoutStatus.Resting -> TileModel.Resting(
            primary = status.targets?.primary,
            set = status.set,
            totalSets = status.totalSets,
            restMillis = status.restMillis,
            deadlineEpochMillis = status.deadlineEpochMillis,
            remainingMillis = status.remainingMillis(nowEpochMillis),
        )
        is WorkoutStatus.Completed -> {
            val showUntil = status.atEpochMillis + TileModel.COMPLETED_SHOW_MILLIS
            if (nowEpochMillis >= showUntil) idle
            else {
                val trained = status.targets?.let { setOf(it.primary) + it.secondary }.orEmpty()
                TileModel.Completed(
                    muscle = status.targets?.primary,
                    sets = status.sets,
                    nextSuggestion = muscles.pickFirst.firstOrNull { it !in trained },
                    showUntilEpochMillis = showUntil,
                    next = idle,
                )
            }
        }
    }
}

private fun idleModel(lastBlock: LastBlock?, muscles: MuscleUiState): TileModel.Idle {
    val muscle = muscles.pickFirst.firstOrNull()
    return TileModel.Idle(
        muscle = muscle,
        recency = muscle?.let { muscles.lastTrained(it).recency },
        lastBlock = lastBlock,
    )
}

/** "3 × 1:00": sets and rest of a block. */
fun formatBlock(block: LastBlock): String = "${block.sets} × ${formatRest(block.restMillis)}"

/** Rest as m:ss, rounding up to whole seconds like the app's countdown. */
fun formatRest(millis: Long): String {
    val totalSeconds = (millis.coerceAtLeast(0L) + 999L) / 1000L
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}
