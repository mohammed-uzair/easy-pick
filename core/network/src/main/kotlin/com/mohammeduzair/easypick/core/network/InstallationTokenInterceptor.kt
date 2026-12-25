package com.mohammeduzair.easypick.core.network

import com.mohammeduzair.easypick.core.network.di.BaseUrl
import com.mohammeduzair.easypick.core.network.dto.InstallationDto
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import javax.inject.Inject

private const val AUTHORIZATION = "Authorization"
private const val TOO_MANY_REQUESTS = 429

/** Anything else can't be sent in a header. */
private val headerSafe = Regex("[\\x21-\\x7E]+")

private sealed interface Registration {
    class Token(
        val value: String,
    ) : Registration

    /** The server has no registration, so the request goes without a token. */
    data object Unsupported : Registration

    sealed interface Failed : Registration

    /** The server can't register right now. Its answer stands for the answer to the request. */
    class Later(
        private val response: Response,
    ) : Failed {
        private val type = response.body.contentType()

        // Kept, because every request that waited gets this answer and a body can be read only once.
        private val body = response.use { it.body.bytes() }

        fun answerTo(request: Request): Response =
            response
                .newBuilder()
                .request(request)
                .body(body.toResponseBody(type))
                .build()
    }

    /** The server could not be reached. */
    class Unreachable(
        private val cause: IOException,
    ) : Failed {
        /** A new exception for each request, of the kind that tells a timeout from no network. */
        fun error(): IOException =
            if (cause is SocketTimeoutException) {
                SocketTimeoutException(cause.message).also { it.initCause(cause) }
            } else {
                IOException(cause.message, cause)
            }
    }
}

/** How the last registration failed, for the requests that were waiting for it. */
private class LastRegistration {
    /** Counts finished registrations. A request reads it before it waits. */
    @Volatile
    var finished = 0
        private set
    private var failure: Registration.Failed? = null

    fun record(result: Registration) {
        failure = result as? Registration.Failed
        finished++
    }

    /** Null when no registration has failed since [seen] was read. */
    fun failureSince(seen: Int): Registration.Failed? = failure.takeIf { finished != seen }
}

/**
 * Sends the installation token with every request to the API host, and registers one when there is none
 * or it is refused. A request to another host passes through without one.
 * Requests that arrive during a registration wait for it and share its result, also a failure,
 * so that there is only one. A request that comes later tries again.
 */
internal class InstallationTokenInterceptor
    @Inject
    constructor(
        private val tokens: TokenStore,
        private val json: Json,
        @BaseUrl baseUrl: String,
    ) : Interceptor {
        private val apiUrl = baseUrl.toHttpUrl()
        private val registrationUrl = checkNotNull(apiUrl.resolve("installations"))
        private val lock = Any()
        private val last = LastRegistration()

        override fun intercept(chain: Interceptor.Chain): Response =
            if (chain.request().url.host == apiUrl.host) {
                authorized(chain)
            } else {
                chain.proceed(chain.request())
            }

        private fun authorized(chain: Interceptor.Chain): Response {
            val seen = last.finished
            val registration = synchronized(lock) { storedOrNew(chain, seen) }
            val response = chain.send(registration)
            val refused =
                registration is Registration.Token && response.code == HttpURLConnection.HTTP_UNAUTHORIZED
            if (!refused) return response
            response.close()
            // Repeated once only: the answer to the second try is returned as it is.
            val seenSince = last.finished
            return chain.send(synchronized(lock) { replacement(chain, registration.value, seenSince) })
        }

        private fun Interceptor.Chain.send(registration: Registration): Response =
            when (registration) {
                is Registration.Token -> proceed(request().withToken(registration.value))
                Registration.Unsupported -> proceed(request())
                is Registration.Later -> registration.answerTo(request())
                is Registration.Unreachable -> throw registration.error()
            }

        /** Another request may have replaced the refused token already; then that one is used. */
        private fun replacement(
            chain: Interceptor.Chain,
            refused: String,
            seen: Int,
        ): Registration {
            if (stored() == refused) runBlocking { tokens.write(null) }
            return storedOrNew(chain, seen)
        }

        private fun storedOrNew(
            chain: Interceptor.Chain,
            seen: Int,
        ): Registration = stored()?.let { Registration.Token(it) } ?: last.failureSince(seen) ?: attempt(chain)

        private fun stored(): String? = runBlocking { tokens.read() }

        private fun attempt(chain: Interceptor.Chain): Registration =
            try {
                register(chain).also(last::record)
            } catch (e: IOException) {
                // A cancelled request says nothing about the server, so the next one tries itself.
                if (!chain.call().isCanceled()) last.record(Registration.Unreachable(e))
                throw e
            }

        private fun register(chain: Interceptor.Chain): Registration {
            val request =
                chain
                    .request()
                    .newBuilder()
                    .url(registrationUrl)
                    .post(ByteArray(0).toRequestBody())
                    .removeHeader(AUTHORIZATION)
                    .build()
            val response = chain.proceed(request)
            val tryLater =
                response.code == TOO_MANY_REQUESTS || response.code >= HttpURLConnection.HTTP_INTERNAL_ERROR
            return if (tryLater) {
                Registration.Later(response)
            } else {
                response.use(::tokenIn)?.let(::keep) ?: Registration.Unsupported
            }
        }

        private fun keep(token: String): Registration {
            runBlocking { tokens.write(token) }
            return Registration.Token(token)
        }

        /** Null when the answer is not a registration. */
        private fun tokenIn(response: Response): String? {
            if (response.code != HttpURLConnection.HTTP_CREATED) return null
            val body = response.body.string()
            return try {
                json.decodeFromString<InstallationDto>(body).token.takeIf(headerSafe::matches)
            } catch (_: IllegalArgumentException) {
                // Also a SerializationException. Its text quotes the body, so it is not logged.
                null
            }
        }

        private fun Request.withToken(token: String): Request =
            newBuilder().header(AUTHORIZATION, "Bearer $token").build()
    }
