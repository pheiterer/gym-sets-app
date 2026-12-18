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
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performScrollToNode
import org.junit.Rule
import org.junit.Test

class TimerScreenTest {

    // Outermost: the tests run against the installed app's own storage, so put
    // the muscle history back only after the activity has closed (closing it
    // mid-block records sets too).
    @get:Rule(order = 0)
    val muscleHistoryRule = RestoreMuscleHistoryRule()

    @get:Rule(order = 1)
    val permissionRule = TestPermissionRule.grant()

    @get:Rule(order = 2)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun testIdleStateIsDisplayed() {
        composeTestRule.waitForIdle()
        // The MainActivity starts in the IDLE state by default.
        // Sets and rest are picked side by side on the setup page.
        composeTestRule.onNodeWithText("Sets").assertIsDisplayed()
        composeTestRule.onNodeWithText("Rest").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Start Timer").assertIsDisplayed()
    }

    @Test
    fun testStartButtonTransitionsToRestState() {
        composeTestRule.waitForIdle()
        // Find the "Start" button and click it.
        startBlock()
        composeTestRule.waitForIdle()

        // After clicking "Start", the UI should transition to the REST state.
        composeTestRule.onNodeWithContentDescription("Resume").assertIsDisplayed()
        // Default sets is 3, from the NumberPicker's initial state
        composeTestRule.onNodeWithText("Set 1 of 3").assertIsDisplayed()
        // Default rest time is 60s
        composeTestRule.onNodeWithText("01:00").assertIsDisplayed()
    }

    @Test
    fun testStopButtonTransitionsToIdleState() {
        composeTestRule.waitForIdle()
        // First, start the timer to get to the REST state.
        startBlock()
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
        startBlock()
        composeTestRule.waitForIdle()

        // Click the "Play" button to start the timer.
        composeTestRule.onNodeWithContentDescription("Resume").performClick()
        composeTestRule.waitForIdle()

        // Double-tap the screen to pause the timer.
        composeTestRule.onNodeWithText("Set 1 of 3").performTouchInput {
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
        startBlock()
        composeTestRule.waitForIdle()

        // Click the "Play" button to start the timer.
        composeTestRule.onNodeWithContentDescription("Resume").performClick()
        composeTestRule.waitForIdle()

        // Wait for a few seconds.
        Thread.sleep(2000)

        // Double-tap the screen to pause the timer.
        composeTestRule.onNodeWithText("Set 1 of 3").performTouchInput {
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
        selectPickerValue("Sets picker", 1, ::parseSets)
        composeTestRule.waitForIdle()


        // Set rest time to 5 seconds
        selectPickerValue("Rest Time picker", 5, ::parseRest)
        composeTestRule.waitForIdle()

        // Start the timer
        startBlock()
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
        composeTestRule.onNodeWithContentDescription("Resume").assertIsDisplayed()
        composeTestRule.onNodeWithText("Set 1 of 1").assertIsDisplayed()
        composeTestRule.onNodeWithText("00:05").assertIsDisplayed()
    }

    @Test
    fun testWorkoutCompletionAndReturnToStart() {
        composeTestRule.waitForIdle()
        // Set sets to 1
        selectPickerValue("Sets picker", 1, ::parseSets)
        composeTestRule.waitForIdle()


        // Set rest time to 5 seconds
        selectPickerValue("Rest Time picker", 5, ::parseRest)
        composeTestRule.waitForIdle()

        // Start the timer
        startBlock()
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
    fun testWorkoutCompletionAndEndWorkout() {
        composeTestRule.waitForIdle()
        selectPickerValue("Sets picker", 1, ::parseSets)
        composeTestRule.waitForIdle()
        selectPickerValue("Rest Time picker", 5, ::parseRest)
        composeTestRule.waitForIdle()

        startBlock()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Resume").performClick()

        composeTestRule.waitUntil(timeoutMillis = 20000) {
            composeTestRule
                .onAllNodesWithText("Workout Complete!")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // All three actions are on the completion screen.
        composeTestRule.onNodeWithText("Start Again").assertIsDisplayed()
        composeTestRule.onNodeWithText("Return to Start").assertIsDisplayed()
        composeTestRule.onNodeWithText("End Workout").assertIsDisplayed()

        composeTestRule.onNodeWithText("End Workout").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Sets").assertIsDisplayed()
    }

    @Test
    fun testSetCounterIncrements() {
        composeTestRule.waitForIdle()
        // Set sets to 2
        selectPickerValue("Sets picker", 2, ::parseSets)
        composeTestRule.waitForIdle()


        // Set rest time to 5 seconds
        selectPickerValue("Rest Time picker", 5, ::parseRest)
        composeTestRule.waitForIdle()

        // Start the timer
        startBlock()
        composeTestRule.waitForIdle()

        // Start the rest
        composeTestRule.onNodeWithContentDescription("Resume").performClick()

        // Wait for the timer to complete
        composeTestRule.waitUntil(timeoutMillis = 10000) {
            composeTestRule
                .onAllNodesWithText("Set 2 of 2")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Verify that the set counter has incremented
        composeTestRule.onNodeWithText("Set 2 of 2").assertIsDisplayed()
    }

    @Test
    fun testSkipSetButton() {
        composeTestRule.waitForIdle()
        // Set sets to 3
        composeTestRule.waitForIdle()


        // Start the timer (this will be in paused state initially)
        startBlock()
        composeTestRule.waitForIdle()

        // Verify we're in the first set
        composeTestRule.onNodeWithText("Set 1 of 3").assertIsDisplayed()

        // Click the Skip Set button
        composeTestRule.onNodeWithContentDescription("Skip Set").performClick()
        composeTestRule.waitForIdle()

        // Verify we moved to the second set
        composeTestRule.onNodeWithText("Set 2 of 3").assertIsDisplayed()

        // Skip to the third set
        composeTestRule.onNodeWithContentDescription("Skip Set").performClick()
        composeTestRule.waitForIdle()

        // Verify we moved to the third set
        composeTestRule.onNodeWithText("Set 3 of 3").assertIsDisplayed()

        // Skip the last set - should complete the workout
        composeTestRule.onNodeWithContentDescription("Skip Set").performClick()
        composeTestRule.waitForIdle()

        // Verify workout is completed
        composeTestRule.onNodeWithText("Workout Complete!").assertIsDisplayed()
    }

    @Test
    fun testMarkAndUnmarkMuscleGroup() {
        composeTestRule.waitForIdle()
        // Muscles page sits to the left of the setup page
        composeTestRule.onRoot().performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Muscles").assertIsDisplayed()

        composeTestRule.onNodeWithTag("Select muscles").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Upper body").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("muscle_CHEST").performClick()
        composeTestRule.waitForIdle()

        // Toggle twice and check it flips each time; the starting state depends on the data.
        val toggle = composeTestRule.onNodeWithTag("trained_today")
        val wasOn = toggle.fetchSemanticsNode().config[SemanticsProperties.ToggleableState] == ToggleableState.On
        toggle.performClick()
        composeTestRule.waitForIdle()
        if (wasOn) toggle.assertIsOff() else toggle.assertIsOn()
        toggle.performClick()
        composeTestRule.waitForIdle()
        if (wasOn) toggle.assertIsOn() else toggle.assertIsOff()
    }

    @Test
    fun testChosenMusclesShowOnChipAndStartDirectly() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Choose muscle").assertIsDisplayed()

        composeTestRule.onNodeWithTag("target_chip").performClick()
        composeTestRule.waitForIdle()
        clickInList("main_BACK")
        clickInList("secondary_BICEPS")
        clickInList("targets_done")

        // Opened from the chip, so Done returns to setup without starting
        composeTestRule.onNodeWithText("Back +1").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Start Timer").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Set 1 of 3").assertIsDisplayed()
    }

    /**
     * Presses Start. No muscle is chosen yet, so the app asks for one first;
     * picking chest and tapping Done starts the block.
     */
    private fun startBlock() {
        composeTestRule.onNodeWithContentDescription("Start Timer").performClick()
        composeTestRule.waitForIdle()
        clickInList("main_CHEST")
        clickInList("targets_done")
    }

    private fun clickInList(tag: String) {
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag(tag))
        composeTestRule.onNodeWithTag(tag).performClick()
        composeTestRule.waitForIdle()
    }


    /**
     * Scrolls the picker described by [label] until it reports [target].
     * Each picker's content description ends with its value, e.g. "Rest Time picker, 0:45",
     * so we read it back instead of counting swipes, which depends on the screen size.
     */
    private fun selectPickerValue(label: String, target: Int, parse: (String) -> Int) {
        val picker = composeTestRule.onNodeWithContentDescription(label, substring = true)
        // In a picker group only the focused picker scrolls; tap to focus it.
        picker.performClick()
        composeTestRule.waitForIdle()
        repeat(MAX_PICKER_SWIPES) {
            val description = picker.fetchSemanticsNode()
                .config[SemanticsProperties.ContentDescription].first()
            val current = parse(description.substringAfterLast(", "))
            if (current == target) return
            picker.performTouchInput {
                // Dragging down reveals smaller values, dragging up larger ones.
                if (current > target) swipeDown(startY = centerY, endY = centerY + 40)
                else swipeUp(startY = centerY, endY = centerY - 40)
            }
            composeTestRule.waitForIdle()
        }
        throw AssertionError("$label never reached $target")
    }

    private fun parseSets(value: String) = value.toInt()

    private fun parseRest(value: String): Int {
        val (minutes, seconds) = value.split(":").map(String::toInt)
        return minutes * 60 + seconds
    }

    private companion object {
        const val MAX_PICKER_SWIPES = 40
    }
}
