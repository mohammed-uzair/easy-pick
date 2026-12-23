package com.mohammeduzair.easypick.feature.picking

import androidx.lifecycle.viewModelScope
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.PendingSubmission
import com.mohammeduzair.easypick.core.domain.PickingRepository
import com.mohammeduzair.easypick.core.domain.RouteRepository
import com.mohammeduzair.easypick.core.domain.SettingsRepository
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.domain.matching
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.Route
import com.mohammeduzair.easypick.core.mvi.MviViewModel
import com.mohammeduzair.easypick.core.ui.UiText
import com.mohammeduzair.easypick.core.ui.toUiText
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Everything the user or a running call changed. The products themselves stay in the repository. */
internal data class ProductsInput(
    val query: String = "",
    /** Null until the remembered filter is read. */
    val filter: ListFilter? = null,
    val arabic: Boolean = false,
    val isFilterOpen: Boolean = false,
    val dialog: ProductsDialog? = null,
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
    val isBusy: Boolean = false,
)

private val Product.status: PickStatus
    get() = pick?.status ?: PickStatus.NOT_PICKED

private fun List<Product>.visible(input: ProductsInput): List<Product> =
    matching(input.query, input.filter ?: ListFilter(), input.arabic)

/** A pending submission already carries the picks, so leaving loses nothing. */
private fun needsLeaveConfirmation(
    products: List<Product>,
    submission: PendingSubmission?,
): Boolean = submission?.state != SubmissionState.PENDING && products.any { it.pick?.sent == false }

internal fun productsState(
    routeNumber: Int,
    route: Route?,
    products: List<Product>,
    pending: List<PendingSubmission>,
    input: ProductsInput,
): ProductsState {
    val submission = pending.firstOrNull { it.routeNumber == routeNumber }
    return ProductsState(
        routeNumber = routeNumber,
        routeName = route?.name.orEmpty(),
        routeNameArabic = route?.nameArabic,
        isLoading = products.isEmpty() && input.isRefreshing,
        products =
            products
                .visible(input)
                .map {
                    ProductItem(
                        number = it.number,
                        name = it.name,
                        nameArabic = it.nameArabic,
                        status = it.status,
                        truckStock = it.truckStock,
                        freshLoad = it.freshLoad,
                        totalStock = it.totalStock,
                    )
                }.toImmutableList(),
        pickedCount = products.count { it.status == PickStatus.PICKED },
        totalCount = products.size,
        query = input.query,
        filter = input.filter ?: ListFilter(),
        isFilterOpen = input.isFilterOpen,
        isRefreshing = products.isNotEmpty() && input.isRefreshing,
        error = input.error,
        dialog = input.dialog,
        submission = submission?.state,
        submissionError = submission?.errorCode?.let { AppError.Api(it) },
        isBusy = input.isBusy,
        needsLeaveConfirmation = needsLeaveConfirmation(products, submission),
    )
}

@HiltViewModel(assistedFactory = ProductsViewModel.Factory::class)
internal class ProductsViewModel
    @AssistedInject
    constructor(
        @Assisted private val routeNumber: Int,
        private val routes: RouteRepository,
        private val pickingRepository: PickingRepository,
        private val settingsRepository: SettingsRepository,
        private val visibleOrder: VisibleProductOrder,
    ) : MviViewModel<ProductsState, ProductsIntent, ProductsEffect>() {
        private val input = MutableStateFlow(ProductsInput())

        override val state: StateFlow<ProductsState> =
            combine(
                routes.route(routeNumber),
                pickingRepository.products(routeNumber),
                pickingRepository.pendingSubmissions,
                input,
            ) { route, products, pending, input -> productsState(routeNumber, route, products, pending, input) }
                .asState(ProductsState(routeNumber = routeNumber))

        init {
            refresh()
            viewModelScope.launch {
                val remembered = settingsRepository.settings.first().productFilter
                // A filter chosen while the settings were read wins.
                input.update { it.copy(filter = it.filter ?: remembered) }
            }
        }

        override fun onIntent(intent: ProductsIntent) {
            when (intent) {
                is ProductsIntent.ProductClicked -> open(intent.number)
                is ProductsIntent.SearchChanged -> input.update { it.copy(query = intent.text) }
                ProductsIntent.SearchSubmitted -> open(number = null)
                ProductsIntent.FilterClicked -> input.update { it.copy(isFilterOpen = true) }
                is ProductsIntent.FilterChanged -> changeFilter(intent.filter)
                ProductsIntent.DialogDismissed -> input.update { it.copy(dialog = null, isFilterOpen = false) }
                ProductsIntent.RefreshRequested -> refresh()
                ProductsIntent.FinishClicked -> finish()
                ProductsIntent.FinishConfirmed, ProductsIntent.TryAgainClicked -> submit(intent)
                ProductsIntent.DiscardRequested, ProductsIntent.DiscardClicked -> discard(intent)
                ProductsIntent.BackClicked, ProductsIntent.KeepAndLeaveClicked -> leave(intent)
                is ProductsIntent.LanguageChanged -> input.update { it.copy(arabic = intent.arabic) }
            }
        }

        private fun refresh() {
            if (input.value.isRefreshing) return
            // Set before launching, so that no frame shows "there are no products" first.
            input.update { it.copy(isRefreshing = true, error = null) }
            viewModelScope.launch {
                val outcome = pickingRepository.refreshProducts(routeNumber)
                input.update { it.copy(isRefreshing = false, error = (outcome as? Outcome.Failure)?.error) }
            }
        }

        private fun changeFilter(filter: ListFilter) {
            input.update { it.copy(filter = filter) }
            viewModelScope.launch { settingsRepository.setProductFilter(filter) }
        }

        /** Opens [number], or with null the only product the search left. */
        private fun open(number: Int?) {
            if (input.value.isBusy) return
            viewModelScope.launch {
                val visible = pickingRepository.products(routeNumber).first().visible(input.value)
                // A submit or discard may have started while the products were read.
                if (input.value.isBusy) return@launch
                val target = number ?: visible.singleOrNull()?.number ?: return@launch
                visibleOrder[routeNumber] = visible.map { it.number }
                sendEffect(ProductsEffect.OpenPick(target))
            }
        }

        private fun finish() {
            if (input.value.isBusy) return
            viewModelScope.launch {
                val products = pickingRepository.products(routeNumber).first()
                val open = products.count { it.status != PickStatus.PICKED }
                when {
                    products.all { it.status == PickStatus.NOT_PICKED } -> {
                        input.update { it.copy(dialog = ProductsDialog.NothingPicked) }
                    }

                    open > 0 -> {
                        input.update { it.copy(dialog = ProductsDialog.ConfirmFinish(open)) }
                    }

                    else -> {
                        submit(ProductsIntent.FinishConfirmed)
                    }
                }
            }
        }

        private fun submit(intent: ProductsIntent) {
            if (input.value.isBusy) return
            // Set before launching: a second tap arrives before the coroutine has run.
            input.update { it.copy(isBusy = true, dialog = null) }
            viewModelScope.launch {
                val outcome = pickingRepository.submit(routeNumber)
                if (outcome is Outcome.Failure) {
                    sendEffect(ProductsEffect.ShowMessage(outcome.error.toUiText()))
                } else if (intent != ProductsIntent.TryAgainClicked) {
                    val message = UiText.Resource(R.string.products_finished, listOf(routeNumber.toString()))
                    sendEffect(ProductsEffect.Close(message))
                    // Stays busy: the screen is on its way out.
                    return@launch
                }
                input.update { it.copy(isBusy = false) }
            }
        }

        /** The picks are deleted for good, so a request from the banner only asks. */
        private fun discard(intent: ProductsIntent) {
            if (input.value.isBusy) return
            if (intent == ProductsIntent.DiscardRequested) {
                input.update { it.copy(dialog = ProductsDialog.ConfirmDiscard) }
                return
            }
            input.update { it.copy(isBusy = true, dialog = null) }
            viewModelScope.launch {
                // The local picks are gone either way, only releasing the lock can fail.
                val error = (routes.discard(routeNumber) as? Outcome.Failure)?.error
                val message =
                    when (error) {
                        null -> null
                        AppError.Offline, AppError.Timeout -> UiText.Resource(R.string.products_discarded_offline)
                        else -> error.toUiText()
                    }
                sendEffect(ProductsEffect.Close(message))
            }
        }

        private fun leave(intent: ProductsIntent) {
            if (input.value.isBusy) return
            viewModelScope.launch {
                val products = pickingRepository.products(routeNumber).first()
                val submission =
                    pickingRepository.pendingSubmissions.first().firstOrNull { it.routeNumber == routeNumber }
                if (intent == ProductsIntent.BackClicked && needsLeaveConfirmation(products, submission)) {
                    input.update { it.copy(dialog = ProductsDialog.ConfirmLeave) }
                } else {
                    input.update { it.copy(dialog = null) }
                    sendEffect(ProductsEffect.Close())
                }
            }
        }

        @AssistedFactory
        interface Factory {
            fun create(routeNumber: Int): ProductsViewModel
        }
    }
