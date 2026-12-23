package com.mohammeduzair.easypick.feature.routes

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
import com.mohammeduzair.easypick.core.domain.matching
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.Route
import com.mohammeduzair.easypick.core.model.RouteStatus
import com.mohammeduzair.easypick.core.mvi.MviViewModel
import com.mohammeduzair.easypick.core.ui.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val POLL_INTERVAL = 15.seconds
private val LONGEST_POLL_INTERVAL = 2.minutes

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
                    RouteItem(it.number, it.name, it.nameArabic, it.status, it.lock, submissions[it.number])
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

@HiltViewModel
internal class RoutesViewModel
    @Inject
    constructor(
        private val routeRepository: RouteRepository,
        private val pickingRepository: PickingRepository,
        private val settingsRepository: SettingsRepository,
    ) : MviViewModel<RoutesState, RoutesIntent, RoutesEffect>() {
        private val input = MutableStateFlow(RoutesInput())

        /** Part of [state], so there is one loop and it runs only while the screen is looked at. */
        private val polling =
            flow {
                var wait = POLL_INTERVAL
                emit(Unit) // combine must not wait for the first refresh
                while (true) {
                    delay(wait)
                    wait =
                        when (routeRepository.refreshStatuses()) {
                            is Outcome.Success -> POLL_INTERVAL
                            is Outcome.Failure -> minOf(wait * 2, LONGEST_POLL_INTERVAL)
                        }
                    emit(Unit)
                }
            }

        override val state: StateFlow<RoutesState> =
            combine(
                routeRepository.routes,
                pickingRepository.pendingSubmissions,
                input,
                polling,
            ) { routes, pending, input, _ -> routesState(routes, pending, input) }
                .asState(RoutesState())

        init {
            refresh()
            viewModelScope.launch {
                val remembered = settingsRepository.settings.first().routeFilter
                // A filter chosen while the settings were read wins.
                input.update { it.copy(filter = it.filter ?: remembered) }
            }
        }

        override fun onIntent(intent: RoutesIntent) {
            when (intent) {
                is RoutesIntent.RouteClicked -> open(intent.number)
                is RoutesIntent.ClaimConfirmed -> claim(intent.number)
                RoutesIntent.DialogDismissed -> input.update { it.copy(dialog = null, isFilterOpen = false) }
                is RoutesIntent.SearchChanged -> input.update { it.copy(query = intent.text) }
                RoutesIntent.FilterClicked -> input.update { it.copy(isFilterOpen = true) }
                is RoutesIntent.FilterChanged -> changeFilter(intent.filter)
                RoutesIntent.RefreshRequested, RoutesIntent.RetryClicked -> refresh()
                is RoutesIntent.LanguageChanged -> input.update { it.copy(arabic = intent.arabic) }
            }
        }

        private fun refresh() {
            if (input.value.isRefreshing) return
            // Set before launching, so that no frame shows "there are no routes" first.
            input.update { it.copy(isRefreshing = true, error = null) }
            viewModelScope.launch {
                val outcome = routeRepository.refreshRoutes()
                input.update { it.copy(isRefreshing = false, error = (outcome as? Outcome.Failure)?.error) }
            }
        }

        private fun changeFilter(filter: ListFilter) {
            input.update { it.copy(filter = filter) }
            viewModelScope.launch { settingsRepository.setRouteFilter(filter) }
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
