package com.mohammeduzair.easypick.core.data.di

import android.content.Context
import androidx.work.WorkManager
import com.mohammeduzair.easypick.core.data.OfflineFirstDepotRepository
import com.mohammeduzair.easypick.core.data.SelectionScheduler
import com.mohammeduzair.easypick.core.data.WorkManagerSelectionScheduler
import com.mohammeduzair.easypick.core.domain.DepotRepository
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
    fun depotRepository(repository: OfflineFirstDepotRepository): DepotRepository

    @Binds
    fun selectionScheduler(scheduler: WorkManagerSelectionScheduler): SelectionScheduler

    companion object {
        @Provides
        fun workManager(
            @ApplicationContext context: Context,
        ): WorkManager = WorkManager.getInstance(context)
    }
}
