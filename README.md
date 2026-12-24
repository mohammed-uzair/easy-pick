# Easy Pick

An Android app for warehouse picking without paper. A picker claims a delivery route, picks its products by crates and pieces, and submits the result. Claiming a route needs a network connection, unless this device already holds it and has its products stored. Picking and submitting also work offline.

## What it does

- **Routes.** Search, filter and sort the day's routes, see their live status and claim one.
- **Picking.** Work through the products of a route and enter crates and pieces, then finish the route.
- **Offline.** Picking and submitting work without a connection; picks are sent when it returns. Claiming a route needs a connection, unless this device already holds it and has its products stored.
- **Statistics.** A chart of the sheets of paper saved.
- **And also.** A home screen with the day's progress, onboarding, tickets with pictures, light and dark theme, English and Arabic (right to left).

## Try it

With JDK 21 and the Android SDK installed, and a device or emulator (Android 8.0 or newer) connected:

```bash
git clone https://github.com/mohammed-uzair/easy-pick.git && cd easy-pick && ./gradlew :app:installDebug
```

The app starts with invented sample data for depot 101, read from the [`mock-api`](mock-api) folder of this repository on GitHub, so the first start needs a network. No server, account or key is needed.

## Tech stack

| Category | Stack |
|---|---|
| **Language** | Kotlin, Coroutines, Flow |
| **SDK** | See [`libs.versions.toml`](gradle/libs.versions.toml) |
| **UI** | Jetpack Compose, Material 3, light and dark theme |
| **Architecture** | MVI, unidirectional data flow, multi-module |
| **Navigation** | Navigation 3 |
| **DI** | Hilt |
| **Networking** | Retrofit, OkHttp, kotlinx.serialization |
| **Storage** | Room, DataStore |
| **Background work** | WorkManager |
| **Camera** | CameraX, ML Kit barcode scanning |
| **Analytics** | Firebase Analytics, Crashlytics and Mixpanel, all optional |
| **Testing** | JUnit, Turbine, MockWebServer, screenshot tests, Compose UI tests |
| **Quality** | Spotless, detekt, Android Lint, coverage threshold, module dependency check |

## Architecture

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

The diagram shows the main dependencies. A feature can't see another feature, or the network, database or data modules, and the build fails if it tries. The full picture is in the [architecture notes](docs/architecture.md).

## Five decisions

| Decision | Reason |
|---|---|
| [Modules with enforced boundaries](docs/decisions/0001-modules.md) | Layering that is only a convention erodes. Here a wrong dependency fails the build. |
| [MVI for presentation](docs/decisions/0002-mvi.md) | A picking screen mixes stored data, input and running requests. One state keeps them from drifting apart. |
| [Offline first with Room](docs/decisions/0003-offline-first.md) | Warehouse coverage can be patchy, and picked quantities must not get lost. |
| [Static files as the backend](docs/decisions/0004-static-backend.md) | Anyone can clone and run the app without a server or an account. |
| [Analytics behind consent](docs/decisions/0006-analytics-consent.md) | Usage and crash data need the user's permission, so sharing is off until switched on. |

## Testing

| What | How |
|---|---|
| Domain rules, repositories, sync | JUnit unit tests, with fakes from `:core:testing` |
| HTTP and error handling | MockWebServer |
| View models and state | JUnit and Turbine |
| Screens | Compose UI tests on the JVM with Robolectric |
| Appearance | Roborazzi screenshot checks, including dark theme, Arabic and large text |
| Module boundaries | A Gradle task checks every module against an allow-list |

`./gradlew qualityFull` runs all of it, plus formatting, detekt, Android Lint with warnings as errors, a line coverage threshold of 80 % on domain, data and view models, and debug and release builds. CI runs it on every push to `main` and every pull request.

## Build types
`debug` and `release`. Debug builds add the suffix `.debug` to `com.mohammeduzair.easypick`.

## Development

You need a current Android Studio and JDK 21. Use the Gradle wrapper. See [contributing](CONTRIBUTING.md).

```bash
./gradlew :app:assembleDebug              # build
./gradlew :feature:routes:qualityQuick    # check one module
./gradlew qualityFull                     # everything CI runs
./gradlew spotlessApply                   # fix formatting
./gradlew lockDependencies --write-locks  # rewrite the lock files
```

**Firebase.** Put your own `google-services.json` into `app/` to send analytics. The file must register both `com.mohammeduzair.easypick` and `com.mohammeduzair.easypick.debug`, or the debug build fails. Without the file nothing goes to Firebase; debug builds write events to the log.

**Code analysis.** CI sends each push to `main` to [SonarQube Cloud](https://sonarcloud.io), with the coverage of the rules, data and view models. The job signs in with its GitHub identity, so no token is stored; it needs secretless analysis enabled for the SonarQube Cloud organisation. Forks skip it. To run it in your own copy, change the organisation, project key and repository name in [`build.gradle.kts`](build.gradle.kts) and [`ci.yml`](.github/workflows/ci.yml).

**Mixpanel.** Set `MIXPANEL_TOKEN` as a Gradle property or an environment variable to send events there. Without it nothing goes to Mixpanel.

**Signing.** Release builds read the key from the `SIGNING_*` environment variables and fall back to the debug key, so anyone can build one.

**Dependencies.** Dependency versions are locked in committed files. After changing a dependency or a version, rewrite the files with `./gradlew lockDependencies --write-locks` and commit them; CI fails on a stale one. Dependabot opens updates every Monday.

## Owner

See [OWNER.md](OWNER.md). Licensed under [Apache 2.0](LICENSE).
