package com.example.wearostrainingmanagement.presentation

import android.content.Context
import android.content.SharedPreferences
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.rules.ExternalResource

/**
 * Snapshots the app's muscle history before a test and writes it back after,
 * so UI tests can run on a real watch without touching the user's data.
 */
class RestoreMuscleHistoryRule : ExternalResource() {

    private lateinit var saved: Map<String, *>

    private val prefs: SharedPreferences
        get() = InstrumentationRegistry.getInstrumentation().targetContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun before() {
        saved = prefs.all
    }

    override fun after() {
        val editor = prefs.edit().clear()
        saved.forEach { (key, value) ->
            when (value) {
                is String -> editor.putString(key, value)
                is Long -> editor.putLong(key, value)
                is Int -> editor.putInt(key, value)
                is Boolean -> editor.putBoolean(key, value)
                is Float -> editor.putFloat(key, value)
            }
        }
        editor.commit()
    }

    private companion object {
        const val PREFS_NAME = "muscle_history"
    }
}
