package com.mohammeduzair.easypick.feature.tickets

import android.app.Application
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "w411dp-h891dp")
class TicketScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val intents = mutableListOf<TicketIntent>()

    private fun show(state: TicketState) {
        composeRule.setContent { EasyPickTheme { TicketScreen(state, intents::add) } }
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

        composeRule.onNode(hasSetTextAction()).performTextInput("Broken")
        composeRule.onNodeWithText("Send").performScrollTo().performClick()
        composeRule.onNodeWithText("Your ticket number is T-7.").assertExists()
        composeRule.onNodeWithText("OK").performClick()
        composeRule.waitForIdle()

        assertThat(closed).isEqualTo(1)
    }
}
