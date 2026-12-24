package com.mohammeduzair.easypick.feature.picking.pick

import androidx.compose.runtime.Immutable
import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.Quantity

/** The defaults are the first frame. */
@Immutable
internal data class PickState(
    /** The product is not read yet, so there is nothing to type into. */
    val isLoading: Boolean = true,
    val productNumber: Int = 0,
    val name: String = "",
    val nameArabic: String? = null,
    val status: PickStatus = PickStatus.NOT_PICKED,
    val unitsPerCrate: Int = 0,
    val truckStock: Quantity = Quantity(0, 0),
    val freshLoad: Quantity = Quantity(0, 0),
    /** The fresh load in pieces. Null when the units per crate are unusable. */
    val targetUnits: Int? = null,
    /** What the fields start with: typed, saved or empty. */
    val crates: String = "",
    val pieces: String = "",
    /** The typed amounts in full crates and loose pieces. Null when the units per crate are unusable. */
    val entered: Quantity? = null,
    val enteredUnits: Int = 0,
    /** The route waits to be sent, so a change could stay behind unsent. */
    val isLocked: Boolean = false,
    /** What the "Fill target" button writes into the fields. Null when there is no button. */
    val targetFill: Quantity? = null,
) {
    val hasInvalidUnits: Boolean
        get() = !isLoading && unitsPerCrate <= 0
}

/** Those that carry a product number are ignored once the sheet moved on to another product. */
internal sealed interface PickIntent {
    data class QuantityEdited(
        val productNumber: Int,
        val crates: String,
        val pieces: String,
    ) : PickIntent

    /** Carries the field texts, because the last key can arrive together with Enter. */
    data class ConfirmClicked(
        val productNumber: Int,
        val crates: String,
        val pieces: String,
    ) : PickIntent

    /** The fields are already filled; this only says that the button was used. */
    data class FillTargetClicked(
        val productNumber: Int,
    ) : PickIntent

    data object SkipClicked : PickIntent

    data object PreviousClicked : PickIntent

    /** The destination asks for a product. It wins over whatever the sheet is doing. */
    data class ProductRequested(
        val productNumber: Int,
    ) : PickIntent
}

internal sealed interface PickEffect {
    data object Close : PickEffect

    /** The sheet went on to another product by itself. */
    data class Moved(
        val productNumber: Int,
    ) : PickEffect
}
