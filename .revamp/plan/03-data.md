# Wave 2 - Data layer

Spec: `$H/.revamp/research/03-data-backend-spec.md`, part B ("DS" below). Batches: A = P2-01, P2-03, P2-04. B = P2-02, P2-06. C = P2-05. Nothing new can be seen in the app, so there is no demo check.
Needs the owner: nothing.

### P2-01 API client
Depends: P1-04, P1-08. Skills: build-data-layer, write-tests. Tests: own.
**Goal** Typed access to the v1 API with one error model.
**Owns** `core/network/**`
**Read first** DS 13.3, 14.1, 14.2, 14.3 (binding part), 15.4 (`AppError`).
**Steps**
1. DTOs for every endpoint of DS 14.2 in `dto/`, `internal`, `@Serializable`. Enums are DTO enums with `@SerialName` and an `UNKNOWN` fallback.
2. Retrofit interfaces `RoutesApi`, `PicksApi`, `StatisticsApi`, `TicketsApi`. Suspend functions that return the body.
3. `ProblemDto` for problem+json and `safeApiCall { }`: 5xx to `AppError.ServerFailure`, 4xx to `AppError.Api(code)`, `SocketTimeoutException` to `Timeout` (check before `IOException`), `IOException` to `Offline`, the rest to `Unexpected`. `CancellationException` is rethrown.
4. Interceptors: `HeadersInterceptor` (`X-Device-Id`, `X-App-Version`, `Accept-Language`) and `HostInterceptor` (rewrites scheme, host, port from an injected `ServerAddressProvider`; does nothing when it returns null). Neither blocks a thread: both read values already in memory. Declare `ServerAddressProvider` and `ClientInfoProvider { fun deviceId(): String? }` here; P2-05 implements them. Signatures, order and the upload call: skill `build-data-layer`, `references/client-and-settings.md`.
5. Hilt module: one `Json`, one `OkHttpClient`, one `Retrofit` with base URL `https://demo.invalid/`. Optional `@FakeBackend` interceptor added last, as in DS 14.3. HTTP logging: headers only, debug builds only.
6. Public surface: `RemoteDataSource` interfaces per area that return `Outcome` of domain models. DTO mapping stays inside the module. Calls take `depotCode` and `date: LocalDate` (routes also `group`) as arguments. The ticket call takes `List<TicketFile>`; `:core:data` reads the content addresses into it.
**Tests** MockWebServer, per endpoint: success, problem+json, malformed error body, malformed success body, timeout. Every enum value survives a round trip. `HostInterceptor`: a changed address affects the very next request and all later ones.
**Done when** No DTO is public. All rows of the error table in DS 14.1 have a test.

### P2-02 Fake backend
Depends: P2-01, P1-08. Skills: build-data-layer, write-tests. Tests: own.
**Goal** The demo app behaves like it has a server, in process.
**Owns** `core/network-fake/**`
**Read first** DS 13.2, 13.5, 14.2, 14.3; feature spec 14 (suggested content).
**Steps**
1. `src/main/assets/seed/routes.json` and `products.json` in the exact v1 JSON format: the 12 routes of DS 13.5, a pool of 60 products (extend the 12 starter rows with invented names), 40 products per route. Each product has a unique valid EAN-13 `barcode`. One product name is longer than 60 characters. Route 196 has no products.
2. `FakeBackendStore`: state behind a `Mutex`, injected `Clock`. Implements lock, unlock, submit with the replay rule, statuses, statistics with `Random(date.toEpochDay())`, tickets.
3. `FakeBackendInterceptor`: routes method and path to the store, returns real JSON and problem+json with the right codes. An unknown path returns 404 and logs it.
4. `DemoBackendController`: implements `DemoOptions` of `:core:domain` and is bound to it; plus an artificial delay (300 to 800 ms, 0 in tests).
5. Hilt module that supplies the `@FakeBackend` interceptor and `DemoOptions`.
**Tests** Through the real Retrofit services: claim, second claim by another device, submit all, submit some, submit nothing, replayed submit, discard restores the earlier status, offline mode, unknown product.
**Done when** Every error code of DS 14.1 can be produced by a test. Route 114 is held by another device.

### P2-03 Database
Depends: P1-04, P1-08. Skills: build-data-layer, write-tests. Tests: own.
**Goal** Room 3 is the single source the UI reads.
**Owns** `core/database/**`
**Read first** DS 15.1 to 15.3.
**Steps**
1. Entities, converters and DAOs of DS 15.2 and 15.3, plus `barcode: String?` on products. `@Upsert`, never `REPLACE`. Imports are `androidx.room3`; every DAO function is `suspend` or returns a `Flow`.
2. `EasyPickDatabase` version 1, schema export on, schema file committed.
3. DAO functions for the transactions of DS 15.5: submit (insert pending), worker success (status, picks, pending row), discard, clear for a new depot or date. Also the reads P2-05 needs: one route, one pending row, the number of stored products of a route, and the route numbers that have picks, a pending row or `HELD_BY_ME`.
4. Hilt module for the database, with `BundledSQLiteDriver`, and for each DAO.
**Tests** In-memory database under Robolectric with `AndroidSQLiteDriver` (the bundled driver has no Intel Mac library for unit tests; don't use `sqlite-bundled-jvm`): a refresh keeps picks; `replaceAll` keeps products of kept routes and removes those of missing routes; an empty list clears; `insertIfAbsent` keeps the local pick; each transaction is all or nothing.
**Done when** `core/database/schemas/**/1.json` is committed. No entity is used outside `:core:database` and `:core:data`.

### P2-04 Settings store
Depends: P1-04, P1-08. Skills: build-data-layer, write-tests. Tests: own.
**Goal** Typed settings with defaults, no string keys outside this module.
**Owns** `core/datastore/**`
**Read first** DS 6.1 (target column), feature spec 5.6 (FIX rules), 5.12.
**Steps**
1. An internal `@Serializable` `StoredSettings` in a typed JSON DataStore, mapped to `AppSettings` of `:core:model`: `deviceId`, `depotCode = "101"`, `salesDate: LocalDate?` (null means today), `routeGroup: ProductGroup?`, `theme` (System, Light, Dark), `dynamicColor = false`, `soundsEnabled = true`, `onboardingCompleted = false`, `analyticsConsent = false`, `serverAddress: ServerAddress?`, `routeFilter`, `productFilter`.
2. `deviceId` is a random UUID created once, atomically.
3. A corrupted file falls back to defaults and is logged. Serializer, factory and `updateData` signatures: skill `build-data-layer`, `references/client-and-settings.md`. `salesDate` is stored as ISO text.
4. Hilt module and `SettingsDataSource` with a `Flow<AppSettings>` and one suspend function per change.
**Tests** Defaults, each setter, two parallel first reads give the same `deviceId`, corruption fallback, a sales date of every month round-trips.
**Done when** No setter takes the whole `AppSettings`.

### P2-05 Repositories and sync
Depends: P1-07, P2-01, P2-02, P2-03, P2-04, P2-06, P1-08. Skills: build-data-layer, write-tests. Tests: own.
**Goal** Offline-first repositories and reliable submission.
**Owns** `core/data/**`
**Read first** DS 15.4, 15.5 and the regression list in DS 16.
**Steps**
1. Mapping functions between entities and domain models, one file per area.
2. `OfflineFirstRouteRepository`, `OfflineFirstPickingRepository`, `DefaultStatisticsRepository`, `DefaultTicketRepository`, `DefaultSettingsRepository`, all `internal`, bound with `@Binds`.
3. Behaviour as the table in DS 15.5. Status refresh is a function; the timing belongs to the ViewModel. Fixed points (`decisions.md`):
   - Repository functions take no depot or date. Each call awaits `settings.filterNotNull().first()` and uses `salesDate ?: LocalDate.now(clock)` (null means today). `submit` stores both in the outbox row, and the worker sends the row's values.
   - `claim`: on `Offline` or `Timeout` it succeeds when the local row is `HELD_BY_ME` and the route's products are stored. On success it writes `SERVING` and `HELD_BY_ME`. On 409 it refreshes statuses and returns the failure.
   - `submit`: with no picks it returns `Api(NOTHING_PICKED)` and writes nothing. When the route's row is `FAILED` with `LOCK_REQUIRED`, it claims the lock first; if that fails it returns the failure and the row stays `FAILED`. Then it writes `PENDING` and enqueues.
   - `discard`: cancels the work, deletes picks and the pending row, then deletes the lock and returns that result, so `Offline` tells the screen the lock stays.
   - `refreshStatuses` skips routes with a pending submission.
4. `setWorkDay` with the same depot and date returns `CHANGED` and clears nothing. Otherwise: picks are waiting when any pick or pending row (`PENDING` or `FAILED`) is stored, for any route; then with `discardPicks = false` it changes nothing and returns `PICKS_WAITING`. Else, for each route with picks, a pending row or `HELD_BY_ME`, cancel its work and try to delete the lock under the old depot and date, ignoring a failure; then clear picks, pending rows and server tables, and save the settings.
5. `SubmitPicksWorker` as `@HiltWorker` with the result table of DS 15.5. Unique work per route.
6. `internal interface SubmissionScheduler { fun schedule(routeNumber: Int); fun cancel(routeNumber: Int) }` hides WorkManager. The work is named `submit-picks-<routeNumber>`; `cancel` calls `cancelUniqueWork` with that name.
7. Settings in memory: one application-scoped `StateFlow<AppSettings?>`. From it implement `ServerAddressProvider` and the device id source of `:core:network`, and `AnalyticsConsent` of `:core:analytics`. Before settings are read, the address and the device id are null. Every network call, the worker's too, awaits the settings first, so no request leaves without them.
**Tests** Turbine for flows; a real in-memory database with a fake remote source. Refresh failure keeps data. Local picks win. Submit, retry, 4xx to `FAILED`, discard while offline doesn't throw. Worker tests for 200, 500 and 409.
**Done when** These lines of the regression list in DS 16 have a test with a matching name: all, some and none picked; saving picks keeps a product's groups and names; an empty route list from the server clears the stored routes; discarding offline does not crash; the sales date reaches the server call unchanged (null sends today); a changed server address applies to the next request. The other lines belong to P1-04, P2-01, P2-04 and P3-02.

### P2-06 Analytics
Depends: P1-04, P1-08. Skills: write-tests. Tests: own.
**Goal** Typed events that go to every configured tracker, and to none without consent.
**Owns** `core/analytics/**`
**Read first** Architecture 10; DS 14.4 (event list).
**Steps**
1. Public: `AnalyticsTracker { fun track(event: AnalyticsEvent) }`, `CrashReporter { fun record(error: Throwable) }`, `AnalyticsConsent { val granted: Flow<Boolean> }`. The sealed `AnalyticsEvent`: `AppOpened`, `RouteOpened(number)`, `ProductOpened(number)`, `RouteSubmitted(number, status)`, `ScanUsed(target)`, `ScreenViewed(name)`. No free text and nothing personal.
2. Internal `TrackerBackend { fun setEnabled(enabled: Boolean); fun send(name: String, params: Map<String, Any>) }` with three implementations:
   - `LogBackend`: Timber, always active, sends nothing off the device.
   - `FirebaseBackend`: only if `FirebaseApp.getApps(context)` is not empty. `setEnabled` switches the collection of Analytics and Crashlytics.
   - `MixpanelBackend`: only if the token is not blank. The instance is created when consent is given for the first time, never earlier: `MixpanelAPI.getInstance(context, token, false, MixpanelOptions.Builder().serverURL("https://api-eu.mixpanel.com").build())`. `false` turns automatic events off. Don't set `autocaptureOptions`; autocapture is then off. Enabling calls `optInTracking()`, disabling calls `optOutTracking()`. No session replay library.
3. `DefaultAnalyticsTracker` gets the list of active backends, `AnalyticsConsent` and the application scope. Any number of backends can be active. Until consent is known, and without consent, only the log gets events. Withdrawn consent stops the others at once.
4. Mixpanel token: `buildConfigField` from the Gradle property `MIXPANEL_TOKEN`, else the environment variable `MIXPANEL_TOKEN`, else empty. The local source is `$H/.revamp/secrets/mixpanel.properties`: export it before a Gradle run (`set -a; . $H/.revamp/secrets/mixpanel.properties; set +a`). The build files never name that path. Turn on `buildConfig` for this module. The token is never written into a tracked file.
5. Manifest of this module: `firebase_analytics_collection_enabled`, `firebase_crashlytics_collection_enabled` and `google_analytics_adid_collection_enabled` are `false`. Consent decides in every build type, so a debug build can be used to check the connection.
6. `CrashReporter` goes to Crashlytics when Firebase is active and consent is given, else to the log. `AnalyticsConsent` is bound in `:core:data` (P2-05).
**Tests** Event to name and parameters; names have at most 40 characters in snake case; backend choice for all four combinations of Firebase and Mixpanel; nothing leaves before consent; two active backends both get the event; withdrawn consent stops both; the log works alone.
**Done when** The app builds and starts with no `google-services.json` and no token. No module except this one imports Firebase or Mixpanel.
