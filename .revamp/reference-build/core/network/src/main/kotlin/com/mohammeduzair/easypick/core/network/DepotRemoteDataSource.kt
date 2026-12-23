package com.mohammeduzair.easypick.core.network

import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.map
import com.mohammeduzair.easypick.core.model.Depot
import kotlinx.serialization.json.Json
import javax.inject.Inject

/** The public face of this module: domain models in, domain models out. */
interface DepotRemoteDataSource {
    suspend fun depots(): Outcome<List<Depot>>

    suspend fun select(code: String): Outcome<Unit>
}

internal class RetrofitDepotDataSource
    @Inject
    constructor(
        private val api: DepotsApi,
        private val json: Json,
    ) : DepotRemoteDataSource {
        override suspend fun depots(): Outcome<List<Depot>> =
            safeApiCall(json) { api.depots() }.map { items -> items.map(DepotDto::toModel) }

        override suspend fun select(code: String): Outcome<Unit> = safeApiCall(json) { api.select(code) }
    }
