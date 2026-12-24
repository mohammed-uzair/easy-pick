package com.mohammeduzair.easypick.feature.routes

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import com.mohammeduzair.easypick.core.designsystem.formattedId
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.testing.FakePickingRepository
import com.mohammeduzair.easypick.core.testing.FakeRouteRepository
import com.mohammeduzair.easypick.core.testing.FakeSettingsRepository
import com.mohammeduzair.easypick.core.testing.assertAccessible
import com.mohammeduzair.easypick.core.testing.testRoute
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "w411dp-h891dp")
class RoutesScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val intents = mutableListOf<RoutesIntent>()

    private fun show(state: RoutesState) {
        composeRule.setContent { EasyPickTheme { RoutesScreen(state, intents::add) } }
        composeRule.assertAccessible()
    }

    private fun tap(text: String) = composeRule.onNodeWithText(text).performClick()

    private fun row(text: String) = composeRule.onNodeWithContentDescription(text, substring = true)

    @Test
    fun `tapping a route and confirming opens that route`() {
        val routes =
            FakeRouteRepository(listOf(testRoute(number = 129, name = "Harbour"), testRoute(number = 140)))
        val viewModel = RoutesViewModel(routes, FakePickingRepository(), FakeSettingsRepository(), SavedStateHandle())
        val opened = mutableListOf<Int>()
        composeRule.setContent {
            EasyPickTheme { RoutesRoute(onOpenProducts = opened::add, onOpenScanner = {}, viewModel = viewModel) }
        }

        composeRule.assertAccessible()
        row("Route 129, Harbour").performClick()
        composeRule.assertAccessible()
        tap("Serve")
        composeRule.waitForIdle()

        assertThat(opened).containsExactly(129)
    }

    @Test
    fun `a failed claim is shown as a message`() {
        val routes = FakeRouteRepository(listOf(testRoute(number = 129, name = "Harbour")))
        routes.onClaim = {
            com.mohammeduzair.easypick.core.domain.Outcome
                .Failure(AppError.ServerFailure)
        }
        val viewModel = RoutesViewModel(routes, FakePickingRepository(), FakeSettingsRepository(), SavedStateHandle())
        composeRule.setContent {
            EasyPickTheme { RoutesRoute(onOpenProducts = {}, onOpenScanner = {}, viewModel = viewModel) }
        }

        row("Route 129, Harbour").performClick()
        tap("Serve")

        composeRule.onNodeWithText("The server has a problem. Try again later.").assertExists()
        composeRule.assertAccessible()
    }

    @Test
    fun `a row reports its route number`() {
        show(RoutesSamples.content)

        row("Route 140, North Market").performClick()

        assertThat(intents).contains(RoutesIntent.RouteClicked(140))
    }

    @Test
    @Config(qualifiers = "+ar")
    fun `a row shows its number in the digits of the app language`() {
        show(RoutesSamples.content)

        val number = formattedId(140, Locale.forLanguageTag("ar"))
        row("$number، North Market").assertExists()
    }

    @Test
    fun `typing and the filter button are reported`() {
        show(RoutesSamples.content)

        composeRule.onNode(hasSetTextAction()).performTextInput("14")
        composeRule.onNodeWithContentDescription("Filter and sort", substring = true).performClick()
        composeRule.waitForIdle()

        assertThat(intents).containsAtLeast(RoutesIntent.SearchChanged("14"), RoutesIntent.FilterClicked)
    }

    @Test
    fun `the filter sheet reports a reset and its closing`() {
        show(RoutesSamples.content.copy(isFilterOpen = true))

        composeRule.onNodeWithText("Reset").performScrollTo().performClick()
        composeRule.onNodeWithText("Show 4 results").performScrollTo().performClick()

        assertThat(intents)
            .containsAtLeast(RoutesIntent.FilterChanged(ListFilter()), RoutesIntent.DialogDismissed)
    }

    @Test
    fun `an information dialog only closes`() {
        show(RoutesSamples.served)

        tap("OK")

        assertThat(intents).contains(RoutesIntent.DialogDismissed)
    }

    @Test
    fun `retry is offered with and without content`() {
        var state by mutableStateOf(RoutesSamples.failed)
        composeRule.setContent { EasyPickTheme { RoutesScreen(state, intents::add) } }
        composeRule.assertAccessible()
        tap("Retry")

        state = RoutesSamples.offline
        composeRule.assertAccessible()
        tap("Retry")

        assertThat(intents).containsExactly(RoutesIntent.RetryClicked, RoutesIntent.RetryClicked)
    }

    @Test
    fun `the scan button opens the scanner`() {
        val routes = FakeRouteRepository(listOf(testRoute(number = 129)))
        val viewModel = RoutesViewModel(routes, FakePickingRepository(), FakeSettingsRepository(), SavedStateHandle())
        var opened = 0
        composeRule.setContent {
            EasyPickTheme { RoutesRoute(onOpenProducts = {}, onOpenScanner = { opened++ }, viewModel = viewModel) }
        }

        composeRule.assertAccessible()
        composeRule.onNodeWithContentDescription("Scan a code").performClick()
        composeRule.waitForIdle()

        assertThat(opened).isEqualTo(1)
    }

    @Test
    fun `an empty day offers a refresh`() {
        show(RoutesSamples.empty)

        tap("Refresh")

        assertThat(intents).contains(RoutesIntent.RefreshRequested)
    }
}
