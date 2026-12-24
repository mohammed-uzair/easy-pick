package com.mohammeduzair.easypick.feature.settings

import android.app.Application
import android.content.pm.ApplicationInfo
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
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

    @Test
    @Config(fontScale = 2f)
    fun discardPicksLargeText() = capture("dialog_discard_picks_scale2", SettingsSamples.discardPicks)

    @Test
    @Config(fontScale = 2f)
    fun pickDateLargeText() = capture("dialog_pick_date_scale2", SettingsSamples.pickDate)

    @Test
    @Config(fontScale = 2f, qualifiers = "+ar")
    fun discardPicksLargeArabic() = captureArabic("dialog_discard_picks_scale2_arabic", SettingsSamples.discardPicks)

    @Test
    @Config(fontScale = 2f, qualifiers = "+ar")
    fun pickDateLargeArabic() = captureArabic("dialog_pick_date_scale2_arabic", SettingsSamples.pickDate)

    private fun captureArabic(
        name: String,
        state: SettingsState,
    ) {
        // A dialog has its own window, which stays left to right unless the application supports the other way.
        val application = ApplicationProvider.getApplicationContext<Application>()
        application.applicationInfo.flags = application.applicationInfo.flags or ApplicationInfo.FLAG_SUPPORTS_RTL
        capture(name, state, LayoutDirection.Rtl)
    }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun capture(
        name: String,
        state: SettingsState,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) {
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                EasyPickTheme(darkTheme = theme == "dark") { SettingsScreen(state, version = "2.0.0", onIntent = {}) }
            }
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
