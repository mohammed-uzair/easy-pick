package com.mohammeduzair.easypick

import com.mohammeduzair.easypick.core.network.di.BaseUrl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Here, because only the app knows the build type. Its own module, so a test can replace the address. */
@Module
@InstallIn(SingletonComponent::class)
internal object BaseUrlModule {
    @Provides
    @BaseUrl
    fun baseUrl(): String = BuildConfig.API_URL
}
