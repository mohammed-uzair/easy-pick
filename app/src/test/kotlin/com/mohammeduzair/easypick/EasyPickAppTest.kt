package com.mohammeduzair.easypick

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.Locales
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.intl.LocaleList
import androidx.core.net.toUri
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.navigation.EntryBuilder
import com.mohammeduzair.easypick.core.navigation.Navigator
import com.mohammeduzair.easypick.core.navigation.OnboardingKey
import com.mohammeduzair.easypick.core.navigation.PickKey
import com.mohammeduzair.easypick.core.navigation.ProductsKey
import com.mohammeduzair.easypick.core.testing.assertAccessible
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val ONBOARDING = "onboarding stand-in"
private val TabNames = listOf("Home", "Routes", "Statistics", "Settings")

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "w411dp-h891dp")
class EasyPickAppTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var navigator: Navigator

    // The first adds no destination, it only gets hold of the navigator.
    private val entryBuilders: Set<EntryBuilder> = setOf({ navigator = it }, standInScreens)

    // Stands in for the screen of the onboarding feature, which needs Hilt.
    private val onboardingBuilders: Set<EntryBuilder> =
        setOf({ _ -> entry<OnboardingKey> { Text(ONBOARDING) } }, standInScreens)

    private fun show() {
        composeRule.setContent { EasyPickApp(entryBuilders, onboardingCompleted = true) }
        composeRule.assertAccessible()
    }

    private fun open(productsOfRoute: Int) {
        composeRule.runOnIdle { navigator.navigate(ProductsKey(productsOfRoute)) }
        composeRule.waitForIdle()
    }

    private fun systemBackIsHandled(): Boolean =
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.hasEnabledCallbacks() }

    private fun pressBack() {
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    @Test
    fun `the shell shows four tabs with Home selected`() {
        show()

        TabNames.forEach { composeRule.onNodeWithText(it).assertIsDisplayed() }
        composeRule.onNodeWithText("Home").assertIsSelected()
    }

    @Test
    fun `before onboarding is completed only onboarding shows and back leaves the app`() {
        composeRule.setContent { EasyPickApp(onboardingBuilders, onboardingCompleted = false) }

        composeRule.onNodeWithText(ONBOARDING).assertIsDisplayed()
        composeRule.assertAccessible()
        TabNames.forEach { composeRule.onNodeWithText(it).assertDoesNotExist() }
        assertThat(systemBackIsHandled()).isFalse()
    }

    @Test
    fun `completed onboarding is replaced by Home and does not come back`() {
        var completed by mutableStateOf(false)
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent { EasyPickApp(onboardingBuilders, onboardingCompleted = completed) }

        completed = true
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Home").assertIsSelected()
        composeRule.onNodeWithText(ONBOARDING).assertDoesNotExist()
        assertThat(systemBackIsHandled()).isFalse()

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.assertAccessible()
        composeRule.onNodeWithText("Home").assertIsSelected()
        composeRule.onNodeWithText(ONBOARDING).assertDoesNotExist()
    }

    @Test
    fun `a destination without a screen is an error`() {
        val error =
            assertThrows(IllegalStateException::class.java) {
                composeRule.setContent { EasyPickApp(emptySet(), onboardingCompleted = true) }
                composeRule.waitForIdle()
            }

        assertThat(error).hasMessageThat().contains("HomeKey")
    }

    @Test
    fun `the bar is gone on the products of a route and returns after back`() {
        show()

        open(productsOfRoute = 140)
        TabNames.forEach { composeRule.onNodeWithText(it).assertDoesNotExist() }
        composeRule.assertAccessible()

        pressBack()
        TabNames.forEach { composeRule.onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun `back on a tab returns to Home and back on Home leaves the app`() {
        show()
        composeRule.onNodeWithText("Statistics").performClick()
        composeRule.onNodeWithText("Statistics").assertIsSelected()
        composeRule.assertAccessible()

        pressBack()

        composeRule.onNodeWithText("Home").assertIsSelected()
        assertThat(systemBackIsHandled()).isFalse()
    }

    @Test
    fun `the selected tab and its destinations survive recreation`() {
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent { EasyPickApp(entryBuilders, onboardingCompleted = true) }
        composeRule.onNodeWithText("Routes").performClick()
        open(productsOfRoute = 140)

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithText("Routes").assertDoesNotExist()
        composeRule.assertAccessible()
        pressBack()
        composeRule.onNodeWithText("Routes").assertIsSelected()
    }

    @Test
    fun `recreation in another language keeps the destinations and the entered quantity`() {
        var language by mutableStateOf("en")
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.Locales(LocaleList(language))) {
                EasyPickApp(entryBuilders, onboardingCompleted = true)
            }
        }
        composeRule.onNodeWithText("Routes").performClick()
        open(productsOfRoute = 140)
        composeRule.runOnIdle { navigator.navigate(PickKey(140, 1)) }
        composeRule.onNodeWithText("quantity 0").performClick()

        language = "ar"
        composeRule.waitForIdle()
        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithText("quantity 1").assertIsDisplayed()
        composeRule.assertAccessible()
        composeRule.runOnIdle { navigator.goBack() }
        composeRule.onNodeWithText(LIST_SCREEN).assertIsDisplayed()
        composeRule.runOnIdle { navigator.goBack() }
        composeRule.onNodeWithText("المسارات").assertIsSelected()
        composeRule.assertAccessible()
    }

    @Test
    fun `a link opens its screen and back walks to Home`() {
        var target by mutableStateOf(deepLinkTarget("easypick://report".toUri()))
        composeRule.setContent {
            EasyPickApp(
                entryBuilders,
                onboardingCompleted = true,
                link = target?.let { WaitingLink(it) { target = null } },
            )
        }

        composeRule.onNodeWithText(REPORT_SCREEN).assertIsDisplayed()
        composeRule.assertAccessible()

        pressBack()
        composeRule.onNodeWithText("Settings").assertIsSelected()
        composeRule.onNodeWithText(REPORT_SCREEN).assertDoesNotExist()

        pressBack()
        composeRule.onNodeWithText("Home").assertIsSelected()
    }

    @Test
    fun `a link waits for onboarding and opens once`() {
        var completed by mutableStateOf(false)
        var target by mutableStateOf(deepLinkTarget("easypick://statistics".toUri()))
        var consumed = 0
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            EasyPickApp(
                onboardingBuilders,
                onboardingCompleted = completed,
                link =
                    target?.let {
                        WaitingLink(it) {
                            consumed++
                            target = null
                        }
                    },
            )
        }
        composeRule.onNodeWithText(ONBOARDING).assertIsDisplayed()
        assertThat(consumed).isEqualTo(0)

        completed = true
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Statistics").assertIsSelected()
        assertThat(consumed).isEqualTo(1)
        composeRule.onNodeWithText("Home").performClick()

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithText("Home").assertIsSelected()
        assertThat(consumed).isEqualTo(1)
    }
}
