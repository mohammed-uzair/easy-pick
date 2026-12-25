package com.mohammeduzair.easypick.core.network.di

import android.content.Context
import com.mohammeduzair.easypick.core.network.BuildConfig
import com.mohammeduzair.easypick.core.network.HeadersInterceptor
import com.mohammeduzair.easypick.core.network.InstallationTokenInterceptor
import com.mohammeduzair.easypick.core.network.LocalWriteInterceptor
import com.mohammeduzair.easypick.core.network.PickRemoteDataSource
import com.mohammeduzair.easypick.core.network.PicksApi
import com.mohammeduzair.easypick.core.network.RetrofitPickDataSource
import com.mohammeduzair.easypick.core.network.RetrofitRouteDataSource
import com.mohammeduzair.easypick.core.network.RetrofitStatisticsDataSource
import com.mohammeduzair.easypick.core.network.RetrofitTicketDataSource
import com.mohammeduzair.easypick.core.network.RouteRemoteDataSource
import com.mohammeduzair.easypick.core.network.RoutesApi
import com.mohammeduzair.easypick.core.network.StatisticsApi
import com.mohammeduzair.easypick.core.network.StatisticsRemoteDataSource
import com.mohammeduzair.easypick.core.network.TicketRemoteDataSource
import com.mohammeduzair.easypick.core.network.TicketsApi
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
internal annotation class AppVersion

@Module
@InstallIn(SingletonComponent::class)
internal object NetworkModule {
    @Provides
    @Singleton
    fun json(): Json = createJson()

    @Provides
    @AppVersion
    fun appVersion(
        @ApplicationContext context: Context,
    ): String =
        context.packageManager
            .getPackageInfo(context.packageName, 0)
            .versionName
            .orEmpty()

    @Provides
    @Singleton
    fun client(
        @AppVersion appVersion: String,
        token: InstallationTokenInterceptor,
        localWrites: LocalWriteInterceptor,
    ): OkHttpClient {
        val level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.HEADERS else HttpLoggingInterceptor.Level.NONE
        return createClient(HeadersInterceptor(appVersion), token, createLogging(level), localWrites)
    }

    @Provides
    @Singleton
    fun retrofit(
        @BaseUrl baseUrl: String,
        client: OkHttpClient,
        json: Json,
    ): Retrofit = createRetrofit(baseUrl, client, json)
}

@Module
@InstallIn(SingletonComponent::class)
internal object ApiModule {
    @Provides
    fun routesApi(retrofit: Retrofit): RoutesApi = retrofit.create()

    @Provides
    fun picksApi(retrofit: Retrofit): PicksApi = retrofit.create()

    @Provides
    fun statisticsApi(retrofit: Retrofit): StatisticsApi = retrofit.create()

    @Provides
    fun ticketsApi(retrofit: Retrofit): TicketsApi = retrofit.create()
}

@Module
@InstallIn(SingletonComponent::class)
internal interface DataSourceModule {
    @Binds
    fun routes(source: RetrofitRouteDataSource): RouteRemoteDataSource

    @Binds
    fun picks(source: RetrofitPickDataSource): PickRemoteDataSource

    @Binds
    fun statistics(source: RetrofitStatisticsDataSource): StatisticsRemoteDataSource

    @Binds
    fun tickets(source: RetrofitTicketDataSource): TicketRemoteDataSource
}

internal fun createJson(): Json =
    Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

/** The interceptors run in this order; the one that answers writes comes last, so the others see every request. */
internal fun createClient(
    headers: Interceptor,
    token: Interceptor,
    logging: Interceptor,
    localWrites: Interceptor,
): OkHttpClient =
    OkHttpClient
        .Builder()
        .addInterceptor(headers)
        .addInterceptor(token)
        .addInterceptor(logging)
        .addInterceptor(localWrites)
        .build()

internal fun createLogging(
    level: HttpLoggingInterceptor.Level,
    logger: HttpLoggingInterceptor.Logger = HttpLoggingInterceptor.Logger.DEFAULT,
): HttpLoggingInterceptor =
    HttpLoggingInterceptor(logger).also {
        it.level = level
        it.redactHeader("Authorization")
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
