package com.mohammeduzair.easypick.core.network

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.network.di.createJson
import com.mohammeduzair.easypick.core.network.di.createRetrofit
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Test
import retrofit2.create
import java.io.File
import java.net.HttpURLConnection

/** Gradle runs the tests in the module folder. */
private val mockApi = File("../../mock-api/v1")

class MockApiFilesTest {
    private val date = LocalDate(2026, 12, 23)

    @Test
    fun `every file of the start data parses as the answer of its read`() =
        runTest {
            // The test server starts with these files, so each one has to parse as the app reads it.
            val fromFiles =
                Interceptor {
                    val path =
                        it
                            .request()
                            .url.encodedPath
                            .removePrefix("/")
                    val file = mockApi.resolve("$path.json")
                    val content = if (file.isFile) file.readText() else ""
                    Response
                        .Builder()
                        .request(it.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(if (file.isFile) HttpURLConnection.HTTP_OK else HttpURLConnection.HTTP_NOT_FOUND)
                        .message("")
                        .body(content.toResponseBody("application/json".toMediaType()))
                        .build()
                }
            val json = createJson()
            val client = OkHttpClient.Builder().addInterceptor(fromFiles).build()
            val retrofit = createRetrofit("http://localhost/", client, json)
            val routes = RetrofitRouteDataSource(retrofit.create(), json)
            val picks = RetrofitPickDataSource(retrofit.create(), json)
            val statistics = RetrofitStatisticsDataSource(retrofit.create(), json)

            val outcomes =
                listOf(
                    routes.routes("101", date, null),
                    routes.statuses("101", date),
                    routes.route("101", date, 129),
                    statistics.papersSaved("101", date, date),
                )
            val numbers = (routes.routes("101", date, null) as Outcome.Success).value.map { it.number }
            val products = numbers.map { picks.products("101", date, it) }

            assertThat(numbers).isNotEmpty()
            (outcomes + products).forEach { assertThat(it).isInstanceOf(Outcome.Success::class.java) }
        }
}
