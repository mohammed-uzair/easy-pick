package com.mohammeduzair.easypick.feature.depots

import android.app.Application
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.model.Depot
import com.mohammeduzair.easypick.core.testing.FakeDepotRepository
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class DepotsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val intents = mutableListOf<DepotsIntent>()

    private fun show(state: DepotsState) {
        composeRule.setContent { EasyPickTheme { DepotsScreen(state, intents::add) } }
    }

    @Test
    fun `tapping a depot reports its code`() {
        show(DepotsSamples.content)

        composeRule.onNodeWithText("Harbour").performClick()

        assertThat(intents).contains(DepotsIntent.DepotClicked("210"))
    }

    @Test
    fun `typing reports the whole search text`() {
        show(DepotsSamples.content)

        composeRule.onNode(hasSetTextAction()).performTextInput("har")
        composeRule.waitForIdle()

        assertThat(intents.last()).isEqualTo(DepotsIntent.SearchChanged("har"))
    }

    @Test
    fun `the full screen error offers retry`() {
        show(DepotsSamples.failed)

        composeRule.onNodeWithText("Retry").performClick()

        assertThat(intents).containsExactly(DepotsIntent.RetryClicked)
    }

    @Test
    fun `a message on screen does not hold back the next effect`() {
        val repository = FakeDepotRepository(listOf(Depot("101", "North Gate"), Depot("210", "Harbour")))
        repository.onSelect = { code ->
            if (code == "101") Outcome.Failure(AppError.Offline) else Outcome.Success(Unit)
        }
        val viewModel = DepotsViewModel(repository)
        val opened = mutableListOf<String>()
        composeRule.setContent {
            EasyPickTheme { DepotsRoute(onOpenDetail = opened::add, viewModel = viewModel) }
        }
        // The snackbar stays while the clock stands still.
        composeRule.mainClock.autoAdvance = false

        composeRule.onNodeWithText("North Gate").performClick()
        composeRule.mainClock.advanceTimeBy(500)
        composeRule.onNodeWithText("You are offline. Check the connection.").assertExists()
        composeRule.onNodeWithText("Harbour").performClick()
        composeRule.mainClock.advanceTimeBy(500)

        composeRule.onNodeWithText("You are offline. Check the connection.").assertExists()
        assertThat(opened).containsExactly("210")
    }
}
