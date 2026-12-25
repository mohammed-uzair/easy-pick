package com.mohammeduzair.easypick.core.domain

import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.ThemeSetting
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

interface SettingsRepository {
    val settings: Flow<AppSettings>

    /**
     * Changes the depot and sales date, which clears the data of the previous work day.
     * While picks are not sent yet, nothing changes unless [discardPicks] is true.
     */
    suspend fun setWorkDay(
        depotCode: String,
        salesDate: LocalDate?,
        discardPicks: Boolean = false,
    ): WorkDayResult

    suspend fun setRouteGroup(group: ProductGroup?)

    suspend fun setTheme(theme: ThemeSetting)

    suspend fun setSoundsEnabled(enabled: Boolean)

    suspend fun setOnboardingCompleted(completed: Boolean)

    suspend fun setAnalyticsConsent(granted: Boolean)

    suspend fun setRouteFilter(filter: ListFilter)

    suspend fun setProductFilter(filter: ListFilter)
}

enum class WorkDayResult { CHANGED, PICKS_WAITING }
