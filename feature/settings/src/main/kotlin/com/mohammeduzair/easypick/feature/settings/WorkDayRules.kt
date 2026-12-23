package com.mohammeduzair.easypick.feature.settings

import java.time.LocalDate
import kotlin.math.abs

private const val SALES_DATE_RANGE_DAYS = 2L
private val DEPOT_CODE = Regex("[0-9]{1,6}")

internal fun isValidDepotCode(code: String): Boolean = DEPOT_CODE.matches(code)

internal fun isSalesDateAllowed(
    date: LocalDate,
    today: LocalDate,
): Boolean = abs(date.toEpochDay() - today.toEpochDay()) <= SALES_DATE_RANGE_DAYS

internal fun salesDateYears(today: LocalDate): IntRange =
    today.minusDays(SALES_DATE_RANGE_DAYS).year..today.plusDays(SALES_DATE_RANGE_DAYS).year
