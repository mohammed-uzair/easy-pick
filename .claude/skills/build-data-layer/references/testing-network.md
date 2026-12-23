# Network tests

## Contents
- What the tests cover
- The test file

## What the tests cover
One test per row of the error table. A short read timeout keeps the timeout test fast. The broken body test calls `safeApiCall` directly, because Retrofit buffers error bodies and MockWebServer can't reach that guard.

## The test file
`core/network/src/test/kotlin/com/mohammeduzair/easypick/core/network/RetrofitDepotDataSourceTest.kt`
```kotlin
package com.mohammeduzair.easypick.core.network

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.model.Depot
import com.mohammeduzair.easypick.core.network.di.createRetrofit
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.SocketEffect
import mockwebserver3.junit4.MockWebServerRule
import okhttp3.MediaType
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okio.Buffer
import okio.BufferedSource
import okio.Source
import okio.Timeout
import okio.buffer
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import retrofit2.create
import java.io.IOException
import java.time.Duration

class RetrofitDepotDataSourceTest {
    @get:Rule
    val rule = MockWebServerRule()

    private val json = Json { ignoreUnknownKeys = true }
    private val source by lazy {
        val client = OkHttpClient.Builder().readTimeout(Duration.ofMillis(200)).build()
        RetrofitDepotDataSource(createRetrofit(rule.server.url("/").toString(), client, json).create(), json)
    }

    @Test
    fun `depots are mapped and unknown fields ignored`() =
        runTest {
            rule.server.enqueue(MockResponse(body = """[{"code":"101","name":"North Gate","extra":1}]"""))

            assertThat(source.depots()).isEqualTo(Outcome.Success(listOf(Depot("101", "North Gate"))))
            assertThat(rule.server.takeRequest().target).isEqualTo("/v1/depots")
        }

    @Test
    fun `problem body becomes its error code`() =
        runTest {
            rule.server.enqueue(MockResponse(code = 409, body = """{"code":"DEPOT_CLOSED"}"""))

            assertThat(source.select("101")).isEqualTo(Outcome.Failure(AppError.Api(ApiErrorCode.DEPOT_CLOSED)))
        }

    @Test
    fun `refused request with an unreadable body becomes unknown`() =
        runTest {
            rule.server.enqueue(MockResponse(code = 404, body = "<html>"))

            assertThat(source.depots()).isEqualTo(Outcome.Failure(AppError.Api(ApiErrorCode.UNKNOWN)))
        }

    @Test
    fun `every server error becomes server failure, whatever the body says`() =
        runTest {
            rule.server.enqueue(MockResponse(code = 500, body = """{"code":"DEPOT_CLOSED"}"""))
            rule.server.enqueue(MockResponse(code = 502, body = "<html>"))

            assertThat(source.depots()).isEqualTo(Outcome.Failure(AppError.ServerFailure))
            assertThat(source.depots()).isEqualTo(Outcome.Failure(AppError.ServerFailure))
        }

    @Test
    fun `error body that fails while being read does not escape`() =
        runTest {
            val broken =
                object : ResponseBody() {
                    override fun contentType(): MediaType? = null

                    override fun contentLength(): Long = -1

                    override fun source(): BufferedSource =
                        object : Source {
                            override fun read(
                                sink: Buffer,
                                byteCount: Long,
                            ): Long = throw IOException("connection reset")

                            override fun timeout(): Timeout = Timeout.NONE

                            override fun close() = Unit
                        }.buffer()
                }

            val outcome = safeApiCall<Unit>(json) { throw HttpException(Response.error<Unit>(409, broken)) }

            assertThat(outcome).isEqualTo(Outcome.Failure(AppError.Api(ApiErrorCode.UNKNOWN)))
        }

    @Test
    fun `success body that does not parse becomes unexpected`() =
        runTest {
            rule.server.enqueue(MockResponse(body = """[{"code":"101"}]"""))

            val outcome = source.depots()

            assertThat((outcome as Outcome.Failure).error).isInstanceOf(AppError.Unexpected::class.java)
        }

    @Test
    fun `silent server becomes a timeout, not offline`() =
        runTest {
            rule.server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())

            assertThat(source.depots()).isEqualTo(Outcome.Failure(AppError.Timeout))
        }

    @Test
    fun `lost connection becomes offline`() =
        runTest {
            rule.server.close()

            assertThat(source.depots()).isEqualTo(Outcome.Failure(AppError.Offline))
        }
}
```
