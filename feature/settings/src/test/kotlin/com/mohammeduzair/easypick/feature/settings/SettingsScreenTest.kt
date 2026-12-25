package com.mohammeduzair.easypick.feature.settings

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.model.ThemeSetting
import com.mohammeduzair.easypick.core.testclock.TEST_ZONE
import com.mohammeduzair.easypick.core.testclock.TestClock
import com.mohammeduzair.easypick.core.testing.FakeSettingsRepository
import com.mohammeduzair.easypick.core.testing.assertAccessible
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [37], application = Application::class)
class SettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val intents = mutableListOf<SettingsIntent>()

    private fun show(state: SettingsState) {
        composeRule.setContent { EasyPickTheme { SettingsScreen(state, version = "2.0.0", intents::add) } }
        composeRule.assertAccessible()
    }

    @Test
    fun `the loading state is accessible`() {
        show(SettingsSamples.loading)

        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)).assertExists()
    }

    @Test
    fun `other choices are accessible`() {
        show(SettingsSamples.chosen)

        composeRule.onNodeWithText("Dairy").assert(hasRole(Role.RadioButton))
    }

    @Test
    fun `section titles are headings`() {
        show(SettingsSamples.content)

        listOf("Work setup", "Appearance", "Behaviour", "About").forEach {
            composeRule.onNodeWithText(it).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        }
    }

    @Test
    fun `the date picker is named`() {
        show(SettingsSamples.pickDate)

        composeRule.onNode(hasPaneTitle("Sales date")).assertExists()
    }

    @Test
    fun `the licences are accessible and each is one item`() {
        composeRule.setContent { EasyPickTheme { LicencesScreen(onBack = {}) } }
        composeRule.assertAccessible()

        composeRule.onNode(hasText("CameraX") and hasText("Apache License 2.0")).assertExists()
    }

    @Test
    fun `the component catalogue is accessible`() {
        composeRule.setContent {
            EasyPickTheme { CatalogueScreen(onBack = {}, onPositiveFeedback = {}, onNegativeFeedback = {}) }
        }

        composeRule.assertAccessible()
    }

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    private fun hasPaneTitle(title: String) = SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, title)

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
        composeRule.assertAccessible()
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
        val viewModel = SettingsViewModel(FakeSettingsRepository(), TestClock(), TEST_ZONE)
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

        composeRule.assertAccessible()
        composeRule.onNodeWithText("Source code").performScrollTo().performClick()

        composeRule.onNodeWithText("No app on this device can open the link.").assertExists()
    }

    @Test
    fun `an invalid depot code shows its error under the field`() {
        show(SettingsSamples.invalidDepot)

        composeRule.onNodeWithText("Enter 1 to 6 digits.").assertExists()
        composeRule
            .onNode(hasSetTextAction())
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Enter 1 to 6 digits."))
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
        composeRule.onNode(hasPaneTitle("Discard unsent picks?")).assertExists()

        composeRule.onNodeWithText("Discard and change").performClick()

        assertThat(intents).contains(SettingsIntent.DiscardConfirmed)
    }
}
