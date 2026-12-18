package com.example.wearostrainingmanagement.di

import android.content.Context
import com.example.wearostrainingmanagement.data.muscles.MuscleRepository
import com.example.wearostrainingmanagement.data.muscles.SharedPrefsMuscleStore

/** App-wide dependencies, created once and shared by screens and services. */
class AppContainer(context: Context) {
    val muscleRepository: MuscleRepository by lazy {
        MuscleRepository(SharedPrefsMuscleStore(context))
    }
}
