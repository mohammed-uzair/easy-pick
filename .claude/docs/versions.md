# Versions and their traps

The versions themselves are only in `gradle/libs.versions.toml`. These libraries are newer than what a model remembers: take signatures from the merged code, then from the library's own documentation, never from memory.

Rule: latest stable release. The one exception is detekt 2.0.0-alpha.8, because its last stable release can't read this Kotlin and AGP.

## Build
| Topic | Trap |
|---|---|
| AGP | Kotlin is built in: no `org.jetbrains.kotlin.android` plugin, no kapt. `CommonExtension` has no type parameters. `targetSdk` must be set, it no longer follows `compileSdk` |
| AGP and Android Studio | The installed Studio opens projects up to the AGP version it was released with. Update Studio before a new AGP minor version |
| R8 | Strict full mode: a keep rule for a class doesn't keep its constructor, name `<init>()` |
| Gradle | A test task that finds no tests fails |
| Kotlin and Hilt | Hilt reads older Kotlin metadata, so `kotlin-metadata-jvm` stands next to every `hilt-compiler` in a `ksp(...)`. Drop it when Hilt supports this Kotlin by itself |
| Move together | Kotlin, KSP, the Compose compiler plugin, Hilt, AGP and detekt |
| ktlint | Stays at the last version Spotless can resolve; Compose rules run through detekt |
| Pinned transitive libraries | The reason and the end condition are comments in the version catalog |
| Lock files | Each module, `build-logic`, settings and buildscript have one. A stale file fails `config/check-locks.sh` |

## Libraries
| Library | Trap |
|---|---|
| Room 3 | Package `androidx.room3`, converters are `@ColumnTypeConverter`, a driver is mandatory, DAO functions are `suspend` or return `Flow`. Unit tests use `AndroidSQLiteDriver`: the bundled driver has no library for an Intel Mac |
| Navigation 3 | `rememberSaveableStateHolderNavEntryDecorator()` is first in `entryDecorators`; passing a list replaces the defaults. `sceneStrategies` takes a list. `hiltViewModel` comes from `androidx.hilt.lifecycle.viewmodel.compose` |
| Material 3 | The `ListItem` overload with `headlineContent`, the stateless `Slider` and `LocalMotionScheme` are deprecated |
| Compose | Needs the minor part of `compileSdk`, set in the catalog |
| Robolectric | API 37 needs `@Config(sdk = [37])` |
| Languages | `AppCompatDelegate.setApplicationLocales` needs an `AppCompatActivity` and an AppCompat theme |

## Target API 37
Layouts must adapt to large screens (no opt-out), edge-to-edge is always on, predictive back is always on, and access to the local network needs a permission.
