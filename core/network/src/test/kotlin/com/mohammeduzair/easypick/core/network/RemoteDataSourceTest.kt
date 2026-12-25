package com.mohammeduzair.easypick.core.network

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.model.DailyPapersSaved
import com.mohammeduzair.easypick.core.model.NewTicket
import com.mohammeduzair.easypick.core.model.PapersSaved
import com.mohammeduzair.easypick.core.model.Pick
import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.model.Route
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import com.mohammeduzair.easypick.core.model.TicketNumber
import com.mohammeduzair.easypick.core.model.TicketType
import com.mohammeduzair.easypick.core.network.di.createJson
import com.mohammeduzair.easypick.core.network.di.createRetrofit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import mockwebserver3.MockResponse
import mockwebserver3.SocketEffect
import mockwebserver3.junit4.MockWebServerRule
import okhttp3.MediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.ResponseBody
import okio.Buffer
import okio.BufferedSource
import okio.Source
import okio.Timeout
import okio.buffer
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import retrofit2.create
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.toJavaDuration

private val DATE: LocalDate = LocalDate(2026, 12, 23)

private const val ROUTE =
    """{"number":129,"name":"Sunrise","nameArabic":"شروق","groups":["BAKERY","NON_IPNC"],""" +
        """"status":"NOT_SERVED","lock":"HELD_BY_OTHER","productCount":40,"extra":1}"""

private const val PRODUCT =
    """"number":1701,"name":"Milk","groups":["DAIRY"],"unitsPerCrate":12,"barcode":"2000000017013",""" +
        """"truckStock":{"crates":2,"pieces":4},"freshLoad":{"crates":6,"pieces":0},""" +
        """"totalStock":{"crates":8,"pieces":4}"""

private class Sources(
    baseUrl: String,
) {
    val json = createJson()
    private val retrofit =
        createRetrofit(baseUrl, OkHttpClient.Builder().readTimeout(200.milliseconds.toJavaDuration()).build(), json)
    val routes = RetrofitRouteDataSource(retrofit.create(), json)
    val picks = RetrofitPickDataSource(retrofit.create(), json)
    val statistics = RetrofitStatisticsDataSource(retrofit.create(), json)
    val tickets = RetrofitTicketDataSource(retrofit.create(), json, "2.0.0")
}

/** One endpoint: what the server answers and what the caller then gets. */
private class Endpoint(
    val name: String,
    val body: String,
    val expected: Any,
    val call: suspend Sources.() -> Outcome<Any>,
    val code: Int = 200,
)

private val route =
    Route(
        number = 129,
        name = "Sunrise",
        nameArabic = "شروق",
        groups = setOf(ProductGroup.BAKERY, ProductGroup.NON_IPNC),
        status = RouteStatus.NOT_SERVED,
        lock = RouteLock.HELD_BY_OTHER,
        productCount = 40,
    )

private val product =
    Product(
        number = 1701,
        name = "Milk",
        nameArabic = null,
        barcode = "2000000017013",
        groups = setOf(ProductGroup.DAIRY),
        unitsPerCrate = 12,
        truckStock = Quantity(2, 4),
        freshLoad = Quantity(6, 0),
        totalStock = Quantity(8, 4),
        pick = Pick(Quantity(3, 0), PickStatus.PARTIALLY_PICKED, sent = true),
    )

private val endpoints =
    listOf(
        Endpoint("routes", """{"routes":[$ROUTE]}""", listOf(route), { routes.routes("101", DATE, null) }),
        Endpoint(
            "statuses",
            """{"statuses":[{"number":129,"status":"SERVED","lock":"FREE"}]}""",
            listOf(RouteState(129, RouteStatus.SERVED, RouteLock.FREE)),
            { routes.statuses("101", DATE) },
        ),
        Endpoint("route", ROUTE, route, { routes.route("101", DATE, 129) }),
        Endpoint("lock", ROUTE, route, { picks.lock("101", DATE, 129) }),
        Endpoint("unlock", "", Unit, { picks.unlock("101", DATE, 129) }, code = 204),
        Endpoint(
            "products",
            """{"routeNumber":129,"products":[{$PRODUCT,"picked":{"crates":3,"pieces":0}}]}""",
            listOf(product),
            { picks.products("101", DATE, 129) },
        ),
        Endpoint(
            "picks",
            """{"routeNumber":129,"status":"SERVED","pickedCount":1,"productCount":1,"submittedAt":"x"}""",
            RouteStatus.SERVED,
            { picks.submit("101", DATE, 129, mapOf(1701 to Quantity(6, 0))) },
        ),
        Endpoint(
            "papers saved",
            """{"total":7,"days":[{"date":"2026-12-23","sheets":7}]}""",
            PapersSaved(7, listOf(DailyPapersSaved(DATE, 7))),
            { statistics.papersSaved("101", DATE, DATE) },
        ),
        Endpoint(
            "ticket",
            """{"ticketNumber":"TCK-1"}""",
            TicketNumber("TCK-1"),
            { tickets.create(NewTicket(TicketType.BUG, "Broken", emptyList(), "key"), emptyList()) },
            code = 201,
        ),
    )

class RemoteDataSourceTest {
    @get:Rule
    val rule = MockWebServerRule()

    private val sources by lazy { Sources(rule.server.url("/").toString()) }

    private suspend fun answers(
        response: MockResponse,
        check: (Endpoint, Outcome<Any>) -> Unit,
    ) {
        endpoints.forEach { endpoint ->
            rule.server.enqueue(response)
            check(endpoint, endpoint.call(sources))
        }
    }

    private suspend fun allFail(
        response: MockResponse,
        error: AppError,
    ) = answers(response) { endpoint, outcome ->
        assertWithMessage(endpoint.name).that(outcome).isEqualTo(Outcome.Failure(error))
    }

    @Test
    fun `every endpoint maps its success answer`() =
        runTest {
            endpoints.forEach { endpoint ->
                rule.server.enqueue(MockResponse(code = endpoint.code, body = endpoint.body))

                val outcome = endpoint.call(sources)

                assertWithMessage(endpoint.name).that(outcome).isEqualTo(Outcome.Success(endpoint.expected))
            }
        }

    @Test
    fun `a problem body becomes its error code on every endpoint`() =
        runTest {
            allFail(
                MockResponse(code = 409, body = """{"code":"ROUTE_LOCKED","status":409}"""),
                AppError.Api(ApiErrorCode.ROUTE_LOCKED),
            )
        }

    @Test
    fun `each refusal of the API contract keeps its code`() =
        runTest {
            val contract =
                listOf(
                    400 to ApiErrorCode.INVALID_REQUEST,
                    404 to ApiErrorCode.ROUTE_NOT_FOUND,
                    404 to ApiErrorCode.DEPOT_NOT_FOUND,
                    409 to ApiErrorCode.ROUTE_LOCKED,
                    409 to ApiErrorCode.ROUTE_ALREADY_SERVED,
                    409 to ApiErrorCode.LOCK_REQUIRED,
                    422 to ApiErrorCode.NOTHING_PICKED,
                    422 to ApiErrorCode.UNKNOWN_PRODUCT,
                )

            contract.forEach { (status, code) ->
                rule.server.enqueue(MockResponse(code = status, body = """{"code":"${code.name}"}"""))

                assertThat(sources.picks.lock("101", DATE, 129)).isEqualTo(Outcome.Failure(AppError.Api(code)))
            }
        }

    @Test
    fun `an unreadable error body becomes unknown on every endpoint`() =
        runTest {
            allFail(MockResponse(code = 404, body = "404: Not Found"), AppError.Api(ApiErrorCode.UNKNOWN))
        }

    @Test
    fun `an error code this version does not know becomes unknown`() =
        runTest {
            allFail(MockResponse(code = 400, body = """{"code":"NEW_CODE"}"""), AppError.Api(ApiErrorCode.UNKNOWN))
        }

    @Test
    fun `every server error becomes server failure, whatever the body says`() =
        runTest {
            allFail(MockResponse(code = 500, body = """{"code":"ROUTE_LOCKED"}"""), AppError.ServerFailure)
            allFail(MockResponse(code = 503, body = "<html>"), AppError.ServerFailure)
        }

    @Test
    fun `a request timeout or a rate limit becomes server failure, so it is tried again`() =
        runTest {
            // Without a wait in Retry-After, OkHttp sends a request again by itself after a 408.
            val timedOut =
                MockResponse
                    .Builder()
                    .code(408)
                    .addHeader("Retry-After", "1")
                    .build()

            allFail(timedOut, AppError.ServerFailure)
            allFail(MockResponse(code = 429, body = """{"code":"ROUTE_LOCKED"}"""), AppError.ServerFailure)
        }

    @Test
    fun `a success body that does not parse becomes unexpected`() =
        runTest {
            answers(MockResponse(body = "<html>")) { endpoint, outcome ->
                // Removing a lock reads no body.
                if (endpoint.name != "unlock") {
                    assertWithMessage(endpoint.name)
                        .that((outcome as Outcome.Failure).error)
                        .isInstanceOf(AppError.Unexpected::class.java)
                }
            }
        }

    @Test
    fun `a silent server becomes a timeout, not offline`() =
        runTest {
            allFail(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build(), AppError.Timeout)
        }

    @Test
    fun `a closed server becomes offline`() =
        runTest {
            val sources = sources
            rule.server.close()

            endpoints.forEach { endpoint ->
                assertWithMessage(endpoint.name)
                    .that(endpoint.call(sources))
                    .isEqualTo(Outcome.Failure(AppError.Offline))
            }
        }

    @Test
    fun `an error body that fails while being read does not escape`() =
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

            val outcome = safeApiCall<Unit>(createJson()) { throw HttpException(Response.error<Unit>(409, broken)) }

            assertThat(outcome).isEqualTo(Outcome.Failure(AppError.Api(ApiErrorCode.UNKNOWN)))
        }

    @Test
    fun `cancellation is passed on`() {
        assertThrows(CancellationException::class.java) {
            runTest { safeApiCall<Unit>(createJson()) { throw CancellationException("stop") } }
        }
    }

    @Test
    fun `depot, date and group reach the server unchanged`() =
        runTest {
            rule.server.enqueue(MockResponse(body = """{"routes":[]}"""))
            rule.server.enqueue(MockResponse(body = """{"total":0,"days":[]}"""))

            sources.routes.routes("205", DATE, ProductGroup.DAIRY)
            sources.statistics.papersSaved("205", DATE.minus(7, DateTimeUnit.DAY), DATE)

            assertThat(rule.server.takeRequest().target)
                .isEqualTo("/depots/205/routes?date=2026-12-23&group=DAIRY")
            assertThat(rule.server.takeRequest().target)
                .isEqualTo("/depots/205/statistics/papers-saved?from=2026-12-16&to=2026-12-23")
        }

    @Test
    fun `every call uses its method and path of the API`() =
        runTest {
            val sent =
                endpoints.map { endpoint ->
                    rule.server.enqueue(MockResponse(code = 500))
                    endpoint.call(sources)
                    val request = rule.server.takeRequest()
                    "${request.method} ${request.url.encodedPath}"
                }

            assertThat(sent)
                .containsExactly(
                    "GET /depots/101/routes",
                    "GET /depots/101/route-statuses",
                    "GET /depots/101/routes/129",
                    "PUT /depots/101/routes/129/lock",
                    "DELETE /depots/101/routes/129/lock",
                    "GET /depots/101/routes/129/products",
                    "PUT /depots/101/routes/129/picks",
                    "GET /depots/101/statistics/papers-saved",
                    "POST /tickets",
                ).inOrder()
        }

    @Test
    fun `an installation is registered with a post below the base address`() {
        val noToken =
            object : TokenStore {
                override suspend fun read(): String? = null

                override suspend fun write(token: String?) = Unit
            }
        val baseUrl = rule.server.url("/v1/")
        val client =
            OkHttpClient
                .Builder()
                .addInterceptor(InstallationTokenInterceptor(noToken, createJson(), baseUrl.toString()))
                .build()
        // A server error ends the call after the registration.
        rule.server.enqueue(MockResponse(code = 500))

        client.newCall(Request.Builder().url(baseUrl).build()).execute().close()

        val request = rule.server.takeRequest()
        assertThat("${request.method} ${request.url.encodedPath}").isEqualTo("POST /v1/installations")
    }

    @Test
    fun `picks are sent by product number`() =
        runTest {
            rule.server.enqueue(MockResponse(code = 500))

            sources.picks.submit("101", DATE, 129, mapOf(1701 to Quantity(6, 2)))

            assertThat(
                rule.server
                    .takeRequest()
                    .body
                    ?.utf8(),
            ).isEqualTo("""{"picks":[{"productNumber":1701,"crates":6,"pieces":2}]}""")
        }

    @Test
    fun `a ticket is sent as JSON with its files`() =
        runTest {
            rule.server.enqueue(MockResponse(code = 500))
            val file = TicketFile("screen.png", "image/png", "pixels".encodeToByteArray())

            sources.tickets.create(
                NewTicket(TicketType.UI_FIX, "Overlap", listOf("content://a"), "key-1"),
                listOf(file),
            )

            val request = rule.server.takeRequest()
            assertThat(request.headers["Content-Type"]).startsWith("multipart/form-data")
            assertThat(request.headers["Idempotency-Key"]).isEqualTo("key-1")
            val sent = request.body?.utf8()
            assertThat(sent).contains("""{"type":"UI_FIX","description":"Overlap","appVersion":"2.0.0"}""")
            assertThat(sent).contains("""name="files"; filename="screen.png"""")
            assertThat(sent).contains("Content-Type: image/png")
            assertThat(sent).contains("pixels")
        }

    @Test
    fun `unknown enum values do not break an answer`() =
        runTest {
            rule.server.enqueue(
                MockResponse(
                    body =
                        """{"routes":[{"number":1,"name":"A","groups":["FROZEN","DAIRY"],""" +
                            """"status":"PAUSED","lock":"SHARED","productCount":1}]}""",
                ),
            )

            val outcome = sources.routes.routes("101", DATE, null)

            val expected =
                Route(1, "A", null, setOf(ProductGroup.DAIRY), RouteStatus.SERVING, RouteLock.HELD_BY_OTHER, 1)
            assertThat(outcome).isEqualTo(Outcome.Success(listOf(expected)))
        }

    @Test
    fun `an unknown status after a submit keeps the route open for another visit`() =
        runTest {
            rule.server.enqueue(
                MockResponse(
                    body = """{"routeNumber":1,"status":"NEW","pickedCount":1,"productCount":1,"submittedAt":"x"}""",
                ),
            )

            val outcome = sources.picks.submit("101", DATE, 1, emptyMap())

            assertThat(outcome).isEqualTo(Outcome.Success(RouteStatus.PARTIALLY_SERVED))
        }

    @Test
    fun `a product the server has no pick for is untouched`() =
        runTest {
            rule.server.enqueue(MockResponse(body = """{"routeNumber":129,"products":[{$PRODUCT,"picked":null}]}"""))

            val outcome = sources.picks.products("101", DATE, 129)

            assertThat(outcome).isEqualTo(Outcome.Success(listOf(product.copy(pick = null))))
        }
}
