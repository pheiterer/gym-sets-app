package com.example.wearostrainingmanagement.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.example.wearostrainingmanagement.R
import com.example.wearostrainingmanagement.presentation.MainActivity
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class TimerService : Service() {

    companion object {
        const val ACTION_TIMER_FINISH = "com.example.wearostrainingmanagement.TIMER_FINISH"
    }

    private val binder = TimerBinder()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var wakeLock: PowerManager.WakeLock? = null

    private val _remainingTimeMillis = MutableStateFlow(0L)
    val remainingTimeMillis = _remainingTimeMillis.asStateFlow()

    private val _isTimerRunning = MutableStateFlow(false)
    val isTimerRunning = _isTimerRunning.asStateFlow()

    private var timerJob: Job? = null

    override fun onBind(intent: Intent?): IBinder = binder

    inner class TimerBinder : Binder() {
        fun getService(): TimerService = this@TimerService
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    fun startTimer(durationMillis: Long) {
        _remainingTimeMillis.value = durationMillis
        _isTimerRunning.value = true
        acquireWakeLock()
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (_remainingTimeMillis.value > 0 && _isTimerRunning.value) {
                delay(100)
                _remainingTimeMillis.value -= 100
                updateNotification()
            }
            if (_remainingTimeMillis.value <= 0) {
                _isTimerRunning.value = false
                val intent = Intent(ACTION_TIMER_FINISH)
                intent.setPackage(packageName)
                sendBroadcast(intent)
            }
        }
        startForeground(1, createNotification())
    }

    fun pauseTimer() {
        _isTimerRunning.value = false
        timerJob?.cancel()
        releaseWakeLock()
        stopForeground(false)
    }

    fun stopTimer() {
        _isTimerRunning.value = false
        timerJob?.cancel()
        _remainingTimeMillis.value = 0
        releaseWakeLock()
        stopForeground(false)
    }

    private fun createNotification(): Notification {
        createNotificationChannel()
        val formatter = DateTimeFormatter.ofPattern("mm:ss")
        val timeText = LocalTime.ofNanoOfDay(_remainingTimeMillis.value * 1_000_000).format(formatter)

        // Create intent to return to the main activity when tapped
        val activityIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, "timer_channel")
            .setContentTitle("Workout Timer")
            .setContentText("Rest time: $timeText")
            .setSmallIcon(R.drawable.ic_fitness_center)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun updateNotification() {
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.notify(1, createNotification())
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            "timer_channel",
            "Timer Service",
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun acquireWakeLock() {
        val powerManager = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "TimerService::Wakelock")
        wakeLock?.acquire(10*60*1000L /*10 minutes*/)
    }

    private fun releaseWakeLock() {
        wakeLock?.release()
        wakeLock = null
    }

    override fun onDestroy() {
        serviceScope.cancel()
        releaseWakeLock()
        super.onDestroy()
    }
}
