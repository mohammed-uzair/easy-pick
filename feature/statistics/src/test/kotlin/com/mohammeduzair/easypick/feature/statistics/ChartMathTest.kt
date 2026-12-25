package com.mohammeduzair.easypick.feature.statistics

import androidx.compose.ui.geometry.Offset
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.model.DailyPapersSaved
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.junit.Test

class ChartMathTest {
    private val monday = LocalDate(2026, 11, 23)

    private fun days(vararg sheets: Long) =
        sheets.mapIndexed { index, value -> DailyPapersSaved(monday.plus(index.toLong(), DateTimeUnit.DAY), value) }

    @Test
    fun `the top is a round even number that holds the highest day`() {
        val tops = listOf<Long>(0, 1, 3, 9, 11, 3911, 4000, 9000).map(::chartTop)

        assertThat(tops).containsExactly(2L, 2L, 4L, 10L, 20L, 4000L, 4000L, 10_000L).inOrder()
    }

    @Test
    fun `the value labels run from the top to zero`() {
        assertThat(valueLabels(4000)).containsExactly(4000L, 2000L, 0L).inOrder()
    }

    @Test
    fun `points spread over the width and rise with the value`() {
        val points = chartPoints(days(0, 10, 5), width = 200f, height = 100f)

        assertThat(points).containsExactly(Offset(0f, 100f), Offset(100f, 0f), Offset(200f, 50f)).inOrder()
    }

    @Test
    fun `a missing day leaves a gap`() {
        val gap = listOf(0L, 1L, 4L).map { DailyPapersSaved(monday.plus(it, DateTimeUnit.DAY), 2) }

        val points = chartPoints(gap, width = 400f, height = 100f)

        assertThat(points.map { it.x }).containsExactly(0f, 100f, 400f).inOrder()
    }

    @Test
    fun `right to left starts at the right`() {
        val points = chartPoints(days(2, 2), width = 200f, height = 100f, rightToLeft = true)

        assertThat(points.map { it.x }).containsExactly(200f, 0f).inOrder()
    }

    @Test
    fun `a single day is in the middle`() {
        assertThat(chartPoints(days(2), width = 200f, height = 100f)).containsExactly(Offset(100f, 0f))
    }

    @Test
    fun `equal values make a level line`() {
        val points = chartPoints(days(5, 5, 5), width = 200f, height = 60f)

        assertThat(points.map { it.y }.distinct()).containsExactly(10f)
    }

    @Test
    fun `days without paper lie on the lower edge`() {
        val points = chartPoints(days(0, 0), width = 200f, height = 100f)

        assertThat(points.map { it.y }).containsExactly(100f, 100f)
    }

    @Test
    fun `no days give no points and nothing to mark`() {
        assertThat(chartPoints(emptyList(), 200f, 100f)).isEmpty()
        assertThat(nearestIndex(10f, emptyList())).isNull()
    }

    @Test
    fun `a touch marks the closest point`() {
        val points = chartPoints(days(1, 2, 3), width = 200f, height = 100f)

        assertThat(nearestIndex(-20f, points)).isEqualTo(0)
        assertThat(nearestIndex(140f, points)).isEqualTo(1)
        assertThat(nearestIndex(160f, points)).isEqualTo(2)
    }

    @Test
    fun `four dates include the first and the last day`() {
        assertThat(dateLabels(monday, monday.plus(29, DateTimeUnit.DAY)))
            .containsExactly(
                monday,
                monday.plus(9, DateTimeUnit.DAY),
                monday.plus(19, DateTimeUnit.DAY),
                monday.plus(29, DateTimeUnit.DAY),
            )
            .inOrder()
    }

    @Test
    fun `a short span has one label for each day`() {
        assertThat(dateLabels(monday, monday)).containsExactly(monday)
        assertThat(dateLabels(monday, monday.plus(2, DateTimeUnit.DAY)))
            .containsExactly(monday, monday.plus(1, DateTimeUnit.DAY), monday.plus(2, DateTimeUnit.DAY))
            .inOrder()
    }
}
