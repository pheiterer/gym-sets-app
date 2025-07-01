package com.example.wearostrainingmanagement.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter

sealed interface TimerCommand {
    data class Start(val duration: Long) : TimerCommand
    object Pause : TimerCommand
    object Stop : TimerCommand
}

class TimerViewModel : ViewModel() {

    private val _command = MutableSharedFlow<TimerCommand>()
    val command = _command.asSharedFlow()

    private val _vibrationEffect = MutableSharedFlow<Unit>(replay = 0)
    val vibrationEffect = _vibrationEffect.asSharedFlow()

    private val _remainingTimeMillis = MutableStateFlow(0L)

    private val _timerState = MutableStateFlow(TimerState.RESET)
    val timerState = _timerState.asStateFlow()

    private val _totalSets = MutableStateFlow(1)
    val totalSets = _totalSets.asStateFlow()

    private val _currentSet = MutableStateFlow(1)
    val currentSet = _currentSet.asStateFlow()

    private val _restTimeMillis = MutableStateFlow(15000L)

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

    fun updateRemainingTime(time: Long) {
        _remainingTimeMillis.value = time
    }

    fun updateTimerState(isRunning: Boolean) {
        val newState = if (isRunning) TimerState.RUNNING else TimerState.PAUSED
        if (_timerState.value != TimerState.RESET) { // Avoid overriding RESET state
            _timerState.value = newState
        }
    }

    fun handleTimerCompletion() {
        when (_activityPhase.value) {
            ActivityPhase.REST -> {
                viewModelScope.launch {
                    _vibrationEffect.emit(Unit)
                }
                if (_currentSet.value < _totalSets.value) {
                    _currentSet.value += 1
                    _timerState.value = TimerState.PAUSED
                    _remainingTimeMillis.value = _restTimeMillis.value
                } else {
                    _activityPhase.value = ActivityPhase.COMPLETED
                    _timerState.value = TimerState.RESET
                }
            }
            else -> {
                _timerState.value = TimerState.RESET
                _activityPhase.value = ActivityPhase.IDLE
            }
        }
    }

    fun startWorkout(restMinutes: Int, restSeconds: Int, sets: Int) {
        val newRestTimeMillis = ((restMinutes * 60 + restSeconds) * 1000L)

        if (newRestTimeMillis <= 0L || sets <= 0) return

        _restTimeMillis.value = newRestTimeMillis
        _totalSets.value = sets
        _currentSet.value = 1
        _activityPhase.value = ActivityPhase.REST
        _remainingTimeMillis.value = newRestTimeMillis
        _timerState.value = TimerState.PAUSED // Start in paused state
    }

    fun toggleStartPause() {
        viewModelScope.launch {
            if (_activityPhase.value == ActivityPhase.COMPLETED || _timerState.value == TimerState.RESET) {
                _currentSet.value = 1
                _activityPhase.value = ActivityPhase.REST
                _remainingTimeMillis.value = _restTimeMillis.value
                _timerState.value = TimerState.PAUSED
            } else if (_timerState.value == TimerState.RUNNING) {
                _command.emit(TimerCommand.Pause)
            } else {
                if (_remainingTimeMillis.value > 0) {
                    _command.emit(TimerCommand.Start(_remainingTimeMillis.value))
                }
            }
        }
    }

    fun resetTimer() {
        viewModelScope.launch {
            _command.emit(TimerCommand.Stop)
        }
        _activityPhase.value = ActivityPhase.IDLE
        _timerState.value = TimerState.RESET
        _currentSet.value = 1
        _remainingTimeMillis.value = _restTimeMillis.value
    }

    fun resetRestTime() {
        if (_timerState.value == TimerState.PAUSED) {
            _remainingTimeMillis.value = _restTimeMillis.value
        }
    }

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
