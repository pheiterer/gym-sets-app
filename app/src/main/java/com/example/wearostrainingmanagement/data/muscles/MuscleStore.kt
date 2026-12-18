package com.example.wearostrainingmanagement.data.muscles

import android.content.Context
import android.content.SharedPreferences
import java.time.LocalDate

/** Persists training history and today's plan. Kept on the watch only. */
interface MuscleStore {
    fun load(): Map<MuscleGroup, MuscleHistory>
    fun save(group: MuscleGroup, history: MuscleHistory)
    fun loadPlan(): DailyPlan?
    fun savePlan(plan: DailyPlan)
}

/**
 * Stores each muscle's history as "epochDay:halfSets;..." in SharedPreferences.
 * Also migrates the older format, which kept only the last two dates.
 */
class SharedPrefsMuscleStore(context: Context) : MuscleStore {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(): Map<MuscleGroup, MuscleHistory> {
        migrateLegacyDates()
        return MuscleGroup.entries.associateWith { group ->
            decode(prefs.getString(logKey(group), null))
        }
    }

    override fun save(group: MuscleGroup, history: MuscleHistory) {
        prefs.edit().putString(logKey(group), encode(history)).apply()
    }

    override fun loadPlan(): DailyPlan? {
        if (!prefs.contains(PLAN_DATE_KEY)) return null
        val date = LocalDate.ofEpochDay(prefs.getLong(PLAN_DATE_KEY, 0L))
        return DailyPlan(date, decodePlanMuscles(prefs.getString(PLAN_MUSCLES_KEY, null)))
    }

    override fun savePlan(plan: DailyPlan) {
        prefs.edit()
            .putLong(PLAN_DATE_KEY, plan.date.toEpochDay())
            .putString(PLAN_MUSCLES_KEY, encodePlanMuscles(plan.muscles))
            .apply()
    }

    private fun migrateLegacyDates() {
        val editor = prefs.edit()
        var changed = false
        MuscleGroup.entries.forEach { group ->
            val legacy = listOf(legacyLastKey(group), legacyPreviousKey(group))
                .filter(prefs::contains)
            if (legacy.isEmpty()) return@forEach
            if (!prefs.contains(logKey(group))) {
                val days = legacy.map { DayLog(LocalDate.ofEpochDay(prefs.getLong(it, 0L)), 0) }
                    .distinctBy { it.date }
                    .sortedByDescending { it.date }
                editor.putString(logKey(group), encode(MuscleHistory(days)))
            }
            legacy.forEach(editor::remove)
            changed = true
        }
        if (changed) editor.commit()
    }

    internal companion object {
        const val PREFS_NAME = "muscle_history"
        const val PLAN_DATE_KEY = "plan.date"
        const val PLAN_MUSCLES_KEY = "plan.muscles"
        fun logKey(group: MuscleGroup) = "${group.name}.log"
        fun legacyLastKey(group: MuscleGroup) = "${group.name}.last"
        fun legacyPreviousKey(group: MuscleGroup) = "${group.name}.previous"

        fun encode(history: MuscleHistory): String =
            history.days.joinToString(";") { "${it.date.toEpochDay()}:${it.halfSets}" }

        fun decode(raw: String?): MuscleHistory {
            if (raw.isNullOrBlank()) return MuscleHistory()
            val days = raw.split(";").mapNotNull { entry ->
                val (day, halfSets) = entry.split(":").takeIf { it.size == 2 } ?: return@mapNotNull null
                val epochDay = day.toLongOrNull() ?: return@mapNotNull null
                DayLog(LocalDate.ofEpochDay(epochDay), halfSets.toIntOrNull() ?: 0)
            }
            return MuscleHistory(days.sortedByDescending { it.date })
        }

        fun encodePlanMuscles(muscles: List<MuscleGroup>): String =
            muscles.joinToString(",") { it.name }

        /** Unknown names (a muscle removed in a later version) are dropped. */
        fun decodePlanMuscles(raw: String?): List<MuscleGroup> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split(",").mapNotNull { name ->
                MuscleGroup.entries.firstOrNull { it.name == name }
            }.distinct()
        }
    }
}
