package com.mohammeduzair.easypick.feature.depots

import androidx.lifecycle.viewModelScope
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.DepotRepository
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.matching
import com.mohammeduzair.easypick.core.model.Depot
import com.mohammeduzair.easypick.core.mvi.MviViewModel
import com.mohammeduzair.easypick.core.navigation.DepotKey
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Everything the user or a running call changed. The depots themselves stay in the repository. */
internal data class DepotsInput(
    val query: String = "",
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
    val selectingCode: String? = null,
)

internal fun depotsState(
    depots: List<Depot>,
    input: DepotsInput,
) = DepotsState(
    depots = depots.matching(input.query).toImmutableList(),
    totalCount = depots.size,
    query = input.query,
    isLoading = depots.isEmpty() && input.isRefreshing,
    isRefreshing = depots.isNotEmpty() && input.isRefreshing,
    error = input.error,
    selectingCode = input.selectingCode,
)

@HiltViewModel
internal class DepotsViewModel
    @Inject
    constructor(
        private val repository: DepotRepository,
    ) : MviViewModel<DepotsState, DepotsIntent, DepotsEffect>() {
        private val input = MutableStateFlow(DepotsInput())

        override val state: StateFlow<DepotsState> =
            combine(repository.depots, input, ::depotsState).asState(DepotsState())

        init {
            refresh()
        }

        override fun onIntent(intent: DepotsIntent) {
            when (intent) {
                is DepotsIntent.SearchChanged -> input.update { it.copy(query = intent.text) }
                is DepotsIntent.DepotClicked -> select(intent.code)
                DepotsIntent.RefreshRequested, DepotsIntent.RetryClicked -> refresh()
            }
        }

        private fun refresh() {
            if (input.value.isRefreshing) return
            // Set before launching, so that no frame shows "there are no depots" first.
            input.update { it.copy(isRefreshing = true, error = null) }
            viewModelScope.launch {
                val outcome = repository.refresh()
                input.update { it.copy(isRefreshing = false, error = (outcome as? Outcome.Failure)?.error) }
            }
        }

        private fun select(code: String) {
            if (input.value.selectingCode != null) return
            // Set before launching: a second tap arrives before the coroutine has run.
            input.update { it.copy(selectingCode = code) }
            viewModelScope.launch {
                when (val outcome = repository.select(code)) {
                    is Outcome.Success -> sendEffect(DepotsEffect.OpenDetail(code))
                    is Outcome.Failure -> sendEffect(DepotsEffect.ShowMessage(outcome.error))
                }
                input.update { it.copy(selectingCode = null) }
            }
        }
    }

@HiltViewModel(assistedFactory = DepotDetailViewModel.Factory::class)
internal class DepotDetailViewModel
    @AssistedInject
    constructor(
        @Assisted private val key: DepotKey,
        repository: DepotRepository,
    ) : MviViewModel<DepotDetailState, DepotDetailIntent, DepotDetailEffect>() {
        override val state: StateFlow<DepotDetailState> =
            repository.depots
                .map { depots ->
                    DepotDetailState(key.code, depots.firstOrNull { it.code == key.code }?.name.orEmpty())
                }.asState(DepotDetailState(code = key.code))

        override fun onIntent(intent: DepotDetailIntent) {
            when (intent) {
                DepotDetailIntent.ActionsClicked -> sendEffect(DepotDetailEffect.OpenActions(key.code))
            }
        }

        @AssistedFactory
        interface Factory {
            fun create(key: DepotKey): DepotDetailViewModel
        }
    }
