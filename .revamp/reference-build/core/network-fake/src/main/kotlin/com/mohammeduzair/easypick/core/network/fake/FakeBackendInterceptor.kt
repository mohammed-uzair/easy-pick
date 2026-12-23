package com.mohammeduzair.easypick.core.network.fake

import com.mohammeduzair.easypick.core.network.di.FakeBackend
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import javax.inject.Inject

private const val OK = 200
private const val NOT_FOUND = 404

/** Answers in process with real HTTP responses, so parsing and error handling run as in production. */
internal class FakeBackendInterceptor
    @Inject
    constructor() : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val request = chain.request()
            val (code, body) =
                when (request.method to request.url.encodedPath) {
                    "GET" to "/v1/depots" -> OK to """[{"code":"101","name":"North Gate"}]"""
                    "PUT" to "/v1/depots/101/selection" -> OK to "{}"
                    else -> NOT_FOUND to """{"code":"UNKNOWN"}"""
                }
            return Response
                .Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("")
                .body(body.toResponseBody("application/json".toMediaType()))
                .build()
        }
    }

@Module
@InstallIn(SingletonComponent::class)
internal interface FakeBackendModule {
    @Binds
    @FakeBackend
    fun interceptor(interceptor: FakeBackendInterceptor): Interceptor
}
