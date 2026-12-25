# Contributing

## Setup
You need a current Android Studio and JDK 25. No key or account is needed to build. The [development guide](docs/development.md) covers installing, building, the optional services and signing.

## Before you open a pull request

```bash
./gradlew spotlessApply   # fix formatting
./gradlew qualityFull     # format, static analysis and tests, as in CI
./config/check-time.sh    # no code reads the system time, as in CI
```

While working, `./gradlew :feature:routes:qualityQuick` checks one module.

If a screen looks different on purpose, record its screenshots again with `./gradlew :feature:routes:recordRoborazziDebug` and commit the images.

If you changed a dependency or a version, run `./gradlew lockDependencies --write-locks` and commit the lock files.

## Code
- Kotlin and Jetpack Compose only.
- Versions belong in `gradle/libs.versions.toml`.
- Inject `Clock` and `TimeZone`, and use `TestClock` in tests: `config/check-time.sh` fails on code that reads the system time.
- Keep declarations `internal` unless another module needs them, and respect the [module rules](docs/architecture.md).
- User-visible text goes into `strings.xml`, in English and Arabic.
- Colours, type, shape and spacing come from the theme.
- Comments only for a reason the code can't show.

## Commits
Imperative, at most 72 characters, describing the change to the app: `Add offline route list`.
