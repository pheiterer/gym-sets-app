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
    }
}

val Context.appContainer: AppContainer
    get() = (applicationContext as GymSetsApplication).container
