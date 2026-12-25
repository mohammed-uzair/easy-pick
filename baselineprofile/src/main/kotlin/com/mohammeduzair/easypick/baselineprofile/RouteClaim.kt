package com.mohammeduzair.easypick.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import java.util.regex.Pattern

// A claimed route is locked for every other device, so the journey gives it back. The app only
// discards a route that has a pick not yet sent, so one is saved first.
private val SERVE_BUTTON = By.text("Serve")
private val REFUSED_BUTTON = By.text("OK")
private val CLAIM_ANSWER = By.text(Pattern.compile("Serve|OK"))
private val FOCUSED_FIELD = By.clazz("android.widget.EditText").focused(true)
private val LEAVE_DIALOG = By.text("Leave the route?")
private val DISCARD_BUTTON = By.text("Discard")
private val ROUTE_NUMBER = Regex("""Route (\d{3}),""")

private const val MOST_ANSWER_WAITS = 10

// The keyboard and the pick sheet each take one before the products are reached.
private const val MOST_BACKS = 4

/**
 * Runs [journey], which claims a route through the function it is given, and discards that route
 * afterwards, also when a step failed. The same route is claimed each time the function is called.
 */
internal fun holdingRoute(journey: (claim: MacrobenchmarkScope.() -> Unit) -> Unit) {
    var route: Int? = null
    // Told before the server is asked, since it can lock the route and the products still not load.
    val onHeld: (Int?) -> Unit = { route = it }
    val journeyResult =
        runCatching {
            journey {
                val number = route
                if (number == null) claimFreeRoute(onHeld) else claimRoute(number, onHeld)
            }
        }
    // Outside the journey, so that giving the route back is neither measured nor profiled.
    val releaseResult =
        runCatching {
            route?.let { MacrobenchmarkScope(targetAppId(), launchWithClearTask = true).releaseRoute(it) }
        }
    journeyResult.exceptionOrNull()?.let { failure ->
        // The failed step is what gets reported, not what it broke for the release.
        releaseResult.exceptionOrNull()?.let(failure::addSuppressed)
        throw failure
    }
    releaseResult.getOrThrow()
}

/** From the route list to the products of the first route that can be claimed. */
private fun MacrobenchmarkScope.claimFreeRoute(onHeld: (Int?) -> Unit) {
    val tried = mutableSetOf<Int>()
    repeat(MOST_SCROLLS) {
        await(ROUTE_ROW)
        shownRoutes().forEach { number ->
            if (tried.add(number) && tryClaim(number, onHeld)) return
        }
        scrollDown()
    }
    error("No route can be claimed, tried $tried")
}

private fun MacrobenchmarkScope.shownRoutes(): List<Int> =
    device
        .findObjects(ROUTE_ROW)
        .mapNotNull { ROUTE_NUMBER.find(it.contentDescription.orEmpty()) }
        .map { it.groupValues[1].toInt() }

private fun MacrobenchmarkScope.claimRoute(
    number: Int,
    onHeld: (Int?) -> Unit,
) {
    findByScrolling(routeRow(number))
    check(tryClaim(number, onHeld)) { "Route $number can't be claimed" }
}

/** False when the route is served or held by someone else, with the list on screen again. */
private fun MacrobenchmarkScope.tryClaim(
    number: Int,
    onHeld: (Int?) -> Unit,
): Boolean {
    val claimed = tapUntilShown(routeRow(number), CLAIM_ANSWER).text == "Serve" && serve(number, onHeld)
    if (!claimed) dismissRefusal()
    return claimed
}

/** Confirms the claim. The server can still refuse a route that looked free. */
private fun MacrobenchmarkScope.serve(
    number: Int,
    onHeld: (Int?) -> Unit,
): Boolean {
    val button = await(SERVE_BUTTON)
    onHeld(number)
    button.click()
    repeat(MOST_ANSWER_WAITS) {
        if (device.wait(Until.hasObject(PRODUCT_ROW), SHORT_TIMEOUT_MS)) return true
        if (device.hasObject(REFUSED_BUTTON)) {
            onHeld(null)
            return false
        }
    }
    error("Neither products nor a refusal for route $number")
}

private fun MacrobenchmarkScope.dismissRefusal() {
    await(REFUSED_BUTTON).click()
    device.wait(Until.gone(REFUSED_BUTTON), TIMEOUT_MS)
}

private fun routeRow(number: Int) = By.desc(Pattern.compile("Route $number, .+"))

/** Starts afresh, so that it works wherever a failed step left the app. */
private fun MacrobenchmarkScope.releaseRoute(number: Int) {
    killProcess()
    skipOnboarding()
    openRoutes()
    claimRoute(number, onHeld = {})
    openPickSheet()
    // Enter confirms the pick, once the sheet has put the cursor in a field.
    await(FOCUSED_FIELD)
    device.pressEnter()
    device.waitForIdle()
    leaveRoute()
    await(DISCARD_BUTTON).click()
    // The list comes back once the server has been told.
    await(ROUTE_ROW)
}

/** Goes back until the app asks what to do with the unsent pick. */
private fun MacrobenchmarkScope.leaveRoute() {
    repeat(MOST_BACKS) {
        device.pressBack()
        if (device.wait(Until.hasObject(LEAVE_DIALOG), SHORT_TIMEOUT_MS)) return
    }
    await(LEAVE_DIALOG)
}
