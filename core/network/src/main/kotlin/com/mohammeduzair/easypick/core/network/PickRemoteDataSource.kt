package com.mohammeduzair.easypick.core.network

import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.model.Route
import com.mohammeduzair.easypick.core.model.RouteStatus
import com.mohammeduzair.easypick.core.network.dto.PickDto
import com.mohammeduzair.easypick.core.network.dto.PickListDto
import com.mohammeduzair.easypick.core.network.dto.RouteStatusDto
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import javax.inject.Inject

interface PickRemoteDataSource {
    suspend fun lock(
        depotCode: String,
        date: LocalDate,
        routeNumber: Int,
    ): Outcome<Route>

    suspend fun unlock(
        depotCode: String,
        date: LocalDate,
        routeNumber: Int,
    ): Outcome<Unit>

    suspend fun products(
        depotCode: String,
        date: LocalDate,
        routeNumber: Int,
    ): Outcome<List<Product>>

    /**
     * Replaces all picks of the route with [picks], keyed by product number.
     * Returns the status the route has afterwards.
     */
    suspend fun submit(
        depotCode: String,
        date: LocalDate,
        routeNumber: Int,
        picks: Map<Int, Quantity>,
    ): Outcome<RouteStatus>
}

internal class RetrofitPickDataSource
    @Inject
    constructor(
        private val api: PicksApi,
        private val json: Json,
    ) : PickRemoteDataSource {
        override suspend fun lock(
            depotCode: String,
            date: LocalDate,
            routeNumber: Int,
        ): Outcome<Route> = safeApiCall(json) { api.lock(depotCode, routeNumber, date).toModel() }

        override suspend fun unlock(
            depotCode: String,
            date: LocalDate,
            routeNumber: Int,
        ): Outcome<Unit> = safeApiCall(json) { api.unlock(depotCode, routeNumber, date) }

        override suspend fun products(
            depotCode: String,
            date: LocalDate,
            routeNumber: Int,
        ): Outcome<List<Product>> =
            safeApiCall(json) { api.products(depotCode, routeNumber, date).products.map { it.toModel() } }

        override suspend fun submit(
            depotCode: String,
            date: LocalDate,
            routeNumber: Int,
            picks: Map<Int, Quantity>,
        ): Outcome<RouteStatus> {
            val body =
                PickListDto(
                    picks.map { (number, quantity) ->
                        PickDto(number, quantity.crates, quantity.pieces)
                    },
                )
            return safeApiCall(json) { api.submit(depotCode, routeNumber, date, body).status.toSubmittedStatus() }
        }
    }

/** A submit cannot leave a route in progress, so an unknown answer keeps it open for another visit. */
private fun RouteStatusDto.toSubmittedStatus(): RouteStatus =
    if (this == RouteStatusDto.UNKNOWN) RouteStatus.PARTIALLY_SERVED else toModel()
