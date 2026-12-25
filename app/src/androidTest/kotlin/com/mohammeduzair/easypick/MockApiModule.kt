package com.mohammeduzair.easypick

import com.mohammeduzair.easypick.core.mockapi.MockApi
import com.mohammeduzair.easypick.core.network.di.BaseUrl
import com.mohammeduzair.easypick.core.network.di.BaseUrlModule
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

/** Points the app at a server inside the test process, so the journeys need no network. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [BaseUrlModule::class])
internal object MockApiModule {
    @Provides
    @Singleton
    fun mockApi(): MockApi = MockApi()

    @Provides
    @BaseUrl
    fun baseUrl(api: MockApi): String = api.baseUrl
}
