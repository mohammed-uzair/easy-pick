package com.mohammeduzair.easypick.feature.statistics

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.model.StatisticsRange
import com.mohammeduzair.easypick.core.ui.toPickerMillis
import org.junit.Test
import java.time.LocalDate

class StatisticsDatesTest {
    private val today = LocalDate.of(2026, 12, 23)

    @Test
    fun `past days and today can be picked`() {
        listOf(today, today.minusDays(1), today.minusYears(1)).forEach { day ->
            assertThat(isSelectableDay(day.toPickerMillis(), today)).isTrue()
        }
    }

    @Test
    fun `future days cannot be picked`() {
        assertThat(isSelectableDay(today.plusDays(1).toPickerMillis(), today)).isFalse()
    }

    @Test
    fun `the picked days are both part of the range`() {
        val from = today.minusDays(3)

        assertThat(pickedRange(from.toPickerMillis(), today.toPickerMillis()))
            .isEqualTo(StatisticsRange.Between(from, today))
    }

    @Test
    fun `a range holds at most 366 days`() {
        val end = today.toPickerMillis()

        assertThat(pickedRange(today.minusDays(365).toPickerMillis(), end)).isNotNull()
        assertThat(pickedRange(today.minusDays(366).toPickerMillis(), end)).isNull()
    }

    @Test
    fun `a range needs both days`() {
        assertThat(pickedRange(today.toPickerMillis(), null)).isNull()
        assertThat(pickedRange(null, null)).isNull()
    }
}
