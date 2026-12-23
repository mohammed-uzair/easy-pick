# Network

## Contents
- Errors
- safeApiCall
- API, DTO, data source
- Hilt module
- Fake backend

## Errors
`core/domain/src/main/kotlin/com/mohammeduzair/easypick/core/domain/Outcome.kt` (excerpt)
```kotlin
sealed interface AppError {
    data object Offline : AppError

    data object Timeout : AppError

    /** Any 5xx: the server failed, and the same request may work later. */
    data object ServerFailure : AppError

    /** The server refused the request (4xx). Sending it again unchanged fails again. */
    data class Api(
        val code: ApiErrorCode,
    ) : AppError

    data class Unexpected(
        val cause: Throwable,
    ) : AppError
}

enum class ApiErrorCode { DEPOT_CLOSED, UNKNOWN }
```

## safeApiCall
Retrofit throws `HttpException` for every non-2xx answer. A connection lost while the error body downloads arrives as a plain `IOException`, so it maps to `Offline`.

`core/network/src/main/kotlin/com/mohammeduzair/easypick/core/network/SafeApiCall.kt`
```kotlin
package com.mohammeduzair.easypick.core.network

import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

private const val FIRST_SERVER_ERROR = 500

/** The only place where a network exception becomes an [AppError]. */
@Suppress("TooGenericExceptionCaught") // Last line of defence: an unknown failure must not crash the app.
internal suspend fun <T> safeApiCall(
    json: Json,
    block: suspend () -> T,
): Outcome<T> =
    try {
        Outcome.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        Outcome.Failure(e.toAppError(json))
    } catch (_: SocketTimeoutException) {
        // A subclass of IOException, so it comes first.
        Outcome.Failure(AppError.Timeout)
    } catch (_: IOException) {
        Outcome.Failure(AppError.Offline)
    } catch (e: Exception) {
        Outcome.Failure(AppError.Unexpected(e))
    }

private fun HttpException.toAppError(json: Json): AppError =
    if (code() >= FIRST_SERVER_ERROR) AppError.ServerFailure else AppError.Api(errorCode(json))

private fun HttpException.errorCode(json: Json): ApiErrorCode {
    val code =
        try {
            json.decodeFromString<ProblemDto>(response()?.errorBody()?.string().orEmpty()).code
        } catch (_: IOException) {
            // Thrown inside a catch block above, so it would escape safeApiCall.
            null
        } catch (_: SerializationException) {
            null
        }
    return ApiErrorCode.entries.firstOrNull { it.name == code } ?: ApiErrorCode.UNKNOWN
}
```

`core/network/src/main/kotlin/com/mohammeduzair/easypick/core/network/ProblemDto.kt`
```kotlin
package com.mohammeduzair.easypick.core.network

import kotlinx.serialization.Serializable

/** The problem+json error body. Only `code` is read; the other fields are meant for logs. */
@Serializable
internal data class ProblemDto(
    val code: String? = null,
)
```

## API, DTO, data source
The API, its DTOs and the mapping are `internal`; only the data source interface is public.

`core/network/src/main/kotlin/com/mohammeduzair/easypick/core/network/DepotsApi.kt`
```kotlin
package com.mohammeduzair.easypick.core.network

import com.mohammeduzair.easypick.core.model.Depot
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path

internal interface DepotsApi {
    @GET("v1/depots")
    suspend fun depots(): List<DepotDto>

    @PUT("v1/depots/{code}/selection")
    suspend fun select(
        @Path("code") code: String,
    )
}

@Serializable
internal data class DepotDto(
    val code: String,
    val name: String,
)

internal fun DepotDto.toModel() = Depot(code = code, name = name)
```

`core/network/src/main/kotlin/com/mohammeduzair/easypick/core/network/DepotRemoteDataSource.kt`
```kotlin
package com.mohammeduzair.easypick.core.network

import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.map
import com.mohammeduzair.easypick.core.model.Depot
import kotlinx.serialization.json.Json
import javax.inject.Inject

/** The public face of this module: domain models in, domain models out. */
interface DepotRemoteDataSource {
    suspend fun depots(): Outcome<List<Depot>>

    suspend fun select(code: String): Outcome<Unit>
}

internal class RetrofitDepotDataSource
    @Inject
    constructor(
        private val api: DepotsApi,
        private val json: Json,
    ) : DepotRemoteDataSource {
        override suspend fun depots(): Outcome<List<Depot>> =
            safeApiCall(json) { api.depots() }.map { items -> items.map(DepotDto::toModel) }

        override suspend fun select(code: String): Outcome<Unit> = safeApiCall(json) { api.select(code) }
    }
```

## Hilt module
The fake backend is optional: only the flavor that ships it binds it. `createRetrofit` is top level so tests can point it at MockWebServer.

`core/network/src/main/kotlin/com/mohammeduzair/easypick/core/network/di/NetworkModule.kt` (excerpt)
```kotlin
/** Bound by the demo flavor only. It answers every request, so nothing leaves the device. */
@Qualifier
annotation class FakeBackend

@Module
@InstallIn(SingletonComponent::class)
internal interface NetworkModule {
    @BindsOptionalOf
    @FakeBackend
    fun fakeBackend(): Interceptor

    @Binds
    fun depots(source: RetrofitDepotDataSource): DepotRemoteDataSource

    companion object {
        @Provides
        @Singleton
        fun json(): Json =
            Json {
                ignoreUnknownKeys = true
                explicitNulls = false
            }

        @Provides
        @Singleton
        fun client(
            @FakeBackend fakeBackend: Optional<Interceptor>,
        ): OkHttpClient =
            OkHttpClient
                .Builder()
                .apply { fakeBackend.getOrNull()?.let(::addInterceptor) } // last, so real interceptors run first
                .build()

        @Provides
        @Singleton
        fun retrofit(
            client: OkHttpClient,
            json: Json,
        ): Retrofit = createRetrofit("https://demo.invalid/", client, json)

        @Provides
        fun depotsApi(retrofit: Retrofit): DepotsApi = retrofit.create()
    }
}

internal fun createRetrofit(
    baseUrl: String,
    client: OkHttpClient,
    json: Json,
): Retrofit =
    Retrofit
        .Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
```

## Fake backend
`core/network-fake/src/main/kotlin/com/mohammeduzair/easypick/core/network/fake/FakeBackendInterceptor.kt` (excerpt)
```kotlin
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
```
