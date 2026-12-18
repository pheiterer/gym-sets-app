package com.example.wearostrainingmanagement.data.workout

import android.content.Context
import android.content.SharedPreferences
import com.example.wearostrainingmanagement.data.muscles.MuscleGroup
import com.example.wearostrainingmanagement.data.muscles.MuscleTargets
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Persists the timer status so the tile can render it while the app is closed. */
interface WorkoutStatusStore {
    fun loadStatus(): WorkoutStatus
    fun saveStatus(status: WorkoutStatus)
    fun loadLastBlock(): LastBlock?
    fun saveLastBlock(block: LastBlock)
}

/**
 * Status of the current block, shared by the timer (which writes it) and the
 * tile and complication (which read it). [onChanged] asks them to redraw.
 */
class WorkoutStatusRepository(
    private val store: WorkoutStatusStore,
    private val onChanged: () -> Unit = {},
) {
    private val _status = MutableStateFlow(store.loadStatus())
    val status: StateFlow<WorkoutStatus> = _status.asStateFlow()

    private val _lastBlock = MutableStateFlow(store.loadLastBlock())
    val lastBlock: StateFlow<LastBlock?> = _lastBlock.asStateFlow()

    fun publish(status: WorkoutStatus) {
        if (status == _status.value) return
        store.saveStatus(status)
        _status.value = status
        onChanged()
    }

    fun saveLastBlock(block: LastBlock) {
        if (block == _lastBlock.value) return
        store.saveLastBlock(block)
        _lastBlock.value = block
        onChanged()
    }

    /** Reads storage again; for tests that rewrite it behind the repository. */
    internal fun reload() {
        _status.value = store.loadStatus()
        _lastBlock.value = store.loadLastBlock()
        onChanged()
    }

    /**
     * The block itself lives in memory, so a new process can't be mid-rest:
     * a saved rest is left over from a process that died. Drop it.
     */
    fun dropRestFromDeadProcess() {
        if (_status.value is WorkoutStatus.Resting) publish(WorkoutStatus.Idle)
    }
}

class SharedPrefsWorkoutStatusStore(context: Context) : WorkoutStatusStore {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun loadStatus(): WorkoutStatus = when (prefs.getString(KEY_PHASE, null)) {
        PHASE_RESTING -> WorkoutStatus.Resting(
            set = prefs.getInt(KEY_SET, 1),
            totalSets = prefs.getInt(KEY_TOTAL_SETS, 1),
            restMillis = prefs.getLong(KEY_REST, 0L),
            targets = decodeTargets(prefs.getString(KEY_TARGETS, null)),
            deadlineEpochMillis = prefs.getLong(KEY_DEADLINE, 0L).takeIf { it > 0L },
            pausedRemainingMillis = prefs.getLong(KEY_PAUSED_REMAINING, 0L),
        )
        PHASE_COMPLETED -> WorkoutStatus.Completed(
            targets = decodeTargets(prefs.getString(KEY_TARGETS, null)),
            sets = prefs.getInt(KEY_TOTAL_SETS, 0),
            atEpochMillis = prefs.getLong(KEY_COMPLETED_AT, 0L),
        )
        else -> WorkoutStatus.Idle
    }

    override fun saveStatus(status: WorkoutStatus) {
        val editor = prefs.edit()
            .remove(KEY_SET).remove(KEY_TOTAL_SETS).remove(KEY_REST).remove(KEY_TARGETS)
            .remove(KEY_DEADLINE).remove(KEY_PAUSED_REMAINING).remove(KEY_COMPLETED_AT)
        when (status) {
            WorkoutStatus.Idle -> editor.putString(KEY_PHASE, PHASE_IDLE)
            is WorkoutStatus.Resting -> editor.putString(KEY_PHASE, PHASE_RESTING)
                .putInt(KEY_SET, status.set)
                .putInt(KEY_TOTAL_SETS, status.totalSets)
                .putLong(KEY_REST, status.restMillis)
                .putString(KEY_TARGETS, encodeTargets(status.targets))
                .putLong(KEY_DEADLINE, status.deadlineEpochMillis ?: 0L)
                .putLong(KEY_PAUSED_REMAINING, status.pausedRemainingMillis)
            is WorkoutStatus.Completed -> editor.putString(KEY_PHASE, PHASE_COMPLETED)
                .putInt(KEY_TOTAL_SETS, status.sets)
                .putString(KEY_TARGETS, encodeTargets(status.targets))
                .putLong(KEY_COMPLETED_AT, status.atEpochMillis)
        }
        // Committed so the tile service, asked to update right after, reads it.
        editor.commit()
    }

    override fun loadLastBlock(): LastBlock? {
        if (!prefs.contains(KEY_LAST_SETS)) return null
        return LastBlock(
            sets = prefs.getInt(KEY_LAST_SETS, 1),
            restMillis = prefs.getLong(KEY_LAST_REST, 0L),
            targets = decodeTargets(prefs.getString(KEY_LAST_TARGETS, null)),
        )
    }

    override fun saveLastBlock(block: LastBlock) {
        prefs.edit()
            .putInt(KEY_LAST_SETS, block.sets)
            .putLong(KEY_LAST_REST, block.restMillis)
            .putString(KEY_LAST_TARGETS, encodeTargets(block.targets))
            .commit()
    }

    internal companion object {
        const val PREFS_NAME = "workout_status"
        private const val KEY_PHASE = "phase"
        private const val KEY_SET = "set"
        private const val KEY_TOTAL_SETS = "totalSets"
        private const val KEY_REST = "rest"
        private const val KEY_TARGETS = "targets"
        private const val KEY_DEADLINE = "deadline"
        private const val KEY_PAUSED_REMAINING = "pausedRemaining"
        private const val KEY_COMPLETED_AT = "completedAt"
        private const val KEY_LAST_SETS = "last.sets"
        private const val KEY_LAST_REST = "last.rest"
        private const val KEY_LAST_TARGETS = "last.targets"
        private const val PHASE_IDLE = "idle"
        private const val PHASE_RESTING = "resting"
        private const val PHASE_COMPLETED = "completed"

        /** "PRIMARY|SECONDARY1,SECONDARY2"; empty for no targets. */
        fun encodeTargets(targets: MuscleTargets?): String =
            targets?.let { t -> t.primary.name + "|" + t.secondary.joinToString(",") { it.name } }
                .orEmpty()

        fun decodeTargets(raw: String?): MuscleTargets? {
            if (raw.isNullOrBlank()) return null
            val parts = raw.split("|")
            val primary = muscleNamed(parts[0]) ?: return null
            val secondary = parts.getOrNull(1).orEmpty().split(",")
                .mapNotNull(::muscleNamed)
                .filter { it != primary }
                .toSet()
            return MuscleTargets(primary, secondary)
        }

        private fun muscleNamed(name: String): MuscleGroup? =
            MuscleGroup.entries.firstOrNull { it.name == name }
    }
}
