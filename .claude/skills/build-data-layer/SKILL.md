---
name: build-data-layer
description: Builds the Easy Pick data layer (Retrofit and safeApiCall, Room 3, offline-first repositories, WorkManager submission, settings store and their tests) by following the merged code. Use when working on task cards P2-01 or P2-03 to P2-05, or when changing anything under core/network, core/database, core/datastore or core/data.
model: claude-sonnet-5-6
effort: medium
---
# Build the data layer

A subagent runs no build, in a batch or not: skip every `verify.sh` step here and report what the main session should run.

The reference is the merged data layer: routes are the pattern for server data, picks and submissions for user data. Where it differs from a task card or the data spec, the list under "Decisions that override older text" wins; report any other conflict.

File paths above the code blocks in the reference files are relative to `$H`.

## Read the reference file for the layer you are on
| Layer | File |
|---|---|
| Errors, API, DTOs, local writes | [references/network.md](references/network.md) |
| Header interceptor, multipart upload, settings store | [references/client-and-settings.md](references/client-and-settings.md) |
| MockWebServer and error mapping tests | [references/testing-network.md](references/testing-network.md) |
| Entities, DAOs, database, Hilt module | [references/room.md](references/room.md) |
| Repository, mapping, scheduler, worker | [references/sync.md](references/sync.md) |
| Test setup, DAO and repository tests | [references/testing-data.md](references/testing-data.md) |

## Workflow
Do only the steps of your card, in this order. Run each check with `$H/.revamp/bin/verify.sh quick <module>` and fix it before the next step.
Builds are queued one at a time: a waiting command is normal, so don't start a second one; run long ones in the background.

1. Models and contracts (`:core:model`, `:core:domain`): domain types, repository interfaces, `AppError`. Check `:core:domain`.
2. Network (P2-01): DTOs and APIs, `safeApiCall`, `RemoteDataSource`, Hilt module, one MockWebServer test per row of the error table. Check `:core:network`.
3. Writes (P2-01): every write goes to the hosted server, with the installation token added by `InstallationTokenInterceptor`. Nothing is answered on the device. Check `:core:network`.
4. Database (P2-03): entities, DAOs, database, module, DAO tests. Check `:core:database`, then confirm `core/database/schemas/**/1.json` exists and commit it.
5. Settings (P2-04): see "Settings store" below. Check `:core:datastore`.
6. Repositories and sync (P2-05): mapping, scheduler, worker, repositories, `@Binds`, tests. Check `:core:data`.
7. Format with `$H/.revamp/bin/verify.sh gradle spotlessApply`, then check all touched modules again.

Changed a dependency or a version? End with `$H/.revamp/bin/verify.sh gradle lockDependencies --write-locks` and commit the changed lock files.

## Decisions that override older text
- One app, no product flavors. The server is Easy Pick's own (`docs/decisions/0008-hosted-server.md`): staging for `debug`, production for `release`, the address provided by `:app` as `@BaseUrl`. Paths and the local tables are fixed in `$H/.revamp/plan/01-architecture.md`, section 7. Read it first.
- Retrofit paths are relative to the `/v1/` base URL and name endpoints, not files. No `config/check-no-mocks.sh` finding in shipped code.
- A refresh writes server tables only. Claims, route status and picks live in local tables that reads merge in. The server counts the papers saved.
- No device id and no `X-Device-Id` header. The server knows an installation by its anonymous token.
- Statistics ranges of 7, 30 and 90 days end on the newest date the server has data for, not on today.
- Every 5xx is `AppError.ServerFailure`. `AppError.Api(code)` is for 4xx only, and `ApiErrorCode` has no `INTERNAL_ERROR`. Why: retry or give up is decided by the error type, and the domain knows no HTTP numbers.
- `safeApiCall` catches `Exception` as its last branch, with `@Suppress("TooGenericExceptionCaught")` and its reason. This is the only suppression allowed in the project. Add no other.

## Rules that are easy to get wrong
**Network**
- Rethrow `CancellationException` first. Catch `SocketTimeoutException` before `IOException`.
- An exception thrown inside a `catch` block skips the later branches. Guard the error body read.
- DTOs stay `internal`. The public surface returns `Outcome` of domain models.
- No HTTP cache and no bundled data: a first launch without network is the offline state.

**Database**
- Room 3 is `androidx.room3`. Converters are `@ColumnTypeConverter` and `@ColumnTypeConverters`, not the Room 2 names, even where the data spec writes `TypeConverter`. Enums need none.
- `@Upsert`, never `@Insert(onConflict = REPLACE)`: replace deletes the row first and cascades to its children.
- No foreign key from user data (picks, pending submissions) to server tables.
- A DAO function with two or more writes needs `@Transaction`.
- Don't call `setQueryCoroutineContext(Dispatchers.IO)`: it is the default, and detekt rejects naming the dispatcher.
- A module that exposes the database class declares `api(libs.androidx.room3.runtime)`.

**Repository and worker**
- Flows come from DAOs only. A refresh writes to Room; it never returns the data to the screen.
- A failed refresh writes nothing.
- Worker table: success → `success()`; `Offline`, `Timeout`, `ServerFailure` → `retry()`; `Api` → store `FAILED` with the code, keep the user data, `failure()`; `Unexpected` → the same without a code. Write the `when` without `else`, so a new error type stops the build.
- A missing outbox row means it was discarded: return success and send nothing.
- `@HiltWorker` needs `ksp(libs.androidx.hilt.compiler)` as well as the Hilt plugin. Without it the build passes and the worker fails at run time.
- The application class implements `Configuration.Provider` with the injected `HiltWorkerFactory`, and the manifest removes `androidx.work.WorkManagerInitializer`. That belongs to `:app`; if it is missing, report it.

**Tests**
- Unit tests use `AndroidSQLiteDriver` under Robolectric. `BundledSQLiteDriver` and `sqlite-bundled-jvm` have no Intel Mac library and fail there.
- Use a real in-memory database. Fake only the remote source and the scheduler.
- Never `runCatching` around a suspend call, in tests too: detekt rejects it.

## Settings store
Copy the shape in [references/client-and-settings.md](references/client-and-settings.md). Give the store a corruption handler that returns the defaults and logs, provide one store instance (`@Singleton`), and expose one suspend function per setting, never one that takes the whole `AppSettings`.

## Done
The card's "Done when" holds, `verify.sh quick` passes for every touched module, and each test would fail if you removed the behaviour it names.
