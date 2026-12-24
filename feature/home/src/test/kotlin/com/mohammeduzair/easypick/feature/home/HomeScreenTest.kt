package com.mohammeduzair.easypick.feature.home

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.formattedDate
import com.mohammeduzair.easypick.core.designsystem.formattedId
import com.mohammeduzair.easypick.core.testing.assertAccessible
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.format.FormatStyle
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [37], application = Application::class, qualifiers = "w411dp-h891dp")
class HomeScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val intents = mutableListOf<HomeIntent>()

    private fun show(state: HomeState) {
        composeRule.setContent { EasyPickTheme { HomeScreen(state, intents::add) } }
        composeRule.assertAccessible()
    }

    @Test
    fun `the continue card appears and disappears with the held route`() {
        var state by mutableStateOf(HomeSamples.content)
        composeRule.setContent { EasyPickTheme { HomeScreen(state, intents::add) } }
        composeRule.onNodeWithText("Continue route 140").assertDoesNotExist()
        composeRule.assertAccessible()

        state = HomeSamples.continuing
        composeRule.assertAccessible()
        composeRule.onNodeWithText("Continue route 140").performClick()
        assertThat(intents).containsExactly(HomeIntent.ContinueClicked(140))

        state = HomeSamples.content
        composeRule.onNodeWithText("Continue route 140").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "+ar")
    fun `the date and the held route use the digits of the app language`() {
        show(HomeSamples.continuing)

        val arabic = Locale.forLanguageTag("ar")
        val date = formattedDate(HomeSamples.continuing.date, FormatStyle.FULL, arabic)
        composeRule.onNodeWithText(date).assertExists()
        composeRule.onNodeWithText(formattedId(140, arabic), substring = true).assertExists()
    }

    @Test
    fun `retry on the banner reports it`() {
        show(HomeSamples.offline)

        composeRule.onNodeWithText("Retry").performClick()

        assertThat(intents).containsExactly(HomeIntent.RetryClicked)
    }

    @Test
    fun `a shortcut reports where to go`() {
        show(HomeSamples.content)

        composeRule.onNodeWithText("Statistics").performScrollTo().performClick()

        assertThat(intents).containsExactly(HomeIntent.ShortcutClicked(HomeShortcut.STATISTICS))
    }

    @Test
    fun `every state is accessible and its progress is announced politely`() {
        var state by mutableStateOf(HomeSamples.loading)
        composeRule.setContent { EasyPickTheme { HomeScreen(state, intents::add) } }
        val polite = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        val progress =
            listOf(
                HomeSamples.loading to "Loading routes",
                HomeSamples.empty to "No routes for this day",
                HomeSamples.content to "Routes served: 3 of 8",
                HomeSamples.offline to "Routes served: 3 of 8",
                HomeSamples.continuing to "Routes served: 3 of 8",
                HomeSamples.waiting to "Waiting to sync",
            )

        progress.forEach { (sample, text) ->
            state = sample
            composeRule.onNode(hasText(text) and polite).assertExists()
            composeRule.assertAccessible()
        }
    }
}
