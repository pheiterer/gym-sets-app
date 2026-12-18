package com.example.wearostrainingmanagement.health

import android.content.Context
import android.util.Log
import androidx.health.services.client.ExerciseUpdateCallback
import androidx.health.services.client.HealthServices
import androidx.health.services.client.clearUpdateCallback
import androidx.health.services.client.data.Availability
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.ExerciseConfig
import androidx.health.services.client.data.ExerciseLapSummary
import androidx.health.services.client.data.ExerciseTrackedStatus
import androidx.health.services.client.data.ExerciseType
import androidx.health.services.client.data.ExerciseUpdate
import androidx.health.services.client.endExercise
import androidx.health.services.client.getCapabilities
import androidx.health.services.client.getCurrentExerciseInfo
import androidx.health.services.client.pauseExercise
import androidx.health.services.client.resumeExercise
import androidx.health.services.client.startExercise
import com.example.wearostrainingmanagement.data.session.ExerciseController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

/**
 * Records the session as a strength-training exercise in Health Services, which
 * owns the heart rate and calories and hands the exercise to the system.
 *
 * Health Services can't end an exercise in the past, so the session pauses the
 * exercise when each block ends: if no block follows, the recorded active time
 * stops at the last block's end even though the end call comes later.
 *
 * Every call swallows Health Services errors: a failed recording must never
 * break the rest timer.
 */
class HealthServicesExercise(context: Context) : ExerciseController {

    private val context = context.applicationContext
    private val client by lazy { HealthServices.getClient(this.context).exerciseClient }

    private val _heartRateBpm = MutableStateFlow<Int?>(null)

    /** Latest heart rate while a block runs; null when unknown or not allowed. */
    val heartRateBpm: StateFlow<Int?> = _heartRateBpm.asStateFlow()

    private val callback = object : ExerciseUpdateCallback {
        override fun onExerciseUpdateReceived(update: ExerciseUpdate) {
            val state = update.exerciseStateInfo.state
            if (state.isEnded || state.isPaused) {
                _heartRateBpm.value = null
                return
            }
            update.latestMetrics.getData(DataType.HEART_RATE_BPM).lastOrNull()?.value
                ?.takeIf { it > 0.0 }
                ?.let { _heartRateBpm.value = it.roundToInt() }
        }

        override fun onAvailabilityChanged(dataType: DataType<*, *>, availability: Availability) = Unit
        override fun onLapSummaryReceived(lapSummary: ExerciseLapSummary) = Unit
        override fun onRegistered() = Unit
        override fun onRegistrationFailed(throwable: Throwable) {
            Log.w(TAG, "Exercise updates unavailable", throwable)
        }
    }

    override suspend fun start(): Boolean = guard("start", default = false) {
        val canReadHeartRate = HealthPermissions.hasHeartRate(context)
        val canTrackActivity = HealthPermissions.hasActivity(context)
        if (!canReadHeartRate && !canTrackActivity) return@guard false

        val capabilities = client.getCapabilities()
        val type = EXERCISE_TYPES.firstOrNull { it in capabilities.supportedExerciseTypes }
            ?: return@guard false
        val supported = capabilities.getExerciseTypeCapabilities(type).supportedDataTypes
        val wanted = buildSet<DataType<*, *>> {
            if (canReadHeartRate) add(DataType.HEART_RATE_BPM)
            if (canTrackActivity) add(DataType.CALORIES_TOTAL)
        }.filterTo(mutableSetOf()) { it in supported }

        client.setUpdateCallback(callback)
        client.startExercise(
            ExerciseConfig.builder(type)
                .setDataTypes(wanted)
                .setIsAutoPauseAndResumeEnabled(false)
                .setIsGpsEnabled(false)
                .build()
        )
        true
    }

    override suspend fun pause() = guard("pause", Unit) {
        _heartRateBpm.value = null
        client.pauseExercise()
        Unit
    }

    override suspend fun resume() = guard("resume", Unit) {
        client.setUpdateCallback(callback)
        client.resumeExercise()
        Unit
    }

    override suspend fun end(endTimeMillis: Long) = guard("end", Unit) {
        _heartRateBpm.value = null
        // After a process restart this app may still own the exercise; only end ours.
        val status = client.getCurrentExerciseInfo().exerciseTrackedStatus
        if (status == ExerciseTrackedStatus.OWNED_EXERCISE_IN_PROGRESS) client.endExercise()
        runCatching { client.clearUpdateCallback(callback) }
        Unit
    }

    private inline fun <T> guard(what: String, default: T, block: () -> T): T =
        try {
            block()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Health Services $what failed", e)
            default
        }

    companion object {
        private const val TAG = "HealthServicesExercise"
        private val EXERCISE_TYPES = listOf(ExerciseType.STRENGTH_TRAINING, ExerciseType.WEIGHTLIFTING)
    }
}
