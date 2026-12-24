package com.mohammeduzair.easypick.feature.settings

import java.time.LocalDate
import kotlin.math.abs

private const val SALES_DATE_RANGE_DAYS = 2L
internal const val MIN_DEPOT_DIGITS = 1
internal const val MAX_DEPOT_DIGITS = 6

/** The one depot the demo data covers. */
internal const val DEPOT_WITH_DATA = "101"
private val DEPOT_CODE = Regex("[0-9]{$MIN_DEPOT_DIGITS,$MAX_DEPOT_DIGITS}")

internal fun isValidDepotCode(code: String): Boolean = DEPOT_CODE.matches(code)

internal fun isSalesDateAllowed(
    date: LocalDate,
    today: LocalDate,
): Boolean = abs(date.toEpochDay() - today.toEpochDay()) <= SALES_DATE_RANGE_DAYS

internal fun salesDateYears(today: LocalDate): IntRange =
    today.minusDays(SALES_DATE_RANGE_DAYS).year..today.plusDays(SALES_DATE_RANGE_DAYS).year
