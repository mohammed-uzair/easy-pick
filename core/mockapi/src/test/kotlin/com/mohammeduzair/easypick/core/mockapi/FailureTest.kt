package com.mohammeduzair.easypick.core.mockapi

import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException

class FailureTest {
    private val api = MockApi()

    @After
    fun stop() = api.close()

    @Test
    fun `a refusal is used once`() {
        api.refuseNext(Endpoint.HEALTH, 503)

        assertThat(api.send("GET", "health").status).isEqualTo(503)
        assertThat(api.send("GET", "health").status).isEqualTo(200)
    }

    @Test
    fun `refusals queue up and change nothing`() {
        api.refuseNext(Endpoint.LOCK, 409, "ROUTE_LOCKED")
        api.refuseNext(Endpoint.LOCK, 500)

        val first = api.claim(129)
        val second = api.claim(129)

        assertThat(first.text("code")).isEqualTo("ROUTE_LOCKED")
        assertThat(second.status).isEqualTo(500)
        assertThat(second.json).doesNotContainKey("code")
        assertThat(api.send("GET", "depots/101/routes/129").text("lock")).isEqualTo("FREE")
    }

    @Test
    fun `any body can be answered once`() {
        api.answerNext(Endpoint.HEALTH, 200, "not json")

        val first = api.send("GET", "health")

        assertThat(first.status).isEqualTo(200)
        assertThat(first.body).isEqualTo("not json")
        assertThat(api.send("GET", "health").text("status")).isEqualTo("UP")
    }

    @Test
    fun `an action runs before the answer arrives and may send a request itself`() {
        val seen = mutableListOf<String>()
        api.onCall(Endpoint.LOCK) { seen += api.send("GET", "depots/101/routes/129").text("lock") }

        api.claim(129)

        assertThat(seen).containsExactly("HELD_BY_ME")
    }

    @Test
    fun `a removed action no longer runs`() {
        var runs = 0
        api.onCall(Endpoint.HEALTH) { runs++ }
        api.send("GET", "health")

        api.onCall(Endpoint.HEALTH, null)
        api.send("GET", "health")

        assertThat(runs).isEqualTo(1)
    }

    @Test
    fun `while offline a call fails and is not recorded`() {
        api.offline = true

        assertThrows(IOException::class.java) { api.send("GET", "health") }
        assertThat(api.calls).isEmpty()

        api.offline = false
        assertThat(api.send("GET", "health").status).isEqualTo(200)
    }
}
