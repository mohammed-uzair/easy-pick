package com.mohammeduzair.easypick.feature.settings

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.model.ThemeSetting
import com.mohammeduzair.easypick.core.testing.FakeSettingsRepository
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class SettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val intents = mutableListOf<SettingsIntent>()

    private fun show(state: SettingsState) {
        composeRule.setContent { EasyPickTheme { SettingsScreen(state, version = "2.0.0", intents::add) } }
    }

    @Test
    fun `the done key enters the depot code`() {
        show(SettingsSamples.content)

        composeRule.onNodeWithText("101").performTextReplacement("202")
        composeRule.onNodeWithText("202").performImeAction()

        assertThat(intents).contains(SettingsIntent.DepotEntered("202"))
    }

    @Test
    fun `a typed depot code is entered when the screen is left`() {
        var shown by mutableStateOf(true)
        composeRule.setContent {
            EasyPickTheme { if (shown) SettingsScreen(SettingsSamples.content, version = "2.0.0", intents::add) }
        }
        composeRule.onNodeWithText("101").performTextReplacement("202")

        shown = false
        composeRule.waitForIdle()

        assertThat(intents).contains(SettingsIntent.DepotEntered("202"))
    }

    @Test
    fun `without a browser the source code row explains why nothing opens`() {
        val noBrowser =
            object : UriHandler {
                override fun openUri(uri: String) = throw IllegalArgumentException(uri)
            }
        val viewModel = SettingsViewModel(FakeSettingsRepository(), Clock.systemUTC())
        composeRule.setContent {
            CompositionLocalProvider(LocalUriHandler provides noBrowser) {
                EasyPickTheme {
                    SettingsRoute(
                        onReportProblem = {},
                        onOpenLicences = {},
                        onOpenComponents = {},
                        viewModel = viewModel,
                    )
                }
            }
        }

        composeRule.onNodeWithText("Source code").performScrollTo().performClick()

        composeRule.onNodeWithText("No app on this device can open the link.").assertExists()
    }

    @Test
    fun `an invalid depot code shows its error under the field`() {
        show(SettingsSamples.invalidDepot)

        composeRule.onNodeWithText("Enter 1 to 6 digits.").assertExists()
    }

    @Test
    fun `tapping a theme reports it`() {
        show(SettingsSamples.content)

        composeRule.onNodeWithText("Dark").performScrollTo().performClick()

        assertThat(intents).contains(SettingsIntent.ThemeSelected(ThemeSetting.DARK))
    }

    @Test
    fun `tapping the sounds row switches them off`() {
        show(SettingsSamples.content)

        composeRule.onNodeWithText("Sounds").performScrollTo().performClick()

        assertThat(intents).contains(SettingsIntent.SoundsChanged(false))
    }

    @Test
    fun `confirming the warning discards the picks`() {
        show(SettingsSamples.discardPicks)

        composeRule.onNodeWithText("Discard and change").performClick()

        assertThat(intents).contains(SettingsIntent.DiscardConfirmed)
    }
}
