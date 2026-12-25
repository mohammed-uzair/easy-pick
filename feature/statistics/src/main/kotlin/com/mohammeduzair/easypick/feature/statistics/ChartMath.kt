package com.mohammeduzair.easypick.feature.statistics

import androidx.compose.ui.geometry.Offset
import com.mohammeduzair.easypick.core.model.DailyPapersSaved
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlin.math.abs

private const val DATE_LABELS = 4
private const val SMALLEST_TOP = 2L
private val TOP_STEPS = longArrayOf(2, 4, 6, 8, 10)

/** The value at the upper edge: a round, even number not below [max], so that the middle label is whole. */
internal fun chartTop(max: Long): Long {
    if (max <= SMALLEST_TOP) return SMALLEST_TOP
    var magnitude = 1L
    while (magnitude * TOP_STEPS.last() < max) magnitude *= TOP_STEPS.last()
    return TOP_STEPS.first { it * magnitude >= max } * magnitude
}

/** The three value labels, from the upper edge down to zero. */
internal fun valueLabels(top: Long): List<Long> = listOf(top, top / 2, 0)

/**
 * One point for each day, placed by its date between the first and the last day, so that a gap in the
 * data stays visible. [days] are in date order. A single day is in the middle.
 */
internal fun chartPoints(
    days: List<DailyPapersSaved>,
    width: Float,
    height: Float,
    rightToLeft: Boolean = false,
): List<Offset> {
    if (days.isEmpty()) return emptyList()
    val first = days.first().date
    val span = first.daysUntil(days.last().date)
    val top = chartTop(days.maxOf { it.sheets })
    return days.map { day ->
        val x = if (span == 0) width / 2 else width * first.daysUntil(day.date) / span
        Offset(x = if (rightToLeft) width - x else x, y = height - height * day.sheets / top)
    }
}

/** The point closest to a touch at [x], or null without points. */
internal fun nearestIndex(
    x: Float,
    points: List<Offset>,
): Int? = points.indices.minByOrNull { abs(points[it].x - x) }

/** Up to four dates at equal distances, always with the first and the last. */
internal fun dateLabels(
    first: LocalDate,
    last: LocalDate,
): List<LocalDate> {
    val span = first.daysUntil(last)
    val count = minOf(span + 1, DATE_LABELS)
    if (count == 1) return listOf(first)
    return List(count) { first.plus(span * it / (count - 1), DateTimeUnit.DAY) }
}
