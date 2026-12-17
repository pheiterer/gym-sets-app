package com.example.wearostrainingmanagement.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.pager.HorizontalPager
import androidx.wear.compose.foundation.pager.PagerState
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.HorizontalPagerScaffold
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.PickerGroup
import androidx.wear.compose.material3.PickerState
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.rememberPickerState
import com.example.wearostrainingmanagement.R

const val MUSCLES_PAGE = 0
const val SETUP_PAGE = 1
const val TOTAL_PAGES = 2

private val setsRange = (1..20).toList()
private val restTimeRange = (0..180 step 5).toList() // 0 to 3 minutes, 5s steps
private const val DEFAULT_SETS = 3
private const val DEFAULT_REST_SECONDS = 60
private const val SETS_PICKER = 0
private const val REST_PICKER = 1

/** Holds the setup screen's state so it survives navigating to other screens. */
class WorkoutSetupState(
    val pagerState: PagerState,
    val setsPickerState: PickerState,
    val restPickerState: PickerState,
    selectedPicker: MutableIntState,
) {
    var selectedPicker by selectedPicker

    val sets: Int get() = setsRange[setsPickerState.selectedOptionIndex]
    val restSeconds: Int get() = restTimeRange[restPickerState.selectedOptionIndex]
}

@Composable
fun rememberWorkoutSetupState(): WorkoutSetupState {
    // The app opens on the setup page; Muscles is one swipe to the right.
    val pagerState = rememberPagerState(initialPage = SETUP_PAGE) { TOTAL_PAGES }
    val setsPickerState = rememberPickerState(
        initialNumberOfOptions = setsRange.size,
        initiallySelectedIndex = setsRange.indexOf(DEFAULT_SETS),
        shouldRepeatOptions = false
    )
    val restPickerState = rememberPickerState(
        initialNumberOfOptions = restTimeRange.size,
        initiallySelectedIndex = restTimeRange.indexOf(DEFAULT_REST_SECONDS),
        shouldRepeatOptions = false
    )
    val selectedPicker = rememberSaveable { mutableIntStateOf(SETS_PICKER) }
    return remember(pagerState, setsPickerState, restPickerState, selectedPicker) {
        WorkoutSetupState(pagerState, setsPickerState, restPickerState, selectedPicker)
    }
}

/** Pager with the Muscles summary and the workout setup. */
@Composable
fun SetupPager(
    setupState: WorkoutSetupState,
    onTimerStart: (sets: Int, restTimeSeconds: Int) -> Unit,
    musclesPage: @Composable () -> Unit,
) {
    HorizontalPagerScaffold(pagerState = setupState.pagerState) {
        HorizontalPager(state = setupState.pagerState) { page ->
            when (page) {
                MUSCLES_PAGE -> musclesPage()
                SETUP_PAGE -> WorkoutSetupScreen(setupState, onTimerStart)
            }
        }
    }
}

/** Sets and rest side by side, with Start on the edge button. */
@Composable
private fun WorkoutSetupScreen(
    setupState: WorkoutSetupState,
    onTimerStart: (sets: Int, restTimeSeconds: Int) -> Unit,
) {
    val setsDescription = stringResource(R.string.sets_picker)
    val restDescription = stringResource(R.string.rest_picker)

    ScreenScaffold { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 28.dp, bottom = 44.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row {
                    PickerLabel(stringResource(R.string.sets))
                    PickerLabel(stringResource(R.string.rest))
                }
                PickerGroup(
                    // Keep both pickers in place so they stay under their labels.
                    autoCenter = false,
                    selectedPickerState = if (setupState.selectedPicker == SETS_PICKER)
                        setupState.setsPickerState else setupState.restPickerState,
                ) {
                    PickerGroupItem(
                        pickerState = setupState.setsPickerState,
                        selected = setupState.selectedPicker == SETS_PICKER,
                        onSelected = { setupState.selectedPicker = SETS_PICKER },
                        contentDescription = { "$setsDescription, ${setupState.sets}" },
                        modifier = Modifier.size(PICKER_WIDTH, PICKER_HEIGHT),
                    ) { index, _ ->
                        PickerOption(setsRange[index].toString())
                    }
                    PickerGroupItem(
                        pickerState = setupState.restPickerState,
                        selected = setupState.selectedPicker == REST_PICKER,
                        onSelected = { setupState.selectedPicker = REST_PICKER },
                        contentDescription = { "$restDescription, ${formatRest(setupState.restSeconds)}" },
                        modifier = Modifier.size(PICKER_WIDTH, PICKER_HEIGHT),
                    ) { index, _ ->
                        PickerOption(formatRest(restTimeRange[index]))
                    }
                }
            }

            EdgeButton(
                onClick = { onTimerStart(setupState.sets, setupState.restSeconds) },
                modifier = Modifier.align(Alignment.BottomCenter),
                buttonSize = EdgeButtonSize.ExtraSmall
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.start_timer)
                )
            }
        }
    }
}

private val PICKER_WIDTH = 76.dp
private val PICKER_HEIGHT = 96.dp

@Composable
private fun PickerLabel(text: String) {
    Text(
        text = text,
        modifier = Modifier.width(PICKER_WIDTH),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun PickerOption(text: String) {
    Text(
        text = text,
        fontSize = 26.sp,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurface
    )
}

/** Shows rest as m:ss, e.g. 1:00 or 0:45. */
internal fun formatRest(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)
