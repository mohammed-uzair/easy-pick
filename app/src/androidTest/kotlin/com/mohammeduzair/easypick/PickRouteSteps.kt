package com.mohammeduzair.easypick

import androidx.annotation.StringRes
import com.mohammeduzair.easypick.core.ui.R as UiR
import com.mohammeduzair.easypick.feature.onboarding.R as OnboardingR
import com.mohammeduzair.easypick.feature.picking.R as PickingR
import com.mohammeduzair.easypick.feature.routes.R as RoutesR

// Route 140 of the mock API, and the name of the work that submits it.
internal const val ROUTE = "140"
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

private val FOURTH_PRODUCT = Pick("1712", "Sliced White Bread", crates = "8", pieces = "0")

private val FIFTH_PRODUCT = Pick("1713", "Butter Croissant 6 Pack", crates = "5", pieces = "0")

/** From the first start to the product list of the route with three products picked. */
internal fun Robot.claimRouteAndPickThreeProducts() {
    skipOnboarding()
    click(text(R.string.tab_routes))
    claimRoute(UiR.string.status_open)
    openProduct(PICKS.first())
    PICKS.forEach { pick(it) }
    closeSheetBefore(FOURTH_PRODUCT)
    seePickedCount(PICKS.size)
}

internal fun Robot.skipOnboarding() {
    click(text(OnboardingR.string.onboarding_skip))
}

/** From the route list, where the route has [status] and maybe a note about its picks, to its product list. */
internal fun Robot.claimRoute(
    @StringRes status: Int,
    @StringRes sync: Int? = null,
) {
    seeRoute(status, sync)
    clickDescribed(routeRow(status, sync))
    click(text(RoutesR.string.routes_claim_confirm))
}

/** Picks the product after the first three in full, from the product list and back to it. */
internal fun Robot.pickFourthProduct() {
    openProduct(FOURTH_PRODUCT)
    pick(FOURTH_PRODUCT)
    closeSheetBefore(FIFTH_PRODUCT)
}

internal fun Robot.seePickedCount(count: Int) {
    waitFor(text(PickingR.string.products_progress, count.toString(), PRODUCT_COUNT))
}

/** Submits with products still open, which closes the product list. */
internal fun Robot.finishRoute() {
    click(text(PickingR.string.products_finish))
    click(text(PickingR.string.products_finish_anyway))
}

/** The route list shows the route claimed and its picks not sent yet. */
internal fun Robot.seeRouteWaitingToSync() {
    seeRoute(UiR.string.status_in_progress, RoutesR.string.routes_waiting_to_sync)
}

internal fun Robot.seeRoutePartiallyServed() {
    seeRoute(UiR.string.status_partial)
}

/** Scrolls the route list to the route with exactly this [status] and note about its picks. */
internal fun Robot.seeRoute(
    @StringRes status: Int,
    @StringRes sync: Int? = null,
) {
    scrollToDescribed(routeRow(status, sync))
}

/** From the product list back to the route list, when no picks are waiting to be confirmed. */
internal fun Robot.leaveProducts() {
    clickDescribed(text(PickingR.string.products_back))
}

private fun Robot.routeRow(
    @StringRes status: Int,
    @StringRes sync: Int?,
): String {
    val row = text(RoutesR.string.routes_row_spoken, ROUTE, ROUTE_NAME, text(status))
    return if (sync == null) row else text(RoutesR.string.routes_row_spoken_sync, row, text(sync))
}

private fun Robot.openProduct(pick: Pick) {
    clickDescribed("Product ${pick.number},")
}

private fun Robot.pick(pick: Pick) {
    // The sheet shows the next product before its fields may be typed in.
    waitFor(title(pick))
    type(text(PickingR.string.pick_crates), pick.crates)
    type(text(PickingR.string.pick_pieces), pick.pieces)
    scrollToAndClick(text(PickingR.string.pick_confirm))
}

/** Closes the sheet once it has moved on to [next], so that the pick before is stored. */
private fun Robot.closeSheetBefore(next: Pick) {
    waitFor(title(next))
    dismissSheet()
}

private fun Robot.title(pick: Pick): String = text(PickingR.string.pick_title, pick.number, pick.name)
