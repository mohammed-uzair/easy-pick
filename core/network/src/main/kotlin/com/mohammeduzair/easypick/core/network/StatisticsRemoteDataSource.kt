package com.mohammeduzair.easypick.core.network

import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.model.DailyPapersSaved
import com.mohammeduzair.easypick.core.model.PapersSaved
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import javax.inject.Inject

fun interface StatisticsRemoteDataSource {
    /** Both ends are included. A server may ignore them and answer all its days. */
    suspend fun papersSaved(
        depotCode: String,
        from: LocalDate,
        to: LocalDate,
    ): Outcome<PapersSaved>
}

internal class RetrofitStatisticsDataSource
    @Inject
    constructor(
        private val api: StatisticsApi,
        private val json: Json,
    ) : StatisticsRemoteDataSource {
        override suspend fun papersSaved(
            depotCode: String,
            from: LocalDate,
            to: LocalDate,
        ): Outcome<PapersSaved> =
            safeApiCall(json) {
                val answer = api.papersSaved(depotCode, from, to)
                PapersSaved(
                    total = answer.total,
                    days = answer.days.map { DailyPapersSaved(LocalDate.parse(it.date), it.sheets) },
                )
            }
    }
