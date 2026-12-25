# Decisions by the owner

| Date | Topic | Decision |
|---|---|---|
| 2026-12-23 | Workflow | No pull requests. Reviewed work goes straight to the main branch. Only Dependabot opens pull requests, every Monday. |
| 2026-12-23 | Attribution | No AI assistant appears as a commit author, committer or co-author. Harness files (`.claude/`, `.revamp/`) may name tools and models; app code, docs, commit messages and branches don't. |
| 2026-12-23 | Libraries | Latest stable versions. MVI presentation layer. Material 3. Navigation 3. |
| 2026-12-23 | Analytics | Firebase Analytics in a new project under the owner's Google account. Other services only if free. |
| 2026-12-23 | Mixpanel and Aikido | Connect both if they are free. Checked on their pricing pages on 2026-12-23. Mixpanel Free: no card, 1 million events a month, EU residency chosen when the project is created. Aikido Developer: free, no card, 2 users, 10 repositories, scan every 3 days, no pull request checks. Steps: `plan/runbook-mixpanel-aikido.md`, card P6-06. Done 2026-12-23: Mixpanel account and project "EasyPick" (EU, Europe/Berlin); token and server URL in `.revamp/secrets/mixpanel.properties`, never copied elsewhere. |
| 2026-12-23 | Owner file | OWNER.md at the repo root. |
| 2026-12-23 | Application id and brand | App name "Easy Pick", application id `com.mohammeduzair.easypick` (debug: `.debug` suffix). No name or logo of the former brand in the app. |
| 2026-12-23 | Languages | English (default) and machine-translated Arabic. All other languages are removed. No human text check. |
| 2026-12-23 | Repository name | `easy-pick`. The local folder is `EasyPick`. |
| 2026-12-23 | Former brand | Its name appears nowhere in the project: code, packages, resources, docs, commits, branches. The guard blocks it. |
| 2026-12-23 | README | Rewritten: precise, structured like a professional app README. Lands with the new build. |
| 2026-12-23 | Agent and skill runtime | Every agent and every skill runs on Sonnet 5.6 (`claude-sonnet-5-6`) at medium effort, including reviewer and planner (replaces the earlier choice of Opus for those two). `skill-check.py` enforces it. |
| 2026-12-23 | Repository history | Keep the repository. After wave 1 is integrated and CI is green, replace its history with one clean commit by one force push (`plan/02-foundation.md`, card P1-08). Approved for exactly this, once; replaces the earlier "keep the history". The hook, `guard.sh` and permission settings are not changed for it. Old pull request pages (#1 to #6) keep showing old commits until GitHub Support purges them. |
| 2026-12-23 | Branch | `main` only, no branch called `master`. Renamed on GitHub and locally; the GitHub ruleset \"No master branch\" blocks creating it. |
| 2026-12-23 | Build variants | No product flavors, only `debug` and `release`. No fake backend module, no demo options, no server address setting. The server wave is dropped. |
| 2026-12-23 | Backend | The app always reads `https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/`. Writes cannot reach GitHub and are answered on the device by an interceptor. Room is the source of truth (`plan/01-architecture.md`, section 7). No bundled data. Errors are tested with MockWebServer or fakes. |
| 2026-12-23 | Research files | These decisions win over the research files. Overridden in `research/03-data-backend-spec.md`: the `/api/v1` prefix (there is none; paths end in `.json`), 14.3 (flavors, fake backend, server address), the server address line of 16, and in 15 what architecture 7 changes. `demo` and `live` mentioned in any research file or in `reference-build` do not apply. |
| 2026-12-23 | Themes | Only light (default) and dark. No dynamic colour anywhere. The choice System, Light or Dark stays, System by default. Overrides feature spec 5.12 and 13 and the dynamic colour parts of `research/04-versions-and-guidance.md` and `reference-build`. |
| 2026-12-23 | Public wording | The public project never mentions a revamp, a rebuild or the old 2020 version: not in the README, docs, code, commit messages or repository page. |
| 2026-12-23 | Planning folder | All of `.revamp` is deleted from the repository and disk once the work is complete (`plan/07-release.md`, card P6-07). Local-only files are deleted only after the owner confirms. |
| 2026-12-23 | Second history rewrite | After `.revamp` is removed, the history of `main` is replaced again by one clean commit, so no old account name, assistant name or revamp wording remains in it. The owner runs the force push from their own terminal; agents are blocked from it (`plan/07-release.md`, card P6-07). Adds to "Repository history". |
| 2026-12-23 | Lock files | Gradle dependency lock files are committed for all modules, `build-logic` and the plugin classpaths. A stale file fails CI; CI gets no write access (`plan/02-foundation.md`, card P1-11). |
| 2026-12-25 | Hosted server (replaces "Backend", "Build variants" on the server and "Static API data") | The app calls its own server on Northflank: staging for `debug`, production for `release`. Nothing is read from GitHub and no write is answered on the device. `mock-api/v1/` is only test start data (`docs/decisions/0008-hosted-server.md`). |
| 2026-12-25 | Installation token (replaces "Headers", no device id) | Each installation gets an anonymous token from the server and sends it to that server only. No device id is read or sent. Approved by the owner. |
| 2026-12-25 | Papers saved (replaces "Papers saved", one sheet added on the device) | The server counts the sheets; the device keeps no count. |

## Defaults taken by the plan (the owner can overrule any of them)

| Topic | Default | Why |
|---|---|---|
| Backend | Firestore and Storage are dropped | A reviewer can clone and run without a server or a Firebase project |
| Firebase | Analytics and Crashlytics only, behind an interface, only when the config file exists | Free, and the app still builds without it |
| Mixpanel | A third tracker behind `AnalyticsTracker`, active only with a token. No automatic events, no session replay | Several trackers can run together, none is required |
| Consent | Off by default, decides in every build type | One rule, and a debug build can check the connection |
| Aikido | Connected only after the old code is out of the repository | Its first report should be about the new app |
| detekt | 2.0.0-alpha.8, the one exception to "stable only" | The last stable version predates Kotlin 2.5 and AGP 9 |
| Dates | `java.time` | Native from minSdk 26, one library less |
| Pick target | `freshLoad`. 0 = not picked, below target = partially picked, target or more = picked | The old code marked everything as picked |
| Status colours | Green means done, always with icon and text | The old meaning (green = free) confuses new readers |
| Voice | Push-to-talk search only | The always-on wake word crashes on most commands |
| Scanner | Routes and products; products get a `barcode` field | Onboarding always promised it |
| Dropped screens | Login, Exit tile, self-update, mandatory network setup | Broken or without value |
| Illustrations | The 14 Lottie files are not carried over; simple vector illustrations are drawn new | Their licences are unknown |
| Seed data | Invented names only | The old data looks like real customers |

## Design decisions taken from the specs (details in the cards)

| Card | Topic | Decision |
|---|---|---|
| P2-01 | Headers | Owner decision: no `X-Device-Id`, no device id in settings, no `ClientInfoProvider`; only `X-App-Version` and `Accept-Language`. Overrides data spec 14.1 and 15 |
| P2-01 | Upload | `:core:data` reads attachments into `TicketFile` (name, type, bytes) |
| P2-05 | Depot and date | Not parameters of the repositories: read from settings at call time, null sales date = today. A submission keeps its own depot and date |
| P2-05 | `PICKS_WAITING` | Any stored pick or pending or failed submission, on any route |
| P2-05 | Scheduler | `schedule(routeNumber)` and `cancel(routeNumber)` |
| P2-05 | Offline claim | Inside `RouteRepository.claim`: allowed when the route is held by this device and its products are stored |
| P2-05 | Lost lock | `PickingRepository.submit` claims again when the stored failure is `LOCK_REQUIRED`; the screen's "Try again" just calls `submit` |
| P3-02 | Messages | Effects carry `UiText`; state keeps `AppError` |
| P3-02 | Status polling | 15 s, doubled after a failure up to 2 min, part of the shared state flow |
| P9 data | Static API data | Superseded by the 2026-12-25 "Hosted server" row above: the app no longer reads static JSON. |
| P2-01 | Write paths | Superseded by the 2026-12-25 "Hosted server" row above: writes go to the server's endpoints, not to files. |
| P2-01 | Writes offline | Superseded by the 2026-12-25 "Hosted server" row above: no write is answered on the device. |
| P2-03 | Local tables | Superseded by the 2026-12-25 "Hosted server" row above: `saved_papers` is gone, and there are no static values. `route_overrides` and `submitted_picks` remain. |
| P2-05 | Papers saved | Owner decision: 1 sheet for each submitted route and sales date, added to the static days |
| P2-05 | Statistics range | Owner decision: 7, 30 and 90 days count back from the newest date in the data (server days and local submissions), not from today. Custom uses the picked dates |

## Unattended run (2026-12-23)
- The owner asked for waves 2 to 6 to run without questions, until the planning folder is removed.
- P1-08 moves into P6-07, so the owner runs one force push, at the end. Wave 2 no longer waits for it.
- No pause after the Routes screen (P3-02); screenshots are kept for a later look.
- Steps only the owner can do (sign-in, two-step checks, terms, force push) are collected and left for last.
- Backend: the owner chose a separate repository, `mohammed-uzair/easy-pick-backend` (private, README only), for a later server on Northflank: REST, GraphQL, WebSockets, server-sent events and Firebase push. The app plan does not change: it still reads from GitHub.
- Parallel start: P3-01 and P5-01 run before their listed dependencies (P2-05, P3-03), since they use only models and interfaces already on main. Other screens still wait for P3-03.
- P6-05 step 3 (docs/architecture.md and decision records) runs early, with no build; the README, screenshots and recording stay in wave 6.
- Parallel start (owner asked for more agents): P4-01, P4-03, P4-04 and P4-06 are built before P3-03; rework follows if the Routes review changes the pattern.
