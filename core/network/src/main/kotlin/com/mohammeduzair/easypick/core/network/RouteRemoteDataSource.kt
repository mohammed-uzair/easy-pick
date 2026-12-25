package com.mohammeduzair.easypick.core.network

import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.Route
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import javax.inject.Inject

/** What changes about a route during the day. */
data class RouteState(
    val number: Int,
    val status: RouteStatus,
    val lock: RouteLock,
)

interface RouteRemoteDataSource {
    /** A null [group] asks for all routes. A server may ignore it. */
    suspend fun routes(
        depotCode: String,
        date: LocalDate,
        group: ProductGroup?,
    ): Outcome<List<Route>>

    suspend fun statuses(
        depotCode: String,
        date: LocalDate,
    ): Outcome<List<RouteState>>

    suspend fun route(
        depotCode: String,
        date: LocalDate,
        routeNumber: Int,
    ): Outcome<Route>
}

internal class RetrofitRouteDataSource
    @Inject
    constructor(
        private val api: RoutesApi,
        private val json: Json,
    ) : RouteRemoteDataSource {
        override suspend fun routes(
            depotCode: String,
            date: LocalDate,
            group: ProductGroup?,
        ): Outcome<List<Route>> =
            safeApiCall(json) { api.routes(depotCode, date, group?.name).routes.map { it.toModel() } }

        override suspend fun statuses(
            depotCode: String,
            date: LocalDate,
        ): Outcome<List<RouteState>> = safeApiCall(json) { api.statuses(depotCode, date).statuses.map { it.toModel() } }

        override suspend fun route(
            depotCode: String,
            date: LocalDate,
            routeNumber: Int,
        ): Outcome<Route> = safeApiCall(json) { api.route(depotCode, routeNumber, date).toModel() }
    }
