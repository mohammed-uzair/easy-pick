package com.mohammeduzair.easypick.feature.home

import androidx.lifecycle.viewModelScope
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.PendingSubmission
import com.mohammeduzair.easypick.core.domain.PickingRepository
import com.mohammeduzair.easypick.core.domain.RouteRepository
import com.mohammeduzair.easypick.core.domain.SettingsRepository
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.model.Route
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import com.mohammeduzair.easypick.core.mvi.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.todayIn
import java.time.LocalDate
import javax.inject.Inject
import kotlin.time.Clock

/** What a running call changed. Everything shown stays in the repositories. */
internal data class HomeInput(
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
    /** How many refreshes have stored their rows. */
    val loads: Int = 0,
)

internal fun homeState(
    routes: List<Route>,
    pending: List<PendingSubmission>,
    settings: AppSettings,
    today: LocalDate,
    input: HomeInput,
): HomeState {
    val submitted = pending.map { it.routeNumber }.toSet()
    return HomeState(
        isLoading = routes.isEmpty() && input.isRefreshing,
        depotCode = settings.depotCode,
        date = settings.salesDate ?: today,
        servedCount = routes.count { it.status == RouteStatus.SERVED },
        totalCount = routes.size,
        continueRoute =
            routes
                .filter { it.lock == RouteLock.HELD_BY_ME && it.status != RouteStatus.SERVED }
                .filterNot { it.number in submitted }
                .minOfOrNull { it.number },
        waitingCount = pending.count { it.state == SubmissionState.PENDING },
        failedCount = pending.count { it.state == SubmissionState.FAILED },
        error = input.error,
    )
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class HomeViewModel
    @Inject
    constructor(
        private val routeRepository: RouteRepository,
        pickingRepository: PickingRepository,
        settingsRepository: SettingsRepository,
        clock: Clock,
        zone: TimeZone,
    ) : MviViewModel<HomeState, HomeIntent, HomeEffect>() {
        private val input = MutableStateFlow(HomeInput())

        // Queried again after each refresh, which returns before the running query has the new rows.
        private val routes =
            input
                .map { it.loads }
                .distinctUntilChanged()
                .flatMapLatest { loads -> routeRepository.routes.map { loads to it } }

        override val state: StateFlow<HomeState> =
            combine(
                routes,
                pickingRepository.pendingSubmissions,
                settingsRepository.settings,
                input,
            ) { (loads, routes), pending, settings, input ->
                // Until the rows of the last refresh are here, it still counts as running.
                val refreshing = input.isRefreshing || loads < input.loads
                val today = clock.todayIn(zone).toJavaLocalDate()
                homeState(routes, pending, settings, today, input.copy(isRefreshing = refreshing))
            }.asState(HomeState())

        override fun onIntent(intent: HomeIntent) {
            when (intent) {
                HomeIntent.ScreenResumed, HomeIntent.RetryClicked -> refresh()
                is HomeIntent.ContinueClicked -> sendEffect(HomeEffect.OpenProducts(intent.number))
                is HomeIntent.ShortcutClicked -> sendEffect(HomeEffect.Open(intent.shortcut))
            }
        }

        private fun refresh() {
            if (input.value.isRefreshing) return
            // Set before launching: a second request arrives before the coroutine has run.
            input.update { it.copy(isRefreshing = true, error = null) }
            viewModelScope.launch {
                when (val outcome = routeRepository.refreshRoutes()) {
                    is Outcome.Success -> input.update { it.copy(isRefreshing = false, loads = it.loads + 1) }
                    is Outcome.Failure -> input.update { it.copy(isRefreshing = false, error = outcome.error) }
                }
            }
        }
    }
