package com.mohammeduzair.easypick.core.network

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.mockapi.MockApi
import com.mohammeduzair.easypick.core.model.NewTicket
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.model.Route
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import com.mohammeduzair.easypick.core.model.TicketNumber
import com.mohammeduzair.easypick.core.model.TicketType
import com.mohammeduzair.easypick.core.network.di.createJson
import com.mohammeduzair.easypick.core.network.di.createRetrofit
import com.mohammeduzair.easypick.core.network.dto.HealthDto
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Test
import retrofit2.create

private const val OPEN_ROUTE = 129
private const val PARTLY_SERVED_ROUTE = 152
private const val UNKNOWN_ROUTE = 999

/** The sources against a server that remembers what they send. */
class RemoteSourcesOverMockApiTest {
    private val api = MockApi()
    private val date = LocalDate(2026, 12, 23)
    private val json = createJson()
    private val retrofit = createRetrofit(api.baseUrl, OkHttpClient(), json)
    private val routesApi: RoutesApi = retrofit.create()
    private val routes = RetrofitRouteDataSource(routesApi, json)
    private val picks = RetrofitPickDataSource(retrofit.create(), json)
    private val statistics = RetrofitStatisticsDataSource(retrofit.create(), json)
    private val tickets = RetrofitTicketDataSource(retrofit.create(), json, "2.0.0")

    /** Closing fails the test when a source asked for something the server does not know. */
    @After
    fun stop() = api.close()

    private fun <T> Outcome<T>.value(): T = (this as Outcome.Success).value

    private suspend fun listed(number: Int): Route =
        routes
            .routes("101", date, null)
            .value()
            .single { it.number == number }

    private suspend fun products(): List<Product> = picks.products("101", date, OPEN_ROUTE).value()

    private fun List<Product>.picked() = mapNotNull { product -> product.pick?.let { product.number to it.quantity } }

    private fun refused(code: ApiErrorCode) = Outcome.Failure(AppError.Api(code))

    @Test
    fun `every read returns the data of depot 101`() =
        runTest {
            val health = safeApiCall(json) { routesApi.health() }
            val all = routes.routes("101", date, null).value()
            val statuses = routes.statuses("101", date).value()
            val route = routes.route("101", date, OPEN_ROUTE).value()
            val papers = statistics.papersSaved("101", date, date).value()

            assertThat(health).isEqualTo(Outcome.Success(HealthDto("UP")))
            assertThat(all.map { it.number })
                .containsExactly(105, 110, 114, 129, 134, 140, 143, 152, 167, 196, 211, 236)
                .inOrder()
            assertThat(statuses).isEqualTo(all.map { RouteState(it.number, it.status, it.lock) })
            assertThat(route).isEqualTo(listed(OPEN_ROUTE))
            assertThat(route.name).isEqualTo("Sunrise Grocery")
            assertThat(products()).hasSize(route.productCount)
            assertThat(papers.days).isNotEmpty()
            assertThat(papers.total).isEqualTo(papers.days.sumOf { it.sheets })
        }

    @Test
    fun `a claim shows in the route list and an unlock gives the old status back`() =
        runTest {
            picks.lock("101", date, PARTLY_SERVED_ROUTE).value()
            val claimed = listed(PARTLY_SERVED_ROUTE)

            assertThat(claimed.status).isEqualTo(RouteStatus.SERVING)
            assertThat(claimed.lock).isEqualTo(RouteLock.HELD_BY_ME)

            assertThat(picks.unlock("101", date, PARTLY_SERVED_ROUTE)).isEqualTo(Outcome.Success(Unit))
            val unlocked = listed(PARTLY_SERVED_ROUTE)

            assertThat(unlocked.status).isEqualTo(RouteStatus.PARTIALLY_SERVED)
            assertThat(unlocked.lock).isEqualTo(RouteLock.FREE)
        }

    @Test
    fun `a full submit serves the route and the products carry the picks`() =
        runTest {
            picks.lock("101", date, OPEN_ROUTE).value()
            val all = products().associate { it.number to it.freshLoad }

            val outcome = picks.submit("101", date, OPEN_ROUTE, all)

            assertThat(outcome).isEqualTo(Outcome.Success(RouteStatus.SERVED))
            assertThat(products().picked().toMap()).isEqualTo(all)
        }

    @Test
    fun `a partial submit serves the route partially and the products carry the picks`() =
        runTest {
            picks.lock("101", date, OPEN_ROUTE).value()
            val all = products().associate { it.number to it.freshLoad }
            val some = all - all.keys.first()

            val outcome = picks.submit("101", date, OPEN_ROUTE, some)

            assertThat(outcome).isEqualTo(Outcome.Success(RouteStatus.PARTIALLY_SERVED))
            assertThat(products().picked().toMap()).isEqualTo(some)
        }

    @Test
    fun `refusals keep their error code`() =
        runTest {
            picks.lock("101", date, OPEN_ROUTE).value()

            assertThat(picks.submit("101", date, OPEN_ROUTE, emptyMap()))
                .isEqualTo(refused(ApiErrorCode.NOTHING_PICKED))
            assertThat(picks.submit("101", date, UNKNOWN_ROUTE, mapOf(1701 to Quantity(1, 0))))
                .isEqualTo(refused(ApiErrorCode.ROUTE_NOT_FOUND))
            assertThat(routes.route("101", date, UNKNOWN_ROUTE)).isEqualTo(refused(ApiErrorCode.ROUTE_NOT_FOUND))
            assertThat(routes.routes("999", date, null)).isEqualTo(refused(ApiErrorCode.DEPOT_NOT_FOUND))
        }

    @Test
    fun `a ticket with two files gets a number and both files arrive`() =
        runTest {
            val files =
                listOf(
                    TicketFile("screen.png", "image/png", "pixels".encodeToByteArray()),
                    TicketFile("log.txt", "text/plain", "lines".encodeToByteArray()),
                )
            val ticket = NewTicket(TicketType.BUG, "Broken", listOf("content://a", "content://b"))

            val outcome = tickets.create(ticket, files)

            assertThat(outcome).isEqualTo(Outcome.Success(TicketNumber("TCK-20261223-0001")))
            val body = api.calls.single().body
            assertThat(body).contains("""filename="screen.png"""")
            assertThat(body).contains("""filename="log.txt"""")
        }
}
