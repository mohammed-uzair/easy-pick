package com.mohammeduzair.easypick.core.network.di

import com.mohammeduzair.easypick.core.network.DepotRemoteDataSource
import com.mohammeduzair.easypick.core.network.DepotsApi
import com.mohammeduzair.easypick.core.network.RetrofitDepotDataSource
import dagger.Binds
import dagger.BindsOptionalOf
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create
import java.util.Optional
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlin.jvm.optionals.getOrNull

/** Bound by the demo flavor only. It answers every request, so nothing leaves the device. */
@Qualifier
annotation class FakeBackend

@Module
@InstallIn(SingletonComponent::class)
internal interface NetworkModule {
    @BindsOptionalOf
    @FakeBackend
    fun fakeBackend(): Interceptor

    @Binds
    fun depots(source: RetrofitDepotDataSource): DepotRemoteDataSource

    companion object {
        @Provides
        @Singleton
        fun json(): Json =
            Json {
                ignoreUnknownKeys = true
                explicitNulls = false
            }

        @Provides
        @Singleton
        fun client(
            @FakeBackend fakeBackend: Optional<Interceptor>,
        ): OkHttpClient =
            OkHttpClient
                .Builder()
                .apply { fakeBackend.getOrNull()?.let(::addInterceptor) } // last, so real interceptors run first
                .build()

        @Provides
        @Singleton
        fun retrofit(
            client: OkHttpClient,
            json: Json,
        ): Retrofit = createRetrofit("https://demo.invalid/", client, json)

        @Provides
        fun depotsApi(retrofit: Retrofit): DepotsApi = retrofit.create()
    }
}

internal fun createRetrofit(
    baseUrl: String,
    client: OkHttpClient,
    json: Json,
): Retrofit =
    Retrofit
        .Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
