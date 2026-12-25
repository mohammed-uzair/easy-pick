package com.mohammeduzair.easypick.core.network

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.mockapi.Endpoint
import com.mohammeduzair.easypick.core.mockapi.MockApi
import com.mohammeduzair.easypick.core.network.di.createClient
import com.mohammeduzair.easypick.core.network.di.createJson
import com.mohammeduzair.easypick.core.network.di.createLogging
import com.mohammeduzair.easypick.core.testclock.TestClock
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException
import kotlin.concurrent.thread
import kotlin.time.Instant

private const val PARALLEL_CALLS = 5
private const val SLOW_REGISTRATION_MILLIS = 200L

private class MemoryTokenStore(
    @Volatile var token: String? = null,
) : TokenStore {
    override suspend fun read(): String? = token

    override suspend fun write(token: String?) {
        this.token = token
    }
}

class InstallationTokenInterceptorTest {
    private val api = MockApi()
    private val store = MemoryTokenStore()
    private val passOn = Interceptor { it.proceed(it.request()) }

    private fun buildClient(
        logging: Interceptor = passOn,
        localWrites: Interceptor = passOn,
    ) = createClient(
        HeadersInterceptor("2.0.0"),
        InstallationTokenInterceptor(store, createJson(), api.baseUrl),
        logging,
        localWrites,
    )

    private val client = buildClient()

    @After
    fun tearDown() = api.close()

    private fun routes(with: OkHttpClient = client): Int =
        with
            .newCall(Request.Builder().url(api.baseUrl + "depots/101/routes").build())
            .execute()
            .use { it.code }

    private fun registrations() = api.calls.count { it.endpoint == Endpoint.INSTALLATIONS }

    private fun sentTokens() = api.calls.filter { it.endpoint == Endpoint.ROUTES }.map { it.headers["Authorization"] }

    @Test
    fun `the first request registers without a token and then sends it`() {
        assertThat(routes()).isEqualTo(200)

        assertThat(api.calls.first().endpoint).isEqualTo(Endpoint.INSTALLATIONS)
        assertThat(api.calls.first().headers["Authorization"]).isNull()
        assertThat(api.calls.first().headers["X-App-Version"]).isEqualTo("2.0.0")
        assertThat(sentTokens()).containsExactly("Bearer test-token-1")
        assertThat(store.token).isEqualTo("test-token-1")
    }

    @Test
    fun `a stored token is sent without registering`() {
        store.token = "stored"

        routes()

        assertThat(registrations()).isEqualTo(0)
        assertThat(sentTokens()).containsExactly("Bearer stored")
    }

    @Test
    fun `parallel first requests register once`() {
        api.onCall(Endpoint.INSTALLATIONS) { Thread.sleep(SLOW_REGISTRATION_MILLIS) }

        List(PARALLEL_CALLS) { thread { routes() } }.forEach { it.join() }

        assertThat(registrations()).isEqualTo(1)
        assertThat(sentTokens()).isEqualTo(List(PARALLEL_CALLS) { "Bearer test-token-1" })
    }

    @Test
    fun `a refused token is replaced and the request repeated`() {
        store.token = "old"
        api.refuseNext(Endpoint.ROUTES, 401, "UNAUTHORIZED")

        assertThat(routes()).isEqualTo(200)

        assertThat(registrations()).isEqualTo(1)
        assertThat(sentTokens()).containsExactly("Bearer old", "Bearer test-token-1").inOrder()
        assertThat(store.token).isEqualTo("test-token-1")
    }

    @Test
    fun `a second refusal is returned`() {
        store.token = "old"
        repeat(2) { api.refuseNext(Endpoint.ROUTES, 401, "UNAUTHORIZED") }

        assertThat(routes()).isEqualTo(401)

        assertThat(registrations()).isEqualTo(1)
        assertThat(sentTokens()).hasSize(2)
    }

    @Test
    fun `a token replaced in the meantime is kept`() {
        store.token = "old"
        api.refuseNext(Endpoint.ROUTES, 401, "UNAUTHORIZED")
        api.onCall(Endpoint.ROUTES) {
            api.onCall(Endpoint.ROUTES, null)
            store.token = "newer"
        }

        assertThat(routes()).isEqualTo(200)

        assertThat(registrations()).isEqualTo(0)
        assertThat(sentTokens()).containsExactly("Bearer old", "Bearer newer").inOrder()
    }

    @Test
    fun `a server without registration gets the request without a token`() {
        api.refuseNext(Endpoint.INSTALLATIONS, 404)

        assertThat(routes()).isEqualTo(200)

        assertThat(sentTokens()).containsExactly(null)
        assertThat(store.token).isNull()
    }

    @Test
    fun `an unreadable registration sends the request without a token`() {
        api.answerNext(Endpoint.INSTALLATIONS, 201, "<html>")

        assertThat(routes()).isEqualTo(200)

        assertThat(sentTokens()).containsExactly(null)
    }

    @Test
    fun `a registration to try later is the answer to the request`() {
        listOf(429, 503).forEach { status ->
            api.refuseNext(Endpoint.INSTALLATIONS, status, "RATE_LIMITED")

            assertThat(routes()).isEqualTo(status)
        }

        assertThat(sentTokens()).isEmpty()
        assertThat(store.token).isNull()
    }

    @Test
    fun `a registration without a network fails the request`() {
        api.offline = true

        assertThrows(IOException::class.java) { routes() }
    }

    @Test
    fun `registration is answered on the device while writes are`() {
        val clock = TestClock(Instant.parse("2026-12-23T10:42:00Z"))

        routes(buildClient(localWrites = LocalWriteInterceptor(createJson(), clock)))

        assertThat(registrations()).isEqualTo(0)
        assertThat(sentTokens()).containsExactly(null)
    }

    @Test
    fun `the token is not logged`() {
        val lines = mutableListOf<String>()
        val logging = createLogging(HttpLoggingInterceptor.Level.HEADERS) { lines += it }

        routes(buildClient(logging = logging))

        assertThat(lines.filter { it.startsWith("Authorization") }).isNotEmpty()
        assertThat(lines.joinToString("\n")).doesNotContain("test-token-1")
    }
}
