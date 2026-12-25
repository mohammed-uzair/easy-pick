package com.mohammeduzair.easypick.core.data

import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.StatisticsRepository
import com.mohammeduzair.easypick.core.domain.map
import com.mohammeduzair.easypick.core.model.DailyPapersSaved
import com.mohammeduzair.easypick.core.model.PapersSaved
import com.mohammeduzair.easypick.core.model.StatisticsRange
import com.mohammeduzair.easypick.core.network.StatisticsRemoteDataSource
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn
import javax.inject.Inject
import kotlin.time.Clock

/** The server answers at most this many days at once. */
private const val REQUESTED_DAYS = 366L

internal class DefaultStatisticsRepository
    @Inject
    constructor(
        private val remote: StatisticsRemoteDataSource,
        private val settings: CachedSettings,
        private val clock: Clock,
        private val zone: TimeZone,
    ) : StatisticsRepository {
        override suspend fun papersSaved(range: StatisticsRange): Outcome<PapersSaved> {
            val depotCode = settings.current().depotCode
            val today = clock.todayIn(zone)
            val (from, to) =
                when (range) {
                    is StatisticsRange.LastDays -> today.minus(REQUESTED_DAYS - 1, DateTimeUnit.DAY) to today
                    is StatisticsRange.Between -> range.from to range.to
                }
            return remote.papersSaved(depotCode, from, to).map { server ->
                server.days.sortedBy { it.date }.within(range)
            }
        }
    }

/** The last days end on the newest date that has data, not on today. */
private fun List<DailyPapersSaved>.within(range: StatisticsRange): PapersSaved {
    val days =
        when (range) {
            is StatisticsRange.LastDays -> {
                val newest = lastOrNull()?.date
                if (newest == null) emptyList() else filter { it.date > newest.minus(range.days, DateTimeUnit.DAY) }
            }

            is StatisticsRange.Between -> {
                filter { it.date in range.from..range.to }
            }
        }
    return PapersSaved(total = days.sumOf { it.sheets }, days = days)
}
