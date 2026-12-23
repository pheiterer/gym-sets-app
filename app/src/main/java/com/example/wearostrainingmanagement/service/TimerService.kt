package com.example.wearostrainingmanagement.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import com.example.wearostrainingmanagement.R
import com.example.wearostrainingmanagement.presentation.MainActivity
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class TimerService : Service() {

    companion object {
        private const val TIMER_CHANNEL_ID = "timer_channel"
        private const val COMPLETION_CHANNEL_ID = "completion_channel"
        private const val TIMER_NOTIFICATION_ID = 1
        private const val COMPLETION_NOTIFICATION_ID = 2
        private const val TICK_MILLIS = 1000L
        private const val FINAL_PULSE_MILLIS = 3_000L
        private const val FINAL_PULSE_DURATION_MILLIS = 60L
        private const val FINISH_VIBRATION_MILLIS = 500L
        private const val FINISH_WAKE_MILLIS = 3_000L

        /** Formats a countdown as mm:ss, rounding up so the display changes exactly on each second. */
        fun formatCountdown(millis: Long): String {
            val totalSeconds = (millis.coerceAtLeast(0L) + 999L) / 1000L
            return "%02d:%02d".format(totalSeconds / 60, totalSeconds % 60)
        }
    }

    private val binder = TimerBinder()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var wakeLock: PowerManager.WakeLock? = null

    private val notificationManager by lazy { getSystemService(NotificationManager::class.java) }
    private val contentIntent by lazy {
        val activityIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        PendingIntent.getActivity(
            this,
            0,
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    // Reused across ticks instead of rebuilding the whole notification every update.
    private val timerNotificationBuilder by lazy {
        NotificationCompat.Builder(this, TIMER_CHANNEL_ID)
            .setContentTitle("Workout Timer")
            .setSmallIcon(R.drawable.ic_fitness_center)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(contentIntent)
    }

    private val _remainingTimeMillis = MutableStateFlow(0L)
    val remainingTimeMillis = _remainingTimeMillis.asStateFlow()

    private val _isTimerRunning = MutableStateFlow(false)
    val isTimerRunning = _isTimerRunning.asStateFlow()

    /**
     * How many rests ran to the end. A counter rather than an event, so a
     * finish can't be missed while nobody is collecting.
     */
    private val _finishedCount = MutableStateFlow(0)
    val finishedCount = _finishedCount.asStateFlow()

    private var timerJob: Job? = null
    private var deadlineElapsed = 0L

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    override fun onBind(intent: Intent?): IBinder = binder

    inner class TimerBinder : Binder() {
        fun getService(): TimerService = this@TimerService
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    fun startTimer(durationMillis: Long) {
        timerJob?.cancel()
        _remainingTimeMillis.value = durationMillis
        _isTimerRunning.value = true
        acquireWakeLock()
        // Count down against the monotonic clock so the timer does not drift
        // with coroutine scheduling delays.
        deadlineElapsed = SystemClock.elapsedRealtime() + durationMillis
        startForeground(TIMER_NOTIFICATION_ID, buildTimerNotification(durationMillis))
        timerJob = serviceScope.launch {
            // delay() throws on cancellation, so the loop only ends when time is up.
            while (true) {
                val remaining = deadlineElapsed - SystemClock.elapsedRealtime()
                if (remaining <= 0L) break
                // Wake up only on whole-second boundaries (1 tick/s instead of 10).
                val untilNextSecond = remaining % TICK_MILLIS
                delay(if (untilNextSecond == 0L) TICK_MILLIS else untilNextSecond)
                val now = (deadlineElapsed - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                _remainingTimeMillis.value = now
                if (now > 0L) {
                    updateNotification(now)
                    // Short pulses on the last seconds so the user feels the rest ending.
                    if (now <= FINAL_PULSE_MILLIS) triggerVibration(FINAL_PULSE_DURATION_MILLIS)
                }
            }
            onTimerFinished()
        }
    }

    private fun onTimerFinished() {
        // Don't release right away: with the screen off the watch could sleep
        // before the UI moves on, leaving 00:01 on the always-on display.
        acquireWakeLock(FINISH_WAKE_MILLIS)
        _remainingTimeMillis.value = 0L
        _isTimerRunning.value = false
        _finishedCount.update { it + 1 }
        triggerVibration()
        showCompletionNotification()
    }

    fun pauseTimer() {
        if (_isTimerRunning.value) {
            // Keep the exact remaining time so resuming continues mid-second.
            _remainingTimeMillis.value =
                (deadlineElapsed - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        }
        _isTimerRunning.value = false
        timerJob?.cancel()
        releaseWakeLock()
        // Remove the notification when timer is paused
        stopForeground(STOP_FOREGROUND_REMOVE)
        removeNotification()
    }

    fun stopTimer() {
        _isTimerRunning.value = false
        timerJob?.cancel()
        _remainingTimeMillis.value = 0
        releaseWakeLock()
        // Remove the notification when timer is stopped
        stopForeground(STOP_FOREGROUND_REMOVE)
        removeNotification()
    }

    private fun buildTimerNotification(remainingMillis: Long): Notification =
        timerNotificationBuilder
            .setContentText("Rest time: ${formatCountdown(remainingMillis)}")
            .build()

    private fun updateNotification(remainingMillis: Long) {
        notificationManager.notify(TIMER_NOTIFICATION_ID, buildTimerNotification(remainingMillis))
    }

    private fun createNotificationChannels() {
        // Timer service channel (low priority)
        val timerChannel = NotificationChannel(
            TIMER_CHANNEL_ID,
            "Timer Service",
            NotificationManager.IMPORTANCE_LOW
        )

        // Completion notification channel (high priority)
        val completionChannel = NotificationChannel(
            COMPLETION_CHANNEL_ID,
            "Rest Complete Notifications",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifications when rest time is over"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 500, 250, 500)
        }

        notificationManager.createNotificationChannel(timerChannel)
        notificationManager.createNotificationChannel(completionChannel)
    }

    private fun showCompletionNotification() {
        val completionNotification = NotificationCompat.Builder(this, COMPLETION_CHANNEL_ID)
            .setContentTitle(getString(R.string.rest_time_over))
            .setContentText(getString(R.string.time_for_next_set))
            .setSmallIcon(R.drawable.ic_fitness_center)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true) // Automatically remove when tapped
            .setContentIntent(contentIntent)
            .setVibrate(longArrayOf(0, 500, 250, 500)) // Additional vibration pattern
            .build()

        // Stop the foreground service but show the completion notification
        stopForeground(STOP_FOREGROUND_DETACH) // Keep notification visible
        notificationManager.notify(COMPLETION_NOTIFICATION_ID, completionNotification)

        // Remove the ongoing timer notification
        notificationManager.cancel(TIMER_NOTIFICATION_ID)
    }

    fun clearNotification() {
        removeNotification()
    }

    private fun triggerVibration(durationMillis: Long = FINISH_VIBRATION_MILLIS) {
        try {
            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val vibrationEffect = VibrationEffect.createOneShot(durationMillis, VibrationEffect.DEFAULT_AMPLITUDE)
                vibrator.vibrate(vibrationEffect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMillis)
            }
        } catch (e: Exception) {
            // Handle any vibration errors gracefully
        }
    }

    private fun removeNotification() {
        notificationManager.cancel(TIMER_NOTIFICATION_ID)
        notificationManager.cancel(COMPLETION_NOTIFICATION_ID)
    }

    private fun acquireWakeLock(timeoutMillis: Long = 10 * 60 * 1000L /*10 minutes*/) {
        // Reuse a single non-reference-counted lock so repeated starts don't
        // stack up extra locks that stay held until they time out.
        val lock = wakeLock ?: (getSystemService(POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "TimerService::Wakelock")
            .apply { setReferenceCounted(false) }
            .also { wakeLock = it }
        lock.acquire(timeoutMillis)
    }

    private fun releaseWakeLock() {
        wakeLock?.let { if (it.isHeld) it.release() }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        releaseWakeLock()
        // Ensure notification is removed when service is destroyed
        removeNotification()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }
}
