package com.mohammeduzair.easypick

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** As in the screenshot tests of the other modules, whose test module the app can't use. */
private const val CHANGE_THRESHOLD = 0.0001f

/** The bar of the shell at the three sizes: along the bottom on a phone, a rail on wider windows. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class)
class LargeScreenScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun capture(
        name: String,
        fontScale: Float = 1f,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) {
        var darkTheme by mutableStateOf(false)
        composeRule.setContent {
            // Switching the theme of a shown screen can leave parts of it light, so each theme starts anew.
            key(darkTheme) {
                CompositionLocalProvider(
                    LocalDensity provides Density(LocalDensity.current.density, fontScale),
                    LocalLayoutDirection provides layoutDirection,
                ) {
                    EasyPickApp(setOf(standInScreens), onboardingCompleted = true, darkTheme = darkTheme)
                }
            }
        }
        val options =
            RoborazziOptions(
                compareOptions = RoborazziOptions.CompareOptions(changeThreshold = CHANGE_THRESHOLD),
            )
        listOf("light" to false, "dark" to true).forEach { (suffix, dark) ->
            darkTheme = dark
            composeRule.waitForIdle()
            composeRule.onRoot().captureRoboImage("${name}_$suffix.png", roborazziOptions = options)
        }
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-xhdpi")
    fun phone() = capture("shell_phone")

    @Test
    @Config(qualifiers = "w411dp-h891dp-xhdpi")
    fun phoneLargestFont() = capture("shell_phone_scale2", fontScale = 2f)

    @Test
    @Config(qualifiers = "ar-ldrtl-w411dp-h891dp-xhdpi")
    fun phoneLargestFontArabic() =
        capture("shell_phone_scale2_arabic", fontScale = 2f, layoutDirection = LayoutDirection.Rtl)

    @Test
    @Config(qualifiers = "w673dp-h841dp-xhdpi")
    fun foldable() = capture("shell_foldable")

    @Test
    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    fun tablet() = capture("shell_tablet")
}
