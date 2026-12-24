package com.mohammeduzair.easypick

import androidx.test.platform.app.InstrumentationRegistry
import com.mohammeduzair.easypick.core.network.di.BaseUrl
import com.mohammeduzair.easypick.core.network.di.BaseUrlModule
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import mockwebserver3.SocketEffect
import java.io.Closeable
import java.io.FileNotFoundException
import java.net.HttpURLConnection
import javax.inject.Inject
import javax.inject.Singleton

/** Serves the files of the mock API from the test package. */
@Singleton
internal class MockApiServer
    @Inject
    constructor() : Closeable {
        /** While true every connection is closed without an answer. */
        @Volatile
        var offline = false

        private val assets = InstrumentationRegistry.getInstrumentation().context.assets

        private val server =
            MockWebServer().apply {
                dispatcher =
                    object : Dispatcher() {
                        override fun dispatch(request: RecordedRequest): MockResponse = answer(request)
                    }
                start()
            }

        val baseUrl: String = "http://localhost:${server.port}/"

        private fun answer(request: RecordedRequest): MockResponse {
            if (offline) {
                return MockResponse.Builder().onResponseStart(SocketEffect.ShutdownConnection).build()
            }
            return try {
                val path = request.url.encodedPath.removePrefix("/")
                val body = assets.open(path).bufferedReader().use { it.readText() }
                MockResponse
                    .Builder()
                    .addHeader("Content-Type", "application/json")
                    .body(body)
                    .build()
            } catch (_: FileNotFoundException) {
                MockResponse.Builder().code(HttpURLConnection.HTTP_NOT_FOUND).build()
            }
        }

        override fun close() = server.close()
    }

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [BaseUrlModule::class])
internal object MockBaseUrlModule {
    @Provides
    @BaseUrl
    fun baseUrl(server: MockApiServer): String = server.baseUrl
}
