# Repository and sync

## Module build file
`core/data/build.gradle.kts`
```kotlin
implementation(libs.androidx.work.runtime)
implementation(libs.androidx.hilt.work)
ksp(libs.androidx.hilt.compiler) // generates the factory of @HiltWorker; hilt-compiler alone does not
```

## Repository
Flows come from the database only; the network writes into it.

`core/data/src/main/kotlin/com/mohammeduzair/easypick/core/data/OfflineFirstRouteRepository.kt`
```kotlin
override val routes: Flow<List<Route>> =
    combine(
        database.routeDao().observeAll(),
        settings.stored
            .filterNotNull()
            .map { it.routeGroup }
            .distinctUntilChanged(),
    ) { rows, group ->
        rows.filter { group == null || group in it.groups }.map { it.toModel() }
    }
```

`core/data/src/main/kotlin/com/mohammeduzair/easypick/core/data/OfflineFirstRouteRepository.kt`
```kotlin
override suspend fun refreshRoutes(): Outcome<Unit> {
    val day = guard.current()
    guard.writeFor(day) { database.workDao().deleteOtherWorkDays(day.depotCode, day.date) }
    // All groups are asked for: the group is filtered when reading, so no route's products are dropped.
    return remoteRoutes.routes(day.depotCode, day.date, group = null).map { routes ->
        guard.writeFor(day) { database.routeDao().replaceAll(routes.map { it.toEntity() }) }
    }
}
```

## Work day guard
Nothing asked for one depot and date is stored after they changed.

`core/data/src/main/kotlin/com/mohammeduzair/easypick/core/data/WorkDayGuard.kt`
```kotlin
/** Null means the work day is no longer [day], so nothing was written. */
suspend fun <T : Any> writeFor(
    day: WorkDay,
    write: suspend () -> T,
): T? = writes.withLock { if (current() == day) write() else null }
```

## Scheduler
Unique work per route with `REPLACE`, behind an interface.

`core/data/src/main/kotlin/com/mohammeduzair/easypick/core/data/SubmissionScheduler.kt`
```kotlin
val request =
    OneTimeWorkRequestBuilder<SubmitPicksWorker>()
        .setInputData(workDataOf(SubmitPicksWorker.KEY_ROUTE_NUMBER to routeNumber))
        .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, FIRST_BACKOFF.toJavaDuration())
        .build()
workManager.enqueueUniqueWork(workName(routeNumber), ExistingWorkPolicy.REPLACE, request)
```

## Worker
Transient errors retry, refusals keep the user data as failed. No `else` in the `when`.

`core/data/src/main/kotlin/com/mohammeduzair/easypick/core/data/SubmitPicksWorker.kt`
```kotlin
is Outcome.Failure -> {
    when (val error = outcome.error) {
        AppError.Offline, AppError.Timeout, AppError.ServerFailure -> Result.retry()
        is AppError.Api -> fail(submission, error.code.name)
        is AppError.Unexpected -> fail(submission, errorCode = null)
    }
}
```

## Hilt module
`core/data/src/main/kotlin/com/mohammeduzair/easypick/core/data/di/DataModule.kt`
```kotlin
fun routeRepository(repository: OfflineFirstRouteRepository): RouteRepository
```

`core/data/src/main/kotlin/com/mohammeduzair/easypick/core/data/di/DataModule.kt`
```kotlin
fun workManager(
    @ApplicationContext context: Context,
): WorkManager = WorkManager.getInstance(context)
```
