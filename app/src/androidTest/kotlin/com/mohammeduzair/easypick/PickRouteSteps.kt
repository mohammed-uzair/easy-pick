package com.mohammeduzair.easypick

import com.mohammeduzair.easypick.core.ui.R as UiR
import com.mohammeduzair.easypick.feature.onboarding.R as OnboardingR
import com.mohammeduzair.easypick.feature.picking.R as PickingR
import com.mohammeduzair.easypick.feature.routes.R as RoutesR

// Route 140 of the mock API, and the name of the work that submits it.
private const val ROUTE = "140"
private const val ROUTE_NAME = "Palm Trading"
private const val PRODUCT_COUNT = "40"
internal const val SUBMIT_WORK = "submit-picks-$ROUTE"

private class Pick(
    val number: String,
    val name: String,
    val crates: String,
    val pieces: String,
)

/** The first three products of the route, each picked in full: the amounts are their fresh load. */
private val PICKS =
    listOf(
        Pick("1701", "Fresh Milk Full Fat 1L", crates = "6", pieces = "0"),
        Pick("1702", "Laban 200ml", crates = "3", pieces = "0"),
        Pick("1709", "Greek Yoghurt 150g", crates = "4", pieces = "6"),
    )

private val NEXT_PRODUCT = Pick("1712", "Sliced White Bread", crates = "", pieces = "")

/** From the first start to the product list of the route with three products picked. */
internal fun Robot.claimRouteAndPickThreeProducts() {
    click(text(OnboardingR.string.onboarding_skip))
    click(text(R.string.tab_routes))
    val row = text(RoutesR.string.routes_row_spoken, ROUTE, ROUTE_NAME, text(UiR.string.status_open))
    scrollToDescribed(row)
    clickDescribed(row)
    click(text(RoutesR.string.routes_claim_confirm))
    clickDescribed("Product ${PICKS.first().number},")
    PICKS.forEach { pick ->
        // The sheet shows the next product before its fields may be typed in.
        waitFor(title(pick))
        type(text(PickingR.string.pick_crates), pick.crates)
        type(text(PickingR.string.pick_pieces), pick.pieces)
        scrollToAndClick(text(PickingR.string.pick_confirm))
    }
    waitFor(title(NEXT_PRODUCT))
    dismissSheet()
    waitFor(text(PickingR.string.products_progress, PICKS.size.toString(), PRODUCT_COUNT))
}

/** Submits with products still open, which closes the product list. */
internal fun Robot.finishRoute() {
    click(text(PickingR.string.products_finish))
    click(text(PickingR.string.products_finish_anyway))
}

/** The route list shows the route claimed and its picks not sent yet. */
internal fun Robot.seeRouteWaitingToSync() {
    val row = text(RoutesR.string.routes_row_spoken, ROUTE, ROUTE_NAME, text(UiR.string.status_in_progress))
    scrollToDescribed(text(RoutesR.string.routes_row_spoken_sync, row, text(RoutesR.string.routes_waiting_to_sync)))
}

internal fun Robot.seeRoutePartiallyServed() {
    scrollToDescribed(text(RoutesR.string.routes_row_spoken, ROUTE, ROUTE_NAME, text(UiR.string.status_partial)))
}

private fun Robot.title(pick: Pick): String = text(PickingR.string.pick_title, pick.number, pick.name)
