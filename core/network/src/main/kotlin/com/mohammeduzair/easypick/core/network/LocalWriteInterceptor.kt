package com.mohammeduzair.easypick.core.network

import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.pickStatus
import com.mohammeduzair.easypick.core.domain.routeStatusAfterSubmit
import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.model.RouteStatus
import com.mohammeduzair.easypick.core.network.dto.PickListDto
import com.mohammeduzair.easypick.core.network.dto.ProblemDto
import com.mohammeduzair.easypick.core.network.dto.ProductListDto
import com.mohammeduzair.easypick.core.network.dto.RouteDto
import com.mohammeduzair.easypick.core.network.dto.RouteListDto
import com.mohammeduzair.easypick.core.network.dto.RouteLockDto
import com.mohammeduzair.easypick.core.network.dto.RouteStatusDto
import com.mohammeduzair.easypick.core.network.dto.SubmitResultDto
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import java.net.HttpURLConnection
import java.time.Clock
import javax.inject.Inject

private const val UNPROCESSABLE = 422

/**
 * The server is a set of static files, so writes are answered here and never sent.
 * Each answer first reads a file, so without a network a write fails like any other call.
 */
internal class LocalWriteInterceptor
    @Inject
    constructor(
        private val json: Json,
        private val clock: Clock,
    ) : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val request = chain.request()
            if (request.method == "GET") return chain.proceed(request)
            val path = request.url.pathSegments
            return when ("${request.method} ${path.last()}") {
                "PUT lock.put.json" -> {
                    chain.answer("../../routes.json") { lock(request, path.routeNumber(), it) }
                }

                "DELETE lock.delete.json" -> {
                    chain.answer("../../../../health.json") {
                        respond(request, HttpURLConnection.HTTP_NO_CONTENT, "")
                    }
                }

                "PUT picks.put.json" -> {
                    chain.answer("products.json") { submit(request, path.routeNumber(), it) }
                }

                "POST tickets.post.json" -> {
                    chain.answer("tickets.post.json") { respond(request, HttpURLConnection.HTTP_CREATED, it) }
                }

                else -> {
                    respond(request, HttpURLConnection.HTTP_BAD_METHOD, "")
                }
            }
        }

        /** An unsuccessful read is the answer. A file that cannot be understood is a broken answer, not a crash. */
        private fun Interceptor.Chain.answer(
            source: String,
            build: (String) -> Response,
        ): Response {
            val request = request()
            val url = checkNotNull(request.url.resolve(source))
            val read =
                proceed(
                    request
                        .newBuilder()
                        .url(url)
                        .get()
                        .build(),
                )
            if (!read.isSuccessful) return read
            val content = read.use { it.body.string() }
            return try {
                build(content)
            } catch (_: IllegalArgumentException) {
                // Also a SerializationException. OkHttp would crash the app if it left an interceptor.
                respond(request, HttpURLConnection.HTTP_OK, "")
            }
        }

        private fun lock(
            request: Request,
            routeNumber: Int,
            routes: String,
        ): Response {
            val route =
                json.decodeFromString<RouteListDto>(routes).routes.firstOrNull { it.number == routeNumber }
                    ?: return refuse(request, HttpURLConnection.HTTP_NOT_FOUND, ApiErrorCode.ROUTE_NOT_FOUND)
            val locked: RouteDto = route.copy(status = RouteStatusDto.SERVING, lock = RouteLockDto.HELD_BY_ME)
            return respond(request, HttpURLConnection.HTTP_OK, json.encodeToString(locked))
        }

        private fun submit(
            request: Request,
            routeNumber: Int,
            products: String,
        ): Response {
            val sent = json.decodeFromString<PickListDto>(request.bodyText()).picks.associateBy { it.productNumber }
            val statuses =
                json.decodeFromString<ProductListDto>(products).products.map { product ->
                    val pick = sent[product.number] ?: return@map PickStatus.NOT_PICKED
                    pickStatus(Quantity(pick.crates, pick.pieces), product.freshLoad.toModel(), product.unitsPerCrate)
                }
            val status =
                routeStatusAfterSubmit(statuses)
                    ?: return refuse(request, UNPROCESSABLE, ApiErrorCode.NOTHING_PICKED)
            val result =
                SubmitResultDto(
                    routeNumber = routeNumber,
                    status = status.toDto(),
                    pickedCount = statuses.count { it == PickStatus.PICKED },
                    productCount = statuses.size,
                    submittedAt = clock.instant().toString(),
                )
            return respond(request, HttpURLConnection.HTTP_OK, json.encodeToString(result))
        }

        private fun refuse(
            request: Request,
            code: Int,
            error: ApiErrorCode,
        ): Response = respond(request, code, json.encodeToString(ProblemDto(error.name)), "application/problem+json")

        private fun respond(
            request: Request,
            code: Int,
            body: String,
            type: String = "application/json",
        ): Response =
            Response
                .Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("")
                .body(body.toResponseBody(type.toMediaType()))
                .build()
    }

/** The number in `routes/{route}/file`. */
private fun List<String>.routeNumber(): Int = this[lastIndex - 1].toInt()

private fun Request.bodyText(): String = Buffer().also { checkNotNull(body).writeTo(it) }.readUtf8()

private fun RouteStatus.toDto(): RouteStatusDto =
    when (this) {
        RouteStatus.NOT_SERVED -> RouteStatusDto.NOT_SERVED
        RouteStatus.SERVING -> RouteStatusDto.SERVING
        RouteStatus.PARTIALLY_SERVED -> RouteStatusDto.PARTIALLY_SERVED
        RouteStatus.SERVED -> RouteStatusDto.SERVED
    }
