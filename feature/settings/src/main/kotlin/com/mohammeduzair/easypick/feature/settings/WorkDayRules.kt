package com.mohammeduzair.easypick.feature.settings

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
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
): Boolean = abs(date.toEpochDays() - today.toEpochDays()) <= SALES_DATE_RANGE_DAYS

internal fun salesDateYears(today: LocalDate): IntRange =
    today.minus(SALES_DATE_RANGE_DAYS, DateTimeUnit.DAY).year..today.plus(SALES_DATE_RANGE_DAYS, DateTimeUnit.DAY).year
