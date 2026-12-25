package com.mohammeduzair.easypick.feature.picking

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowSize
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.testclock.TestClock
import com.mohammeduzair.easypick.core.testing.FakePickingRepository
import com.mohammeduzair.easypick.core.testing.assertAccessible
import com.mohammeduzair.easypick.core.testing.testProduct
import com.mohammeduzair.easypick.feature.picking.pick.FakeFeedbackPlayer
import com.mohammeduzair.easypick.feature.picking.pick.PickRoute
import com.mohammeduzair.easypick.feature.picking.pick.PickSheetServices
import com.mohammeduzair.easypick.feature.picking.pick.PickViewModel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val Wide = DpSize(1280.dp, 800.dp)
private val Compact = DpSize(400.dp, 800.dp)

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [37], application = Application::class, qualifiers = "w1280dp-h800dp")
class TwoPaneTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val picking = FakePickingRepository(mapOf(140 to listOf(testProduct(number = 1, unitsPerCrate = 40))))

    private fun pieces() = composeRule.onNode(hasSetTextAction() and hasText("Pieces"))

    @Test
    fun `a typed quantity survives a change between pane and sheet`() {
        val viewModel =
            PickViewModel(
                140,
                1,
                picking,
                SavedStateHandle(),
                PickSheetServices(VisibleProductOrder(), FakeFeedbackPlayer(), tracker = {}, clock = TestClock()),
                experiments = { false },
            )
        var size by mutableStateOf(Wide)
        composeRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowSize(size)) {
                EasyPickTheme {
                    ProductsAndPick { PickRoute(viewModel = viewModel, onClose = {}, onMove = {}) }
                }
            }
        }
        composeRule.onAllNodes(isRoot()).assertCountEquals(1)
        composeRule.assertAccessible()
        pieces().performTextInput("7")

        size = Compact
        composeRule.waitForIdle()

        // The sheet is a window of its own.
        composeRule.onAllNodes(isRoot()).assertCountEquals(2)
        pieces().assertTextContains("7")
        composeRule.assertAccessible()

        size = Wide
        composeRule.waitForIdle()

        composeRule.onAllNodes(isRoot()).assertCountEquals(1)
        pieces().assertTextContains("7")
    }
}
