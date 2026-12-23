package com.mohammeduzair.easypick.core.database.di

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.mohammeduzair.easypick.core.database.DepotDao
import com.mohammeduzair.easypick.core.database.DepotSelectionDao
import com.mohammeduzair.easypick.core.database.EasyPickDatabase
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
    fun depotDao(database: EasyPickDatabase): DepotDao = database.depotDao()

    @Provides
    fun depotSelectionDao(database: EasyPickDatabase): DepotSelectionDao = database.depotSelectionDao()
}
