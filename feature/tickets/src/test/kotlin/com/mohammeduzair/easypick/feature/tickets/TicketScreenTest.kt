package com.mohammeduzair.easypick.feature.tickets

import android.app.Application
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.model.TicketNumber
import com.mohammeduzair.easypick.core.model.TicketType
import com.mohammeduzair.easypick.core.testing.FakeTicketRepository
import com.mohammeduzair.easypick.core.testing.assertAccessible
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [37], application = Application::class, qualifiers = "w411dp-h891dp")
class TicketScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val intents = mutableListOf<TicketIntent>()

    private fun show(state: TicketState) {
        composeRule.setContent { EasyPickTheme { TicketScreen(state, intents::add) } }
        composeRule.assertAccessible()
    }

    @Test
    fun `the types are radio buttons`() {
        show(TicketSamples.filled)

        composeRule
            .onNodeWithText("UI issue")
            .assertIsSelected()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
    }

    @Test
    fun `typing is not announced by the counter`() {
        show(TicketSamples.filled)

        composeRule.onNode(hasSetTextAction()).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))
    }

    @Test
    fun `sending is accessible and announced`() {
        show(TicketSamples.sending)

        composeRule
            .onNodeWithContentDescription("Sending the ticket")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun `the created ticket dialog is named`() {
        show(TicketSamples.created)

        composeRule
            .onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Ticket created"))
            .assertExists()
    }

    @Test
    fun `send is disabled without text`() {
        show(TicketSamples.empty)

        composeRule.onNodeWithText("Send").assertIsNotEnabled()
    }

    @Test
    fun `typing and choosing a type are reported`() {
        show(TicketSamples.empty)

        composeRule.onNodeWithText("Crash").performClick()
        composeRule.onNode(hasSetTextAction()).performTextInput("Broken")
        composeRule.waitForIdle()

        assertThat(intents).contains(TicketIntent.TypeSelected(TicketType.CRASH))
        assertThat(intents).contains(TicketIntent.DescriptionChanged("Broken"))
    }

    @Test
    fun `a filled form can be sent and a picture removed`() {
        show(TicketSamples.filled)

        composeRule.onNodeWithContentDescription("Remove picture 2").performScrollTo().performClick()
        composeRule
            .onNodeWithText("Send")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()

        assertThat(intents).contains(TicketIntent.PictureRemoved("content://sample/2"))
        assertThat(intents).contains(TicketIntent.SendClicked)
    }

    @Test
    fun `no more pictures can be attached at the limit`() {
        show(TicketSamples.full)

        composeRule.onNodeWithText("Attach pictures").assertIsNotEnabled()
    }

    @Test
    fun `a failed send offers retry`() {
        show(TicketSamples.failed)

        composeRule.onNodeWithText("Retry").performScrollTo().performClick()

        assertThat(intents).contains(TicketIntent.RetryClicked)
    }

    @Test
    fun `retry is disabled once the text is cleared`() {
        show(TicketSamples.failed.copy(description = ""))

        composeRule.onNodeWithText("Retry").assertIsNotEnabled()
    }

    @Test
    fun `a sent ticket shows its number and OK closes the screen once`() {
        val viewModel =
            TicketViewModel(FakeTicketRepository(TicketNumber("T-7")), SavedStateHandle(), FakePictureAccess())
        var closed = 0
        composeRule.setContent {
            EasyPickTheme { TicketRoute(onClose = { closed++ }, viewModel = viewModel) }
        }

        composeRule.assertAccessible()
        composeRule.onNode(hasSetTextAction()).performTextInput("Broken")
        composeRule.onNodeWithText("Send").performScrollTo().performClick()
        composeRule.onNodeWithText("Your ticket number is T-7.").assertExists()
        composeRule.assertAccessible()
        composeRule.onNodeWithText("OK").performClick()
        composeRule.waitForIdle()

        assertThat(closed).isEqualTo(1)
    }
}
