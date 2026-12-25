package com.mohammeduzair.easypick.core.mockapi

import okhttp3.HttpUrl

/** The calls of the API. `{depot}` stands for the depot code and `{route}` for the route number. */
enum class Endpoint(
    val method: String,
    val path: String,
) {
    HEALTH("GET", "health"),
    INSTALLATIONS("POST", "installations"),
    ROUTES("GET", "depots/{depot}/routes"),
    ROUTE_STATUSES("GET", "depots/{depot}/route-statuses"),
    ROUTE("GET", "depots/{depot}/routes/{route}"),
    PRODUCTS("GET", "depots/{depot}/routes/{route}/products"),
    LOCK("PUT", "depots/{depot}/routes/{route}/lock"),
    UNLOCK("DELETE", "depots/{depot}/routes/{route}/lock"),
    SUBMIT("PUT", "depots/{depot}/routes/{route}/picks"),
    PAPERS_SAVED("GET", "depots/{depot}/statistics/papers-saved"),
    TICKET("POST", "tickets"),
}

internal class EndpointMatch(
    val endpoint: Endpoint,
    val depotCode: String?,
    val routeNumber: Int?,
)

/** Null when no endpoint has this method and path. */
internal fun matchEndpoint(
    method: String,
    url: HttpUrl,
): EndpointMatch? {
    val segments =
        url.encodedPath
            .removePrefix("/")
            .removePrefix("v1/")
            .split('/')
    return Endpoint.entries
        .filter { it.method == method }
        .firstNotNullOfOrNull { it.match(segments) }
}

private fun Endpoint.match(segments: List<String>): EndpointMatch? {
    val pattern = path.split('/')
    if (pattern.size != segments.size) return null
    var depotCode: String? = null
    var routeNumber: Int? = null
    val matches =
        pattern.zip(segments).all { (expected, actual) ->
            when (expected) {
                "{depot}" -> actual.also { depotCode = it }.isNotEmpty()
                "{route}" -> actual.toIntOrNull().also { routeNumber = it } != null
                else -> expected == actual
            }
        }
    return if (matches) EndpointMatch(this, depotCode, routeNumber) else null
}
