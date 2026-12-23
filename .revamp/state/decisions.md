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

## Defaults taken by the plan (the owner can overrule any of them)

| Topic | Default | Why |
|---|---|---|
| Backend | Firestore and Storage are dropped. `demo` flavor with a fake backend is the default; `live` flavor talks to a Ktor server (last wave, optional) | A reviewer can clone and run without a server or a Firebase project |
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
| P2-01 | Headers and host | `ClientInfoProvider.deviceId()` and `ServerAddressProvider.current()` return null before settings are read; repositories await the settings before every network call. The live server is reached over `http` on the local network |
| P2-01 | Upload | `:core:data` reads attachments into `TicketFile` (name, type, bytes) |
| P2-05 | Depot and date | Not parameters of the repositories: read from settings at call time, null sales date = today. A submission keeps its own depot and date |
| P2-05 | `PICKS_WAITING` | Any stored pick or pending or failed submission, on any route |
| P2-05 | Scheduler | `schedule(routeNumber)` and `cancel(routeNumber)` |
| P2-05 | Offline claim | Inside `RouteRepository.claim`: allowed when the route is held by this device and its products are stored |
| P2-05 | Lost lock | `PickingRepository.submit` claims again when the stored failure is `LOCK_REQUIRED`; the screen's "Try again" just calls `submit` |
| P3-02 | Messages | Effects carry `UiText`; state keeps `AppError` |
| P3-02 | Status polling | 15 s, doubled after a failure up to 2 min, part of the shared state flow |
| P9 data | Static API data | Owner decision: all static JSON is also kept in the repository under `mock-api/v1/` (`plan/09-static-data.md`) |
