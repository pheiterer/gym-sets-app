package com.example.wearostrainingmanagement.presentation

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.ExperimentalWearFoundationApi
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Picker
import androidx.wear.compose.material.PickerState
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.rememberPickerState
import com.example.wearostrainingmanagement.R

const val MUSCLES_PAGE = 0
const val SETS_PAGE = 1
const val REST_PAGE = 2
const val TOTAL_PAGES = 3

private val setsRange = (1..20).toList()
private val restTimeRange = (0..180 step 5).toList() // 0 to 3 minutes, 5s steps
private const val DEFAULT_SETS = 3
private const val DEFAULT_REST_SECONDS = 60

/** Holds the setup screen's state so it survives navigating to other screens. */
@OptIn(ExperimentalFoundationApi::class)
class WorkoutSetupState(
    val pagerState: PagerState,
    val setsPickerState: PickerState,
    val restPickerState: PickerState,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun rememberWorkoutSetupState(): WorkoutSetupState {
    // The app opens on the Sets page; Muscles is one swipe to the right.
    val pagerState = rememberPagerState(initialPage = SETS_PAGE) { TOTAL_PAGES }
    val setsPickerState = rememberPickerState(
        initialNumberOfOptions = setsRange.size,
        initiallySelectedOption = setsRange.indexOf(DEFAULT_SETS)
    )
    val restPickerState = rememberPickerState(
        initialNumberOfOptions = restTimeRange.size,
        initiallySelectedOption = restTimeRange.indexOf(DEFAULT_REST_SECONDS)
    )
    return remember(pagerState, setsPickerState, restPickerState) {
        WorkoutSetupState(pagerState, setsPickerState, restPickerState)
    }
}

@OptIn(ExperimentalWearFoundationApi::class, ExperimentalFoundationApi::class)
@Composable
fun NumberPickerScreen(
    onTimerStart: (sets: Int, restTimeSeconds: Int) -> Unit,
    setupState: WorkoutSetupState = rememberWorkoutSetupState(),
    musclesPage: @Composable () -> Unit = {},
) {
    val pagerState = setupState.pagerState
    val setsPickerState = setupState.setsPickerState
    val restPickerState = setupState.restPickerState

    val selectedSets by remember { derivedStateOf { setsRange[setsPickerState.selectedOption] } }
    val selectedRestTime by remember { derivedStateOf { restTimeRange[restPickerState.selectedOption] } }

    Box(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            when (page) {
                MUSCLES_PAGE -> musclesPage()
                SETS_PAGE -> PickerPage(
                    pickerState = setsPickerState,
                    label = "Sets",
                    valueSuffix = "",
                    options = setsRange,
                )
                REST_PAGE -> PickerPage(
                    pickerState = restPickerState,
                    label = "Rest Time",
                    valueSuffix = "s",
                    options = restTimeRange,
                    showPlayButton = true,
                    onPlayClick = {
                        onTimerStart(selectedSets, selectedRestTime)
                    }
                )
            }
        }

        // Page indicators (dots)
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            repeat(TOTAL_PAGES) { iteration ->
                val color = if (pagerState.currentPage == iteration) MaterialTheme.colors.primary else MaterialTheme.colors.onBackground.copy(alpha = 0.5f)
                Box(
                    modifier = Modifier
                        .padding(2.dp)
                        .size(6.dp)
                        .background(color, shape = MaterialTheme.shapes.small)
                )
            }
        }
    }
}

@Composable
fun PickerPage(
    pickerState: PickerState,
    label: String,
    valueSuffix: String,
    options: List<Int>,
    showPlayButton: Boolean = false,
    onPlayClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = label, style = MaterialTheme.typography.caption1)
        Spacer(modifier = Modifier.height(8.dp))
        Picker(
            state = pickerState,
            modifier = Modifier
                .size(100.dp, 100.dp)
                .testTag("$label picker"),
            separation = 2.dp,
            gradientRatio = 0.3f,
            contentDescription = "$label picker"
        ) { optionIndex ->
            Text(
                text = "${options[optionIndex]}$valueSuffix",
                style = MaterialTheme.typography.display1.copy(fontSize = 30.sp),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }

        if (showPlayButton) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onPlayClick,
                colors = ButtonDefaults.buttonColors(backgroundColor = MaterialTheme.colors.secondary)
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.start_timer)
                )
            }
        }
    }
}
