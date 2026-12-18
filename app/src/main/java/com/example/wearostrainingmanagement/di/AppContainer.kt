package com.example.wearostrainingmanagement.di

import android.content.Context
import com.example.wearostrainingmanagement.data.muscles.MuscleRepository
import com.example.wearostrainingmanagement.data.muscles.SharedPrefsMuscleStore
import com.example.wearostrainingmanagement.data.workout.SharedPrefsWorkoutStatusStore
import com.example.wearostrainingmanagement.data.workout.WorkoutStatusRepository
import com.example.wearostrainingmanagement.tile.SurfaceUpdates
import com.example.wearostrainingmanagement.data.session.SharedPrefsSessionStore
import com.example.wearostrainingmanagement.data.session.WorkoutSessionTracker
import com.example.wearostrainingmanagement.health.HealthServicesExercise
import com.example.wearostrainingmanagement.service.SessionIdleAlarm
import com.example.wearostrainingmanagement.service.WorkoutSessionService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/** App-wide dependencies, created once and shared by screens and services. */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    /** Outlives screens, for work that must finish after the UI is gone. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val muscleRepository: MuscleRepository by lazy {
        MuscleRepository(SharedPrefsMuscleStore(appContext))
    }

    private val exercise by lazy { HealthServicesExercise(appContext) }

    /** Live heart rate during a block, or null (unknown, or no permission). */
    val heartRateBpm: StateFlow<Int?> get() = exercise.heartRateBpm

    val sessionTracker: WorkoutSessionTracker by lazy {
        WorkoutSessionTracker(
            store = SharedPrefsSessionStore(appContext),
            exercise = exercise,
            alarm = SessionIdleAlarm(appContext),
        ).also { tracker ->
            // Each new session runs in the foreground service until it ends.
            tracker.session
                .map { it != null }
                .distinctUntilChanged()
                .filter { it }
                .onEach { WorkoutSessionService.start(appContext) }
                .launchIn(appScope)
        }
    }

    /**
     * Off in UI tests, so they don't record workouts on the user's watch.
     * The timer works the same either way.
     */
    @Volatile
    var workoutSessionsEnabled = true

    /** Called once per process: closes a session a killed process left open. */
    fun recoverWorkoutSession() {
        appScope.launch { sessionTracker.recoverStaleSession() }
    }

    fun onBlockStarted() {
        if (!workoutSessionsEnabled) return
        appScope.launch { sessionTracker.onBlockStarted() }
    }

    fun onBlockEnded() {
        if (!workoutSessionsEnabled) return
        appScope.launch { sessionTracker.onBlockEnded() }
    }

    fun endWorkout() {
        if (!workoutSessionsEnabled) return
        appScope.launch { sessionTracker.endSession() }
    }

    /** Timer status for the tile and complication; redraws them on every change. */
    val workoutStatusRepository: WorkoutStatusRepository by lazy {
        WorkoutStatusRepository(SharedPrefsWorkoutStatusStore(context)) {
            SurfaceUpdates.request(context)
        }
    }
}
