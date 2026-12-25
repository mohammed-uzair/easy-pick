---
name: build-data-layer
description: Builds the Easy Pick data layer (Retrofit and safeApiCall, Room 3, offline-first repositories, WorkManager submission, settings store and their tests) by following the merged code. Use when a ticket changes anything under core/network, core/database, core/datastore or core/data.
model: claude-sonnet-5-6
effort: medium
---
# Build the data layer

The contract (endpoints, tables, flows) is `$H/.claude/docs/data-and-sync.md`. Read it first; this skill shows how to write the code. A subagent runs no build: skip every `verify.sh` step here and report the modules the main session should verify.

The reference is the merged data layer: routes are the pattern for server data, picks and submissions for user data. Report a conflict between it, the contract and the ticket.

File paths above the code blocks in the reference files are relative to `$H`.

## Read the reference file for the layer you are on
| Layer | File |
|---|---|
| Errors, API, DTOs, installation token | [references/network.md](references/network.md) |
| Header interceptor, multipart upload, settings store | [references/client-and-settings.md](references/client-and-settings.md) |
| MockWebServer and error mapping tests | [references/testing-network.md](references/testing-network.md) |
| Entities, DAOs, database, Hilt module | [references/room.md](references/room.md) |
| Repository, mapping, scheduler, worker | [references/sync.md](references/sync.md) |
| Test setup, DAO and repository tests | [references/testing-data.md](references/testing-data.md) |

## Workflow
Do only the steps your ticket needs, in this order. Run each check with `$H/.claude/bin/verify.sh quick <module>` and fix it before the next step.
Builds are queued one at a time: a waiting command is normal, so don't start a second one; run long ones in the background.

1. Models and contracts (`:core:model`, `:core:domain`): domain types, repository interfaces, `AppError`. Check `:core:domain`.
2. Network: DTOs and APIs, `safeApiCall`, `RemoteDataSource`, Hilt module, one MockWebServer test per row of the error table. Check `:core:network`.
3. A new endpoint also goes into `:core:mockapi` and, for reads, `mock-api/v1/`, so that tests can call it.
4. Database: entities, DAOs, module, DAO tests. A changed table needs the next version in `EasyPickDatabase`, a migration in `Migrations.kt` with its test, and the new schema file under `core/database/schemas`. Check `:core:database`.
5. Settings: see "Settings store" below. Check `:core:datastore`.
6. Repositories and sync: mapping, scheduler, worker, repositories, `@Binds`, tests. Check `:core:data`.
7. Format with `$H/.claude/bin/verify.sh gradle spotlessApply`, then check all touched modules again.

Changed a dependency or a version? End with `$H/.claude/bin/verify.sh gradle lockDependencies --write-locks` and commit the changed lock files.

## Fixed decisions
- `:app` provides the server address as `@BaseUrl`; nothing else names it.
- Retrofit paths are relative to the `/v1/` base URL and name endpoints, not files. No `config/check-no-mocks.sh` finding in shipped code.
- No device id anywhere. The server knows an installation by its anonymous token.
- Every 5xx, 408 and 429 is `AppError.ServerFailure`. `AppError.Api(code)` is for the other 4xx only. Why: retry or give up is decided by the error type, and the domain knows no HTTP numbers.
- `safeApiCall` catches `Exception` as its last branch, with `@Suppress("TooGenericExceptionCaught")` and its reason. This is the only suppression allowed in the project. Add no other.

## Rules that are easy to get wrong
**Network**
- Rethrow `CancellationException` first. Catch `SocketTimeoutException` before `IOException`.
- An exception thrown inside a `catch` block skips the later branches. Guard the error body read.
- DTOs stay `internal`. The public surface returns `Outcome` of domain models.
- No HTTP cache and no bundled data: a first launch without network is the offline state.

**Database**
- Room 3 is `androidx.room3`. Converters are `@ColumnTypeConverter` and `@ColumnTypeConverters`, not the Room 2 names. Enums need none.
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
- The application class implements `Configuration.Provider` with the injected `HiltWorkerFactory`, and the manifest removes `androidx.work.WorkManagerInitializer`. That is in `:app`.

**Tests**
- Unit tests use `AndroidSQLiteDriver` under Robolectric. `BundledSQLiteDriver` and `sqlite-bundled-jvm` have no Intel Mac library and fail there.
- Use a real in-memory database. Fake only the remote source and the scheduler.
- Never `runCatching` around a suspend call, in tests too: detekt rejects it.

## Settings store
Copy the shape in [references/client-and-settings.md](references/client-and-settings.md). Give the store a corruption handler that returns the defaults and logs, provide one store instance (`@Singleton`), and expose one suspend function per setting, never one that takes the whole `AppSettings`.

## Done
The ticket's "Done when" holds, `verify.sh quick` passes for every touched module, and each test would fail if you removed the behaviour it names.
