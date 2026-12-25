package com.mohammeduzair.easypick.feature.statistics

import androidx.compose.runtime.Immutable
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.model.DailyPapersSaved
import com.mohammeduzair.easypick.core.model.StatisticsRange
import kotlinx.collections.immutable.ImmutableList
import kotlinx.datetime.LocalDate

/** The ranges offered as chips, besides the custom one. */
internal val QUICK_RANGE_DAYS = listOf(7, 30, 90)

private const val DEFAULT_DAYS = 30

@Immutable
internal data class StatisticsState(
    /** The last day that can be picked. */
    val today: LocalDate,
    val range: StatisticsRange = StatisticsRange.LastDays(DEFAULT_DAYS),
    val total: Long = 0,
    /** Null until data has arrived. A new range keeps the old days until it has its own. */
    val days: ImmutableList<DailyPapersSaved>? = null,
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val isPickingDates: Boolean = false,
)

internal sealed interface StatisticsIntent {
    data class LastDaysClicked(
        val days: Int,
    ) : StatisticsIntent

    data object CustomClicked : StatisticsIntent

    data class DatesPicked(
        val range: StatisticsRange.Between,
    ) : StatisticsIntent

    data object DatePickerDismissed : StatisticsIntent

    data object RetryClicked : StatisticsIntent

    data object ScreenResumed : StatisticsIntent
}
