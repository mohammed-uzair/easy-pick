# Development

## Install and run

You need JDK 25, the Android SDK with `ANDROID_HOME` pointing to it (licences accepted), and one device or emulator with Android 8.0 or newer connected. Then:

```bash
git clone https://github.com/mohammed-uzair/easy-pick.git && cd easy-pick && ./gradlew :app:installDebug
```

Open **Easy Pick** on the device. It shows depot 101 from the Easy Pick server, so the first start needs a network. The catalogue is invented, with all its routes and products. No account or key is needed: the server gives each installation an anonymous token.

Release builds use the production server; all other builds, including this one, use staging. Claims, submitted picks and problem reports are sent there, so don't enter anything private.

## Commands

Work in a current Android Studio and use the Gradle wrapper.

```bash
./gradlew :app:assembleDebug              # build
./gradlew :feature:routes:qualityQuick    # check one module
./gradlew qualityFull                     # the quality gates that CI runs
./gradlew spotlessApply                   # fix formatting
./gradlew lockDependencies --write-locks  # rewrite the lock files
```

What the gates check is listed in the [architecture notes](architecture.md#quality-gates).

## Build types

`debug` and `release`. Debug builds add the suffix `.debug` to `com.mohammeduzair.easypick`.

## Tests

| What | How |
|---|---|
| Domain rules, repositories, sync | JUnit unit tests, with fakes from `:core:testing`; repositories and sync over the mock API |
| HTTP and error handling | MockWebServer; network tests and device journeys share the `:core:mockapi` server |
| View models and state | JUnit and Turbine |
| Screens | Compose UI tests on the JVM with Robolectric |
| Appearance | Roborazzi screenshot checks, including dark theme, Arabic and large text |
| Module boundaries | A Gradle task checks every module against an allow-list |
| Whole journeys | Device tests on an API 37 emulator for every pull request and every push to `main`, and weekly in Test Lab |
| Performance | Macrobenchmarks and a baseline profile in `:baselineprofile`, with [results](performance.md) |

## Optional services

The app builds and runs without any of these.

**Firebase.** Put your own `google-services.json` into `app/` to send analytics. The file must register both `com.mohammeduzair.easypick` and `com.mohammeduzair.easypick.debug`, or the debug build fails. Without the file nothing goes to Firebase; debug builds write events to the log.

**Mixpanel.** Set `MIXPANEL_TOKEN` as a Gradle property or an environment variable to send events there. Without it nothing goes to Mixpanel.

**Code analysis.** CI sends each push to `main` to [SonarQube Cloud](https://sonarcloud.io), with the coverage of the rules, data, network, storage and view models. The job signs in with its GitHub identity, so no token is stored; it needs secretless analysis enabled for the SonarQube Cloud organisation. Forks skip it. To run it in your own copy, change the organisation, project key and repository name in [`build.gradle.kts`](../build.gradle.kts) and [`ci.yml`](../.github/workflows/ci.yml).

**Test Lab.** On Sundays the device tests run on three virtual and one physical device in Firebase Test Lab, without the leak check, which runs on the emulator only. They run only where the GitHub variable `TEST_LAB_PROJECT_ID` is set, and sign in with `TEST_LAB_WIF_PROVIDER` and `TEST_LAB_SERVICE_ACCOUNT`.

## Signing

Release builds read the key from the `SIGNING_*` environment variables and fall back to the debug key, so anyone can build one.

## Dependencies

Dependency versions are locked in committed files. After changing a dependency or a version, rewrite the files with `./gradlew lockDependencies --write-locks` and commit them; CI fails on a stale one. Dependabot opens updates every Monday.
