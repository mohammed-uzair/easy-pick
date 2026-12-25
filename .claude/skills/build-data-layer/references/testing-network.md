# Network tests

## The server
`:core:mockapi` is the mock API server of the network tests and the device journeys. `MockApi` starts with the data of `mock-api/v1/`, remembers claims and submits, and its `close()` fails the test when a request matched no endpoint. A module's tests add `testImplementation(project(":core:mockapi"))`; device tests also replace the app's `BaseUrlModule` with `MockApiModule`, which provides `MockApi.baseUrl`. `mock-api/v1/` is test start data only; shipped code never reads it.

`core/network/src/test/kotlin/com/mohammeduzair/easypick/core/network/RemoteSourcesOverMockApiTest.kt`
```kotlin
class RemoteSourcesOverMockApiTest {
    private val api = MockApi()
    private val date = LocalDate.of(2026, 12, 23)
    private val json = createJson()
    private val retrofit = createRetrofit(api.baseUrl, OkHttpClient(), json)
```

A test that needs one exact answer per call queues it on a `MockWebServerRule` instead, as `RemoteDataSourceTest` does.

## The sources under test
A short read timeout keeps the timeout test fast.

`core/network/src/test/kotlin/com/mohammeduzair/easypick/core/network/RemoteDataSourceTest.kt`
```kotlin
private class Sources(
    baseUrl: String,
) {
    val json = createJson()
    private val retrofit =
        createRetrofit(baseUrl, OkHttpClient.Builder().readTimeout(Duration.ofMillis(200)).build(), json)
    val routesApi: RoutesApi = retrofit.create()
    val routes = RetrofitRouteDataSource(routesApi, json)
    val picks = RetrofitPickDataSource(retrofit.create(), json)
    val statistics = RetrofitStatisticsDataSource(retrofit.create(), json)
    val tickets = RetrofitTicketDataSource(retrofit.create(), json, "2.0.0")
}
```

## The error table
One case per row of the error table, in the same file.

`core/network/src/test/kotlin/com/mohammeduzair/easypick/core/network/RemoteDataSourceTest.kt`
```kotlin
private class Endpoint(
    val name: String,
    val body: String,
    val expected: Any,
    val call: suspend Sources.() -> Outcome<Any>,
    val code: Int = 200,
)
```
