# 03 - Data and Backend Spec (as-is) + Target Proposal

Audience: implementation agents. You do not need to open the old code to implement the data layer; everything you need is here.
Part A (sections 1-12) = what exists. Part B (sections 13-16) = what to build. Section 17 = open decisions for the project owner.

## 0. How to read this document

**Path shorthand** (all relative to the Android repo root unless noted):

| Short | Full path |
|---|---|
| `DS/` | `data_source/src/main/java/com/*/easypick/data_source/` |
| `REPO/` | `repository/src/main/java/com/*/repository/` |
| `MODEL/` | `data/src/main/java/com/*/data/easy_pick_models/` |
| `COMMON/` | `common/src/main/java/com/*/common/` |
| `BIZ/` | `business/src/main/java/com/*/business/` |
| `APP/` | `easy_pick/src/main/java/com/*/easypick/` |
| `BS/` | `buildSrc/src/main/kotlin/com/*/gradle/` |
| `KTOR/` | `$H/../../../Ktor/EasyPick/` (separate project, not a git repo) |

**Evidence labels**

- **[RUN]** = verified by running the server's already compiled classes (`KTOR/build/classes`, newer than the sources) on localhost and calling it with curl. Run with Ktor 1.3.1 jars because the project's own version, 1.3.2, is not on Maven Central (404).
- **[CODE]** = read directly from source. This is the default when no label is given.
- **[DERIVED]** = consequence reasoned from the code, not executed (the Android app was not built or run).

### 0.1 The 12 facts that matter most

1. The app has two backends, a private server called "Private" here (Retrofit) and "Cloud" (Firestore). **The Firestore one never worked**: result parsing is commented out, so it can only emit empty lists, or nothing at all (section 3).
2. On first launch the app uses **Cloud**, not Private, although the settings screen says Private is the default (section 4.1).
3. `POST /updateRouteStatus` **always returns 403** for the body the app sends [RUN]. The failure is swallowed, and `GET /products` changes the status to `Serving` as a side effect, which hides it (section 2.4).
4. Saving a route where **every** product is picked leaves it `Serving`; saving one with **any unpicked** product marks it `Served` [RUN]. The server rule is inverted (section 12.3).
5. The server says `PartiallyServed`, the app expects `PartialServed`; partially served routes show as `NotServed` (section 2.4).
6. `Group` is serialised with `Object.toString()`, so saving a route **erases every product's groups** on the server [RUN].
7. Selecting "Non IPNC" as route preference makes `/routes` return HTTP 500 [RUN].
8. After changing the server IP, the first request goes to the new server and later ones go to the **old** one until the process restarts (section 4.3).
9. Cleartext HTTP is allowed for exactly one hardcoded LAN IP, so any other configured server cannot work (section 4.4).
10. "Papers saved" is **`Random.nextLong(500, 4001)`** per day on the server. There is no real formula (section 12.2).
11. `upc` means **units per crate**, NOT Universal Product Code. Products have no barcode field.
12. The old repository handled credentials badly: nothing from its configuration is reused (section 10).

---

# PART A - AS-IS

## 1. Domain models

Module `data`, package `com.<old>.data.easy_pick_models`. All are plain Kotlin classes, but the module is an Android library only because of `Parcelize`.

### 1.1 Route - `MODEL/route/Route.kt:6-13`

`data class`, `@JsonClass(generateAdapter = true)` (but no Moshi codegen processor is configured, so reflection via `KotlinJsonAdapterFactory` is used).

| Field | Type | Mutable | Nullable | Default | In server JSON? |
|---|---|---|---|---|---|
| `number` | Int | var | no | `0` | yes |
| `description` | String | val | no | `"NA"` | yes |
| `translatedDescription` | String | var | no | `= description` | **no** (server sends `descriptionArabic`, ignored by the app) |
| `group` | List\<Group\> | val | no | `listOf()` | yes |
| `routeStatus` | RouteStatus | var | no | `NotServed` | yes |

### 1.2 Product - `MODEL/product/Product.kt:7-21`

Regular `class` (NOT a data class, so `equals` is identity), `java.io.Serializable`, `@JsonClass(generateAdapter = true)`.

| Field | Type | Mutable | Default | Meaning |
|---|---|---|---|---|
| `number` | Int | val | `0` | Item number, unique in the seed data |
| `description` | String | val | `"NA"` | English description |
| `translatedDescription` | String | var | `= description` | Filled on device by ML Kit; not in server JSON |
| `truckStock` | String | val | `"NA"` | `"crates/pieces"`, e.g. `"10/12"` |
| `freshLoad` | String | val | `"NA"` | `"crates/pieces"` |
| `totalStock` | String | **var** | `"NA"` | `"crates/pieces"`; **overwritten with the picked quantity** on pick |
| `group` | List\<Group\> | val | `listOf()` | |
| `upc` | Int | val | `0` | **Units per crate** |
| `productStatus` | ProductStatus | var | `NotPicked` | |
| `editedCrates` | Int | var (body) | `0` | Never written by any code; the pick dialog always starts at 0 |
| `editedPieces` | Int | var (body) | `0` | Never written by any code |

### 1.3 Enums (declared as sealed classes with `object`s)

| Type | App values | Server values | File |
|---|---|---|---|
| `RouteStatus` | `NotServed`, `Serving`, `Served`, **`PartialServed`** | `NotServed`, `Serving`, `Served`, **`PartiallyServed`** | `MODEL/route/RouteStatus.kt:3-8`, `KTOR/src/data_source/models/RouteStatus.kt:3-8` |
| `ProductStatus` | `Picked`, `NotPicked`, `PartiallyPicked` | same | `MODEL/product/ProductStatus.kt:3-7` |
| `Group` | `Bakery`, `Poultry`, `Dairy`, `IPNC`, `NonIPNC`, `Customer` | same (`GroupType`) | `MODEL/Group.kt:3-10` |

`IPNC` / `NonIPNC` are never expanded anywhere in the code. Do not invent a meaning; keep the label.

Status colours (`APP/views/utils/binding_adapters/StatusBindingAdapters.kt:13-43`): route NotServed=green, Serving=blue, Served=red, PartialServed=baby_pink; product Picked=red, NotPicked=green, PartiallyPicked=baby_pink.

### 1.4 Other models

| Model | Fields | File |
|---|---|---|
| `RouteServiceStatus` (class) | `number: Int`, `status: RouteStatus` | `MODEL/route/RouteServiceStatus.kt:3` |
| `RouteAccessibility` (data) | `number: Int`, `status: RouteStatus`, `isAccessible: Boolean` | `MODEL/route/RouteAccessibility.kt:3` |
| `Statistics` (data, Parcelable) | `numberOfPhysicalPapersSaved: Long`, `statisticsData: List<StatisticsData>` | `MODEL/statistics/Statistics.kt:7-10` |
| `StatisticsData` (data, Parcelable) | `date: Float` (epoch millis in a Float), `papersSaved: Long` | `MODEL/statistics/StatisticsData.kt:7` |
| `AppUpdate` (data) | `appVersionNumber: Int = 0`, `updateDescription: String = ""`, `isMandatoryUpdate: Boolean = false`, `isForceUpdate: Boolean = false`, `intermediateRelaxTime: Long = 0` (ms) | `MODEL/AppUpdate.kt:3-9` |
| `DataConfiguration` (data) | `salesDate: String?`, `depotCode: String?`, `routeGroup: String?` | `MODEL/DataConfiguration.kt:3` |
| `NetworkConfiguration` (data) | `var serverIpAddress: String?`, `var serverPort: String?` | `MODEL/NetworkConfiguration.kt:3` |
| `User` (data) | `userName: String?`, `userId: Int` | `MODEL/User.kt:3` (login is dead code) |
| `Result<out T: Any>` (sealed) | `Fetching`, `Success(data: T)`, `Error(exceptionMessage: String = "Error Occurred")` | `MODEL/Result.kt:5-9` |
| `Filters` (data, Parcelable) | 16 Booleans, all default `false`: `noFilter, sortOrderAscending, sortOrderDescending, sortWithXNumber, sortWithXDescription, statusServed, filterByAllSubCategory1, filterBySubCategory1Dairy, filterBySubCategory1Poultry, filterBySubCategory1Bakery, filterByAllSubCategory2, filterBySubCategory2IPNC, filterBySubCategory2NonIPNC, customerOnly, allowMultipleFilters, persistFilters` | `MODEL/filter/Filters.kt:7-24` |
| `CratesAndPieces` (data) | `val crates: Int, var pieces: Int, var totalUnits: Int, var upc: Int` | `BIZ/CratesPieces.kt:3` |
| `AppDataConfiguration` (sealed) | `NetworkConfiguration`, `DataConfiguration`, `Home` (where to go after launch) | `REPO/utils/AppDataConfiguration.kt:3-7` |
| UI models `UpdateProduct(position, product, cratesAndPieces, dialogHeight)`, `HighlightItem(indexPos, dialogHeight)`, `ItemsDetail(pickedItems, totalItems)` | | `APP/view_models/ProductListViewModel.kt:107-122` |

Server-only: `Route.token: String = ""` (`KTOR/src/data_source/models/Route.kt:13-14`). The `@Expose(serialize = false)` has no effect because the server uses a plain `Gson()`; the token IS sent to clients [RUN].

### 1.5 Custom JSON adapters (Moshi) - `MODEL/adapters/`

| Adapter | toJson | fromJson | Problem |
|---|---|---|---|
| `JsonParsingGroupAdapter.kt:7-25` | `group.toString()` | exact string match; unknown or null -> `null` | `toString()` of a plain `object` is `com.<old>...Group$Bakery@<hash>`, not `Bakery`. Also puts `null` in a `List<Group>` typed as non-null |
| `JsonParsingProductStatusAdapter.kt:8-27` | `NotPicked` / `PartiallyPicked` / `Picked` | unknown or null -> `NotPicked` | silent fallback hides contract errors |
| `JsonParsingRouteStatusAdapter.kt:8-30` | `Serving` / `NotServed` / `PartialServed` / `Served` | unknown or null -> `NotServed` | server value `PartiallyServed` is unknown -> becomes `NotServed` |

Registered in `APP/di/hilt/AppModule.kt:19-27` in the order RouteStatus, Group, ProductStatus, `KotlinJsonAdapterFactory`.

## 2. Backend endpoints

### 2.1 Server basics

- Ktor 1.3.2, Netty, Gson. All routes are in `KTOR/src/Application.kt:37-216`.
- Host is hardcoded to one LAN IP, port 8080, `PORT` env overrides the port (`KTOR/resources/application.conf:3-5`).
- State is in memory only: 31 routes, each linked to its own copy of the same 250 products. A restart resets everything.
- No authentication, no TLS, no versioning, no `StatusPages` (error handler).
- Every success body is JSON text sent with `Content-Type: text/plain; charset=UTF-8` [RUN]. Retrofit's Moshi converter ignores the content type, so the app copes.
- Errors: unhandled exception -> **HTTP 500, empty body**. Business refusal -> **HTTP 403, empty body**, explanation only in the HTTP/1.1 *reason phrase* [RUN]. HTTP/2 has no reason phrase, so this design cannot survive an upgrade.

### 2.2 Headers sent by the app on every request (`DS/web/WebService.kt:76-90`)

| Header | Value source | Used by server for |
|---|---|---|
| `app-version` | `data` module `BuildConfig.VERSION_CODE` (`100`) | token only |
| `app-build-type` | `data` module `BuildConfig.BUILD_TYPE` | token only |
| `device-os-version` | `Build.VERSION.RELEASE` | token only |
| `device-sdk-version` | `Build.VERSION.SDK_INT` | token only |
| `device-name` | `Build.MODEL` | token only |
| `device-manufacturer` | `Build.MANUFACTURER` | token only |
| `device-serial-number` | reflection on `Build.SERIAL` (`"unknown"` on Android 9+, because the app targets SDK 29 [DERIVED]) | token only |
| `depot-code` | pref `DEPOT_CODE` | token only (**data is not filtered by depot**) |
| `sales-date` | pref `SALES_DATE` (epoch millis as text), or `"0"` when missing (see 6.2) | token only (**data is not filtered by date**) |
| `route-preference` | pref `ROUTE_PREFERENCE` | filters routes and products, and is part of the token |

"Device token" = those ten values joined with `-`, with a trailing `-` (`KTOR/src/Application.kt:219-266`). It decides who owns a route. Consequences: two devices of the same model with unknown serials are the same owner; changing depot, date or preference makes a device lose its own route; the token is public in `/routes`.

Optional response header `app-update` (JSON of `AppUpdate`) is parsed by the app (`WebService.kt:93-104`), but the server never sends it. The catch block there catches Gson's `JsonSyntaxException` while Moshi does the parsing, so a malformed header would fail the whole request.

### 2.3 Endpoint table

| # | Method + path | Params | Body | Success |
|---|---|---|---|---|
| 1 | `GET /` | - | - | plain text health message |
| 2 | `GET /routes` | header `route-preference` | - | array of routes |
| 3 | `GET /routesStatus` | header `route-preference` | - | array of `{number,status}` |
| 4 | `GET /routeStatus` | query `routeNumber` Int | - | `{number,status,isAccessible}` |
| 5 | `GET /products` | query `routeNumber` Int; header `route-preference` | - | array of products. **Side effect: sets the route to `Serving` and takes ownership** |
| 6 | `GET /statistics` | query `fromDate`, `toDate` (epoch millis; defaults `1590949800000`, `1593455400000`) | - | statistics object |
| 7 | `GET /appUpdate` | - | - | app update object |
| 8 | `POST /updateRouteStatus` | query `routeNumber` | raw text status name | JSON string, e.g. `"Serving"` |
| 9 | `POST /updateRouteData` | query `routeNumber` | JSON array of products (whole list) | JSON string, new route status |
| 10 | `POST /discardChanges` | query `routeNumber` | - | JSON string `"Changes Discarded"` |
| 11 | `POST /uploadReport` | - | multipart | plain text |

Real responses [RUN]:

```json
// GET /routes   ("token" leaks; it is "" until a device opens the route)
[{"token":"","number":140,"description":"Corner Market","descriptionArabic":"...",
  "group":["Bakery","Dairy","Poultry"],"routeStatus":"NotServed"}]

// GET /routesStatus
[{"number":140,"status":"NotServed"},{"number":236,"status":"PartiallyServed"}]

// GET /routeStatus?routeNumber=140
{"number":140,"status":"NotServed","isAccessible":true}

// GET /products?routeNumber=140   (250 items, about 60 KB)
[{"number":1701,"description":"Fresh Milk Full Fat 1L","descriptionArabic":"...","truckStock":"10/12",
  "freshLoad":"19/22","totalStock":"15/10","group":["Bakery","Dairy","Poultry"],"upc":12,
  "productStatus":"PartiallyPicked"}]

// GET /statistics?fromDate=1590949800000&toDate=1591209000000   (values are random on every call)
{"numberOfPhysicalPapersSaved":7929,"statisticsData":[
  {"date":1.59094984E12,"papersSaved":3688},{"date":1.59103622E12,"papersSaved":2559},{"date":1.59112259E12,"papersSaved":1682}]}

// GET /appUpdate
{"appVersionNumber":100,"updateDescription":"1. Fine tuned lots of logical functions.\n2. Added support for force and mandatory update.",
 "isMandatoryUpdate":true,"isForceUpdate":false,"intermediateRelaxTime":120000}
```

Error behaviour by endpoint [RUN]:

| Case | Result |
|---|---|
| `routeStatus` / `products` with unknown, missing or non-numeric `routeNumber` | 500, empty |
| `routes`, `routesStatus` or `products` with `route-preference` that is 3+ characters and not an enum name (e.g. `Non IPNC`) | 500, empty |
| `route-preference` shorter than 3 characters (`NA`, empty) or `No Preference` | no filtering |
| `products` on a route owned by another device | 403, reason "You are not the owner of this route, ..." |
| `products` on a `Served` or `PartiallyServed` route | 403, reason "Cannot change the status, you are not authorized" |
| `products` on a `Serving` route with an empty token (seeded that way) | 200, caller becomes the owner |
| `updateRouteStatus` body `Served` | 403 |
| `updateRouteStatus` body anything except `Serving` / `Served` | treated as `NotServed` -> 403 always |
| `discardChanges` on an unknown route | 200, silently ignored |
| `statistics` with from > to | 200, `{"numberOfPhysicalPapersSaved":0,"statisticsData":[]}` |
| `uploadReport` when `uploads/reports/` does not exist | 500 |

`discardChanges` sets `NotServed` and clears the token, but does **not** restore product data [RUN], and does not check ownership: any client can reset any route.

`uploadReport` (`Application.kt:195-215`): writes to `uploads/reports/<client supplied file name>` (path traversal risk), and keeps file name/description in variables shared by all requests (race). The app never calls it.

### 2.4 App (Retrofit) versus server: every mismatch

Retrofit interfaces: `DS/web/api/{RoutesApi,ProductsApi,StatisticsApi,AppUpdateApi}.kt`.

| # | App | Server | Effect |
|---|---|---|---|
| M1 | `POST updateRouteStatus` with `@Body RouteStatus` -> body is `"Serving"` **with JSON quotes** (`RoutesApi.kt:24-28`) | compares raw text to `Serving` without quotes (`Application.kt:140-154`) | falls to `else` -> `NotServed` -> **403 every time** [RUN]. Swallowed and logged in `APP/view_models/RouteSelectionViewModel.kt:85-93` |
| M2 | `PartialServed` | `PartiallyServed` | parsed as `NotServed`: wrong colour, route looks open, then opening it gives 403 |
| M3 | sends `Group.toString()` in `updateRouteData` | cannot map it -> `null` | all groups become `[null,...]` on the server after the first save [RUN]; group filters then never match |
| M4 | does not send `descriptionArabic` | expects it | Arabic text is deleted from the server's products after a save [RUN] |
| M5 | expects `translatedDescription` | sends `descriptionArabic` | human-written Arabic is ignored and replaced by on-device machine translation |
| M6 | preference spinner value `Non IPNC` (`easy_pick/src/main/res/values/arrays.xml:57`) | enum `NonIPNC` | 500 [RUN] |
| M7 | sends `depot-code`, `sales-date` | only used in the token | depot and date have no effect on data |
| M8 | `StatisticsData.date: Float` | `Float` too | a Float at this size has steps of 131,072 ms (about 2.2 minutes); a midnight timestamp can land on the previous day |
| M9 | `getStatistics(depotCode, ...)` receives a hardcoded `1` (`StatisticsViewModel.kt:29`) | no such parameter | dropped silently |
| M10 | waits for header `app-update` | never sent | dead code |
| M11 | `AppUpdate` valid only if version > 100 | sends exactly 100 | an update is never offered |
| M12 | ignores `token` | sends it | ownership tokens leak |
| M13 | ticket upload goes to Firebase Storage | has `/uploadReport` | the server endpoint is unused |

## 3. Firebase usage

The default `FirebaseApp` comes from `google-services.json`. A second, **redundant named app** is created with hardcoded project id, app id and API key in `DS/firebase/InitializeFirebase.kt:15-24`, called from `APP/MainActivity.kt:40`. No code ever uses the named instance. There is no Firebase Auth, so any working read or write needs security rules open to everyone.

| Product | Path / event | Operation | Fields | Reality |
|---|---|---|---|---|
| Firestore | `Depots/{depotCode}/Routes` | snapshot listener (`DS/firebase/implementation/FirebaseRoutesDataSourceImplementation.kt:32-56`) | intended = `Route` fields | mapping commented out (lines 46-49): **emits an empty list** if documents exist; if the collection is empty or the listener fails it emits **nothing**, so the screen loads forever |
| Firestore | `Depots/{depotCode}/Routes/{routeNumber}/Products` | snapshot listener (`FirebaseProductsDataSourceImplementation.kt:36-67`) | intended = `Product` fields | same behaviour (lines 57-60) |
| Firestore | `Depots/{depotCode}/Routes` | snapshot listener (`FirebaseStatisticsDataSourceImplementation.kt:36-48`) | - | listener is never removed (leak); always returns `Statistics(0, [])` |
| Firestore | `Tickets/{ticketNumber}` | `set()` (`FirebaseTicketDataSourceImplementation.kt:56-75`) | `ProofsPath: String`, `TicketDescription: ""` (always empty), `TicketType: String` | **never called** (line 38 commented) |
| Storage | `Tickets/{ticketNumber}/{ticketNumber}_{random 1000..9998}` | `putFile` per attachment (lines 26-51) | file bytes | the only working write. Fire and forget: success is reported before the upload finishes; failures are only logged |
| Analytics | `app_open` | `easy_pick/src/main/java/com/*/AndroidApplication.kt:43-45` | `start_date` | |
| Analytics | `activity_started` | `APP/lifecycle_handlers/ActivityLifecycleHandler.kt:42-44` | `start_date` | |
| Analytics | `route_selected` | `APP/adapters/RoutesAdapter.kt:227-229` | `route_number` | |
| Analytics | `product_detail_dialog` | `APP/views/screens/ProductDetailsDialog.kt:125-128` | `item_id` = product number, `item_name` = description | |
| Crashlytics | - | plugin + dependency only | - | no API call; automatic crash capture only |

Firebase "implementations" that do nothing: `checkAppUpdate()` returns `null`; `getAllRoutesStatus()` emits one empty list; `getRouteStatus()` returns `NotServed, isAccessible = true`; `updateRouteStatus()` and `discardAllChanges()` are empty; `updateRouteData()` returns `Served` without writing.

An empty depot code gives the path `Depots//Routes`, which Firestore rejects as invalid [DERIVED].

Analytics is reached through a mutable global, `var FIREBASE_ANALYTICS: FirebaseAnalytics?` (`COMMON/logging/Analytics.kt:5`).

**Ticket feature**: the user's feedback text and ticket type are passed down and then dropped. With no attachments nothing is stored at all, yet the user sees "Ticket Created". Ticket number = `ddMMyyyyHHmmss` + random 1000..9998 (`REPO/implementations/TicketRepositoryImplementation.kt:24-29`). Limits: max 6 files; MIME `image/*`, `audio/*`, and `video//*` (typo, so video does not match) (`APP/utils/MimeTypes.kt:7,12-16`). Types: Bug, Feature, Feedback, Crash, UI Fix.

## 4. Data source selection and network setup

### 4.1 Runtime choice

`DS/AppDataSourceType.kt:11-23` reads pref `"Data Source"`: value `"Private"` -> web, **anything else (including missing) -> Cloud (Firebase)**. There is no mock source.

`APP/di/hilt/DataSourceModule.kt` calls it inside each `@Provides`:

| Provider | Scope | Consequence |
|---|---|---|
| `AppUpdateDataSource` (31-45) | `@Singleton` | frozen for the process lifetime |
| `RouteDataSource` (47-60) | none | re-evaluated per injection |
| `ProductsDataSource` (62-79) | `@Singleton` | frozen |
| `StatisticsDataSource` (81-93) | none | re-evaluated |
| `TicketDataSource` (95-108) | `@Singleton` | always Firebase |

Problems [DERIVED]:

- **First launch = Cloud = empty data.** The `defaultValue="Private"` in `easy_pick/src/main/res/xml/app_settings_preferences.xml:31-39` is only written to preferences once the settings screen is opened.
- **Half switch.** Changing the setting only recreates the Activity (`APP/views/screens/SettingsScreen.kt:66-70`). Routes then come from the new source while products can still come from the old one until process death.
- **Release builds are always Cloud.** The check uses `Private.javaClass.simpleName`. Release enables R8 with no keep rules (`easy_pick/proguard-rules.pro` is only comments), so the class is renamed and never equals `"Private"`.

### 4.2 WebService - `DS/web/WebService.kt`

- `DEFAULT_URL` = `http://<hardcoded LAN IP>:8080/` (line 27).
- URL = `"http://" + ip + ":" + port + "/"` from preferences (130-135). If the string is shorter than 10 characters, the default is used (121).
- Read timeout 10 s, connect timeout 10 s, write timeout default (10 s) (65-68). No retry policy, no cache, no call timeout.
- Body logging in debug builds (70-74).
- A new API proxy is created on every property access (38-53).
- Headers are recomputed on every request from SharedPreferences (77).

### 4.3 Stale URL bug [DERIVED]

1. `private var retrofit = buildRetrofit()` (line 35) runs first and sets `serverIp`. Then line 36 resets `serverIp` to `DEFAULT_URL`.
2. `getRetrofitService()` (55-60) compares `serverIp` with the preference. When they differ it builds a new Retrofit and returns it, but **never stores it in `retrofit`**, while `serverIp` is updated.
3. On the next call the strings match, so the **original** `retrofit` (old URL) is returned.

Result: after the user changes the IP, request 1 goes to the new server, request 2 onwards to the old one, until restart. This also hits **first-time setup**: `WebService` is created at app start (injected through `AppUpdateFlow` in `AndroidApplication.kt`), before the user has entered an address, so the "old" server is then `DEFAULT_URL`.

### 4.4 Other network problems

- `easy_pick/src/main/res/xml/network_security_config.xml:3-5` permits cleartext only for the hardcoded LAN IP. With target SDK 29, any other IP the user enters is blocked.
- Port is only checked for "not blank" (`APP/views/screens/NetworkConfigurationScreen.kt:81-90`). `The custom `EditText`` replaces the XML `maxLength=4` with a 9-digit filter, so `99999` can be saved. OkHttp rejects that port, `WebService` is created during `Application` injection, so the app would crash on every start until its data is cleared [DERIVED].
- `Util.isValidIPAddress` (`APP/utils/Util.kt:29-53`) accepts IPv4 only, no host names.

## 5. Repositories

All implementations are unscoped, `@Inject constructor`, bound with `@Binds` in `APP/di/hilt/RepositoryModule.kt`. They are one-line pass-throughs to the data source: **no mapping, no caching, no error handling, no dispatcher switching**. `@WorkerThread` on `RoutesRepository` is only a lint hint.

| Interface (`REPO/api/`) | Method | Async type | Web behaviour |
|---|---|---|---|
| `RoutesRepository` | `suspend getAllRoutes(): Flow<List<Route>>` | cold flow, one emission | GET, then translates every description one by one. **Empty list -> no emission** |
| | `suspend getAllRoutesStatus(): Flow<List<RouteServiceStatus>>` | infinite cold flow | polls every **3,000 ms**; the first exception ends it for good |
| | `suspend getRouteStatus(routeNumber: Int = 0): RouteAccessibility` | suspend | |
| | `suspend updateRouteStatus(routeNumber: Int, statusCategory: RouteStatus)` | suspend | always fails (M1) |
| `ProductsRepository` | `suspend getAllProducts(routeNumber: Int): Flow<List<Product>>` | cold flow, one emission | as routes; 250 sequential translations before the UI gets anything |
| | `suspend updateRouteData(routeNumber: Int, products: List<Product>): RouteStatus` | suspend | sends the entire list |
| | `suspend discardAllChanges(routeNumber: Int)` | suspend | |
| `StatisticsRepository` | `suspend getStatistics(depotCode: Int, fromDate: Long, toDate: Long): Flow<Statistics>` | returns a `StateFlow` built per call | `depotCode` ignored |
| `AppUpdateRepository` | `suspend checkAppUpdate(): AppUpdate?` | suspend | all exceptions -> `null` |
| `TicketRepository` | `suspend uploadFiles(type: String, feedback: String, files: List<Uri>?): String` | suspend | returns the ticket number immediately |
| `ApplicationRepository` | 19 synchronous methods over SharedPreferences (section 6) | blocking | called from the main thread |

`suspend fun` returning `Flow` is redundant everywhere; the new API should use plain `fun ...: Flow<T>`.

`ApplicationRepository.checkAppDataIsConfigured()` (`REPO/implementations/ApplicationRepositoryImplementation.kt:115-122`) decides the start destination: network not configured -> `NetworkConfiguration`; else data not configured -> `DataConfiguration`; else `Home`. **Keep this rule** (in demo mode the network step is satisfied automatically).

On-device translation (`COMMON/machine_learning/translation/OnDeviceTextTranslation.kt`): ML Kit English -> app locale, global object, falls back to the source text on failure. The translator is closed in every `onActivityStopped` (`ActivityLifecycleHandler.kt:70-75`) and not reopened on start.

## 6. SharedPreferences -> DataStore migration

One file: `com.<old>.easypick_preferences` (`DS/local_data_source/implementations/SharedPreferenceDataSourceImplementation.kt:122`). It is the same file as `PreferenceManager.getDefaultSharedPreferences`, so settings-screen keys and app keys share it.

### 6.1 Key table

Getter fallbacks: String `""`, Int `0`, Long `0`, Boolean `false`.

| Key (exact string) | Stored type | Written by | Read by | Target DataStore field |
|---|---|---|---|---|
| `NETWORK_CONFIGURATION_SERVER_IP` | String | `ApplicationRepository.setNetworkConfiguration` | same repo, `WebService` | `serverHost: String` |
| `NETWORK_CONFIGURATION_SEVER_PORT` (typo is in the key) | String | same | same | `serverPort: Int` |
| `NETWORK_CONFIGURATION_STATUS` | Boolean | same (always `true`) | launch routing | drop; derive from host being present |
| `SALES_DATE` | String holding epoch millis | `setDataConfiguration` | `getDataConfiguration`, `RequestHeaders` | `salesDate: LocalDate` stored as ISO text |
| `DEPOT_CODE` | String (UI digits only) | same | same | `depotCode: String` |
| `ROUTE_PREFERENCE` | String: `No Preference`, `Bakery`, `Poultry`, `Dairy`, `IPNC`, `Non IPNC` | same | same | `routeGroup: ProductGroup?` (null = no preference) |
| `DATA_CONFIGURATION_STATUS` | Boolean | same (always `true`) | launch routing | drop; derive from depot and date being present |
| `USER_LOGGED_USER_NAME` | String | nobody calls the setter | nobody | drop |
| `USER_LOGGED_USER_ID` | Int | nobody | nobody | drop |
| `USER_LOGGED_IN_STATUS` | Boolean | nobody | nobody | drop |
| `APP_UPDATE` | JSON String | **never**: `setSharedPreferenceJson` body is commented out (lines 52-60) | always returns `null` (94-105) | drop |
| `APP_UPDATE_DENY_COUNTER` | Int | `AppUpdateFlow` | `AppUpdateFlow` | drop with the feature |
| `APP_UPDATE_ELAPSED_TIMER` | Long | `AppUpdateFlow` | `AppUpdateFlow` | drop with the feature |
| `IS_ON_BOARDING_COMPLETED` | Boolean | `OnBoardingScreen` | `LaunchScreen` | `onboardingCompleted: Boolean = false` |
| `App Theme` | String `light` / `dark` / `night` (code fallback `base` = light) | settings screen, `ChangeThemes` voice command | `ThemeSetup` | `theme: ThemePreference` |
| `App Language` | String, one of 15 lowercase names (`english` ... `vietnamese`) | settings screen | `LanguageSetup` | drop; use per-app language (AppCompat locales / `LocaleManager`) |
| `Data Source` | String `Private` / `Cloud` | settings screen | `AppDataSourceType` | drop; becomes a build flavor |
| `Voice Commands` | Boolean, default `false` | settings screen | `ActivityLifecycleHandler` | `voiceCommandsEnabled: Boolean = false` if the feature is kept |

Notes:

- The last four keys come from **translatable string resources**. They are untranslated today, but translating one would silently lose the user's setting. New keys must be code constants.
- `machine_learning` reads extra keys through `PreferenceUtils.kt` (auto search, confirmation time, camera sizes); nothing in the app writes them. Drop them.
- **No data migration is needed.** There is no installed user base for the portfolio app and the old values are unreliable (6.2). Start with a clean DataStore.

### 6.2 Data configuration bugs - do not port

1. Month is off by one: the date picker's zero-based month is used as is (`APP/views/screens/DataConfigurationScreen.kt:89`). 21 June is saved as 21 May.
2. On reopening the screen the date field shows raw epoch millis (`DataConfigurationViewModel.kt:33-35`). Saving again parses that as `dd/MM/yyyy`, fails, and stores `0`.
3. With no saved date the header is `"0"`: today's date is produced as `dd-MMM-yyyy HH:mm:ss` and then parsed as `dd/MM/yy` (`DS/request/RequestHeaders.kt:25-26`).
4. `validateData()` always returns `true` (`DataConfigurationViewModel.kt:66-68`). `DateUtil.validateSalesDate` (sales date within 2 days of today) exists but is never called. Recommended: use this 2-day rule in the new app.

## 7. Threading and error handling

- ViewModels use `viewModelScope.launch(Dispatchers.IO)` + `LiveData.postValue(Result...)`. Dispatchers are hardcoded, so nothing is testable.
- `catch (exception: Exception)` around suspending code also catches `CancellationException`; cancellation can be shown as an error.
- The user sees the raw exception text, e.g. `HTTP 403 You are not the owner of this route, ...` or `Failed to connect to ...`.
- `ProductListViewModel.discardChanges` launches in an unowned `CoroutineScope(Dispatchers.IO)` with **no try/catch**: discarding while offline crashes the app [DERIVED].
- Each delivery of the route list starts **another** infinite polling loop (`RouteSelectionScreen.kt:338` -> `RouteSelectionViewModel.kt:59-72`), and it continues in the background while the screen is on the back stack.
- An empty response never leaves the loading state (no emission). The "no data" view is only reachable through the broken Firebase source.
- Events use `Event<T>` in `LiveData` (`APP/utils/Event.kt`); `routeAccessibility` is plain `LiveData` with a manual "is this the old value" check in `RoutesAdapter.kt:165-172`.

How state reaches the UI: `Result` -> `Fragment.showViewStateAlert(Alert.Loading | Error | NoDataAvailable, message)` in `APP/extensions/ViewStateAlertExtensions.kt`. It casts the Activity to `MainActivity`, hides the whole nav host, and shows one shared full-screen Lottie overlay. Its button calls `onBackPressed()`; there is **no retry anywhere**. Blocking work uses `showProgress(...)`, a dialog.

Route opening flow today (`RoutesAdapter.kt:121-240`): tap -> if `Served`, show an "already served" alert; else confirm dialog -> `getRouteStatus` -> if accessible, fire `updateRouteStatus` (fails, M1) **and** navigate at once -> product screen calls `/products`, which really claims the route.

## 8. Dependency injection graph

Hilt 2.37, everything in `SingletonComponent`.

| Module | Provides | Scope | Problem |
|---|---|---|---|
| `AppModule` (`object`) | `Moshi` | **none** | a new Moshi, with an empty adapter cache, per injection |
| | `Context` without a qualifier | none | hides which context is injected; use `@ApplicationContext` |
| `DataSourceModule` (`class`) | 6 data source interfaces | mixed, see 4.1 | builds classes by hand although they have `@Inject` constructors; creates both backends' dependencies always |
| `RepositoryModule` (`abstract`) | 6 `@Binds` | none | methods named `provide...`; repositories should be `@Singleton` |
| `DataSourceTypeModule` | nothing | - | dead class, not a module |

Other misuse:

- `@Singleton` on interfaces (all of `DS/interfaces`, all Retrofit APIs) has no effect.
- `RequestHeaders` is `@Singleton @Inject` but created with `RequestHeaders(prefs)` by hand on every request and every Firebase call.
- **Activity leaks**: `AppUpdateFlow` and `VoiceRecognitionServer` are `@Singleton` and hold an `Activity`.
- Fragments receive repositories through constructors and a custom `AppFragmentFactory` + `AppNavHostFragment`, skipping the ViewModel.
- `ProductsAdapter` and `ActivityLifecycleHandler` have `@Inject` constructors but are created by hand.
- No qualifiers, no dispatcher injection, no test modules.
- Mutable globals instead of DI: `FIREBASE_ANALYTICS`, `APP_LOCALE`, `APP_SELECTED_LANGUAGE`, `APP_SELECTED_THEME`, `CURRENT_SCREEN`, `IS_HARDWARE_KEYBOARD_AVAILABLE`, and `APP_UPDATE` (a `Channel` in `DS/AppUpdate.kt:6`, unused).

## 9. Gradle

### 9.1 Module graph

```
easy_pick (app) -> common, machine_learning, repository, *_ui, business, data, data_source
repository      -> common, data, data_source, business
data_source     -> common, data, business (declared, unused)
common          -> data
*_ui          -> common
machine_learning, data, business -> (none)
```

Layering problems: the app depends on `data_source` directly; domain models carry Moshi and Android annotations; `common` mixes dates, translation, Firebase Analytics and app update; there are no feature modules.

### 9.2 Versions and configuration

| Item | Value | Where |
|---|---|---|
| Gradle / AGP / Kotlin | 6.7.1 / 4.2.2 / 1.5.20 | wrapper, root `build.gradle.kts:10-11` |
| compileSdk / targetSdk / minSdk | 29 / 29 / 23 | `BS/dependencies/BuildDependencies.kt:16-18` |
| Java / jvmTarget | 1.8 | `BS/MyModulePlugin.kt:116-125` |
| applicationId | not set; falls back to manifest package `com.<old>.easypick` | `easy_pick/src/main/AndroidManifest.xml:3` |
| versionCode / versionName | `100` (digits of 1, 0, 0 concatenated; breaks ordering at two-digit parts) / `1.0.0` | `BuildDependencies.kt:6-12` |
| Build types | `debug`; `release` (minify + shrink in app); `uat` (debuggable, signed with release config) | `MyModulePlugin.kt:32-94` |
| Product flavors | none | |
| Repositories | includes `jcenter()` (shut down) and JitPack | root `build.gradle.kts:3-29` |
| Version catalog | none; constants in `buildSrc` | |

`MyModulePlugin` (id `my-plugin`) applies `kotlin-android` and the removed `kotlin-android-extensions`, and sets SDKs, signing, build types and `BuildConfig` fields for every Android module.

**Release signing is broken** in the old build. Write the new signing setup from scratch.

This build cannot be opened as is with current tooling (Gradle 6.7.1, jcenter, `kotlin-android-extensions`). Plan a build rewrite, not an incremental upgrade.

### 9.3 Dependencies and real usage

"Used" = imported in Kotlin or referenced in XML of a module that declares it.

| Library | Version | Used? | Action |
|---|---|---|---|
| kotlin-stdlib | 1.5.20 | yes | implicit |
| kotlin-reflect | 1.5.20 | no direct use | drop |
| core-ktx | 1.6.0 | yes | update |
| appcompat | 1.1.0 | yes | only if needed for per-app locales |
| constraintlayout | 2.0.0-beta8 | yes (XML) | drop (Compose) |
| material | 1.3.0-alpha02 | yes | replace with Compose Material 3 |
| recyclerview | 1.2.0-alpha05 | yes | drop |
| preference | 1.1.1 | yes in `easy_pick`; not in `machine_learning` | drop |
| annotation | 1.1.0 | yes | keep if needed |
| paging-runtime-ktx | 2.1.2 | **no** | drop |
| legacy-support-v4 | 1.0.0 | **no** | drop |
| lifecycle runtime / livedata / viewmodel | 2.4.0-alpha01/02 | yes | update; no LiveData |
| lifecycle-extensions 2.2.0, `android.arch.lifecycle:*` 1.1.1 | | obsolete | drop |
| navigation (fragment, ui, runtime) | 2.3.0 (safe-args 2.3.5) | yes | replace with Navigation 3 |
| coroutines core / android | 1.4.0 | yes | update |
| sdp-android | 1.0.6 | yes (XML, 40 files) | drop; use design tokens |
| retrofit, converter-moshi | 2.9.0 | only in `data_source`; unused in `easy_pick` and `data` | update |
| okhttp logging-interceptor | 4.2.1 | yes | update |
| moshi, moshi-kotlin | 1.12.0 | yes | replace with kotlinx.serialization (see 13.3) |
| moshi-adapters | 1.8.0 | **no** | drop |
| gson | **not declared**, arrives transitively; imported in 5 `data_source` files | only `JsonSyntaxException` and dead imports | drop |
| hilt-android / compiler | 2.37 | yes | update, use KSP |
| hilt-lifecycle-viewmodel 1.0.0-alpha03, androidx hilt-compiler 1.0.0 | | **no** (deprecated) | drop |
| room | 2.2.5 | constants only, **not used by any module** | add for real |
| firebase-firestore(-ktx) 21.5.0, storage-ktx 19.1.1 | | see section 3 | drop |
| firebase-core, analytics-ktx 17.4.4 | | yes (4 events) | drop, see 14.4 |
| firebase-crashlytics | 17.1.1 | no API use | drop |
| lottie | 3.4.1 | yes (14 raw files) | optional, `lottie-compose` |
| MPAndroidChart | v3.1.0 | yes (statistics) | replace with a Compose chart |
| volley | 1.1.1 | **no** | drop |
| ML Kit barcode-scanning | 16.0.1 | yes | keep, update |
| ML Kit translate | 16.1.1 | yes (`common`); unused in `easy_pick` | recommend drop, see 13.4 |
| ML Kit object-detection, object-detection-custom | 16.1.0 | **no** | drop |
| guava | 29.0-jre | 1 file | drop |
| leakcanary | 2.0-alpha-3 | commented out | add as debug dependency if wanted |
| junit | 4.12 | template tests | update |

## 10. Security and hygiene

The old repository's credential handling is noted in `.revamp/local/security-notes.md` (owner's machine only, never committed). The new app commits no key, password or config file.

| Hygiene issue | Detail |
|---|---|
| Cleartext HTTP | hardcoded `http://` in `WebService.kt:27,131`; no TLS option |
| Full body logging | `WebService.kt:70-74`, also in `uat`; Firestore documents logged with `Log.d` in all builds |
| Hardware serial number | `RequestHeaders.kt:39-53` reads it by reflection and sends it over cleartext; it also becomes part of the leaked token |
| `.idea` committed | 290 files, 279 of them SonarLint cache; 323 SonarLint paths exist in history |
| Duplicated resources | `machine_learning/{animator,drawable,layout,values,values-v21,xml}` sit outside `src/`, are not compiled, and are leftovers of the ML Kit sample app. 10 files are identical to `src/main/res`, 6 differ, 26 exist only there. **Delete all six folders** |
| Dead code | `Inventory.kt` (empty), `BIZ/utils/Constants.kt` (`const val a = 0`), `DataSourceTypeModule`, `COMMON/logging/Logging.kt`, `isInternetConnected()` (always `true`), `LoginScreen`, two copies of `AppDateTimeFormat` |
| Broad permissions | external storage read/write, `REQUEST_INSTALL_PACKAGES`, `RECORD_AUDIO`; the `FileProvider` exposes the whole external storage (`provider_path.xml:3`) |
| Self-update | `AppUpdateFlow.updateApplication()` installs `Easy Pick.apk` from external storage, but nothing downloads that file. Drop the feature |
| Voice commands | 9 of 13 branches are `TODO()`, which throws at runtime (`APP/voice/VoiceCommandsManager.kt:34-55`) |
| Old module in history | `*_logging` (removed 2021-04) |
| CI in history | six GitHub workflow files, all template quality, added and deleted in 2020-2022; none remain |

## 11. Tests

Only Android Studio templates: `ExampleUnitTest` (`2 + 2 == 4`) and `ExampleInstrumentedTest` (package name) in `*_ui`, `common`, `data`, `data_source`, `easy_pick`, `repository`. `business` and `machine_learning` have none. Real coverage is **zero**. The instrumented tests do not even have their dependencies declared. The server's only test cannot compile (it calls `module(testing = true)`, which does not exist).

## 12. Business calculations

### 12.1 Crates and pieces - `BIZ/CratesPieces.kt:6-18`

Integer arithmetic, `upc` = units per crate:

```
if (upc != 0):
    outCrates  = pieces / upc + crates      // integer division
    outPieces  = pieces % upc
    totalUnits = outCrates * upc + outPieces
else:
    (0, 0, 0, upc = 0)
```

Test vectors (use these for the new unit tests):

| crates | pieces | upc | -> crates | pieces | total |
|---|---|---|---|---|---|
| 2 | 5 | 12 | 2 | 5 | 29 |
| 2 | 30 | 12 | 4 | 6 | 54 |
| 0 | 12 | 12 | 1 | 0 | 12 |
| 3 | 4 | 1 | 7 | 0 | 7 |
| 0 | 0 | 24 | 0 | 0 | 0 |
| 5 | 5 | 0 | 0 | 0 | 0 |

No guard for negative input or Int overflow. Empty input fields count as `0`.

On confirm (`ProductDetailsDialog.kt:217-231`): `productStatus = Picked` **always, even for 0/0**; `totalStock = "$crates/$pieces"`. The client never sets `PartiallyPicked`. Keyboard flow to preserve: Enter in crates moves to pieces; Enter in pieces saves and opens the next product; Up/Down move between products; after the last product the dialog closes.

### 12.2 Papers saved

Server (`KTOR/src/data_source/data_generators/StatisticsDataSource.kt:9-35`): one entry per day from `fromDate` (inclusive), stepping one calendar day while before `toDate` (exclusive); `papersSaved = Random.nextLong(500, 4001)`, i.e. **500..4000**; `numberOfPhysicalPapersSaved = sum`. The app only formats the total with US thousands separators. Nothing relates it to real picking.

App range: default = last **30 days** to now (`BIZ/utils/Util.kt:6`). The date picker is unusable: its minimum and maximum are both "now" (`Util.kt:7`, `StatisticsScreen.kt:244-247`) [DERIVED].

### 12.3 Route status after saving - `RouteDataSource.updateRouteData`, `KTOR/.../RouteDataSource.kt:85-108`

| Variable | Real condition | Result when true (checked in order) |
|---|---|---|
| `allProductsPicked` | `any { NotPicked }` (**wrong name, inverted**) | `Served` |
| `noProductsPicked` | `all { NotPicked }` | `NotServed`; unreachable except for an empty list, then 403 |
| `partialProductsPicked` | `any { PartiallyPicked }` | `PartiallyServed` |
| else (everything `Picked`) | | stays `Serving` |

The corrected rule is in 13.2.

### 12.4 Counters

- Products: `total = list.size`, `picked = count { Picked }` (`ProductListViewModel.kt:58-64`).
- Routes: counting is commented out, so served / serving / not served always show **0** (`RouteSelectionViewModel.kt:95-112`). Intended rule from the comments: served = `Served` + `PartialServed`; serving = `Serving`; not served = `NotServed`.

### 12.5 Filter, sort and search - `APP/utils/FilterFunnel.kt`

Intended rules, to implement as pure functions:

- `noFilter` -> unchanged list.
- Selected groups are combined with **OR**; with `allowMultipleFilters` = true they are combined with **AND**.
- Sort by number, description or status; ascending or descending.
- "All sub category 1" toggles Dairy + Poultry + Bakery; "All sub category 2" toggles IPNC + NonIPNC.
- Choosing a sort field without a direction selects ascending; choosing a direction without a field selects number.
- Search matches number `contains` OR description `contains`.

Bugs not to port: product sorting uses the loop variable instead of `it`, so it never sorts (192-194); choosing only a sort for products returns an **empty list** (184-187); product search is case-sensitive while route search is not; search ignores the translated text on screen; `persistFilters` does nothing.

---

# PART B - PROPOSAL

Everything below is a recommendation. Names are suggestions; keep them consistent with the architecture plan.

## 13. Target domain and rules

### 13.1 Domain models (pure Kotlin, no Android, no JSON annotations)

```kotlin
enum class ProductGroup { BAKERY, POULTRY, DAIRY, IPNC, NON_IPNC, CUSTOMER }
enum class RouteStatus { NOT_SERVED, SERVING, PARTIALLY_SERVED, SERVED }
enum class PickStatus { NOT_PICKED, PARTIALLY_PICKED, PICKED }

data class Quantity(val crates: Int, val pieces: Int)

data class Route(
    val number: Int,
    val name: String,
    val nameArabic: String?,
    val groups: Set<ProductGroup>,
    val status: RouteStatus,
    val lock: RouteLock,
)
enum class RouteLock { FREE, HELD_BY_ME, HELD_BY_OTHER }

data class Product(
    val number: Int,
    val name: String,
    val nameArabic: String?,
    val groups: Set<ProductGroup>,
    val unitsPerCrate: Int,          // was "upc"
    val truckStock: Quantity,
    val freshLoad: Quantity,
    val totalStock: Quantity,
    val pick: Pick?,                 // null = not touched
)
data class Pick(val quantity: Quantity, val status: PickStatus)

data class PapersSaved(val total: Long, val days: List<DailyPapersSaved>)
data class DailyPapersSaved(val date: LocalDate, val sheets: Long)
```

The picked quantity is a separate field. Never overwrite `totalStock` again.

### 13.2 Rules (domain use cases, unit tested)

**Normalise quantity**: formula and test vectors from 12.1. Reject negative input. `unitsPerCrate <= 0` is a data error, not `0/0`.

**Pick status** (new rule; the old app had none). Target quantity = `freshLoad`, see decision D3:

| Entered total units | Status |
|---|---|
| 0 | `NOT_PICKED` |
| 1 until target | `PARTIALLY_PICKED` |
| target or more | `PICKED` |

**Route status on submit** (fixes 12.3). Check in this order:

| Condition | Result |
|---|---|
| product list empty, or all `NOT_PICKED` | reject with `NOTHING_PICKED` |
| all `PICKED` | `SERVED` |
| anything else | `PARTIALLY_SERVED` |

**Opening a route**: `SERVED` -> blocked, message. Held by another device -> blocked, message. Otherwise allowed. `PARTIALLY_SERVED` can be reopened (today the app allows it and the server refuses; choose "allowed").

### 13.3 JSON

Use **kotlinx.serialization** with DTO classes separate from domain models, enums with `@SerialName`, and `Json { ignoreUnknownKeys = true; explicitNulls = false }`. Reasons: compile-time adapters, no reflection, safe with R8, and the same DTO style works in Ktor. Unknown enum values must map to an explicit fallback **and be logged**, not silently become `NOT_SERVED`.

### 13.4 Translation

The backend already has Arabic names, so show `nameArabic` when the app locale is Arabic, else `name`. Drop ML Kit translation from the data layer: it blocks the list, needs a model download, and translates proper names badly.

### 13.5 Seed data

Do not ship the original seed: route names look like real customers, at least one contains what looks like a person's full name, and product names look like a real company's item list. Generate synthetic data with the same *shape*. Shape of the original:

- 31 routes: 19 NotServed, 5 Serving, 5 Served, 2 PartiallyServed; numbers 105-247; 2 routes with no group.
- 250 products: numbers 1043-9940, unique; `upc` between 1 and 98 (common: 24, 12, 1, 6, 72); 24 with no group; 245 NotPicked. All 250 have identical stock values, so vary them in the new seed.

Recommended seed: **12 routes and 40 products per route** (drawn from a pool of about 60). Starter rows:

| Route | Name | Groups | Status |
|---|---|---|---|
| 105 | Corner Market | POULTRY | NOT_SERVED |
| 110 | City Bakehouse | CUSTOMER | SERVED |
| 114 | Harbour Mini Mart | DAIRY | SERVING, other device |
| 129 | Sunrise Grocery | BAKERY, DAIRY, POULTRY | NOT_SERVED |
| 134 | Grand Supermarket | BAKERY, POULTRY, DAIRY, IPNC, NON_IPNC | NOT_SERVED |
| 140 | Palm Trading | BAKERY, DAIRY, POULTRY | NOT_SERVED |
| 143 | Lakeside Store | DAIRY, IPNC | SERVED |
| 152 | Old Town Shop | NON_IPNC | PARTIALLY_SERVED |
| 167 | Station Kiosk | IPNC, DAIRY | SERVING, other device |
| 196 | Garden Corner | (none) | NOT_SERVED |
| 211 | Family Foods | POULTRY, BAKERY | NOT_SERVED |
| 236 | Seaview Hotel | DAIRY | PARTIALLY_SERVED |

| Product | Name | Groups | Units per crate | Truck | Fresh | Total |
|---|---|---|---|---|---|---|
| 1701 | Fresh Milk Full Fat 1L | DAIRY | 12 | 2/4 | 6/0 | 8/4 |
| 1702 | Laban 200ml | DAIRY | 24 | 0/12 | 3/0 | 3/12 |
| 1709 | Greek Yoghurt 150g | DAIRY | 12 | 1/0 | 4/6 | 5/6 |
| 1712 | Sliced White Bread | BAKERY | 10 | 0/0 | 8/0 | 8/0 |
| 1713 | Butter Croissant 6 Pack | BAKERY | 6 | 0/3 | 5/0 | 5/3 |
| 1715 | Whole Chicken 1000g | POULTRY | 10 | 1/5 | 7/0 | 8/5 |
| 1716 | Chicken Fillet 450g | POULTRY | 15 | 0/0 | 4/5 | 4/5 |
| 1717 | Chocolate Milk 200ml | DAIRY, IPNC | 24 | 2/0 | 2/12 | 4/12 |
| 1719 | Infant Formula 400g | IPNC | 6 | 0/2 | 1/3 | 1/5 |
| 1723 | Orange Juice 1.5L | NON_IPNC | 6 | 1/0 | 3/0 | 4/0 |
| 1724 | Gift Box Assorted | CUSTOMER | 1 | 0/0 | 5/0 | 5/0 |
| 1725 | Burger Buns 4 Pack | BAKERY | 8 | 0/6 | 6/0 | 6/6 |

Total = truck + fresh, normalised by units per crate. Arabic names must be written or checked by a person who reads Arabic; leave them `null` otherwise.

## 14. Target API contract (v1)

### 14.1 Conventions

- Base path `/api/v1`. JSON, UTF-8, camelCase, `Content-Type: application/json`.
- Dates are ISO-8601: `2026-12-23` for days, `2026-12-23T09:15:00Z` for instants. No epoch millis.
- Enum values are `UPPER_SNAKE_CASE` as in 13.1.
- The depot is part of the path; the sales date is a query parameter `date`.
- Request headers: `X-Device-Id` = random UUID created on first launch and stored in DataStore (replaces the ten-part token; never use hardware ids), `X-App-Version`, `Accept-Language`.
- GET never changes state.
- **No pagination**: 12-31 routes and at most 250 products (about 60 KB) are needed completely for offline picking.

Error body for every 4xx/5xx, RFC 9457, `Content-Type: application/problem+json`:

```json
{
  "type": "about:blank",
  "title": "Route is being served by another device",
  "status": 409,
  "code": "ROUTE_LOCKED",
  "detail": "Route 140 was claimed at 2026-12-23T09:15:00Z.",
  "traceId": "b1f0c7d2"
}
```

The app branches on `code` only and shows its own localised text; `title` and `detail` are for logs.

| HTTP | `code` | When |
|---|---|---|
| 400 | `INVALID_REQUEST` | malformed parameter or body |
| 404 | `ROUTE_NOT_FOUND`, `DEPOT_NOT_FOUND` | |
| 409 | `ROUTE_LOCKED` | another device holds the lock |
| 409 | `ROUTE_ALREADY_SERVED` | route is `SERVED` |
| 409 | `LOCK_REQUIRED` | submitting without holding the lock |
| 422 | `NOTHING_PICKED` | all picks are zero |
| 422 | `UNKNOWN_PRODUCT` | product is not on this route |
| 500 | none | any 5xx; the app maps it to `AppError.ServerFailure` and reads no code |

### 14.2 Endpoints

| New | Replaces |
|---|---|
| `GET /api/v1/health` | `GET /` |
| `GET /api/v1/depots/{depotCode}/routes?date=&group=` | `GET /routes` |
| `GET /api/v1/depots/{depotCode}/route-statuses?date=` | `GET /routesStatus` |
| `GET /api/v1/depots/{depotCode}/routes/{routeNumber}?date=` | `GET /routeStatus` |
| `PUT /api/v1/depots/{depotCode}/routes/{routeNumber}/lock?date=` | `POST /updateRouteStatus` + side effect of `GET /products` |
| `DELETE /api/v1/depots/{depotCode}/routes/{routeNumber}/lock?date=` | `POST /discardChanges` |
| `GET /api/v1/depots/{depotCode}/routes/{routeNumber}/products?date=` | `GET /products` |
| `PUT /api/v1/depots/{depotCode}/routes/{routeNumber}/picks?date=` | `POST /updateRouteData` |
| `GET /api/v1/depots/{depotCode}/statistics/papers-saved?from=&to=` | `GET /statistics` |
| `POST /api/v1/tickets` | Firebase Storage upload, `POST /uploadReport` |

`GET /appUpdate` is dropped: sideloaded self-update does not belong in a modern app.

**GET .../routes** - 200

```json
{ "routes": [
  { "number": 140, "name": "Palm Trading", "nameArabic": null,
    "groups": ["BAKERY","DAIRY","POULTRY"], "status": "NOT_SERVED", "lock": "FREE", "productCount": 40 }
] }
```

`group` is optional; omitted means all. `lock` is computed for the calling device (`FREE`, `HELD_BY_ME`, `HELD_BY_OTHER`); the holder's id is never returned.

**GET .../route-statuses** - 200

```json
{ "statuses": [ { "number": 140, "status": "SERVING", "lock": "HELD_BY_ME" } ] }
```

**GET .../routes/140** - 200, one route object as above. 404 `ROUTE_NOT_FOUND`.

**PUT .../routes/140/lock** - no body. Idempotent. 200 with the route object (`status: "SERVING"`, `lock: "HELD_BY_ME"`). Errors: 409 `ROUTE_LOCKED`, 409 `ROUTE_ALREADY_SERVED`.

**DELETE .../routes/140/lock** - 204, also when no lock exists. Restores the status the route had before the lock. 409 `ROUTE_LOCKED` if another device holds it.

**GET .../routes/140/products** - 200, read only, no lock needed

```json
{ "routeNumber": 140, "products": [
  { "number": 1701, "name": "Fresh Milk Full Fat 1L", "nameArabic": null, "groups": ["DAIRY"],
    "unitsPerCrate": 12,
    "truckStock": { "crates": 2, "pieces": 4 },
    "freshLoad":  { "crates": 6, "pieces": 0 },
    "totalStock": { "crates": 8, "pieces": 4 },
    "picked": null }
] }
```

`picked` is `{ "crates": 6, "pieces": 0 }` when the server already has a pick for a partially served route.

**PUT .../routes/140/picks** - complete replacement, therefore safe to repeat

```json
{ "picks": [ { "productNumber": 1701, "crates": 6, "pieces": 0 },
             { "productNumber": 1702, "crates": 1, "pieces": 0 } ] }
```

Only touched products are sent. The server derives all statuses. 200:

```json
{ "routeNumber": 140, "status": "PARTIALLY_SERVED", "pickedCount": 1, "productCount": 40,
  "submittedAt": "2026-12-23T10:42:00Z" }
```

A successful submit releases the lock. **Replay rule**: if the same device sends identical picks again after success, return the same 200, not `LOCK_REQUIRED`. Without this, a retry after a lost response would look like a failure. Errors: 409 `LOCK_REQUIRED`, 409 `ROUTE_LOCKED`, 422 `NOTHING_PICKED`, 422 `UNKNOWN_PRODUCT`.

**GET .../statistics/papers-saved?from=2026-11-23&to=2026-11-24** - 200, both ends inclusive

```json
{ "total": 6247, "days": [ { "date": "2026-11-23", "sheets": 3688 }, { "date": "2026-11-24", "sheets": 2559 } ] }
```

400 `INVALID_REQUEST` if from > to or the range is over 366 days. Demo values must be **stable**: `Random(date.toEpochDay()).nextLong(500, 4001)`, so charts and screenshots do not change between runs. State in the README that this is sample data.

**POST /api/v1/tickets** - multipart: part `ticket` (JSON), parts `files` (0-6)

```json
{ "type": "BUG", "description": "Search does not find item 1701", "appVersion": "2.0.0" }
```

`type`: `BUG`, `CRASH`, `FEATURE`, `FEEDBACK`, `UI_FIX`. 201: `{ "ticketNumber": "TCK-20261223-0001" }`. The server creates the number and must generate its own file names.

### 14.3 Running without a server: recommended approach

**A `demo` flavor (default) with an in-process fake backend implemented as an OkHttp interceptor, plus an optional `live` flavor for the Ktor server.**

```
App code -> Repository -> Retrofit API -> OkHttp -> [FakeBackendInterceptor]  demo: answers in memory
                                                 -> network                   live: real HTTP
```

| Option | For | Against | Verdict |
|---|---|---|---|
| Fake at the OkHttp level | real Retrofit, JSON, header and error-mapping code runs; no socket, no permissions problem, no server; same fake reusable in UI tests | small request router to write | **choose** |
| Fake repositories or data sources | least code | the most interesting layer is not exercised; demo and live can drift apart | only for ViewModel unit tests |
| MockWebServer inside the app | realistic HTTP | test library in production code, opens a socket, needs cleartext | use it in unit tests only |
| Hosted server | real | cost, maintenance, breaks when the reviewer tries it | no |

Build setup:

- One flavor dimension `backend` with `demo` (`isDefault = true`, `applicationIdSuffix = ".demo"`) and `live`, **declared only in `:app`**.
- The fake lives in its own module, added with `"demoImplementation"(project(":core:network-fake"))`, so library modules need no flavors and `live` contains no fake code.
- `:core:network` declares an optional binding; the fake module supplies it:

```kotlin
@Qualifier @Retention(AnnotationRetention.BINARY) annotation class FakeBackend

// :core:network
@Module @InstallIn(SingletonComponent::class)
abstract class NetworkBindings {
    @BindsOptionalOf @FakeBackend abstract fun fakeBackend(): Interceptor
}

// :core:network-fake
@Module @InstallIn(SingletonComponent::class)
abstract class FakeBackendModule {
    @Binds @FakeBackend abstract fun bind(impl: FakeBackendInterceptor): Interceptor
}
```

- In the OkHttp provider, inject `@FakeBackend Optional<Interceptor>` and add it as the **last application interceptor**, after headers and logging. `java.util.Optional` needs API 24+.
- Demo base URL: `https://demo.invalid/` (reserved name, never resolves), so a bug cannot reach a real host.

Fake backend content:

- `assets/seed/routes.json`, `assets/seed/products.json`, using exactly the DTO format of 14.2.
- `FakeBackendStore`: in-memory state behind a `Mutex`, implementing the lock, submit and status rules of 13.2 and 14.2, with an injected `Clock`. It resets on process start; that is fine because Room holds the user's progress.
- 300-800 ms artificial delay so loading states are visible; set to 0 in tests.
- A developer option in demo settings: **Normal / Offline / Server error**. Offline throws `IOException`. This lets a reviewer see the offline-first behaviour in ten seconds and is worth building.

Network settings screen: in `live`, editable host and port with validation (port 1-65535) and a "Test connection" button calling `/health`. In `demo`, show "Demo backend" read-only; the launch rule of section 5 then skips the step.

`live` base URL: keep **one** Retrofit instance and rewrite scheme, host and port per request in a `HostInterceptor` that reads the current settings from memory. This removes the bug in 4.3. Allow cleartext only through a `network_security_config` in the `live` debug source set.

Ktor server: the current one does not implement v1 and its Ktor version cannot be resolved from Maven Central, so it needs a port to a current Ktor release. Do it as a **late, optional phase**, in a top-level `server/` folder as an independent Gradle build. The Android app must never depend on it.

### 14.4 Keep Firebase?

**No. Remove it completely.**

- Firestore never worked, Storage is one unauthenticated fire-and-forget upload, Crashlytics has no code, Analytics has four events.
- Keeping it forces every reviewer to supply a `google-services.json`, or forces one to be committed.
- The existing project's key is already public.

Keep the *design* visible instead: an `AnalyticsTracker` interface in `:core:analytics` with a logging implementation, and typed events `AppOpened`, `RouteOpened(number)`, `ProductOpened(number)`, `RouteSubmitted(number, status)`. A real provider is then a single extra binding.

## 15. Persistence and sync

### 15.1 Principles

1. **Room is the only source the UI reads.** Screens observe DAO flows; the network only writes to Room.
2. **Server data and user progress are in separate tables**, so a refresh can never destroy unsaved picks.
3. Every confirmed pick is written to Room immediately. Process death loses nothing.
4. Submitting goes through an outbox row and WorkManager.
5. All data belongs to one depot and sales date. Changing either clears the server tables; if unsynced picks exist, warn first.

### 15.2 Entities

```kotlin
@Entity(tableName = "routes")
data class RouteEntity(
    @PrimaryKey val number: Int,
    val name: String,
    val nameArabic: String?,
    val groups: Set<ProductGroup>,      // @ColumnTypeConverter: comma-separated names
    val status: RouteStatus,
    val lock: RouteLock,
    val productCount: Int,
)

@Entity(
    tableName = "products",
    primaryKeys = ["routeNumber", "number"],
    foreignKeys = [ForeignKey(
        entity = RouteEntity::class, parentColumns = ["number"],
        childColumns = ["routeNumber"], onDelete = ForeignKey.CASCADE,
    )],
)
data class ProductEntity(
    val routeNumber: Int,
    val number: Int,
    val name: String,
    val nameArabic: String?,
    val groups: Set<ProductGroup>,
    val unitsPerCrate: Int,
    @Embedded(prefix = "truck_") val truckStock: QuantityColumns,
    @Embedded(prefix = "fresh_") val freshLoad: QuantityColumns,
    @Embedded(prefix = "total_") val totalStock: QuantityColumns,
)
data class QuantityColumns(val crates: Int, val pieces: Int)

// User progress. No foreign key on purpose: must survive a refresh of routes/products.
@Entity(tableName = "picks", primaryKeys = ["routeNumber", "productNumber"])
data class PickEntity(
    val routeNumber: Int,
    val productNumber: Int,
    val crates: Int,
    val pieces: Int,
    val updatedAt: Instant,             // @ColumnTypeConverter: epoch millis
)

// Outbox: at most one pending submission per route.
@Entity(tableName = "pending_submissions")
data class PendingSubmissionEntity(
    @PrimaryKey val routeNumber: Int,
    val depotCode: String,
    val salesDate: LocalDate,           // @ColumnTypeConverter: ISO text
    val createdAt: Instant,
    val state: SubmissionState,         // PENDING, FAILED
    val errorCode: String?,             // API "code" when FAILED
)
```

Pick status is **not stored**; it is computed by the domain rule in 13.2. Statistics are not cached in v1 (show an error with retry). Export schemas and commit them.

### 15.3 DAOs

```kotlin
@Dao
interface RouteDao {
    @Query("SELECT * FROM routes ORDER BY number") fun observeAll(): Flow<List<RouteEntity>>
    @Query("SELECT * FROM routes WHERE number = :number") fun observe(number: Int): Flow<RouteEntity?>
    @Upsert suspend fun upsertAll(routes: List<RouteEntity>)
    @Query("DELETE FROM routes WHERE number NOT IN (:keep)") suspend fun deleteMissing(keep: List<Int>)
    @Query("UPDATE routes SET status = :status, lock = :lock WHERE number = :number")
    suspend fun updateStatus(number: Int, status: RouteStatus, lock: RouteLock)

    @Transaction
    suspend fun replaceAll(routes: List<RouteEntity>) {
        upsertAll(routes)
        deleteMissing(routes.map { it.number })
    }
}

data class ProductWithPick(
    @Embedded val product: ProductEntity,
    val pickedCrates: Int?,
    val pickedPieces: Int?,
)

@Dao
interface ProductDao {
    @Query("""
        SELECT p.*, k.crates AS pickedCrates, k.pieces AS pickedPieces
        FROM products p
        LEFT JOIN picks k ON k.routeNumber = p.routeNumber AND k.productNumber = p.number
        WHERE p.routeNumber = :routeNumber ORDER BY p.number
    """)
    fun observeWithPicks(routeNumber: Int): Flow<List<ProductWithPick>>
    @Upsert suspend fun upsertAll(products: List<ProductEntity>)
    @Query("DELETE FROM products WHERE routeNumber = :routeNumber AND number NOT IN (:keep)")
    suspend fun deleteMissing(routeNumber: Int, keep: List<Int>)
}

@Dao
interface PickDao {
    @Upsert suspend fun upsert(pick: PickEntity)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertIfAbsent(picks: List<PickEntity>)
    @Query("SELECT * FROM picks WHERE routeNumber = :routeNumber") suspend fun forRoute(routeNumber: Int): List<PickEntity>
    @Query("DELETE FROM picks WHERE routeNumber = :routeNumber") suspend fun clearRoute(routeNumber: Int)
}

@Dao
interface PendingSubmissionDao {
    @Query("SELECT * FROM pending_submissions") fun observeAll(): Flow<List<PendingSubmissionEntity>>
    @Upsert suspend fun upsert(submission: PendingSubmissionEntity)
    @Query("DELETE FROM pending_submissions WHERE routeNumber = :routeNumber") suspend fun delete(routeNumber: Int)
}
```

Do **not** use `@Insert(onConflict = REPLACE)` for routes: REPLACE deletes the row first and the cascade would delete its products. `@Upsert` updates in place. Guard `deleteMissing` against an empty list being an accident: an empty route list from the server is valid and clears the table.

### 15.4 Repository API

```kotlin
interface RouteRepository {
    val routes: Flow<List<Route>>
    fun route(number: Int): Flow<Route?>
    suspend fun refreshRoutes(): Outcome<Unit>
    suspend fun refreshStatuses(): Outcome<Unit>
    suspend fun claim(number: Int): Outcome<Unit>
    suspend fun discard(number: Int): Outcome<Unit>
}
interface PickingRepository {
    fun products(routeNumber: Int): Flow<List<Product>>
    val pendingSubmissions: Flow<List<PendingSubmission>>
    suspend fun refreshProducts(routeNumber: Int): Outcome<Unit>
    suspend fun savePick(routeNumber: Int, productNumber: Int, quantity: Quantity)
    suspend fun submit(routeNumber: Int): Outcome<Unit>
}
interface StatisticsRepository { suspend fun papersSaved(from: LocalDate, to: LocalDate): Outcome<PapersSaved> }
interface TicketRepository { suspend fun create(ticket: NewTicket): Outcome<TicketNumber> }
interface SettingsRepository { val settings: Flow<AppSettings> /* + suspend setters */ }

sealed interface Outcome<out T> {
    data class Success<T>(val value: T) : Outcome<T>
    data class Failure(val error: AppError) : Outcome<Nothing>
}
sealed interface AppError {
    data object Offline : AppError                     // IOException
    data object Timeout : AppError                     // SocketTimeoutException
    data object ServerFailure : AppError               // every 5xx
    data class Api(val code: ApiErrorCode) : AppError  // 4xx only, parsed problem+json
    data class Unexpected(val cause: Throwable) : AppError
}
```

One `safeApiCall { }` helper maps exceptions to `AppError`. It must **rethrow `CancellationException`**, and check `SocketTimeoutException` before `IOException` (it is a subclass). Dispatchers are injected. ViewModels turn `AppError` into string resources; raw exception text never reaches the UI.

### 15.5 Flows

| Trigger | Steps |
|---|---|
| Route list opens | show Room data at once -> `refreshRoutes()` -> `replaceAll`. On failure keep the list and show an "offline" banner with Retry. Full-screen error only if Room is empty |
| Status updates | `refreshStatuses()` every **15 s**, only while the screen is at least STARTED; double the delay after a failure, up to 2 min; skip routes that have a pending submission |
| Open a route | needs network: `claim()` (PUT lock) -> `refreshProducts()` -> navigate. On 409, show the reason and refresh. Offline is allowed only if the local row is `HELD_BY_ME` and its products are in Room |
| Refresh products | upsert products, delete missing; server `picked` values go in with `insertIfAbsent`, so **local picks win** |
| Confirm a product | `savePick()` writes `picks`; the UI updates through the flow. No network |
| Submit | in one transaction insert `pending_submissions` as PENDING -> enqueue worker -> return to the list, which shows "Waiting to sync" |
| Worker success | in one transaction: update route status, delete picks and the pending row |
| Discard | delete local picks and pending row, cancel the work, then DELETE lock. If offline, keep the local discard and tell the user the lock stays until the next connection |

`SubmitPicksWorker` (`@HiltWorker`): constraint `NetworkType.CONNECTED`; unique work `submit-picks-{routeNumber}` with `ExistingWorkPolicy.REPLACE`; exponential backoff from 30 s.

| Response | Worker result |
|---|---|
| 200 | success |
| `Offline`, `Timeout`, `ServerFailure` | `Result.retry()` |
| any 4xx | mark the row `FAILED` with its code, keep the picks, return `Result.failure()`; the UI offers "Try again" or "Discard" |

`PUT picks` replaces everything and has the replay rule in 14.2, so retries are safe.

Conflict policy: the route lock means one writer per route, so no merge logic is needed. If the lock was lost (`LOCK_REQUIRED`), "Try again" claims the route again and resubmits.

## 16. Implementation order and checks

| Step | Deliverable | Done when |
|---|---|---|
| 1 | Domain models and rules (13.1, 13.2, 12.5) | unit tests pass, including all vectors in 12.1 and every row of both status tables |
| 2 | DTOs, Retrofit API, `safeApiCall`, header interceptor | MockWebServer tests cover each endpoint's success, problem+json error, malformed error body, timeout |
| 3 | `:core:network-fake` with seed JSON | tests: claim, double claim, submit, replayed submit, discard, offline mode |
| 4 | Room and DAOs | tests: refresh keeps picks; `replaceAll` does not delete products of kept routes |
| 5 | DataStore settings | tests: defaults, and the start-destination rule from section 5 |
| 6 | Repositories and `SubmitPicksWorker` | Turbine tests; worker tests for 200, retry and 4xx |
| 7 | Remove old modules, Firebase, secrets, `.idea`, stray resource folders | fresh clone + `./gradlew :app:assembleDemoDebug` works with no extra files |
| 8 (optional) | `server/` on current Ktor, `live` flavor | the same contract tests pass against fake and server |

Regression checklist - old bugs that must have a test:

- [ ] All picked -> `SERVED`; some picked -> `PARTIALLY_SERVED`; none -> rejected
- [ ] Every enum value survives a JSON round trip
- [ ] Saving picks does not change a product's groups or names
- [ ] Every group filter works, `NON_IPNC` included
- [ ] Changing the server address affects the very next request and all later ones
- [ ] An empty route list shows the empty state, not endless loading
- [ ] The sales date round-trips unchanged for every month
- [ ] Discarding while offline does not crash
- [ ] Only one status poller runs after opening and leaving the route list several times

## 17. Decisions needed from the project owner

| # | Question | Recommendation |
|---|---|---|
| D1 | What happens to the old history? | Decided, see `.revamp/state/decisions.md` |
| D2 | Name, logo and packages of the old app | Decided: a neutral name and package; describe the original as "a warehouse picking app" |
| D3 | What was the pick target: `freshLoad`, or something else? The code does not say. | Use `freshLoad` |
| D4 | Keep voice commands (mostly `TODO()`) and barcode scanning? | Keep barcode scanning; drop voice commands, or cut them down to speech-to-text search. Scanning needs a new `barcode` field, because `upc` is not a barcode |
| D5 | Port the Ktor server? | Yes, but last and optional |
