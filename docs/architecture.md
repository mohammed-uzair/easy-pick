# Architecture

Easy Pick is a single-activity Jetpack Compose app with many modules, unidirectional data flow and a local database as the source of truth.

**Today:** the core modules (model, rules, network, database, settings, repositories, design system, analytics, scanner) and the app shell with its four tabs are built. The feature screens are **planned**: the seven `:feature:*` modules are set up but hold no code.

## Modules

```mermaid
flowchart TD
    app[":app"]
    features[":feature:* (7 modules, screens planned)<br/>onboarding, home, routes, picking,<br/>tickets, statistics, settings"]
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

- `:app` also depends directly on the other `:core` modules, except `:core:testing`.
- Most modules use `:core:model` and `:core:common` (dispatchers, scopes, small helpers) directly.
- `:core:testing` (fakes and test helpers) is used by tests only. `:baselineprofile` profiles `:app`.

The build fails when a module uses one it must not know. A feature can't see another feature, or the network, database or data modules.

## Data flow

```mermaid
flowchart LR
    screen["Screen (planned)"] -- intent --> vm["ViewModel (planned)"]
    vm -- state --> screen
    vm --> repo["Repository interface"]
    repo --> room[("Room")]
    net["Network"] --> room
    repo --> outbox["Outbox + WorkManager"]
    outbox --> net
```

- Screens read Room only. The network writes into it.
- Repositories return `Outcome<T>`, a success or a typed `AppError`, instead of throwing.
- A submitted route is stored first and sent by a worker when there is a connection.
- The "server" is a set of static JSON files in [`mock-api`](../mock-api). Writes are answered on the device.

## Quality gates

`qualityFull` runs in CI on every push to `main` and every pull request: formatting (Spotless, ktlint), detekt with Compose rules, Android Lint with warnings as errors, module rules, unit tests, screenshot checks (Roborazzi), line coverage of at least 80 % on domain and data (and ViewModels, once they exist), and debug and release builds. CI also fails on stale dependency lock files.

## Decisions

1. [Modules with enforced boundaries](decisions/0001-modules.md)
2. [MVI for presentation](decisions/0002-mvi.md)
3. [Offline first with Room](decisions/0003-offline-first.md)
4. [Static files as the backend](decisions/0004-static-backend.md)
5. [Navigation 3](decisions/0005-navigation-3.md)
6. [Analytics behind consent](decisions/0006-analytics-consent.md)
