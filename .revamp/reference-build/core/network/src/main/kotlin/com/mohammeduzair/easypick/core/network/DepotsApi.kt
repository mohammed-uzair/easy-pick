package com.mohammeduzair.easypick.core.network

import com.mohammeduzair.easypick.core.model.Depot
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path

internal interface DepotsApi {
    @GET("v1/depots")
    suspend fun depots(): List<DepotDto>

    @PUT("v1/depots/{code}/selection")
    suspend fun select(
        @Path("code") code: String,
    )
}

@Serializable
internal data class DepotDto(
    val code: String,
    val name: String,
)

internal fun DepotDto.toModel() = Depot(code = code, name = name)
