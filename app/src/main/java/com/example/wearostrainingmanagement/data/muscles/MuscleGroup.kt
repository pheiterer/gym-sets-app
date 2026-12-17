package com.example.wearostrainingmanagement.data.muscles

import androidx.annotation.StringRes
import com.example.wearostrainingmanagement.R

enum class BodyRegion(@StringRes val label: Int) {
    UPPER(R.string.upper_body),
    LOWER(R.string.lower_body),
}

enum class BodySide(@StringRes val label: Int) {
    FRONT(R.string.body_front),
    BACK(R.string.body_back),
}

/**
 * Muscle groups the user can mark as trained. Dates are only tracked per
 * group; regions and sides are just for organizing the list.
 */
enum class MuscleGroup(
    @StringRes val label: Int,
    val region: BodyRegion,
    val side: BodySide,
) {
    CHEST(R.string.muscle_chest, BodyRegion.UPPER, BodySide.FRONT),
    SHOULDERS(R.string.muscle_shoulders, BodyRegion.UPPER, BodySide.FRONT),
    BICEPS(R.string.muscle_biceps, BodyRegion.UPPER, BodySide.FRONT),
    FOREARMS(R.string.muscle_forearms, BodyRegion.UPPER, BodySide.FRONT),
    ABS(R.string.muscle_abs, BodyRegion.UPPER, BodySide.FRONT),
    BACK(R.string.muscle_back, BodyRegion.UPPER, BodySide.BACK),
    LOWER_BACK(R.string.muscle_lower_back, BodyRegion.UPPER, BodySide.BACK),
    TRICEPS(R.string.muscle_triceps, BodyRegion.UPPER, BodySide.BACK),
    QUADS(R.string.muscle_quads, BodyRegion.LOWER, BodySide.FRONT),
    GLUTES(R.string.muscle_glutes, BodyRegion.LOWER, BodySide.BACK),
    HAMSTRINGS(R.string.muscle_hamstrings, BodyRegion.LOWER, BodySide.BACK),
    CALVES(R.string.muscle_calves, BodyRegion.LOWER, BodySide.BACK);

    companion object {
        fun of(region: BodyRegion, side: BodySide): List<MuscleGroup> =
            entries.filter { it.region == region && it.side == side }
    }
}
