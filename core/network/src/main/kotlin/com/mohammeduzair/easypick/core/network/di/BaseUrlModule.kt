package com.mohammeduzair.easypick.core.network.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier

private const val GITHUB_MOCK_API = "https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/"

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class BaseUrl

/** Its own public module, so a test can replace the address. */
@Module
@InstallIn(SingletonComponent::class)
object BaseUrlModule {
    @Provides
    @BaseUrl
    fun baseUrl(): String = GITHUB_MOCK_API
}
