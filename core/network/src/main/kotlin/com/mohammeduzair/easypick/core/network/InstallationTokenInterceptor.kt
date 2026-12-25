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
import java.net.HttpURLConnection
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

    /** The server can't register right now. Its answer stands for the answer to the request. */
    class Later(
        val response: Response,
    ) : Registration
}

/**
 * Sends the installation token with every request, and registers one when there is none or it is refused.
 * Requests that arrive during a registration wait for it, so that there is only one.
 */
internal class InstallationTokenInterceptor
    @Inject
    constructor(
        private val tokens: TokenStore,
        private val json: Json,
        @BaseUrl baseUrl: String,
    ) : Interceptor {
        private val registrationUrl = checkNotNull(baseUrl.toHttpUrl().resolve("installations"))
        private val lock = Any()

        override fun intercept(chain: Interceptor.Chain): Response {
            val registration = synchronized(lock) { storedOrNew(chain) }
            val response = chain.send(registration)
            val refused =
                registration is Registration.Token && response.code == HttpURLConnection.HTTP_UNAUTHORIZED
            if (!refused) return response
            response.close()
            // Repeated once only: the answer to the second try is returned as it is.
            return chain.send(synchronized(lock) { replacement(chain, registration.value) })
        }

        private fun Interceptor.Chain.send(registration: Registration): Response =
            when (registration) {
                is Registration.Token -> proceed(request().withToken(registration.value))
                Registration.Unsupported -> proceed(request())
                is Registration.Later -> registration.response
            }

        /** Another request may have replaced the refused token already; then that one is used. */
        private fun replacement(
            chain: Interceptor.Chain,
            refused: String,
        ): Registration {
            if (stored() == refused) runBlocking { tokens.write(null) }
            return storedOrNew(chain)
        }

        private fun storedOrNew(chain: Interceptor.Chain): Registration =
            stored()?.let { Registration.Token(it) } ?: register(chain)

        private fun stored(): String? = runBlocking { tokens.read() }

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
                Registration.Later(response.newBuilder().request(chain.request()).build())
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
