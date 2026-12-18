package com.example.wearostrainingmanagement.health

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/** Runtime permissions for the workout session. All optional: the timer works without them. */
object HealthPermissions {

    /**
     * Heart rate. Android 16 (Wear OS 6) replaced BODY_SENSORS with the
     * granular health permission; older versions still use BODY_SENSORS.
     */
    val heartRate: String
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            "android.permission.health.READ_HEART_RATE"
        } else {
            @Suppress("DEPRECATION")
            Manifest.permission.BODY_SENSORS
        }

    /** Calories and the exercise itself. */
    const val ACTIVITY = Manifest.permission.ACTIVITY_RECOGNITION

    val all: List<String>
        get() = listOf(heartRate, ACTIVITY)

    fun hasHeartRate(context: Context) = isGranted(context, heartRate)

    fun hasActivity(context: Context) = isGranted(context, ACTIVITY)

    /** A health foreground service needs at least one of these. */
    fun hasAny(context: Context) = hasHeartRate(context) || hasActivity(context)

    private fun isGranted(context: Context, permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
