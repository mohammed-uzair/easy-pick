package com.mohammeduzair.easypick.feature.settings

import androidx.compose.runtime.Immutable
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.ThemeSetting
import kotlinx.datetime.LocalDate

/** The defaults are the first frame. */
@Immutable
internal data class SettingsState(
    /** The settings are not read yet. */
    val isLoading: Boolean = true,
    /** What the depot field holds: the stored code, or what is being typed. */
    val depotText: String = "",
    val depotCode: String = "",
    val isDepotInvalid: Boolean = false,
    /** Grows when the field has to drop what was typed. */
    val depotResets: Int = 0,
    val salesDate: LocalDate = LocalDate.fromEpochDays(0),
    val today: LocalDate = LocalDate.fromEpochDays(0),
    val isSavingWorkDay: Boolean = false,
    val routeGroup: ProductGroup? = null,
    val theme: ThemeSetting = ThemeSetting.SYSTEM,
    val language: LanguageOption = LanguageOption.SYSTEM,
    val soundsEnabled: Boolean = true,
    val analyticsConsent: Boolean = false,
    val dialog: SettingsDialog? = null,
)

internal sealed interface SettingsDialog {
    data object PickSalesDate : SettingsDialog

    /** The work day can only change once the picks that were not sent are given up. */
    data class DiscardPicks(
        val depotCode: String,
        val salesDate: LocalDate?,
    ) : SettingsDialog
}

internal enum class AboutItem { REPOSITORY, REPORT_PROBLEM, LICENCES, COMPONENTS }

internal sealed interface SettingsIntent {
    sealed interface WorkDay : SettingsIntent

    sealed interface Preference : SettingsIntent

    data class DepotTyped(
        val text: String,
    ) : WorkDay

    data class DepotEntered(
        val text: String,
    ) : WorkDay

    data object SalesDateClicked : WorkDay

    data class SalesDatePicked(
        val date: LocalDate,
    ) : WorkDay

    data object DiscardConfirmed : WorkDay

    data object DialogDismissed : WorkDay

    data class RouteGroupSelected(
        val group: ProductGroup?,
    ) : Preference

    data class ThemeSelected(
        val theme: ThemeSetting,
    ) : Preference

    data class LanguageSelected(
        val language: LanguageOption,
    ) : Preference

    data class SoundsChanged(
        val enabled: Boolean,
    ) : Preference

    data class AnalyticsChanged(
        val granted: Boolean,
    ) : Preference

    /** The language the app is shown in, which the system settings can change too. */
    data class LanguageShown(
        val language: LanguageOption,
    ) : SettingsIntent

    data class AboutClicked(
        val item: AboutItem,
    ) : SettingsIntent
}

internal sealed interface SettingsEffect {
    data class ApplyLanguage(
        val language: LanguageOption,
    ) : SettingsEffect

    data class Open(
        val item: AboutItem,
    ) : SettingsEffect
}
