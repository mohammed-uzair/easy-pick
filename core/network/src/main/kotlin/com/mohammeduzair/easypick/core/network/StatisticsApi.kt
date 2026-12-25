package com.mohammeduzair.easypick.core.network

import com.mohammeduzair.easypick.core.network.dto.PapersSavedDto
import kotlinx.datetime.LocalDate
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

internal interface StatisticsApi {
    @GET("depots/{depot}/statistics/papers-saved.json")
    suspend fun papersSaved(
        @Path("depot") depotCode: String,
        @Query("from") from: LocalDate,
        @Query("to") to: LocalDate,
    ): PapersSavedDto
}
