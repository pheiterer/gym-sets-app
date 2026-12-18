package com.example.wearostrainingmanagement.data.session

import android.content.Context

/** Stores the open session in its own prefs file, apart from the muscle history. */
class SharedPrefsSessionStore(context: Context) : SessionStore {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(): WorkoutSession? {
        if (!prefs.contains(STARTED_AT_KEY)) return null
        return WorkoutSession(
            startedAt = prefs.getLong(STARTED_AT_KEY, 0L),
            lastBlockEndedAt = prefs.getLong(LAST_BLOCK_ENDED_AT_KEY, NONE).takeIf { it != NONE },
            blockInProgress = prefs.getBoolean(BLOCK_IN_PROGRESS_KEY, false),
        )
    }

    override fun save(session: WorkoutSession?) {
        // commit(): the process may be killed right after, and recovery needs this.
        val editor = prefs.edit().clear()
        if (session != null) {
            editor.putLong(STARTED_AT_KEY, session.startedAt)
            session.lastBlockEndedAt?.let { editor.putLong(LAST_BLOCK_ENDED_AT_KEY, it) }
            editor.putBoolean(BLOCK_IN_PROGRESS_KEY, session.blockInProgress)
        }
        editor.commit()
    }

    companion object {
        const val PREFS_NAME = "workout_session"
        private const val STARTED_AT_KEY = "startedAt"
        private const val LAST_BLOCK_ENDED_AT_KEY = "lastBlockEndedAt"
        private const val BLOCK_IN_PROGRESS_KEY = "blockInProgress"
        private const val NONE = -1L
    }
}
