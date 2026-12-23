package com.mohammeduzair.easypick.core.database.di

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.mohammeduzair.easypick.core.database.EasyPickDatabase
import com.mohammeduzair.easypick.core.database.PendingSubmissionDao
import com.mohammeduzair.easypick.core.database.PickDao
import com.mohammeduzair.easypick.core.database.ProductDao
import com.mohammeduzair.easypick.core.database.RouteDao
import com.mohammeduzair.easypick.core.database.RouteOverrideDao
import com.mohammeduzair.easypick.core.database.SavedPaperDao
import com.mohammeduzair.easypick.core.database.SubmittedPickDao
import com.mohammeduzair.easypick.core.database.WorkDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object DatabaseModule {
    @Provides
    @Singleton
    fun database(
        @ApplicationContext context: Context,
    ): EasyPickDatabase =
        Room
            .databaseBuilder<EasyPickDatabase>(context, "easypick.db")
            .setDriver(BundledSQLiteDriver())
            .build()

    @Provides
    fun routeDao(database: EasyPickDatabase): RouteDao = database.routeDao()

    @Provides
    fun productDao(database: EasyPickDatabase): ProductDao = database.productDao()

    @Provides
    fun pickDao(database: EasyPickDatabase): PickDao = database.pickDao()

    @Provides
    fun submittedPickDao(database: EasyPickDatabase): SubmittedPickDao = database.submittedPickDao()

    @Provides
    fun routeOverrideDao(database: EasyPickDatabase): RouteOverrideDao = database.routeOverrideDao()

    @Provides
    fun pendingSubmissionDao(database: EasyPickDatabase): PendingSubmissionDao = database.pendingSubmissionDao()

    @Provides
    fun savedPaperDao(database: EasyPickDatabase): SavedPaperDao = database.savedPaperDao()

    @Provides
    fun workDao(database: EasyPickDatabase): WorkDao = database.workDao()
}
