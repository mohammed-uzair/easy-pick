package com.mohammeduzair.easypick.feature.picking.pick

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.mohammeduzair.easypick.core.analytics.AnalyticsEvent
import com.mohammeduzair.easypick.core.analytics.Experiment
import com.mohammeduzair.easypick.core.analytics.Experiments
import com.mohammeduzair.easypick.core.domain.NormalisedQuantity
import com.mohammeduzair.easypick.core.domain.PendingSubmission
import com.mohammeduzair.easypick.core.domain.PickingRepository
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.domain.asciiDigits
import com.mohammeduzair.easypick.core.domain.normalised
import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.mvi.MviViewModel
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
import java.time.Duration
import java.time.Instant

private const val KEY_ROUTE = "route"
private const val KEY_PRODUCT = "product"
private const val KEY_CRATES = "crates"
private const val KEY_PIECES = "pieces"
private const val KEY_ORDER = "order"
private const val KEY_USED_FILL = "usedFillTarget"

/** Everything the user or a running call changed. The products themselves stay in the repository. */
internal data class PickInput(
    val productNumber: Int,
    /** Null until something is typed. */
    val crates: String? = null,
    val pieces: String? = null,
    /** A save or a move is running, or the sheet is closing. */
    val isBusy: Boolean = false,
    /** Decided once when the product comes up, so the button can't appear or vanish under a finger. */
    val fillTarget: Boolean = false,
    val usedFillTarget: Boolean = false,
)

/** Anything but digits is dropped, so an amount is never negative. */
private fun amount(text: String): Int = text.asciiDigits().filter { it.isDigit() }.toIntOrNull() ?: 0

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
        targetFill =
            (target as? NormalisedQuantity.Valid)
                ?.takeIf { input.fillTarget && it.units > 0 && !pending.locks(routeNumber) }
                ?.quantity,
    )
}

private fun pickConfirmed(
    routeNumber: Int,
    product: Product,
    typed: Quantity,
    seconds: Long,
    usedFillTarget: Boolean,
): AnalyticsEvent {
    val entered = typed.normalised(product.unitsPerCrate) as? NormalisedQuantity.Valid
    val target = product.freshLoad.normalised(product.unitsPerCrate) as? NormalisedQuantity.Valid
    return AnalyticsEvent.PickConfirmed(
        routeNumber = routeNumber,
        number = product.number,
        seconds = seconds,
        matchesTarget = target != null && entered?.units == target.units,
        usedFillTarget = usedFillTarget,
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
        private val savedState: SavedStateHandle,
        private val services: PickSheetServices,
        private val experiments: Experiments,
    ) : MviViewModel<PickState, PickIntent, PickEffect>() {
        /** Taken when a product is opened, so that saving a pick can't reorder what comes next. */
        private var order = takeOrder()

        /** The sheet asked to be closed and takes no more input until a product is requested. */
        private var isClosing = false

        private val input =
            MutableStateFlow(
                PickInput(
                    productNumber = savedState[KEY_PRODUCT] ?: productNumber,
                    crates = savedState[KEY_CRATES],
                    pieces = savedState[KEY_PIECES],
                    fillTarget = offersFillTarget(),
                    usedFillTarget = savedState[KEY_USED_FILL] ?: false,
                ),
            )

        /** When the product now on the sheet came up. */
        private var shownAt: Instant = services.clock.instant()

        init {
            services.tracker.track(AnalyticsEvent.ProductOpened(routeNumber, input.value.productNumber))
        }

        override val state: StateFlow<PickState> =
            combine(
                pickingRepository.products(routeNumber),
                pickingRepository.pendingSubmissions,
                input,
            ) { products, pending, input -> pickState(routeNumber, products, pending, input) }
                .asState(PickState(productNumber = input.value.productNumber))

        override fun onIntent(intent: PickIntent) {
            when (intent) {
                is PickIntent.ProductRequested -> {
                    request(intent.productNumber)
                }

                is PickIntent.QuantityEdited -> {
                    if (accepts(intent.productNumber)) type(intent.crates, intent.pieces)
                }

                is PickIntent.ConfirmClicked -> {
                    if (accepts(intent.productNumber)) confirm(intent.crates, intent.pieces)
                }

                is PickIntent.FillTargetClicked -> {
                    if (accepts(intent.productNumber)) useFillTarget()
                }

                PickIntent.SkipClicked -> {
                    move(step = 1)
                }

                PickIntent.PreviousClicked -> {
                    move(step = -1)
                }
            }
        }

        private fun offersFillTarget(): Boolean = experiments.isTreatment(Experiment.PICK_FILL_TARGET)

        private fun useFillTarget() {
            savedState[KEY_USED_FILL] = true
            input.update { it.copy(usedFillTarget = true) }
        }

        private fun accepts(productNumber: Int): Boolean =
            !input.value.isBusy && productNumber == input.value.productNumber

        private fun request(productNumber: Int) {
            // The same product again, after a rotation or a resize, keeps what was typed.
            if (productNumber == input.value.productNumber && !isClosing) return
            isClosing = false
            order = takeOrder()
            open(productNumber)
        }

        /** The list as it is now, or the one taken before the process was recreated. */
        private fun takeOrder(): List<Int> {
            val taken =
                services.visibleOrder[routeNumber].ifEmpty { savedState.get<IntArray>(KEY_ORDER)?.toList().orEmpty() }
            savedState[KEY_ORDER] = taken.toIntArray()
            return taken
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
            val openedAt = shownAt
            val usedFillTarget = input.value.usedFillTarget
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
                val seconds = Duration.between(openedAt, services.clock.instant()).seconds
                services.tracker.track(pickConfirmed(routeNumber, product, typed, seconds, usedFillTarget))
                services.feedback.positive()
                // Another product may have been requested while this one was saved.
                if (input.value.productNumber == number) show(step = 1)
            }
        }

        private fun move(step: Int) {
            if (input.value.isBusy) return
            input.update { it.copy(isBusy = true) }
            viewModelScope.launch { show(step) }
        }

        /** Shows the product [step] places away, or closes the sheet past either end. */
        private suspend fun show(step: Int) {
            val current = input.value.productNumber
            val products = pickingRepository.products(routeNumber).first()
            if (input.value.productNumber != current) return
            val next = neighbour(order, products, current, step)
            if (next == null) {
                // Stays busy: the sheet is on its way out.
                isClosing = true
                sendEffect(PickEffect.Close)
                return
            }
            open(next)
            sendEffect(PickEffect.Moved(next))
        }

        private fun open(productNumber: Int) {
            savedState[KEY_PRODUCT] = productNumber
            savedState.set<String>(KEY_CRATES, null)
            savedState.set<String>(KEY_PIECES, null)
            savedState.set<Boolean>(KEY_USED_FILL, null)
            input.value = PickInput(productNumber = productNumber, fillTarget = offersFillTarget())
            shownAt = services.clock.instant()
            services.tracker.track(AnalyticsEvent.ProductOpened(routeNumber, productNumber))
        }

        @AssistedFactory
        interface Factory {
            fun create(
                @Assisted(KEY_ROUTE) routeNumber: Int,
                @Assisted(KEY_PRODUCT) productNumber: Int,
            ): PickViewModel
        }
    }
