package com.mohammeduzair.easypick.feature.settings

import android.app.Application
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val CHANGE_THRESHOLD = 0.0001f

/** A dialog has a window of its own, which the screen captures of [SettingsScreenshotTest] don't include. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class, qualifiers = "w411dp-h891dp-xhdpi")
class SettingsDialogScreenshotTest(
    private val theme: String,
) {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun discardPicks() = capture("dialog_discard_picks", SettingsSamples.discardPicks)

    @Test
    fun pickDate() = capture("dialog_pick_date", SettingsSamples.pickDate)

    @OptIn(ExperimentalRoborazziApi::class)
    private fun capture(
        name: String,
        state: SettingsState,
    ) {
        composeRule.setContent {
            EasyPickTheme(darkTheme = theme == "dark") { SettingsScreen(state, version = "2.0.0", onIntent = {}) }
        }
        val options =
            RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = CHANGE_THRESHOLD))
        composeRule.onNode(isDialog()).captureRoboImage("${name}_$theme.png", options)
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes() = listOf("light", "dark")
    }
}
