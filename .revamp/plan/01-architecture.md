# 01 - Target architecture

Every rule here is final. Task cards refer to it by section number.

## 1. Shape
Single activity, Compose, unidirectional data flow, offline first.

```
feature:*  --intents-->  ViewModel (MVI)  -->  core:domain interfaces  <--implements--  core:data
   ^                         |                                                          /   |    \
   +------- state -----------+                                              core:network core:database core:datastore
```

## 2. Modules
| Module | Kind | Contents |
|---|---|---|
| `build-logic` | included build | Convention plugins, quality gates, module dependency check |
| `:app` | application | Application class, MainActivity, NavDisplay, build types `debug` and `release` |
| `:core:model` | JVM | Domain models of data spec 13.1 |
| `:core:domain` | JVM | Repository interfaces (15.4), rules and use cases with real logic (13.2, 12.5), `Outcome`, `AppError` |
| `:core:common` | Android | Dispatcher and scope qualifiers, `suspendRunCatching`, `Clock` binding |
| `:core:mvi` | Android | `MviViewModel`, effect collection helper |
| `:core:navigation` | Android | Nav keys, `Navigator`, `EntryBuilder` type for multibinding, bottom sheet scene |
| `:core:designsystem` | Android, Compose | Tokens, `EasyPickTheme`, components without domain knowledge |
| `:core:ui` | Android, Compose | Components that know domain models, `UiText`, `AppError` to text |
| `:core:network` | Android | OkHttp, Retrofit services, DTOs, `safeApiCall`, header interceptor, the interceptor that answers writes (section 7) |
| `:core:database` | Android | Room 3 database, DAOs, entities, exported schemas |
| `:core:datastore` | Android | Settings store |
| `:core:data` | Android | Repository implementations, mapping, `SubmitPicksWorker` |
| `:core:analytics` | Android | `AnalyticsTracker`, typed events, Firebase, Mixpanel and log trackers behind one consent switch |
| `:core:scanner` | Android, Compose | Camera preview and barcode reading behind an interface, the entry for `ScannerKey` |
| `:core:testing` | Android | Fakes, test data builders, dispatcher rule, screenshot helper |
| `:feature:onboarding` | feature | Welcome pager, shown once |
| `:feature:home` | feature | Work day summary, continue card, shortcuts |
| `:feature:routes` | feature | Route list and claiming. **The reference feature** |
| `:feature:picking` | feature | Product list, product detail, filter, submit, discard |
| `:feature:tickets` | feature | Create ticket |
| `:feature:statistics` | feature | Papers saved chart |
| `:feature:settings` | feature | Work setup, theme, language, sounds, component catalogue, about |
| `:baselineprofile` | test | Startup and scrolling profile, macrobenchmarks |

## 3. Allowed dependencies (checked by the build, task P1-03)
| From | May depend on |
|---|---|
| `:app` | everything |
| `:feature:*` | `model, domain, common, mvi, navigation, designsystem, ui, analytics` |
| `:core:data` | `model, domain, common, network, database, datastore, analytics` |
| `:core:network`, `:core:database`, `:core:datastore` | `model, domain, common` |
| `:core:ui` | `model, domain, designsystem` |
| `:core:domain` | `model` |
| `:core:mvi, navigation, designsystem, analytics, common` | `model, common` at most |
| `:core:scanner` | `model, common, designsystem, navigation` |
| `:baselineprofile` | `:app` |
| `:core:testing` | anything in core; only used through `testImplementation` or `androidTestImplementation` |

A feature never depends on another feature, on `:core:data`, on `:core:scanner`, or on the storage and network modules. A scan result comes back through the navigation result bus.

## 4. MVI
Each screen has four files: `RoutesContract.kt`, `RoutesViewModel.kt`, `RoutesScreen.kt`, `RoutesNavigation.kt`.
A further destination (detail, sheet) gets its own `<Name>Screen.kt`, because detekt allows 11 functions per file; the Hilt object is named like its file (`XNavigation`).

- **State**: one `@Immutable data class` with defaults, so `RoutesState()` is the first frame. Content, refresh status and error are separate fields: a failed refresh keeps the content on screen.
- **Intent**: a sealed interface named after what the user did: `RouteClicked(number)`, `RetryClicked`, `SearchChanged(text)`.
- **Input**: the ViewModel keeps only what the user changed (query, filter, open dialog) and the progress of requests, in one private `MutableStateFlow<RoutesInput>`.
- **State builder**: a pure top-level function `xState(data, input)` (for Routes, `routesState(data, input): RoutesState`) builds the state from repository data and a private `MutableStateFlow` of what the user or a running call changed; it is unit tested without a ViewModel. It sits in the ViewModel's file.
- **Effect**: only when neither a screen lambda nor the state fits. Navigation right after a tap is a lambda of the screen. Navigation or a message after finished work is an effect. Sent through a buffered channel, collected with the lifecycle.
- The ViewModel exposes `state: StateFlow<State>`, `effects: Flow<Effect>` and `fun onIntent(intent: Intent)`. Nothing else is public.
- `state` is `combine(repository flows, input, ::routesState)`, shared while someone looks at it. Never copy a repository list into a mutable field.

## 5. Screen shape
| Piece | Visibility | Job |
|---|---|---|
| `RoutesRoute` | internal | Gets the ViewModel, collects state with lifecycle, handles effects |
| `RoutesScreen(state, onIntent)` | internal | Stateless. Used by previews, screenshot and UI tests |
| Smaller composables | private | Rows, headers |
| Previews | private | Loading, content, empty, error; light and dark |

## 6. Errors
Repositories return `Outcome<T>`; they don't throw. `AppError` has `Offline`, `Timeout`, `ServerFailure` (every 5xx), `Api(code)` (4xx only), `Unexpected(cause)`. `:core:ui` maps each one to a string resource. Screens handle: content plus banner when data exists, full-screen error with Retry when it doesn't.

## 7. Offline first and GitHub as the server
Data spec section 15 applies, with the changes below: Room is the only source the UI reads, picks live in their own table, submissions go through an outbox and WorkManager.

**Base URL** `https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/`, the files in `mock-api/`. Paths are relative, have no `/api` prefix and end in the file name:

| Call | Path |
|---|---|
| GET | `health.json`, `depots/{depot}/routes.json`, `depots/{depot}/route-statuses.json`, `depots/{depot}/routes/{route}.json` (file exists for 129 only), `depots/{depot}/routes/{route}/products.json`, `depots/{depot}/statistics/papers-saved.json` |
| PUT | `depots/{depot}/routes/{route}/lock.put.json`, `depots/{depot}/routes/{route}/picks.put.json` |
| DELETE | `depots/{depot}/routes/{route}/lock.delete.json` |
| POST | `tickets.post.json` |

GitHub ignores query parameters (`date`, `group`, `from`, `to`), caches answers for a few minutes, refuses writes with 403 and answers a missing file (any depot but `101`) with a plain-text 404, which becomes `Api(UNKNOWN)`. There is no bundled data: a first launch without network shows the offline state.

**Writes** never leave the device. `LocalWriteInterceptor` (`:core:network`, internal, added last) answers every non-GET request with the success body of data spec 14.2. It first reads a file from GitHub through `chain.proceed`, so a write without network fails like any call (`Offline`, `Timeout`) and the outbox retries it. An unsuccessful read is returned as it is.

| Request | Reads | Answers |
|---|---|---|
| PUT `lock.put.json` | `depots/{depot}/routes.json` | 200, that route with `SERVING` and `HELD_BY_ME`; a number not in the list: 404 `ROUTE_NOT_FOUND` |
| DELETE `lock.delete.json` | `health.json` | 204 |
| PUT `picks.put.json` | that route's `products.json` | 200 with the status from the domain rules (`pickStatus`, `routeStatusAfterSubmit`, a product not sent is not picked), `pickedCount` = products that are `PICKED`, `productCount`, `submittedAt` from the clock; nothing picked: 422 `NOTHING_PICKED` |
| POST `tickets.post.json` | the same URL | 201 with that file's body |
| any other non-GET | nothing | 405 |

**Room keeps what the user did.** A refresh writes server tables only; the screens read them merged with local tables. No local table has a foreign key to a server table.

| Table | Kind | A refresh | Local writes |
|---|---|---|---|
| `routes` | server | `replaceAll` | status and lock after an accepted submit or a discard |
| `route_overrides` (route, depot, date, status, lock, statusBeforeClaim) | local | never changes its values | Claim: `SERVING`, `HELD_BY_ME`, and the status before (kept if already set). Submitted: the answered status and `FREE` go to the `routes` row and the override is deleted. Discard of a claim: the status before, if known, and `FREE` go to the `routes` row and the override is deleted. Reads use the override's status and lock when a row exists, so the server's show once this device no longer holds the route |
| `products` | server | upsert, delete missing | none |
| `picks` (not yet sent) | local | never touched | `savePick`. Deleted by discard and by a successful submit |
| `submitted_picks` (route, product, depot, date, crates, pieces) | local | adds the server's `picked` values with `insertIfAbsent` | A successful submit upserts what was sent. A screen shows the `picks` row, else this one |
| `pending_submissions` | local outbox | never touched | as data spec 15.5 |
| `saved_papers` (date, route, sheets) | local | never touched | A successful submit upserts 1 sheet (the printed list not needed) for the sales date and route |

- A submit sends `submitted_picks` overlaid with `picks`, because `PUT picks` replaces everything.
- Papers saved: the server's days are not stored. The repository merges them with `saved_papers` per date; both together are "the data". 7, 30 and 90 days count back from the newest date in the data, not from today; a custom range uses the picked dates. The total is the sum of the days inside the range. The request asks for the last 366 days up to today (custom: the picked dates).
- No device id: nothing identifies the device to GitHub, and no `X-Device-Id` header is sent.
- `refreshRoutes` first deletes `route_overrides` and `submitted_picks` of another depot or sales date (routes with a pending submission stay), so a new day starts clean. A change of depot or date in settings clears every table except `saved_papers`.
- The route group of the settings is filtered in the repository, since GitHub ignores `group`.

## 8. Navigation
Navigation 3 1.2. Keys are `@Serializable` and live in `:core:navigation`, carrying ids only. Each feature contributes its entries through a Hilt set binding, so `:app` doesn't list screens. Key arguments reach the ViewModel through assisted injection. Details: skill `build-feature`.

## 9. Design system
Material 3. All colour roles filled. Two colour schemes only, light (default) and dark; no dynamic colour. The setting offers System (default), Light and Dark. Own tokens only where Material has none: spacing, and status styles (`open`, `inProgress`, `partial`, `done`), each with a container colour, a content colour and an icon, so colour is never the only signal. `:core:ui` maps route and pick statuses to them. Details: skill `build-feature`.

## 10. Build types
No product flavors. One app, application id `com.mohammeduzair.easypick`, two build types. `debug` adds `.debug`. `release` is minified with R8. Signing data comes from environment variables; without them a release build is signed with the debug key so that anyone can build it. Firebase starts only when `app/google-services.json` exists, Mixpanel only when a token is given. Neither is needed, and neither receives anything without consent. The log always works.

## 11. Quality gates (`qualityFull`)
Spotless with ktlint, detekt with Compose rules, Android Lint with warnings as errors, unit tests, screenshot checks (Roborazzi), coverage (Kover) at least 80 % lines on domain, data and ViewModels, forbidden dependency check, debug and release assembly.
