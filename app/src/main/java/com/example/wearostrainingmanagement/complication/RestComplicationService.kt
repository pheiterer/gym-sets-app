package com.example.wearostrainingmanagement.complication

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicFloat
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicInstant
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationText
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.CountDownTimeReference
import androidx.wear.watchface.complications.data.MonochromaticImage
import androidx.wear.watchface.complications.data.NoDataComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.RangedValueComplicationData
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.data.TimeDifferenceComplicationText
import androidx.wear.watchface.complications.data.TimeDifferenceStyle
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import com.example.wearostrainingmanagement.R
import com.example.wearostrainingmanagement.appContainer
import com.example.wearostrainingmanagement.data.workout.WorkoutStatus
import com.example.wearostrainingmanagement.presentation.MainActivity
import com.example.wearostrainingmanagement.tile.formatRest
import java.time.Instant
import java.util.concurrent.TimeUnit

/**
 * Rest left on the watch face. While a rest runs, the text is a countdown the
 * watch face ticks itself and the ranged value drains to the deadline; when
 * idle it shows the last block's rest, and a check after a finished block.
 */
class RestComplicationService : SuspendingComplicationDataSourceService() {

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        val repository = appContainer.workoutStatusRepository
        val status = repository.status.value
        val now = System.currentTimeMillis()
        return when (status) {
            is WorkoutStatus.Resting -> resting(request.complicationType, status, now)
            is WorkoutStatus.Completed -> plain(request.complicationType, getString(R.string.complication_done), 1f, 1f)
            WorkoutStatus.Idle -> repository.lastBlock.value?.let { block ->
                val rest = block.restMillis.coerceAtLeast(1L) / 1000f
                plain(request.complicationType, formatRest(block.restMillis), rest, rest)
            } ?: NoDataComplicationData()
        }
    }

    override fun getPreviewData(type: ComplicationType): ComplicationData? =
        plain(type, "0:45", 45f, 60f)

    private fun resting(
        type: ComplicationType,
        status: WorkoutStatus.Resting,
        now: Long,
    ): ComplicationData? {
        val deadline = status.deadlineEpochMillis
        val max = (status.restMillis / 1000f).coerceAtLeast(1f)
        if (deadline == null) {
            val left = status.pausedRemainingMillis
            return plain(type, formatRest(left), left / 1000f, max)
        }
        val countdown = TimeDifferenceComplicationText.Builder(
            TimeDifferenceStyle.STOPWATCH,
            CountDownTimeReference(Instant.ofEpochMilli(deadline)),
        ).setMinimumTimeUnit(TimeUnit.SECONDS).build()
        val fallback = status.remainingMillis(now) / 1000f
        return when (type) {
            ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(countdown, description())
                .setTitle(setTitle(status))
                .setMonochromaticImage(monochromeIcon())
                .setTapAction(openApp())
                .build()
            ComplicationType.RANGED_VALUE -> if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                // No dynamic values before Wear OS 4: the countdown text still ticks.
                RangedValueComplicationData.Builder(fallback, 0f, max, description())
                    .setText(countdown)
                    .setMonochromaticImage(monochromeIcon())
                    .setTapAction(openApp())
                    .build()
            } else {
                val secondsLeft = DynamicInstant.platformTimeWithSecondsPrecision()
                    .durationUntil(DynamicInstant.withSecondsPrecision(Instant.ofEpochMilli(deadline)))
                    .toIntSeconds()
                    .asFloat()
                RangedValueComplicationData.Builder(
                    dynamicValue = DynamicFloat.onCondition(secondsLeft.gt(0f)).use(secondsLeft).elseUse(0f),
                    fallbackValue = fallback,
                    min = 0f,
                    max = max,
                    contentDescription = description(),
                )
                    .setText(countdown)
                    .setMonochromaticImage(monochromeIcon())
                    .setTapAction(openApp())
                    .build()
            }
            else -> null
        }
    }

    private fun plain(type: ComplicationType, text: String, value: Float, max: Float): ComplicationData? {
        val complicationText = PlainComplicationText.Builder(text).build()
        return when (type) {
            ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(complicationText, description())
                .setMonochromaticImage(monochromeIcon())
                .setTapAction(openApp())
                .build()
            ComplicationType.RANGED_VALUE -> RangedValueComplicationData.Builder(
                value = value.coerceIn(0f, max),
                min = 0f,
                max = max,
                contentDescription = description(),
            )
                .setText(complicationText)
                .setMonochromaticImage(monochromeIcon())
                .setTapAction(openApp())
                .build()
            else -> null
        }
    }

    private fun setTitle(status: WorkoutStatus.Resting): ComplicationText =
        PlainComplicationText.Builder("${status.set}/${status.totalSets}").build()

    private fun description(): ComplicationText =
        PlainComplicationText.Builder(getString(R.string.complication_description)).build()

    private fun monochromeIcon() = MonochromaticImage.Builder(
        Icon.createWithResource(this, R.drawable.ic_fitness_center)
    ).build()

    private fun openApp(): PendingIntent = PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
