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

/** The app answers its own writes from static files, and reads this one to answer a ticket. */
private const val TICKET_FILE = "tickets.post.json"

/** Static files can't share a name between methods, so the app's write paths carry the method. */
private val methodEnding = Regex("\\.(put|delete|post)$")

/** Null when no endpoint has this method and path, with or without the file endings. */
internal fun matchEndpoint(
    method: String,
    url: HttpUrl,
): EndpointMatch? {
    val path = url.encodedPath.removePrefix("/").removePrefix("v1/")
    val segments = path.removeSuffix(".json").replace(methodEnding, "").split('/')
    val readsTicketFile = method == "GET" && path == TICKET_FILE
    return Endpoint.entries
        .filter { it.method == method || (readsTicketFile && it == Endpoint.TICKET) }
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
