package com.mohammeduzair.easypick.feature.routes

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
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

/** A dialog has a window of its own, which the screen captures of [RoutesScreenshotTest] don't include. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class, qualifiers = "w411dp-h891dp-xhdpi")
class RoutesDialogScreenshotTest(
    private val theme: String,
) {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun confirm() = capture("dialog_confirm", RoutesSamples.confirm)

    @Test
    fun served() = capture("dialog_served", RoutesSamples.served)

    @Test
    fun locked() = capture("dialog_locked", RoutesSamples.locked)

    @Test
    @Config(fontScale = 2f)
    fun confirmScale2() = capture("dialog_confirm_scale2", RoutesSamples.confirm)

    @Test
    @Config(fontScale = 2f)
    fun servedScale2() = capture("dialog_served_scale2", RoutesSamples.served)

    @Test
    @Config(fontScale = 2f)
    fun lockedScale2() = capture("dialog_locked_scale2", RoutesSamples.locked)

    @Test
    @Config(fontScale = 2f, qualifiers = "+ar")
    fun confirmScale2Arabic() = capture("dialog_confirm_scale2_arabic", RoutesSamples.confirm, LayoutDirection.Rtl)

    @Test
    @Config(fontScale = 2f, qualifiers = "+ar")
    fun servedScale2Arabic() = capture("dialog_served_scale2_arabic", RoutesSamples.served, LayoutDirection.Rtl)

    @Test
    @Config(fontScale = 2f, qualifiers = "+ar")
    fun lockedScale2Arabic() = capture("dialog_locked_scale2_arabic", RoutesSamples.locked, LayoutDirection.Rtl)

    @OptIn(ExperimentalRoborazziApi::class)
    private fun capture(
        name: String,
        state: RoutesState,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) {
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                EasyPickTheme(darkTheme = theme == "dark") { RoutesScreen(state, onIntent = {}) }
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
