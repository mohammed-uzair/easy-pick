package com.mohammeduzair.easypick.feature.settings

import androidx.lifecycle.viewModelScope
import com.mohammeduzair.easypick.core.domain.SettingsRepository
import com.mohammeduzair.easypick.core.domain.WorkDayResult
import com.mohammeduzair.easypick.core.domain.asciiDigits
import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.mvi.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.todayIn
import java.time.LocalDate
import javax.inject.Inject
import kotlin.time.Clock

/** Everything the user or a running call changed. The settings themselves stay in the repository. */
internal data class SettingsInput(
    val depotDraft: String? = null,
    val depotResets: Int = 0,
    val isSavingWorkDay: Boolean = false,
    val language: LanguageOption = LanguageOption.SYSTEM,
    val dialog: SettingsDialog? = null,
)

internal fun settingsState(
    settings: AppSettings,
    input: SettingsInput,
    today: LocalDate,
) = SettingsState(
    isLoading = false,
    depotText = input.depotDraft ?: settings.depotCode,
    depotCode = settings.depotCode,
    isDepotInvalid = input.depotDraft != null && !isValidDepotCode(input.depotDraft.asciiDigits()),
    depotResets = input.depotResets,
    salesDate = settings.salesDate ?: today,
    today = today,
    isSavingWorkDay = input.isSavingWorkDay,
    routeGroup = settings.routeGroup,
    theme = settings.theme,
    language = input.language,
    soundsEnabled = settings.soundsEnabled,
    analyticsConsent = settings.analyticsConsent,
    dialog = input.dialog,
)

private data class WorkDayChoice(
    val depotCode: String,
    val salesDate: LocalDate?,
)

@HiltViewModel
internal class SettingsViewModel
    @Inject
    constructor(
        private val repository: SettingsRepository,
        private val clock: Clock,
        private val zone: TimeZone,
    ) : MviViewModel<SettingsState, SettingsIntent, SettingsEffect>() {
        private val input = MutableStateFlow(SettingsInput())

        override val state: StateFlow<SettingsState> =
            combine(repository.settings, input) { settings, changes -> settingsState(settings, changes, today()) }
                .asState(SettingsState())

        override fun onIntent(intent: SettingsIntent) {
            when (intent) {
                is SettingsIntent.WorkDay -> onWorkDay(intent)
                is SettingsIntent.Preference -> onPreference(intent)
                is SettingsIntent.LanguageShown -> input.update { it.copy(language = intent.language) }
                is SettingsIntent.AboutClicked -> sendEffect(SettingsEffect.Open(intent.item))
            }
        }

        private fun onWorkDay(intent: SettingsIntent.WorkDay) {
            when (intent) {
                is SettingsIntent.DepotTyped -> input.update { it.copy(depotDraft = intent.text) }
                is SettingsIntent.DepotEntered -> enterDepot(intent.text.asciiDigits())
                SettingsIntent.SalesDateClicked -> input.update { it.copy(dialog = SettingsDialog.PickSalesDate) }
                is SettingsIntent.SalesDatePicked -> pickSalesDate(intent.date)
                SettingsIntent.DiscardConfirmed -> discardPicks()
                SettingsIntent.DialogDismissed -> dismissDialog()
            }
        }

        private fun onPreference(intent: SettingsIntent.Preference) {
            if (intent is SettingsIntent.LanguageSelected) {
                input.update { it.copy(language = intent.language) }
                sendEffect(SettingsEffect.ApplyLanguage(intent.language))
                return
            }
            viewModelScope.launch {
                when (intent) {
                    is SettingsIntent.RouteGroupSelected -> repository.setRouteGroup(intent.group)
                    is SettingsIntent.ThemeSelected -> repository.setTheme(intent.theme)
                    is SettingsIntent.SoundsChanged -> repository.setSoundsEnabled(intent.enabled)
                    is SettingsIntent.AnalyticsChanged -> repository.setAnalyticsConsent(intent.granted)
                    is SettingsIntent.LanguageSelected -> Unit
                }
            }
        }

        private fun enterDepot(code: String) {
            // A question about the last change is still open.
            if (input.value.dialog != null || !isValidDepotCode(code)) return
            changeWorkDay { stored ->
                if (code == stored.depotCode) {
                    null
                } else {
                    // A stored date that has fallen out of the range gives way to today.
                    WorkDayChoice(code, stored.salesDate?.takeIf { isSalesDateAllowed(it, today()) })
                }
            }
        }

        private fun pickSalesDate(date: LocalDate) {
            input.update { it.copy(dialog = null) }
            val today = today()
            if (!isSalesDateAllowed(date, today)) return
            changeWorkDay { stored ->
                if (date == (stored.salesDate ?: today)) {
                    null
                } else {
                    // Today is stored as "not set", so that it is still today tomorrow.
                    WorkDayChoice(stored.depotCode, date.takeIf { it != today })
                }
            }
        }

        private fun discardPicks() {
            val dialog = input.value.dialog as? SettingsDialog.DiscardPicks ?: return
            changeWorkDay(discardPicks = true) { WorkDayChoice(dialog.depotCode, dialog.salesDate) }
        }

        private fun dismissDialog() {
            input.update {
                if (it.dialog is SettingsDialog.DiscardPicks) {
                    it.copy(dialog = null, depotDraft = null, depotResets = it.depotResets + 1)
                } else {
                    it.copy(dialog = null)
                }
            }
        }

        /** @param choose returns null when nothing has to change. */
        private fun changeWorkDay(
            discardPicks: Boolean = false,
            choose: (AppSettings) -> WorkDayChoice?,
        ) {
            if (input.value.isSavingWorkDay) return
            // Set before launching: a second request arrives before the coroutine has run.
            input.update { it.copy(isSavingWorkDay = true, dialog = null) }
            viewModelScope.launch {
                val choice = choose(repository.settings.first())
                val result = choice?.let { repository.setWorkDay(it.depotCode, it.salesDate, discardPicks) }
                input.update {
                    if (choice != null && result == WorkDayResult.PICKS_WAITING) {
                        it.copy(
                            isSavingWorkDay = false,
                            dialog = SettingsDialog.DiscardPicks(choice.depotCode, choice.salesDate),
                        )
                    } else {
                        it.copy(isSavingWorkDay = false, depotDraft = null)
                    }
                }
            }
        }

        private fun today(): LocalDate = clock.todayIn(zone).toJavaLocalDate()
    }
