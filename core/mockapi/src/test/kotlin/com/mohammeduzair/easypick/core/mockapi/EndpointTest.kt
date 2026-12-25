package com.mohammeduzair.easypick.core.mockapi

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.model.DailyPapersSaved
import com.mohammeduzair.easypick.core.model.Route
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Test

class EndpointTest {
    private val api = MockApi()

    @After
    fun stop() = api.close()

    /** Sends the call with the server's path and with the file name the app uses. */
    private fun both(
        method: String,
        path: String,
        ending: String = ".json",
        body: String = "",
    ): List<Reply> = listOf(api.send(method, path, body), api.send(method, path + ending, body))

    @Test
    fun `health answers for both path forms`() {
        val replies = both("GET", "health")

        assertThat(replies.map { it.text("status") }).containsExactly("UP", "UP")
        assertThat(api.calls.map { it.endpoint }).containsExactly(Endpoint.HEALTH, Endpoint.HEALTH)
    }

    @Test
    fun `routes and statuses answer for both path forms`() {
        val routes = both("GET", "depots/101/routes")
        val statuses = both("GET", "depots/101/route-statuses")

        routes.forEach {
            assertThat(
                it
                    .entry("routes", 129)
                    .getValue("name")
                    .jsonPrimitive.content,
            ).isNotEmpty()
        }
        statuses.forEach {
            assertThat(
                it
                    .entry("statuses", 114)
                    .getValue("lock")
                    .jsonPrimitive.content,
            ).isEqualTo("HELD_BY_OTHER")
        }
    }

    @Test
    fun `route and products answer for both path forms`() {
        val routes = both("GET", "depots/101/routes/129")
        val products = both("GET", "depots/101/routes/129/products")

        assertThat(routes.map { it.text("number") }).containsExactly("129", "129")
        products.forEach { assertThat(it.json.getValue("products").jsonArray).hasSize(40) }
    }

    @Test
    fun `claim and unlock answer for both path forms`() {
        val claims = both("PUT", "depots/101/routes/129/lock", ".put.json")
        val unlocks = both("DELETE", "depots/101/routes/129/lock", ".delete.json")

        assertThat(claims.map { it.text("lock") }).containsExactly("HELD_BY_ME", "HELD_BY_ME")
        assertThat(unlocks.map { it.status }).containsExactly(204, 204)
    }

    @Test
    fun `submit answers for both path forms`() {
        api.setProducts(129, listOf(product(1)))
        api.claim(129)

        val replies =
            both(
                "PUT",
                "depots/101/routes/129/picks",
                ".put.json",
                """{"picks":[{"productNumber":1,"crates":2,"pieces":0}]}""",
            )

        assertThat(replies.map { it.text("status") }).containsExactly("SERVED", "SERVED")
    }

    @Test
    fun `papers saved answers for both path forms with the sum of the days`() {
        api.setPapersSaved(
            listOf(DailyPapersSaved(LocalDate(2026, 12, 22), 3), DailyPapersSaved(LocalDate(2026, 12, 23), 4)),
        )

        val replies = both("GET", "depots/101/statistics/papers-saved")

        assertThat(replies.map { it.text("total") }).containsExactly("7", "7")
    }

    @Test
    fun `tickets are counted up for both path forms and for reading the ticket file`() {
        val replies = both("POST", "tickets", ".post.json") + api.send("GET", "tickets.post.json")

        assertThat(replies.map { it.status }).containsExactly(201, 201, 200).inOrder()
        assertThat(replies.map { it.text("ticketNumber") })
            .containsExactly("TCK-20261223-0001", "TCK-20261223-0002", "TCK-20261223-0003")
            .inOrder()
    }

    @Test
    fun `a call is recorded with what it carried`() {
        api.send("PUT", "depots/101/routes/129/lock.put.json?date=2026-12-23", "text")

        val call = api.calls.single()
        assertThat(call.endpoint).isEqualTo(Endpoint.LOCK)
        assertThat(call.depotCode).isEqualTo("101")
        assertThat(call.routeNumber).isEqualTo(129)
        assertThat(call.query).containsExactly("date", "2026-12-23")
        assertThat(call.headers["Content-Length"]).isEqualTo("4")
        assertThat(call.body).isEqualTo("text")
    }

    @Test
    fun `cleared calls are gone`() {
        api.send("GET", "health")

        api.clearCalls()

        assertThat(api.calls).isEmpty()
    }

    @Test
    fun `each registration gets the next token`() {
        val first = api.send("POST", "installations")
        val second = api.send("POST", "installations")

        assertThat(first.status).isEqualTo(201)
        assertThat(first.text("token")).isEqualTo("test-token-1")
        assertThat(second.text("token")).isEqualTo("test-token-2")
    }

    @Test
    fun `replaced routes are answered`() {
        api.setRoutes(listOf(Route(7, "Test", null, emptySet(), RouteStatus.NOT_SERVED, RouteLock.FREE, 0)))

        assertThat(api.send("GET", "depots/101/routes/7").text("name")).isEqualTo("Test")
        assertThat(api.send("GET", "depots/101/routes/129").status).isEqualTo(404)
    }

    @Test
    fun `closing fails after a request that matched no endpoint`() {
        val other = MockApi()
        val reply = other.send("GET", "depots/101/unknown")

        val error = assertThrows(AssertionError::class.java) { other.close() }

        assertThat(reply.status).isEqualTo(501)
        assertThat(error).hasMessageThat().contains("GET /v1/depots/101/unknown")
    }
}
