package com.example.wearostrainingmanagement.data.muscles

import android.content.Context
import android.content.SharedPreferences
import java.time.LocalDate

interface MuscleRepository {
    fun load(): Map<MuscleGroup, TrainingRecord>
    fun save(group: MuscleGroup, record: TrainingRecord)
}

/** Keeps training dates on the watch only, as epoch days in SharedPreferences. */
class SharedPrefsMuscleRepository(context: Context) : MuscleRepository {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(): Map<MuscleGroup, TrainingRecord> =
        MuscleGroup.entries.associateWith { group ->
            TrainingRecord(
                last = prefs.getDate(lastKey(group)),
                previous = prefs.getDate(previousKey(group)),
            )
        }

    override fun save(group: MuscleGroup, record: TrainingRecord) {
        prefs.edit()
            .putDate(lastKey(group), record.last)
            .putDate(previousKey(group), record.previous)
            .apply()
    }

    private fun SharedPreferences.getDate(key: String): LocalDate? =
        if (contains(key)) LocalDate.ofEpochDay(getLong(key, 0L)) else null

    private fun SharedPreferences.Editor.putDate(key: String, date: LocalDate?) =
        if (date == null) remove(key) else putLong(key, date.toEpochDay())

    private companion object {
        const val PREFS_NAME = "muscle_history"
        fun lastKey(group: MuscleGroup) = "${group.name}.last"
        fun previousKey(group: MuscleGroup) = "${group.name}.previous"
    }
}
