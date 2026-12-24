package com.mohammeduzair.easypick.core.ui

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class PickerDatesTest {
    @Test
    fun `a date is midnight UTC and comes back unchanged`() {
        val date = LocalDate.of(2026, 3, 29)

        assertThat(date.toPickerMillis()).isEqualTo(Instant.parse("2026-03-29T00:00:00Z").toEpochMilli())
        assertThat(pickerDate(date.toPickerMillis())).isEqualTo(date)
    }

    @Test
    fun `the last minute in UTC is still the same day`() {
        val millis = Instant.parse("2026-03-29T23:59:00Z").toEpochMilli()

        assertThat(pickerDate(millis)).isEqualTo(LocalDate.of(2026, 3, 29))
    }

    @Test
    fun `a day before 1970 comes back unchanged`() {
        val date = LocalDate.of(1969, 7, 20)

        assertThat(pickerDate(date.toPickerMillis())).isEqualTo(date)
    }
}
