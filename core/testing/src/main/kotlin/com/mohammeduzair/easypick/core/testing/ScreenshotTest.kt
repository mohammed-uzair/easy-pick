package com.mohammeduzair.easypick.core.testing

import android.app.Application
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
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
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import org.junit.Rule
import org.junit.rules.ExternalResource
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.TimeZone

/**
 * Share of pixels that may differ from the golden image. Goldens are recorded on a developer machine and
 * CI renders on Linux, where text edges can differ slightly. Keep it small: a changed letter is only a few
 * hundred pixels.
 */
private const val CHANGE_THRESHOLD = 0.0001f

/** Base class for golden image tests. Plain Application, so the Hilt application isn't started. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [37], application = Application::class, qualifiers = "w411dp-h891dp-xhdpi")
open class ScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val zoneRule: TestRule = UtcZoneRule()

    /** Writes `<name>_light.png` and `<name>_dark.png`. Call it once per test. */
    protected fun capture(
        name: String,
        fontScale: Float = 1f,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        content: @Composable () -> Unit,
    ) {
        var darkTheme by mutableStateOf(false)
        composeRule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, fontScale),
                LocalLayoutDirection provides layoutDirection,
            ) {
                // Switching the theme of a shown screen can leave parts of it light, so each theme starts anew.
                key(darkTheme) {
                    EasyPickTheme(darkTheme = darkTheme) { Surface(content = content) }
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
}

/** The golden images also hold when a test runs from the IDE, which does not set the zone of the build. */
private class UtcZoneRule : ExternalResource() {
    private lateinit var previous: TimeZone

    override fun before() {
        previous = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    }

    override fun after() {
        TimeZone.setDefault(previous)
    }
}
