# Architecture rules

What code must look like. The picture for human readers is `docs/architecture.md`, the reasons are in `docs/decisions/`; change them in the same ticket when a rule changes. Data, server and sync: `.claude/docs/data-and-sync.md`.

## Modules
| Module | Contents |
|---|---|
| `build-logic` | Convention plugins, quality gates, module rules |
| `:app` | Application, `MainActivity`, `NavDisplay`, deep links, server address, frame monitoring |
| `:core:model` | Domain models (plain Kotlin) |
| `:core:domain` | Repository interfaces, rules with real logic, `Outcome`, `AppError` (plain Kotlin) |
| `:core:common` | Dispatcher and scope qualifiers, `suspendRunCatching`, the only module that reads system time |
| `:core:mvi` | `MviViewModel`, effect collection |
| `:core:navigation` | Keys, `Navigator`, `EntryBuilder`, bottom sheet scene, scan result bus |
| `:core:designsystem` | Theme, tokens, components without domain knowledge |
| `:core:ui` | Components that know domain models, `UiText`, `AppError` to text |
| `:core:network` | OkHttp, Retrofit, DTOs, `safeApiCall`, header and token interceptors |
| `:core:database` | Room 3: entities, DAOs, migrations, exported schemas |
| `:core:datastore` | Settings and token store |
| `:core:data` | Repository implementations, mapping, submit worker |
| `:core:analytics` | Typed events, trackers behind one consent switch, experiments |
| `:core:scanner` | Camera barcode scanner behind `ScannerKey` |
| `:core:testing`, `:core:testclock`, `:core:mockapi` | Test only: fakes and helpers, fixed clock, mock API server |
| `:feature:*` | `onboarding`, `home`, `routes` (**the reference feature**), `picking`, `tickets`, `statistics`, `settings` |
| `:baselineprofile` | Startup and scrolling profile, benchmarks |

## Who may depend on whom
`build-logic/convention/src/main/kotlin/ModuleRules.kt` is the source and fails the build. A new module needs an entry there and in `settings.gradle.kts`.
- `:app` may use everything. A feature may use `model, domain, common, mvi, navigation, designsystem, ui, analytics`, never another feature, `:core:data`, `:core:scanner`, storage or network.
- `:core:data` is the only module that sees network, database and datastore together.
- Test-only modules are named only in test configurations.

## MVI
One screen has four files: `XContract.kt`, `XViewModel.kt`, `XScreen.kt`, `XNavigation.kt`. A second destination of the module gets its own `YScreen.kt` (detekt allows 11 functions a file). How to write each: skill `build-feature`.
- **State**: one `@Immutable` data class whose defaults are the first frame. Content, refresh and error are separate fields, so a failed refresh keeps the content.
- **Intent**: a sealed interface named after what the user did (`RouteClicked`). **Effect**: only for navigation or a message after finished work.
- The ViewModel keeps only what the user or a running call changed. A pure top-level function builds the state from repository data and that input. Never copy a repository list into a field.
- Public surface: `state`, `effects`, `onIntent`. State is shared with `WhileSubscribed`, so work inside it (polling) stops when nobody looks.
- `XRoute` gets the ViewModel and handles effects; `XScreen(state, onIntent)` is stateless and used by previews and tests.

## Errors
Repository calls that use the network return `Outcome<T>` and don't throw.

| `AppError` | Meaning | Worker |
|---|---|---|
| `Offline`, `Timeout` | no answer | retry |
| `ServerFailure` | every 5xx, 408, 429 | retry |
| `Api(code)` | any other 4xx, by its `code` | fail, keep the picks |
| `Unexpected(cause)` | a bug or a broken answer | fail, keep the picks |

`:core:ui` turns an error into text. A screen shows content plus a banner when it has data, else a full-screen error with Retry.

## Time
Inject `kotlin.time.Clock` and `TimeZone`; dates are `kotlinx.datetime.LocalDate`. Only `core/common/src/main/kotlin/com/mohammeduzair/easypick/core/common/di/TimeModule.kt` reads the system (`config/check-time.sh`). Tests use `TestClock` of `:core:testclock`.

## Design system
Material 3 with every colour role filled. Two schemes, light and dark; no dynamic colour. Own tokens only for spacing and status styles (`open`, `inProgress`, `partial`, `done`): container colour, content colour and icon, so colour is never the only signal. Touch targets are at least 48 dp. Every text exists in `values/` and `values-ar/`; Arabic words follow `docs/arabic-glossary.md`.

## Builds
- No product flavors. `debug` adds `.debug` to the id; `release` is minified with R8.
- The app builds without any key: Firebase needs `app/google-services.json`, Mixpanel a token, signing the `SIGNING_*` variables (else the debug key).
- The version is only in `version.properties`.

## Quality gates (`qualityFull`)
Spotless with ktlint, detekt with Compose rules, Android Lint with warnings as errors, module rules, unit tests, screenshots (Roborazzi), line coverage of at least 80 % on domain, data, network, storage and ViewModels, debug and release builds, and the device tests compile. CI adds `config/check-locks.sh`, `config/check-time.sh` and `config/check-no-mocks.sh`, and runs the device journeys on an API 37 emulator.
