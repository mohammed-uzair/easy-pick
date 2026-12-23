package com.mohammeduzair.easypick.core.testing

import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.RouteRepository
import com.mohammeduzair.easypick.core.model.Route
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * In-memory [RouteRepository]. Set an `on...` lambda to fail a call, or to suspend it until the test lets
 * it answer. A call changes no data: use [emit] for that.
 */
class FakeRouteRepository(
    initial: List<Route> = emptyList(),
) : RouteRepository {
    private val stored = MutableStateFlow(initial)

    override val routes: Flow<List<Route>> = stored

    var onRefreshRoutes: suspend () -> Outcome<Unit> = { Outcome.Success(Unit) }
    var onRefreshStatuses: suspend () -> Outcome<Unit> = { Outcome.Success(Unit) }
    var onClaim: suspend (number: Int) -> Outcome<Unit> = { Outcome.Success(Unit) }
    var onDiscard: suspend (number: Int) -> Outcome<Unit> = { Outcome.Success(Unit) }

    var refreshRoutesCount = 0
        private set
    var refreshStatusesCount = 0
        private set

    private val claimed = mutableListOf<Int>()
    val claimedNumbers: List<Int> get() = claimed

    private val discarded = mutableListOf<Int>()
    val discardedNumbers: List<Int> get() = discarded

    fun emit(routes: List<Route>) {
        stored.value = routes
    }

    override fun route(number: Int): Flow<Route?> = stored.map { routes -> routes.find { it.number == number } }

    override suspend fun refreshRoutes(): Outcome<Unit> {
        refreshRoutesCount++
        return onRefreshRoutes()
    }

    override suspend fun refreshStatuses(): Outcome<Unit> {
        refreshStatusesCount++
        return onRefreshStatuses()
    }

    override suspend fun claim(number: Int): Outcome<Unit> {
        claimed += number
        return onClaim(number)
    }

    override suspend fun discard(number: Int): Outcome<Unit> {
        discarded += number
        return onDiscard(number)
    }
}
