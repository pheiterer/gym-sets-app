package com.example.wearostrainingmanagement.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.wearostrainingmanagement.R
import com.example.wearostrainingmanagement.appContainer
import com.example.wearostrainingmanagement.data.session.WorkoutSession
import com.example.wearostrainingmanagement.data.session.WorkoutSessionTracker
import com.example.wearostrainingmanagement.health.HealthPermissions
import com.example.wearostrainingmanagement.presentation.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Keeps the workout session alive while the app is closed: holds the process
 * (and Health Services' heart rate updates) in the foreground, and counts down
 * the idle timeout after each block. Stops itself once the session ends.
 *
 * Started by [com.example.wearostrainingmanagement.di.AppContainer] when a
 * session opens; the session itself lives in [WorkoutSessionTracker].
 */
class WorkoutSessionService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val notificationManager by lazy { getSystemService(NotificationManager::class.java) }
    private var watching = false
    private var lastStartId = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStartId = startId
        // Every startForegroundService() call must be answered with startForeground().
        if (!enterForeground()) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        if (!watching) {
            watching = true
            watchSession(appContainer.sessionTracker)
        }
        // A restart after process death would find no session: recovery ends it.
        return START_NOT_STICKY
    }

    private fun enterForeground(): Boolean {
        createChannel()
        return try {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                buildNotification(getString(R.string.workout_in_progress)),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH,
            )
            true
        } catch (e: Exception) {
            // A health service needs a body sensor or activity permission.
            Log.w(TAG, "Can't run the session in the foreground", e)
            false
        }
    }

    private fun watchSession(tracker: WorkoutSessionTracker) {
        scope.launch {
            tracker.session.collectLatest { session ->
                when {
                    session == null -> {
                        ServiceCompat.stopForeground(this@WorkoutSessionService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                        // Keeps running if a new session already asked to start it again.
                        stopSelf(lastStartId)
                    }
                    session.blockInProgress -> notify(getString(R.string.workout_in_progress))
                    else -> countDownIdle(tracker, session)
                }
            }
        }
    }

    /** Cancelled by collectLatest as soon as a new block starts. */
    private suspend fun countDownIdle(tracker: WorkoutSessionTracker, session: WorkoutSession) {
        notify(getString(R.string.workout_ends_soon, tracker.idleTimeoutMillis / 60_000L))
        val deadline = session.lastBlockEndedAt?.plus(tracker.idleTimeoutMillis) ?: return
        delay((deadline - System.currentTimeMillis()).coerceAtLeast(0L))
        tracker.endIfIdle()
    }

    private fun notify(text: String) {
        notificationManager.notify(NOTIFICATION_ID, buildNotification(text))
    }

    private fun buildNotification(text: String) =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.workout_session))
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_fitness_center)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    this,
                    0,
                    Intent(this, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            )
            .build()

    private fun createChannel() {
        notificationManager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, getString(R.string.workout_session), NotificationManager.IMPORTANCE_LOW)
        )
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "WorkoutSessionService"
        private const val CHANNEL_ID = "workout_session_channel"
        private const val NOTIFICATION_ID = 3

        /** Call while the app is in the foreground (a block just started). */
        fun start(context: Context) {
            if (!HealthPermissions.hasAny(context)) return
            try {
                ContextCompat.startForegroundService(context, Intent(context, WorkoutSessionService::class.java))
            } catch (e: Exception) {
                // e.g. started from the background: the idle alarm still ends the session.
                Log.w(TAG, "Can't start the session service", e)
            }
        }
    }
}
