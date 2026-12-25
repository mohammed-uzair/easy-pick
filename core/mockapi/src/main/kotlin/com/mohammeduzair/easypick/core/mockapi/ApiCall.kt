package com.mohammeduzair.easypick.core.mockapi

import okhttp3.Headers

/** One request as it arrived. */
class ApiCall internal constructor(
    val endpoint: Endpoint,
    val depotCode: String?,
    val routeNumber: Int?,
    val query: Map<String, String>,
    val headers: Headers,
    val body: String,
)
