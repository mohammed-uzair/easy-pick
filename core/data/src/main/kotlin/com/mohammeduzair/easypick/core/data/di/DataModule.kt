package com.mohammeduzair.easypick.core.data.di

import android.content.Context
import androidx.work.WorkManager
import com.mohammeduzair.easypick.core.analytics.AnalyticsConsent
import com.mohammeduzair.easypick.core.data.CachedSettings
import com.mohammeduzair.easypick.core.data.DefaultSettingsRepository
import com.mohammeduzair.easypick.core.data.DefaultStatisticsRepository
import com.mohammeduzair.easypick.core.data.DefaultSubmissionRecovery
import com.mohammeduzair.easypick.core.data.DefaultTicketRepository
import com.mohammeduzair.easypick.core.data.OfflineFirstPickingRepository
import com.mohammeduzair.easypick.core.data.OfflineFirstRouteRepository
import com.mohammeduzair.easypick.core.data.StoredTokenStore
import com.mohammeduzair.easypick.core.data.SubmissionRecovery
import com.mohammeduzair.easypick.core.data.SubmissionScheduler
import com.mohammeduzair.easypick.core.data.WorkManagerSubmissionScheduler
import com.mohammeduzair.easypick.core.domain.PickingRepository
import com.mohammeduzair.easypick.core.domain.RouteRepository
import com.mohammeduzair.easypick.core.domain.SettingsRepository
import com.mohammeduzair.easypick.core.domain.StatisticsRepository
import com.mohammeduzair.easypick.core.domain.TicketRepository
import com.mohammeduzair.easypick.core.network.TokenStore
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface DataModule {
    @Binds
    @Singleton
    fun routeRepository(repository: OfflineFirstRouteRepository): RouteRepository

    @Binds
    @Singleton
    fun pickingRepository(repository: OfflineFirstPickingRepository): PickingRepository

    @Binds
    @Singleton
    fun statisticsRepository(repository: DefaultStatisticsRepository): StatisticsRepository

    @Binds
    @Singleton
    fun ticketRepository(repository: DefaultTicketRepository): TicketRepository

    // One instance, so that two changes of the work day can't run at the same time.
    @Binds
    @Singleton
    fun settingsRepository(repository: DefaultSettingsRepository): SettingsRepository

    @Binds
    fun tokenStore(store: StoredTokenStore): TokenStore

    @Binds
    fun submissionRecovery(recovery: DefaultSubmissionRecovery): SubmissionRecovery

    @Binds
    fun analyticsConsent(settings: CachedSettings): AnalyticsConsent

    @Binds
    fun submissionScheduler(scheduler: WorkManagerSubmissionScheduler): SubmissionScheduler

    companion object {
        @Provides
        fun workManager(
            @ApplicationContext context: Context,
        ): WorkManager = WorkManager.getInstance(context)
    }
}
