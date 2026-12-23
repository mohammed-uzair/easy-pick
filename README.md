# Easy Pick

An Android app for warehouse picking without paper. A picker claims a delivery route, picks its products by crates and pieces, and submits the result. Claiming a route needs a network connection, unless this device already holds it and has its products stored. Picking and submitting also work offline.

**Status.** In development. The build, the module structure, the quality gates and the data layer are in place. The feature screens are not built yet: today the app shows four tabs with placeholders. The text below describes the target design.

## Try it

```bash
git clone https://github.com/mohammed-uzair/easy-pick.git
cd easy-pick
./gradlew :app:installDebug
```

The data layer reads its sample data from the [`mock-api`](mock-api) folder of this repository on GitHub. No screen loads it yet; once the screens do, the first start will need a network. No server, account or key is needed.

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

```
feature  ──▶  core:domain  ◀──  core:data  ──▶  core:network
  (MVI)        (interfaces)       (offline first)  core:database
                                                   core:datastore
```

| Layer | Contains | May depend on |
|---|---|---|
| `app` | Activity, navigation host, Hilt root | everything |
| `feature/*` | ViewModels, Compose screens | `core` contracts and UI, never another feature |
| `core/domain`, `core/model` | Rules, repository interfaces, models. Pure Kotlin | nothing from Android |
| `core/data` | Repositories, sync | storage and network |
| `build-logic` | Convention plugins and quality gates | - |

The build checks module dependencies against the rules in [`build-logic`](build-logic).

**Offline first.** Routes, products and picks are read only from Room; statistics come from the network and settings from DataStore. Picks are stored at once in their own table, so a refresh can't overwrite them. Submissions wait in an outbox and are sent by WorkManager when the network returns.

**One backend contract.** Reads are static JSON files on GitHub. Writes are answered on the device by an OkHttp interceptor, so Retrofit, JSON parsing and error handling run as they would against a real server.

More detail: [architecture and decision records](docs/architecture.md).

## Build types
`debug` and `release`. Debug builds add the suffix `.debug` to `com.mohammeduzair.easypick`.

## Development

You need a current Android Studio. Use the Gradle wrapper.

```bash
./gradlew :app:assembleDebug              # build
./gradlew :feature:routes:qualityQuick    # check one module
./gradlew qualityFull                     # everything CI runs
./gradlew spotlessApply                   # fix formatting
./gradlew lockDependencies --write-locks  # rewrite the lock files
```

**Firebase.** Put your own `google-services.json` into `app/` to send analytics. The file must register both `com.mohammeduzair.easypick` and `com.mohammeduzair.easypick.debug`, or the debug build fails. Without the file nothing goes to Firebase; debug builds write events to the log.

**Code analysis.** CI sends each push to `main` to [SonarQube Cloud](https://sonarcloud.io), with the coverage of the rules, data and view models. The job signs in with its GitHub identity, so no token is stored; it needs secretless analysis enabled for the SonarQube Cloud organisation. Forks skip it. To run it in your own copy, change the organisation, project key and repository name in [`build.gradle.kts`](build.gradle.kts) and [`ci.yml`](.github/workflows/ci.yml).

**Signing.** Release builds read the key from the `SIGNING_*` environment variables and fall back to the debug key, so anyone can build one.

**Dependencies.** Dependency versions are locked in committed files. After changing a dependency or a version, rewrite the files with `./gradlew lockDependencies --write-locks` and commit them; CI fails on a stale one. Dependabot opens updates every Monday.

## Owner

See [OWNER.md](OWNER.md). Licensed under [Apache 2.0](LICENSE).
