package com.mohammeduzair.easypick.feature.picking.pick

import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.Quantity

/** One state per thing the sheet can look like. Previews and screenshot tests both use them. */
internal object PickSamples {
    val loading = PickState()
    val content =
        PickState(
            isLoading = false,
            productNumber = 1001,
            name = "Butter Croissant",
            nameArabic = "كرواسون بالزبدة",
            status = PickStatus.PARTIALLY_PICKED,
            unitsPerCrate = 40,
            truckStock = Quantity(2, 0),
            freshLoad = Quantity(5, 0),
            targetUnits = 200,
            crates = "2",
            pieces = "95",
            entered = Quantity(4, 15),
            enteredUnits = 175,
        )
    val fillTarget = content.copy(targetFill = Quantity(5, 0))
    val untouched =
        content.copy(
            status = PickStatus.NOT_PICKED,
            crates = "",
            pieces = "",
            entered = Quantity(0, 0),
            enteredUnits = 0,
        )
    val invalidUnits =
        content.copy(unitsPerCrate = 0, targetUnits = null, entered = null, enteredUnits = 0)
    val locked = content.copy(isLocked = true)
}
