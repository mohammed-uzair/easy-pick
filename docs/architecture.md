# Architecture

Easy Pick is a single-activity Jetpack Compose app with many modules, unidirectional data flow and a local database as the source of truth.

## Modules

```mermaid
flowchart TD
    app[":app"]
    features[":feature:* (7 modules)<br/>onboarding, home, routes, picking,<br/>tickets, statistics, settings"]
    app --> features
    app --> data[":core:data"]
    app --> scanner[":core:scanner"]
    features --> mvi[":core:mvi"]
    features --> navigation[":core:navigation"]
    features --> ui[":core:ui"]
    features --> designsystem[":core:designsystem"]
    features --> analytics[":core:analytics"]
    features --> domain[":core:domain"]
    scanner --> navigation
    scanner --> designsystem
    ui --> designsystem
    ui --> domain
    data --> domain
    data --> network[":core:network"]
    data --> database[":core:database"]
    data --> datastore[":core:datastore"]
    data --> analytics
    network --> domain
    database --> domain
    datastore --> domain
    domain --> model[":core:model"]
```

Left out to keep the picture readable:

- `:app` also depends directly on the other `:core` modules, except `:core:testing`, `:core:testclock` and `:core:mockapi`.
- `:core:scanner` holds the camera barcode scanner. The routes and picking features open it through a key in `:core:navigation` and get the text back, without depending on the module.
- Most modules use `:core:model` and `:core:common` (dispatchers, scopes, small helpers) directly.
- `:core:testing` (fakes and test helpers), `:core:testclock` (the clock and time zone of the tests) and `:core:mockapi` (the mock API server of the network tests and the device journeys) are used by tests only. `:baselineprofile` profiles `:app`.

The `checkModuleDependencies` task, part of the quality gates, fails when a module uses one it must not know. A feature can't see another feature, or the network, database or data modules.

## Data flow

```mermaid
flowchart LR
    screen["Screen"] -- intent --> vm["ViewModel"]
    vm -- state --> screen
    vm --> repo["Repository interface"]
    repo --> room[("Room")]
    repo --> net["Network"]
    net --> room
    repo --> outbox["Outbox + WorkManager"]
    outbox --> net
```

- Routes, products and picks are read from Room only; the network writes into it. Statistics come from the server only, and settings from DataStore.
- Repository calls that use the network return `Outcome<T>`, a success or a typed `AppError`, instead of throwing. Local writes, such as saving a pick or a setting, do not.
- A submitted route is stored first and sent by a worker when there is a connection.
- The app calls a hosted server over REST and JSON. `:app` sets the address per build type: `release` uses production, all other build types use staging. Claims, picks and tickets are sent there, and the server counts the paper saved. Requests carry an anonymous installation token, not a device identifier ([decision 8](decisions/0008-hosted-server.md)).
- Tests use `:core:mockapi` instead, a server that starts with the data in [`mock-api`](../mock-api).

## Screens and navigation

- Each screen has a contract (state, intents, effects), a `ViewModel` and stateless composables, so it can be tested and previewed in any state.
- The app shell shows onboarding until it is completed, then four tabs, each with its own back stack: home, routes, statistics and settings. Wide screens get a navigation rail instead of a bottom bar.
- Destinations are serializable keys in `:core:navigation`; each module adds its own screens.
- Wide screens show the product list and the pick sheet side by side.

## Links

With the app installed, these links open a screen. Before onboarding is finished, the screen opens after it.

| Link | Opens |
|---|---|
| `easypick://routes` | The list of routes |
| `easypick://routes/{number}` | The list of routes, asking to claim that route |
| `easypick://statistics` | Statistics |
| `easypick://settings` | Settings |
| `easypick://report` | The form to report a problem |

## Device input

- The scanner reads barcodes and QR codes with CameraX and ML Kit, to open a route or a product.
- Voice search is push-to-talk through the speech recogniser of the device. In the route search, "start serving" and a number opens the claim of that route.

## Quality gates

`qualityFull` runs in CI on every push to `main` and every pull request: formatting (Spotless, ktlint), detekt with Compose rules, Android Lint with warnings as errors, module rules, unit tests, screenshot checks (Roborazzi), line coverage of at least 80 % on domain, data, network, storage and view models, and debug and release builds. CI also fails on stale dependency lock files, on code that reads the system time outside its module, and on a static or fake server in shipped code (`config/check-no-mocks.sh`). Device tests of the online and offline picking journeys run on an API 37 emulator for every pull request, every push to `main` and on demand, and on Sundays on three virtual and one physical device in Firebase Test Lab. The Test Lab job is skipped unless the GitHub variable `TEST_LAB_PROJECT_ID` is set; it signs in with `TEST_LAB_WIF_PROVIDER` and `TEST_LAB_SERVICE_ACCOUNT`. The leak check runs on the emulator only. GitHub turns a schedule off after 60 days without activity in the repository, and it is turned on again under Actions. The detailed Test Lab results stay for 90 days in the Firebase project.

## Decisions

1. [Modules with enforced boundaries](decisions/0001-modules.md)
2. [MVI for presentation](decisions/0002-mvi.md)
3. [Offline first with Room](decisions/0003-offline-first.md)
4. [Static files as the backend](decisions/0004-static-backend.md) (superseded by 8)
5. [Navigation 3](decisions/0005-navigation-3.md)
6. [Analytics behind consent](decisions/0006-analytics-consent.md)
7. [Locked dependency versions](decisions/0007-locked-dependencies.md)
8. [A hosted server](decisions/0008-hosted-server.md)
