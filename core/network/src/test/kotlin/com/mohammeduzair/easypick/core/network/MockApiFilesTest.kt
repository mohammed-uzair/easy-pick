package com.mohammeduzair.easypick.core.network

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.mockapi.MockApi
import com.mohammeduzair.easypick.core.network.di.createJson
import com.mohammeduzair.easypick.core.network.di.createRetrofit
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Test
import retrofit2.create
import java.io.File
import java.time.LocalDate

/** Gradle runs the tests in the module folder. */
private val mockApi = File("../../mock-api/v1")

class MockApiFilesTest {
    private val api = MockApi()
    private val date = LocalDate.of(2026, 12, 23)

    @After
    fun stop() = api.close()

    @Test
    fun `every read path is a file of the static API`() =
        runTest {
            val paths = mutableListOf<String>()
            val record =
                Interceptor {
                    paths +=
                        it
                            .request()
                            .url.encodedPath
                            .removePrefix("/v1/")
                    it.proceed(it.request())
                }
            val json = createJson()
            val client = OkHttpClient.Builder().addInterceptor(record).build()
            val retrofit = createRetrofit(api.baseUrl, client, json)
            val routesApi: RoutesApi = retrofit.create()
            val routes = RetrofitRouteDataSource(routesApi, json)
            val picks = RetrofitPickDataSource(retrofit.create(), json)
            val statistics = RetrofitStatisticsDataSource(retrofit.create(), json)

            val outcomes =
                listOf(
                    safeApiCall(json) { routesApi.health() },
                    routes.routes("101", date, null),
                    routes.statuses("101", date),
                    routes.route("101", date, 129),
                    statistics.papersSaved("101", date, date),
                )
            val numbers = (routes.routes("101", date, null) as Outcome.Success).value.map { it.number }
            val products = numbers.map { picks.products("101", date, it) }

            assertThat(numbers).isNotEmpty()
            (outcomes + products).forEach { assertThat(it).isInstanceOf(Outcome.Success::class.java) }
            assertThat(paths).isNotEmpty()
            paths.forEach { assertWithMessage(it).that(mockApi.resolve(it).isFile).isTrue() }
        }
}
