package com.mohammeduzair.easypick.core.designsystem

import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.LocalDate
import org.junit.Test
import java.time.format.FormatStyle
import java.util.Locale

class NumbersTest {
    private val english = Locale.forLanguageTag("en")

    // Names the digit set, because plain "ar" differs between regions and runtimes.
    private val arabic = Locale.forLanguageTag("ar-u-nu-arab")

    @Test
    fun `counts are grouped`() {
        assertThat(formattedNumber(1280, english)).isEqualTo("1,280")
        assertThat(formattedNumber(7, arabic)).isEqualTo("\u0667")
    }

    @Test
    fun `ids are never grouped and keep leading zeros`() {
        assertThat(formattedId(1280, english)).isEqualTo("1280")
        assertThat(formattedId(1280, arabic)).isEqualTo("\u0661\u0662\u0668\u0660")
        assertThat(formattedId("007", english)).isEqualTo("007")
        assertThat(formattedId("007", arabic)).isEqualTo("\u0660\u0660\u0667")
    }

    @Test
    fun `an id keeps characters that are not digits`() {
        assertThat(formattedId("T-12", arabic)).isEqualTo("T-\u0661\u0662")
    }

    @Test
    fun `dates use the same digits as numbers`() {
        val date = LocalDate(2026, 12, 24)

        assertThat(formattedDate(date, FormatStyle.SHORT, english)).contains("24")
        val spoken = formattedDate(date, FormatStyle.SHORT, arabic)
        assertThat(spoken).contains(formattedId(24, arabic))
        assertThat(spoken.none { it in '0'..'9' }).isTrue()
    }
}
