# Network

## Contents
- Errors
- safeApiCall
- API and data source
- Unknown values
- Hilt module
- Local writes

## Errors
`core/domain/src/main/kotlin/com/mohammeduzair/easypick/core/domain/AppError.kt`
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
        code() in CLIENT_ERRORS -> AppError.Api(errorCode(json))
        else -> AppError.Unexpected(this)
    }
```

## API and data source
APIs and DTOs are `internal`; the `RemoteDataSource` interface is public and speaks domain models.

`core/network/src/main/kotlin/com/mohammeduzair/easypick/core/network/RoutesApi.kt`
```kotlin
internal interface RoutesApi {
    @GET("health.json")
    suspend fun health(): HealthDto

    @GET("depots/{depot}/routes.json")
    suspend fun routes(
        @Path("depot") depotCode: String,
        @Query("date") date: LocalDate,
        @Query("group") group: String?,
    ): RouteListDto

    @GET("depots/{depot}/route-statuses.json")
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
The base URL has its own public module so tests replace it.

`core/network/src/main/kotlin/com/mohammeduzair/easypick/core/network/di/BaseUrlModule.kt`
```kotlin
object BaseUrlModule {
    @Provides
    @BaseUrl
    fun baseUrl(): String = GITHUB_MOCK_API
}
```

`core/network/src/main/kotlin/com/mohammeduzair/easypick/core/network/di/NetworkModule.kt`
```kotlin
internal fun createClient(
    headers: Interceptor,
    logging: Interceptor,
    localWrites: Interceptor,
): OkHttpClient =
    OkHttpClient
        .Builder()
        .addInterceptor(headers)
        .addInterceptor(logging)
        .addInterceptor(localWrites)
        .build()
```

## Local writes
The server is static files, so writes are answered on the device after a real read, which fails offline.

`core/network/src/main/kotlin/com/mohammeduzair/easypick/core/network/LocalWriteInterceptor.kt`
```kotlin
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
```
