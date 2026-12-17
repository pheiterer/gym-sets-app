package com.example.wearostrainingmanagement

import android.app.Application
import android.content.Context
import com.example.wearostrainingmanagement.di.AppContainer

class GymSetsApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}

val Context.appContainer: AppContainer
    get() = (applicationContext as GymSetsApplication).container
