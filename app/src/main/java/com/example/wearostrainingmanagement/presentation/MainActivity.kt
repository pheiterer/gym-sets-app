package com.example.wearostrainingmanagement.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import android.content.Context
import android.os.Build
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import android.content.pm.PackageManager
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.material.Button
import android.Manifest
import androidx.activity.viewModels
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.content.Intent
import com.example.wearostrainingmanagement.service.TimerService
import androidx.core.content.ContextCompat
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import com.example.wearostrainingmanagement.R

class MainActivity : ComponentActivity() {

    private lateinit var timerFinishReceiver: BroadcastReceiver
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        val viewModel: TimerViewModel by viewModels()

        timerFinishReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                viewModel.handleTimerCompletion()
            }
        }
        ContextCompat.registerReceiver(this, timerFinishReceiver, IntentFilter(TimerService.ACTION_TIMER_FINISH), ContextCompat.RECEIVER_NOT_EXPORTED)


        setContent {
            val context = LocalContext.current
            var hasPermissions by remember {
                mutableStateOf(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                    } else {
                        true // No permission needed for older versions
                    }
                )
            }

            val requestPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { isGranted: Boolean ->
                hasPermissions = isGranted
            }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            MaterialTheme {
                // Bind service on create and unbind on destroy
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_START) {
                            viewModel.bindService(applicationContext)
                        } else if (event == Lifecycle.Event.ON_DESTROY) {
                            viewModel.unbindService(applicationContext)
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }
                if (hasPermissions) {
                    MyApp(viewModel)
                } else {
                    PermissionsRequiredScreen {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(timerFinishReceiver)
    }
}

@Composable
fun MyApp(timerViewModel: TimerViewModel = viewModel()) {
    TimerAppScreen(timerViewModel)
}

@Composable
internal fun TimerAppScreen(timerViewModel: TimerViewModel) {
    val context = LocalContext.current
    LaunchedEffect(timerViewModel) {
        timerViewModel.vibrationEffect.collect {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            val vibrationEffect = VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE)
            vibrator.vibrate(vibrationEffect)
        }
    }

    val timerState by timerViewModel.timerState.collectAsStateWithLifecycle()
    val timerText by timerViewModel.timerText.collectAsStateWithLifecycle()
    val activityPhase by timerViewModel.activityPhase.collectAsStateWithLifecycle()
    val currentSet by timerViewModel.currentSet.collectAsStateWithLifecycle()
    val totalSets by timerViewModel.totalSets.collectAsStateWithLifecycle()
    val progress by timerViewModel.progress.collectAsStateWithLifecycle()

    // Picker states are now managed within NumberPickerScreen.
    // ViewModel initialization with defaults might need adjustment if not handled by NumberPickerScreen's defaults.
    // For now, we assume NumberPickerScreen provides initial valid values before starting.

    Column( // Outer Column to switch between Pager UI and Active Timer UI
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        when (activityPhase) {
            ActivityPhase.IDLE -> {
                NumberPickerScreen(
                    onTimerStart = { sets, restTimeSec ->
                        val restMinutes = restTimeSec / 60
                        val restSeconds = restTimeSec % 60

                        timerViewModel.startWorkout(
                            restMinutes = restMinutes,
                            restSeconds = restSeconds,
                            sets = sets
                        )
                    }
                )
            }
            ActivityPhase.COMPLETED -> {
                WorkoutCompletedScreen(
                    onStartAgain = {
                        val restTimeSec = timerViewModel.totalRestTime.value / 1000
                        val restMinutes = restTimeSec / 60
                        val restSeconds = restTimeSec % 60
                        timerViewModel.startWorkout(
                            restMinutes = restMinutes.toInt(),
                            restSeconds = restSeconds.toInt(),
                            sets = totalSets
                        )
                    },
                    onReturnToStart = { timerViewModel.resetTimer() }
                )
            }
            ActivityPhase.REST -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    timerViewModel.toggleStartPause()
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (timerState == TimerState.RUNNING) {
                        CircularProgressIndicator(
                            progress = progress,
                            modifier = Modifier.fillMaxSize(),
                            strokeWidth = 4.dp,
                            indicatorColor = MaterialTheme.colors.primary, // Cor principal do tema (ideal para destaque)
                            trackColor = MaterialTheme.colors.onBackground.copy(alpha = 0.2f) // Cor sutil sobre fundo preto
                        )
                    }

                    // Active Timer Display (remains largely the same)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.rest),
                            style = MaterialTheme.typography.title3,
                            color = MaterialTheme.colors.secondary
                        )
                        Text(
                            text = "Set: $currentSet / $totalSets",
                            style = MaterialTheme.typography.body1
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = timerText,
                                fontSize = 45.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (timerState == TimerState.PAUSED) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = { timerViewModel.resetRestTime() },
                                        modifier = Modifier.size(ButtonDefaults.ExtraSmallButtonSize),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = stringResource(R.string.reset_rest_time),
                                            modifier = Modifier.size(ButtonDefaults.SmallIconSize)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = { timerViewModel.skipSet() },
                                        modifier = Modifier.size(ButtonDefaults.ExtraSmallButtonSize),
                                        colors = ButtonDefaults.buttonColors(backgroundColor = MaterialTheme.colors.secondary)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SkipNext,
                                            contentDescription = stringResource(R.string.skip_set),
                                            modifier = Modifier.size(ButtonDefaults.SmallIconSize)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { timerViewModel.toggleStartPause() },
                                    modifier = Modifier.size(ButtonDefaults.DefaultButtonSize)
                                ) {
                                    Icon(
                                        imageVector = if (timerState == TimerState.RUNNING) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (timerState == TimerState.RUNNING) stringResource(R.string.pause_timer) else stringResource(R.string.resume_timer),
                                        modifier = Modifier.size(ButtonDefaults.DefaultIconSize)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { timerViewModel.resetTimer() },
                                    modifier = Modifier.size(ButtonDefaults.DefaultButtonSize),
                                    colors = ButtonDefaults.buttonColors(backgroundColor = MaterialTheme.colors.error)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Stop,
                                        contentDescription = stringResource(R.string.stop_workout),
                                        modifier = Modifier.size(ButtonDefaults.DefaultIconSize)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WorkoutCompletedScreen(
    onStartAgain: () -> Unit,
    onReturnToStart: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.workout_complete),
            style = MaterialTheme.typography.title2,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onStartAgain,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.start_again))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = onReturnToStart,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.return_to_start))
        }
    }
}

@Composable
fun PermissionsRequiredScreen(onRequestPermissions: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.permissions_required),
            style = MaterialTheme.typography.title2,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.permissions_required_message),
            style = MaterialTheme.typography.body1,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRequestPermissions) {
            Text(stringResource(R.string.grant_permissions))
        }
    }
}
