# Testing the database and repositories

## SQLite in unit tests
Robolectric with `AndroidSQLiteDriver`; `sqlite-bundled-jvm` has no Intel Mac library. `src/test/resources/robolectric.properties` of the module keeps the Hilt application from starting.

`core/database/src/test/kotlin/com/mohammeduzair/easypick/core/database/DatabaseTest.kt`
```kotlin
open class DatabaseTest {
    protected val database =
        Room
            .inMemoryDatabaseBuilder<EasyPickDatabase>(ApplicationProvider.getApplicationContext<Context>())
            // The bundled driver has no native library for every host, this one runs under Robolectric everywhere.
            .setDriver(AndroidSQLiteDriver())
            .build()
```

## Rolled back transactions
A trigger makes one statement fail.

`core/database/src/test/kotlin/com/mohammeduzair/easypick/core/database/DatabaseTest.kt`
```kotlin
) = database.useWriterConnection {
    it.executeSQL("CREATE TRIGGER fail BEFORE $operation ON $table BEGIN SELECT RAISE(ABORT, 'no'); END")
}
```

## Repository fixture
Real in-memory database. Every request goes through the real remote sources to `MockApi` of `:core:mockapi`; only the settings and the scheduler are fakes. No test of this module fakes the server.

| The test needs | Use |
| --- | --- |
| Data on the server | `api.setRoutes`, `api.setProducts`, `api.setPapersSaved` |
| No connection | `api.offline = true` (nothing is recorded) |
| A server error or a refusal | `api.refuseNext(endpoint, status, code)` |
| A broken answer | `api.answerNext(endpoint, 200, "not json")` |
| A timeout | `DataFixture(readTimeout = ...)` with a short time, then `neverAnswer(endpoint)` |
| Another moment or zone | `TestClock` and `TEST_ZONE` of `:core:testclock`; assign `clock.now` to move time |
| Something to happen while a request runs | `api.onCall(endpoint) { runBlocking { ... } }` |
| What was sent | `api.calls`, with `asked()` and `sentPicks()` |

The server keeps claims and submits, so a test that submits a route claims it first.

`core/data/src/test/kotlin/com/mohammeduzair/easypick/core/data/DataFixture.kt`
```kotlin
val clock = TestClock()
val scheduler = RecordingScheduler()
val source = FakeSettingsDataSource(settings)
val api = MockApi()
val remote = RemoteDataSources(api.baseUrl, "2.0.0", readTimeout)
```

## Repository tests
`core/data/src/test/kotlin/com/mohammeduzair/easypick/core/data/OfflineFirstRouteRepositoryTest.kt`
```kotlin
fun `a failed refresh keeps the stored routes and reports the error`() =
    runTest {
        fixture.givenStored()
        fixture.api.offline = true

        assertThat(routes.refreshRoutes()).isEqualTo(Outcome.Failure(AppError.Offline))
        fixture.api.offline = false

        assertThat(routes.routes.first()).containsExactly(testRoute(ROUTE))
    }
```

## Worker tests
`core/data/src/test/kotlin/com/mohammeduzair/easypick/core/data/DataFixture.kt`
```kotlin
fun worker(routeNumber: Int = ROUTE): SubmitPicksWorker =
    TestListenableWorkerBuilder<SubmitPicksWorker>(
        context = ApplicationProvider.getApplicationContext<Context>(),
        inputData = workDataOf(SubmitPicksWorker.KEY_ROUTE_NUMBER to routeNumber),
    ).setWorkerFactory(
        object : WorkerFactory() {
```

`core/data/src/test/kotlin/com/mohammeduzair/easypick/core/data/SubmitPicksWorkerTest.kt`
```kotlin
fun `all picked ends as served, sent and counted as saved paper`() =
    runTest {
        givenSubmitted(1001 to Quantity(2, 0), 1002 to Quantity(2, 0))

        assertThat(fixture.worker().doWork()).isEqualTo(Result.success())

        assertThat(route().status).isEqualTo(RouteStatus.SERVED)
        assertThat(route().lock).isEqualTo(RouteLock.FREE)
        assertThat(picks().map { it?.sent }).containsExactly(true, true)
        assertThat(pending()).isEmpty()
```
