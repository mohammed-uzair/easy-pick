package com.mohammeduzair.easypick.feature.routes

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.PendingSubmission
import com.mohammeduzair.easypick.core.domain.PickingRepository
import com.mohammeduzair.easypick.core.domain.RouteAccess
import com.mohammeduzair.easypick.core.domain.RouteRepository
import com.mohammeduzair.easypick.core.domain.SettingsRepository
import com.mohammeduzair.easypick.core.domain.access
import com.mohammeduzair.easypick.core.domain.displayedName
import com.mohammeduzair.easypick.core.domain.matching
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.Route
import com.mohammeduzair.easypick.core.model.RouteStatus
import com.mohammeduzair.easypick.core.mvi.MviViewModel
import com.mohammeduzair.easypick.core.ui.UiText
import com.mohammeduzair.easypick.core.ui.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val POLL_INTERVAL = 15.seconds
private val LONGEST_POLL_INTERVAL = 2.minutes
private const val KEY_QUERY = "query"

/** Everything the user or a running call changed. The routes themselves stay in the repository. */
internal data class RoutesInput(
    val query: String = "",
    /** Null until the remembered filter is read. */
    val filter: ListFilter? = null,
    val arabic: Boolean = false,
    val isFilterOpen: Boolean = false,
    val dialog: RoutesDialog? = null,
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
    val claimingRoute: Int? = null,
    /** How many refreshes have stored their rows. */
    val loads: Int = 0,
)

internal fun routesState(
    routes: List<Route>,
    pending: List<PendingSubmission>,
    input: RoutesInput,
): RoutesState {
    val filter = input.filter ?: ListFilter()
    val submissions = pending.associate { it.routeNumber to it.state }
    return RoutesState(
        isLoading = routes.isEmpty() && input.isRefreshing,
        routes =
            routes
                .matching(input.query, filter, input.arabic)
                .map {
                    val name = displayedName(it.name, it.nameArabic, input.arabic)
                    RouteItem(it.number, name, it.status, it.lock, submissions[it.number])
                }.toImmutableList(),
        // The counts are about the whole day, whatever the list shows.
        servedCount = routes.count { it.status == RouteStatus.SERVED },
        servingCount = routes.count { it.status == RouteStatus.SERVING },
        totalCount = routes.size,
        query = input.query,
        filter = filter,
        isFilterOpen = input.isFilterOpen,
        isRefreshing = routes.isNotEmpty() && input.isRefreshing,
        error = input.error,
        dialog = input.dialog,
        claimingRoute = input.claimingRoute,
    )
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class RoutesViewModel
    @Inject
    constructor(
        private val routeRepository: RouteRepository,
        private val pickingRepository: PickingRepository,
        private val settingsRepository: SettingsRepository,
        private val savedState: SavedStateHandle,
    ) : MviViewModel<RoutesState, RoutesIntent, RoutesEffect>() {
        /** The search text survives process death, like the text in the field. */
        private val input = MutableStateFlow(RoutesInput(query = savedState[KEY_QUERY] ?: ""))

        private var refreshJob: Job? = null

        /**
         * The routes, queried again after each refresh. A refresh returns before the running query has
         * the new rows, so the rows say how many refreshes they include.
         */
        private val routes =
            input
                .map { it.loads }
                .distinctUntilChanged()
                .flatMapLatest { loads -> routeRepository.routes.map { loads to it } }

        /** Part of [state], so there is one loop and it runs only while the screen is looked at. */
        private val polling =
            flow {
                var wait = POLL_INTERVAL
                emit(Unit) // combine must not wait for the first refresh
                while (true) {
                    delay(wait)
                    wait =
                        when (routeRepository.refreshStatuses()) {
                            is Outcome.Success -> {
                                recover()
                                POLL_INTERVAL
                            }

                            is Outcome.Failure -> {
                                minOf(wait * 2, LONGEST_POLL_INTERVAL)
                            }
                        }
                    emit(Unit)
                }
            }

        override val state: StateFlow<RoutesState> =
            combine(
                routes,
                pickingRepository.pendingSubmissions,
                input,
                polling,
            ) { (loads, routes), pending, input, _ ->
                // Until the rows of the last refresh are here, it still counts as running.
                val refreshing = input.isRefreshing || loads < input.loads
                routesState(routes, pending, input.copy(isRefreshing = refreshing))
            }.asState(RoutesState())

        init {
            refresh()
            viewModelScope.launch {
                val remembered = settingsRepository.settings.first().routeFilter
                // A filter chosen while the settings were read wins.
                input.update { it.copy(filter = it.filter ?: remembered) }
            }
            viewModelScope.launch {
                settingsRepository.settings
                    .map { it.depotCode to it.salesDate }
                    .distinctUntilChanged()
                    // The first one is the work day that is being loaded already.
                    .drop(1)
                    .collect { _ ->
                        // A running refresh asks for the work day before the change, so it is dropped.
                        refreshJob?.cancel()
                        input.update { it.copy(isRefreshing = false) }
                        refresh()
                    }
            }
        }

        override fun onIntent(intent: RoutesIntent) {
            when (intent) {
                is RoutesIntent.RouteClicked -> {
                    open(intent.number)
                }

                is RoutesIntent.ClaimConfirmed -> {
                    claim(intent.number)
                }

                is RoutesIntent.LinkOpened -> {
                    openNamed(intent.number, loadIfMissing = true)
                }

                RoutesIntent.DialogDismissed -> {
                    input.update { it.copy(dialog = null, isFilterOpen = false) }
                }

                is RoutesIntent.SearchChanged -> {
                    search(intent.text)
                }

                RoutesIntent.FilterClicked -> {
                    input.update { it.copy(isFilterOpen = true) }
                }

                is RoutesIntent.FilterChanged -> {
                    input.update { it.copy(filter = intent.filter) }
                    viewModelScope.launch { settingsRepository.setRouteFilter(intent.filter) }
                }

                RoutesIntent.RefreshRequested, RoutesIntent.RetryClicked -> {
                    refresh()
                }

                is RoutesIntent.LanguageChanged -> {
                    input.update { it.copy(arabic = intent.arabic) }
                }

                RoutesIntent.ScanClicked -> {
                    sendEffect(RoutesEffect.OpenScanner)
                }

                is RoutesIntent.CodeScanned -> {
                    scanned(intent.text.trim())
                }

                is RoutesIntent.Spoken -> {
                    spoken(intent.text)
                }
            }
        }

        private fun refresh() {
            if (input.value.isRefreshing) return
            // Set before launching, so that no frame shows "there are no routes" first.
            input.update { it.copy(isRefreshing = true, error = null) }
            refreshJob =
                viewModelScope.launch {
                    when (val outcome = routeRepository.refreshRoutes()) {
                        is Outcome.Success -> input.update { it.copy(isRefreshing = false, loads = it.loads + 1) }
                        is Outcome.Failure -> input.update { it.copy(isRefreshing = false, error = outcome.error) }
                    }
                }
        }

        /** The server answers again: loads what the failed refresh missed, without a spinner. */
        private suspend fun recover() {
            if (input.value.error == null || input.value.isRefreshing) return
            if (routeRepository.refreshRoutes() is Outcome.Success) {
                input.update { it.copy(error = null, loads = it.loads + 1) }
            }
        }

        private fun search(query: String) {
            savedState[KEY_QUERY] = query
            input.update { it.copy(query = query) }
        }

        /** One route for the code opens it, whatever the filter hides. Otherwise the code is searched for. */
        private fun scanned(code: String) {
            if (code.isEmpty()) return
            viewModelScope.launch {
                val matches = routeRepository.routes.first().matching(code, ListFilter(), input.value.arabic)
                val match = matches.singleOrNull()
                if (match != null) open(match.number) else search(code)
            }
        }

        private fun spoken(text: String) {
            when (val command = parseVoiceCommand(text)) {
                is VoiceCommand.Search -> {
                    search(command.text)
                }

                VoiceCommand.ServeWithoutNumber -> {
                    sendEffect(RoutesEffect.ShowMessage(UiText.Resource(R.string.routes_voice_number_hint)))
                }

                is VoiceCommand.Serve -> {
                    openNamed(command.number)
                }
            }
        }

        /** A spoken or linked number. A link can arrive before the first refresh has stored its route. */
        private fun openNamed(
            number: Int,
            loadIfMissing: Boolean = false,
        ) {
            viewModelScope.launch {
                var route = routeRepository.route(number).first()
                if (route == null && loadIfMissing) {
                    when (val outcome = routeRepository.refreshRoutes()) {
                        is Outcome.Success -> {
                            input.update { it.copy(loads = it.loads + 1) }
                            route = routeRepository.route(number).first()
                        }

                        is Outcome.Failure -> {
                            sendEffect(RoutesEffect.ShowMessage(outcome.error.toUiText()))
                            return@launch
                        }
                    }
                }
                if (route != null) open(number) else sendEffect(RoutesEffect.ShowUnknownRoute(number))
            }
        }

        private fun open(number: Int) {
            if (input.value.claimingRoute != null) return
            viewModelScope.launch {
                val route = routeRepository.route(number).first() ?: return@launch
                val dialog =
                    when (route.access()) {
                        RouteAccess.ALLOWED -> RoutesDialog.ConfirmClaim(number)
                        RouteAccess.ALREADY_SERVED -> RoutesDialog.AlreadyServed(number)
                        RouteAccess.HELD_BY_OTHER -> RoutesDialog.LockedByOther(number)
                    }
                input.update { it.copy(dialog = dialog) }
            }
        }

        private fun claim(number: Int) {
            if (input.value.claimingRoute != null) return
            // Set before launching: a second tap arrives before the coroutine has run.
            input.update { it.copy(claimingRoute = number, dialog = null) }
            viewModelScope.launch {
                when (val outcome = routeRepository.claim(number)) {
                    is Outcome.Success -> openProducts(number)
                    is Outcome.Failure -> refused(number, outcome.error)
                }
                input.update { it.copy(claimingRoute = null) }
            }
        }

        private suspend fun openProducts(number: Int) {
            val outcome = pickingRepository.refreshProducts(number)
            // Stored products are enough to pick without a connection.
            if (outcome is Outcome.Failure && pickingRepository.products(number).first().isEmpty()) {
                sendEffect(RoutesEffect.ShowMessage(outcome.error.toUiText()))
            } else {
                sendEffect(RoutesEffect.OpenProducts(number))
            }
        }

        private fun refused(
            number: Int,
            error: AppError,
        ) {
            when ((error as? AppError.Api)?.code) {
                ApiErrorCode.ROUTE_LOCKED -> {
                    input.update { it.copy(dialog = RoutesDialog.LockedByOther(number)) }
                }

                ApiErrorCode.ROUTE_ALREADY_SERVED -> {
                    input.update { it.copy(dialog = RoutesDialog.AlreadyServed(number)) }
                }

                else -> {
                    sendEffect(RoutesEffect.ShowMessage(error.toUiText()))
                }
            }
        }
    }
