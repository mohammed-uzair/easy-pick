# Network

## Contents
- Errors
- safeApiCall
- API, DTO, data source
- Hilt module
- Local writes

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
The base URL has its own public module, so tests can replace it. `createRetrofit` is top level so tests can point it at MockWebServer. The excerpt is adapted from the reference and not compiled in this form.

`core/network/src/main/kotlin/com/mohammeduzair/easypick/core/network/di/NetworkModule.kt` (excerpt)
```kotlin
@Qualifier
annotation class BaseUrl

@Module
@InstallIn(SingletonComponent::class)
object BaseUrlModule {
    @Provides
    @BaseUrl
    fun baseUrl(): String = "https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/"
}

@Module
@InstallIn(SingletonComponent::class)
internal interface NetworkModule {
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
        fun client(localWrites: LocalWriteInterceptor): OkHttpClient =
            OkHttpClient
                .Builder()
                .addInterceptor(localWrites) // last, so the other interceptors run first
                .build()

        @Provides
        @Singleton
        fun retrofit(
            @BaseUrl baseUrl: String,
            client: OkHttpClient,
            json: Json,
        ): Retrofit = createRetrofit(baseUrl, client, json)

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

## Local writes
The server is static files, so writes are answered here. The read through `chain.proceed` makes a write fail like any call when there is no network. Not compiled; the app's routing table is in architecture 7.
```kotlin
internal class LocalWriteInterceptor
    @Inject
    constructor() : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val request = chain.request()
            if (request.method == "GET") return chain.proceed(request)
            val source = request.url.resolve("../../health.json") ?: throw IOException("No source")
            val read = chain.proceed(request.newBuilder().url(source).get().build()) // IOException: offline
            if (!read.isSuccessful) return read
            read.close()
            return Response
                .Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(OK)
                .message("")
                .body("{}".toResponseBody("application/json".toMediaType()))
                .build()
        }
    }
```
