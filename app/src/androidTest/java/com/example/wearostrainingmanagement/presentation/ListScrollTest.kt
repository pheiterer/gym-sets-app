package com.example.wearostrainingmanagement.presentation

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.test.platform.app.InstrumentationRegistry
import com.example.wearostrainingmanagement.appContainer
import com.example.wearostrainingmanagement.data.muscles.MuscleGroup
import com.example.wearostrainingmanagement.data.muscles.MuscleHistory
import com.example.wearostrainingmanagement.data.muscles.SharedPrefsMuscleStore
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import kotlin.math.hypot

/**
 * Every list must scroll by touch (the user's crown doesn't rotate) all the way
 * to its last item, and that item must sit fully inside the round screen.
 */
class ListScrollTest {

    @get:Rule(order = 0)
    val muscleHistoryRule = RestoreMuscleHistoryRule()

    @get:Rule(order = 1)
    val permissionRule = TestPermissionRule.grant()

    @get:Rule(order = 2)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun muscleHistoryScrollsToItsLastDay() {
        // A long history, restored afterwards by the rule.
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        var history = MuscleHistory()
        (1..15).forEach { history = history.add(LocalDate.now().minusDays(it * 2L), 6) }
        SharedPrefsMuscleStore(context).save(MuscleGroup.CHEST, history)
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            context.appContainer.muscleRepository.reload()
        }

        openMuscleGroups("Upper body")
        clickInList("muscle_CHEST")
        scrollToEndByTouch("muscle_detail_list")
        composeTestRule.onNodeWithTag("history_${history.days.last().date}").assertExists()
        assertLastItemInsideScreen("muscle_detail_list")
    }

    @Test
    fun muscleGroupListsScrollToTheirLastItem() {
        openMuscleGroups("Lower body")
        val list = composeTestRule.onNode(hasScrollAction())
        scrollToEndByTouch(list)
        composeTestRule.onNodeWithTag("muscle_CALVES").assertExists()
        assertLastItemInsideScreen(list)
    }

    @Test
    fun muscleChoiceListsScrollToTheirLastItem() {
        composeTestRule.onNodeWithTag("target_chip").performClick()
        composeTestRule.waitForIdle()
        scrollToEndByTouch("main_muscle_list")
        composeTestRule.onNodeWithTag("main_CALVES").assertExists()
        assertLastItemInsideScreen("main_muscle_list")

        clickInList("main_CHEST")
        scrollToEndByTouch("secondary_muscle_list")
        composeTestRule.onNodeWithTag("secondary_CALVES").assertExists()
        assertLastItemInsideScreen("secondary_muscle_list")
    }

    private fun openMuscleGroups(region: String) {
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("Select muscles").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(region).performClick()
        composeTestRule.waitForIdle()
    }

    private fun clickInList(tag: String) {
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag(tag))
        composeTestRule.onNodeWithTag(tag).performClick()
        composeTestRule.waitForIdle()
    }

    private fun scrollToEndByTouch(listTag: String) =
        scrollToEndByTouch(composeTestRule.onNodeWithTag(listTag))

    /** Swipes up like a finger would until the list stops moving. */
    private fun scrollToEndByTouch(list: SemanticsNodeInteraction) {
        val start = list.scrollValue()
        var last = start
        repeat(MAX_SWIPES) {
            list.performTouchInput { swipeUp() }
            composeTestRule.waitForIdle()
            val now = list.scrollValue()
            if (now == last) {
                assertTrue("List didn't scroll by touch", now > start)
                return
            }
            last = now
        }
        throw AssertionError("List never reached its end")
    }

    private fun SemanticsNodeInteraction.scrollValue(): Float =
        fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()

    private fun assertLastItemInsideScreen(listTag: String) =
        assertLastItemInsideScreen(composeTestRule.onNodeWithTag(listTag))

    /**
     * The bottom-most texts of the list (its last item) must lie inside the
     * round screen, or the circle clips them.
     */
    private fun assertLastItemInsideScreen(list: SemanticsNodeInteraction) {
        val screen = composeTestRule.onRoot().fetchSemanticsNode().boundsInRoot
        val texts = list.fetchSemanticsNode().textsBelow()
            .filter { it.bottom > screen.top && it.top < screen.bottom }
        val lastCenter = texts.maxOf { it.center.y }
        val lastItem = texts.filter { lastCenter - it.center.y < SAME_ROW_PX }
        val radius = screen.width / 2
        lastItem.forEach { text ->
            listOf(text.topLeft, text.topRight, text.bottomLeft, text.bottomRight).forEach { corner ->
                val distance = hypot(corner.x - screen.center.x, corner.y - screen.center.y)
                assertTrue(
                    "Last item text at $text is clipped by the round screen",
                    distance <= radius + TOLERANCE_PX
                )
            }
        }
    }

    private fun SemanticsNode.textsBelow(): List<Rect> {
        val unmerged = composeTestRule.onNode(isNode(this), useUnmergedTree = true)
            .fetchSemanticsNode()
        val result = mutableListOf<Rect>()
        fun visit(node: SemanticsNode) {
            if (node.config.getOrNull(SemanticsProperties.Text) != null) result += node.boundsInRoot
            node.children.forEach(::visit)
        }
        visit(unmerged)
        return result
    }

    private fun isNode(node: SemanticsNode) =
        SemanticsMatcher("node ${node.id}") { it.id == node.id }

    private companion object {
        const val MAX_SWIPES = 30
        const val SAME_ROW_PX = 20f
        const val TOLERANCE_PX = 2f
    }
}
