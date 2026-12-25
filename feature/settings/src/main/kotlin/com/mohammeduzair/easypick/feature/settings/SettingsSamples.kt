package com.mohammeduzair.easypick.feature.settings

import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.ThemeSetting
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** One state per thing the screen can look like. Previews and screenshot tests both use them. */
internal object SettingsSamples {
    private val today = LocalDate(2026, 3, 10)

    val loading = SettingsState()
    val content =
        SettingsState(
            isLoading = false,
            depotText = "101",
            depotCode = "101",
            salesDate = today,
            today = today,
        )
    val invalidDepot = content.copy(depotText = "", isDepotInvalid = true)
    val chosen =
        content.copy(
            salesDate = today.plus(1, DateTimeUnit.DAY),
            routeGroup = ProductGroup.DAIRY,
            theme = ThemeSetting.DARK,
            language = LanguageOption.ARABIC,
            soundsEnabled = false,
            analyticsConsent = true,
        )
    val discardPicks = content.copy(dialog = SettingsDialog.DiscardPicks("102", null))
    val pickDate = content.copy(dialog = SettingsDialog.PickSalesDate)
}
