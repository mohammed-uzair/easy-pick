package com.mohammeduzair.easypick.core.mockapi

import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.model.DailyPapersSaved
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.Route
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import mockwebserver3.SocketEffect
import java.io.Closeable
import java.net.HttpURLConnection

/**
 * The API for tests, as a real HTTP server that remembers claims and submits.
 * It starts when it is created, with the data of the static API files. [close] stops it.
 */
class MockApi : Closeable {
    private val lock = Any()
    private val state = MockState()
    private val recorded = mutableListOf<ApiCall>()
    private val unmatched = mutableListOf<String>()
    private val refusals = mutableMapOf<Endpoint, ArrayDeque<Answer>>()
    private val actions = mutableMapOf<Endpoint, () -> Unit>()
    private val server = MockWebServer()

    /** Debug builds may only reach `localhost` without encryption, so the host is not an address. */
    val baseUrl: String get() = "http://localhost:${server.port}/v1/"

    /** While true, every connection closes without an answer and nothing is recorded. */
    @Volatile
    var offline: Boolean = false

    /** The depots the server knows. All of them share the same data. */
    @Volatile
    var depots: Set<String> = setOf("101")

    /** What arrived, in order. */
    val calls: List<ApiCall> get() = synchronized(lock) { recorded.toList() }

    init {
        server.dispatcher =
            object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse = handle(request)
            }
        server.start()
    }

    fun clearCalls() = synchronized(lock) { recorded.clear() }

    fun setRoutes(routes: List<Route>) = synchronized(lock) { state.setRoutes(routes) }

    fun setProducts(
        routeNumber: Int,
        products: List<Product>,
    ) = synchronized(lock) { state.setProducts(routeNumber, products) }

    fun setPapersSaved(days: List<DailyPapersSaved>) = synchronized(lock) { state.papersSaved = days }

    /** The next call to [endpoint] gets this error. Several refusals are used up one by one. */
    fun refuseNext(
        endpoint: Endpoint,
        status: Int,
        code: String? = null,
    ) {
        synchronized(lock) { refusals.getOrPut(endpoint) { ArrayDeque() }.add(problem(status, code)) }
    }

    /** Like [refuseNext], but with any body, also one that is not JSON. */
    fun answerNext(
        endpoint: Endpoint,
        status: Int,
        body: String,
    ) {
        synchronized(lock) { refusals.getOrPut(endpoint) { ArrayDeque() }.add(Answer(status, body)) }
    }

    /** [action] runs on the server thread, after the answer is decided and before it is sent. Null removes it. */
    fun onCall(
        endpoint: Endpoint,
        action: (() -> Unit)?,
    ) {
        synchronized(lock) {
            if (action == null) actions.remove(endpoint) else actions[endpoint] = action
        }
    }

    /** Stops the server, and fails the test when a request matched no endpoint. */
    override fun close() {
        server.close()
        val unknown = synchronized(lock) { unmatched.toList() }
        if (unknown.isNotEmpty()) throw AssertionError("No endpoint for: ${unknown.joinToString()}")
    }

    private fun handle(request: RecordedRequest): MockResponse {
        if (offline) return MockResponse.Builder().onResponseStart(SocketEffect.ShutdownConnection).build()
        var action: (() -> Unit)? = null
        val answer =
            synchronized(lock) {
                val match = matchEndpoint(request.method, request.url)
                if (match == null) {
                    unmatched += "${request.method} ${request.url.encodedPath}"
                    Answer(HttpURLConnection.HTTP_NOT_IMPLEMENTED)
                } else {
                    val call = request.toCall(match)
                    recorded += call
                    action = actions[match.endpoint]
                    decide(request.method, match, call.body)
                }
            }
        // Outside the lock: an action may send a request, which needs the lock on another thread.
        action?.invoke()
        return answer.toResponse()
    }

    private fun decide(
        method: String,
        match: EndpointMatch,
        body: String,
    ): Answer =
        refusals[match.endpoint]?.removeFirstOrNull()
            ?: if (match.depotCode != null && match.depotCode !in depots) {
                problem(HttpURLConnection.HTTP_NOT_FOUND, ApiErrorCode.DEPOT_NOT_FOUND)
            } else {
                state.answer(method, match, body)
            }
}

private fun RecordedRequest.toCall(match: EndpointMatch) =
    ApiCall(
        endpoint = match.endpoint,
        depotCode = match.depotCode,
        routeNumber = match.routeNumber,
        query = url.queryParameterNames.associateWith { url.queryParameter(it).orEmpty() },
        headers = headers,
        body = body?.utf8().orEmpty(),
    )
