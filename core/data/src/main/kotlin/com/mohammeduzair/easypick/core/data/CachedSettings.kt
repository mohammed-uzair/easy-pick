package com.mohammeduzair.easypick.core.data

import com.mohammeduzair.easypick.core.analytics.AnalyticsConsent
import com.mohammeduzair.easypick.core.common.ApplicationScope
import com.mohammeduzair.easypick.core.datastore.SettingsDataSource
import com.mohammeduzair.easypick.core.model.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** The depot and sales date that calls are made for. */
internal data class WorkDay(
    val depotCode: String,
    val date: LocalDate,
)

/** A sales date that is not set means today. */
internal fun AppSettings.workDay(clock: Clock) = WorkDay(depotCode, salesDate ?: LocalDate.now(clock))

/** The settings, held in memory for the life of the process. Null until they are read. */
@Singleton
internal class CachedSettings
    @Inject
    constructor(
        source: SettingsDataSource,
        @ApplicationScope scope: CoroutineScope,
    ) : AnalyticsConsent {
        val stored: StateFlow<AppSettings?> = source.settings.stateIn(scope, SharingStarted.Eagerly, null)

        override val granted: Flow<Boolean> = stored.filterNotNull().map { it.analyticsConsent }.distinctUntilChanged()

        suspend fun current(): AppSettings = stored.filterNotNull().first()

        suspend fun workDay(clock: Clock): WorkDay = current().workDay(clock)
    }
