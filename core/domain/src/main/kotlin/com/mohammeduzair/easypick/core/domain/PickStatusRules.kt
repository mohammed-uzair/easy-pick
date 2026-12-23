package com.mohammeduzair.easypick.core.domain

import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.model.RouteStatus

/** The target is the fresh load. */
fun pickStatus(
    picked: Quantity,
    freshLoad: Quantity,
    unitsPerCrate: Int,
): PickStatus {
    freshLoad.requireNotNegative()
    val entered = picked.normalised(unitsPerCrate)
    val target = freshLoad.normalised(unitsPerCrate)
    if (entered !is NormalisedQuantity.Valid || target !is NormalisedQuantity.Valid) {
        // Without a usable crate size the amounts can't be compared, so any amount counts.
        return if (picked.crates > 0 || picked.pieces > 0) PickStatus.PICKED else PickStatus.NOT_PICKED
    }
    return when {
        entered.units == 0 -> PickStatus.NOT_PICKED
        entered.units < target.units -> PickStatus.PARTIALLY_PICKED
        else -> PickStatus.PICKED
    }
}

/** Null means nothing was picked, so there is nothing to submit. */
fun routeStatusAfterSubmit(picks: List<PickStatus>): RouteStatus? =
    when {
        picks.all { it == PickStatus.NOT_PICKED } -> null
        picks.all { it == PickStatus.PICKED } -> RouteStatus.SERVED
        else -> RouteStatus.PARTIALLY_SERVED
    }
