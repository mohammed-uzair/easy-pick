package com.mohammeduzair.easypick.feature.picking.pick

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.testclock.TestClock
import com.mohammeduzair.easypick.core.testing.FakePickingRepository
import com.mohammeduzair.easypick.core.testing.SavedPick
import com.mohammeduzair.easypick.core.testing.assertAccessible
import com.mohammeduzair.easypick.core.testing.testPendingSubmission
import com.mohammeduzair.easypick.core.testing.testProduct
import com.mohammeduzair.easypick.feature.picking.VisibleProductOrder
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val HOLD_MILLIS = 2_000L

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [37], application = Application::class, qualifiers = "w411dp-h891dp")
class PickScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val picking =
        FakePickingRepository(mapOf(140 to listOf(1, 2, 3).map { testProduct(number = it, unitsPerCrate = 40) }))
    private val closed = mutableListOf<Unit>()

    private fun showSheet(treatment: Boolean = false) {
        val viewModel =
            PickViewModel(
                140,
                1,
                picking,
                SavedStateHandle(),
                PickSheetServices(VisibleProductOrder(), FakeFeedbackPlayer(), tracker = {}, clock = TestClock()),
                experiments = { treatment },
            )
        composeRule.setContent {
            EasyPickTheme { PickRoute(viewModel = viewModel, onClose = { closed += Unit }, onMove = {}) }
        }
        composeRule.waitForIdle()
        composeRule.assertAccessible()
    }

    private fun focused() = composeRule.onNode(isFocused() and hasSetTextAction())

    private fun type(digits: String) {
        focused().performTextInput(digits)
        composeRule.waitForIdle()
    }

    private fun press(key: Key) {
        focused().performKeyInput { pressKey(key) }
        composeRule.waitForIdle()
    }

    private fun saved(
        product: Int,
        crates: Int,
        pieces: Int,
    ) = SavedPick(140, product, Quantity(crates, pieces))

    @Test
    fun `Fill target writes the fresh load into the fields and leaves confirming to the user`() {
        showSheet(treatment = true)

        composeRule.onNodeWithText("Fill target").performClick()
        composeRule.waitForIdle()

        composeRule.onNode(hasSetTextAction() and hasText("Crates")).assertTextContains("2")
        composeRule.onNode(hasSetTextAction() and hasText("Pieces")).assertTextContains("0")
        assertThat(picking.savedPicks).isEmpty()

        composeRule.onNodeWithText("Confirm and next").performClick()
        composeRule.waitForIdle()
        assertThat(picking.savedPicks).containsExactly(saved(1, 2, 0))
    }

    @Test
    fun `the control sheet has no Fill target button`() {
        showSheet()

        composeRule.onNodeWithText("Fill target").assertDoesNotExist()
    }

    @Test
    fun `a whole route can be picked with Enter and digits alone`() {
        showSheet()

        // Pieces has the focus: digits and Enter confirm.
        type("5")
        press(Key.Enter)
        type("95")
        press(Key.NumPadEnter)
        press(Key.Enter)

        assertThat(picking.savedPicks)
            .containsExactly(saved(1, 0, 5), saved(2, 2, 15), saved(3, 0, 0))
            .inOrder()
        assertThat(closed).hasSize(1)
    }

    @Test
    fun `Enter in crates moves to pieces`() {
        showSheet()
        composeRule.onNodeWithText("Crates").performClick()
        composeRule.waitForIdle()

        type("2")
        press(Key.Enter)
        type("3")
        press(Key.Enter)

        assertThat(picking.savedPicks).containsExactly(saved(1, 2, 3))
    }

    @Test
    fun `Up and Down change the product without saving`() {
        showSheet()

        type("5")
        press(Key.DirectionDown)
        composeRule.onNodeWithText("2 - Product 2").assertExists()
        press(Key.DirectionUp)

        composeRule.onNodeWithText("1 - Product 1").assertExists()
        assertThat(picking.savedPicks).isEmpty()
    }

    @Test
    fun `a field takes four digits and nothing else`() {
        showSheet()

        type("1234")
        type("5")
        type("-")

        focused().assertTextContains("1234")
    }

    @Test
    fun `the buttons count up and never below zero`() {
        showSheet()

        composeRule.onNodeWithContentDescription("One piece less").performClick()
        composeRule.onNodeWithContentDescription("One crate more").performClick()
        composeRule.onNodeWithContentDescription("One crate more").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Confirm and next").performClick()
        composeRule.waitForIdle()

        assertThat(picking.savedPicks).containsExactly(saved(1, 2, 0))
    }

    @Test
    fun `a held Enter confirms one product only`() {
        showSheet()

        composeRule.onRoot().performKeyInput {
            keyDown(Key.Enter)
            advanceEventTime(HOLD_MILLIS)
            keyUp(Key.Enter)
        }
        composeRule.waitForIdle()

        assertThat(picking.savedPicks).containsExactly(saved(1, 0, 0))
    }

    @Test
    fun `holding plus or minus keeps counting and releasing adds nothing`() {
        showSheet()
        type("50")

        val more = holdAndRelease("One piece more")
        assertThat(more.first).isGreaterThan(51)
        assertThat(more.second).isEqualTo(more.first)

        val less = holdAndRelease("One piece less")
        assertThat(less.first).isLessThan(more.second - 1)
        assertThat(less.second).isEqualTo(less.first)
    }

    /** The amount in the focused field just before and after the button is released. */
    private fun holdAndRelease(button: String): Pair<Int, Int> {
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithContentDescription(button).performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeBy(HOLD_MILLIS)
        val held = amount()
        composeRule.onNodeWithContentDescription(button).performTouchInput { up() }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        return held to amount()
    }

    private fun amount(): Int =
        focused()
            .fetchSemanticsNode()
            .config[SemanticsProperties.EditableText]
            .text
            .toInt()

    @Test
    fun `every state has labelled controls of a touchable size`() {
        var state by mutableStateOf(PickSamples.content)
        composeRule.setContent { EasyPickTheme { PickScreen(state, onIntent = {}) } }

        with(PickSamples) { listOf(loading, untouched, content, fillTarget, invalidUnits, locked) }.forEach {
            state = it
            composeRule.waitForIdle()
            composeRule.assertAccessible()
        }
    }

    @Test
    fun `the sheet is named after the product and the total is announced politely`() {
        showSheet()

        composeRule
            .onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "1 - Product 1"))
            .assertExists()
        composeRule
            .onNodeWithText("0 crates, 0 pieces = 0 units")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))

        press(Key.DirectionDown)

        composeRule
            .onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "2 - Product 2"))
            .assertExists()
    }

    @Test
    @Config(qualifiers = "+ar-rEG")
    fun `the fields show Arabic digits and save what was typed in either set`() {
        showSheet()

        type("1")
        type("٢")

        focused().assertTextContains("١٢")
        press(Key.Enter)
        assertThat(picking.savedPicks).containsExactly(saved(1, 0, 12))
    }

    @Test
    fun `a locked sheet has no focused field and Up and Down still change the product`() {
        picking.emitPending(listOf(testPendingSubmission(140, SubmissionState.PENDING)))
        showSheet()

        composeRule.onNode(isFocused() and hasSetTextAction()).assertDoesNotExist()
        composeRule.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionDown) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2 - Product 2").assertExists()

        composeRule.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionUp) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1 - Product 1").assertExists()
    }
}
