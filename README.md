# Easy Pick

An Android app for warehouse picking without paper. A picker claims a delivery route, picks its products by crates and pieces, and submits the result. Claiming a route needs a network connection, unless this device already holds it and has its products stored. Picking and submitting also work offline.

<img src="docs/images/picking.gif" alt="Claiming route 129, picking three products and finishing the route" width="320">

## What it does

- **Routes.** Search, filter and sort the day's routes, see their live status and claim one.
- **Picking.** Work through the products of a route, enter crates and pieces, then finish the route.
- **Barcode scanning.** Point the camera at a barcode or QR code to open a route or a product.
- **Voice search.** Tap the microphone and speak a search, or say "start serving" and a route number. It uses the speech recogniser of the device and is hidden where there is none.
- **Offline.** Picking and submitting work without a connection; picks are sent when it returns. Claiming a route needs a connection, unless this device already holds it and has its products stored.
- **Statistics.** A chart of the sheets of paper saved, over 7, 30, 90 or chosen days.
- **Large screens.** A navigation rail, and the product list beside the pick sheet.
- **And also.** A home screen with the day's progress, onboarding, tickets with pictures, light and dark theme, English and Arabic (right to left).

## Screenshots

| Routes | Picking | Statistics |
|---|---|---|
| <img src="docs/images/routes-light.png" alt="Route list, light theme" width="240"> | <img src="docs/images/pick-light.png" alt="Pick sheet with crates and pieces" width="240"> | <img src="docs/images/statistics-light.png" alt="Paper saved chart, light theme" width="240"> |
| **Dark theme** | **Dark theme** | **Arabic** |
| <img src="docs/images/routes-dark.png" alt="Route list, dark theme" width="240"> | <img src="docs/images/statistics-dark.png" alt="Paper saved chart, dark theme" width="240"> | <img src="docs/images/routes-arabic.png" alt="Route list in Arabic, right to left" width="240"> |

<img src="docs/images/tablet.png" alt="Tablet layout with the product list beside the pick sheet" width="760">

## Try it

You need JDK 25, the Android SDK with `ANDROID_HOME` pointing to it (licences accepted), and one device or emulator with Android 8.0 or newer connected. Then:

```bash
git clone https://github.com/mohammed-uzair/easy-pick.git && cd easy-pick && ./gradlew :app:installDebug
```

Open **Easy Pick** on the device. It shows invented data for depot 101 from the Easy Pick server, so the first start needs a network. Release builds use the production server, all other builds, including this one, use staging. Claims, submitted picks and problem reports are sent there, so don't enter anything private. No account or key is needed: the server gives each installation an anonymous token.

## Links

With the app installed, these links open a screen. Before onboarding is finished, the screen opens after it.

| Link | Opens |
|---|---|
| `easypick://routes` | The list of routes |
| `easypick://routes/{number}` | The list of routes, asking to claim that route |
| `easypick://statistics` | Statistics |
| `easypick://settings` | Settings |
| `easypick://report` | The form to report a problem |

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
| **Voice** | The device's speech recogniser |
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

The diagram shows the main dependencies. `:app` also uses the other core modules directly. A feature can't see another feature, or the network, database or data modules, and the quality checks fail if it tries. The full picture is in the [architecture notes](docs/architecture.md).

## Five decisions

| Decision | Reason |
|---|---|
| [Modules with enforced boundaries](docs/decisions/0001-modules.md) | Layering that is only a convention erodes. Here a wrong dependency fails the checks. |
| [MVI for presentation](docs/decisions/0002-mvi.md) | A picking screen mixes stored data, input and running requests. One state keeps them from drifting apart. |
| [Offline first with Room](docs/decisions/0003-offline-first.md) | Warehouse coverage can be patchy, and picked quantities must not get lost. |
| [A hosted server](docs/decisions/0008-hosted-server.md) | Claims, picks and reports have to be stored and shared between devices. |
| [Analytics behind consent](docs/decisions/0006-analytics-consent.md) | Usage and crash data need the user's permission, so sharing is off until switched on. |

## Testing

| What | How |
|---|---|
| Domain rules, repositories, sync | JUnit unit tests, with fakes from `:core:testing`; repositories and sync over the mock API |
| HTTP and error handling | MockWebServer; network tests and device journeys share the `:core:mockapi` server |
| View models and state | JUnit and Turbine |
| Screens | Compose UI tests on the JVM with Robolectric |
| Appearance | Roborazzi screenshot checks, including dark theme, Arabic and large text |
| Module boundaries | A Gradle task checks every module against an allow-list |
| Whole journeys | Device tests that pick a route online and offline, run on an API 37 emulator for every pull request and every push to `main`, and on Sundays on three virtual and one physical device in Firebase Test Lab; the leak check runs on the emulator only |
| Performance | Macrobenchmarks and a baseline profile in `:baselineprofile` |

`./gradlew qualityFull` runs everything down to the module boundaries, plus formatting, detekt, Android Lint with warnings as errors, a line coverage threshold of 80 % on domain, data, network, storage and view models, and debug and release builds. CI runs it on every push to `main` and every pull request.

## Performance

Startup and scrolling of a release-like build, with and without the baseline profile. **Measured on an emulator** (Pixel 10 Pro image, API 37, hardware graphics, 10 iterations each), so compare the two columns; they are not device figures.

| Measure | Without profile | With profile |
|---|---|---|
| Cold start, median time to initial display | 1041 ms | 890 ms |
| Route list scroll, frame CPU time P50 / P95 | 22.8 / 40.2 ms | 22.9 / 35.1 ms |
| Route list scroll, frame overrun P95 | 44.7 ms | 26.3 ms |
| Product list scroll, frame CPU time P50 / P95 | 25.1 / 50.8 ms | 24.3 / 37.9 ms |
| Product list scroll, frame overrun P95 | 63.9 ms | 30.0 ms |

## Build types
`debug` and `release`. Debug builds add the suffix `.debug` to `com.mohammeduzair.easypick`.

## Development

You need a current Android Studio and JDK 25. Use the Gradle wrapper. See [contributing](CONTRIBUTING.md).

```bash
./gradlew :app:assembleDebug              # build
./gradlew :feature:routes:qualityQuick    # check one module
./gradlew qualityFull                     # everything CI runs
./gradlew spotlessApply                   # fix formatting
./gradlew lockDependencies --write-locks  # rewrite the lock files
```

**Firebase.** Put your own `google-services.json` into `app/` to send analytics. The file must register both `com.mohammeduzair.easypick` and `com.mohammeduzair.easypick.debug`, or the debug build fails. Without the file nothing goes to Firebase; debug builds write events to the log.

**Code analysis.** CI sends each push to `main` to [SonarQube Cloud](https://sonarcloud.io), with the coverage of the rules, data, network, storage and view models. The job signs in with its GitHub identity, so no token is stored; it needs secretless analysis enabled for the SonarQube Cloud organisation. Forks skip it. To run it in your own copy, change the organisation, project key and repository name in [`build.gradle.kts`](build.gradle.kts) and [`ci.yml`](.github/workflows/ci.yml).

**Test Lab.** The weekly device tests run only where the GitHub variable `TEST_LAB_PROJECT_ID` is set, and sign in with `TEST_LAB_WIF_PROVIDER` and `TEST_LAB_SERVICE_ACCOUNT`.

**Mixpanel.** Set `MIXPANEL_TOKEN` as a Gradle property or an environment variable to send events there. Without it nothing goes to Mixpanel.

**Signing.** Release builds read the key from the `SIGNING_*` environment variables and fall back to the debug key, so anyone can build one.

**Dependencies.** Dependency versions are locked in committed files. After changing a dependency or a version, rewrite the files with `./gradlew lockDependencies --write-locks` and commit them; CI fails on a stale one. Dependabot opens updates every Monday.

## Owner

See [OWNER.md](OWNER.md). Licensed under [Apache 2.0](LICENSE).
