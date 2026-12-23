# Network tests

## The server
MockWebServer serves the static files of `mock-api/v1/`; single paths can be replaced.

`core/network/src/test/kotlin/com/mohammeduzair/easypick/core/network/MockApiServer.kt`
```kotlin
internal class MockApiServer(
    private val replaced: Map<String, MockResponse> = emptyMap(),
) : Dispatcher() {
    val requests = mutableListOf<RecordedRequest>()

    override fun dispatch(request: RecordedRequest): MockResponse {
        requests += request
        val path = request.url.encodedPath.removePrefix("/")
        val file = File(mockApi, path)
        return replaced[path]
            ?: if (file.isFile) {
                MockResponse(
                    body = file.readText(),
                )
            } else {
```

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
