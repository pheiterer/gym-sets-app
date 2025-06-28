package com.example.wearostrainingmanagement.presentation

import android.util.Log // Added for logging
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
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import com.example.wearostrainingmanagement.presentation.ActivityPhase // Added import


@OptIn(ExperimentalCoroutinesApi::class)
class TimerViewModel : ViewModel() {

    private val TAG = "TimerViewModelLogs" // Logging tag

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
    val restTimeMillis = _restTimeMillis.asStateFlow()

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
        timerState
            .flatMapLatest { state ->
                getCountdownFlow(isRunning = state == TimerState.RUNNING && _remainingTimeMillis.value > 0)
            }
            .onEach {
                _remainingTimeMillis.update { currentTime ->
                    val newTime = currentTime - 100 // Countdown interval
                    if (newTime <= 0L) {
                        handleTimerCompletion()
                        0L
                    } else {
                        newTime
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun handleTimerCompletion() {
        when (_activityPhase.value) {
            ActivityPhase.REST -> {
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
        // If the timer was running, it should continue with the new phase/time
        // If it was paused, it remains paused with the new phase/time loaded
    }

    fun setRestTime(minutes: Int, seconds: Int) {
        val totalMillis = (minutes * 60 + seconds) * 1000L
        Log.d(TAG, "setRestTime: $minutes min, $seconds sec (total: $totalMillis ms). Current _restTimeMillis: ${_restTimeMillis.value}")
        if (totalMillis > 0) {
            _restTimeMillis.update { totalMillis }
            Log.d(TAG, "setRestTime: Updated _restTimeMillis to $totalMillis.")
        } else {
            _restTimeMillis.update { 0L } // Explicitly set to 0
            Log.d(TAG, "setRestTime: totalMillis was 0 or less. _restTimeMillis set to 0.")
        }
    }

    fun setTotalSets(sets: Int) {
        Log.d(TAG, "setTotalSets: $sets sets. Current _totalSets: ${_totalSets.value}")
        if (sets > 0) {
            _totalSets.update { sets }
            Log.d(TAG, "setTotalSets: Updated _totalSets to $sets.")
        } else {
            _totalSets.update { 1 } // Default to 1 if invalid
            Log.d(TAG, "setTotalSets: sets was 0 or less. _totalSets defaulted to 1.")
        }
    }

    fun startWorkout(restMinutes: Int, restSeconds: Int, sets: Int) {
        val newRestTimeMillis = ((restMinutes * 60 + restSeconds) * 1000L) + 100L
        Log.d(TAG, "startWorkout: Received restTime: $restMinutes min $restSeconds sec ($newRestTimeMillis ms), sets: $sets")
        Log.d(TAG, "startWorkout: Current ViewModel _restTimeMillis: ${_restTimeMillis.value}, _totalSets: ${_totalSets.value}")

        if (newRestTimeMillis <= 0L || sets <= 0) {
            Log.w(TAG, "startWorkout: Validation FAILED. Rest time or sets invalid from parameters.")
            if (_restTimeMillis.value < 0L && newRestTimeMillis >= 0L) _restTimeMillis.update{ newRestTimeMillis } // Allow 0 rest
            if (_totalSets.value <= 0 && sets > 0) _totalSets.update { sets }
            return
        }
        Log.d(TAG, "startWorkout: Validation PASSED with parameters.")

        // Update the ViewModel's primary configuration with these new values
        _restTimeMillis.update { newRestTimeMillis } // Set rest time
        _totalSets.update { sets }

        _timerState.update { TimerState.PAUSED }
        _currentSet.update { 1 }
        _activityPhase.update { ActivityPhase.REST }
        _remainingTimeMillis.update { newRestTimeMillis } // Use the validated parameter
        Log.d(TAG, "startWorkout: Workout STARTED. Phase: REST, State: PAUSED, Remaining: $newRestTimeMillis, Sets: $sets")
    }


    fun toggleStartPause() {
        Log.d(TAG, "toggleStartPause: Current phase: ${activityPhase.value}, state: ${timerState.value}")
        // If IDLE or COMPLETED, and trying to start/resume, initiate a new workout.
        if ((_activityPhase.value == ActivityPhase.IDLE || _activityPhase.value == ActivityPhase.COMPLETED) &&
            (_timerState.value == TimerState.RESET || _timerState.value == TimerState.PAUSED)) {
            if (_restTimeMillis.value > 0 && _totalSets.value > 0) {
                // When starting from IDLE/COMPLETED via toggle, use current ViewModel values for all params
                startWorkout(
                    restMinutes = _restTimeMillis.value.toInt() / 1000 / 60,
                    restSeconds = (_restTimeMillis.value.toInt() / 1000) % 60,
                    sets = _totalSets.value
                )
            }
            return
        }

        // Standard toggle for RUNNING/PAUSED states during WORK or REST phases
        when (_timerState.value) {
            TimerState.RUNNING -> _timerState.update { TimerState.PAUSED }
            TimerState.PAUSED -> {
                if (_remainingTimeMillis.value > 0L) {
                    _timerState.update { TimerState.RUNNING }
                } else {
                    // If paused and time is zero, might mean it was paused right at completion
                    // Or an edge case. Resetting or handling specific phase logic might be needed.
                    handleTimerCompletion() // Re-evaluate based on current phase
                }
            }
            TimerState.RESET -> {
                 if (_activityPhase.value == ActivityPhase.IDLE || _activityPhase.value == ActivityPhase.COMPLETED) {
                    // When toggling from RESET in IDLE/COMPLETED, we should use the *current* ViewModel values
                    // which should have been updated by the pickers' LaunchedEffects.
                    // The startWorkout function called by the button will pass explicit picker values.
                    // This path in toggleStartPause is more for resuming a paused-then-reset-mid-workout scenario,
                    // or if another UI element could trigger a start without explicit parameters.
                    // For now, relying on the button's startWorkout call with parameters is safer.
                    if (_restTimeMillis.value > 0 && _totalSets.value > 0) {
                        // Re-initialize with current ViewModel state if trying to "resume" from a generic reset.
                        _currentSet.update { 1 }
                        _activityPhase.update { ActivityPhase.REST }
                        _remainingTimeMillis.update { _restTimeMillis.value }
                        _timerState.update { TimerState.RUNNING }
                        Log.d(TAG, "toggleStartPause: Resuming from RESET with current ViewModel values.")
                    } else {
                        Log.w(TAG, "toggleStartPause: Cannot resume from RESET, rest time or sets invalid in ViewModel.")
                    }
                 } else if (_remainingTimeMillis.value > 0L) { // If reset mid-phase (e.g. after config change)
                    _timerState.update { TimerState.RUNNING }
                 }
            }
        }
    }

    fun resetTimer() {
        Log.d(TAG, "resetTimer: Called. Current _restTimeMillis: ${_restTimeMillis.value}")
        _activityPhase.update { ActivityPhase.IDLE }
        _timerState.update { TimerState.RESET }
        _currentSet.update { 1 }
        // When resetting, remaining time should reflect the currently configured rest time for the IDLE screen
        _remainingTimeMillis.update { _restTimeMillis.value.takeIf { it >= 0 } ?: 0L } // Allow 0
        Log.d(TAG, "resetTimer: Reset complete. Phase: IDLE, State: RESET, Remaining: ${_remainingTimeMillis.value}")
        // Note: MainActivity's LaunchedEffect(activityPhase) will re-push picker values to ViewModel
        // ensuring consistency if pickers were changed before reset.
    }

    /**
     * Flow that emits every 100ms when the timer should be running and has time.
     */
    private fun getCountdownFlow(isRunning: Boolean): Flow<Unit> {
        return flow {
            // Ensure that the flow only emits if the timer is running,
            // and there's an active phase (REST) with time remaining.
            while (isRunning &&
                   (_activityPhase.value == ActivityPhase.REST) &&
                   _remainingTimeMillis.value > 0) {
                emit(Unit)
                delay(100) // Countdown interval
            }
        }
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
