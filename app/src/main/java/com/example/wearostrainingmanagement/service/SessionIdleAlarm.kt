package com.example.wearostrainingmanagement.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.wearostrainingmanagement.appContainer
import com.example.wearostrainingmanagement.data.session.IdleAlarm
import kotlinx.coroutines.launch

/**
 * Backup for the service's idle countdown: a coroutine delay stalls while the
 * watch dozes, and dies with the process. The alarm survives both. It is
 * inexact (no exact-alarm permission needed); lateness doesn't matter because
 * the session ends at the last block's end, not when the alarm fires.
 */
class SessionIdleAlarm(context: Context) : IdleAlarm {

    private val context = context.applicationContext
    private val alarmManager by lazy { this.context.getSystemService(AlarmManager::class.java) }

    private val pendingIntent: PendingIntent
        get() = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, SessionTimeoutReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    override fun schedule(atMillis: Long) {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pendingIntent)
    }

    override fun cancel() {
        alarmManager.cancel(pendingIntent)
    }
}

/** Ends the session when the idle alarm fires, whether or not the app is open. */
class SessionTimeoutReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val container = context.appContainer
        val pending = goAsync()
        container.appScope.launch {
            try {
                container.sessionTracker.endIfIdle()
            } finally {
                pending.finish()
            }
        }
    }
}
