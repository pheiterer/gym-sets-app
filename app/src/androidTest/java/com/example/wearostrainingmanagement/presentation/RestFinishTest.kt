package com.example.wearostrainingmanagement.presentation

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The end of a rest, with the real service and no activity around. The screen
 * used to depend on a broadcast to leave 00:01, and froze there if it was late.
 */
@RunWith(AndroidJUnit4::class)
class RestFinishTest {

    @get:Rule
    val permissionRule = TestPermissionRule.grant()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var viewModel: TimerViewModel

    @Before
    fun setUp() = onMain {
        viewModel = TimerViewModel()
        viewModel.bindService(context)
    }

    @After
    fun tearDown() = onMain {
        viewModel.resetTimer()
        viewModel.unbindService(context)
    }

    @Test
    fun finishedRestMovesToTheNextSetAndThenCompletes() {
        // Let the service connect before pressing play.
        Thread.sleep(500)
        onMain {
            viewModel.startWorkout(restMinutes = 0, restSeconds = 1, sets = 2)
            viewModel.toggleStartPause()
        }
        waitFor("set 2") { viewModel.currentSet.value == 2 }
        assertEquals(ActivityPhase.REST, viewModel.activityPhase.value)
        assertEquals(TimerState.PAUSED, viewModel.timerState.value)
        assertEquals("00:01", viewModel.timerText.value)

        onMain { viewModel.toggleStartPause() }
        waitFor("completed") { viewModel.activityPhase.value == ActivityPhase.COMPLETED }
        assertEquals(2, viewModel.currentSet.value)
    }

    private fun onMain(block: () -> Unit) =
        InstrumentationRegistry.getInstrumentation().runOnMainSync(block)

    private fun waitFor(what: String, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 5_000L
        while (!condition()) {
            check(System.currentTimeMillis() < deadline) {
                "Never reached $what: set=${viewModel.currentSet.value} " +
                    "state=${viewModel.timerState.value} text=${viewModel.timerText.value}"
            }
            Thread.sleep(20)
        }
    }
}
