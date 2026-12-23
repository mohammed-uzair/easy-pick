package com.mohammeduzair.easypick.feature.picking.pick

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.mohammeduzair.easypick.core.domain.NormalisedQuantity
import com.mohammeduzair.easypick.core.domain.PendingSubmission
import com.mohammeduzair.easypick.core.domain.PickingRepository
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.domain.normalised
import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.mvi.MviViewModel
import com.mohammeduzair.easypick.core.ui.FeedbackPlayer
import com.mohammeduzair.easypick.feature.picking.VisibleProductOrder
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val KEY_ROUTE = "route"
private const val KEY_PRODUCT = "product"
private const val KEY_CRATES = "crates"
private const val KEY_PIECES = "pieces"

/** Everything the user or a running call changed. The products themselves stay in the repository. */
internal data class PickInput(
    val productNumber: Int,
    /** Null until something is typed. */
    val crates: String? = null,
    val pieces: String? = null,
    /** A save or a move is running, or the sheet is closing. */
    val isBusy: Boolean = false,
)

/** Anything but digits is dropped, so an amount is never negative. */
private fun amount(text: String): Int = text.filter { it.isDigit() }.toIntOrNull() ?: 0

private fun List<PendingSubmission>.locks(routeNumber: Int): Boolean =
    any { it.routeNumber == routeNumber && it.state == SubmissionState.PENDING }

internal fun pickState(
    routeNumber: Int,
    products: List<Product>,
    pending: List<PendingSubmission>,
    input: PickInput,
): PickState {
    val product =
        products.firstOrNull { it.number == input.productNumber }
            ?: return PickState(productNumber = input.productNumber)
    val saved = product.pick?.quantity
    val crates = input.crates ?: saved?.crates?.toString().orEmpty()
    val pieces = input.pieces ?: saved?.pieces?.toString().orEmpty()
    val entered = Quantity(amount(crates), amount(pieces)).normalised(product.unitsPerCrate)
    val target = product.freshLoad.normalised(product.unitsPerCrate)
    return PickState(
        isLoading = false,
        productNumber = product.number,
        name = product.name,
        nameArabic = product.nameArabic,
        status = product.pick?.status ?: PickStatus.NOT_PICKED,
        unitsPerCrate = product.unitsPerCrate,
        truckStock = product.truckStock,
        freshLoad = product.freshLoad,
        targetUnits = (target as? NormalisedQuantity.Valid)?.units,
        crates = crates,
        pieces = pieces,
        entered = (entered as? NormalisedQuantity.Valid)?.quantity,
        enteredUnits = (entered as? NormalisedQuantity.Valid)?.units ?: 0,
        isLocked = pending.locks(routeNumber),
    )
}

/**
 * The number [step] places away from [current]. Follows [order], the list the picker came from, or all
 * products by number when the order is gone. Null past either end.
 */
internal fun neighbour(
    order: List<Int>,
    products: List<Product>,
    current: Int,
    step: Int,
): Int? {
    val numbers = products.map { it.number }.toSet()
    val shown = order.filter { it in numbers }
    val sequence = if (current in shown) shown else numbers.sorted()
    return sequence.getOrNull(sequence.indexOf(current) + step)
}

@HiltViewModel(assistedFactory = PickViewModel.Factory::class)
internal class PickViewModel
    @AssistedInject
    constructor(
        @Assisted(KEY_ROUTE) private val routeNumber: Int,
        @Assisted(KEY_PRODUCT) productNumber: Int,
        private val pickingRepository: PickingRepository,
        visibleOrder: VisibleProductOrder,
        private val feedback: FeedbackPlayer,
        private val savedState: SavedStateHandle,
    ) : MviViewModel<PickState, PickIntent, PickEffect>() {
        /** Taken once, so that saving a pick can't reorder what comes next. */
        private val order = visibleOrder[routeNumber]

        private val input =
            MutableStateFlow(
                PickInput(
                    productNumber = savedState[KEY_PRODUCT] ?: productNumber,
                    crates = savedState[KEY_CRATES],
                    pieces = savedState[KEY_PIECES],
                ),
            )

        override val state: StateFlow<PickState> =
            combine(
                pickingRepository.products(routeNumber),
                pickingRepository.pendingSubmissions,
                input,
            ) { products, pending, input -> pickState(routeNumber, products, pending, input) }
                .asState(PickState(productNumber = input.value.productNumber))

        override fun onIntent(intent: PickIntent) {
            if (input.value.isBusy) return
            when (intent) {
                is PickIntent.QuantityEdited -> {
                    if (intent.productNumber == input.value.productNumber) type(intent.crates, intent.pieces)
                }

                is PickIntent.ConfirmClicked -> {
                    if (intent.productNumber == input.value.productNumber) confirm(intent.crates, intent.pieces)
                }

                PickIntent.SkipClicked -> {
                    move(step = 1)
                }

                PickIntent.PreviousClicked -> {
                    move(step = -1)
                }
            }
        }

        private fun type(
            crates: String,
            pieces: String,
        ) {
            savedState[KEY_CRATES] = crates
            savedState[KEY_PIECES] = pieces
            input.update { it.copy(crates = crates, pieces = pieces) }
        }

        private fun confirm(
            crates: String,
            pieces: String,
        ) {
            type(crates, pieces)
            // Set before launching: a second Enter arrives before the coroutine has run.
            input.update { it.copy(isBusy = true) }
            viewModelScope.launch {
                val number = input.value.productNumber
                val product = pickingRepository.products(routeNumber).first().firstOrNull { it.number == number }
                if (product == null || pickingRepository.pendingSubmissions.first().locks(routeNumber)) {
                    input.update { it.copy(isBusy = false) }
                    return@launch
                }
                val typed = Quantity(amount(crates), amount(pieces))
                val quantity =
                    when (val normalised = typed.normalised(product.unitsPerCrate)) {
                        is NormalisedQuantity.Valid -> normalised.quantity
                        is NormalisedQuantity.InvalidUnitsPerCrate -> normalised.quantity
                    }
                pickingRepository.savePick(routeNumber, number, quantity)
                feedback.positive()
                show(step = 1)
            }
        }

        private fun move(step: Int) {
            input.update { it.copy(isBusy = true) }
            viewModelScope.launch { show(step) }
        }

        /** Shows the product [step] places away, or closes the sheet past either end. */
        private suspend fun show(step: Int) {
            val products = pickingRepository.products(routeNumber).first()
            val next = neighbour(order, products, input.value.productNumber, step)
            if (next == null) {
                // Stays busy: the sheet is on its way out.
                sendEffect(PickEffect.Close)
                return
            }
            savedState[KEY_PRODUCT] = next
            savedState.set<String>(KEY_CRATES, null)
            savedState.set<String>(KEY_PIECES, null)
            input.value = PickInput(productNumber = next)
        }

        @AssistedFactory
        interface Factory {
            fun create(
                @Assisted(KEY_ROUTE) routeNumber: Int,
                @Assisted(KEY_PRODUCT) productNumber: Int,
            ): PickViewModel
        }
    }
