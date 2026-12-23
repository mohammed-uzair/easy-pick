package com.mohammeduzair.easypick.core.testing

import com.mohammeduzair.easypick.core.domain.DepotRepository
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.model.Depot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * In-memory [DepotRepository]. Set [onRefresh] or [onSelect] to fail a call, or to suspend it until the
 * test lets it answer.
 */
class FakeDepotRepository(
    initial: List<Depot> = emptyList(),
) : DepotRepository {
    private val stored = MutableStateFlow(initial)

    override val depots: Flow<List<Depot>> = stored

    var onRefresh: suspend () -> Outcome<Unit> = { Outcome.Success(Unit) }
    var onSelect: suspend (String) -> Outcome<Unit> = { Outcome.Success(Unit) }

    var refreshCount = 0
        private set

    private val selected = mutableListOf<String>()
    val selectedCodes: List<String> get() = selected

    fun emit(depots: List<Depot>) {
        stored.value = depots
    }

    override suspend fun refresh(): Outcome<Unit> {
        refreshCount++
        return onRefresh()
    }

    override suspend fun select(code: String): Outcome<Unit> {
        selected += code
        return onSelect(code)
    }
}
