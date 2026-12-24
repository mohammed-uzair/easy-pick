package com.mohammeduzair.easypick.core.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val CHANGE_THRESHOLD = 0.0001f

// Endless animations are stopped at a fixed frame, so that their images don't change from run to run.
private const val FRAME_MILLIS = 500L
private const val LARGEST_FONT = 2f

/** Every component runs once per theme: switching the theme of a shown screen doesn't redraw all of it. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ComponentScreenshotTest(
    private val theme: String,
) {
    @get:Rule
    val composeRule = createComposeRule()

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes() = listOf("light", "dark")
    }

    @Test
    fun curvedHeader() = capture("curved_header") { CurvedHeader(heightFraction = 0.25f) { Text("Title") } }

    @Test
    fun topBar() =
        capture("top_bar") {
            Column {
                EasyPickTopBar(title = "With back", onBack = {}, backDescription = "Back") {
                    FilterButton(activeCount = 0, onClick = {}, contentDescription = "Filter")
                }
                EasyPickTopBar(title = "Top level", onBack = null, backDescription = "Back")
            }
        }

    @Test
    fun topBarLargestFont() =
        capture("top_bar_scale2", fontScale = LARGEST_FONT) { LongTopBar("Products of the northern route", "Back") }

    @Test
    @Config(qualifiers = "+ar-ldrtl")
    fun topBarLargestFontArabic() =
        capture("top_bar_scale2_arabic", fontScale = LARGEST_FONT, layoutDirection = LayoutDirection.Rtl) {
            LongTopBar("منتجات المسار الشمالي", "رجوع")
        }

    @Composable
    private fun LongTopBar(
        title: String,
        back: String,
    ) {
        EasyPickTopBar(title = title, onBack = {}, backDescription = back) {
            FilterButton(activeCount = 3, onClick = {}, contentDescription = "Filter")
        }
    }

    @Test
    fun primaryButton() =
        capture("primary_button") {
            Column {
                PrimaryButton(text = "Continue", onClick = {})
                PrimaryButton(text = "Continue", onClick = {}, isBusy = true)
            }
        }

    @Test
    fun searchField() =
        capture("search_field") {
            Column {
                SearchField(query = "", actions = SearchActions({}, {}), label = "Search")
                SearchField(query = "North", actions = SearchActions({}, {}), label = "Search") {
                    Icon(painterResource(R.drawable.ic_filter), contentDescription = null)
                }
            }
        }

    @Test
    fun filterButton() =
        capture("filter_button") {
            Column {
                FilterButton(activeCount = 0, onClick = {}, contentDescription = "Filter")
                FilterButton(activeCount = 3, onClick = {}, contentDescription = "Filter")
            }
        }

    @Test
    fun countDisplay() = capture("count_display") { CountDisplay(label = "Open", count = 1280) }

    @Test
    fun loadingState() = capture("loading_state") { LoadingState(text = "Loading") }

    @Test
    fun messageState() =
        capture("message_state") {
            MessageState(title = "No connection", message = "Check the network.", actionLabel = "Retry")
        }

    @Test
    fun offlineBanner() =
        capture("offline_banner") {
            OfflineBanner(text = "You are offline", actionLabel = "Retry", onAction = {})
        }

    @Test
    fun dialog() =
        capture("dialog", node = { composeRule.onNode(isDialog()) }) {
            EasyPickDialog(
                text = DialogText("Discard changes?", "Your changes are not saved.", "Discard", "Cancel"),
                onConfirm = {},
                onDismiss = {},
            )
        }

    /** The icons and colours of the four statuses, which have no component of their own here. */
    @Test
    fun statusStyles() =
        capture("status_styles") {
            val status = EasyPickTheme.status
            Column {
                listOf(
                    "Open" to status.open,
                    "In progress" to status.inProgress,
                    "Partial" to status.partial,
                    "Done" to status.done,
                ).forEach { (name, style) ->
                    Surface(color = style.container, contentColor = style.content) {
                        Column(Modifier.padding(EasyPickTheme.spacing.medium)) {
                            Icon(painterResource(style.icon), contentDescription = null)
                            Text(name)
                        }
                    }
                }
            }
        }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun capture(
        name: String,
        fontScale: Float = 1f,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        node: () -> SemanticsNodeInteraction = { composeRule.onRoot() },
        content: @Composable () -> Unit,
    ) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, fontScale),
                LocalLayoutDirection provides layoutDirection,
            ) {
                EasyPickTheme(darkTheme = theme == "dark") { Surface(content = content) }
            }
        }
        composeRule.mainClock.advanceTimeBy(FRAME_MILLIS)
        val options =
            RoborazziOptions(
                compareOptions = RoborazziOptions.CompareOptions(changeThreshold = CHANGE_THRESHOLD),
            )
        node().captureRoboImage("${name}_$theme.png", options)
    }
}
