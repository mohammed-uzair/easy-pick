package com.mohammeduzair.easypick.core.network

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.model.NewTicket
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import com.mohammeduzair.easypick.core.model.TicketNumber
import com.mohammeduzair.easypick.core.model.TicketType
import com.mohammeduzair.easypick.core.network.di.createClient
import com.mohammeduzair.easypick.core.network.di.createJson
import com.mohammeduzair.easypick.core.network.di.createRetrofit
import com.mohammeduzair.easypick.core.network.dto.RouteStatusDto
import com.mohammeduzair.easypick.core.network.dto.SubmitResultDto
import com.mohammeduzair.easypick.core.testclock.TestClock
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest
import mockwebserver3.SocketEffect
import mockwebserver3.junit4.MockWebServerRule
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Rule
import org.junit.Test
import retrofit2.create
import java.io.File
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlin.time.toJavaDuration

private const val ROUTE_129 = "depots/101/routes/129"

/** Gradle runs the tests in the module folder. */
private val mockApi = File("../../mock-api/v1")

/** Serves the static API files as GitHub does: query ignored, missing file is a plain 404. */
private class MockApiServer(
    private val replaced: Map<String, MockResponse> = emptyMap(),
) : Dispatcher() {
    val requests = mutableListOf<RecordedRequest>()

    override fun dispatch(request: RecordedRequest): MockResponse {
        requests += request
        val path = request.url.encodedPath.removePrefix("/")
        val file = File(mockApi, path)
        return replaced[path]
            ?: if (file.isFile) {
                MockResponse(
                    body = file.readText(),
                )
            } else {
                MockResponse(code = 404, body = "404: Not Found")
            }
    }
}

class LocalWriteInterceptorTest {
    @get:Rule
    val rule = MockWebServerRule()

    private val date = LocalDate(2026, 12, 23)
    private val json = createJson()
    private val clock = TestClock(Instant.parse("2026-12-23T10:42:00Z"))
    private var server = MockApiServer()

    private val client by lazy {
        val passOn = Interceptor { it.proceed(it.request()) }
        createClient(HeadersInterceptor("2.0.0"), passOn, passOn, LocalWriteInterceptor(json, clock))
            .newBuilder()
            .readTimeout(200.milliseconds.toJavaDuration())
            .build()
    }
    private val retrofit by lazy { createRetrofit(rule.server.url("/").toString(), client, json) }
    private val picks by lazy { RetrofitPickDataSource(retrofit.create(), json) }
    private val tickets by lazy { RetrofitTicketDataSource(retrofit.create(), json, "2.0.0") }

    private fun serve(replaced: Map<String, MockResponse> = emptyMap()) {
        server = MockApiServer(replaced)
        rule.server.dispatcher = server
    }

    private fun requested() = server.requests.map { "${it.method} ${it.url.encodedPath}" }

    private suspend fun products(): List<Product> =
        (picks.products("101", date, 129) as Outcome.Success).value.also { server.requests.clear() }

    private suspend fun submit(picked: Map<Int, Quantity>) = picks.submit("101", date, 129, picked)

    private fun send(
        method: String,
        path: String,
        body: String? = null,
    ) = client
        .newCall(
            Request
                .Builder()
                .url(rule.server.url(path))
                .method(method, body?.toRequestBody("application/json".toMediaType()))
                .build(),
        ).execute()

    @Test
    fun `a lock answers the listed route as served by this device`() =
        runTest {
            serve()

            val route = (picks.lock("101", date, 129) as Outcome.Success).value

            assertThat(route.number).isEqualTo(129)
            assertThat(route.name).isEqualTo("Sunrise Grocery")
            assertThat(route.status).isEqualTo(RouteStatus.SERVING)
            assertThat(route.lock).isEqualTo(RouteLock.HELD_BY_ME)
            assertThat(requested()).containsExactly("GET /depots/101/routes.json")
        }

    @Test
    fun `a lock of a route that is not listed is refused`() =
        runTest {
            serve()

            val outcome = picks.lock("101", date, 999)

            assertThat(outcome).isEqualTo(Outcome.Failure(AppError.Api(ApiErrorCode.ROUTE_NOT_FOUND)))
        }

    @Test
    fun `removing a lock succeeds after reading the health file`() =
        runTest {
            serve()

            assertThat(picks.unlock("101", date, 129)).isEqualTo(Outcome.Success(Unit))
            assertThat(requested()).containsExactly("GET /health.json")
        }

    @Test
    fun `the full fresh load of every product serves the route`() =
        runTest {
            serve()
            val all = products().associate { it.number to it.freshLoad }

            assertThat(submit(all)).isEqualTo(Outcome.Success(RouteStatus.SERVED))
            assertThat(requested()).containsExactly("GET /$ROUTE_129/products.json")
        }

    @Test
    fun `a product that is not sent leaves the route partially served`() =
        runTest {
            serve()
            val all = products().associate { it.number to it.freshLoad }

            val outcome = submit(all - all.keys.first())

            assertThat(outcome).isEqualTo(Outcome.Success(RouteStatus.PARTIALLY_SERVED))
        }

    @Test
    fun `submitting nothing picked is refused`() =
        runTest {
            serve()
            val first = products().first().number
            val refused = Outcome.Failure(AppError.Api(ApiErrorCode.NOTHING_PICKED))

            assertThat(submit(emptyMap())).isEqualTo(refused)
            assertThat(submit(mapOf(first to Quantity(0, 0)))).isEqualTo(refused)
        }

    @Test
    fun `a submit answers the counts and the time of the clock`() =
        runTest {
            serve()
            val all = products()
            val full = all[0]
            val partial = all[1]
            val body =
                """{"picks":[{"productNumber":${full.number},"crates":${full.freshLoad.crates},""" +
                    """"pieces":${full.freshLoad.pieces}},{"productNumber":${partial.number},"crates":0,"pieces":1}]}"""

            val response = send("PUT", "$ROUTE_129/picks.put.json", body)

            assertThat(response.code).isEqualTo(200)
            assertThat(json.decodeFromString<SubmitResultDto>(response.body.string()))
                .isEqualTo(
                    SubmitResultDto(129, RouteStatusDto.PARTIALLY_SERVED, 1, all.size, "2026-12-23T10:42:00Z"),
                )
        }

    @Test
    fun `a ticket answers the number of the ticket file`() =
        runTest {
            serve()

            val outcome = tickets.create(NewTicket(TicketType.BUG, "Broken", emptyList()), emptyList())

            assertThat(outcome).isEqualTo(Outcome.Success(TicketNumber("TCK-20261223-0001")))
            assertThat(requested()).containsExactly("GET /tickets.post.json")
        }

    @Test
    fun `a ticket is answered as created`() {
        serve()

        assertThat(send("POST", "tickets.post.json", "{}").code).isEqualTo(201)
    }

    @Test
    fun `any other write is not allowed and reads nothing`() {
        serve()

        assertThat(send("POST", "$ROUTE_129/picks.put.json", "{}").code).isEqualTo(405)
        assertThat(send("DELETE", "depots/101/routes.json").code).isEqualTo(405)
        assertThat(send("PATCH", "health.json", "{}").code).isEqualTo(405)
        assertThat(requested()).isEmpty()
    }

    @Test
    fun `writes on an unreachable server are offline`() =
        runTest {
            serve()
            picks
            tickets
            rule.server.close()

            writes().forEach { assertThat(it).isEqualTo(Outcome.Failure(AppError.Offline)) }
        }

    @Test
    fun `writes on a silent server time out`() =
        runTest {
            val stall = MockResponse.Builder().onResponseStart(SocketEffect.Stall).build()
            serve(sources.associateWith { stall })

            writes().forEach { assertThat(it).isEqualTo(Outcome.Failure(AppError.Timeout)) }
        }

    @Test
    fun `a failing read is passed on`() =
        runTest {
            serve(sources.associateWith { MockResponse(code = 503) })

            writes().forEach { assertThat(it).isEqualTo(Outcome.Failure(AppError.ServerFailure)) }

            serve(sources.associateWith { MockResponse(code = 404, body = "404: Not Found") })

            writes().forEach { assertThat(it).isEqualTo(Outcome.Failure(AppError.Api(ApiErrorCode.UNKNOWN))) }
        }

    @Test
    fun `a source file that cannot be read as expected fails the call without escaping`() =
        runTest {
            serve(sources.associateWith { MockResponse(body = "<html>") })

            listOf(picks.lock("101", date, 129), submit(mapOf(1 to Quantity(1, 0)))).forEach {
                assertThat((it as Outcome.Failure).error).isInstanceOf(AppError.Unexpected::class.java)
            }
        }

    @Test
    fun `writes never reach the server and reads pass with the app headers`() =
        runTest {
            serve()

            writes()
            products()
            server.requests.clear()
            writes()
            picks.products("101", date, 129)

            assertThat(server.requests.map { it.method }.toSet()).containsExactly("GET")
            server.requests.forEach {
                assertThat(it.headers["X-App-Version"]).isEqualTo("2.0.0")
                assertThat(it.headers["Accept-Language"]).isNotEmpty()
                assertThat(it.headers["X-Device-Id"]).isNull()
            }
        }

    private val sources =
        listOf("depots/101/routes.json", "health.json", "$ROUTE_129/products.json", "tickets.post.json")

    private suspend fun writes(): List<Outcome<Any>> =
        listOf(
            picks.lock("101", date, 129),
            picks.unlock("101", date, 129),
            submit(mapOf(1701 to Quantity(1, 0))),
            tickets.create(NewTicket(TicketType.BUG, "Broken", emptyList()), emptyList()),
        )
}
