package com.mohammeduzair.easypick.feature.routes

import android.app.Application
import androidx.activity.ComponentDialog
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.formattedId
import com.mohammeduzair.easypick.core.testing.assertAccessible
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import java.util.Locale

private const val MAX_TAB_PRESSES = 12

/** Controls take the focus only outside touch mode, as with a keyboard attached. */
private object Keyboard : InputModeManager {
    override val inputMode = InputMode.Keyboard

    override fun requestInputMode(inputMode: InputMode) = false
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "w411dp-h891dp")
class RoutesAccessibilityTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val intents = mutableListOf<RoutesIntent>()
    private var state by mutableStateOf(RoutesSamples.content)
    private val polite = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    private fun show(first: RoutesState) {
        state = first
        composeRule.setContent {
            CompositionLocalProvider(LocalInputModeManager provides Keyboard) {
                EasyPickTheme { RoutesScreen(state, intents::add) }
            }
        }
    }

    private fun description(text: String) = composeRule.onNodeWithContentDescription(text)

    @Test
    fun `every state is accessible`() {
        show(RoutesSamples.loading)

        with(RoutesSamples) {
            listOf(loading, content, noMatch, empty, offline, failed, claiming, confirm, served, locked)
                .plus(content.copy(isFilterOpen = true))
        }.forEach {
            state = it
            composeRule.waitForIdle()
            composeRule.assertAccessible()
        }
    }

    @Test
    fun `a row is read as one sentence with its number, name, status and sync state`() {
        show(RoutesSamples.content)

        description("Route 140, North Market, In progress").assertExists()
        description("Route 152, Old Town Cafés and Corner Shops, Partial, Waiting to sync").assertExists()
        description("Route 163, Airport, Done, Not sent").assertExists()
        composeRule.onNodeWithText("Waiting to sync").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "+ar")
    fun `a row is read in Arabic`() {
        show(RoutesSamples.arabic)

        val number = formattedId(152, Locale.forLanguageTag("ar"))
        description("المسار $number، مقاهي المدينة القديمة، جزئي، بانتظار المزامنة").assertExists()
    }

    @Test
    fun `the title is a heading and each count is a node of its own`() {
        show(RoutesSamples.content)

        description("Routes").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        composeRule.onNodeWithText("Served").assertExists()
        composeRule.onNodeWithText("Serving").assertExists()
    }

    @Test
    fun `claiming a route is announced politely`() {
        show(RoutesSamples.claiming)

        description("Opening the route").assert(polite)
    }

    @Test
    fun `each dialog announces its title`() {
        show(RoutesSamples.confirm)

        listOf(
            RoutesSamples.confirm to "Serve route",
            RoutesSamples.served to "Route served",
            RoutesSamples.locked to "Route not available",
        ).forEach { (sample, title) ->
            state = sample
            composeRule
                .onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, title))
                .assertExists()
        }
    }

    @Test
    fun `back closes a dialog`() {
        show(RoutesSamples.confirm)

        pressBack()

        assertThat(intents).containsExactly(RoutesIntent.DialogDismissed)
    }

    @Test
    fun `back closes the filter sheet`() {
        show(RoutesSamples.content.copy(isFilterOpen = true))

        pressBack()

        assertThat(intents).contains(RoutesIntent.DialogDismissed)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `the keyboard reaches search, filter and a row, and Enter opens the row`() {
        show(RoutesSamples.content)
        val search = hasSetTextAction()
        val filter = hasContentDescription("Filter and sort", substring = true)
        val row = hasContentDescription("Route 129", substring = true)
        val reached = mutableSetOf<SemanticsMatcher>()

        var presses = 0
        while (row !in reached && presses < MAX_TAB_PRESSES) {
            composeRule.onRoot().performKeyInput { pressKey(Key.Tab) }
            reached +=
                listOf(search, filter, row).filter {
                    composeRule.onAllNodes(it and isFocused()).fetchSemanticsNodes().isNotEmpty()
                }
            presses++
        }
        composeRule.onRoot().performKeyInput { pressKey(Key.Enter) }

        assertThat(reached).containsExactly(search, filter, row).inOrder()
        assertThat(intents).contains(RoutesIntent.RouteClicked(129))
    }

    private fun pressBack() {
        composeRule.waitForIdle()
        composeRule.runOnUiThread {
            (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
    }
}
