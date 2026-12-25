package com.mohammeduzair.easypick.feature.statistics

import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.formattedDate
import com.mohammeduzair.easypick.core.designsystem.formattedNumber
import com.mohammeduzair.easypick.core.designsystem.tabular
import com.mohammeduzair.easypick.core.model.DailyPapersSaved
import kotlinx.collections.immutable.ImmutableList
import kotlinx.datetime.toJavaLocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.time.format.FormatStyle
import java.util.Locale

private val ChartHeight = 240.dp
private val LineWidth = 3.dp
private val GridWidth = 1.dp
private val MarkerRadius = 6.dp
private const val AREA_ALPHA = 0.32f

/**
 * Sheets saved by day, read out by screen readers as one item. A tap or a drag marks the closest day.
 *
 * @param days in date order and not empty.
 * @param total the number the screen reader hears with the highest and the lowest day.
 */
@Composable
internal fun LineChart(
    days: ImmutableList<DailyPapersSaved>,
    total: Long,
    modifier: Modifier = Modifier,
    initialSelected: Int? = null,
) {
    var selected by remember(days) { mutableStateOf(initialSelected) }
    val locale = LocalConfiguration.current.locales[0]
    val highest = days.maxBy { it.sheets }
    val lowest = days.minBy { it.sheets }
    val summary =
        stringResource(
            R.string.statistics_chart_summary,
            formattedSheets(total, locale),
            formattedSheets(highest.sheets, locale),
            formattedDate(highest.date, FormatStyle.MEDIUM, locale),
            formattedSheets(lowest.sheets, locale),
            formattedDate(lowest.date, FormatStyle.MEDIUM, locale),
        )
    val marked = selected?.let(days::getOrNull)
    val marker =
        marked?.let {
            stringResource(
                R.string.statistics_marker,
                formattedSheets(it.sheets, locale),
                formattedDate(it.date, FormatStyle.MEDIUM, locale),
            )
        }
    Column(
        modifier =
            modifier.clearAndSetSemantics {
                contentDescription = summary
                if (marker != null) stateDescription = marker
            },
    ) {
        // Always there, so that marking a day doesn't move the chart.
        Text(marker.orEmpty(), style = MaterialTheme.typography.titleMedium.tabular())
        Row(horizontalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small)) {
            ValueAxis(chartTop(highest.sheets), locale)
            Column(Modifier.weight(1f)) {
                Plot(days, selected, onSelect = { selected = it })
                DateAxis(days, locale)
            }
        }
    }
}

// A year of sheets is far below the limit of an Int.
private fun formattedSheets(
    sheets: Long,
    locale: Locale,
): String = formattedNumber(sheets.toInt(), locale)

/** Words and digits of [locale], so that dates match the numbers beside them. */
private fun DateTimeFormatter.localized(locale: Locale): DateTimeFormatter =
    withLocale(locale).withDecimalStyle(DecimalStyle.of(locale))

@Composable
private fun ValueAxis(
    top: Long,
    locale: Locale,
) {
    Column(
        modifier = Modifier.height(ChartHeight),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.End,
    ) {
        valueLabels(top).forEach {
            Text(formattedSheets(it, locale), style = MaterialTheme.typography.labelSmall.tabular())
        }
    }
}

@Composable
private fun DateAxis(
    days: ImmutableList<DailyPapersSaved>,
    locale: Locale,
) {
    val format =
        remember(locale) {
            DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMd")).localized(locale)
        }
    val labels = dateLabels(days.first().date, days.last().date)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (labels.size == 1) Arrangement.Center else Arrangement.SpaceBetween,
    ) {
        labels.forEach { Text(format.format(it.toJavaLocalDate()), style = MaterialTheme.typography.labelSmall) }
    }
}

@Composable
private fun Plot(
    days: ImmutableList<DailyPapersSaved>,
    selected: Int?,
    onSelect: (Int?) -> Unit,
) {
    val rightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val markerColor = MaterialTheme.colorScheme.onSurface
    val currentOnSelect by rememberUpdatedState(onSelect)
    // The vertical padding puts the upper and lower grid line level with the middle of their labels.
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(ChartHeight).padding(vertical = EasyPickTheme.spacing.small),
    ) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        val points = remember(days, width, height, rightToLeft) { chartPoints(days, width, height, rightToLeft) }
        val line = remember(points) { smoothPath(points) }
        val area =
            remember(points) {
                smoothPath(points).apply {
                    lineTo(points.last().x, height)
                    lineTo(points.first().x, height)
                    close()
                }
            }
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(days, points) { detectTapGestures { currentOnSelect(nearestIndex(it.x, points)) } }
                .pointerInput(days, points) {
                    detectHorizontalDragGestures { change, _ ->
                        currentOnSelect(nearestIndex(change.position.x, points))
                    }
                },
        ) {
            listOf(0f, size.height / 2, size.height).forEach { y ->
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), GridWidth.toPx())
            }
            val fade = listOf(lineColor.copy(alpha = AREA_ALPHA), lineColor.copy(alpha = 0f))
            drawPath(area, Brush.verticalGradient(fade))
            drawPath(line, lineColor, style = Stroke(LineWidth.toPx(), cap = StrokeCap.Round))
            // One day has no line to draw, so it gets a dot.
            if (points.size == 1) drawCircle(lineColor, MarkerRadius.toPx(), points.first())
            selected?.let(points::getOrNull)?.let { point ->
                drawLine(markerColor, Offset(point.x, 0f), Offset(point.x, size.height), GridWidth.toPx())
                drawCircle(markerColor, MarkerRadius.toPx(), point)
            }
        }
    }
}

/** Curves that leave and reach every point level, so the line never goes above or below the data. */
private fun smoothPath(points: List<Offset>): Path =
    Path().apply {
        moveTo(points.first().x, points.first().y)
        points.zipWithNext { from, to ->
            val middle = (from.x + to.x) / 2
            cubicTo(middle, from.y, middle, to.y, to.x, to.y)
        }
    }
