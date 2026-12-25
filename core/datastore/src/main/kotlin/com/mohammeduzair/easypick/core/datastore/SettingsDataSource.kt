package com.mohammeduzair.easypick.core.datastore

import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.ThemeSetting
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** The settings kept on this device. */
interface SettingsDataSource {
    val settings: Flow<AppSettings>

    /** Depot and sales date change together. A null date means today. */
    suspend fun setWorkDay(
        depotCode: String,
        salesDate: LocalDate?,
    )

    suspend fun setRouteGroup(group: ProductGroup?)

    suspend fun setTheme(theme: ThemeSetting)

    suspend fun setSoundsEnabled(enabled: Boolean)

    suspend fun setOnboardingCompleted(completed: Boolean)

    suspend fun setAnalyticsConsent(granted: Boolean)

    suspend fun setRouteFilter(filter: ListFilter)

    suspend fun setProductFilter(filter: ListFilter)
}
