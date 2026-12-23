package com.mohammeduzair.easypick.core.domain

import com.mohammeduzair.easypick.core.model.Route
import kotlinx.coroutines.flow.Flow

interface RouteRepository {
    val routes: Flow<List<Route>>

    fun route(number: Int): Flow<Route?>

    suspend fun refreshRoutes(): Outcome<Unit>

    suspend fun refreshStatuses(): Outcome<Unit>

    suspend fun claim(number: Int): Outcome<Unit>

    suspend fun discard(number: Int): Outcome<Unit>
}
