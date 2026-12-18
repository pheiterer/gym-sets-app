package com.example.wearostrainingmanagement.presentation

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.wear.ambient.AmbientLifecycleObserver
import androidx.wear.compose.material3.AppScaffold
import com.example.wearostrainingmanagement.health.HealthPermissions
import com.example.wearostrainingmanagement.presentation.theme.GymSetsTheme
import com.example.wearostrainingmanagement.service.TimerService
import com.example.wearostrainingmanagement.tile.TileAction

class MainActivity : ComponentActivity() {

    private lateinit var timerFinishReceiver: BroadcastReceiver
    private var isAmbient by mutableStateOf(false)

    private val ambientCallback = object : AmbientLifecycleObserver.AmbientLifecycleCallback {
        override fun onEnterAmbient(details: AmbientLifecycleObserver.AmbientDetails) {
            isAmbient = true
        }

        override fun onExitAmbient() {
            isAmbient = false
        }

        override fun onUpdateAmbient() {
            // Called periodically (typically once per minute) in ambient mode
        }
    }

    private lateinit var ambientObserver: AmbientLifecycleObserver

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        val viewModel: TimerViewModel by viewModels { TimerViewModel.Factory }
        // A recreated activity must not repeat the tile button that opened it.
        if (savedInstanceState == null) runTileAction(intent)

        ambientObserver = AmbientLifecycleObserver(this, ambientCallback)
        lifecycle.addObserver(ambientObserver)

        timerFinishReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                viewModel.handleTimerCompletion()
            }
        }
        ContextCompat.registerReceiver(
            this,
            timerFinishReceiver,
            IntentFilter(TimerService.ACTION_TIMER_FINISH),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        setContent {
            val context = LocalContext.current
            var hasPermissions by remember {
                mutableStateOf(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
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

            // Notifications are required; heart rate and activity are optional:
            // if denied, the timer works the same and BPM stays hidden.
            val startupPermissionsLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { results ->
                results[Manifest.permission.POST_NOTIFICATIONS]?.let { hasPermissions = it }
            }

            LaunchedEffect(Unit) {
                val wanted = buildList {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    addAll(HealthPermissions.all)
                }.filter {
                    ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
                }
                if (wanted.isNotEmpty()) startupPermissionsLauncher.launch(wanted.toTypedArray())
            }

            GymSetsTheme {
                // Bind the timer service while the activity is started
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_START -> viewModel.bindService(applicationContext)
                            // Clear any orphaned notifications when app comes to foreground
                            Lifecycle.Event.ON_RESUME -> viewModel.clearNotificationIfNeeded()
                            Lifecycle.Event.ON_DESTROY -> viewModel.unbindService(applicationContext)
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                AppScaffold {
                    if (hasPermissions) {
                        TimerAppScreen(viewModel, isAmbient)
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
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        runTileAction(intent)
    }

    private fun runTileAction(intent: Intent?) {
        val action = TileAction.from(intent) ?: return
        val viewModel: TimerViewModel by viewModels { TimerViewModel.Factory }
        viewModel.onTileAction(action)
    }

    override fun onDestroy() {
        super.onDestroy()
        lifecycle.removeObserver(ambientObserver)
        unregisterReceiver(timerFinishReceiver)
    }
}
