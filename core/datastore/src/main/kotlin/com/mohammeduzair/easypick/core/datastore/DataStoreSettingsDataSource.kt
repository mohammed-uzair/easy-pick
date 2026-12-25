package com.mohammeduzair.easypick.core.datastore

import androidx.datastore.core.DataStore
import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.ThemeSetting
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import javax.inject.Inject

internal class DataStoreSettingsDataSource
    @Inject
    constructor(
        private val store: DataStore<StoredSettings>,
    ) : SettingsDataSource {
        override val settings: Flow<AppSettings> = store.data.map { it.toAppSettings() }

        override suspend fun setWorkDay(
            depotCode: String,
            salesDate: LocalDate?,
        ) = update { it.copy(depotCode = depotCode, salesDate = salesDate) }

        override suspend fun setRouteGroup(group: ProductGroup?) = update { it.copy(routeGroup = group) }

        override suspend fun setTheme(theme: ThemeSetting) = update { it.copy(theme = theme) }

        override suspend fun setSoundsEnabled(enabled: Boolean) = update { it.copy(soundsEnabled = enabled) }

        override suspend fun setOnboardingCompleted(completed: Boolean) =
            update { it.copy(onboardingCompleted = completed) }

        override suspend fun setAnalyticsConsent(granted: Boolean) = update { it.copy(analyticsConsent = granted) }

        override suspend fun setRouteFilter(filter: ListFilter) = update { it.copy(routeFilter = filter.toStored()) }

        override suspend fun setProductFilter(filter: ListFilter) =
            update { it.copy(productFilter = filter.toStored()) }

        private suspend fun update(change: (StoredSettings) -> StoredSettings) {
            store.updateData { change(it) }
        }
    }
