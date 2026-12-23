package com.mohammeduzair.easypick.core.data

import com.mohammeduzair.easypick.core.database.WorkDao
import com.mohammeduzair.easypick.core.datastore.SettingsDataSource
import com.mohammeduzair.easypick.core.domain.SettingsRepository
import com.mohammeduzair.easypick.core.domain.WorkDayResult
import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.ThemeSetting
import com.mohammeduzair.easypick.core.network.PickRemoteDataSource
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject

internal class DefaultSettingsRepository
    @Inject
    constructor(
        private val source: SettingsDataSource,
        private val cached: CachedSettings,
        private val work: WorkDao,
        private val remote: PickRemoteDataSource,
        private val scheduler: SubmissionScheduler,
        private val guard: WorkDayGuard,
    ) : SettingsRepository {
        private val workDayChange = Mutex()

        override val settings: Flow<AppSettings> = cached.stored.filterNotNull()

        override suspend fun setWorkDay(
            depotCode: String,
            salesDate: LocalDate?,
            discardPicks: Boolean,
        ): WorkDayResult =
            workDayChange.withLock {
                val previous = guard.current()
                val isNewDay = previous != guard.dayOf(depotCode, salesDate)
                if (isNewDay && !discardPicks && work.hasUnsentPicks()) {
                    WorkDayResult.PICKS_WAITING
                } else {
                    // Stopping halfway would leave submissions waiting with their work cancelled.
                    withContext(NonCancellable) {
                        if (isNewDay) release(previous)
                        guard.change {
                            // A pick can be saved while the locks are being freed, so it is asked again.
                            if (isNewDay && !discardPicks && work.hasUnsentPicks()) {
                                WorkDayResult.PICKS_WAITING
                            } else {
                                if (isNewDay) work.clearWorkDay()
                                save(depotCode, salesDate)
                                WorkDayResult.CHANGED
                            }
                        }
                    }
                }
            }

        private suspend fun save(
            depotCode: String,
            salesDate: LocalDate?,
        ) {
            source.setWorkDay(depotCode, salesDate)
            // Calls read the settings in memory, so the change has to be there before this returns.
            cached.stored.first { it?.depotCode == depotCode && it.salesDate == salesDate }
        }

        override suspend fun setRouteGroup(group: ProductGroup?) = source.setRouteGroup(group)

        override suspend fun setTheme(theme: ThemeSetting) = source.setTheme(theme)

        override suspend fun setSoundsEnabled(enabled: Boolean) = source.setSoundsEnabled(enabled)

        override suspend fun setOnboardingCompleted(completed: Boolean) = source.setOnboardingCompleted(completed)

        override suspend fun setAnalyticsConsent(granted: Boolean) = source.setAnalyticsConsent(granted)

        override suspend fun setRouteFilter(filter: ListFilter) = source.setRouteFilter(filter)

        override suspend fun setProductFilter(filter: ListFilter) = source.setProductFilter(filter)

        /** Stops the submissions of [day] and frees its locks. A lock that can't be freed now is left. */
        private suspend fun release(day: WorkDay) {
            val routes = work.routeNumbersInUse()
            // All are stopped before the first request, which may take long without a network.
            routes.forEach(scheduler::cancel)
            routes.forEach { remote.unlock(day.depotCode, day.date, it) }
        }
    }
