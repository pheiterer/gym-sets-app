package com.example.wearostrainingmanagement.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Checkbox
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.CompactChip
import androidx.wear.compose.material.ListHeader
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.ToggleChip
import com.example.wearostrainingmanagement.R
import com.example.wearostrainingmanagement.data.muscles.BodyRegion
import com.example.wearostrainingmanagement.data.muscles.BodySide
import com.example.wearostrainingmanagement.data.muscles.LastTrained
import com.example.wearostrainingmanagement.data.muscles.MuscleGroup
import java.time.format.DateTimeFormatter

/** Pager page that summarizes today's muscles and opens the picker. */
@Composable
fun MusclesPage(state: MuscleUiState, onOpen: () -> Unit) {
    val trained = state.trainedToday
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = stringResource(R.string.muscles), style = MaterialTheme.typography.caption1)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (trained.isEmpty()) stringResource(R.string.no_muscles_today)
            else trained.map { stringResource(it.label) }.joinToString(", "),
            style = MaterialTheme.typography.body1,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(12.dp))
        CompactChip(
            onClick = onOpen,
            label = { Text(stringResource(R.string.select_muscles)) },
            modifier = Modifier.testTag("Select muscles")
        )
    }
}

/** First level: Upper body / Lower body. Regions never show a date on purpose. */
@Composable
fun MuscleRegionsScreen(state: MuscleUiState, onRegionClick: (BodyRegion) -> Unit) {
    MuscleListScaffold { listState ->
        ScalingLazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState
        ) {
            item { ListHeader { Text(stringResource(R.string.muscles)) } }
            BodyRegion.entries.forEach { region ->
                item {
                    val count = state.trainedTodayIn(region)
                    Chip(
                        onClick = { onRegionClick(region) },
                        label = { Text(stringResource(region.label)) },
                        secondaryLabel = if (count > 0) {
                            { Text(stringResource(R.string.marked_today, count)) }
                        } else null,
                        colors = ChipDefaults.secondaryChipColors(),
                        modifier = Modifier.fillMaxWidth()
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
    onToggle: (MuscleGroup) -> Unit
) {
    MuscleListScaffold { listState ->
        ScalingLazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState
        ) {
            item { ListHeader { Text(stringResource(region.label)) } }
            BodySide.entries.forEach { side ->
                val groups = MuscleGroup.of(region, side)
                if (groups.isEmpty()) return@forEach
                item {
                    ListHeader {
                        Text(
                            text = stringResource(side.label),
                            style = MaterialTheme.typography.caption2,
                            color = MaterialTheme.colors.secondary
                        )
                    }
                }
                groups.forEach { group ->
                    item {
                        val record = state.recordOf(group)
                        val checked = record.isTrainedOn(state.today)
                        ToggleChip(
                            checked = checked,
                            onCheckedChange = { onToggle(group) },
                            label = { Text(stringResource(group.label)) },
                            secondaryLabel = {
                                Text(lastTrainedText(LastTrained.of(record.last, state.today)))
                            },
                            toggleControl = { Checkbox(checked = checked) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("muscle_${group.name}")
                        )
                    }
                }
            }
        }
    }
}

/** Standard Wear list chrome: clock on top and a scroll position indicator. */
@Composable
private fun MuscleListScaffold(content: @Composable (ScalingLazyListState) -> Unit) {
    val listState = rememberScalingLazyListState(initialCenterItemIndex = 1)
    Scaffold(
        timeText = { TimeText() },
        positionIndicator = { PositionIndicator(scalingLazyListState = listState) }
    ) {
        content(listState)
    }
}

private val shortDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM")

@Composable
private fun lastTrainedText(lastTrained: LastTrained): String = when (lastTrained) {
    LastTrained.Never -> stringResource(R.string.last_trained_never)
    LastTrained.Today -> stringResource(R.string.last_trained_today)
    LastTrained.Yesterday -> stringResource(R.string.last_trained_yesterday)
    is LastTrained.DaysAgo ->
        pluralStringResource(R.plurals.last_trained_days_ago, lastTrained.days, lastTrained.days)
    is LastTrained.On -> lastTrained.date.format(shortDateFormatter)
}
