package com.mohammeduzair.easypick.core.mockapi

import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.pickStatus
import com.mohammeduzair.easypick.core.domain.routeStatusAfterSubmit
import com.mohammeduzair.easypick.core.model.Pick
import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.model.Route
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.net.HttpURLConnection

private const val UNPROCESSABLE = 422
private const val SUBMITTED_AT = "2026-12-23T10:42:00Z"

private class AcceptedSubmit(
    val picks: Map<Int, Quantity>,
    val answer: Answer,
)

/** What the server remembers. Not safe for threads: [MockApi] guards it. */
internal class MockState {
    private val routes = mutableMapOf<Int, Route>()
    private val products = mutableMapOf<Int, List<Product>>()
    private val statusBeforeLock = mutableMapOf<Int, RouteStatus>()
    private val accepted = mutableMapOf<Int, AcceptedSubmit>()
    private var ticketCount = 0
    private var installationCount = 0
    var papersSaved = startPapersSaved()

    init {
        setRoutes(startRoutes())
    }

    fun setRoutes(newRoutes: List<Route>) {
        routes.clear()
        newRoutes.associateByTo(routes) { it.number }
        statusBeforeLock.clear()
        accepted.clear()
    }

    fun setProducts(
        routeNumber: Int,
        newProducts: List<Product>,
    ) {
        products[routeNumber] = newProducts
        accepted.remove(routeNumber)
    }

    fun answer(
        method: String,
        match: EndpointMatch,
        body: String,
    ): Answer =
        when (match.endpoint) {
            Endpoint.HEALTH -> {
                ok(buildJsonObject { put("status", "UP") })
            }

            Endpoint.INSTALLATIONS -> {
                installation()
            }

            Endpoint.ROUTES -> {
                ok(buildJsonObject { put("routes", JsonArray(routes.values.map { it.toJson() })) })
            }

            Endpoint.ROUTE_STATUSES -> {
                ok(buildJsonObject { put("statuses", JsonArray(routes.values.map { it.toStatusJson() })) })
            }

            Endpoint.PAPERS_SAVED -> {
                ok(papersSavedJson(papersSaved))
            }

            Endpoint.TICKET -> {
                ticket(method)
            }

            Endpoint.ROUTE, Endpoint.PRODUCTS, Endpoint.LOCK, Endpoint.UNLOCK, Endpoint.SUBMIT -> {
                routes[match.routeNumber]
                    ?.let { onRoute(match.endpoint, it, body) }
                    ?: problem(HttpURLConnection.HTTP_NOT_FOUND, ApiErrorCode.ROUTE_NOT_FOUND)
            }
        }

    private fun onRoute(
        endpoint: Endpoint,
        route: Route,
        body: String,
    ): Answer =
        when (endpoint) {
            Endpoint.LOCK -> {
                lock(route)
            }

            Endpoint.UNLOCK -> {
                unlock(route)
            }

            Endpoint.SUBMIT -> {
                submit(route, body)
            }

            Endpoint.PRODUCTS -> {
                ok(
                    buildJsonObject {
                        put("routeNumber", route.number)
                        put("products", JsonArray(products(route.number).map { it.toJson() }))
                    },
                )
            }

            else -> {
                ok(route.toJson())
            }
        }

    private fun lock(route: Route): Answer =
        when {
            route.status == RouteStatus.SERVED -> {
                problem(HttpURLConnection.HTTP_CONFLICT, ApiErrorCode.ROUTE_ALREADY_SERVED)
            }

            route.lock == RouteLock.HELD_BY_OTHER -> {
                problem(HttpURLConnection.HTTP_CONFLICT, ApiErrorCode.ROUTE_LOCKED)
            }

            else -> {
                if (route.lock != RouteLock.HELD_BY_ME) statusBeforeLock[route.number] = route.status
                val locked = route.copy(status = RouteStatus.SERVING, lock = RouteLock.HELD_BY_ME)
                routes[route.number] = locked
                // A new claim starts over: the same picks sent again are a new submit, not a retry.
                accepted.remove(route.number)
                ok(locked.toJson())
            }
        }

    private fun unlock(route: Route): Answer {
        if (route.lock == RouteLock.HELD_BY_OTHER) {
            return problem(HttpURLConnection.HTTP_CONFLICT, ApiErrorCode.ROUTE_LOCKED)
        }
        if (route.lock == RouteLock.HELD_BY_ME) {
            val status = statusBeforeLock.remove(route.number) ?: route.status
            routes[route.number] = route.copy(status = status, lock = RouteLock.FREE)
        }
        return Answer(HttpURLConnection.HTTP_NO_CONTENT)
    }

    private fun submit(
        route: Route,
        body: String,
    ): Answer {
        val picks =
            parsePicks(body) ?: return problem(HttpURLConnection.HTTP_BAD_REQUEST, ApiErrorCode.INVALID_REQUEST)
        val known = products(route.number)
        val updated =
            known.map { product ->
                val pick =
                    picks[product.number]?.let {
                        Pick(it, pickStatus(it, product.freshLoad, product.unitsPerCrate), sent = true)
                    }
                product.copy(pick = pick)
            }
        val status = routeStatusAfterSubmit(updated.map { it.pick?.status ?: PickStatus.NOT_PICKED })
        val replay = accepted[route.number]?.takeIf { it.picks == picks }
        return when {
            !known.map { it.number }.containsAll(picks.keys) -> {
                problem(UNPROCESSABLE, ApiErrorCode.UNKNOWN_PRODUCT)
            }

            status == null -> {
                problem(UNPROCESSABLE, ApiErrorCode.NOTHING_PICKED)
            }

            replay != null -> {
                replay.answer
            }

            route.lock == RouteLock.HELD_BY_OTHER -> {
                problem(HttpURLConnection.HTTP_CONFLICT, ApiErrorCode.ROUTE_LOCKED)
            }

            route.lock != RouteLock.HELD_BY_ME -> {
                problem(HttpURLConnection.HTTP_CONFLICT, ApiErrorCode.LOCK_REQUIRED)
            }

            else -> {
                products[route.number] = updated
                routes[route.number] = route.copy(status = status, lock = RouteLock.FREE)
                statusBeforeLock.remove(route.number)
                val answer = submitted(route.number, status, updated)
                accepted[route.number] = AcceptedSubmit(picks, answer)
                answer
            }
        }
    }

    private fun submitted(
        routeNumber: Int,
        status: RouteStatus,
        picked: List<Product>,
    ): Answer =
        ok(
            buildJsonObject {
                put("routeNumber", routeNumber)
                put("status", status.name)
                put("pickedCount", picked.count { it.pick?.status == PickStatus.PICKED })
                put("productCount", picked.size)
                put("submittedAt", SUBMITTED_AT)
            },
        )

    private fun products(routeNumber: Int): List<Product> =
        products.getOrPut(routeNumber) { startProducts(routeNumber) }

    private fun installation(): Answer {
        installationCount++
        val body = buildJsonObject { put("token", "test-token-$installationCount") }
        return ok(body, HttpURLConnection.HTTP_CREATED)
    }

    private fun ticket(method: String): Answer {
        ticketCount++
        val number = "TCK-20261223-" + ticketCount.toString().padStart(4, '0')
        val status = if (method == "GET") HttpURLConnection.HTTP_OK else HttpURLConnection.HTTP_CREATED
        return ok(buildJsonObject { put("ticketNumber", number) }, status)
    }
}
