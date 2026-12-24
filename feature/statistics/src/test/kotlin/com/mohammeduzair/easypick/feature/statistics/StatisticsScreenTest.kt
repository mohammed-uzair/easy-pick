package com.mohammeduzair.easypick.feature.statistics

import android.app.Application
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.testing.assertAccessible
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val SUMMARY =
    "Chart of sheets saved. Total 68,083. Highest 3,911 on Nov 28, 2026. Lowest 640 on Dec 14, 2026."

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "w411dp-h891dp-xhdpi")
class StatisticsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val intents = mutableListOf<StatisticsIntent>()

    private fun show(state: StatisticsState) {
        composeRule.setContent { EasyPickTheme { StatisticsScreen(state, intents::add) } }
        composeRule.assertAccessible()
    }

    @Test
    fun `the loading state is accessible`() {
        show(StatisticsSamples.loading)

        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)).assertExists()
    }

    @Test
    fun `a refresh is accessible`() {
        show(StatisticsSamples.refreshing)

        composeRule.onNodeWithContentDescription("Loading statistics").assertExists()
    }

    @Test
    fun `a single day is accessible`() {
        show(StatisticsSamples.singleDay)

        composeRule.onNodeWithText("1,240").assertExists()
    }

    @Test
    fun `an empty range is accessible`() {
        show(StatisticsSamples.empty)

        composeRule.onNodeWithText("No data").assertExists()
    }

    @Test
    fun `the chosen range is a selected radio button`() {
        show(StatisticsSamples.content)

        composeRule
            .onNodeWithText("30 days")
            .assertIsSelected()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
        composeRule.onNodeWithText("7 days").assertIsNotSelected()
    }

    @Test
    fun `a new total is announced politely`() {
        show(StatisticsSamples.content)

        composeRule
            .onNodeWithText("68,083")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun `the chips report their range`() {
        show(StatisticsSamples.content)

        listOf("7 days", "30 days", "90 days", "Custom").forEach { composeRule.onNodeWithText(it).performClick() }

        assertThat(intents)
            .containsExactly(
                StatisticsIntent.LastDaysClicked(7),
                StatisticsIntent.LastDaysClicked(30),
                StatisticsIntent.LastDaysClicked(90),
                StatisticsIntent.CustomClicked,
            ).inOrder()
    }

    @Test
    fun `the chart is one item that names the total and the extremes`() {
        show(StatisticsSamples.content)

        composeRule.onNodeWithContentDescription(SUMMARY).assertExists()
        composeRule.onNodeWithText("Nov 24").assertDoesNotExist()
    }

    @Test
    fun `a tap and a drag mark a day`() {
        show(StatisticsSamples.content)
        val chart = composeRule.onNodeWithContentDescription(SUMMARY)

        chart.performTouchInput { click(centerRight.copy(x = right - 1f)) }
        chart.assert(hasState("3,200 sheets, Dec 23, 2026"))

        chart.performTouchInput { swipe(start = centerRight.copy(x = right - 1f), end = center) }
        val moved =
            SemanticsMatcher("another day is marked") { "Dec 23" !in it.config[SemanticsProperties.StateDescription] }
        chart.assert(moved)
    }

    @Test
    fun `a failure without data offers retry`() {
        show(StatisticsSamples.failed)

        composeRule.onNodeWithText("Retry").performClick()

        assertThat(intents).containsExactly(StatisticsIntent.RetryClicked)
    }

    @Test
    fun `a failure with data keeps the chart and offers retry`() {
        show(StatisticsSamples.staleContent)

        composeRule.onNodeWithContentDescription(SUMMARY).assertExists()
        composeRule.onNodeWithText("Retry").performClick()

        assertThat(intents).containsExactly(StatisticsIntent.RetryClicked)
    }

    @Test
    fun `the date picker cannot be confirmed without two days`() {
        show(StatisticsSamples.content.copy(isPickingDates = true))

        composeRule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Choose dates")).assertExists()
        composeRule.onNodeWithText("Show").assertIsNotEnabled()
        composeRule.onNodeWithText("Cancel").performClick()

        assertThat(intents).containsExactly(StatisticsIntent.DatePickerDismissed)
    }

    private fun hasState(text: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, text)
}
