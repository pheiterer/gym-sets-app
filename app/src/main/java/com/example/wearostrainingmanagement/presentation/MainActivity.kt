package com.example.wearostrainingmanagement.presentation

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.wear.compose.material.*
import com.example.wearostrainingmanagement.service.TimerService
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.jvm.java

class MainActivity : ComponentActivity() {

    private val timerViewModel: TimerViewModel by viewModels()
    private var timerService: TimerService? = null
    private var isBound = false

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(className: ComponentName, service: IBinder) {
            val binder = service as TimerService.TimerBinder
            timerService = binder.getService()
            isBound = true

            lifecycleScope.launch {
                timerService?.remainingTimeMillis?.collect { time ->
                    timerViewModel.updateRemainingTime(time)
                }
            }
            lifecycleScope.launch {
                timerService?.isTimerRunning?.collect { isRunning ->
                    timerViewModel.updateTimerState(isRunning)
                }
            }
        }

        override fun onServiceDisconnected(arg0: ComponentName) {
            isBound = false
            timerService = null
        }
    }

    private val timerFinishReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == TimerService.ACTION_TIMER_FINISH) {
                timerViewModel.handleTimerCompletion()
            }
        }
    }

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        val intent = Intent(this, TimerService::class.java)
        bindService(intent, connection, BIND_AUTO_CREATE)
        val filter = IntentFilter(TimerService.ACTION_TIMER_FINISH)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(timerFinishReceiver, filter, RECEIVER_NOT_EXPORTED)
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        }

        setContent {
            MaterialTheme {
                MyApp(timerViewModel) { command ->
                    if (isBound) {
                        when (command) {
                            is TimerCommand.Start -> timerService?.startTimer(command.duration)
                            is TimerCommand.Pause -> timerService?.pauseTimer()
                            is TimerCommand.Stop -> timerService?.stopTimer()
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isBound) {
            unbindService(connection)
            isBound = false
        }
        unregisterReceiver(timerFinishReceiver)
    }
}

@Composable
fun MyApp(timerViewModel: TimerViewModel, onCommand: (TimerCommand) -> Unit) {
    LaunchedEffect(Unit) {
        timerViewModel.command.collectLatest { command ->
            onCommand(command)
        }
    }
    TimerAppScreen(timerViewModel = timerViewModel)
}

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
internal fun TimerAppScreen(timerViewModel: TimerViewModel) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        timerViewModel.vibrationEffect.collect {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(VibratorManager::class.java)
                vibratorManager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Vibrator::class.java)
            }
            val vibrationEffect = VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE)
            vibrator?.vibrate(vibrationEffect)
        }
    }

    val timerState by timerViewModel.timerState.collectAsStateWithLifecycle()
    val timerText by timerViewModel.timerText.collectAsStateWithLifecycle()
    val activityPhase by timerViewModel.activityPhase.collectAsStateWithLifecycle()
    val currentSet by timerViewModel.currentSet.collectAsStateWithLifecycle()
    val totalSets by timerViewModel.totalSets.collectAsStateWithLifecycle()
    val progress by timerViewModel.progress.collectAsStateWithLifecycle()

    Column(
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
                    onStartAgain = { timerViewModel.toggleStartPause() },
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
                            indicatorColor = MaterialTheme.colors.primary,
                            trackColor = MaterialTheme.colors.onBackground.copy(alpha = 0.2f)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Rest",
                            style = MaterialTheme.typography.title3,
                            color = MaterialTheme.colors.secondary
                        )
                        Text(
                            text = "Set: $currentSet / $totalSets",
                            style = MaterialTheme.typography.body1
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        BoxWithConstraints(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            val fontSize = (maxHeight / 2).value.sp
                            Text(
                                text = timerText,
                                fontSize = fontSize,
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
                                Button(
                                    onClick = { timerViewModel.resetRestTime() },
                                    modifier = Modifier.size(ButtonDefaults.ExtraSmallButtonSize),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Reset Rest Time",
                                        modifier = Modifier.size(ButtonDefaults.SmallIconSize)
                                    )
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
                                        contentDescription = if (timerState == TimerState.RUNNING) "Pause" else "Resume",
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
                                        contentDescription = "Stop Workout",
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
            text = "Workout Complete!",
            style = MaterialTheme.typography.title2,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onStartAgain,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Start Again")
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = onReturnToStart,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Return to Start")
        }
    }
}
