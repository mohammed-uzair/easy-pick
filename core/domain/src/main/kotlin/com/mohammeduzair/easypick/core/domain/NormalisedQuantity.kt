package com.mohammeduzair.easypick.core.domain

import com.mohammeduzair.easypick.core.model.Quantity

sealed interface NormalisedQuantity {
    /** [quantity] has less than one crate of loose pieces, [units] is the total number of pieces. */
    data class Valid(
        val quantity: Quantity,
        val units: Int,
    ) : NormalisedQuantity

    /** The product data is wrong, so the input is kept as it was entered. */
    data class InvalidUnitsPerCrate(
        val quantity: Quantity,
    ) : NormalisedQuantity
}

fun Quantity.normalised(unitsPerCrate: Int): NormalisedQuantity {
    requireNotNegative()
    if (unitsPerCrate <= 0) return NormalisedQuantity.InvalidUnitsPerCrate(this)
    val fullCrates = crates + pieces / unitsPerCrate
    val loosePieces = pieces % unitsPerCrate
    return NormalisedQuantity.Valid(
        quantity = Quantity(fullCrates, loosePieces),
        units = fullCrates * unitsPerCrate + loosePieces,
    )
}

internal fun Quantity.requireNotNegative() {
    require(crates >= 0 && pieces >= 0) { "Quantity must not be negative: $this" }
}
