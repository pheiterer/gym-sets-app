package com.example.wearostrainingmanagement.presentation

import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.swipeDown
import org.junit.Rule
import org.junit.Test

class TimerScreenTest {

    @get:Rule
    val permissionRule = TestPermissionRule.grant()

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun testIdleStateIsDisplayed() {
        composeTestRule.waitForIdle()
        // The MainActivity starts in the IDLE state by default.
        composeTestRule.onNodeWithText("Sets").assertIsDisplayed()
        // Swipe to the "Rest Time" page
        composeTestRule
            .onRoot()
            .performTouchInput {
                swipeLeft()
            }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Rest Time").assertIsDisplayed()
    }

    @Test
    fun testStartButtonTransitionsToRestState() {
        composeTestRule.waitForIdle()
        // Swipe to the "Rest Time" page to reveal the "Start" button
        composeTestRule.onRoot().performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        // Find the "Start" button and click it.
        composeTestRule.onNodeWithContentDescription("Start Timer").performClick()
        composeTestRule.waitForIdle()

        // After clicking "Start", the UI should transition to the REST state.
        composeTestRule.onNodeWithText("Rest").assertIsDisplayed()
        // Default sets is 3, from the NumberPicker's initial state
        composeTestRule.onNodeWithText("Set: 1 / 3").assertIsDisplayed()
        // Default rest time is 60s
        composeTestRule.onNodeWithText("01:00").assertIsDisplayed()
    }

    @Test
    fun testStopButtonTransitionsToIdleState() {
        composeTestRule.waitForIdle()
        // First, start the timer to get to the REST state.
        composeTestRule.onRoot().performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Start Timer").performClick()
        composeTestRule.waitForIdle()

        // Now, find the "Stop" button by its content description and click it.
        composeTestRule.onNodeWithContentDescription("Stop Workout").performClick()
        composeTestRule.waitForIdle()

        // After clicking "Stop", the UI should return to the IDLE state.
        composeTestRule.onNodeWithText("Sets").assertIsDisplayed()
    }

    @Test
    fun testPauseAndResumeFromRestState() {
        composeTestRule.waitForIdle()
        // First, start the timer to get to the REST state.
        composeTestRule.onRoot().performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Start Timer").performClick()
        composeTestRule.waitForIdle()

        // Click the "Play" button to start the timer.
        composeTestRule.onNodeWithContentDescription("Resume").performClick()
        composeTestRule.waitForIdle()

        // Double-tap the screen to pause the timer.
        composeTestRule.onNodeWithText("Rest").performTouchInput {
            doubleClick()
        }
        composeTestRule.waitForIdle()

        // Verify that the timer is paused.
        composeTestRule.onNodeWithContentDescription("Resume").assertIsDisplayed()

        // Click the "Play" button to resume the timer.
        composeTestRule.onNodeWithContentDescription("Resume").performClick()
        composeTestRule.waitForIdle()

        // Verify that the timer is running again.
        composeTestRule.onNodeWithContentDescription("Pause").assertIsDisplayed()
    }

    @Test
    fun testResetRestTimeButton() {
        composeTestRule.waitForIdle()
        // First, start the timer to get to the REST state.
        composeTestRule.onRoot().performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Start Timer").performClick()
        composeTestRule.waitForIdle()

        // Click the "Play" button to start the timer.
        composeTestRule.onNodeWithContentDescription("Resume").performClick()
        composeTestRule.waitForIdle()

        // Wait for a few seconds.
        Thread.sleep(2000)

        // Double-tap the screen to pause the timer.
        composeTestRule.onNodeWithText("Rest").performTouchInput {
            doubleClick()
        }
        composeTestRule.waitForIdle()

        // Click the "Reset Rest Time" button.
        composeTestRule.onNodeWithContentDescription("Reset Rest Time").performClick()
        composeTestRule.waitForIdle()

        // Verify that the timer is reset to its initial value.
        composeTestRule.onNodeWithText("01:00").assertIsDisplayed()
    }

    @Test
    fun testWorkoutCompletionAndStartAgain() {
        composeTestRule.waitForIdle()
        // Set sets to 1
        composeTestRule.onNodeWithContentDescription("Sets picker").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 50)
        }
        composeTestRule.onNodeWithContentDescription("Sets picker").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 50)
        }
        composeTestRule.waitForIdle()

        // Swipe to the "Rest Time" page
        composeTestRule.onRoot().performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        // Set rest time to 5 seconds
        composeTestRule.onNodeWithContentDescription("Rest Time picker").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 50)
        }
        composeTestRule.onNodeWithContentDescription("Rest Time picker").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 50)
        }
        composeTestRule.onNodeWithContentDescription("Rest Time picker").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 50)
        }
        composeTestRule.onNodeWithContentDescription("Rest Time picker").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 50)
        }
        composeTestRule.onNodeWithContentDescription("Rest Time picker").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 50)
        }
        composeTestRule.waitForIdle()

        // Start the timer
        composeTestRule.onNodeWithContentDescription("Start Timer").performClick()
        composeTestRule.waitForIdle()

        // Start the rest
        composeTestRule.onNodeWithContentDescription("Resume").performClick()

        // Wait for the timer to complete
        composeTestRule.waitUntil(timeoutMillis = 20000) {
            composeTestRule
                .onAllNodesWithText("Workout Complete!")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Click the "Start Again" button
        composeTestRule.onNodeWithText("Start Again").performClick()
        composeTestRule.waitForIdle()

        // Verify that the timer restarts
        composeTestRule.onNodeWithText("Rest").assertIsDisplayed()
        composeTestRule.onNodeWithText("Set: 1 / 1").assertIsDisplayed()
        composeTestRule.onNodeWithText("00:05").assertIsDisplayed()
    }

    @Test
    fun testWorkoutCompletionAndReturnToStart() {
        composeTestRule.waitForIdle()
        // Set sets to 1
        composeTestRule.onNodeWithContentDescription("Sets picker").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 50)
        }
        composeTestRule.onNodeWithContentDescription("Sets picker").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 50)
        }
        composeTestRule.waitForIdle()

        // Swipe to the "Rest Time" page
        composeTestRule.onRoot().performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        // Set rest time to 5 seconds
        composeTestRule.onNodeWithContentDescription("Rest Time picker").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 50)
        }
        composeTestRule.onNodeWithContentDescription("Rest Time picker").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 50)
        }
        composeTestRule.onNodeWithContentDescription("Rest Time picker").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 50)
        }
        composeTestRule.onNodeWithContentDescription("Rest Time picker").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 50)
        }
        composeTestRule.onNodeWithContentDescription("Rest Time picker").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 50)
        }
        composeTestRule.waitForIdle()

        // Start the timer
        composeTestRule.onNodeWithContentDescription("Start Timer").performClick()
        composeTestRule.waitForIdle()

        // Start the rest
        composeTestRule.onNodeWithContentDescription("Resume").performClick()

        // Wait for the timer to complete
        composeTestRule.waitUntil(timeoutMillis = 20000) {
            composeTestRule
                .onAllNodesWithText("Workout Complete!")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Click the "Return to Start" button
        composeTestRule.onNodeWithText("Return to Start").performClick()
        composeTestRule.waitForIdle()

        // Verify that the UI returns to the initial idle state
        composeTestRule.onNodeWithText("Sets").assertIsDisplayed()
    }

    @Test
    fun testSetCounterIncrements() {
        composeTestRule.waitForIdle()
        // Set sets to 2
        composeTestRule.onNodeWithContentDescription("Sets picker").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 50)
        }
        composeTestRule.waitForIdle()

        // Swipe to the "Rest Time" page
        composeTestRule.onRoot().performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        // Set rest time to 5 seconds
        composeTestRule.onNodeWithContentDescription("Rest Time picker").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 50)
        }
        composeTestRule.onNodeWithContentDescription("Rest Time picker").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 50)
        }
        composeTestRule.onNodeWithContentDescription("Rest Time picker").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 50)
        }
        composeTestRule.onNodeWithContentDescription("Rest Time picker").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 50)
        }
        composeTestRule.onNodeWithContentDescription("Rest Time picker").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 50)
        }
        composeTestRule.waitForIdle()

        // Start the timer
        composeTestRule.onNodeWithContentDescription("Start Timer").performClick()
        composeTestRule.waitForIdle()

        // Start the rest
        composeTestRule.onNodeWithContentDescription("Resume").performClick()

        // Wait for the timer to complete
        composeTestRule.waitUntil(timeoutMillis = 10000) {
            composeTestRule
                .onAllNodesWithText("Set: 2 / 2")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Verify that the set counter has incremented
        composeTestRule.onNodeWithText("Set: 2 / 2").assertIsDisplayed()
    }

    @Test
    fun testSkipSetButton() {
        composeTestRule.waitForIdle()
        // Set sets to 3
        composeTestRule.waitForIdle()

        // Swipe to the "Rest Time" page
        composeTestRule.onRoot().performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        // Start the timer (this will be in paused state initially)
        composeTestRule.onNodeWithContentDescription("Start Timer").performClick()
        composeTestRule.waitForIdle()

        // Verify we're in the first set
        composeTestRule.onNodeWithText("Set: 1 / 3").assertIsDisplayed()

        // Click the Skip Set button
        composeTestRule.onNodeWithContentDescription("Skip Set").performClick()
        composeTestRule.waitForIdle()

        // Verify we moved to the second set
        composeTestRule.onNodeWithText("Set: 2 / 3").assertIsDisplayed()

        // Skip to the third set
        composeTestRule.onNodeWithContentDescription("Skip Set").performClick()
        composeTestRule.waitForIdle()

        // Verify we moved to the third set
        composeTestRule.onNodeWithText("Set: 3 / 3").assertIsDisplayed()

        // Skip the last set - should complete the workout
        composeTestRule.onNodeWithContentDescription("Skip Set").performClick()
        composeTestRule.waitForIdle()

        // Verify workout is completed
        composeTestRule.onNodeWithText("Workout Complete!").assertIsDisplayed()
    }

    @Test
    fun testMarkAndUnmarkMuscleGroup() {
        composeTestRule.waitForIdle()
        // Muscles page sits to the right of Sets
        composeTestRule.onRoot().performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Muscles").assertIsDisplayed()

        composeTestRule.onNodeWithTag("Select muscles").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Upper body").performClick()
        composeTestRule.waitForIdle()

        // Mark chest: it shows up as trained today
        composeTestRule.onNodeWithTag("muscle_CHEST").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("muscle_CHEST").assertIsOn()

        // Unmark it again so the test leaves no data behind
        composeTestRule.onNodeWithTag("muscle_CHEST").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("muscle_CHEST").assertIsOff()
    }
}
