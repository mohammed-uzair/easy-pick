package com.mohammeduzair.easypick.core.mockapi

import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import mockwebserver3.MockResponse
import java.net.HttpURLConnection

/** What the server is about to send. */
internal class Answer(
    val status: Int,
    val body: String = "",
    val contentType: String = "application/json",
)

internal fun ok(
    body: JsonObject,
    status: Int = HttpURLConnection.HTTP_OK,
) = Answer(status, body.toString())

internal fun problem(
    status: Int,
    code: ApiErrorCode,
) = problem(status, code.name)

internal fun problem(
    status: Int,
    code: String?,
): Answer {
    val body =
        buildJsonObject {
            put("type", "about:blank")
            put("title", code ?: "Error")
            put("status", status)
            code?.let { put("code", it) }
        }
    return Answer(status, body.toString(), "application/problem+json")
}

internal fun Answer.toResponse(): MockResponse {
    val response = MockResponse.Builder().code(status)
    if (body.isNotEmpty()) {
        response.addHeader("Content-Type", contentType).body(body)
    }
    return response.build()
}
