package com.example.wearostrainingmanagement.presentation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.FilledTonalIconButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ProgressIndicatorDefaults
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import com.example.wearostrainingmanagement.R
import com.example.wearostrainingmanagement.presentation.theme.OnWarningAmber
import com.example.wearostrainingmanagement.presentation.theme.WarningAmber

@Composable
internal fun TimerAppScreen(
    timerViewModel: TimerViewModel,
    isAmbient: Boolean
) {
    val activityPhase by timerViewModel.activityPhase.collectAsStateWithLifecycle()
    val timerText by timerViewModel.timerText.collectAsStateWithLifecycle()
    val currentSet by timerViewModel.currentSet.collectAsStateWithLifecycle()
    val totalSets by timerViewModel.totalSets.collectAsStateWithLifecycle()

    if (isAmbient && activityPhase == ActivityPhase.REST) {
        AmbientTimerDisplay(timerText = timerText, currentSet = currentSet, totalSets = totalSets)
        return
    }

    when (activityPhase) {
        ActivityPhase.IDLE -> IdleNavigation(
            muscleViewModel = viewModel(factory = MuscleViewModel.Factory),
            onTimerStart = { sets, restTimeSec, targets ->
                timerViewModel.startWorkout(
                    restMinutes = restTimeSec / 60,
                    restSeconds = restTimeSec % 60,
                    sets = sets,
                    targets = targets
                )
            }
        )

        ActivityPhase.REST -> RestTimerScreen(timerViewModel)

        ActivityPhase.COMPLETED -> WorkoutCompletedScreen(
            onStartAgain = {
                val restTimeSec = (timerViewModel.totalRestTime.value / 1000).toInt()
                timerViewModel.startWorkout(
                    restMinutes = restTimeSec / 60,
                    restSeconds = restTimeSec % 60,
                    sets = totalSets
                )
            },
            onReturnToStart = { timerViewModel.resetTimer() },
            onEndWorkout = { timerViewModel.endWorkout() }
        )
    }
}

/** Low-power ambient view: mostly black, white text, no animation. */
@Composable
private fun AmbientTimerDisplay(timerText: String, currentSet: Int, totalSets: Int) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = timerText,
            fontSize = 48.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.set_of, currentSet, totalSets),
            color = Color.White,
            textAlign = TextAlign.Center
        )
    }
}

/** Rest screen: always-visible ring, big countdown, play/pause on the edge button. */
@Composable
private fun RestTimerScreen(timerViewModel: TimerViewModel) {
    val timerState by timerViewModel.timerState.collectAsStateWithLifecycle()
    val timerText by timerViewModel.timerText.collectAsStateWithLifecycle()
    val currentSet by timerViewModel.currentSet.collectAsStateWithLifecycle()
    val totalSets by timerViewModel.totalSets.collectAsStateWithLifecycle()
    val progress by timerViewModel.progress.collectAsStateWithLifecycle()
    val isFinalCountdown by timerViewModel.isFinalCountdown.collectAsStateWithLifecycle()
    val heartRateBpm by timerViewModel.heartRateBpm.collectAsStateWithLifecycle()

    val isRunning = timerState == TimerState.RUNNING
    // The timer ticks once per second; animate between ticks so the ring stays smooth.
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = if (isRunning) 1000 else 0, easing = LinearEasing),
        label = "restProgress"
    )
    val accent by animateColorAsState(
        targetValue = if (isFinalCountdown) WarningAmber else MaterialTheme.colorScheme.primary,
        label = "restAccent"
    )
    val onAccent = if (isFinalCountdown) OnWarningAmber else MaterialTheme.colorScheme.onPrimary

    ScreenScaffold { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = { timerViewModel.toggleStartPause() })
                },
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier.fillMaxSize().padding(2.dp),
                colors = ProgressIndicatorDefaults.colors(
                    indicatorColor = if (isRunning) accent else accent.copy(alpha = 0.5f),
                    trackColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                strokeWidth = 6.dp
            )

            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.set_of, currentSet, totalSets),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isFinalCountdown) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    // Hidden until Health Services reports a value (or without the permission).
                    heartRateBpm?.let { HeartRate(it) }
                }
                Text(
                    text = timerText,
                    fontSize = 46.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isFinalCountdown) WarningAmber else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Reset only makes sense while paused; while running the service owns the time.
                    if (!isRunning) {
                        SmallActionButton(
                            icon = Icons.Default.Refresh,
                            description = stringResource(R.string.reset_rest_time),
                            onClick = { timerViewModel.resetRestTime() }
                        )
                    }
                    SmallActionButton(
                        icon = Icons.Default.SkipNext,
                        description = stringResource(R.string.skip_set),
                        onClick = { timerViewModel.skipSet() }
                    )
                    SmallActionButton(
                        icon = Icons.Default.Stop,
                        description = stringResource(R.string.stop_workout),
                        onClick = { timerViewModel.resetTimer() },
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            EdgeButton(
                onClick = { timerViewModel.toggleStartPause() },
                modifier = Modifier.align(Alignment.BottomCenter),
                buttonSize = EdgeButtonSize.ExtraSmall,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = stringResource(
                        if (isRunning) R.string.pause_timer else R.string.resume_timer
                    )
                )
            }
        }
    }
}

/** Small "♥ 72" next to the set counter, sized like it so the layout doesn't move. */
@Composable
private fun HeartRate(bpm: Int) {
    val description = stringResource(R.string.heart_rate_bpm, bpm)
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Favorite,
            contentDescription = null,
            modifier = Modifier.size(12.dp),
            tint = MaterialTheme.colorScheme.error
        )
        Spacer(modifier = Modifier.width(2.dp))
        Text(
            text = bpm.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SmallActionButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = Modifier.size(IconButtonDefaults.ExtraSmallButtonSize),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = containerColor,
            contentColor = contentColor
        )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            modifier = Modifier.size(IconButtonDefaults.SmallIconSize)
        )
    }
}

@Composable
fun WorkoutCompletedScreen(
    onStartAgain: () -> Unit,
    onReturnToStart: () -> Unit,
    onEndWorkout: () -> Unit,
) {
    // A list, so the three actions fit the round screen without clipping.
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    ScreenScaffold(
        scrollState = listState,
        edgeButton = {
            EdgeButton(
                onClick = onEndWorkout,
                buttonSize = EdgeButtonSize.Medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            ) {
                Text(stringResource(R.string.end_workout))
            }
        }
    ) { contentPadding ->
        TransformingLazyColumn(state = listState, contentPadding = contentPadding) {
            item {
                Text(
                    text = stringResource(R.string.workout_complete),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = transformingContent(spec).fillMaxWidth()
                )
            }
            item {
                Button(
                    onClick = onStartAgain,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                    label = { Text(stringResource(R.string.start_again)) }
                )
            }
            item {
                FilledTonalButton(
                    onClick = onReturnToStart,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                    label = { Text(stringResource(R.string.return_to_start)) }
                )
            }
        }
    }
}

@Composable
fun PermissionsRequiredScreen(onRequestPermissions: () -> Unit) {
    ScreenScaffold { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.permissions_required),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.permissions_required_message),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onRequestPermissions,
                label = { Text(stringResource(R.string.grant_permissions)) }
            )
        }
    }
}
