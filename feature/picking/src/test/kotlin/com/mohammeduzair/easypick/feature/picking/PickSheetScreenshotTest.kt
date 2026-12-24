package com.mohammeduzair.easypick.feature.picking

import android.app.Application
import android.content.pm.ApplicationInfo
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.feature.picking.pick.PickSamples
import com.mohammeduzair.easypick.feature.picking.pick.PickScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val CHANGE_THRESHOLD = 0.0001f

/** The pick in its bottom sheet, which is a window of its own, at the largest text size. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [37], application = Application::class, qualifiers = "w411dp-h891dp-xhdpi", fontScale = 2f)
class PickSheetScreenshotTest(
    private val theme: String,
) {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun sheet() = capture("pick_sheet_scale2", ProductsSamples.content, LayoutDirection.Ltr)

    @Test
    @Config(qualifiers = "+ar")
    fun sheetArabic() {
        // A sheet has its own window, which stays left to right unless the application supports the other way.
        val application = ApplicationProvider.getApplicationContext<Application>()
        application.applicationInfo.flags = application.applicationInfo.flags or ApplicationInfo.FLAG_SUPPORTS_RTL
        capture("pick_sheet_scale2_arabic", ProductsSamples.arabicContent, LayoutDirection.Rtl)
    }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun capture(
        name: String,
        products: ProductsState,
        layoutDirection: LayoutDirection,
    ) {
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                EasyPickTheme(darkTheme = theme == "dark") {
                    ProductsAndPick(products) { PickScreen(PickSamples.content, onIntent = {}) }
                }
            }
        }
        val options =
            RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = CHANGE_THRESHOLD))
        composeRule.onAllNodes(isRoot())[1].captureRoboImage("${name}_$theme.png", options)
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes() = listOf("light", "dark")
    }
}
