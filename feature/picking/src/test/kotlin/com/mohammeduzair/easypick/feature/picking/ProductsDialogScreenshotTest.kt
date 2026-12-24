package com.mohammeduzair.easypick.feature.picking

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

/** A dialog has a window of its own, which the screen captures of [ProductsScreenshotTest] don't include. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [37], application = Application::class, qualifiers = "w411dp-h891dp-xhdpi")
class ProductsDialogScreenshotTest(
    private val theme: String,
) {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun nothingPicked() = capture("dialog_nothing_picked", ProductsSamples.nothingPicked)

    @Test
    fun confirmFinish() = capture("dialog_finish", ProductsSamples.confirmFinish)

    @Test
    fun confirmLeave() = capture("dialog_leave", ProductsSamples.confirmLeave)

    @Test
    fun confirmDiscard() = capture("dialog_discard", ProductsSamples.confirmDiscard)

    @Test
    @Config(qualifiers = "+ar")
    fun confirmFinishArabic() = captureArabic("dialog_finish_arabic", ProductsSamples.confirmFinish)

    @Test
    @Config(fontScale = 2f)
    fun nothingPickedScale2() = capture("dialog_nothing_picked_scale2", ProductsSamples.nothingPicked)

    @Test
    @Config(fontScale = 2f)
    fun confirmFinishScale2() = capture("dialog_finish_scale2", ProductsSamples.confirmFinish)

    @Test
    @Config(fontScale = 2f)
    fun confirmLeaveScale2() = capture("dialog_leave_scale2", ProductsSamples.confirmLeave)

    @Test
    @Config(fontScale = 2f)
    fun confirmDiscardScale2() = capture("dialog_discard_scale2", ProductsSamples.confirmDiscard)

    @Test
    @Config(qualifiers = "+ar", fontScale = 2f)
    fun nothingPickedScale2Arabic() =
        captureArabic("dialog_nothing_picked_scale2_arabic", ProductsSamples.nothingPicked)

    @Test
    @Config(qualifiers = "+ar", fontScale = 2f)
    fun confirmFinishScale2Arabic() = captureArabic("dialog_finish_scale2_arabic", ProductsSamples.confirmFinish)

    @Test
    @Config(qualifiers = "+ar", fontScale = 2f)
    fun confirmLeaveScale2Arabic() = captureArabic("dialog_leave_scale2_arabic", ProductsSamples.confirmLeave)

    @Test
    @Config(qualifiers = "+ar", fontScale = 2f)
    fun confirmDiscardScale2Arabic() = captureArabic("dialog_discard_scale2_arabic", ProductsSamples.confirmDiscard)

    private fun captureArabic(
        name: String,
        state: ProductsState,
    ) {
        // A dialog has its own window, which stays left to right unless the application supports the other way.
        val application = ApplicationProvider.getApplicationContext<Application>()
        application.applicationInfo.flags = application.applicationInfo.flags or ApplicationInfo.FLAG_SUPPORTS_RTL
        capture(name, ProductsSamples.arabicContent.copy(dialog = state.dialog), LayoutDirection.Rtl)
    }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun capture(
        name: String,
        state: ProductsState,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) {
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                EasyPickTheme(darkTheme = theme == "dark") { ProductsScreen(state, onIntent = {}) }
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
