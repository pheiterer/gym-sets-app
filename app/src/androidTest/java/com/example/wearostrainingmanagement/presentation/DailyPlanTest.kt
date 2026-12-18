package com.example.wearostrainingmanagement.presentation

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.platform.app.InstrumentationRegistry
import com.example.wearostrainingmanagement.data.muscles.MuscleGroup
import com.example.wearostrainingmanagement.data.muscles.SharedPrefsMuscleStore
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/** The daily "what will you train" screen, starting from a day with no plan yet. */
class DailyPlanTest {

    @get:Rule(order = 0)
    val muscleHistoryRule = RestoreMuscleHistoryRule(answerTodaysPlan = false)

    @get:Rule(order = 1)
    val permissionRule = TestPermissionRule.grant()

    @get:Rule(order = 2)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun plannedMusclesAreSavedAndListedFirstInThePicker() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Training today?").assertIsDisplayed()
        // Nothing picked yet: the top button skips.
        composeTestRule.onNodeWithText("Skip").assertIsDisplayed()

        clickInList("plan_TRICEPS")
        clickInList("plan_CALVES")
        clickInList("plan_done")

        // Back on setup, and the plan is stored for today.
        composeTestRule.onNodeWithText("Choose muscle").assertIsDisplayed()
        val prefs = InstrumentationRegistry.getInstrumentation().targetContext
            .getSharedPreferences(SharedPrefsMuscleStore.PREFS_NAME, Context.MODE_PRIVATE)
        assertEquals(LocalDate.now().toEpochDay(), prefs.getLong(SharedPrefsMuscleStore.PLAN_DATE_KEY, 0))
        val planned = SharedPrefsMuscleStore.decodePlanMuscles(
            prefs.getString(SharedPrefsMuscleStore.PLAN_MUSCLES_KEY, null)
        )
        assertEquals(setOf(MuscleGroup.TRICEPS, MuscleGroup.CALVES), planned.toSet())

        // The main-muscle picker opens with today's plan instead of suggestions.
        composeTestRule.onNodeWithTag("target_chip").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Planned today").assertIsDisplayed()
        composeTestRule.onNodeWithTag("planned_${planned.first().name}").assertIsDisplayed()
        clickInList("planned_TRICEPS")
        clickInList("targets_done")
        composeTestRule.onNodeWithText("Triceps").assertIsDisplayed()
    }

    @Test
    fun skippingSavesAnEmptyPlanAndKeepsSuggestions() {
        composeTestRule.waitForIdle()
        clickInList("plan_done")

        composeTestRule.onNodeWithText("Choose muscle").assertIsDisplayed()
        val prefs = InstrumentationRegistry.getInstrumentation().targetContext
            .getSharedPreferences(SharedPrefsMuscleStore.PREFS_NAME, Context.MODE_PRIVATE)
        assertEquals(LocalDate.now().toEpochDay(), prefs.getLong(SharedPrefsMuscleStore.PLAN_DATE_KEY, 0))
        assertEquals("", prefs.getString(SharedPrefsMuscleStore.PLAN_MUSCLES_KEY, null))

        composeTestRule.onNodeWithTag("target_chip").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("Planned today").assertCountEquals(0)
    }

    private fun clickInList(tag: String) {
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag(tag))
        composeTestRule.onNodeWithTag(tag).performClick()
        composeTestRule.waitForIdle()
    }
}
