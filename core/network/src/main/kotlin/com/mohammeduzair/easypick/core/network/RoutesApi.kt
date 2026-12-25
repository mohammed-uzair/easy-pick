package com.mohammeduzair.easypick.core.network

import com.mohammeduzair.easypick.core.network.dto.HealthDto
import com.mohammeduzair.easypick.core.network.dto.RouteDto
import com.mohammeduzair.easypick.core.network.dto.RouteListDto
import com.mohammeduzair.easypick.core.network.dto.RouteStatusListDto
import kotlinx.datetime.LocalDate
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

internal interface RoutesApi {
    @GET("health.json")
    suspend fun health(): HealthDto

    @GET("depots/{depot}/routes.json")
    suspend fun routes(
        @Path("depot") depotCode: String,
        @Query("date") date: LocalDate,
        @Query("group") group: String?,
    ): RouteListDto

    @GET("depots/{depot}/route-statuses.json")
    suspend fun statuses(
        @Path("depot") depotCode: String,
        @Query("date") date: LocalDate,
    ): RouteStatusListDto

    @GET("depots/{depot}/routes/{route}.json")
    suspend fun route(
        @Path("depot") depotCode: String,
        @Path("route") routeNumber: Int,
        @Query("date") date: LocalDate,
    ): RouteDto
}
