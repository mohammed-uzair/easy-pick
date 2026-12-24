package com.mohammeduzair.easypick.feature.onboarding

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.testing.FakeSettingsRepository
import com.mohammeduzair.easypick.core.testing.assertAccessible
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
        composeRule.assertAccessible()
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
            composeRule.assertAccessible()
            composeRule.onNodeWithText("Next").performClick()
            composeRule.waitForIdle()
        }

        composeRule.assertAccessible()
        composeRule
            .onNodeWithContentDescription("Page 4 of 4")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        composeRule.onNodeWithText("Save paper").assertIsDisplayed()
        composeRule.onNodeWithText("Done").assertIsDisplayed()
    }

    @Test
    fun `every page is accessible`() {
        var state by mutableStateOf(OnboardingSamples.first)
        composeRule.setContent { EasyPickTheme { OnboardingScreen(state, intents::add) } }
        composeRule.assertAccessible()
        // The pager only follows its state when it is created, so the pages differ in their controls alone.
        listOf(OnboardingSamples.scan, OnboardingSamples.offline, OnboardingSamples.last, OnboardingSamples.finishing)
            .forEach {
                state = it
                composeRule.waitForIdle()
                composeRule.assertAccessible()
            }
    }
}
