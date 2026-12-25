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

    @Test
    fun `health answers`() {
        val reply = api.send("GET", "health")

        assertThat(reply.text("status")).isEqualTo("UP")
        assertThat(api.calls.single().endpoint).isEqualTo(Endpoint.HEALTH)
    }

    @Test
    fun `routes and statuses answer`() {
        val routes = api.send("GET", "depots/101/routes")
        val statuses = api.send("GET", "depots/101/route-statuses")

        assertThat(
            routes
                .entry("routes", 129)
                .getValue("name")
                .jsonPrimitive.content,
        ).isNotEmpty()
        assertThat(
            statuses
                .entry("statuses", 114)
                .getValue("lock")
                .jsonPrimitive.content,
        ).isEqualTo("HELD_BY_OTHER")
    }

    @Test
    fun `route and products answer`() {
        val route = api.send("GET", "depots/101/routes/129")
        val products = api.send("GET", "depots/101/routes/129/products")

        assertThat(route.text("number")).isEqualTo("129")
        assertThat(products.json.getValue("products").jsonArray).hasSize(40)
    }

    @Test
    fun `claim and unlock answer`() {
        val claim = api.send("PUT", "depots/101/routes/129/lock")
        val unlock = api.send("DELETE", "depots/101/routes/129/lock")

        assertThat(claim.text("lock")).isEqualTo("HELD_BY_ME")
        assertThat(unlock.status).isEqualTo(204)
    }

    @Test
    fun `submit answers`() {
        api.setProducts(129, listOf(product(1)))
        api.claim(129)

        val reply =
            api.send("PUT", "depots/101/routes/129/picks", """{"picks":[{"productNumber":1,"crates":2,"pieces":0}]}""")

        assertThat(reply.text("status")).isEqualTo("SERVED")
    }

    @Test
    fun `papers saved answers with the sum of the days`() {
        api.setPapersSaved(
            listOf(DailyPapersSaved(LocalDate(2026, 12, 22), 3), DailyPapersSaved(LocalDate(2026, 12, 23), 4)),
        )

        val reply = api.send("GET", "depots/101/statistics/papers-saved")

        assertThat(reply.text("total")).isEqualTo("7")
    }

    @Test
    fun `tickets are counted up`() {
        val replies = listOf(api.send("POST", "tickets"), api.send("POST", "tickets"))

        assertThat(replies.map { it.status }).containsExactly(201, 201)
        assertThat(replies.map { it.text("ticketNumber") })
            .containsExactly("TCK-20261223-0001", "TCK-20261223-0002")
            .inOrder()
    }

    @Test
    fun `a call is recorded with what it carried`() {
        api.send("PUT", "depots/101/routes/129/lock?date=2026-12-23", "text")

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
