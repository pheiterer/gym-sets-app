package com.example.wearostrainingmanagement.previews

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.wear.tooling.preview.devices.WearDevices
import com.example.wearostrainingmanagement.presentation.ActivityPhase
import com.example.wearostrainingmanagement.presentation.TimerAppScreen
import com.example.wearostrainingmanagement.presentation.TimerState
import com.example.wearostrainingmanagement.presentation.TimerViewModel
import com.example.wearostrainingmanagement.presentation.theme.WearOsTrainingManagementTheme

@Preview(device = WearDevices.SMALL_ROUND, showSystemUi = true, name = "Idle State")
@Composable
fun TimerAppScreenPreview_Idle() {
    WearOsTrainingManagementTheme {
        TimerAppScreen(timerViewModel = TimerViewModel())
    }
}

@Preview(device = WearDevices.SMALL_ROUND, showSystemUi = true, name = "Running State")
@Composable
fun TimerAppScreenPreview_Rest_Running() {
    val viewModel = TimerViewModel()
    viewModel.setPreviewState(
        phase = ActivityPhase.REST,
        state = TimerState.RUNNING,
        sets = 1,
        time = 10000L
    )
    WearOsTrainingManagementTheme {
        TimerAppScreen(timerViewModel = viewModel)
    }
}

@Preview(device = WearDevices.SMALL_ROUND, showSystemUi = true, name = "Paused State")
@Composable
fun TimerAppScreenPreview_Rest_Paused() {
    val viewModel = TimerViewModel()
    viewModel.setPreviewState(
        phase = ActivityPhase.REST,
        state = TimerState.PAUSED,
        sets = 2,
        time = 15000L
    )
    WearOsTrainingManagementTheme {
        TimerAppScreen(timerViewModel = viewModel)
    }
}

@Preview(device = WearDevices.SMALL_ROUND, showSystemUi = true, name = "Paused State with Reset Button")
@Composable
fun TimerAppScreenPreview_Rest_Paused_With_Reset() {
    val viewModel = TimerViewModel()
    viewModel.setPreviewState(
        phase = ActivityPhase.REST,
        state = TimerState.PAUSED,
        sets = 1,
        time = 5000L
    )
    WearOsTrainingManagementTheme {
        TimerAppScreen(timerViewModel = viewModel)
    }
}

@Preview(device = WearDevices.SMALL_ROUND, showSystemUi = true, name = "Finished State")
@Composable
fun TimerAppScreenPreview_Finished_State() {
    val viewModel = TimerViewModel()
    viewModel.setPreviewState(
        phase = ActivityPhase.COMPLETED,
        state = TimerState.PAUSED,
        sets = 1,
        time = 5000L
    )
    WearOsTrainingManagementTheme {
        TimerAppScreen(timerViewModel = viewModel)
    }
}
