package com.mohammeduzair.easypick.core.domain

import com.mohammeduzair.easypick.core.model.PapersSaved
import com.mohammeduzair.easypick.core.model.StatisticsRange

fun interface StatisticsRepository {
    suspend fun papersSaved(range: StatisticsRange): Outcome<PapersSaved>
}
