package com.mohammeduzair.easypick.core.network

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.network.di.createJson
import com.mohammeduzair.easypick.core.network.di.createRetrofit
import kotlinx.coroutines.test.runTest
import mockwebserver3.junit4.MockWebServerRule
import okhttp3.OkHttpClient
import org.junit.Rule
import org.junit.Test
import retrofit2.create
import java.time.LocalDate

class MockApiFilesTest {
    @get:Rule
    val rule = MockWebServerRule()

    private val date = LocalDate.of(2026, 12, 23)

    @Test
    fun `every read path is a file of the static API and that file parses`() =
        runTest {
            val server = MockApiServer()
            rule.server.dispatcher = server
            val json = createJson()
            val retrofit = createRetrofit(rule.server.url("/").toString(), OkHttpClient(), json)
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
            server.requests.forEach {
                val path = it.url.encodedPath.removePrefix("/")
                assertWithMessage(path).that(mockApi.resolve(path).isFile).isTrue()
            }
        }
}
