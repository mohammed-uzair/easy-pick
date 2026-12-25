# Network

## Contents
- Errors
- safeApiCall
- API and data source
- Unknown values
- Hilt module
- Writes and the installation token

## Errors
`core/domain/src/main/kotlin/com/mohammeduzair/easypick/core/domain/AppError.kt`
```kotlin
sealed interface AppError {
    data object Offline : AppError

    data object Timeout : AppError

    /** Any 5xx, 408 or 429: the server could not do it now, and the same request may work later. */
    data object ServerFailure : AppError

    /** The server refused the request (any other 4xx). Sending it again unchanged fails again. */
    data class Api(
        val code: ApiErrorCode,
    ) : AppError

    data class Unexpected(
        val cause: Throwable,
```

## safeApiCall
The only place where an exception becomes an `AppError`. Cancellation is rethrown first.

`core/network/src/main/kotlin/com/mohammeduzair/easypick/core/network/SafeApiCall.kt`
```kotlin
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
```

`core/network/src/main/kotlin/com/mohammeduzair/easypick/core/network/SafeApiCall.kt`
```kotlin
private fun HttpException.toAppError(json: Json): AppError =
    when {
        code() >= FIRST_SERVER_ERROR -> AppError.ServerFailure
        code() == REQUEST_TIMEOUT || code() == TOO_MANY_REQUESTS -> AppError.ServerFailure
        code() in CLIENT_ERRORS -> AppError.Api(errorCode(json))
        else -> AppError.Unexpected(this)
    }
```

## API and data source
APIs and DTOs are `internal`; the `RemoteDataSource` interface is public and speaks domain models.

`core/network/src/main/kotlin/com/mohammeduzair/easypick/core/network/RoutesApi.kt`
```kotlin
internal interface RoutesApi {
    @GET("depots/{depot}/routes")
    suspend fun routes(
        @Path("depot") depotCode: String,
        @Query("date") date: LocalDate,
        @Query("group") group: String?,
    ): RouteListDto

    @GET("depots/{depot}/route-statuses")
```

`core/network/src/main/kotlin/com/mohammeduzair/easypick/core/network/RouteRemoteDataSource.kt`
```kotlin
internal class RetrofitRouteDataSource
    @Inject
    constructor(
        private val api: RoutesApi,
        private val json: Json,
    ) : RouteRemoteDataSource {
        override suspend fun routes(
            depotCode: String,
            date: LocalDate,
            group: ProductGroup?,
        ): Outcome<List<Route>> =
            safeApiCall(json) { api.routes(depotCode, date, group?.name).routes.map { it.toModel() } }
```

## Unknown values
Map an unknown server value to the careful choice.

`core/network/src/main/kotlin/com/mohammeduzair/easypick/core/network/RouteMapping.kt`
```kotlin
/** An unknown lock keeps the route closed, so two people never pick it at once. */
internal fun RouteLockDto.toModel(): RouteLock =
    when (this) {
        RouteLockDto.FREE -> RouteLock.FREE
        RouteLockDto.HELD_BY_ME -> RouteLock.HELD_BY_ME
        RouteLockDto.HELD_BY_OTHER, RouteLockDto.UNKNOWN -> RouteLock.HELD_BY_OTHER
    }
```

## Hilt module
`core/network` declares the `@BaseUrl` qualifier; `:app` provides the address per build type, and tests replace that module.

`app/src/main/kotlin/com/mohammeduzair/easypick/BaseUrlModule.kt` provides `BuildConfig.API_URL`, set in `app/build.gradle.kts`.

`core/network/src/main/kotlin/com/mohammeduzair/easypick/core/network/di/NetworkModule.kt`
```kotlin
/** The interceptors run in this order, so the log comes last and sees the request as it is sent. */
internal fun createClient(
    headers: Interceptor,
    token: Interceptor,
    logging: Interceptor,
): OkHttpClient =
    OkHttpClient
        .Builder()
        .addInterceptor(headers)
        .addInterceptor(token)
        .addInterceptor(logging)
        .build()
```

## Writes and the installation token
Every write goes to the hosted server; no interceptor answers a request itself.

`core/network/src/main/kotlin/com/mohammeduzair/easypick/core/network/InstallationTokenInterceptor.kt`
adds `Authorization: Bearer <token>` to requests for the API host only. Without a token it first calls
`POST installations`; after a 401 it registers again and repeats the request once. `TokenStore` keeps the
token, and it is never logged.
