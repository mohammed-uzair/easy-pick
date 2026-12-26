# Easy Pick

An Android app that replaces the paper pick list in a warehouse. A picker claims a delivery route, picks its products and submits the result, and a dropped connection does not stop the picking.

[![CI](https://github.com/mohammed-uzair/easy-pick/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/mohammed-uzair/easy-pick/actions/workflows/ci.yml)
[![Device tests](https://github.com/mohammed-uzair/easy-pick/actions/workflows/device-tests.yml/badge.svg?branch=main)](https://github.com/mohammed-uzair/easy-pick/actions/workflows/device-tests.yml)

<img src="docs/images/picking.gif" alt="Claiming route 129, picking three products and finishing the route" width="280">

## What makes this hard

- **Coverage is patchy.** The signal can drop between two shelves, so picking and submitting can't wait for a server. → [Offline-first sync](#offline-first-sync)
- **Two pickers want the same route.** Only one may get it, even when both tap at the same moment. → [Route lifecycle](#route-lifecycle)
- **A pick must not be lost or counted twice.** When an answer never arrives, the app can't know whether its picks did. → [A submit whose answer is lost](#a-submit-whose-answer-is-lost)

## What it does

- Shows the day's routes and which are open, taken or done.
- Records picks in crates and pieces, then submits the whole route.
- Finds a route or a product by search, barcode or voice.
- Charts the sheets of paper saved, as counted by the server.
- Sends problem reports with up to six pictures.

## System at a glance

The screen only ever reads the local database for routes, products and picks; the network fills it from behind, and a background job delivers the picks.

```mermaid
flowchart TD
    subgraph app["Android app"]
        ui["Compose screens and ViewModels"]
        repo["Repositories"]
        room[("Room")]
        job["WorkManager job"]
    end
    server["Easy Pick server<br/>REST API, PostgreSQL"]
    ui -->|"actions"| repo
    repo -->|"data"| ui
    repo <-->|"reads and writes"| room
    repo -->|"schedules"| job
    room -->|"outbox"| job
    job -->|"complete pick list"| server
    repo <-->|"refresh, claim, poll"| server
```

The server is a separate Kotlin service. It decides who holds a route and what counts as picked; this repository holds the app.

## Protocols

| Call | Choice | Why |
|---|---|---|
| Claim or release a route | `PUT` or `DELETE` on the route's `lock` | Safe to repeat: a second claim renews the lock, a second release changes nothing. |
| Submit picks | `PUT` of the complete pick list | It replaces the list on the server, so a retry can't count a pick twice. |
| Report a problem | Multipart `POST` with an `Idempotency-Key` | Text and pictures arrive together, and a retry gets the first ticket number instead of a second ticket. |
| Errors | `application/problem+json`, acted on by `code` | The app reads only the code of a refusal, so the wording can change freely. |
| Route status | Polls every 15 s while the list is on screen | Other pickers' claims show up soon. After failures the wait doubles, up to 2 minutes. |
| Enum values | An unknown value falls back | An older app survives a newer server. An unknown lock counts as taken, so two people never pick the same route. |

## Offline-first sync

Server data and unsent work live in separate tables, so a refresh can never overwrite what the picker has just entered.

```mermaid
flowchart LR
    answer["Server answer"] -->|"replaces"| products[("products")]
    answer -->|"nothing unsent: replaces"| sent[("submitted_picks")]
    answer -->|"unsent work: fills gaps only"| sent
    entry["Picker's entry"] -->|"saved at once"| picks[("picks")]
    products -->|"name and stock"| shown["Product and quantity<br/>on screen"]
    sent -->|"used if there is no unsent pick"| shown
    picks -->|"always wins"| shown
```

No refresh touches `picks`. An answer that a submit has overtaken fills gaps only as well, so it can't undo that submit. The same rule covers claims: a claim made on this device sits in its own table and wins over the refreshed route until the submit is accepted or the route is discarded.

The first start and every new claim need a connection. A route this device already holds, with its products stored, opens without one.

### A submit whose answer is lost

The submission is stored before it is sent, and sending the same list again gets the same answer.

```mermaid
sequenceDiagram
    actor Picker
    participant App as App and Room
    participant Job as WorkManager job
    participant Server
    Picker->>App: Finish the route
    App->>App: Store the submission as pending
    App->>Job: Schedule for the next connection
    App-->>Picker: Done, waiting to sync
    Job->>Server: PUT the complete pick list
    Server->>Server: Save the picks and end the lock
    Server--xJob: 200, lost on the way
    Note over Job: Timeout,<br/>retry after 30 s or more
    Job->>Server: PUT the same pick list
    Note over Server: Same sender and same list,<br/>so nothing is written
    Server-->>Job: 200, the same answer
    Job->>App: Mark as sent, clear the submission
```

The second request arrives when the lock is already gone. The server still accepts it, because it remembers who submitted last and a hash of that list.

### What happens when it fails

| What goes wrong | What the app does |
|---|---|
| No connection at submit | The submission waits in the outbox until WorkManager sees a network. |
| No connection at discard, or at a change of depot or date | The picks are dropped at once. WorkManager releases the lock when it sees a network, unless the route is claimed again first. |
| Timeout, `5xx`, `408` or `429` | Tries again with exponential backoff, starting at 30 s. |
| The server refuses the submit | Marks it "Not sent" and keeps every pick. The picker retries or discards. |
| The claim is gone and nobody holds the route | The submit is refused. A retry claims the route again and sends, unless the route was served meanwhile. |
| Another picker claimed the route after the lock expired | The submit is refused, and so is every retry while that lock lasts. The picks stay on the device. |
| A pick changes while the submit is on its way | Only the picks that were sent are marked as sent. The change stays unsent. |
| The app dies between storing and scheduling | The next start finds the submission and schedules it. |
| The work day changes during a request | The late answer is dropped, so old rows can't pass for new ones. |

## Route lifecycle

The server gives a route to one device at a time, and a route that is left behind becomes free again after 4 hours.

```mermaid
stateDiagram-v2
    state "Not served" as Open
    state "Serving, locked by one device" as Serving
    state "Partially served" as Partial
    state "Served" as Served
    [*] --> Open
    Open --> Serving: claim
    Partial --> Serving: claim
    Serving --> Open: release or expiry
    Serving --> Partial: submit, products missing
    Serving --> Partial: release or expiry
    Serving --> Served: submit, everything picked
    Served --> [*]
```

Each route starts over with every sales date. A claim that is released or expires brings back the status from before it. A single SQL statement decides a claim, so two simultaneous requests have one winner. The other gets `409 ROUTE_LOCKED`, and the app refreshes the statuses and says that the route is taken. An expired lock still accepts its holder's picks, unless another device has claimed the route since.

## Identity without accounts

A picker never signs in: the app registers itself on the first request, and replaces a refused token without asking anyone.

```mermaid
sequenceDiagram
    participant App
    participant Server
    Note over App,Server: First request, no token stored yet
    App->>Server: POST /v1/installations
    Server-->>App: 201 with a random token
    App->>Server: The request, with the token
    Note over App,Server: Later, the server refuses the token
    App->>Server: A request, with the old token
    Server-->>App: 401
    App->>Server: POST /v1/installations
    Server-->>App: 201 with a new token
    App->>Server: The same request, once more
```

Requests that arrive during a registration wait for it and share its result, so parallel requests cause one registration. The token goes to the API host only, is hidden in logs and is left out of backups. On the device it is plain text in the app's private storage; the server keeps only its hash.

## Code architecture

Features know the domain and never the data sources, so storage or transport can change behind them. An arrow means "depends on".

```mermaid
flowchart TD
    app[":app"] --> features[":feature:*<br/>onboarding, home, routes, picking,<br/>tickets, statistics, settings"]
    app --> data[":core:data"]
    app --> scanner[":core:scanner"]
    features --> shared[":core:mvi, :core:navigation,<br/>:core:ui, :core:designsystem,<br/>:core:analytics"]
    features --> domain[":core:domain"]
    data --> domain
    data --> network[":core:network"]
    data --> database[":core:database"]
    data --> datastore[":core:datastore"]
    domain --> model[":core:model"]
```

- **MVI.** Each screen has one immutable state, takes intents, and sends effects only for one-off events such as navigation.
- **Enforced boundaries.** Every module has an allow-list, and the CI build fails on a dependency that is not on it. The [architecture notes](docs/architecture.md) have the full picture.

## Trade-offs

| Decision | What it costs |
|---|---|
| [Room as the only source for routes, products and picks](docs/decisions/0003-offline-first.md) | Reads merge server and local tables. Changing the depot or date is refused while picks are unsent, unless the picker discards them. |
| [A hosted server without accounts](docs/decisions/0008-hosted-server.md) | A replaced token is a new identity, so routes claimed with the old one stay locked until they expire. Moving the server needs an app update. |
| [Modules with enforced boundaries](docs/decisions/0001-modules.md) | Each layer maps its own models, and a new core module needs a rule before CI accepts it. |
| [One state per screen](docs/decisions/0002-mvi.md) | Even a simple screen carries a contract of state, intents and effects. |
| [Analytics only after consent](docs/decisions/0006-analytics-consent.md) | Usage and crash data cover only the people who agreed. |

## How it is verified

- **878 JVM tests** cover rules, sync, errors, view models and screens. The sync tests run real repositories and Room against a test server.
- **316 reference screenshots** fail CI when a screen changes by accident.
- **15 device tests** run on an emulator for every pull request, including a route finished offline and submits the server refuses.
- **80 % line coverage** is the minimum for domain, data, network, storage and view models. UI code is not part of that number; screenshots and UI tests cover it.
- **890 ms median cold start** with the baseline profile, 1041 ms without, [measured on an emulator](docs/performance.md).

## To see X, open Y

| To see | Open |
|---|---|
| A refresh merging with unsent work | [`OfflineFirstPickingRepository`](core/data/src/main/kotlin/com/mohammeduzair/easypick/core/data/OfflineFirstPickingRepository.kt) |
| A submit being sent, retried or refused | [`SubmitPicksWorker`](core/data/src/main/kotlin/com/mohammeduzair/easypick/core/data/SubmitPicksWorker.kt) |
| Registration under parallel requests | [`InstallationTokenInterceptor`](core/network/src/main/kotlin/com/mohammeduzair/easypick/core/network/InstallationTokenInterceptor.kt) |
| Polling with backoff in an MVI screen | [`RoutesViewModel`](feature/routes/src/main/kotlin/com/mohammeduzair/easypick/feature/routes/RoutesViewModel.kt) |
| The allow-list of module dependencies | [`ModuleRules`](build-logic/convention/src/main/kotlin/ModuleRules.kt) |
| The failures of a submit, as tests | [`SubmitPicksWorkerTest`](core/data/src/test/kotlin/com/mohammeduzair/easypick/core/data/SubmitPicksWorkerTest.kt) |
| A route finished offline, on a device | [`PickRouteOfflineJourneyTest`](app/src/androidTest/kotlin/com/mohammeduzair/easypick/PickRouteOfflineJourneyTest.kt) |

## Author and licence

Built by [Mohammed Uzair](OWNER.md). To build or change the app, see [contributing](CONTRIBUTING.md). Licensed under [Apache 2.0](LICENSE).
