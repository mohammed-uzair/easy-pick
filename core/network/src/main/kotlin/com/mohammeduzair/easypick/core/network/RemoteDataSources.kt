package com.mohammeduzair.easypick.core.network

import com.mohammeduzair.easypick.core.network.di.createJson
import com.mohammeduzair.easypick.core.network.di.createRetrofit
import okhttp3.OkHttpClient
import retrofit2.create
import kotlin.time.Duration
import kotlin.time.toJavaDuration

/** The remote sources over HTTP, writes included, for tests of other modules, which have no Hilt graph. */
class RemoteDataSources(
    baseUrl: String,
    appVersion: String,
    readTimeout: Duration,
) {
    private val json = createJson()
    private val retrofit =
        createRetrofit(
            baseUrl,
            OkHttpClient
                .Builder()
                .addInterceptor(HeadersInterceptor(appVersion))
                .readTimeout(readTimeout.toJavaDuration())
                .build(),
            json,
        )

    val routes: RouteRemoteDataSource = RetrofitRouteDataSource(retrofit.create(), json)
    val picks: PickRemoteDataSource = RetrofitPickDataSource(retrofit.create(), json)
    val statistics: StatisticsRemoteDataSource = RetrofitStatisticsDataSource(retrofit.create(), json)
    val tickets: TicketRemoteDataSource = RetrofitTicketDataSource(retrofit.create(), json, appVersion)
}
