package com.example.wearostrainingmanagement.service

import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.ServiceTestRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimerServiceTest {

    @get:Rule
    val serviceRule = ServiceTestRule()

    @Test
    fun whenTimerStarts_serviceIsInBackground() = runBlocking {
        val intent = Intent(ApplicationProvider.getApplicationContext(), TimerService::class.java)
        val binder = serviceRule.bindService(intent)
        val service = (binder as TimerService.TimerBinder).getService()

        val duration = 10_000L
        service.startTimer(duration)

        val isRunning = service.isTimerRunning.first()
        assertTrue(isRunning)

        val initialTime = service.remainingTimeMillis.first()
        assertTrue(initialTime <= duration)

        kotlinx.coroutines.delay(1100)

        val updatedTime = service.remainingTimeMillis.first()
        assertTrue(updatedTime < initialTime)

        service.stopTimer()
        val stopped = service.isTimerRunning.first()
        assertFalse(stopped)
    }
}
