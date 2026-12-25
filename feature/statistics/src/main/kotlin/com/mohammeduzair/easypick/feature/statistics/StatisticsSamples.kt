package com.mohammeduzair.easypick.feature.statistics

import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.model.DailyPapersSaved
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/** One state per thing the screen can look like. Previews and screenshot tests both use them. */
internal object StatisticsSamples {
    private val today = LocalDate(2026, 12, 23)

    val days =
        listOf<Long>(
            2670,
            3743,
            2725,
            1780,
            3911,
            2010,
            930,
            1614,
            1830,
            2440,
            3120,
            2890,
            1500,
            760,
            2210,
            2980,
            3340,
            2650,
            1990,
            870,
            640,
            2300,
            2760,
            3580,
            3010,
            2150,
            1020,
            980,
            2480,
            3200,
        ).mapIndexed { index, sheets -> DailyPapersSaved(today.minus(29L - index, DateTimeUnit.DAY), sheets) }
            .toImmutableList()

    val loading = StatisticsState(today = today)
    val content = StatisticsState(today = today, total = days.sumOf { it.sheets }, days = days, isLoading = false)
    val refreshing = content.copy(isLoading = true)
    val staleContent = content.copy(error = AppError.Offline)
    val singleDay =
        content.copy(total = 1240, days = persistentListOf(DailyPapersSaved(today, 1240)))
    val empty = StatisticsState(today = today, days = persistentListOf(), isLoading = false)
    val failed = StatisticsState(today = today, isLoading = false, error = AppError.ServerFailure)
}
