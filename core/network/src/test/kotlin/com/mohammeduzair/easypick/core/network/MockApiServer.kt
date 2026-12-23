package com.mohammeduzair.easypick.core.network

import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest
import java.io.File

/** Gradle runs the tests in the module folder. */
internal val mockApi = File("../../mock-api/v1")

/** Serves the static API files as GitHub does: query ignored, missing file is a plain 404. */
internal class MockApiServer(
    private val replaced: Map<String, MockResponse> = emptyMap(),
) : Dispatcher() {
    val requests = mutableListOf<RecordedRequest>()

    override fun dispatch(request: RecordedRequest): MockResponse {
        requests += request
        val path = request.url.encodedPath.removePrefix("/")
        val file = File(mockApi, path)
        return replaced[path]
            ?: if (file.isFile) {
                MockResponse(
                    body = file.readText(),
                )
            } else {
                MockResponse(code = 404, body = "404: Not Found")
            }
    }
}
