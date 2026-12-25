package com.mohammeduzair.easypick.core.network

import com.mohammeduzair.easypick.core.network.dto.PickListDto
import com.mohammeduzair.easypick.core.network.dto.ProductListDto
import com.mohammeduzair.easypick.core.network.dto.RouteDto
import com.mohammeduzair.easypick.core.network.dto.SubmitResultDto
import kotlinx.datetime.LocalDate
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

internal interface PicksApi {
    @PUT("depots/{depot}/routes/{route}/lock.put.json")
    suspend fun lock(
        @Path("depot") depotCode: String,
        @Path("route") routeNumber: Int,
        @Query("date") date: LocalDate,
    ): RouteDto

    @DELETE("depots/{depot}/routes/{route}/lock.delete.json")
    suspend fun unlock(
        @Path("depot") depotCode: String,
        @Path("route") routeNumber: Int,
        @Query("date") date: LocalDate,
    )

    @GET("depots/{depot}/routes/{route}/products.json")
    suspend fun products(
        @Path("depot") depotCode: String,
        @Path("route") routeNumber: Int,
        @Query("date") date: LocalDate,
    ): ProductListDto

    @PUT("depots/{depot}/routes/{route}/picks.put.json")
    suspend fun submit(
        @Path("depot") depotCode: String,
        @Path("route") routeNumber: Int,
        @Query("date") date: LocalDate,
        @Body picks: PickListDto,
    ): SubmitResultDto
}
