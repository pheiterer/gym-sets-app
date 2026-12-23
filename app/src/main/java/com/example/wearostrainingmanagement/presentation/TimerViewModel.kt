package com.example.wearostrainingmanagement.presentation

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.wearostrainingmanagement.appContainer
import com.example.wearostrainingmanagement.data.muscles.MuscleTargets
import com.example.wearostrainingmanagement.data.workout.LastBlock
import com.example.wearostrainingmanagement.data.workout.WorkoutStatus
import com.example.wearostrainingmanagement.tile.TileAction
import androidx.lifecycle.viewModelScope
import com.example.wearostrainingmanagement.service.TimerService
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch


@OptIn(ExperimentalCoroutinesApi::class)
class TimerViewModel(
    /** Saves the sets of a finished or interrupted block for its muscles. */
    private val recordBlock: (MuscleTargets, Int) -> Unit = { _, _ -> },
    /** Tells the tile and complication what the timer is doing. */
    private val publishStatus: (WorkoutStatus) -> Unit = {},
    /** Remembers each started block so the tile can repeat it. */
    private val saveLastBlock: (LastBlock) -> Unit = {},
    private val lastBlock: () -> LastBlock? = { null },
    private val clock: () -> Long = System::currentTimeMillis,
    /** Session hooks: a block started / ended, and the user ended the workout. */
    private val onBlockStarted: () -> Unit = {},
    private val onBlockEnded: () -> Unit = {},
    private val onEndWorkout: () -> Unit = {},
    /** Live heart rate, or null to hide it. */
    val heartRateBpm: StateFlow<Int?> = MutableStateFlow(null),
) : ViewModel() {

    @SuppressLint("StaticFieldLeak") // Service is properly bound/unbound in lifecycle
    private var timerService: TimerService? = null
    private val _isServiceBound = MutableStateFlow(false)

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as TimerService.TimerBinder
            val connected = binder.getService()
            // Only finishes from now on count; on a reconnection to the same
            // service, keep the count so one that happened meanwhile is handled.
            if (connected !== timerService) handledFinishes = connected.finishedCount.value
            timerService = connected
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
                // Vibration is now handled by the TimerService
                if (_currentSet.value < _totalSets.value) {
                    // Pause and wait for user to start next set
                    _currentSet.update { it + 1 }
                    _timerState.update { TimerState.PAUSED }
                    _remainingTimeMillis.update { _restTimeMillis.value }
                } else {
                    finishBlock()
                }
            }
            ActivityPhase.IDLE, ActivityPhase.COMPLETED -> {
                // Should not happen if timer completes in these states, but reset just in case
                _timerState.update { TimerState.RESET }
                _activityPhase.update { ActivityPhase.IDLE }
            }
        }
    }

    private var serviceObserverJobs: List<Job> = emptyList()

    /** [TimerService.finishedCount] up to which finished rests were handled. */
    private var handledFinishes = 0

    private fun observeFinishes(service: TimerService): Job =
        service.finishedCount
            .onEach { count ->
                if (count != handledFinishes) {
                    handledFinishes = count
                    handleTimerCompletion()
                }
            }
            .launchIn(viewModelScope)

    /** Stops the service's timer; a finish not handled yet no longer matters. */
    private fun stopServiceTimer() {
        val service = timerService ?: return
        service.stopTimer()
        handledFinishes = service.finishedCount.value
    }

    private fun observeTimer() {
        // Cancel collectors from a previous connection so they don't pile up.
        serviceObserverJobs.forEach { it.cancel() }
        val service = timerService ?: return
        serviceObserverJobs = listOf(
            service.remainingTimeMillis
                // A stopped service reports 0. Ignore it, or binding after a
                // block started from the tile would wipe the block's rest.
                .onEach { if (it > 0L || service.isTimerRunning.value) _remainingTimeMillis.value = it }
                .launchIn(viewModelScope),
            observeRunningState(service),
            observeFinishes(service),
        )
    }

    private fun observeRunningState(service: TimerService): Job =
        service.isTimerRunning
            .onEach { isRunning ->
                _timerState.value = if (isRunning) TimerState.RUNNING else TimerState.PAUSED
                // Clear notification when app is in foreground and timer is not running
                if (!isRunning && _activityPhase.value == ActivityPhase.IDLE) {
                    service.clearNotification()
                }
            }
            .launchIn(viewModelScope)

    // Core timer states
    private val _remainingTimeMillis = MutableStateFlow(0L)
    private val _timerState = MutableStateFlow(TimerState.RESET)
    val timerState = _timerState.asStateFlow()

    // Set and Rest configuration
    private val _totalSets = MutableStateFlow(1) // Default to 1 set
    val totalSets = _totalSets.asStateFlow()

    private val _currentSet = MutableStateFlow(1)
    val currentSet = _currentSet.asStateFlow()

    private val _restTimeMillis = MutableStateFlow(60_000L) // Default 60 seconds rest
    val totalRestTime = _restTimeMillis.asStateFlow()

    private val _activityPhase = MutableStateFlow(ActivityPhase.IDLE)
    val activityPhase = _activityPhase.asStateFlow()

    val progress = _remainingTimeMillis.map {
        if (_restTimeMillis.value == 0L) 0f
        else (1f - (it.toFloat() / _restTimeMillis.value))
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0f)

    /** True during the last seconds of a running rest, to warn the user it's almost over. */
    val isFinalCountdown = combine(_remainingTimeMillis, _timerState) { millis, state ->
        state == TimerState.RUNNING && millis in 1..FINAL_COUNTDOWN_MILLIS
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val timerText = _remainingTimeMillis
        .map(TimerService::formatCountdown)
        .distinctUntilChanged()
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            "00:00"
        )

    private val _targets = MutableStateFlow<MuscleTargets?>(null)
    val targets = _targets.asStateFlow()

    /**
     * Starts a block of [sets]. [targets] defaults to the previous block's
     * muscles, which is what "Start again" wants.
     */
    fun startWorkout(
        restMinutes: Int,
        restSeconds: Int,
        sets: Int,
        targets: MuscleTargets? = _targets.value,
    ) {
        _targets.value = targets
        val newRestTimeMillis = ((restMinutes * 60 + restSeconds) * 1000L)

        if (newRestTimeMillis < 0L || sets <= 0) {
            if (_restTimeMillis.value < 0L && newRestTimeMillis >= 0L) _restTimeMillis.update{ newRestTimeMillis } // Allow 0 rest
            if (_totalSets.value <= 0 && sets > 0) _totalSets.update { sets }
            return
        }

        _restTimeMillis.update { newRestTimeMillis } // Set rest time
        _totalSets.update { sets }

        _currentSet.update { 1 }
        _activityPhase.update { ActivityPhase.REST }
        _remainingTimeMillis.update { newRestTimeMillis } // Use the validated parameter
        _timerState.update { TimerState.PAUSED }
        saveLastBlock(LastBlock(sets, newRestTimeMillis, targets))
        onBlockStarted()
    }

    /** "End workout" on the completion screen: closes the session and goes back to start. */
    fun endWorkout() {
        onEndWorkout()
        resetTimer()
    }

    /** Runs a button pressed on the tile, which opened the app with it. */
    fun onTileAction(action: TileAction) {
        when (action) {
            TileAction.PLAY_LAST -> {
                if (_activityPhase.value == ActivityPhase.REST) return
                val block = lastBlock() ?: return
                val restSeconds = (block.restMillis / 1000L).toInt()
                startWorkout(restSeconds / 60, restSeconds % 60, block.sets, block.targets)
            }
            TileAction.TOGGLE ->
                if (_activityPhase.value == ActivityPhase.REST) toggleStartPause()
            TileAction.SKIP -> skipSet()
        }
    }

    private var completedAt = 0L

    /** The status as the tile sees it. Running rests carry a wall-clock deadline. */
    internal fun currentStatus(): WorkoutStatus = when (_activityPhase.value) {
        ActivityPhase.IDLE -> WorkoutStatus.Idle
        ActivityPhase.REST -> {
            val running = _timerState.value == TimerState.RUNNING
            WorkoutStatus.Resting(
                set = _currentSet.value,
                totalSets = _totalSets.value,
                restMillis = _restTimeMillis.value,
                targets = _targets.value,
                deadlineEpochMillis = if (running) clock() + _remainingTimeMillis.value else null,
                pausedRemainingMillis = if (running) 0L else _remainingTimeMillis.value,
            )
        }
        ActivityPhase.COMPLETED -> WorkoutStatus.Completed(_targets.value, _totalSets.value, completedAt)
    }

    init {
        // Publish on state changes only. The paused time left is part of the
        // key, but not the running one, which ticks every second.
        val pausedRemaining = combine(_remainingTimeMillis, _timerState) { millis, state ->
            if (state == TimerState.RUNNING) null else millis
        }
        combine(
            _activityPhase, _timerState, _currentSet, _targets, pausedRemaining,
        ) { phase, _, _, _, _ ->
            if (phase == ActivityPhase.COMPLETED && completedAt == 0L) completedAt = clock()
            if (phase != ActivityPhase.COMPLETED) completedAt = 0L
            currentStatus()
        }
            .distinctUntilChanged { old, new -> old.sameStateAs(new) }
            .onEach(publishStatus)
            .launchIn(viewModelScope)
    }


    fun toggleStartPause() {
        when (_timerState.value) {
            TimerState.RUNNING -> {
                timerService?.pauseTimer()
            }
            TimerState.PAUSED -> {
                // Clear completion notification when starting timer
                timerService?.clearNotification()
                timerService?.startTimer(_remainingTimeMillis.value)
            }
            TimerState.RESET -> {
                // This should now be the entry point for starting a new workout
                startWorkout(
                    restMinutes = _restTimeMillis.value.toInt() / 1000 / 60,
                    restSeconds = (_restTimeMillis.value.toInt() / 1000) % 60,
                    sets = _totalSets.value
                )
            }
        }
    }

    fun resetTimer() {
        recordInterruptedBlock()
        stopServiceTimer()
        _activityPhase.update { ActivityPhase.IDLE }
        _timerState.update { TimerState.RESET }
        _currentSet.update { 1 }
        _remainingTimeMillis.update { _restTimeMillis.value.takeIf { it >= 0 } ?: 0L }
    }

    fun resetRestTime() {
        _remainingTimeMillis.update { _restTimeMillis.value }
    }

    fun skipSet() {
        when (_activityPhase.value) {
            ActivityPhase.REST -> {
                // Stop the current timer if running
                stopServiceTimer()
                
                if (_currentSet.value < _totalSets.value) {
                    // Move to next set
                    _currentSet.update { it + 1 }
                    _timerState.update { TimerState.PAUSED }
                    _remainingTimeMillis.update { _restTimeMillis.value }
                } else {
                    finishBlock()
                }
            }
            else -> {
                // Do nothing for other phases
            }
        }
    }

    fun clearNotificationIfNeeded() {
        // Clear notification if we're in idle state or timer is not running
        if (_activityPhase.value == ActivityPhase.IDLE || 
            (_timerState.value != TimerState.RUNNING && _activityPhase.value != ActivityPhase.REST)) {
            timerService?.clearNotification()
        }
    }

    override fun onCleared() {
        super.onCleared()
        // Closing the app mid-block keeps the sets already done.
        recordInterruptedBlock()
        // Clean up service connections and coroutines
        stopServiceTimer()
        publishStatus(WorkoutStatus.Idle)
    }

    /** All sets done: save them and show the completion screen. */
    private fun finishBlock() {
        _activityPhase.update { ActivityPhase.COMPLETED }
        _timerState.update { TimerState.RESET }
        _targets.value?.let { recordBlock(it, _totalSets.value) }
        onBlockEnded()
    }

    private fun recordInterruptedBlock() {
        if (_activityPhase.value != ActivityPhase.REST) return
        _targets.value?.let { recordBlock(it, setsDone()) }
        onBlockEnded()
    }

    /**
     * Sets finished so far. The current set counts once its rest has started:
     * the user presses play right after finishing the set.
     */
    internal fun setsDone(): Int {
        val restStarted = _timerState.value == TimerState.RUNNING ||
            _remainingTimeMillis.value < _restTimeMillis.value
        return _currentSet.value - 1 + if (restStarted) 1 else 0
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

    companion object {
        const val FINAL_COUNTDOWN_MILLIS = 10_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = this[APPLICATION_KEY]!!.appContainer
                val status = container.workoutStatusRepository
                TimerViewModel(
                    recordBlock = container.muscleRepository::recordBlock,
                    publishStatus = status::publish,
                    saveLastBlock = status::saveLastBlock,
                    lastBlock = { status.lastBlock.value },
                    onBlockStarted = container::onBlockStarted,
                    onBlockEnded = container::onBlockEnded,
                    onEndWorkout = container::endWorkout,
                    heartRateBpm = container.heartRateBpm,
                )
            }
        }
    }
}

/**
 * Same state apart from a running deadline that moved by less than a second,
 * which only reflects when the status was computed.
 */
private fun WorkoutStatus.sameStateAs(other: WorkoutStatus): Boolean {
    if (this !is WorkoutStatus.Resting || other !is WorkoutStatus.Resting) return this == other
    val a = deadlineEpochMillis
    val b = other.deadlineEpochMillis
    if ((a == null) != (b == null)) return false
    val closeDeadline = a == null || b == null || kotlin.math.abs(a - b) < 1_000L
    return closeDeadline && copy(deadlineEpochMillis = b) == other
}
