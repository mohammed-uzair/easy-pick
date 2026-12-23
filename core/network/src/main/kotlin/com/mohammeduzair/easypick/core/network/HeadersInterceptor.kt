package com.mohammeduzair.easypick.core.network

import okhttp3.Interceptor
import okhttp3.Response
import java.util.Locale

/** Says which app version asks, and in which language. Nothing identifies the device. */
internal class HeadersInterceptor(
    private val appVersion: String,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request =
            chain
                .request()
                .newBuilder()
                .header("X-App-Version", appVersion)
                .header("Accept-Language", Locale.getDefault().toLanguageTag())
        return chain.proceed(request.build())
    }
}
