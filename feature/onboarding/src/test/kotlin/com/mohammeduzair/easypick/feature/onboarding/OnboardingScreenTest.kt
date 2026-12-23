package com.mohammeduzair.easypick.feature.onboarding

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.testing.FakeSettingsRepository
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "w411dp-h891dp")
class OnboardingScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val intents = mutableListOf<OnboardingIntent>()

    private fun show(state: OnboardingState) {
        composeRule.setContent { EasyPickTheme { OnboardingScreen(state, intents::add) } }
    }

    @Test
    fun `the first page offers skip and next`() {
        show(OnboardingSamples.first)

        composeRule.onNodeWithText("Skip").performClick()
        composeRule.onNodeWithText("Next").performClick()

        assertThat(intents)
            .containsExactly(OnboardingIntent.SkipClicked, OnboardingIntent.NextClicked)
            .inOrder()
    }

    @Test
    fun `the last page offers done and no skip`() {
        show(OnboardingSamples.last)

        composeRule.onNodeWithText("Skip").assertDoesNotExist()
        composeRule.onNodeWithText("Done").performClick()

        assertThat(intents).containsExactly(OnboardingIntent.DoneClicked)
    }

    @Test
    fun `next moves through the four pages to done`() {
        val viewModel = OnboardingViewModel(FakeSettingsRepository())
        composeRule.setContent { EasyPickTheme { OnboardingRoute(viewModel = viewModel) } }

        repeat(3) {
            composeRule.onNodeWithText("Next").performClick()
            composeRule.waitForIdle()
        }

        composeRule.onNodeWithContentDescription("Page 4 of 4").assertExists()
        composeRule.onNodeWithText("Save paper").assertIsDisplayed()
        composeRule.onNodeWithText("Done").assertIsDisplayed()
    }
}
