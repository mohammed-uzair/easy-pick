package com.mohammeduzair.easypick.feature.statistics

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.model.StatisticsRange
import com.mohammeduzair.easypick.core.ui.toPickerMillis
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.junit.Test

class StatisticsDatesTest {
    private val today = LocalDate(2026, 12, 23)

    @Test
    fun `past days and today can be picked`() {
        listOf(today, today.minus(1, DateTimeUnit.DAY), today.minus(1, DateTimeUnit.YEAR)).forEach { day ->
            assertThat(isSelectableDay(day.toPickerMillis(), today)).isTrue()
        }
    }

    @Test
    fun `future days cannot be picked`() {
        assertThat(isSelectableDay(today.plus(1, DateTimeUnit.DAY).toPickerMillis(), today)).isFalse()
    }

    @Test
    fun `the picked days are both part of the range`() {
        val from = today.minus(3, DateTimeUnit.DAY)

        assertThat(pickedRange(from.toPickerMillis(), today.toPickerMillis()))
            .isEqualTo(StatisticsRange.Between(from, today))
    }

    @Test
    fun `a range holds at most 366 days`() {
        val end = today.toPickerMillis()

        assertThat(pickedRange(today.minus(365, DateTimeUnit.DAY).toPickerMillis(), end)).isNotNull()
        assertThat(pickedRange(today.minus(366, DateTimeUnit.DAY).toPickerMillis(), end)).isNull()
    }

    @Test
    fun `a range needs both days`() {
        assertThat(pickedRange(today.toPickerMillis(), null)).isNull()
        assertThat(pickedRange(null, null)).isNull()
    }
}
