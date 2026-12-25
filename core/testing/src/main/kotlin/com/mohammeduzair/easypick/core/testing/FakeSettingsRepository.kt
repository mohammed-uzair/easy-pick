package com.mohammeduzair.easypick.core.testing

import com.mohammeduzair.easypick.core.domain.SettingsRepository
import com.mohammeduzair.easypick.core.domain.WorkDayResult
import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.ThemeSetting
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate

data class WorkDayChange(
    val depotCode: String,
    val salesDate: LocalDate?,
    val discardPicks: Boolean,
)

/**
 * In-memory [SettingsRepository]. Set an `on...` lambda to fail a call, or to suspend it until the test
 * lets it answer. A call changes no data: use [emit] for that.
 */
class FakeSettingsRepository(
    initial: AppSettings = AppSettings(),
) : SettingsRepository {
    private val stored = MutableStateFlow(initial)

    override val settings: Flow<AppSettings> = stored

    var onSetWorkDay: suspend (WorkDayChange) -> WorkDayResult = { WorkDayResult.CHANGED }
    var onSetRouteGroup: suspend (ProductGroup?) -> Unit = {}
    var onSetTheme: suspend (ThemeSetting) -> Unit = {}
    var onSetSoundsEnabled: suspend (Boolean) -> Unit = {}
    var onSetOnboardingCompleted: suspend (Boolean) -> Unit = {}
    var onSetAnalyticsConsent: suspend (Boolean) -> Unit = {}
    var onSetRouteFilter: suspend (ListFilter) -> Unit = {}
    var onSetProductFilter: suspend (ListFilter) -> Unit = {}

    private val workDays = mutableListOf<WorkDayChange>()
    val workDayChanges: List<WorkDayChange> get() = workDays

    private val routeGroups = mutableListOf<ProductGroup?>()
    val setRouteGroups: List<ProductGroup?> get() = routeGroups

    private val themes = mutableListOf<ThemeSetting>()
    val setThemes: List<ThemeSetting> get() = themes

    private val sounds = mutableListOf<Boolean>()
    val setSoundsEnabledValues: List<Boolean> get() = sounds

    private val onboarding = mutableListOf<Boolean>()
    val setOnboardingCompletedValues: List<Boolean> get() = onboarding

    private val consent = mutableListOf<Boolean>()
    val setAnalyticsConsentValues: List<Boolean> get() = consent

    private val routeFilters = mutableListOf<ListFilter>()
    val setRouteFilters: List<ListFilter> get() = routeFilters

    private val productFilters = mutableListOf<ListFilter>()
    val setProductFilters: List<ListFilter> get() = productFilters

    fun emit(settings: AppSettings) {
        stored.value = settings
    }

    override suspend fun setWorkDay(
        depotCode: String,
        salesDate: LocalDate?,
        discardPicks: Boolean,
    ): WorkDayResult {
        val change = WorkDayChange(depotCode, salesDate, discardPicks)
        workDays += change
        return onSetWorkDay(change)
    }

    override suspend fun setRouteGroup(group: ProductGroup?) {
        routeGroups += group
        onSetRouteGroup(group)
    }

    override suspend fun setTheme(theme: ThemeSetting) {
        themes += theme
        onSetTheme(theme)
    }

    override suspend fun setSoundsEnabled(enabled: Boolean) {
        sounds += enabled
        onSetSoundsEnabled(enabled)
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        onboarding += completed
        onSetOnboardingCompleted(completed)
    }

    override suspend fun setAnalyticsConsent(granted: Boolean) {
        consent += granted
        onSetAnalyticsConsent(granted)
    }

    override suspend fun setRouteFilter(filter: ListFilter) {
        routeFilters += filter
        onSetRouteFilter(filter)
    }

    override suspend fun setProductFilter(filter: ListFilter) {
        productFilters += filter
        onSetProductFilter(filter)
    }
}
