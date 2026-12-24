package com.mohammeduzair.easypick.feature.picking

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.testing.FakePickingRepository
import com.mohammeduzair.easypick.core.testing.FakeRouteRepository
import com.mohammeduzair.easypick.core.testing.FakeSettingsRepository
import com.mohammeduzair.easypick.core.testing.testPick
import com.mohammeduzair.easypick.core.testing.testProduct
import com.mohammeduzair.easypick.feature.picking.pick.FakeFeedbackPlayer
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "w411dp-h891dp")
class ProductsScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val intents = mutableListOf<ProductsIntent>()

    private fun show(state: ProductsState) {
        composeRule.setContent { EasyPickTheme { ProductsScreen(state, intents::add) } }
    }

    private fun tap(text: String) = composeRule.onNodeWithText(text).performClick()

    private fun showRoute(
        routes: FakeRouteRepository = FakeRouteRepository(),
        opened: MutableList<Int> = mutableListOf(),
        closed: MutableList<Unit> = mutableListOf(),
        scans: MutableList<Unit> = mutableListOf(),
    ) {
        val products = listOf(testProduct(number = 1, name = "Milk", pick = testPick()))
        val viewModel =
            ProductsViewModel(
                140,
                ProductsRepositories(
                    routes,
                    FakePickingRepository(mapOf(140 to products)),
                    FakeSettingsRepository(),
                ),
                VisibleProductOrder(),
                FakeFeedbackPlayer(),
                SavedStateHandle(),
            )
        composeRule.setContent {
            EasyPickTheme {
                ProductsRoute(
                    viewModel = viewModel,
                    onOpenPick = opened::add,
                    onOpenScanner = { scans += Unit },
                    onClose = { closed += Unit },
                )
            }
        }
    }

    @Test
    fun `tapping a product opens it`() {
        val opened = mutableListOf<Int>()
        showRoute(opened = opened)

        tap("1 - Milk")
        composeRule.waitForIdle()

        assertThat(opened).containsExactly(1)
    }

    @Test
    fun `the scan button asks for the scanner`() {
        val scans = mutableListOf<Unit>()
        showRoute(scans = scans)

        composeRule.onNodeWithContentDescription("Scan a code").performClick()
        composeRule.waitForIdle()

        assertThat(scans).hasSize(1)
    }

    @Test
    fun `finishing returns with one message`() {
        val closed = mutableListOf<Unit>()
        showRoute(closed = closed)

        tap("Finish route")
        composeRule.waitForIdle()

        assertThat(closed).hasSize(1)
        assertThat(ShadowToast.shownToastCount()).isEqualTo(1)
        assertThat(ShadowToast.getTextOfLatestToast()).isEqualTo("Route 140 is finished.")
    }

    @Test
    fun `the system back with unsent picks asks, and discard leaves`() {
        val routes = FakeRouteRepository()
        val closed = mutableListOf<Unit>()
        showRoute(routes = routes, closed = closed)
        composeRule.waitForIdle()

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.onNodeWithText("Keep picks and leave").assertExists()
        composeRule.onNodeWithText("Cancel").assertExists()
        tap("Discard")
        composeRule.waitForIdle()

        assertThat(routes.discardedNumbers).containsExactly(140)
        assertThat(closed).hasSize(1)
    }

    @Test
    fun `the search key and the filter button are reported`() {
        show(ProductsSamples.content)

        composeRule.onNode(hasSetTextAction()).performTextInput("milk")
        composeRule.onNode(hasSetTextAction()).performImeAction()
        composeRule.onNodeWithContentDescription("Filter and sort").performClick()
        composeRule.waitForIdle()

        assertThat(intents)
            .containsAtLeast(
                ProductsIntent.SearchChanged("milk"),
                ProductsIntent.SearchSubmitted,
                ProductsIntent.FilterClicked,
            ).inOrder()
    }

    @Test
    fun `a route that was not sent offers to try again or discard`() {
        show(ProductsSamples.notSent)

        composeRule.onNodeWithText("Finish route").assertDoesNotExist()
        tap("Try again")
        tap("Discard")

        assertThat(intents)
            .containsAtLeast(ProductsIntent.TryAgainClicked, ProductsIntent.DiscardRequested)
            .inOrder()
    }

    @Test
    fun `confirming the discard dialog reports the discard`() {
        show(ProductsSamples.content.copy(dialog = ProductsDialog.ConfirmDiscard))

        tap("Discard")

        assertThat(intents).containsExactly(ProductsIntent.DiscardClicked)
    }

    @Test
    fun `the header and the row say what was picked`() {
        show(ProductsSamples.content)

        composeRule.onNodeWithText("1 of 3 picked").assertExists()
        composeRule.onNodeWithText("1001 - Butter Croissant").assertExists()
    }
}
