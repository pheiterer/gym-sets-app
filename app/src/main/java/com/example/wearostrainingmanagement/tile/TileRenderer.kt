package com.example.wearostrainingmanagement.tile

import android.content.Context
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders
import androidx.wear.protolayout.DeviceParametersBuilders.DeviceParameters
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.DimensionBuilders.wrap
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.LayoutElementBuilders.Box
import androidx.wear.protolayout.LayoutElementBuilders.Column
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.LayoutElementBuilders.Row
import androidx.wear.protolayout.LayoutElementBuilders.Spacer
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TypeBuilders.StringLayoutConstraint
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicColor
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicFloat
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicInstant
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicInt32
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicString
import androidx.wear.protolayout.material3.ButtonDefaults
import androidx.wear.protolayout.material3.ColorScheme
import androidx.wear.protolayout.material3.MaterialScope
import androidx.wear.protolayout.material3.ProgressIndicatorColors
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.circularProgressIndicator
import androidx.wear.protolayout.material3.icon
import androidx.wear.protolayout.material3.iconButton
import androidx.wear.protolayout.material3.iconEdgeButton
import androidx.wear.protolayout.material3.materialScope
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.modifiers.clickable
import androidx.wear.protolayout.types.LayoutColor
import androidx.wear.protolayout.types.LayoutString
import com.example.wearostrainingmanagement.R
import com.example.wearostrainingmanagement.data.muscles.MuscleGroup
import com.example.wearostrainingmanagement.data.muscles.Recency
import com.example.wearostrainingmanagement.presentation.MainActivity
import com.example.wearostrainingmanagement.service.TimerService
import java.time.Instant

/** Draws a [TileModel] with ProtoLayout Material 3, in the app's colors. */
internal class TileRenderer(
    private val context: Context,
    private val device: DeviceParameters,
) {

    fun layout(model: TileModel): LayoutElement = materialScope(
        context = context,
        deviceConfiguration = device,
        allowDynamicTheme = false,
        defaultColorScheme = colorScheme,
    ) {
        when (model) {
            is TileModel.Idle -> idle(model)
            is TileModel.Resting -> resting(model)
            is TileModel.Completed -> completed(model)
        }
    }

    private fun MaterialScope.idle(model: TileModel.Idle): LayoutElement = primaryLayout(
        titleSlot = model.muscle?.let { muscle -> { muscleTitle(muscle, model.recency) } },
        mainSlot = {
            text(
                text = LayoutString(
                    model.lastBlock?.let(::formatBlock) ?: context.getString(R.string.tile_no_block)
                ),
                typography = if (model.lastBlock != null) Typography.DISPLAY_SMALL
                else Typography.BODY_MEDIUM,
                color = onSurface,
            )
        },
        bottomSlot = model.lastBlock?.let {
            {
                iconEdgeButton(
                    onClick = launch(TileAction.PLAY_LAST, "play"),
                    colors = with(ButtonDefaults) { filledButtonColors() },
                ) { icon(ID_PLAY) }
            }
        },
        onClick = launch(null, "open"),
    )

    private fun MaterialScope.muscleTitle(muscle: MuscleGroup, recency: Recency?): LayoutElement {
        val label = text(text = LayoutString(context.getString(muscle.label)), color = onSurface)
        if (recency == null) return label
        return Row.Builder()
            .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
            .addContent(
                Box.Builder()
                    .setWidth(dp(DOT_SIZE))
                    .setHeight(dp(DOT_SIZE))
                    .setModifiers(
                        ModifiersBuilders.Modifiers.Builder()
                            .setBackground(
                                ModifiersBuilders.Background.Builder()
                                    .setColor(ColorBuilders.argb(recencyColor(recency)))
                                    .setCorner(
                                        ModifiersBuilders.Corner.Builder()
                                            .setRadius(dp(DOT_SIZE / 2))
                                            .build()
                                    )
                                    .build()
                            )
                            .build()
                    )
                    .build()
            )
            .addContent(Spacer.Builder().setWidth(dp(6f)).build())
            .addContent(label)
            .build()
    }

    private fun MaterialScope.resting(model: TileModel.Resting): LayoutElement {
        val restSeconds = (model.restMillis / 1000L).coerceAtLeast(1L).toFloat()
        val staticRemaining = TimerService.formatCountdown(model.remainingMillis)
        val staticProgress = 1f - model.remainingMillis / 1000f / restSeconds
        val staticAccent = if (model.isFinalCountdown) AMBER else LILAC

        // While running, the renderer ticks the countdown itself against the
        // platform clock; the tile is only redrawn when the state changes.
        val secondsLeft: DynamicInt32? = model.deadlineEpochMillis?.let { deadline ->
            val left = DynamicInstant.platformTimeWithSecondsPrecision()
                .durationUntil(DynamicInstant.withSecondsPrecision(Instant.ofEpochMilli(deadline + 999L)))
                .toIntSeconds()
            DynamicInt32.onCondition(left.gt(0)).use(left).elseUse(0)
        }
        val accent = LayoutColor(
            staticAccent,
            secondsLeft?.let {
                DynamicColor.onCondition(it.lte((TileModel.FINAL_COUNTDOWN_MILLIS / 1000).toInt()).and(it.gt(0)))
                    .use(AMBER)
                    .elseUse(LILAC)
            }
        )
        val countdown = secondsLeft?.let {
            LayoutString(staticRemaining, mmss(it), StringLayoutConstraint.Builder("00:00").build())
        } ?: LayoutString(staticRemaining)
        val ring = circularProgressIndicator(
            staticProgress = staticProgress.coerceIn(0f, 1f),
            dynamicProgress = secondsLeft?.let {
                DynamicFloat.constant(1f).minus(it.asFloat().div(restSeconds))
            },
            colors = ProgressIndicatorColors(
                indicatorColor = accent,
                trackColor = LayoutColor(TRACK),
            ),
            size = expand(),
        )
        val content = Column.Builder()
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .apply {
                model.primary?.let {
                    addContent(
                        text(
                            text = LayoutString(context.getString(it.label)),
                            typography = Typography.LABEL_MEDIUM,
                            color = onSurfaceVariant,
                        )
                    )
                }
            }
            .addContent(text(text = countdown, typography = Typography.DISPLAY_MEDIUM, color = accent))
            .addContent(
                text(
                    text = LayoutString(context.getString(R.string.set_of, model.set, model.totalSets)),
                    typography = Typography.LABEL_SMALL,
                    color = onSurface,
                )
            )
            .addContent(Spacer.Builder().setHeight(dp(6f)).build())
            .addContent(
                Row.Builder()
                    .addContent(
                        iconButton(
                            onClick = launch(TileAction.TOGGLE, "toggle"),
                            iconContent = { icon(if (model.isRunning) ID_PAUSE else ID_PLAY) },
                            width = dp(BUTTON_SIZE),
                            height = dp(BUTTON_SIZE),
                            colors = with(ButtonDefaults) { filledButtonColors() },
                        )
                    )
                    .addContent(Spacer.Builder().setWidth(dp(8f)).build())
                    .addContent(
                        iconButton(
                            onClick = launch(TileAction.SKIP, "skip"),
                            iconContent = { icon(ID_SKIP) },
                            width = dp(BUTTON_SIZE),
                            height = dp(BUTTON_SIZE),
                            colors = with(ButtonDefaults) { filledTonalButtonColors() },
                        )
                    )
                    .build()
            )
            .build()
        return Box.Builder()
            .setWidth(expand())
            .setHeight(expand())
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setClickable(launch(null, "open_rest"))
                    .build()
            )
            .addContent(ring)
            .addContent(content)
            .build()
    }

    private fun MaterialScope.completed(model: TileModel.Completed): LayoutElement = primaryLayout(
        titleSlot = { icon(ID_CHECK, width = dp(28f), height = dp(28f), tintColor = LayoutColor(GREEN)) },
        mainSlot = {
            val muscle = model.muscle?.let { context.getString(it.label) }
            val sets = context.resources.getQuantityString(R.plurals.tile_sets, model.sets, model.sets)
            Column.Builder()
                .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                .addContent(
                    text(
                        text = LayoutString(listOfNotNull(muscle, sets).joinToString(" · ")),
                        typography = Typography.TITLE_MEDIUM,
                        color = onSurface,
                        maxLines = 2,
                    )
                )
                .apply {
                    // The layout's bottom label only shows with a bottom button,
                    // so the suggestion goes under the summary instead.
                    model.nextSuggestion?.let { next ->
                        addContent(Spacer.Builder().setHeight(dp(8f)).build())
                        addContent(
                            text(
                                text = LayoutString(
                                    context.getString(R.string.tile_next, context.getString(next.label))
                                ),
                                typography = Typography.BODY_MEDIUM,
                                color = onSurfaceVariant,
                            )
                        )
                    }
                }
                .build()
        },
        onClick = launch(null, "open_done"),
    )

    /** Opens the app, carrying [action] for it to run. Ids must be unique per tile. */
    private fun launch(action: TileAction?, id: String) = clickable(
        action = ActionBuilders.LaunchAction.Builder()
            .setAndroidActivity(
                ActionBuilders.AndroidActivity.Builder()
                    .setPackageName(context.packageName)
                    .setClassName(MainActivity::class.java.name)
                    .apply {
                        if (action != null) {
                            addKeyToExtraMapping(
                                TileAction.EXTRA,
                                ActionBuilders.AndroidStringExtra.Builder().setValue(action.id).build(),
                            )
                        }
                    }
                    .build()
            )
            .build(),
        id = id,
    )

    companion object {
        const val RESOURCES_VERSION = "1"
        private const val ID_PLAY = "play"
        private const val ID_PAUSE = "pause"
        private const val ID_SKIP = "skip"
        private const val ID_CHECK = "check"
        private const val DOT_SIZE = 8f
        private const val BUTTON_SIZE = 40f

        private const val LILAC = 0xFFAFA9EC.toInt()
        private const val ON_LILAC = 0xFF26215C.toInt()
        private const val AMBER = 0xFFEF9F27.toInt()
        private const val GREEN = 0xFF97C459.toInt()
        private const val RED = 0xFFE24B4A.toInt()
        private const val TRACK = 0xFF3A3651.toInt()
        private const val SURFACE_TONAL = 0xFF2E2A45.toInt()

        private val onSurface = LayoutColor(0xFFFFFFFF.toInt())
        private val onSurfaceVariant = LayoutColor(0xFFCAC6DC.toInt())

        private val colorScheme = ColorScheme(
            primary = LayoutColor(LILAC),
            onPrimary = LayoutColor(ON_LILAC),
            primaryContainer = LayoutColor(LILAC),
            onPrimaryContainer = LayoutColor(ON_LILAC),
            surfaceContainer = LayoutColor(SURFACE_TONAL),
            onSurface = onSurface,
            onSurfaceVariant = onSurfaceVariant,
        )

        private fun recencyColor(recency: Recency): Int = when (recency) {
            Recency.FRESH -> GREEN
            Recency.DUE -> AMBER
            Recency.OVERDUE -> RED
        }

        /** mm:ss from whole seconds, matching the app's countdown. */
        private fun mmss(seconds: DynamicInt32): DynamicString {
            val twoDigits = DynamicInt32.IntFormatter.Builder().setMinIntegerDigits(2).build()
            return seconds.div(60).format(twoDigits)
                .concat(DynamicString.constant(":"))
                .concat(seconds.rem(60).format(twoDigits))
        }

        fun resources(): ResourceBuilders.Resources = ResourceBuilders.Resources.Builder()
            .setVersion(RESOURCES_VERSION)
            .addIdToImageMapping(ID_PLAY, image(R.drawable.ic_tile_play))
            .addIdToImageMapping(ID_PAUSE, image(R.drawable.ic_tile_pause))
            .addIdToImageMapping(ID_SKIP, image(R.drawable.ic_tile_skip))
            .addIdToImageMapping(ID_CHECK, image(R.drawable.ic_tile_check))
            .build()

        private fun image(resId: Int) = ResourceBuilders.ImageResource.Builder()
            .setAndroidResourceByResId(
                ResourceBuilders.AndroidImageResourceByResId.Builder().setResourceId(resId).build()
            )
            .build()
    }
}
