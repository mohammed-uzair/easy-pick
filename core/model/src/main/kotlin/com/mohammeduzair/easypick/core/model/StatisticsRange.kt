package com.mohammeduzair.easypick.core.model

import kotlinx.datetime.LocalDate

sealed interface StatisticsRange {
    /** Counted back from the newest date that has data, not from today. */
    data class LastDays(
        val days: Int,
    ) : StatisticsRange

    /** Both ends are included. */
    data class Between(
        val from: LocalDate,
        val to: LocalDate,
    ) : StatisticsRange
}
