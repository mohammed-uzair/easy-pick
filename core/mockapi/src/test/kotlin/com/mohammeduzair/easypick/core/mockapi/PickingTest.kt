package com.mohammeduzair.easypick.core.mockapi

import com.google.common.truth.Truth.assertThat
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Before
import org.junit.Test

private const val FREE_ROUTE = 129
private const val SERVED_ROUTE = 110
private const val OTHERS_ROUTE = 114
private const val PARTLY_SERVED_ROUTE = 152

class PickingTest {
    private val api = MockApi()

    @Before
    fun twoProducts() {
        api.setProducts(FREE_ROUTE, listOf(product(1), product(2)))
    }

    @After
    fun stop() = api.close()

    private fun state(route: Int): Pair<String, String> {
        val reply = api.send("GET", "depots/101/routes/$route")
        return reply.text("status") to reply.text("lock")
    }

    private fun Reply.assertProblem(
        status: Int,
        code: String,
    ) {
        assertThat(this.status).isEqualTo(status)
        assertThat(contentType).isEqualTo("application/problem+json")
        assertThat(text("type")).isEqualTo("about:blank")
        assertThat(text("status")).isEqualTo(status.toString())
        assertThat(text("code")).isEqualTo(code)
    }

    @Test
    fun `a claimed route is listed as held by this client`() {
        api.claim(FREE_ROUTE)

        val listed = api.send("GET", "depots/101/routes").entry("routes", FREE_ROUTE)

        assertThat(listed.getValue("lock").jsonPrimitive.content).isEqualTo("HELD_BY_ME")
        assertThat(listed.getValue("status").jsonPrimitive.content).isEqualTo("SERVING")
    }

    @Test
    fun `unlocking restores the status from before the claim, even after claiming twice`() {
        api.claim(PARTLY_SERVED_ROUTE)
        api.claim(PARTLY_SERVED_ROUTE)

        val reply = api.unlock(PARTLY_SERVED_ROUTE)

        assertThat(reply.status).isEqualTo(204)
        assertThat(state(PARTLY_SERVED_ROUTE)).isEqualTo("PARTIALLY_SERVED" to "FREE")
    }

    @Test
    fun `a full submit serves the route and frees it`() {
        api.claim(FREE_ROUTE)

        val reply = api.submit(FREE_ROUTE, 1 to 2, 2 to 2)

        assertThat(reply.status).isEqualTo(200)
        assertThat(reply.text("routeNumber")).isEqualTo("129")
        assertThat(reply.text("status")).isEqualTo("SERVED")
        assertThat(reply.text("pickedCount")).isEqualTo("2")
        assertThat(reply.text("productCount")).isEqualTo("2")
        assertThat(reply.text("submittedAt")).isEqualTo("2026-12-23T10:42:00Z")
        assertThat(state(FREE_ROUTE)).isEqualTo("SERVED" to "FREE")
    }

    @Test
    fun `a partial submit is remembered in the products`() {
        api.claim(FREE_ROUTE)

        val reply = api.submit(FREE_ROUTE, 1 to 1)

        assertThat(reply.text("status")).isEqualTo("PARTIALLY_SERVED")
        assertThat(reply.text("pickedCount")).isEqualTo("0")
        val products =
            api
                .send("GET", "depots/101/routes/129/products")
                .json
                .getValue("products")
                .jsonArray
        val picked = products.map { it.jsonObject.getValue("picked") }
        assertThat(
            picked[0]
                .jsonObject
                .getValue("crates")
                .jsonPrimitive.content,
        ).isEqualTo("1")
        assertThat(picked[1]).isEqualTo(JsonNull)
    }

    @Test
    fun `an empty submit is refused`() {
        api.claim(FREE_ROUTE)

        api.submit(FREE_ROUTE).assertProblem(422, "NOTHING_PICKED")
        api.submit(FREE_ROUTE, 1 to 0).assertProblem(422, "NOTHING_PICKED")
        assertThat(state(FREE_ROUTE)).isEqualTo("SERVING" to "HELD_BY_ME")
    }

    @Test
    fun `repeating the accepted picks gets the same answer`() {
        api.claim(FREE_ROUTE)
        val first = api.submit(FREE_ROUTE, 1 to 2, 2 to 1)

        val second = api.submit(FREE_ROUTE, 2 to 1, 1 to 2)

        assertThat(second.status).isEqualTo(200)
        assertThat(second.body).isEqualTo(first.body)
    }

    @Test
    fun `the same picks after a new claim are submitted again`() {
        api.claim(FREE_ROUTE)
        api.submit(FREE_ROUTE, 1 to 1)
        api.claim(FREE_ROUTE)

        val reply = api.submit(FREE_ROUTE, 1 to 1)

        assertThat(reply.status).isEqualTo(200)
        assertThat(state(FREE_ROUTE)).isEqualTo("PARTIALLY_SERVED" to "FREE")
    }

    @Test
    fun `a submit without the lock is refused`() {
        api.submit(FREE_ROUTE, 1 to 2).assertProblem(409, "LOCK_REQUIRED")

        api.claim(FREE_ROUTE)
        api.submit(FREE_ROUTE, 1 to 2)

        api.submit(FREE_ROUTE, 2 to 2).assertProblem(409, "LOCK_REQUIRED")
    }

    @Test
    fun `an unknown product is refused before anything else`() {
        api.submit(FREE_ROUTE, 3 to 0).assertProblem(422, "UNKNOWN_PRODUCT")
    }

    @Test
    fun `a body that is no pick list is refused`() {
        api.send("PUT", "depots/101/routes/129/picks", "{}").assertProblem(400, "INVALID_REQUEST")
        api.submit(FREE_ROUTE, 1 to -1).assertProblem(400, "INVALID_REQUEST")
    }

    @Test
    fun `a served route can't be claimed`() {
        api.claim(SERVED_ROUTE).assertProblem(409, "ROUTE_ALREADY_SERVED")
    }

    @Test
    fun `a route of another device can't be claimed, unlocked or submitted`() {
        api.setProducts(OTHERS_ROUTE, listOf(product(1)))

        api.claim(OTHERS_ROUTE).assertProblem(409, "ROUTE_LOCKED")
        api.unlock(OTHERS_ROUTE).assertProblem(409, "ROUTE_LOCKED")
        api.submit(OTHERS_ROUTE, 1 to 2).assertProblem(409, "ROUTE_LOCKED")
    }

    @Test
    fun `an unknown route is not found`() {
        api.send("GET", "depots/101/routes/999").assertProblem(404, "ROUTE_NOT_FOUND")
        api.send("GET", "depots/101/routes/999/products").assertProblem(404, "ROUTE_NOT_FOUND")
        api.claim(999).assertProblem(404, "ROUTE_NOT_FOUND")
    }

    @Test
    fun `only the listed depots are known`() {
        api.send("GET", "depots/202/routes").assertProblem(404, "DEPOT_NOT_FOUND")

        api.depots = setOf("101", "202")

        assertThat(api.send("GET", "depots/202/routes").status).isEqualTo(200)
    }
}
