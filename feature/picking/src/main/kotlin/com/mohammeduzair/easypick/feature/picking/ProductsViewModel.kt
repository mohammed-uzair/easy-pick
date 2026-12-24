package com.mohammeduzair.easypick.feature.picking

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.mohammeduzair.easypick.core.analytics.AnalyticsEvent
import com.mohammeduzair.easypick.core.analytics.AnalyticsTracker
import com.mohammeduzair.easypick.core.designsystem.formattedId
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.PendingSubmission
import com.mohammeduzair.easypick.core.domain.PickingRepository
import com.mohammeduzair.easypick.core.domain.RouteRepository
import com.mohammeduzair.easypick.core.domain.SettingsRepository
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.domain.displayedName
import com.mohammeduzair.easypick.core.domain.matching
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.Route
import com.mohammeduzair.easypick.core.mvi.MviViewModel
import com.mohammeduzair.easypick.core.ui.FeedbackPlayer
import com.mohammeduzair.easypick.core.ui.UiText
import com.mohammeduzair.easypick.core.ui.toUiText
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

private const val KEY_QUERY = "query"
private const val KEY_OPENED = "opened"

/** Everything the user or a running call changed. The products themselves stay in the repository. */
internal data class ProductsInput(
    val query: String = "",
    /** Null until the remembered filter is read. */
    val filter: ListFilter? = null,
    /** Of the app, as the screen last reported it. */
    val locale: Locale = Locale.ENGLISH,
    val isFilterOpen: Boolean = false,
    val dialog: ProductsDialog? = null,
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
    val isBusy: Boolean = false,
    /** How many refreshes have stored their rows. */
    val loads: Int = 0,
) {
    val arabic: Boolean
        get() = locale.language == "ar"
}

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
        routeName = route?.let { displayedName(it.name, it.nameArabic, input.arabic) }.orEmpty(),
        isLoading = products.isEmpty() && input.isRefreshing,
        products =
            products
                .visible(input)
                .map {
                    ProductItem(
                        number = it.number,
                        name = displayedName(it.name, it.nameArabic, input.arabic),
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

/** The stored data a product list reads and changes. */
internal class ProductsRepositories
    @Inject
    constructor(
        val routes: RouteRepository,
        val picking: PickingRepository,
        val settings: SettingsRepository,
    )

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel(assistedFactory = ProductsViewModel.Factory::class)
internal class ProductsViewModel
    @AssistedInject
    constructor(
        @Assisted private val routeNumber: Int,
        repositories: ProductsRepositories,
        private val visibleOrder: VisibleProductOrder,
        private val feedback: FeedbackPlayer,
        private val tracker: AnalyticsTracker,
        private val savedState: SavedStateHandle,
    ) : MviViewModel<ProductsState, ProductsIntent, ProductsEffect>() {
        private val routes = repositories.routes
        private val pickingRepository = repositories.picking
        private val settingsRepository = repositories.settings

        /** The search text survives process death, like the text in the field. */
        private val input = MutableStateFlow(ProductsInput(query = savedState[KEY_QUERY] ?: ""))

        /**
         * The products, queried again after each refresh. A refresh returns before the running query has
         * the new rows, so the rows say how many refreshes they include.
         */
        private val products =
            input
                .map { it.loads }
                .distinctUntilChanged()
                .flatMapLatest { loads -> pickingRepository.products(routeNumber).map { loads to it } }

        override val state: StateFlow<ProductsState> =
            combine(
                routes.route(routeNumber),
                products,
                pickingRepository.pendingSubmissions,
                input,
            ) { route, (loads, products), pending, input ->
                // Until the rows of the last refresh are here, it still counts as running.
                val refreshing = input.isRefreshing || loads < input.loads
                productsState(routeNumber, route, products, pending, input.copy(isRefreshing = refreshing))
            }.asState(ProductsState(routeNumber = routeNumber))

        init {
            // A screen restored after process death is still the same visit.
            if (savedState.get<Boolean>(KEY_OPENED) != true) {
                savedState[KEY_OPENED] = true
                tracker.track(AnalyticsEvent.RouteOpened(routeNumber))
            }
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
                is ProductsIntent.SearchChanged -> search(intent.text)
                ProductsIntent.SearchSubmitted -> open(number = null)
                ProductsIntent.FilterClicked -> input.update { it.copy(isFilterOpen = true) }
                is ProductsIntent.FilterChanged -> changeFilter(intent.filter)
                ProductsIntent.DialogDismissed -> input.update { it.copy(dialog = null, isFilterOpen = false) }
                ProductsIntent.RefreshRequested -> refresh()
                ProductsIntent.FinishClicked -> finish()
                ProductsIntent.FinishConfirmed, ProductsIntent.TryAgainClicked -> submit(intent)
                ProductsIntent.DiscardRequested, ProductsIntent.DiscardClicked -> discard(intent)
                ProductsIntent.BackClicked, ProductsIntent.KeepAndLeaveClicked -> leave(intent)
                ProductsIntent.ScanClicked, is ProductsIntent.CodeScanned -> scan(intent)
                is ProductsIntent.LanguageChanged -> input.update { it.copy(locale = intent.locale) }
            }
        }

        private fun refresh() {
            if (input.value.isRefreshing) return
            // Set before launching, so that no frame shows "there are no products" first.
            input.update { it.copy(isRefreshing = true, error = null) }
            viewModelScope.launch {
                when (val outcome = pickingRepository.refreshProducts(routeNumber)) {
                    is Outcome.Success -> input.update { it.copy(isRefreshing = false, loads = it.loads + 1) }
                    is Outcome.Failure -> input.update { it.copy(isRefreshing = false, error = outcome.error) }
                }
            }
        }

        private fun search(query: String) {
            savedState[KEY_QUERY] = query
            input.update { it.copy(query = query) }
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

        /** Opens the scanner, or the product with the barcode it read, whatever the list shows. */
        private fun scan(intent: ProductsIntent) {
            if (input.value.isBusy) return
            if (intent !is ProductsIntent.CodeScanned) {
                sendEffect(ProductsEffect.OpenScanner)
                return
            }
            val code = intent.text.trim()
            if (code.isEmpty()) return
            viewModelScope.launch {
                val product = pickingRepository.products(routeNumber).first().firstOrNull { it.barcode == code }
                // A submit or discard may have started while the products were read.
                if (input.value.isBusy) return@launch
                if (product != null) {
                    open(product.number)
                } else {
                    val message = UiText.Resource(R.string.products_unknown_barcode, listOf(code))
                    sendEffect(ProductsEffect.ShowMessage(message))
                    feedback.negative()
                }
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
                    val number = formattedId(routeNumber, input.value.locale)
                    val message = UiText.Resource(R.string.products_finished, listOf(number))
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
