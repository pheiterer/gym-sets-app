package com.example.wearostrainingmanagement.presentation

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.example.wearostrainingmanagement.appContainer
import com.example.wearostrainingmanagement.data.muscles.MuscleGroup
import com.example.wearostrainingmanagement.data.muscles.MuscleTargets
import com.example.wearostrainingmanagement.data.workout.LastBlock
import com.example.wearostrainingmanagement.data.workout.WorkoutStatus
import com.example.wearostrainingmanagement.tile.TileAction
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Tile buttons open the app with an action; check the app runs each one. */
class TileActionTest {

    @get:Rule(order = 0)
    val muscleHistoryRule = RestoreMuscleHistoryRule()

    @get:Rule(order = 1)
    val permissionRule = TestPermissionRule.grant()

    @get:Rule(order = 2)
    val composeTestRule = createEmptyComposeRule()

    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun tileIntent(action: TileAction) =
        Intent(context, MainActivity::class.java)
            .putExtra(TileAction.EXTRA, action.id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    @Test
    fun playStartsTheLastBlockWithoutSetup() {
        val targets = MuscleTargets(MuscleGroup.QUADS)
        context.appContainer.workoutStatusRepository.saveLastBlock(LastBlock(4, 90_000L, targets))

        ActivityScenario.launch<MainActivity>(tileIntent(TileAction.PLAY_LAST)).use {
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("Set 1 of 4").assertIsDisplayed()
            composeTestRule.onNodeWithText("01:30").assertIsDisplayed()

            val status = context.appContainer.workoutStatusRepository.status.value
            assertEquals(
                WorkoutStatus.Resting(1, 4, 90_000L, targets, null, 90_000L),
                status,
            )
        }
    }

    @Test
    fun toggleAndSkipReachTheRunningApp() {
        context.appContainer.workoutStatusRepository.saveLastBlock(LastBlock(3, 60_000L, null))

        ActivityScenario.launch<MainActivity>(tileIntent(TileAction.PLAY_LAST)).use {
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("Set 1 of 3").assertIsDisplayed()

            // A second tap reaches the same activity (singleTask) via onNewIntent.
            context.startActivity(tileIntent(TileAction.TOGGLE))
            composeTestRule.waitUntil(5_000) {
                (context.appContainer.workoutStatusRepository.status.value as? WorkoutStatus.Resting)
                    ?.isRunning == true
            }
            composeTestRule.onNodeWithContentDescription("Pause").assertIsDisplayed()

            context.startActivity(tileIntent(TileAction.SKIP))
            composeTestRule.waitUntil(5_000) {
                (context.appContainer.workoutStatusRepository.status.value as? WorkoutStatus.Resting)
                    ?.set == 2
            }
            composeTestRule.onNodeWithText("Set 2 of 3").assertIsDisplayed()
        }
    }
}
