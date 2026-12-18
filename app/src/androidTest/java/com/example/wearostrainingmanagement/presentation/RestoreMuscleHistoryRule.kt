package com.example.wearostrainingmanagement.presentation

import android.content.Context
import android.content.SharedPreferences
import androidx.test.platform.app.InstrumentationRegistry
import com.example.wearostrainingmanagement.appContainer
import com.example.wearostrainingmanagement.data.muscles.DailyPlan
import com.example.wearostrainingmanagement.data.muscles.SharedPrefsMuscleStore
import com.example.wearostrainingmanagement.data.workout.SharedPrefsWorkoutStatusStore
import com.example.wearostrainingmanagement.data.session.SharedPrefsSessionStore
import org.junit.rules.ExternalResource
import java.time.LocalDate

/**
 * Snapshots the app's muscle history, daily plan, tile status (last block
 * included) and open workout session before a test and writes them back
 * after, so UI tests can run on a real watch without touching the user's
 * data. Workout sessions are switched off meanwhile so tests don't record
 * workouts in Health Services.
 *
 * By default it also saves an empty plan for today, so the daily "what will you
 * train" screen stays out of the way. Pass [answerTodaysPlan] = false to test it.
 */
class RestoreMuscleHistoryRule(
    private val answerTodaysPlan: Boolean = true,
) : ExternalResource() {

    private lateinit var saved: Map<String, *>
    private lateinit var savedStatus: Map<String, *>
    private lateinit var savedSession: Map<String, *>

    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private val prefs: SharedPreferences
        get() = context.getSharedPreferences(SharedPrefsMuscleStore.PREFS_NAME, Context.MODE_PRIVATE)

    private val statusPrefs: SharedPreferences
        get() = context.getSharedPreferences(SharedPrefsWorkoutStatusStore.PREFS_NAME, Context.MODE_PRIVATE)
    private val sessionPrefs: SharedPreferences
        get() = context.getSharedPreferences(SharedPrefsSessionStore.PREFS_NAME, Context.MODE_PRIVATE)

    override fun before() {
        context.appContainer.workoutSessionsEnabled = false
        saved = prefs.all
        savedStatus = statusPrefs.all
        savedSession = sessionPrefs.all
        val store = SharedPrefsMuscleStore(context)
        if (answerTodaysPlan) {
            store.savePlan(DailyPlan(LocalDate.now(), emptyList()))
        } else {
            prefs.edit()
                .remove(SharedPrefsMuscleStore.PLAN_DATE_KEY)
                .remove(SharedPrefsMuscleStore.PLAN_MUSCLES_KEY)
                .commit()
        }
        reloadRepository()
    }

    override fun after() {
        restore(prefs, saved)
        restore(statusPrefs, savedStatus)
        restore(sessionPrefs, savedSession)
        reloadRepository()
        context.appContainer.workoutSessionsEnabled = true
    }

    private fun restore(prefs: SharedPreferences, values: Map<String, *>) {
        val editor = prefs.edit().clear()
        values.forEach { (key, value) ->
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

    /** The repository outlives each test in this process; make it see the rewritten prefs. */
    private fun reloadRepository() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            context.appContainer.muscleRepository.reload()
            context.appContainer.workoutStatusRepository.reload()
        }
    }
}
