package com.example.wearostrainingmanagement.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import com.example.wearostrainingmanagement.service.TimerService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder


@OptIn(ExperimentalCoroutinesApi::class)
class TimerViewModel : ViewModel() {

    private var timerService: TimerService? = null
    private val _isServiceBound = MutableStateFlow(false)

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as TimerService.TimerBinder
            timerService = binder.getService()
            _isServiceBound.value = true
            observeTimer()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            timerService = null
            _isServiceBound.value = false
        }
    }

    fun bindService(context: Context) {
        Intent(context, TimerService::class.java).also { intent ->
            context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        }
    }

    fun unbindService(context: Context) {
        if (_isServiceBound.value) {
            context.unbindService(serviceConnection)
            _isServiceBound.value = false
        }
    }

    fun handleTimerCompletion() {
        when (_activityPhase.value) {
            ActivityPhase.REST -> {
                viewModelScope.launch {
                    _vibrationEffect.emit(Unit)
                }
                if (_currentSet.value < _totalSets.value) {
                    // Pause and wait for user to start next set
                    _currentSet.update { it + 1 }
                    _timerState.update { TimerState.PAUSED }
                    _remainingTimeMillis.update { _restTimeMillis.value }
                } else {
                    // All sets completed
                    _activityPhase.update { ActivityPhase.COMPLETED }
                    _timerState.update { TimerState.RESET } // Or a new "FINISHED" state
                }
            }
            ActivityPhase.IDLE, ActivityPhase.COMPLETED -> {
                // Should not happen if timer completes in these states, but reset just in case
                _timerState.update { TimerState.RESET }
                _activityPhase.update { ActivityPhase.IDLE }
            }
        }
    }

    private fun observeTimer() {
        timerService?.remainingTimeMillis
            ?.onEach { _remainingTimeMillis.value = it }
            ?.launchIn(viewModelScope)

        timerService?.isTimerRunning
            ?.onEach { isRunning ->
                _timerState.value = if (isRunning) TimerState.RUNNING else TimerState.PAUSED
            }
            ?.launchIn(viewModelScope)
    }

    private val _vibrationEffect = MutableSharedFlow<Unit>(replay = 0)
    val vibrationEffect = _vibrationEffect.asSharedFlow()

    // Core timer states
    private val _remainingTimeMillis = MutableStateFlow(0L)
    private val _timerState = MutableStateFlow(TimerState.RESET)
    val timerState = _timerState.asStateFlow()

    // Set and Rest configuration
    private val _totalSets = MutableStateFlow(1) // Default to 1 set
    val totalSets = _totalSets.asStateFlow()

    private val _currentSet = MutableStateFlow(1)
    val currentSet = _currentSet.asStateFlow()

    private val _restTimeMillis = MutableStateFlow(15000L) // Default 15 seconds rest
    val totalRestTime = _restTimeMillis.asStateFlow()

    private val _activityPhase = MutableStateFlow(ActivityPhase.IDLE)
    val activityPhase = _activityPhase.asStateFlow()

    val progress = _remainingTimeMillis.map {
        if (_restTimeMillis.value == 0L) 0f
        else (1f - (it.toFloat() / _restTimeMillis.value))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0f)

    private val formatter = DateTimeFormatter.ofPattern("mm:ss")
    val timerText = _remainingTimeMillis
        .map { millis ->
            val time = if (millis < 0L) 0L else millis
            LocalTime.ofNanoOfDay(time * 1_000_000).format(formatter)
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            "00:00"
        )

    init {
        // Timer logic is now managed by the service.
        // The broadcast receiver in MainActivity will call handleTimerCompletion.
    }

    fun startWorkout(restMinutes: Int, restSeconds: Int, sets: Int) {
        val newRestTimeMillis = ((restMinutes * 60 + restSeconds) * 1000L) + 100L

        if (newRestTimeMillis <= 0L || sets <= 0) {
            if (_restTimeMillis.value < 0L && newRestTimeMillis >= 0L) _restTimeMillis.update{ newRestTimeMillis } // Allow 0 rest
            if (_totalSets.value <= 0 && sets > 0) _totalSets.update { sets }
            return
        }

        _restTimeMillis.update { newRestTimeMillis } // Set rest time
        _totalSets.update { sets }

        _currentSet.update { 1 }
        _activityPhase.update { ActivityPhase.REST }
        _remainingTimeMillis.update { newRestTimeMillis } // Use the validated parameter
        timerService?.startTimer(newRestTimeMillis)
    }


    fun toggleStartPause() {
        if (_timerState.value == TimerState.RUNNING) {
            timerService?.pauseTimer()
        } else {
            if (_remainingTimeMillis.value > 0) {
                timerService?.startTimer(_remainingTimeMillis.value)
            } else {
                 startWorkout(
                    restMinutes = _restTimeMillis.value.toInt() / 1000 / 60,
                    restSeconds = (_restTimeMillis.value.toInt() / 1000) % 60,
                    sets = _totalSets.value
                )
            }
        }
    }

    fun resetTimer() {
        timerService?.stopTimer()
        _activityPhase.update { ActivityPhase.IDLE }
        _timerState.update { TimerState.RESET }
        _currentSet.update { 1 }
        _remainingTimeMillis.update { _restTimeMillis.value.takeIf { it >= 0 } ?: 0L }
    }

    fun resetRestTime() {
        _remainingTimeMillis.update { _restTimeMillis.value }
    }

    override fun onCleared() {
        // The service is unbound in MainActivity's onDestroy
        super.onCleared()
    }

    // onCleared() remains the same
    // override fun onCleared() {
    //     super.onCleared()
    // }

    internal fun setPreviewState(
        phase: ActivityPhase,
        state: TimerState,
        sets: Int,
        time: Long
    ) {
        _activityPhase.value = phase
        _timerState.value = state
        _currentSet.value = sets
        _remainingTimeMillis.value = time
    }
}
