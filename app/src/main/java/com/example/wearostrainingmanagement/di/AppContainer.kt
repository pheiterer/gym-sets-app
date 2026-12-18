package com.example.wearostrainingmanagement.di

import android.content.Context
import com.example.wearostrainingmanagement.data.muscles.MuscleRepository
import com.example.wearostrainingmanagement.data.muscles.SharedPrefsMuscleStore
import com.example.wearostrainingmanagement.data.workout.SharedPrefsWorkoutStatusStore
import com.example.wearostrainingmanagement.data.workout.WorkoutStatusRepository
import com.example.wearostrainingmanagement.tile.SurfaceUpdates

/** App-wide dependencies, created once and shared by screens and services. */
class AppContainer(context: Context) {
    val muscleRepository: MuscleRepository by lazy {
        MuscleRepository(SharedPrefsMuscleStore(context))
    }

    /** Timer status for the tile and complication; redraws them on every change. */
    val workoutStatusRepository: WorkoutStatusRepository by lazy {
        WorkoutStatusRepository(SharedPrefsWorkoutStatusStore(context)) {
            SurfaceUpdates.request(context)
        }
    }
}
