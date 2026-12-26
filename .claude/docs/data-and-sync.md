# Data, server and sync

The contract between the app and its server, and what the device stores. How to write the code: skill `build-data-layer`.

## Environments
| Build | Server |
|---|---|
| `release` | production |
| `debug` and every other build type | staging |
| Unit and device tests | `:core:mockapi`, started with the files of `mock-api/v1/` |

The addresses are constants in `app/build.gradle.kts` and end in `/v1/`. Running and promoting the server: `.claude/docs/services.md`.

## Endpoints
All relative to `/v1/`. Every depot call takes `date=yyyy-MM-dd`, except statistics.

| Call | Notes |
|---|---|
| `POST installations` | Gives the anonymous token |
| `GET depots/{d}/routes` | Optional `group`; the app never sends it (see below) |
| `GET depots/{d}/route-statuses` | Status and lock only, for polling |
| `GET depots/{d}/routes/{r}` | One route |
| `GET depots/{d}/routes/{r}/products` | With `picked`, what the server has |
| `PUT`, `DELETE depots/{d}/routes/{r}/lock` | Claim and give back. Giving back restores the status before the claim. A claim runs out on the server after 4 hours |
| `PUT depots/{d}/routes/{r}/picks` | Submit. Replaces all picks of the route, answers the new status, frees the lock. Sending the same again is safe |
| `GET depots/{d}/statistics/papers-saved` | `from`, `to`, at most 366 days |
| `POST tickets` | Multipart: `ticket` (JSON) and `files`, with an `Idempotency-Key` header |

Headers: `X-App-Version`, `Accept-Language`, `Authorization: Bearer <token>`. The token goes to the API host only, is redacted in logs, and after a 401 is replaced once and the request repeated. There are no accounts and no device id.

Errors are `application/problem+json`. The app reads only `code`: `INVALID_REQUEST`, `ROUTE_NOT_FOUND`, `DEPOT_NOT_FOUND`, `ROUTE_LOCKED`, `ROUTE_ALREADY_SERVED`, `LOCK_REQUIRED`, `NOTHING_PICKED`, `UNKNOWN_PRODUCT`, `PAYLOAD_TOO_LARGE`, anything else `UNKNOWN`. A new server code needs a new `ApiErrorCode` and a text.

The server decides who holds a route, what a submit leaves behind and how much paper was saved. No write is answered on the device.

## Tables (Room, `core/database`)
| Table | Holds | A refresh |
|---|---|---|
| `routes` | Server | replaces all |
| `products` | Server | upserts, deletes missing ones |
| `route_overrides` | This device's claim, with the status before it | never changes it |
| `picks` | Picks not sent yet | never touches it |
| `submitted_picks` | What was sent, or what the server says was picked | see below |
| `pending_submissions` | Outbox: `PENDING` or `FAILED` with a code | never touches it |

Reads merge server and local tables; a pick shown is the `picks` row, else the `submitted_picks` row. No local table has a foreign key to a server table. A schema change needs a new version, a migration, its test and the exported schema file.

## Flows
- **Work day** = depot + sales date (none stored means today). Every write first checks that the day is still the one the request was made for (`WorkDayGuard`): the next day has the same route numbers.
- **Refresh routes**: deletes claims and sent picks of other work days (routes with a waiting submission keep theirs), then asks for all groups. The group of the settings is filtered when reading, so no route loses its products.
- **Refresh statuses**: skips routes with a waiting submission.
- **Refresh products**: the server's `picked` replaces `submitted_picks`, because others pick too. If this device had something unsent, or sent something meanwhile, it only fills gaps.
- **Claim**: always asks the server. Without a network it succeeds only for a route this device already holds with stored products. `ROUTE_LOCKED` and `ROUTE_ALREADY_SERVED` refresh the statuses.
- **Submit**: nothing picked gives `NOTHING_PICKED`. A failed one with `LOCK_REQUIRED` claims again first. Then the outbox row is written and unique work `submit-picks-<route>` starts: needs a connection, waits 30 s and longer after each failure. It sends `submitted_picks` overlaid with `picks`.
- **Accepted**: in one transaction the status goes to `routes`, the claim is deleted, sent picks are stored, and `picks` and the outbox row go only if they did not change meanwhile.
- **Refused**: the outbox row becomes `FAILED` and the picks stay; the screen offers "Try again" and "Discard".
- **Discard**: cancels the work, drops unsent picks and the outbox row, restores the status before the claim, then frees the lock on the server (see **Lock release**).
- **Change of work day**: answers `PICKS_WAITING` and changes nothing while something is unsent, unless told to discard. Else it stops the submissions, frees the locks (see **Lock release**) and clears every table.
- **Lock release**: if a discard or a change of work day can't reach the server (offline, timeout or server failure), `ReleaseLockWorker` does it, as unique work per work day and route: needs a connection, waits 30 s and longer after each failure, stops when the server refuses. A new claim of the route cancels it, and schedules it again if the claim fails.
- **App start**: `SubmissionRecovery` schedules waiting submissions that lost their work.
- **Papers saved**: 7, 30 and 90 days count back from the newest day the server has, not from today. A custom range uses its dates.
- **Ticket pictures**: at most 6, re-encoded to at most 2048 px without metadata, PNG stays PNG, others become JPEG; together at most 10 MB. The `Idempotency-Key` stays the same until the ticket is edited.

## Later
GraphQL, WebSockets and server-sent events come later, each with its own use case in the app (APPAND-70). Keep the remote data source interfaces free of REST details so they can be added; build none of them before a ticket asks.
