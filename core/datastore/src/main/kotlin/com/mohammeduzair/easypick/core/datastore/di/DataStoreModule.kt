package com.mohammeduzair.easypick.core.datastore.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.dataStoreFile
import com.mohammeduzair.easypick.core.common.ApplicationScope
import com.mohammeduzair.easypick.core.common.IoDispatcher
import com.mohammeduzair.easypick.core.datastore.DataStoreSettingsDataSource
import com.mohammeduzair.easypick.core.datastore.DataStoreTokenDataSource
import com.mohammeduzair.easypick.core.datastore.SettingsDataSource
import com.mohammeduzair.easypick.core.datastore.StoredSettings
import com.mohammeduzair.easypick.core.datastore.StoredToken
import com.mohammeduzair.easypick.core.datastore.TokenDataSource
import com.mohammeduzair.easypick.core.datastore.createSettingsStore
import com.mohammeduzair.easypick.core.datastore.createTokenFileStore
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface DataStoreModule {
    @Binds
    fun settingsDataSource(implementation: DataStoreSettingsDataSource): SettingsDataSource

    @Binds
    fun tokenDataSource(implementation: DataStoreTokenDataSource): TokenDataSource

    companion object {
        @Provides
        @Singleton
        fun settingsStore(
            @ApplicationContext context: Context,
            @ApplicationScope applicationScope: CoroutineScope,
            @IoDispatcher ioDispatcher: CoroutineDispatcher,
        ): DataStore<StoredSettings> =
            createSettingsStore(CoroutineScope(applicationScope.coroutineContext + ioDispatcher)) {
                context.dataStoreFile("settings.json")
            }

        @Provides
        @Singleton
        fun tokenStore(
            @ApplicationContext context: Context,
            @ApplicationScope applicationScope: CoroutineScope,
            @IoDispatcher ioDispatcher: CoroutineDispatcher,
        ): DataStore<StoredToken> =
            createTokenFileStore(CoroutineScope(applicationScope.coroutineContext + ioDispatcher)) {
                context.dataStoreFile("installation_token")
            }
    }
}
