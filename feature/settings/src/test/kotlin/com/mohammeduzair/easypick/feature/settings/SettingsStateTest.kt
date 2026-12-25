package com.mohammeduzair.easypick.feature.settings

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.ui.toPickerMillis
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.junit.Test

class SettingsStateTest {
    private val today = LocalDate(2026, 3, 10)

    @Test
    fun `a depot code has one to six digits`() {
        listOf("1", "101", "123456").forEach { assertThat(isValidDepotCode(it)).isTrue() }
        listOf("", "1234567", "10a", " 101", "-1").forEach { assertThat(isValidDepotCode(it)).isFalse() }
    }

    @Test
    fun `the sales date lies at most two days from today`() {
        (-2L..2L).forEach { assertThat(isSalesDateAllowed(today.plus(it, DateTimeUnit.DAY), today)).isTrue() }
        listOf(-3L, 3L).forEach { assertThat(isSalesDateAllowed(today.plus(it, DateTimeUnit.DAY), today)).isFalse() }
    }

    @Test
    fun `the date picker disables the days out of range`() {
        val dates = SalesDates(today)

        assertThat(dates.isSelectableDate(today.plus(2, DateTimeUnit.DAY).toPickerMillis())).isTrue()
        assertThat(dates.isSelectableDate(today.plus(3, DateTimeUnit.DAY).toPickerMillis())).isFalse()
        assertThat(dates.isSelectableDate(today.minus(3, DateTimeUnit.DAY).toPickerMillis())).isFalse()
    }

    @Test
    fun `the years of the range include both sides of new year`() {
        assertThat(salesDateYears(LocalDate(2026, 12, 31))).isEqualTo(2026..2027)
    }

    @Test
    fun `a sales date that is not set shows today`() {
        val state = settingsState(AppSettings(), SettingsInput(), today)

        assertThat(state.salesDate).isEqualTo(today)
        assertThat(state.depotText).isEqualTo("101")
        assertThat(state.isDepotInvalid).isFalse()
    }

    @Test
    fun `an invalid draft is shown with an error`() {
        val state = settingsState(AppSettings(), SettingsInput(depotDraft = "1234567"), today)

        assertThat(state.depotText).isEqualTo("1234567")
        assertThat(state.isDepotInvalid).isTrue()
    }

    @Test
    fun `a draft in Arabic digits is valid and stays as typed`() {
        val typed = "\u0662\u0660\u0662"

        val state = settingsState(AppSettings(), SettingsInput(depotDraft = typed), today)

        assertThat(state.depotText).isEqualTo(typed)
        assertThat(state.isDepotInvalid).isFalse()
    }

    @Test
    fun `the language follows the tags set for the app`() {
        assertThat(languageOf("")).isEqualTo(LanguageOption.SYSTEM)
        assertThat(languageOf("ar")).isEqualTo(LanguageOption.ARABIC)
        assertThat(languageOf("en-GB,ar")).isEqualTo(LanguageOption.ENGLISH)
        assertThat(languageOf("de")).isEqualTo(LanguageOption.SYSTEM)
    }
}
