package com.example.wearostrainingmanagement.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import com.example.wearostrainingmanagement.data.muscles.MuscleGroup
import com.example.wearostrainingmanagement.data.muscles.MuscleTargets

@ExperimentalCoroutinesApi
class TimerViewModelTest {

    private lateinit var viewModel: TimerViewModel

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = TimerViewModel()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is correct`() = runTest {
        assertEquals(TimerState.RESET, viewModel.timerState.value)
        assertEquals(ActivityPhase.IDLE, viewModel.activityPhase.value)
        assertEquals(1, viewModel.currentSet.value)
        assertEquals(1, viewModel.totalSets.value)
        assertEquals("00:00", viewModel.timerText.value)
    }

    @Test
    fun `startWorkout updates state correctly`() = runTest {
        viewModel.startWorkout(1, 30, 5)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(ActivityPhase.REST, viewModel.activityPhase.value)
        assertEquals(TimerState.PAUSED, viewModel.timerState.value)
        assertEquals(5, viewModel.totalSets.value)
        assertEquals(1, viewModel.currentSet.value)
        assertEquals(90000L, viewModel.totalRestTime.value)
        assertEquals("01:30", viewModel.timerText.value)
    }

    @Test
    fun `startWorkout with invalid values does not update`() = runTest {
        viewModel.startWorkout(-1, -30, -5)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(ActivityPhase.IDLE, viewModel.activityPhase.value)
        assertEquals(TimerState.RESET, viewModel.timerState.value)
    }

    @Test
    fun `resetTimer resets the state`() = runTest {
        viewModel.startWorkout(1, 0, 3)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.resetTimer()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(ActivityPhase.IDLE, viewModel.activityPhase.value)
        assertEquals(TimerState.RESET, viewModel.timerState.value)
        assertEquals(1, viewModel.currentSet.value)
        assertEquals("01:00", viewModel.timerText.value)
    }

    @Test
    fun `handleTimerCompletion moves to next set`() = runTest {
        viewModel.startWorkout(0, 10, 3)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.setPreviewState(ActivityPhase.REST, TimerState.RUNNING, 1, 0L)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.handleTimerCompletion()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(ActivityPhase.REST, viewModel.activityPhase.value)
        assertEquals(TimerState.PAUSED, viewModel.timerState.value)
        assertEquals(2, viewModel.currentSet.value)
    }

    @Test
    fun `handleTimerCompletion finishes workout`() = runTest {
        viewModel.startWorkout(0, 10, 1)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.setPreviewState(ActivityPhase.REST, TimerState.RUNNING, 1, 0L)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.handleTimerCompletion()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(ActivityPhase.COMPLETED, viewModel.activityPhase.value)
        assertEquals(TimerState.RESET, viewModel.timerState.value)
    }

    @Test
    fun `toggleStartPause transitions through states`() = runTest {
        viewModel.toggleStartPause()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(TimerState.PAUSED, viewModel.timerState.value)
        assertEquals(ActivityPhase.REST, viewModel.activityPhase.value)

        viewModel.setPreviewState(ActivityPhase.REST, TimerState.RUNNING, 1, 5000L)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.toggleStartPause()
        testDispatcher.scheduler.advanceUntilIdle()
    }

    @Test
    fun `resetRestTime updates remaining time`() = runTest {
        viewModel.startWorkout(1, 0, 3)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.setPreviewState(ActivityPhase.REST, TimerState.PAUSED, 1, 30000L)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("00:30", viewModel.timerText.value)

        viewModel.resetRestTime()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("01:00", viewModel.timerText.value)
    }

    @Test
    fun `skipSet advances to next set when sets remaining`() = runTest {
        viewModel.startWorkout(1, 0, 3)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, viewModel.currentSet.value)
        assertEquals(ActivityPhase.REST, viewModel.activityPhase.value)

        viewModel.skipSet()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2, viewModel.currentSet.value)
        assertEquals(ActivityPhase.REST, viewModel.activityPhase.value)
        assertEquals(TimerState.PAUSED, viewModel.timerState.value)
    }

    @Test
    fun `skipSet completes workout when on last set`() = runTest {
        viewModel.startWorkout(1, 0, 2)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.setPreviewState(ActivityPhase.REST, TimerState.PAUSED, 2, 30000L)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.skipSet()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(ActivityPhase.COMPLETED, viewModel.activityPhase.value)
        assertEquals(TimerState.RESET, viewModel.timerState.value)
    }

    @Test
    fun `skipSet does nothing when not in rest phase`() = runTest {
        assertEquals(ActivityPhase.IDLE, viewModel.activityPhase.value)
        val initialSet = viewModel.currentSet.value

        viewModel.skipSet()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(ActivityPhase.IDLE, viewModel.activityPhase.value)
        assertEquals(initialSet, viewModel.currentSet.value)
    }

    @Test
    fun `timerText rounds up partial seconds`() = runTest {
        viewModel.setPreviewState(ActivityPhase.REST, TimerState.RUNNING, 1, 59_400L)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("01:00", viewModel.timerText.value)

        viewModel.setPreviewState(ActivityPhase.REST, TimerState.RUNNING, 1, 59_000L)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("00:59", viewModel.timerText.value)

        viewModel.setPreviewState(ActivityPhase.REST, TimerState.RUNNING, 1, 1L)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("00:01", viewModel.timerText.value)
    }

    @Test
    fun `final countdown only during the last seconds of a running rest`() = runTest {
        viewModel.setPreviewState(ActivityPhase.REST, TimerState.RUNNING, 1, 11_000L)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(false, viewModel.isFinalCountdown.value)

        viewModel.setPreviewState(ActivityPhase.REST, TimerState.RUNNING, 1, 10_000L)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(true, viewModel.isFinalCountdown.value)

        viewModel.setPreviewState(ActivityPhase.REST, TimerState.PAUSED, 1, 5_000L)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(false, viewModel.isFinalCountdown.value)

        viewModel.setPreviewState(ActivityPhase.REST, TimerState.RUNNING, 1, 0L)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(false, viewModel.isFinalCountdown.value)
    }

    private val recorded = mutableListOf<Pair<MuscleTargets, Int>>()
    private val chest = MuscleTargets(MuscleGroup.CHEST, setOf(MuscleGroup.TRICEPS))

    private fun recordingViewModel() = TimerViewModel(recordBlock = { t, s -> recorded += t to s })

    @Test
    fun `finishing all sets records the block once`() = runTest {
        val vm = recordingViewModel()
        vm.startWorkout(0, 30, 2, chest)
        vm.skipSet()
        vm.skipSet()
        assertEquals(ActivityPhase.COMPLETED, vm.activityPhase.value)
        vm.resetTimer() // "Return to start" must not record again
        assertEquals(listOf(chest to 2), recorded)
    }

    @Test
    fun `stopping mid-block records only the sets done`() = runTest {
        val vm = recordingViewModel()
        vm.startWorkout(0, 30, 4, chest)
        vm.skipSet() // set 1 done, now resting before set 2 starts
        vm.setPreviewState(ActivityPhase.REST, TimerState.PAUSED, 2, 30_000L)
        vm.resetTimer()
        assertEquals(listOf(chest to 1), recorded)
    }

    @Test
    fun `a set counts once its rest has started`() = runTest {
        val vm = recordingViewModel()
        vm.startWorkout(0, 30, 4, chest)
        vm.setPreviewState(ActivityPhase.REST, TimerState.PAUSED, 2, 12_000L)
        assertEquals(2, vm.setsDone())
        vm.setPreviewState(ActivityPhase.REST, TimerState.PAUSED, 2, 30_000L)
        assertEquals(1, vm.setsDone())
    }

    @Test
    fun `start again reuses the previous muscles`() = runTest {
        val vm = recordingViewModel()
        vm.startWorkout(0, 30, 1, chest)
        vm.skipSet()
        vm.startWorkout(0, 30, 1)
        assertEquals(chest, vm.targets.value)
    }

    // --- Tile status ---

    private class StatusSpy {
        val published = mutableListOf<com.example.wearostrainingmanagement.data.workout.WorkoutStatus>()
        var lastBlock: com.example.wearostrainingmanagement.data.workout.LastBlock? = null
    }

    private fun tileViewModel(spy: StatusSpy, now: () -> Long = { 1_000L }) = TimerViewModel(
        publishStatus = { spy.published += it },
        saveLastBlock = { spy.lastBlock = it },
        lastBlock = { spy.lastBlock },
        clock = now,
    )

    @Test
    fun `starting a block publishes a paused rest and remembers the block`() = runTest {
        val spy = StatusSpy()
        val vm = tileViewModel(spy)
        val targets = MuscleTargets(MuscleGroup.BACK)
        vm.startWorkout(1, 0, 3, targets)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(
            com.example.wearostrainingmanagement.data.workout.WorkoutStatus.Resting(
                set = 1, totalSets = 3, restMillis = 60_000L, targets = targets,
                deadlineEpochMillis = null, pausedRemainingMillis = 60_000L,
            ),
            spy.published.last(),
        )
        assertEquals(
            com.example.wearostrainingmanagement.data.workout.LastBlock(3, 60_000L, targets),
            spy.lastBlock,
        )
    }

    @Test
    fun `a running rest publishes its deadline once, not every tick`() = runTest {
        val spy = StatusSpy()
        var now = 5_000L
        val vm = tileViewModel(spy) { now }
        vm.startWorkout(1, 0, 3)
        vm.setPreviewState(ActivityPhase.REST, TimerState.RUNNING, 1, 60_000L)
        testDispatcher.scheduler.advanceUntilIdle()
        val published = spy.published.size
        // One second later, the service ticks.
        now += 1_000L
        vm.setPreviewState(ActivityPhase.REST, TimerState.RUNNING, 1, 59_000L)
        testDispatcher.scheduler.advanceUntilIdle()

        val status = spy.published.last()
            as com.example.wearostrainingmanagement.data.workout.WorkoutStatus.Resting
        assertEquals(65_000L, status.deadlineEpochMillis)
        assertEquals(published, spy.published.size)
    }

    @Test
    fun `finishing the last set publishes completed, reset publishes idle`() = runTest {
        val spy = StatusSpy()
        val vm = tileViewModel(spy) { 7_000L }
        vm.startWorkout(0, 30, 1, MuscleTargets(MuscleGroup.CHEST))
        testDispatcher.scheduler.advanceUntilIdle()
        vm.skipSet()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(
            com.example.wearostrainingmanagement.data.workout.WorkoutStatus.Completed(
                MuscleTargets(MuscleGroup.CHEST), 1, 7_000L,
            ),
            spy.published.last(),
        )

        vm.resetTimer()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(
            com.example.wearostrainingmanagement.data.workout.WorkoutStatus.Idle,
            spy.published.last(),
        )
    }

    @Test
    fun `tile play starts the last block, ignored mid-block`() = runTest {
        val spy = StatusSpy()
        val targets = MuscleTargets(MuscleGroup.QUADS, setOf(MuscleGroup.GLUTES))
        spy.lastBlock = com.example.wearostrainingmanagement.data.workout.LastBlock(4, 90_000L, targets)
        val vm = tileViewModel(spy)

        vm.onTileAction(com.example.wearostrainingmanagement.tile.TileAction.PLAY_LAST)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(ActivityPhase.REST, vm.activityPhase.value)
        assertEquals(4, vm.totalSets.value)
        assertEquals(90_000L, vm.totalRestTime.value)
        assertEquals(targets, vm.targets.value)

        vm.skipSet()
        vm.onTileAction(com.example.wearostrainingmanagement.tile.TileAction.PLAY_LAST)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(2, vm.currentSet.value)
    }

    @Test
    fun `tile skip moves to the next set`() = runTest {
        val vm = tileViewModel(StatusSpy())
        vm.startWorkout(1, 0, 3)
        vm.onTileAction(com.example.wearostrainingmanagement.tile.TileAction.SKIP)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(2, vm.currentSet.value)
    }

    private val sessionEvents = mutableListOf<String>()

    private fun sessionViewModel() = TimerViewModel(
        onBlockStarted = { sessionEvents += "started" },
        onBlockEnded = { sessionEvents += "ended" },
        onEndWorkout = { sessionEvents += "endWorkout" },
    )

    @Test
    fun `starting a block tells the session`() = runTest {
        val vm = sessionViewModel()
        vm.startWorkout(0, 30, 2)
        assertEquals(listOf("started"), sessionEvents)
    }

    @Test
    fun `invalid block does not start a session`() = runTest {
        sessionViewModel().startWorkout(0, 30, 0)
        assertEquals(emptyList<String>(), sessionEvents)
    }

    @Test
    fun `finishing all sets ends the block once`() = runTest {
        val vm = sessionViewModel()
        vm.startWorkout(0, 30, 1)
        vm.skipSet()
        // "Return to start" after completion is not a second block end.
        vm.resetTimer()
        assertEquals(listOf("started", "ended"), sessionEvents)
    }

    @Test
    fun `stopping mid-block ends the block`() = runTest {
        val vm = sessionViewModel()
        vm.startWorkout(0, 30, 3)
        vm.resetTimer()
        assertEquals(listOf("started", "ended"), sessionEvents)
    }

    @Test
    fun `end workout ends the session and returns to start`() = runTest {
        val vm = sessionViewModel()
        vm.startWorkout(0, 30, 1)
        vm.skipSet()
        vm.endWorkout()
        assertEquals(listOf("started", "ended", "endWorkout"), sessionEvents)
        assertEquals(ActivityPhase.IDLE, vm.activityPhase.value)
    }

    @Test
    fun `heart rate comes from the session`() = runTest {
        val bpm = kotlinx.coroutines.flow.MutableStateFlow<Int?>(null)
        val vm = TimerViewModel(heartRateBpm = bpm)
        assertEquals(null, vm.heartRateBpm.value)
        bpm.value = 72
        assertEquals(72, vm.heartRateBpm.value)
    }
}
