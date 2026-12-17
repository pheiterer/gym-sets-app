package com.example.wearostrainingmanagement.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.wear.compose.material3.Text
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

/** Pager page that summarizes today's muscles and opens the picker. */
@Composable
fun MusclesPage(state: MuscleUiState, onOpen: () -> Unit) {
    val trained = state.trainedToday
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
    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(state = listState, contentPadding = contentPadding) {
            item { ListHeader { Text(stringResource(R.string.muscles)) } }
            BodyRegion.entries.forEach { region ->
                item {
                    val count = state.trainedTodayIn(region)
                    Button(
                        onClick = { onRegionClick(region) },
                        modifier = Modifier.fillMaxWidth(),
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
    onToggle: (MuscleGroup) -> Unit
) {
    val listState = rememberTransformingLazyColumnState()
    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(state = listState, contentPadding = contentPadding) {
            item { ListHeader { Text(stringResource(region.label)) } }
            BodySide.entries.forEach { side ->
                val groups = MuscleGroup.of(region, side)
                if (groups.isEmpty()) return@forEach
                item { ListSubHeader { Text(stringResource(side.label)) } }
                groups.forEach { group ->
                    item {
                        val record = state.recordOf(group)
                        val checked = record.isTrainedOn(state.today)
                        val lastTrained = LastTrained.of(record.last, state.today)
                        CheckboxButton(
                            checked = checked,
                            onCheckedChange = { onToggle(group) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("muscle_${group.name}"),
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

@Composable
private fun RecencyDot(recency: Recency) {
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
private fun lastTrainedText(lastTrained: LastTrained): String = when (lastTrained) {
    LastTrained.Never -> stringResource(R.string.last_trained_never)
    LastTrained.Today -> stringResource(R.string.last_trained_today)
    LastTrained.Yesterday -> stringResource(R.string.last_trained_yesterday)
    is LastTrained.DaysAgo ->
        pluralStringResource(R.plurals.last_trained_days_ago, lastTrained.days, lastTrained.days)
    is LastTrained.On -> lastTrained.date.format(shortDateFormatter)
}
