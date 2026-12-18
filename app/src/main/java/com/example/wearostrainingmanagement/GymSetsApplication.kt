package com.example.wearostrainingmanagement

import android.app.Application
import android.content.Context
import com.example.wearostrainingmanagement.di.AppContainer

class GymSetsApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        // A rest saved by a process that died can't still be running.
        container.workoutStatusRepository.dropRestFromDeadProcess()
        // A new process means any session saved by the last one was cut short.
        container.recoverWorkoutSession()
    }
}

val Context.appContainer: AppContainer
    get() = (applicationContext as GymSetsApplication).container
