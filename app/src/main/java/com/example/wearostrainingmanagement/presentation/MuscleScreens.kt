package com.example.wearostrainingmanagement.presentation

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CheckboxButton
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListSubHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.example.wearostrainingmanagement.R
import com.example.wearostrainingmanagement.data.muscles.BodyRegion
import com.example.wearostrainingmanagement.data.muscles.BodySide
import com.example.wearostrainingmanagement.data.muscles.LastTrained
import com.example.wearostrainingmanagement.data.muscles.MuscleGroup
import com.example.wearostrainingmanagement.data.muscles.Recency
import com.example.wearostrainingmanagement.presentation.theme.RecencyDue
import com.example.wearostrainingmanagement.presentation.theme.RecencyFresh
import com.example.wearostrainingmanagement.presentation.theme.RecencyOverdue
import java.time.format.DateTimeFormatter

/** Pager page that summarizes today's muscles and suggests what's due. */
@Composable
fun MusclesPage(state: MuscleUiState, onOpen: () -> Unit) {
    val trained = state.trainedToday
    val suggested = state.suggested
    ScreenScaffold { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 24.dp, end = 24.dp, bottom = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(R.string.muscles),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (trained.isEmpty()) stringResource(R.string.no_muscles_today)
                    else trained.map { stringResource(it.label) }.joinToString(", "),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (suggested.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RecencyDot(state.lastTrained(suggested.first()).recency)
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(
                                R.string.suggested_today,
                                suggested.map { stringResource(it.label) }.joinToString(", ")
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            EdgeButton(
                onClick = onOpen,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .testTag("Select muscles"),
                buttonSize = EdgeButtonSize.ExtraSmall
            ) {
                Text(stringResource(R.string.select_muscles))
            }
        }
    }
}

/** First level: Upper body / Lower body. Regions never show a date on purpose. */
@Composable
fun MuscleRegionsScreen(state: MuscleUiState, onRegionClick: (BodyRegion) -> Unit) {
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(state = listState, contentPadding = contentPadding) {
            item {
                ListHeader(
                    modifier = Modifier.transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec)
                ) { Text(stringResource(R.string.muscles)) }
            }
            BodyRegion.entries.forEach { region ->
                item {
                    val count = state.trainedTodayIn(region)
                    Button(
                        onClick = { onRegionClick(region) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec),
                        colors = ButtonDefaults.filledTonalButtonColors(),
                        label = { Text(stringResource(region.label)) },
                        secondaryLabel = if (count > 0) {
                            { Text(stringResource(R.string.marked_today, count)) }
                        } else null
                    )
                }
            }
        }
    }
}

/** Second level: the groups of one region, split into Front and Back sections. */
@Composable
fun MuscleGroupsScreen(
    region: BodyRegion,
    state: MuscleUiState,
    onOpen: (MuscleGroup) -> Unit
) {
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(state = listState, contentPadding = contentPadding) {
            item {
                ListHeader(
                    modifier = Modifier.transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec)
                ) { Text(stringResource(region.label)) }
            }
            BodySide.entries.forEach { side ->
                val groups = MuscleGroup.of(region, side)
                if (groups.isEmpty()) return@forEach
                item {
                    ListSubHeader(
                        modifier = Modifier.transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec)
                    ) { Text(stringResource(side.label)) }
                }
                groups.forEach { group ->
                    item {
                        val lastTrained = state.lastTrained(group)
                        val trainedToday = lastTrained == LastTrained.Today
                        Button(
                            onClick = { onOpen(group) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, spec)
                                .testTag("muscle_${group.name}"),
                            transformation = SurfaceTransformation(spec),
                            colors = if (trainedToday) ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                secondaryContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ) else ButtonDefaults.filledTonalButtonColors(),
                            icon = { RecencyDot(lastTrained.recency) },
                            label = { Text(stringResource(group.label)) },
                            secondaryLabel = { Text(lastTrainedText(lastTrained)) }
                        )
                    }
                }
            }
        }
    }
}

/** One muscle: mark it by hand, see this week's volume and every day it was trained. */
@Composable
fun MuscleDetailScreen(
    group: MuscleGroup,
    state: MuscleUiState,
    onToggle: () -> Unit,
) {
    val history = state.historyOf(group)
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = contentPadding,
            modifier = Modifier.testTag("muscle_detail_list")
        ) {
            item {
                ListHeader(
                    modifier = Modifier.transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec)
                ) { Text(stringResource(group.label)) }
            }
            item {
                CheckboxButton(
                    checked = history.isTrainedOn(state.today),
                    onCheckedChange = { onToggle() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec)
                        .testTag("trained_today"),
                    transformation = SurfaceTransformation(spec),
                    label = { Text(stringResource(R.string.trained_today)) }
                )
            }
            item {
                Text(
                    text = stringResource(
                        R.string.this_week,
                        setsText(state.weeklyHalfSets(group))
                    ),
                    modifier = transformingContent(spec)
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            item {
                ListSubHeader(
                    modifier = Modifier.transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec)
                ) { Text(stringResource(R.string.history)) }
            }
            if (history.days.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.no_history),
                        modifier = transformingContent(spec).fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            history.days.forEach { day ->
                item(key = day.date.toEpochDay()) {
                    Row(
                        modifier = transformingContent(spec)
                            .fillMaxWidth()
                            .testTag("history_${day.date}")
                            // Inset like the buttons' labels, so the circle doesn't clip the text.
                            .padding(horizontal = 24.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = day.date.format(shortDateFormatter),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = if (day.halfSets == 0) stringResource(R.string.marked_by_hand)
                            else setsText(day.halfSets),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun RecencyDot(recency: Recency) {
    val color = when (recency) {
        Recency.FRESH -> RecencyFresh
        Recency.DUE -> RecencyDue
        Recency.OVERDUE -> RecencyOverdue
    }
    Box(
        modifier = Modifier
            .size(10.dp)
            .background(color, CircleShape)
    )
}

private val shortDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM")

@Composable
internal fun lastTrainedText(lastTrained: LastTrained): String = when (lastTrained) {
    LastTrained.Never -> stringResource(R.string.last_trained_never)
    LastTrained.Today -> stringResource(R.string.last_trained_today)
    LastTrained.Yesterday -> stringResource(R.string.last_trained_yesterday)
    is LastTrained.DaysAgo ->
        pluralStringResource(R.plurals.last_trained_days_ago, lastTrained.days, lastTrained.days)
    is LastTrained.On -> lastTrained.date.format(shortDateFormatter)
}

/** "1 set", "4 sets", "1.5 sets": secondary muscles add half sets. */
@Composable
internal fun setsText(halfSets: Int): String =
    if (halfSets == 2) stringResource(R.string.one_set)
    else stringResource(R.string.sets_count, formatHalfSets(halfSets))

internal fun formatHalfSets(halfSets: Int): String =
    if (halfSets % 2 == 0) "${halfSets / 2}" else "${halfSets / 2}.5"
