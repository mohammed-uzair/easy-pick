package com.mohammeduzair.easypick.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import java.util.regex.Pattern

// Every selector of the measured journey is here. They are the English texts on screen, so the
// device has to run in English. A list row is one node that only has a description.
private val ONBOARDING_OR_SHELL = By.text(Pattern.compile("Next|Home"))
private val ONBOARDING_NEXT = By.text("Next")
private val ONBOARDING_SKIP = By.text("Skip")
private val HOME_TAB = By.text("Home")
private val ROUTES_TAB = By.text("Routes")
internal val ROUTE_ROW = By.desc(Pattern.compile("Route \\d{3}, .+"))
internal val PRODUCT_ROW = By.desc(Pattern.compile("Product \\d{4}, .+"))
private val PICK_SHEET = By.text("Crates")
private val SCROLLABLE = By.scrollable(true)

internal const val TIMEOUT_MS = 30_000L
internal const val SHORT_TIMEOUT_MS = 3_000L
internal const val MOST_SCROLLS = 10
private const val MOST_TAPS = 5
private const val SCROLL_STEP = 0.5f

// Keeps a swipe away from the edges, where the system would take it as a gesture of its own.
private const val GESTURE_MARGIN_PART = 5

/** Build types change the application id, so the Gradle task says which one to drive. */
internal fun targetAppId(): String =
    requireNotNull(InstrumentationRegistry.getArguments().getString("targetAppId")) {
        "targetAppId is not set. Run this through the baselineProfile Gradle task."
    }

/** Starts the app and ends on the tabs, whether or not onboarding was completed before. */
internal fun MacrobenchmarkScope.skipOnboarding() {
    startActivityAndWait()
    await(ONBOARDING_OR_SHELL)
    if (device.hasObject(ONBOARDING_NEXT)) await(ONBOARDING_SKIP).click()
    await(HOME_TAB)
}

/** From the tabs to the loaded route list. */
internal fun MacrobenchmarkScope.openRoutes() {
    await(ROUTES_TAB).click()
    await(ROUTE_ROW)
}

/** Flings the list on screen to its end and back. */
internal fun MacrobenchmarkScope.scrollList() {
    fling(Direction.DOWN)
    fling(Direction.UP)
}

/** From the products to the pick of the first one shown. */
internal fun MacrobenchmarkScope.openPickSheet() {
    tapUntilShown(PRODUCT_ROW, PICK_SHEET)
}

internal fun MacrobenchmarkScope.await(selector: BySelector): UiObject2 =
    requireNotNull(device.wait(Until.findObject(selector), TIMEOUT_MS)) { "Not on screen: $selector" }

/** A list row ignores taps while its screen is still coming in, so it is tapped until that has an effect. */
internal fun MacrobenchmarkScope.tapUntilShown(
    row: BySelector,
    expected: BySelector,
): UiObject2 {
    repeat(MOST_TAPS) {
        await(row).click()
        device.wait(Until.findObject(expected), SHORT_TIMEOUT_MS)?.let { return it }
    }
    return await(expected)
}

private fun MacrobenchmarkScope.fling(direction: Direction) {
    val list = largestList()
    list.setGestureMargin(device.displayWidth / GESTURE_MARGIN_PART)
    list.fling(direction)
    device.waitForIdle()
}

private fun MacrobenchmarkScope.largestList(): UiObject2 {
    await(SCROLLABLE)
    return device.findObjects(SCROLLABLE).maxBy { it.visibleBounds.height() }
}

internal fun MacrobenchmarkScope.findByScrolling(selector: BySelector): UiObject2 {
    repeat(MOST_SCROLLS) {
        if (device.hasObject(selector)) return await(selector)
        scrollDown()
    }
    return await(selector)
}

/** Half a screen further down the list. */
internal fun MacrobenchmarkScope.scrollDown() {
    val list = largestList()
    list.setGestureMargin(device.displayWidth / GESTURE_MARGIN_PART)
    list.scroll(Direction.DOWN, SCROLL_STEP)
    device.waitForIdle()
}
