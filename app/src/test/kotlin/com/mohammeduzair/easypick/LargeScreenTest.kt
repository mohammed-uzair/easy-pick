package com.mohammeduzair.easypick

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowSize
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.navigation.EntryBuilder
import com.mohammeduzair.easypick.core.navigation.Navigator
import com.mohammeduzair.easypick.core.navigation.PickKey
import com.mohammeduzair.easypick.core.navigation.ProductsKey
import com.mohammeduzair.easypick.core.testing.assertAccessible
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "w1280dp-h800dp")
class LargeScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var navigator: Navigator
    private val entryBuilders: Set<EntryBuilder> = setOf({ navigator = it }, standInScreens)

    private fun show() = composeRule.setContent { EasyPickApp(entryBuilders, onboardingCompleted = true) }

    private fun openProducts() {
        composeRule.runOnIdle { navigator.navigate(ProductsKey(140)) }
        composeRule.waitForIdle()
    }

    private fun openPick() {
        composeRule.runOnIdle { navigator.navigate(PickKey(140, 1)) }
        composeRule.waitForIdle()
    }

    /** A bottom sheet is a window of its own, so it adds a root. */
    private fun assertWindows(count: Int) {
        composeRule.onAllNodes(isRoot()).assertCountEquals(count)
    }

    private fun assertPickBesideList() {
        assertWindows(1)
        val list = composeRule.onNodeWithText(LIST_SCREEN).fetchSemanticsNode().boundsInRoot
        val pick = composeRule.onNodeWithText("quantity", substring = true).fetchSemanticsNode().boundsInRoot
        assertThat(pick.left).isGreaterThan(list.right)
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun `on a phone the pick is a sheet over the list`() {
        show()
        openProducts()

        composeRule.onNodeWithText(NO_PRODUCT).assertDoesNotExist()
        openPick()

        assertWindows(2)
        composeRule.onNodeWithText("quantity 0").assertIsDisplayed()
        composeRule.assertAccessible()
    }

    @Test
    @Config(qualifiers = "w700dp-h841dp")
    fun `a window too narrow for two panes shows the sheet`() {
        show()
        openProducts()

        openPick()

        assertWindows(2)
        composeRule.assertAccessible()
    }

    @Test
    fun `a wide window shows the list beside an empty pane and then the pick`() {
        show()
        openProducts()
        composeRule.onNodeWithText(NO_PRODUCT).assertIsDisplayed()
        composeRule.assertAccessible()

        openPick()

        composeRule.onNodeWithText(NO_PRODUCT).assertDoesNotExist()
        assertPickBesideList()
        composeRule.assertAccessible()
    }

    @Test
    fun `resizing keeps the destinations and the entered quantity`() {
        var size by mutableStateOf(DpSize(400.dp, 800.dp))
        composeRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowSize(size)) {
                EasyPickApp(entryBuilders, onboardingCompleted = true)
            }
        }
        openProducts()
        openPick()
        composeRule.onNodeWithText("quantity 0").performClick()

        size = DpSize(1280.dp, 800.dp)
        composeRule.waitForIdle()

        composeRule.onNodeWithText("quantity 1").assertIsDisplayed()
        assertPickBesideList()
        composeRule.assertAccessible()

        size = DpSize(400.dp, 800.dp)
        composeRule.waitForIdle()

        assertWindows(2)
        composeRule.onNodeWithText("quantity 1").assertIsDisplayed()
        composeRule.assertAccessible()
    }
}
