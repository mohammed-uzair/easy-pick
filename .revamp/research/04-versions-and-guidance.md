# Versions and official guidance (as of 2026-12-23)

Scope: Compose + Hilt + Navigation 3 + Room + DataStore + Retrofit + CameraX/ML Kit Android app.

**How to read the claims**
- **Built**: section 1 and every code block marked with a file name were compiled in a throwaway project on this Intel Mac. See "What was verified".
- **Documented**: taken from the linked primary source, not compiled.
- **UNVERIFIED**: no primary source confirmed it.

## 0. Decisions in one table

| Topic | Decision |
|---|---|
| Build | Gradle 9.9.4, AGP 9.5.3, Kotlin 2.5.0, KSP 2.3.16 |
| SDK | compileSdk 37.1, targetSdk 37, minSdk 26 |
| JDK | JBR 25 runs Gradle, toolchain 21 compiles and runs tests, bytecode 17 |
| UI | Compose BOM 2026.12.00, Material 3 1.5.0 (expressive theme), adaptive 1.3.0 |
| Navigation | Navigation 3 1.2.2. No Navigation 2 |
| DI | Hilt 2.61 through KSP, **with the `kotlin-metadata-jvm` pin** |
| Data | Room 3.0.3 + bundled SQLite 2.7.1, DataStore 1.3.0, Retrofit 3.0.0, OkHttp 5.5.1, kotlinx-serialization 1.13.0 |
| Scanner | CameraX 1.7.0 with `camera-compose` + ML Kit 17.3.0 |
| Tests | JUnit 4, MockK/fakes, Turbine, Truth, Robolectric 4.18.1, Roborazzi 1.82.0 |
| Quality | detekt 2.0.0-alpha.8 + Compose rules 0.7.0, Spotless 8.12.0 + ktlint 1.8.0, Slack Compose lint checks, Kover |

**Known deviations from "stable only"**
1. detekt is an alpha. Stable 1.23.8 dates from February 2025 and predates Kotlin 2.5 and AGP 9. Alpha.8 is built against exactly this toolchain.
2. Kotlin 2.5.0 lists Gradle up to 9.8.1 and AGP up to 9.4.1 as "fully supported". 9.9.4 and 9.5.3 are newer. The build works and Kotlin printed no compatibility warning. For a strictly in-matrix setup use AGP 9.4.1 + Gradle 9.8.1 (that pair was **not** built).

### What was verified
A nine-module throwaway project (8 modules + `build-logic`) used exactly the catalog in section 1. One clean run on Gradle 9.9.4, without build cache, passed all of these:

| Check | Result |
|---|---|
| `:app:assembleDebug`, `:app:assembleRelease` (R8 + resource shrinking), `:app:assembleDebugAndroidTest`, `:benchmark:assemble` | Pass |
| `testDebugUnitTest`: MockWebServer test, ViewModel test with Turbine, Robolectric + Roborazzi screenshot on Intel macOS | 3 of 3 pass |
| `detekt`, `spotlessCheck`, `:app:lintDebug`, `koverXmlReport` | Pass |
| Configuration cache | Stored without problems |
| All 83 catalog libraries | Resolved |
| Same build **without** the `kotlin-metadata-jvm` pin | **Fails** (see section 5, Hilt) |

**Not verified**
- Nothing was run on an emulator or device. Runtime behaviour of navigation, deep links, camera and splash screen is compiled, not observed.
- Baseline profile generation was not run (needs a device). The module builds.
- Play in-app update, Firebase, Ktor and Lottie are listed for reference only and are not in the catalog.

## 1. `gradle/libs.versions.toml` (ready to paste)

```toml
[versions]
# SDK levels (read by build-logic)
compileSdk = "37"
compileSdkMinor = "1"
targetSdk = "37"
minSdk = "26"
jvmToolchain = "21"
jvmTarget = "17"

# Build toolchain
agp = "9.5.3"
kotlin = "2.5.0"
ksp = "2.3.16"

# AndroidX core
androidxActivity = "1.13.1"
androidxAppcompat = "1.8.0"
androidxCore = "1.20.0"
androidxCoreSplashscreen = "1.2.0"
androidxLifecycle = "2.11.1"
androidxProfileinstaller = "1.4.1"
androidxWork = "2.12.0"

# Compose
androidxComposeBom = "2026.12.00"

# Navigation 3
androidxNavigation3 = "1.2.2"

# Dependency injection
hilt = "2.61"
androidxHilt = "1.4.0"

# Persistence
androidxDatastore = "1.3.0"
androidxRoom3 = "3.0.3"
androidxSqlite = "2.7.1"

# Network / serialization
okhttp = "5.5.1"
retrofit = "3.0.0"
kotlinxSerialization = "1.13.0"

# Kotlinx
kotlinxCollectionsImmutable = "0.5.2"
kotlinxCoroutines = "1.11.0"
kotlinxDatetime = "0.9.1"

# Images / camera / scanning
coil = "3.7.0"
androidxCamera = "1.7.0"
mlkitBarcode = "17.3.0"
playCodeScanner = "16.1.0"

# Diagnostics
leakcanary = "2.14"
timber = "5.0.1"

# Test
androidxBenchmark = "1.5.0"
androidxTestCore = "1.7.0"
androidxTestEspresso = "3.7.0"
androidxTestExt = "1.3.0"
androidxTestUiautomator = "2.4.1"
junit4 = "4.13.2"
mockk = "1.14.13"
robolectric = "4.18.1"
roborazzi = "1.82.0"
truth = "1.4.5"
turbine = "1.2.1"

# Static analysis
composeLints = "1.6.1"
composeRules = "0.7.0"
detekt = "2.0.0-alpha.8"
kover = "0.9.11"
# Spotless 8.12.0 only resolves com.pinterest.ktlint, whose last release is 1.8.0
ktlint = "1.8.0"
spotless = "8.12.0"

[libraries]
androidx-activity-compose = { module = "androidx.activity:activity-compose", version.ref = "androidxActivity" }
androidx-appcompat = { module = "androidx.appcompat:appcompat", version.ref = "androidxAppcompat" }
androidx-core-ktx = { module = "androidx.core:core-ktx", version.ref = "androidxCore" }
androidx-core-splashscreen = { module = "androidx.core:core-splashscreen", version.ref = "androidxCoreSplashscreen" }
androidx-profileinstaller = { module = "androidx.profileinstaller:profileinstaller", version.ref = "androidxProfileinstaller" }

androidx-lifecycle-runtime-compose = { module = "androidx.lifecycle:lifecycle-runtime-compose", version.ref = "androidxLifecycle" }
androidx-lifecycle-viewmodel-compose = { module = "androidx.lifecycle:lifecycle-viewmodel-compose", version.ref = "androidxLifecycle" }
androidx-lifecycle-viewmodel-navigation3 = { module = "androidx.lifecycle:lifecycle-viewmodel-navigation3", version.ref = "androidxLifecycle" }

androidx-compose-bom = { module = "androidx.compose:compose-bom", version.ref = "androidxComposeBom" }
androidx-compose-animation = { module = "androidx.compose.animation:animation" }
androidx-compose-foundation = { module = "androidx.compose.foundation:foundation" }
androidx-compose-material3 = { module = "androidx.compose.material3:material3" }
androidx-compose-material3-adaptive = { module = "androidx.compose.material3.adaptive:adaptive" }
androidx-compose-material3-adaptive-navigation3 = { module = "androidx.compose.material3.adaptive:adaptive-navigation3" }
androidx-compose-material3-navigation-suite = { module = "androidx.compose.material3:material3-adaptive-navigation-suite" }
androidx-compose-ui = { module = "androidx.compose.ui:ui" }
androidx-compose-ui-text-google-fonts = { module = "androidx.compose.ui:ui-text-google-fonts" }
androidx-compose-ui-tooling = { module = "androidx.compose.ui:ui-tooling" }
androidx-compose-ui-tooling-preview = { module = "androidx.compose.ui:ui-tooling-preview" }
androidx-compose-ui-test-junit4 = { module = "androidx.compose.ui:ui-test-junit4" }
androidx-compose-ui-test-manifest = { module = "androidx.compose.ui:ui-test-manifest" }

androidx-navigation3-runtime = { module = "androidx.navigation3:navigation3-runtime", version.ref = "androidxNavigation3" }
androidx-navigation3-ui = { module = "androidx.navigation3:navigation3-ui", version.ref = "androidxNavigation3" }

hilt-android = { module = "com.google.dagger:hilt-android", version.ref = "hilt" }
hilt-android-testing = { module = "com.google.dagger:hilt-android-testing", version.ref = "hilt" }
hilt-compiler = { module = "com.google.dagger:hilt-android-compiler", version.ref = "hilt" }
# Lets Hilt/Dagger 2.61 (built against metadata 2.3.21) read Kotlin 2.5 metadata; add to every ksp(...) that has hilt-compiler
kotlin-metadata-jvm = { module = "org.jetbrains.kotlin:kotlin-metadata-jvm", version.ref = "kotlin" }
androidx-hilt-compiler = { module = "androidx.hilt:hilt-compiler", version.ref = "androidxHilt" }
androidx-hilt-lifecycle-viewmodel-compose = { module = "androidx.hilt:hilt-lifecycle-viewmodel-compose", version.ref = "androidxHilt" }
androidx-hilt-work = { module = "androidx.hilt:hilt-work", version.ref = "androidxHilt" }
androidx-work-runtime = { module = "androidx.work:work-runtime", version.ref = "androidxWork" }

androidx-datastore-preferences = { module = "androidx.datastore:datastore-preferences", version.ref = "androidxDatastore" }
androidx-room3-compiler = { module = "androidx.room3:room3-compiler", version.ref = "androidxRoom3" }
androidx-room3-runtime = { module = "androidx.room3:room3-runtime", version.ref = "androidxRoom3" }
androidx-sqlite-bundled = { module = "androidx.sqlite:sqlite-bundled", version.ref = "androidxSqlite" }

okhttp-bom = { module = "com.squareup.okhttp3:okhttp-bom", version.ref = "okhttp" }
okhttp-core = { module = "com.squareup.okhttp3:okhttp" }
okhttp-logging = { module = "com.squareup.okhttp3:logging-interceptor" }
okhttp-mockwebserver = { module = "com.squareup.okhttp3:mockwebserver3" }
retrofit-core = { module = "com.squareup.retrofit2:retrofit", version.ref = "retrofit" }
retrofit-converter-kotlinx-serialization = { module = "com.squareup.retrofit2:converter-kotlinx-serialization", version.ref = "retrofit" }

kotlinx-collections-immutable = { module = "org.jetbrains.kotlinx:kotlinx-collections-immutable", version.ref = "kotlinxCollectionsImmutable" }
kotlinx-coroutines-android = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-android", version.ref = "kotlinxCoroutines" }
kotlinx-coroutines-core = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-core", version.ref = "kotlinxCoroutines" }
kotlinx-coroutines-test = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-test", version.ref = "kotlinxCoroutines" }
kotlinx-datetime = { module = "org.jetbrains.kotlinx:kotlinx-datetime", version.ref = "kotlinxDatetime" }
kotlinx-serialization-core = { module = "org.jetbrains.kotlinx:kotlinx-serialization-core", version.ref = "kotlinxSerialization" }
kotlinx-serialization-json = { module = "org.jetbrains.kotlinx:kotlinx-serialization-json", version.ref = "kotlinxSerialization" }

coil-compose = { module = "io.coil-kt.coil3:coil-compose", version.ref = "coil" }
coil-network-okhttp = { module = "io.coil-kt.coil3:coil-network-okhttp", version.ref = "coil" }
coil-test = { module = "io.coil-kt.coil3:coil-test", version.ref = "coil" }

androidx-camera-camera2 = { module = "androidx.camera:camera-camera2", version.ref = "androidxCamera" }
androidx-camera-compose = { module = "androidx.camera:camera-compose", version.ref = "androidxCamera" }
androidx-camera-core = { module = "androidx.camera:camera-core", version.ref = "androidxCamera" }
androidx-camera-lifecycle = { module = "androidx.camera:camera-lifecycle", version.ref = "androidxCamera" }
androidx-camera-mlkit-vision = { module = "androidx.camera:camera-mlkit-vision", version.ref = "androidxCamera" }
mlkit-barcode-scanning = { module = "com.google.mlkit:barcode-scanning", version.ref = "mlkitBarcode" }
play-services-code-scanner = { module = "com.google.android.gms:play-services-code-scanner", version.ref = "playCodeScanner" }

leakcanary-android = { module = "com.squareup.leakcanary:leakcanary-android", version.ref = "leakcanary" }
timber = { module = "com.jakewharton.timber:timber", version.ref = "timber" }

androidx-benchmark-macro-junit4 = { module = "androidx.benchmark:benchmark-macro-junit4", version.ref = "androidxBenchmark" }
androidx-test-core = { module = "androidx.test:core-ktx", version.ref = "androidxTestCore" }
androidx-test-espresso-core = { module = "androidx.test.espresso:espresso-core", version.ref = "androidxTestEspresso" }
androidx-test-ext-junit = { module = "androidx.test.ext:junit-ktx", version.ref = "androidxTestExt" }
androidx-test-runner = { module = "androidx.test:runner", version.ref = "androidxTestCore" }
androidx-test-uiautomator = { module = "androidx.test.uiautomator:uiautomator", version.ref = "androidxTestUiautomator" }
junit4 = { module = "junit:junit", version.ref = "junit4" }
mockk = { module = "io.mockk:mockk", version.ref = "mockk" }
robolectric = { module = "org.robolectric:robolectric", version.ref = "robolectric" }
roborazzi-compose = { module = "io.github.takahirom.roborazzi:roborazzi-compose", version.ref = "roborazzi" }
roborazzi-core = { module = "io.github.takahirom.roborazzi:roborazzi", version.ref = "roborazzi" }
roborazzi-junit-rule = { module = "io.github.takahirom.roborazzi:roborazzi-junit-rule", version.ref = "roborazzi" }
truth = { module = "com.google.truth:truth", version.ref = "truth" }
turbine = { module = "app.cash.turbine:turbine", version.ref = "turbine" }

compose-lint-checks = { module = "com.slack.lint.compose:compose-lint-checks", version.ref = "composeLints" }
compose-rules-detekt = { module = "io.nlopez.compose.rules:detekt", version.ref = "composeRules" }

# build-logic classpath
gradleplugin-android = { module = "com.android.tools.build:gradle", version.ref = "agp" }
gradleplugin-compose = { module = "org.jetbrains.kotlin:compose-compiler-gradle-plugin", version.ref = "kotlin" }
gradleplugin-detekt = { module = "dev.detekt:detekt-gradle-plugin", version.ref = "detekt" }
gradleplugin-kotlin = { module = "org.jetbrains.kotlin:kotlin-gradle-plugin", version.ref = "kotlin" }
gradleplugin-ksp = { module = "com.google.devtools.ksp:symbol-processing-gradle-plugin", version.ref = "ksp" }
gradleplugin-room3 = { module = "androidx.room3:room3-gradle-plugin", version.ref = "androidxRoom3" }
gradleplugin-spotless = { module = "com.diffplug.spotless:spotless-plugin-gradle", version.ref = "spotless" }

[bundles]
compose = [
    "androidx-compose-animation",
    "androidx-compose-foundation",
    "androidx-compose-material3",
    "androidx-compose-ui",
    "androidx-compose-ui-tooling-preview",
]
navigation3 = [
    "androidx-navigation3-runtime",
    "androidx-navigation3-ui",
    "androidx-lifecycle-viewmodel-navigation3",
    "androidx-compose-material3-adaptive-navigation3",
]
lifecycle-compose = [
    "androidx-lifecycle-runtime-compose",
    "androidx-lifecycle-viewmodel-compose",
    "androidx-hilt-lifecycle-viewmodel-compose",
]
room3 = ["androidx-room3-runtime", "androidx-sqlite-bundled"]
network = [
    "okhttp-core",
    "okhttp-logging",
    "retrofit-core",
    "retrofit-converter-kotlinx-serialization",
    "kotlinx-serialization-json",
]
camera = [
    "androidx-camera-camera2",
    "androidx-camera-compose",
    "androidx-camera-core",
    "androidx-camera-lifecycle",
    "androidx-camera-mlkit-vision",
    "mlkit-barcode-scanning",
]
coil = ["coil-compose", "coil-network-okhttp"]
unit-test = ["junit4", "kotlinx-coroutines-test", "mockk", "truth", "turbine"]
robolectric-test = [
    "androidx-compose-ui-test-junit4",
    "androidx-test-core",
    "androidx-test-ext-junit",
    "robolectric",
    "roborazzi-core",
    "roborazzi-compose",
    "roborazzi-junit-rule",
]
android-test = [
    "androidx-compose-ui-test-junit4",
    "androidx-test-espresso-core",
    "androidx-test-ext-junit",
    "androidx-test-runner",
    "hilt-android-testing",
]

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
android-library = { id = "com.android.library", version.ref = "agp" }
android-test = { id = "com.android.test", version.ref = "agp" }
androidx-baselineprofile = { id = "androidx.baselineprofile", version.ref = "androidxBenchmark" }
androidx-room3 = { id = "androidx.room3", version.ref = "androidxRoom3" }
detekt = { id = "dev.detekt", version.ref = "detekt" }
hilt = { id = "com.google.dagger.hilt.android", version.ref = "hilt" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
kotlin-jvm = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }
kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
kover = { id = "org.jetbrains.kotlinx.kover", version.ref = "kover" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
roborazzi = { id = "io.github.takahirom.roborazzi", version.ref = "roborazzi" }
spotless = { id = "com.diffplug.spotless", version.ref = "spotless" }
```

Root `settings.gradle.kts`: rename the project and list your own modules.
```kotlin
pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
    }
}
rootProject.name = "sample"
include(":app", ":core:designsystem", ":core:navigation", ":core:network", ":core:database", ":feature:catalog:api", ":feature:catalog:impl", ":benchmark")
```

Root `build.gradle.kts`: every plugin that `build-logic` applies must be listed here with `apply false`.
```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.androidx.baselineprofile) apply false
    alias(libs.plugins.androidx.room3) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.spotless) apply false
    alias(libs.plugins.kover)
}
dependencies {
    kover(project(":app"))
    kover(project(":feature:catalog:impl"))
}
```

Wrapper:
```bash
./gradlew wrapper --gradle-version 9.9.4 --gradle-distribution-sha256-sum b2e9488498a2495d12f499d55c9a16fc48b1961ef051d384e13276e333de9f9b
```

## 2. Evidence table

Date = Maven POM `Last-Modified` or the release-notes date. "(md)" = only the date in `maven-metadata.xml` was available. All URLs were fetched on 2026-12-23.
Shorthand: **GM** = `https://dl.google.com/dl/android/maven2`, **MC** = `https://repo1.maven.org/maven2`, **GP** = `https://plugins.gradle.org/m2`. For a GM/MC/GP row the source is `<base>/<group with slashes>/<artifact>/maven-metadata.xml` (or `maven-metadata.xml` + POM of that version).

### 2.1 Build toolchain

| Item | Coordinates / id | Stable | Date | Preview | Constraint | Source |
|---|---|---|---|---|---|---|
| Gradle | wrapper | **9.9.4** | 2026-12-10 | - | Runs on JVM 17-27. Embeds Kotlin 2.4.21. "Not tested on macOS AMD64 with Java 27 or newer" | https://services.gradle.org/versions/current , https://docs.gradle.org/current/userguide/compatibility.html |
| Android Gradle Plugin | `com.android.application` / `com.android.library` / `com.android.test`; `com.android.tools.build:gradle` | **9.5.3** | 2026-11-25 | 9.6.0-rc01, 9.7.0-alpha01 | Gradle >= 9.6.0, JDK >= 17, max API 37, build-tools 36.0.0 by default | https://developer.android.com/build/releases/agp-9-5-0-release-notes , GM |
| Kotlin | `org.jetbrains.kotlin:kotlin-gradle-plugin` | **2.5.0** | 2026-12-02 | 2.5.20-Beta1 (2026-12-22) | Fully supported with Gradle 8.14-9.8.1 and AGP 8.8.2-9.4.1; newer versions work with possible deprecation warnings | https://kotlinlang.org/docs/releases.html , https://kotlinlang.org/docs/gradle-configure-project.html |
| Compose compiler plugin | `org.jetbrains.kotlin.plugin.compose` | **= Kotlin version** | 2026-12-02 | - | Must equal the Kotlin version | GP |
| KSP | `com.google.devtools.ksp` | **2.3.16** | 2026-12-16 | - | No longer tied to the Kotlin version. Gradle >= 8.13, KGP >= 2.2.10 | https://github.com/google/ksp/releases , MC |
| foojay toolchain resolver | `org.gradle.toolchains.foojay-resolver-convention` | **1.0.0** | 2025-05-19 (md) | - | settings plugin | GP |

### 2.2 Compose, Material, navigation, AndroidX core

| Item | Coordinates | Stable | Date | Preview | Constraint | Source |
|---|---|---|---|---|---|---|
| Compose BOM | `androidx.compose:compose-bom` | **2026.12.00** | 2026-12-02 | `compose-bom-alpha` 2026.12.01 | Maps ui/foundation/runtime/animation to 1.13.1 | GM (BOM POM) |
| Compose UI | `androidx.compose.ui:ui` | **1.13.1** via BOM | 2026-12-02 | - | **minCompileSdk 37.1**, minSdk 24 | AAR metadata in GM |
| Material 3 | `androidx.compose.material3:material3` | **1.5.0** via BOM | 2026-11-18 | 1.6.0-alpha03 | minCompileSdk 37, minAGP 9.1.0, minSdk 24 | https://developer.android.com/jetpack/androidx/releases/compose-material3 |
| Material icons | `androidx.compose.material:material-icons-*` | 1.7.8 (frozen) | - | - | No longer updated. Use Material Symbols vector drawables | GM (BOM POM) |
| Material 3 adaptive | `androidx.compose.material3.adaptive:adaptive`, `:adaptive-navigation3` | **1.3.0** via BOM | 2026-08-12 | 1.4.0-alpha03 | First stable release of `adaptive-navigation3` | https://developer.android.com/jetpack/androidx/releases/compose-material3-adaptive |
| Navigation 3 | `androidx.navigation3:navigation3-runtime`, `:navigation3-ui` | **1.2.2** | 2026-11-18 | 1.3.0-alpha07 | minSdk 24 | https://developer.android.com/jetpack/androidx/releases/navigation3 |
| ViewModel for Nav3 | `androidx.lifecycle:lifecycle-viewmodel-navigation3` | **2.11.1** | 2026-11-19 | 2.12.0-rc01 | Same version as all other lifecycle artifacts | GM |
| Lifecycle | `androidx.lifecycle:lifecycle-runtime-compose`, `-viewmodel-compose` | **2.11.1** | 2026-11-19 | 2.12.0-rc01 | minCompileSdk 37; release notes ask for AGP 9.2.0+ | https://developer.android.com/jetpack/androidx/releases/lifecycle |
| Activity Compose | `androidx.activity:activity-compose` | **1.13.1** | 2026-12-18 | - | - | GM |
| Core KTX | `androidx.core:core-ktx` | **1.20.0** | 2026-12-16 | - | minCompileSdk 37, minSdk 24 | GM |
| SplashScreen | `androidx.core:core-splashscreen` | **1.2.0** | 2025-11-05 | - | - | GM |
| AppCompat | `androidx.appcompat:appcompat` | **1.8.0** | 2026-08-12 | - | Needed only for the per-app language backport | GM |
| Navigation 2 (comparison) | `androidx.navigation:navigation-compose` | 2.10.2 | - | - | Do not use in new code | GM |

### 2.3 DI, data, network

| Item | Coordinates | Stable | Date | Preview | Constraint | Source |
|---|---|---|---|---|---|---|
| Hilt / Dagger | `com.google.dagger:hilt-android`, plugin `com.google.dagger.hilt.android` | **2.61** | 2026-12-02 | - | Gradle plugin needs AGP 9 since 2.59. Ships kotlin-metadata-jvm 2.3.21 | https://github.com/google/dagger/releases , MC |
| androidx.hilt | `hilt-lifecycle-viewmodel-compose`, `hilt-work`, `hilt-compiler` | **1.4.0** | 2026-07-01 | - | KGP >= 2.2.0 | https://developer.android.com/jetpack/androidx/releases/hilt |
| Room 3 | `androidx.room3:room3-runtime`, `:room3-compiler`, plugin `androidx.room3` | **3.0.3** | 2026-09-09 | 3.1.0-rc01 (2026-12-18) | KSP only; needs a `SQLiteDriver` | https://developer.android.com/jetpack/androidx/releases/room3 |
| Room 2 | `androidx.room:room-runtime` | 2.8.5 | 2026-09-09 | - | - | https://developer.android.com/jetpack/androidx/releases/room |
| SQLite bundled driver | `androidx.sqlite:sqlite-bundled` | **2.7.1** | 2026-09-09 | - | - | GM |
| DataStore | `androidx.datastore:datastore-preferences` | **1.3.0** | 2026-10-21 | - | minSdk 24 | https://developer.android.com/jetpack/androidx/releases/datastore |
| WorkManager | `androidx.work:work-runtime` | **2.12.0** | 2026-09-23 | - | minSdk 24 | GM |
| Retrofit | `com.squareup.retrofit2:retrofit` | **3.0.0** | 2025-05-15 | - | - | MC |
| Retrofit serialization converter | `com.squareup.retrofit2:converter-kotlinx-serialization` | **3.0.0** | 2025-05-15 | - | First-party. Replaces the archived `com.jakewharton.retrofit` converter | MC |
| OkHttp | `com.squareup.okhttp3:okhttp-bom` | **5.5.1** | 2026-10-22 | - | minCompileSdk 37 on Android | MC |
| kotlinx-serialization | `org.jetbrains.kotlinx:kotlinx-serialization-json` | **1.13.0** | 2026-11-11 | - | Built with Kotlin 2.4.10 | MC |
| Moshi (comparison) | `com.squareup.moshi:moshi` | 1.15.2 | 2024-12-05 (md) | - | Not recommended: Nav3 already requires kotlinx-serialization | MC |
| Ktor (sample backend) | `io.ktor:ktor-server-core`, plugin `io.ktor.plugin` | 3.6.3 | 2026-12-17 | - | Optional | MC |

### 2.4 Kotlinx, images, camera, scanning

| Item | Coordinates | Stable | Date | Preview | Constraint | Source |
|---|---|---|---|---|---|---|
| Coroutines | `org.jetbrains.kotlinx:kotlinx-coroutines-*` | **1.11.0** | 2026-05-07 | 1.12.0-rc01 | - | MC |
| kotlinx-datetime | `org.jetbrains.kotlinx:kotlinx-datetime` | **0.9.1** | 2026-12-22 | - | - | MC |
| Immutable collections | `org.jetbrains.kotlinx:kotlinx-collections-immutable` | **0.5.2** | 2026-08-28 | - | - | MC |
| Coil 3 | `io.coil-kt.coil3:coil-compose`, `:coil-network-okhttp` | **3.7.0** | 2026-12-08 | - | **minCompileSdk 37.1**; pulls kotlin-stdlib 2.5.0 | MC |
| Lottie Compose | `com.airbnb.android:lottie-compose` | 6.7.1 | 2025-10-31 | - | Only if animations are kept | MC |
| CameraX | `androidx.camera:camera-*` incl. `camera-compose`, `camera-mlkit-vision` | **1.7.0** | 2026-11-18 | 1.8.0-alpha01 | minSdk 24 | https://developer.android.com/jetpack/androidx/releases/camera |
| ML Kit barcode (bundled) | `com.google.mlkit:barcode-scanning` | **17.3.0** | 2024-08-07 | - | minSdk 23 | https://developers.google.com/ml-kit/vision/barcode-scanning/android |
| Google code scanner | `com.google.android.gms:play-services-code-scanner` | **16.1.0** | 2023-08-01 | - | minSdk 23; needs Play services | https://developers.google.com/ml-kit/vision/barcode-scanning/code-scanner |

### 2.5 Test, quality, diagnostics

| Item | Coordinates | Stable | Date | Preview | Constraint | Source |
|---|---|---|---|---|---|---|
| JUnit 4 | `junit:junit` | **4.13.2** | - | - | Required by Compose test rule, Hilt rule, Robolectric runner, Roborazzi | MC |
| JUnit 6 | `org.junit:junit-bom` | 6.1.3 | 2026-11-27 (md) | - | Needs Java 17; device tests only on API 35+ | MC |
| JUnit platform plugin for Android | `de.mannodermaus.android-junit` | 2.0.2 | 2026-10-15 | - | Only if JUnit 5/6 is chosen | https://github.com/mannodermaus/android-junit-framework |
| MockK | `io.mockk:mockk` | **1.14.13** | 2026-12-01 | - | - | MC |
| Turbine | `app.cash.turbine:turbine` | **1.2.1** | 2025-06-11 | - | - | MC |
| Truth | `com.google.truth:truth` | **1.4.5** | 2025-09-10 (md) | - | - | MC |
| Robolectric | `org.robolectric:robolectric` | **4.18.1** | 2026-11-18 | 4.19-beta-1 | SDK 36 and 37 need a **Java 21** test JVM | https://github.com/robolectric/robolectric/releases , `DefaultSdkProvider.java` at tag 4.18.1 |
| Roborazzi | `io.github.takahirom.roborazzi:*` | **1.82.0** | 2026-12-13 | - | Uses Robolectric 4.18.1 in its own build | MC, GP |
| Paparazzi | `app.cash.paparazzi` | 1.3.5 | - | 2.0.0-alpha06 (2026-12-18) | The stable line predates AGP 9; alpha06 is built with AGP 9.4.1 and Kotlin 2.4.21 | https://github.com/cashapp/paparazzi/releases |
| Compose Preview Screenshot | `com.android.compose.screenshot` | none | - | 0.0.1-alpha16 (2026-07-27) | Standalone plugin "is no longer maintained"; replaced by AGP test suites, still experimental | https://developer.android.com/studio/preview/compose-screenshot-testing-with-testsuites |
| detekt | `dev.detekt` (2.x), `io.gitlab.arturbosch.detekt` (1.x) | 1.23.8 (2025-02-21) | - | **2.0.0-alpha.8** (2026-12-11) | alpha.8 is built against Kotlin 2.5.0, AGP 9.5.3, Gradle 9.9.4 | https://github.com/detekt/detekt/releases |
| ktlint | `io.github.ktlint.core:ktlint-cli` (2.x), `com.pinterest.ktlint:ktlint-cli` (1.x) | 2.0.0 (2026-12-07); last 1.x is **1.8.0** | - | - | See Spotless | https://github.com/ktlint/ktlint/releases |
| Spotless | `com.diffplug.spotless` | **8.12.0** | 2026-11-21 | - | **Cannot use ktlint 2.0.0**: `KtLintStep.java` hard-codes `com.pinterest.ktlint:ktlint-cli:`, also on `main` today | https://raw.githubusercontent.com/diffplug/spotless/main/lib/src/main/java/com/diffplug/spotless/kotlin/KtLintStep.java |
| Compose rules | `io.nlopez.compose.rules:detekt`, `:ktlint` | **0.7.0** | 2026-12-11 | - | Needs detekt 2.0.0-alpha.8 or ktlint 2.0.0 | MC (dependencies in the POM) |
| Compose lint checks | `com.slack.lint.compose:compose-lint-checks` | **1.6.1** | 2026-10-07 (md) | - | Android Lint, so independent of detekt/ktlint | https://github.com/slackhq/compose-lints/releases |
| Kover | `org.jetbrains.kotlinx.kover` | **0.9.11** | 2026-09-29 | - | - | GP |
| LeakCanary | `com.squareup.leakcanary:leakcanary-android` | **2.14** | 2024-04-18 | 3.0-alpha-9 | `debugImplementation` only | https://github.com/square/leakcanary/releases |
| Macrobenchmark, baseline profile plugin | `androidx.benchmark:benchmark-macro-junit4`, `androidx.baselineprofile` | **1.5.0** | 2026-09-09 | - | minSdk 24; profile generation without root needs API 33+ | GM |
| ProfileInstaller | `androidx.profileinstaller:profileinstaller` | **1.4.1** | - | - | - | GM |
| Timber | `com.jakewharton.timber:timber` | **5.0.1** | 2021-08-13 | - | Finished rather than active. Kermit 2.2.1 is the maintained alternative | MC |
| AndroidX Test | `androidx.test:core/runner/rules` 1.7.0, `ext:junit` 1.3.0, `espresso-core` 3.7.0, `uiautomator` 2.4.1 | as listed | - | - | - | GM |
| Play in-app update | `com.google.android.play:app-update-ktx` | 2.1.0 | 2023-05-22 | - | Optional; works only for Play-installed builds | GM |
| Firebase BOM | `com.google.firebase:firebase-bom` | 35.3.0 | 2026-12-09 (md) | - | Optional; google-services 4.6.0, crashlytics plugin 3.0.8 | GM |

## 3. SDK levels

| Setting | Use | Why |
|---|---|---|
| `compileSdk` | **37.1** (`release(37) { minorApiLevel = 1 }`) | Compose UI 1.13.1 and Coil 3.7.0 publish `minCompileSdk=37`, `minCompileSdkMinor=1` in their AAR metadata, so 37.0 fails the build. Platform `android-37.1` is already installed. 37.2 (rev 2) is the newest stable platform but would need an SDK download and nothing requires it |
| `targetSdk` | **37** | Stable since Android 17. Play needs only 36 today. If a behaviour change blocks a phase, 36 is an allowed temporary fallback |
| `minSdk` | **26** | Hard floor is **24** (Compose, Material 3, Nav3, Core, DataStore, WorkManager, CameraX and Coil all publish minSdk 24). 26 reaches 99.1% of devices against 99.5% for 24, and gives native `java.time` (no desugaring) and adaptive icons on every device |

**Minor SDK versions do change the syntax.** `compileSdk = 37` still compiles but means 37.0. `minSdk` and `targetSdk` remain plain integers.

```kotlin
android {
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }
    defaultConfig {
        minSdk = 26
        targetSdk = 37 // application modules only
    }
}
```

Sources: SDK manifest `https://dl.google.com/android/repository/repository2-3.xml`; AGP 9.5 `CompileSdkSpec` DSL reference; AAR metadata of the listed libraries.

**Google Play target API**
- Now: since 2026-08-31 new apps and updates must target API 36 (extension possible until 2026-11-01). Existing apps must target 35 or higher to stay visible to new users on newer devices. Sources: https://developer.android.com/google/play/requirements/target-sdk , https://support.google.com/googleplay/android-developer/answer/11926878
- 2027: **UNVERIFIED**. No 2027 requirement was on either page on 2026-12-23. API 37 by about 2027-08-31 is only an inference from the yearly pattern. Targeting 37 now covers it.

**Distribution** (cumulative share of devices at or above the level; https://dl.google.com/android/studio/metadata/distributions.json , last modified 2026-10-29)

| API | 24 | 26 | 28 | 29 | 30 | 31 | 33 | 34 | 35 | 36 | 37 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| Share | 99.5% | 99.1% | 97.1% | 94.0% | 88.3% | 77.8% | 68.2% | 56.4% | 41.1% | 26.4% | about 1.0% |

**Behaviour changes that matter for this kind of app**

Targeting 36 (https://developer.android.com/about/versions/16/behavior-changes-16):
- Edge-to-edge cannot be opted out of (`windowOptOutEdgeToEdgeEnforcement` is disabled on Android 16).
- Predictive back is on by default. `onBackPressed()` is no longer called.
- On displays with sw >= 600dp, `screenOrientation`, `resizeableActivity` and aspect-ratio limits are ignored. A portrait-only lock does not work on tablets.

Targeting 37 (https://developer.android.com/about/versions/17/behavior-changes-17):
- The temporary opt-out for the large-screen rule is gone, so layouts must be adaptive.
- `ACCESS_LOCAL_NETWORK` is a runtime permission for LAN traffic. This affects a sample backend reached by LAN IP address.
- Certificate transparency is on by default. Relevant for private certificate authorities.
- Changing a `static final` field by reflection throws, and `MessageQueue` internals changed. Old test or hooking libraries can break.
- SMS containing a one-time code is withheld from most apps for three hours. Use SMS Retriever or SMS User Consent.

## 4. Toolchain fit (Intel x86_64 Mac, macOS 26, Android Studio 2026.2)

| Question | Answer |
|---|---|
| Installed Studio | 2026.2.2 (Rabbit 2). Supports AGP 7.1 to **9.5**. Do not move to AGP 9.6 before updating Studio |
| JDK that **runs Gradle** | JBR 25 bundled with Studio: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"`. Gradle 9.9 supports JVM 17-27. Use the same JDK in the terminal and in Studio, otherwise two daemons run |
| JDK that **compiles and runs unit tests** | Toolchain **21** (`jvmToolchain(21)`). Robolectric needs Java 21 for SDK 36 and 37 |
| Bytecode level | `jvmTarget` / `sourceCompatibility` / `targetCompatibility` = **17** |
| Gradle distribution | 9.9.4 is current. 9.9.2 is the one already in the wrapper cache, so choosing 9.9.4 means one download |
| SDK packages present | platforms 36.1 and 37.1, build-tools 36.0.0, 36.1.0, 37.0.0. Nothing else is needed to build |
| Emulator | 37.3.10, still published for `darwin_x64` |
| Emulator image | No image appeared to be installed. Use `system-images;android-36.1;google_apis_playstore;x86_64` for daily work (matches Play's current target level) |
| Android 17 image | `system-images;android-37.0;google_apis_playstore;x86_64`. Avoid 37.1: it ships only 16 KB page-size (`ps16k`) variants |
| Baseline-profile image | `system-images;android-36;aosp_atd;x86_64` or a `google_apis` image. API 33+ needs no root |

Set the shell once per session:

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew --version
```

**Intel macOS status of the list-A tools**

| Tool | Status on Intel macOS |
|---|---|
| Paparazzi / Compose Preview Screenshot (layoutlib) | Still works at artifact level: `layoutlib-runtime` publishes an x86-64 `mac` jar for 16.2.1, 16.2.4, 17.0.3 and 17.1.1. Not run here |
| Robolectric native graphics | Supported: `nativeruntime-dist-compat` 1.0.20 contains `native/mac/x86_64/librobolectric-nativeruntime.dylib`. **Run here**: a Compose screenshot test with native graphics passed on this machine. Upstream moved its x86_64 Mac CI to Rosetta on Apple Silicon in November 2026 |
| Android Studio | "We are phasing out support for Mac with Intel chips" (install page). Still supported in the installed version |
| Kotlin/Native | **Dropped**: Kotlin 2.5.0 no longer supports Intel macOS as a host. Irrelevant for an Android-only app; it rules out building Kotlin Multiplatform iOS targets on this machine |
| Gradle | Supported, but not tested on macOS AMD64 with Java 27 or newer. JBR 25 is fine |

## 5. Breaking changes that will bite

### AGP 9 (https://developer.android.com/build/releases/agp-9-0-0-release-notes , https://developer.android.com/build/migrate-to-built-in-kotlin)
1. **Do not apply `org.jetbrains.kotlin.android`.** Kotlin is built in and applying it is an error. The sample on the "about AGP" page still shows the old plugin; the migration guide is the correct source.
2. **Do not apply `kotlin-kapt`.** Use KSP. `com.android.legacy-kapt` exists only as a stopgap.
3. `android { kotlinOptions { } }` is gone. Use `kotlin { compilerOptions { } }`.
4. `CommonExtension` has **no type parameters**, and its block methods are gone. In convention plugins write `defaultConfig.apply { }`, `compileOptions.apply { }`, `buildFeatures.apply { }`. Old snippets with `CommonExtension<*, *, *, *, *, *>` do not compile.
5. `applicationVariants`, `libraryVariants` and `BaseExtension` casts are removed. Use `androidComponents { onVariants { } }`.
6. Library modules have no `defaultConfig.targetSdk`. Use `lint.targetSdk` and `testOptions.targetSdk`.
7. Only `proguard-android-optimize.txt` is accepted. `proguard-android.txt` is an error.
8. R8 strict full mode: `-keep class A` no longer keeps the default constructor. Write `-keep class A { <init>(); }`.
9. `resValues` is off by default. `targetSdk` defaults to `compileSdk` when missing, so always set it.
10. Two modules may not share a `namespace`.
11. Unit tests are created only for the tested build type (debug).
12. `android.newDsl=false` and `android.builtInKotlin=false` are temporary escape hatches that disappear in AGP 10. Do not add them.

### Gradle 9
- A test task that finds no tests now **fails**. `testDebugUnitTest` broke on modules without tests until `failOnNoDiscoveredTests` was set to `false` in the convention plugin (section 6).

### Kotlin 2.5.0 (https://kotlinlang.org/docs/whatsnew25.html)
- The unused return value checker is on by default and warns. With `allWarningsAsErrors` those warnings break the build.
- Language versions 2.0 and 2.1 are removed. The compiler needs JDK 17+.

### Hilt 2.59 to 2.61 (https://github.com/google/dagger/releases)
- The Hilt Gradle plugin requires AGP 9 from 2.59.
- 2.61 rejects duplicate map multibinding keys, validates `@AssistedInject` strictly, and rejects private Kotlin classes.
- **Hilt 2.61 does not work with Kotlin 2.5.0 out of the box.** `hiltJavaCompileDebug` fails with `[Hilt] Provided Metadata instance has version 2.5.0, while maximum supported version is 2.4.0`. Fix, confirmed by building both ways: add `ksp("org.jetbrains.kotlin:kotlin-metadata-jvm:2.5.0")` next to every `hilt-compiler`, and the same for `kspAndroidTest`. The catalog alias is `kotlin-metadata-jvm`.

### Room 3 (https://developer.android.com/jetpack/androidx/releases/room3)
- New group and package `androidx.room3`. Imports do not match Room 2 examples.
- KSP and Kotlin code generation only. DAO functions must be `suspend` or return `Flow`.
- There is no `SupportSQLite`. A driver is mandatory: `.setDriver(BundledSQLiteDriver())`. Queries already run on the IO dispatcher by default; don't set `Dispatchers.IO` on the builder (detekt rejects it). Unit tests use `AndroidSQLiteDriver` under Robolectric: the bundled driver has no Intel Mac library.

### Navigation 3 1.2 (https://developer.android.com/jetpack/androidx/releases/navigation3)
- `NavDisplay` takes a **list** `sceneStrategies`, not a single `sceneStrategy`.
- `rememberSaveableStateHolderNavEntryDecorator()` must be first in `entryDecorators`. Passing your own list replaces the defaults.
- `hiltViewModel()` comes from `androidx.hilt.lifecycle.viewmodel.compose` (artifact `hilt-lifecycle-viewmodel-compose`), not from `hilt-navigation-compose`.

### Material 3 1.5.0 (https://developer.android.com/jetpack/androidx/releases/compose-material3)
- `ModalBottomSheet` / `BottomSheetScaffold` no longer drop the partially expanded state automatically.
- The stateless `Slider` / `RangeSlider` overloads are deprecated and `onValueChange` moved.
- `LocalMotionScheme` is deprecated. Read `MaterialTheme.motionScheme`.
- **Stable now**: toggle buttons, `ButtonGroup`, split button, floating toolbar, expressive list items, menus, chips and text fields, wavy progress indicators, carousels, search bar slots, expressive theming.
- **Still experimental**: `LoadingIndicator`, `ContainedLoadingIndicator`, `PullToRefreshDefaults.LoadingIndicator`, `MaterialShapes` helpers, `AppBarWithSearch`. Wrap these in design-system components so the opt-in stays in one module.

### Static analysis
- ktlint 2.0.0 moved to `io.github.ktlint.core`, and Spotless 8.12.0 still resolves only `com.pinterest.ktlint`. **Keep ktlint at 1.8.0 inside Spotless.** For the same reason `io.nlopez.compose.rules:ktlint:0.7.0` cannot be used there, so the Compose rules run through detekt.
- detekt 2 uses plugin id `dev.detekt`, package `dev.detekt.gradle`, and lazy properties (`buildUponDefaultConfig.set(true)`).

## 6. Convention plugins in `build-logic`

Pattern source: https://github.com/android/nowinandroid/tree/main/build-logic , adapted to AGP 9.5.

Rules
- `build-logic` is an included build: `pluginManagement { includeBuild("build-logic") }` in the root `settings.gradle.kts`.
- It reads the same catalog: `versionCatalogs { create("libs") { from(files("../gradle/libs.versions.toml")) } }`.
- Gradle plugins are `compileOnly` there, and each one is declared `apply false` in the root `build.gradle.kts`. Without that, you get "class not found" or two copies of the same plugin.
- Plugin ids to apply: `com.android.application` or `com.android.library`, then `org.jetbrains.kotlin.plugin.compose`, `com.google.devtools.ksp`, `com.google.dagger.hilt.android`, `androidx.room3`, `org.jetbrains.kotlin.plugin.serialization`. **Never** `org.jetbrains.kotlin.android`.
- Module build files stay tiny: apply convention plugins, set `namespace`, list dependencies.

`build-logic/settings.gradle.kts`
```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    versionCatalogs {
        create("libs") { from(files("../gradle/libs.versions.toml")) }
    }
}
rootProject.name = "build-logic"
include(":convention")
```

`build-logic/convention/build.gradle.kts`
```kotlin
plugins {
    `kotlin-dsl`
}
group = "com.example.buildlogic"
kotlin { jvmToolchain(21) }
dependencies {
    compileOnly(libs.gradleplugin.android)
    compileOnly(libs.gradleplugin.compose)
    compileOnly(libs.gradleplugin.detekt)
    compileOnly(libs.gradleplugin.kotlin)
    compileOnly(libs.gradleplugin.ksp)
    compileOnly(libs.gradleplugin.room3)
    compileOnly(libs.gradleplugin.spotless)
}
tasks.validatePlugins {
    enableStricterValidation = true
    failOnWarning = true
}
gradlePlugin {
    plugins {
        fun plugin(name: String, cls: String) = register(name) {
            id = "sample.$name"
            implementationClass = cls
        }
        plugin("android.application", "AndroidApplicationConventionPlugin")
        plugin("android.library", "AndroidLibraryConventionPlugin")
        plugin("android.compose", "AndroidComposeConventionPlugin")
        plugin("android.feature", "AndroidFeatureConventionPlugin")
        plugin("android.room", "AndroidRoomConventionPlugin")
        plugin("hilt", "HiltConventionPlugin")
        plugin("quality", "QualityConventionPlugin")
    }
}
```

`Extensions.kt` (shared Android and Kotlin configuration)
```kotlin
import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.tasks.testing.AbstractTestTask
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.int(alias: String): Int =
    findVersion(alias).get().requiredVersion.toInt()

internal fun VersionCatalog.lib(alias: String) = findLibrary(alias).get()

internal fun VersionCatalog.bundle(alias: String) = findBundle(alias).get()

/** Shared by application, library and test modules. AGP 9: CommonExtension has no type parameters. */
internal fun Project.configureAndroid(extension: CommonExtension) {
    val catalog = libs
    val target = JvmTarget.fromTarget(catalog.findVersion("jvmTarget").get().requiredVersion)
    extension.apply {
        compileSdk {
            version = release(catalog.int("compileSdk")) {
                minorApiLevel = catalog.int("compileSdkMinor")
            }
        }
        // AGP 9 removed the block methods from CommonExtension: use the getter + apply.
        defaultConfig.apply {
            minSdk = catalog.int("minSdk")
            testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
        compileOptions.apply {
            sourceCompatibility = JavaVersion.toVersion(target.target)
            targetCompatibility = JavaVersion.toVersion(target.target)
        }
        testOptions.unitTests.isIncludeAndroidResources = true
        lint.apply {
            warningsAsErrors = false
            abortOnError = true
        }
    }
    // Gradle 9 fails a test task that finds no tests; modules without tests would break `testDebugUnitTest`.
    tasks.withType<AbstractTestTask>().configureEach { failOnNoDiscoveredTests.set(false) }
    // Registered by AGP's built-in Kotlin; no org.jetbrains.kotlin.android plugin.
    extensions.configure<KotlinAndroidProjectExtension> {
        jvmToolchain(catalog.int("jvmToolchain"))
        compilerOptions {
            jvmTarget.set(target)
            freeCompilerArgs.add("-opt-in=kotlinx.coroutines.ExperimentalCoroutinesApi")
        }
    }
}
```

`AndroidApplicationConventionPlugin.kt`
```kotlin
import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        apply(plugin = "com.android.application")
        apply(plugin = "sample.quality")
        extensions.configure<ApplicationExtension> {
            configureAndroid(this)
            defaultConfig.targetSdk = libs.int("targetSdk")
            androidResources.generateLocaleConfig = true
            buildTypes.named("release") {
                isMinifyEnabled = true
                isShrinkResources = true
                proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            }
        }
    }
}
```

`AndroidLibraryConventionPlugin.kt`
```kotlin
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        apply(plugin = "com.android.library")
        apply(plugin = "sample.quality")
        extensions.configure<LibraryExtension> {
            configureAndroid(this)
            // targetSdk no longer exists on library defaultConfig; set it for lint and tests.
            lint.targetSdk = libs.int("targetSdk")
            testOptions.targetSdk = libs.int("targetSdk")
        }
    }
}
```

`AndroidComposeConventionPlugin.kt`
```kotlin
import com.android.build.api.dsl.CommonExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.getByType

class AndroidComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        apply(plugin = "org.jetbrains.kotlin.plugin.compose")
        extensions.getByType<CommonExtension>().buildFeatures.compose = true
        dependencies {
            val bom = platform(libs.lib("androidx-compose-bom"))
            "implementation"(bom)
            "androidTestImplementation"(bom)
            "implementation"(libs.bundle("compose"))
            "debugImplementation"(libs.lib("androidx-compose-ui-tooling"))
            "debugImplementation"(libs.lib("androidx-compose-ui-test-manifest"))
            "lintChecks"(libs.lib("compose-lint-checks"))
        }
    }
}
```

`HiltConventionPlugin.kt`
```kotlin
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.dependencies

class HiltConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        apply(plugin = "com.google.devtools.ksp")
        apply(plugin = "com.google.dagger.hilt.android")
        dependencies {
            "implementation"(libs.lib("hilt-android"))
            "ksp"(libs.lib("hilt-compiler"))
            // Hilt 2.61 cannot read Kotlin 2.5 metadata without this. Remove once Dagger ships a newer kotlin-metadata-jvm.
            "ksp"(libs.lib("kotlin-metadata-jvm"))
        }
    }
}
```

`AndroidRoomConventionPlugin.kt`
```kotlin
import androidx.room3.gradle.RoomExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidRoomConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        apply(plugin = "com.google.devtools.ksp")
        apply(plugin = "androidx.room3")
        extensions.configure<RoomExtension> {
            schemaDirectory("$projectDir/schemas")
        }
        dependencies {
            "implementation"(libs.bundle("room3"))
            "ksp"(libs.lib("androidx-room3-compiler"))
        }
    }
}
```

`QualityConventionPlugin.kt`
```kotlin
import com.diffplug.gradle.spotless.SpotlessExtension
import dev.detekt.gradle.extensions.DetektExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class QualityConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        apply(plugin = "com.diffplug.spotless")
        apply(plugin = "dev.detekt")
        extensions.configure<SpotlessExtension> {
            kotlin {
                target("src/**/*.kt")
                ktlint(libs.findVersion("ktlint").get().requiredVersion)
            }
        }
        extensions.configure<DetektExtension> {
            buildUponDefaultConfig.set(true)
            config.setFrom(rootProject.files("config/detekt/detekt.yml"))
        }
        dependencies {
            "detektPlugins"(libs.lib("compose-rules-detekt"))
        }
    }
}
```

`gradle.properties`
```properties
org.gradle.jvmargs=-Xmx6g -XX:+UseParallelGC -XX:MaxMetaspaceSize=2g -Dfile.encoding=UTF-8
org.gradle.parallel=true
org.gradle.caching=true
org.gradle.configuration-cache=true
kotlin.code.style=official
android.nonTransitiveRClass=true
```
With 1 GB of metaspace the daemon ran out during a combined detekt + Spotless + Lint run; 2 GB was enough.

`.editorconfig` (without the last line ktlint rejects every composable name)
```ini
root = true

[*.{kt,kts}]
max_line_length = 120
ktlint_code_style = ktlint_official
ktlint_function_naming_ignore_when_annotated_with = Composable
```

`config/detekt/detekt.yml` (list your own `CompositionLocal` names, otherwise the Compose rules reject the token pattern in section 9)
```yaml
naming:
  FunctionNaming:
    ignoreAnnotated: ['Composable']

style:
  MagicNumber:
    active: false
  ReturnCount:
    excludeGuardClauses: true

# io.nlopez.compose.rules
Compose:
  CompositionLocalAllowlist:
    active: true
    allowedCompositionLocals: LocalSpacing,LocalExtendedColors
```

The `sample.*` plugin ids are placeholders. Rename them once, in `gradlePlugin { }` and in every `apply(plugin = ...)`.

## 7. App architecture

Sources: https://developer.android.com/topic/architecture , https://developer.android.com/topic/architecture/recommendations , https://developer.android.com/topic/architecture/ui-layer/events

| Topic | Official position |
|---|---|
| Layers | UI layer and data layer are strongly recommended. A domain layer is recommended in larger apps, or where several ViewModels share logic |
| Data access | Only through repositories. The UI layer never touches a DAO, DataStore or Retrofit service |
| UI state | One immutable `UiState` per screen, exposed as `StateFlow`, built with `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)` |
| Collecting | `collectAsStateWithLifecycle()`, never plain `collectAsState()` |
| ViewModel | No `AndroidViewModel`, no `Context`, no `Activity`. Screen-level only; pass state and lambdas to child composables |
| Activity | Single activity with Navigation 3 |
| Tests | Prefer fakes to mocks. Unit test ViewModels, repositories and data sources |

**One-off events.** Google's "strongly recommended" rule is "Do not send events from the ViewModel to the UI". So no `Channel` or `SharedFlow` of effects. Handle the event in the ViewModel, reduce it to state, and let the UI report when it has consumed it:

```kotlin
data class LoginUiState(
    val isLoading: Boolean = false,
    val userMessage: UserMessage? = null,
    val isLoggedIn: Boolean = false,
)

// ViewModel
fun userMessageShown() = _uiState.update { it.copy(userMessage = null) }

// UI
uiState.userMessage?.let { message ->
    val text = stringResource(message.textRes)
    LaunchedEffect(message) {
        snackbarHostState.showSnackbar(text)
        viewModel.userMessageShown()
    }
}
```
This last snippet follows the official pattern but was not part of the compiled sample.

ViewModel with assisted navigation key, state and Room flow:
```kotlin
package com.example.sample.feature.catalog.impl

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sample.core.database.ProductDao
import com.example.sample.feature.catalog.api.ProductDetailKey
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface ProductDetailUiState {
    data object Loading : ProductDetailUiState

    data class Content(
        val name: String,
    ) : ProductDetailUiState
}

@HiltViewModel(assistedFactory = ProductDetailViewModel.Factory::class)
class ProductDetailViewModel
    @AssistedInject
    constructor(
        @Assisted private val key: ProductDetailKey,
        productDao: ProductDao,
    ) : ViewModel() {
        val uiState: StateFlow<ProductDetailUiState> =
            productDao
                .observeAll()
                .map { items -> ProductDetailUiState.Content(items.firstOrNull { it.id == key.id }?.name.orEmpty()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProductDetailUiState.Loading)

        @AssistedFactory
        interface Factory {
            fun create(key: ProductDetailKey): ProductDetailViewModel
        }
    }
```

In a real feature the ViewModel depends on a repository. The sample uses the DAO directly only to stay small.

## 8. Navigation 3

Base URL: https://developer.android.com/guide/navigation/navigation-3/ (basics, save-state, modularize, naventrydecorators, deep-links, return-results, animate-destinations, custom-layouts, metadata, migration-guide). Recipes: https://github.com/android/nav3-recipes

### 8.1 Concepts
| Piece | Role |
|---|---|
| `NavKey` | A `@Serializable` data class or data object. The key **is** the arguments. No route strings |
| `rememberNavBackStack(start)` | A list you own, saved across configuration change and process death |
| `NavDisplay` | Renders the top of the stack |
| `entryProvider { entry<Key> { } }` | Maps a key to its content |
| `NavEntryDecorator` | Adds saveable state, ViewModel scoping and the result bus to each entry |
| `SceneStrategy` | Decides whether entries show as one pane, list-detail, dialog or bottom sheet |

Navigating is `backStack.add(key)`. Going back is `backStack.removeLastOrNull()`. ViewModels never hold the back stack: they expose state, the UI calls a lambda, and the entry calls the navigator.

### 8.2 Minimal single-stack setup
```kotlin
@Serializable data object Home : NavKey
@Serializable data class Detail(val id: String) : NavKey

@Composable
fun AppNavigation() {
    val backStack = rememberNavBackStack(Home)
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(), // must be first
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<Home> { HomeScreen(onOpen = { backStack.add(Detail(it)) }) }
            entry<Detail> { key -> DetailScreen(key.id) }
        },
    )
}
```

### 8.3 Modules
- `feature:x:api` holds only the keys. `feature:x:impl` holds screens, ViewModels and the entry builder.
- A feature that opens another feature depends on that feature's `api`, never its `impl`.
- Each `impl` contributes its entries with a Hilt multibinding into `ActivityRetainedComponent`, and `:app` injects the `Set`.

Keys (`api`):
```kotlin
package com.example.sample.feature.catalog.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object CatalogKey : NavKey

@Serializable
data class ProductDetailKey(
    val id: String,
) : NavKey

@Serializable
data object SortSheetKey : NavKey

@Serializable
data object ScannerKey : NavKey
```

Shared type for contributions (`core:navigation`):
```kotlin
package com.example.sample.core.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey

/** Contributed by every feature:impl module with @IntoSet. */
typealias EntryBuilder = EntryProviderScope<NavKey>.(Navigator) -> Unit
```

Entries, assisted ViewModel, result, sheet and deep link in one feature (`impl`):
```kotlin
package com.example.sample.feature.catalog.impl

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.UriDeepLinkMatcher
import androidx.navigation3.runtime.deeplink.withBackStack
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.ResultEffect
import com.example.sample.core.navigation.BottomSheetSceneStrategy
import com.example.sample.core.navigation.EntryBuilder
import com.example.sample.feature.catalog.api.CatalogKey
import com.example.sample.feature.catalog.api.ProductDetailKey
import com.example.sample.feature.catalog.api.ScannerKey
import com.example.sample.feature.catalog.api.SortSheetKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

private const val SORT_RESULT = "sort"

@Module
@InstallIn(ActivityRetainedComponent::class)
object CatalogNavigationModule {
    @OptIn(ExperimentalMaterial3AdaptiveApi::class)
    @Provides
    @IntoSet
    fun entries(): EntryBuilder =
        { navigator ->
            entry<CatalogKey>(metadata = ListDetailSceneStrategy.listPane()) {
                var sort by rememberSaveable { mutableStateOf("name") }
                ResultEffect<String>(resultKey = SORT_RESULT) { sort = it }
                CatalogScreen(
                    sort = sort,
                    onProductClick = { navigator.navigate(ProductDetailKey(it)) },
                    onSortClick = { navigator.navigate(SortSheetKey) },
                    onScanClick = { navigator.navigate(ScannerKey) },
                )
            }
            entry<ProductDetailKey>(metadata = ListDetailSceneStrategy.detailPane()) { key ->
                ProductDetailScreen(
                    hiltViewModel<ProductDetailViewModel, ProductDetailViewModel.Factory>(
                        creationCallback = { factory -> factory.create(key) },
                    ),
                )
            }
            entry<SortSheetKey>(metadata = BottomSheetSceneStrategy.bottomSheet()) {
                val resultBus = LocalResultEventBus.current
                TextButton(
                    onClick = {
                        resultBus.sendResult(resultKey = SORT_RESULT, result = "price")
                        navigator.goBack()
                    },
                ) { Text("Price") }
            }
            entry<ScannerKey> { ScannerScreen(onScan = { navigator.navigate(ProductDetailKey(it)) }) }
        }

    @Provides
    @IntoSet
    fun productDeepLink(): DeepLinkMatcher<*, *> =
        UriDeepLinkMatcher(
            uriPattern = DeepLinkUri("https://www.example.com/products/{id}"),
            serializer = ProductDetailKey.serializer(),
        ).withBackStack { match -> listOf(CatalogKey, match.key) }
}
```

The official Hilt modular recipe keeps its back stack in an `@ActivityRetainedScoped` object with `mutableStateListOf`. That does **not** survive process death. Create the stack with `rememberNavBackStack` and pass a navigator into the entry builders, as above.

### 8.4 Bottom bar with one back stack per tab
```kotlin
package com.example.sample.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.rememberResultEventBus
import androidx.navigation3.runtime.result.rememberResultEventBusNavEntryDecorator
import androidx.navigation3.runtime.serialization.NavKeySerializer

@Composable
fun rememberNavigationState(
    startKey: NavKey,
    topLevelKeys: Set<NavKey>,
): NavigationState {
    val topLevelKey =
        rememberSerializable(stateSerializer = NavKeySerializer()) { mutableStateOf(startKey) }
    val backStacks = topLevelKeys.associateWith { key -> rememberNavBackStack(key) }
    return remember(startKey, topLevelKeys) { NavigationState(startKey, topLevelKey, backStacks) }
}

class NavigationState(
    val startKey: NavKey,
    topLevelKey: MutableState<NavKey>,
    val backStacks: Map<NavKey, NavBackStack<NavKey>>,
) {
    var topLevelKey: NavKey by topLevelKey

    @Composable
    fun toEntries(entryProvider: (NavKey) -> NavEntry<NavKey>): List<NavEntry<NavKey>> {
        val resultBus = rememberResultEventBus()
        val decorated =
            backStacks.mapValues { (_, stack) ->
                rememberDecoratedNavEntries(
                    backStack = stack,
                    entryDecorators =
                        listOf(
                            rememberSaveableStateHolderNavEntryDecorator(),
                            rememberViewModelStoreNavEntryDecorator(),
                            rememberResultEventBusNavEntryDecorator(resultEventBus = resultBus),
                        ),
                    entryProvider = entryProvider,
                )
            }
        val inUse = if (topLevelKey == startKey) listOf(startKey) else listOf(startKey, topLevelKey)
        return inUse.flatMap { decorated.getValue(it) }
    }
}
```
```kotlin
package com.example.sample.core.navigation

import androidx.navigation3.runtime.NavKey

class Navigator(
    private val state: NavigationState,
) {
    fun navigate(key: NavKey) {
        if (key in state.backStacks.keys) {
            state.topLevelKey = key
        } else {
            state.backStacks.getValue(state.topLevelKey).add(key)
        }
    }

    fun goBack() {
        val stack = state.backStacks.getValue(state.topLevelKey)
        if (stack.last() == state.topLevelKey) {
            state.topLevelKey = state.startKey
        } else {
            stack.removeLastOrNull()
        }
    }
}
```
Behaviour: each tab keeps its own history, back from a tab root returns to the start tab, and back from the start tab leaves the app. This follows the `multiplestacks` recipe.

### 8.5 Host activity: injection, deep links, adaptive bar, scenes
```kotlin
package com.example.sample

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.BackStackMatchResult
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.invoke
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import com.example.sample.core.designsystem.AppTheme
import com.example.sample.core.navigation.BottomSheetSceneStrategy
import com.example.sample.core.navigation.EntryBuilder
import com.example.sample.core.navigation.Navigator
import com.example.sample.core.navigation.rememberNavigationState
import com.example.sample.feature.catalog.api.CatalogKey
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data object SettingsKey : NavKey

private val TopLevel = linkedMapOf<NavKey, String>(CatalogKey to "Catalog", SettingsKey to "Settings")

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    @Inject lateinit var entryBuilders: Set<@JvmSuppressWildcards EntryBuilder>

    @Inject lateinit var deepLinkMatchers: Set<@JvmSuppressWildcards DeepLinkMatcher<*, *>>

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val deepLink = if (savedInstanceState == null) resolveDeepLink(intent) else emptyList()
        setContent { AppTheme { SampleRoot(entryBuilders, deepLink) } }
    }

    private fun resolveDeepLink(intent: Intent): List<NavKey> {
        if (intent.data == null) return emptyList()
        val request = DeepLinkRequest(intent)
        return when (val match = deepLinkMatchers.mapNotNull { it.match(request) }.maxOrNull()) {
            null -> emptyList()
            is BackStackMatchResult<*, *> -> match.backStack.filterIsInstance<NavKey>()
            else -> listOfNotNull(match.key as? NavKey)
        }
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
private fun SampleRoot(
    entryBuilders: Set<EntryBuilder>,
    deepLink: List<NavKey>,
) {
    val state = rememberNavigationState(CatalogKey, TopLevel.keys)
    val navigator = remember(state) { Navigator(state) }
    LaunchedEffect(deepLink) { deepLink.forEach(navigator::navigate) }

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            TopLevel.forEach { (key, label) ->
                item(
                    selected = key == state.topLevelKey,
                    onClick = { navigator.navigate(key) },
                    icon = { Text(label.take(1)) },
                    label = { Text(label) },
                )
            }
        },
    ) {
        NavDisplay(
            entries =
                state.toEntries(
                    entryProvider {
                        entryBuilders.forEach { builder -> builder(navigator) }
                        entry<SettingsKey> { Text("Settings") }
                    },
                ),
            sceneStrategies =
                listOf(
                    remember { DialogSceneStrategy() },
                    remember { BottomSheetSceneStrategy() },
                    rememberListDetailSceneStrategy(),
                ),
            onBack = navigator::goBack,
        )
    }
}
```

Not covered by the sample: links that arrive while the activity is already open need `onNewIntent`, and the manifest needs a `VIEW` intent filter for the domain.

### 8.6 Returning a result
- Sender: `LocalResultEventBus.current.sendResult(resultKey = "sort", result = "price")`, then go back.
- Receiver: `ResultEffect<String>(resultKey = "sort") { ... }` inside the entry that needs it.
- Needs `rememberResultEventBusNavEntryDecorator()`. With several stacks, share one bus (see 8.4).
- The bus is in memory only. A result pending at process death is lost, so store anything important through a repository.

### 8.7 Dialogs and bottom sheets
- Dialog: built in. Add `DialogSceneStrategy()` to `sceneStrategies` and `metadata = DialogSceneStrategy.dialog(DialogProperties())` to the entry.
- Bottom sheet: **not in the library**. Copy the recipe below into `core:navigation`.

```kotlin
package com.example.sample.core.navigation

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.get
import androidx.navigation3.runtime.metadata
import androidx.navigation3.scene.OverlayScene
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope

@OptIn(ExperimentalMaterial3Api::class)
internal data class BottomSheetScene<T : Any>(
    override val key: Any,
    override val previousEntries: List<NavEntry<T>>,
    override val overlaidEntries: List<NavEntry<T>>,
    private val entry: NavEntry<T>,
    private val properties: ModalBottomSheetProperties,
    private val onBack: () -> Unit,
) : OverlayScene<T> {
    override val entries: List<NavEntry<T>> = listOf(entry)
    private lateinit var sheetState: SheetState

    override val content: @Composable (() -> Unit) = {
        sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
        ModalBottomSheet(onDismissRequest = onBack, properties = properties, sheetState = sheetState) {
            entry.Content()
        }
    }

    override suspend fun onRemove() {
        sheetState.hide()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
class BottomSheetSceneStrategy<T : Any> : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        val last = entries.lastOrNull() ?: return null
        val properties = last.metadata[BottomSheetKey] ?: return null
        return BottomSheetScene(
            key = last.contentKey,
            previousEntries = entries.dropLast(1),
            overlaidEntries = entries.dropLast(1),
            entry = last,
            properties = properties,
            onBack = onBack,
        )
    }

    companion object {
        /** No experimental type in the signature, so features need no opt-in. */
        fun bottomSheet(): Map<String, Any> = metadata { put(BottomSheetKey, ModalBottomSheetProperties()) }
    }

    object BottomSheetKey : NavMetadataKey<ModalBottomSheetProperties>
}
```

### 8.8 List-detail
Add `rememberListDetailSceneStrategy<NavKey>()` to `sceneStrategies`, and mark entries with `ListDetailSceneStrategy.listPane(detailPlaceholder = { })`, `detailPane()` or `extraPane()`. Requires `@OptIn(ExperimentalMaterial3AdaptiveApi::class)`. Place overlay strategies (dialog, sheet) before it in the list.

### 8.9 Animations and predictive back
```kotlin
NavDisplay(
    // ...
    transitionSpec = { slideInHorizontally { it } togetherWith slideOutHorizontally { -it } },
    popTransitionSpec = { slideInHorizontally { -it } togetherWith slideOutHorizontally { it } },
    predictivePopTransitionSpec = { slideInHorizontally { -it } togetherWith slideOutHorizontally { it } },
)
```
Override per entry through metadata: `metadata { put(NavDisplay.TransitionKey) { ... } }`, with `PopTransitionKey` and `PredictivePopTransitionKey` for the other two. Predictive back needs no extra code when `onBack` is wired. This snippet follows the docs but was not part of the compiled sample.

### 8.10 Double-tap safety
Wrap navigation clicks in `dropUnlessResumed { }` so that a second tap during the transition does not push twice:
```kotlin
package com.example.sample.feature.catalog.impl

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import com.example.sample.core.designsystem.AppTheme

@Composable
internal fun CatalogScreen(
    sort: String,
    onProductClick: (String) -> Unit,
    onSortClick: () -> Unit,
    onScanClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(AppTheme.spacing.medium)) {
        Text("Sorted by $sort", color = AppTheme.extendedColors.success)
        Button(onClick = dropUnlessResumed { onProductClick("1") }) { Text("Open product") }
        Button(onClick = dropUnlessResumed { onSortClick() }) { Text("Sort") }
        Button(onClick = dropUnlessResumed { onScanClick() }) { Text("Scan") }
    }
}

@Composable
internal fun ProductDetailScreen(
    viewModel: ProductDetailViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ProductDetailContent(uiState, modifier)
}

@Composable
internal fun ProductDetailContent(
    uiState: ProductDetailUiState,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        ProductDetailUiState.Loading -> Text("Loading", modifier)
        is ProductDetailUiState.Content -> Text(uiState.name, modifier)
    }
}
```

## 9. Material 3 theme and design tokens

Sources: https://developer.android.com/develop/ui/compose/designsystems/material3 , https://developer.android.com/develop/ui/compose/designsystems/custom

- Extend Material, do not replace it: colour, type and shape stay in `MaterialTheme`; spacing and semantic colours go into `CompositionLocal`s.
- Use `staticCompositionLocalOf` for tokens that rarely change, and `@Immutable` data classes.
- Screens read `AppTheme.spacing.medium` or `MaterialTheme.colorScheme.*`. No raw hex values or `dp` constants in features.
- Dynamic colour exists from API 31. Keep it **off by default** in a branded app and offer it as a setting.

```kotlin
package com.example.sample.core.designsystem

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class Spacing(
    val small: Dp = 8.dp,
    val medium: Dp = 16.dp,
)

@Immutable
data class ExtendedColors(
    val success: Color,
    val onSuccess: Color,
)

private val LightExtended = ExtendedColors(success = Color(0xFF1B6D2F), onSuccess = Color.White)
private val DarkExtended = ExtendedColors(success = Color(0xFF86D98F), onSuccess = Color(0xFF003913))

private val LocalSpacing = staticCompositionLocalOf { Spacing() }
private val LocalExtendedColors = staticCompositionLocalOf<ExtendedColors> { error("AppTheme is missing") }

private val LightColors = lightColorScheme(primary = Color(0xFF00629B))
private val DarkColors = darkColorScheme(primary = Color(0xFF97CBFF))

@Composable
fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }

            darkTheme -> {
                DarkColors
            }

            else -> {
                LightColors
            }
        }
    CompositionLocalProvider(
        LocalSpacing provides Spacing(),
        LocalExtendedColors provides if (darkTheme) DarkExtended else LightExtended,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            content = content,
        )
    }
}

object AppTheme {
    val spacing: Spacing
        @Composable get() = LocalSpacing.current
    val extendedColors: ExtendedColors
        @Composable get() = LocalExtendedColors.current
    val colorScheme
        @Composable get() = MaterialTheme.colorScheme
}
```

**Edge-to-edge** (https://developer.android.com/develop/ui/compose/system/setup-e2e): call `enableEdgeToEdge()` in `onCreate`, set `android:windowSoftInputMode="adjustResize"`, and consume insets through `Scaffold`'s `innerPadding`, or `Modifier.safeDrawingPadding()` / `imePadding()` where there is no scaffold.

## 10. Data layer

Retrofit 3 with kotlinx-serialization and OkHttp 5:
```kotlin
package com.example.sample.core.network

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun json(): Json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }

    @Provides
    @Singleton
    fun retrofit(json: Json): Retrofit = createRetrofit("https://example.com/", json)

    @Provides
    @Singleton
    fun catalogApi(retrofit: Retrofit): CatalogApi = retrofit.create()

    internal fun createRetrofit(
        baseUrl: String,
        json: Json,
    ): Retrofit =
        Retrofit
            .Builder()
            .baseUrl(baseUrl)
            .client(OkHttpClient())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
}
```

Room 3 with the bundled driver:
```kotlin
package com.example.sample.core.database

import android.content.Context
import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.Upsert
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import javax.inject.Singleton

@Entity
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
)

@Dao
interface ProductDao {
    @Query("SELECT * FROM ProductEntity ORDER BY name")
    fun observeAll(): Flow<List<ProductEntity>>

    @Upsert
    suspend fun upsert(items: List<ProductEntity>)
}

@Database(entities = [ProductEntity::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun database(
        @ApplicationContext context: Context,
    ): AppDatabase =
        Room
            .databaseBuilder<AppDatabase>(context, "app.db")
            .setDriver(BundledSQLiteDriver())
            .build()

    @Provides
    fun productDao(database: AppDatabase): ProductDao = database.productDao()
}
```

**Room 2.8.5 or Room 3.0.3?** Choose **Room 3**. It is stable, the official "Save data in a local database" page now uses `androidx.room3`, and this is a new database layer with no migration cost. Fall back to 2.8.5 only if a needed library requires `SupportSQLite`.

Background sync with Hilt and WorkManager (the default initializer must be removed in the manifest, see section 12):
```kotlin
package com.example.sample

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.sample.core.database.ProductDao
import com.example.sample.core.database.ProductEntity
import com.example.sample.core.network.CatalogApi
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.IOException

@HiltWorker
class SyncWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val api: CatalogApi,
        private val dao: ProductDao,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result =
            try {
                dao.upsert(api.products().map { ProductEntity(it.id, it.name) })
                Result.success()
            } catch (_: IOException) {
                Result.retry()
            }
    }
```
```kotlin
package com.example.sample

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber
import javax.inject.Inject

@HiltAndroidApp
class SampleApp :
    Application(),
    Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        Timber.plant(Timber.DebugTree())
    }
}
```
In a real app plant `Timber.DebugTree()` only in debug builds.

## 11. Barcode scanning

| Option | Use when |
|---|---|
| Google code scanner 16.1.0 | A standard scan is enough. No camera permission, Google's own UI, `enableAutoZoom()`. Needs Play services |
| CameraX + ML Kit 17.3.0 | A branded in-app scanner, continuous scanning, or devices without Play services |

For a portfolio app, CameraX + `camera-compose` shows more skill. Request the `CAMERA` permission first.

```kotlin
package com.example.sample.feature.catalog.impl

import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import kotlinx.coroutines.awaitCancellation

@Composable
internal fun ScannerScreen(
    onScan: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnScan by rememberUpdatedState(onScan)
    var surfaceRequest by remember { mutableStateOf<SurfaceRequest?>(null) }

    LaunchedEffect(lifecycleOwner) {
        val executor = ContextCompat.getMainExecutor(context)
        val scanner =
            BarcodeScanning.getClient(
                BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_EAN_13).build(),
            )
        val preview = Preview.Builder().build().apply { setSurfaceProvider { surfaceRequest = it } }
        val analysis =
            ImageAnalysis.Builder().build().apply {
                setAnalyzer(
                    executor,
                    MlKitAnalyzer(listOf(scanner), ImageAnalysis.COORDINATE_SYSTEM_ORIGINAL, executor) { result ->
                        result.getValue(scanner)?.firstNotNullOfOrNull { it.rawValue }?.let(currentOnScan)
                    },
                )
            }
        val provider = ProcessCameraProvider.awaitInstance(context)
        provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
        try {
            awaitCancellation()
        } finally {
            provider.unbindAll()
            scanner.close()
        }
    }

    surfaceRequest?.let { CameraXViewfinder(surfaceRequest = it, modifier = modifier) }
}
```
`MlKitAnalyzer` maps coordinates automatically only for `PreviewView`. With `CameraXViewfinder` use `COORDINATE_SYSTEM_ORIGINAL` and transform the box yourself if you draw an overlay. Source: https://developer.android.com/media/camera/camerax/mlkitanalyzer

## 12. Per-app language, splash screen, manifest

Sources: https://developer.android.com/guide/topics/resources/app-languages , https://developer.android.com/develop/ui/views/launch/splash-screen/migrate

- `androidResources.generateLocaleConfig = true` plus `res/resources.properties` containing `unqualifiedResLocale=en`.
- Change language with `AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("ar"))`. The activity must extend `AppCompatActivity` and use an AppCompat theme for the backport to API 32 and lower.
- `installSplashScreen()` goes **before** `super.onCreate()`.

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">
    <uses-permission android:name="android.permission.INTERNET" />
    <uses-feature android:name="android.hardware.camera" android:required="false" />
    <uses-permission android:name="android.permission.CAMERA" />
    <application
        android:name=".SampleApp"
        android:allowBackup="false"
        android:icon="@drawable/ic_logo"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.Sample">
        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:theme="@style/Theme.Sample.Starting"
            android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
        <service
            android:name="androidx.appcompat.app.AppLocalesMetadataHolderService"
            android:enabled="false"
            android:exported="false">
            <meta-data android:name="autoStoreLocales" android:value="true" />
        </service>
        <provider
            android:name="androidx.startup.InitializationProvider"
            android:authorities="${applicationId}.androidx-startup"
            android:exported="false"
            tools:node="merge">
            <meta-data android:name="androidx.work.WorkManagerInitializer" android:value="androidx.startup" tools:node="remove" />
        </provider>
    </application>
</manifest>
```
```xml
<resources>
    <style name="Theme.Sample" parent="Theme.AppCompat.DayNight.NoActionBar" />
    <style name="Theme.Sample.Starting" parent="Theme.SplashScreen">
        <item name="windowSplashScreenBackground">#00629B</item>
        <item name="windowSplashScreenAnimatedIcon">@drawable/ic_logo</item>
        <item name="postSplashScreenTheme">@style/Theme.Sample</item>
    </style>
</resources>
```

## 13. Baseline profiles

Source: https://developer.android.com/topic/performance/baselineprofiles/create-baselineprofile

- Module `:benchmark` uses `com.android.test` + `androidx.baselineprofile`, with `targetProjectPath = ":app"`.
- `:app` applies `androidx.baselineprofile` and adds `baselineProfile(project(":benchmark"))` and `profileinstaller`.
- Generate with `./gradlew :app:generateBaselineProfile` on an API 33+ emulator (no root needed). Commit the result under `app/src/release/generated/baselineProfiles/`.

```kotlin
plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.androidx.baselineprofile)
}
android {
    namespace = "com.example.sample.benchmark"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig {
        minSdk = 28
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    targetProjectPath = ":app"
}
baselineProfile { useConnectedDevices = true }
dependencies {
    implementation(libs.androidx.benchmark.macro.junit4)
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.androidx.test.uiautomator)
}
```
```kotlin
package com.example.sample.benchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import org.junit.Rule
import org.junit.Test

class BaselineProfileGenerator {
    @get:Rule val rule = BaselineProfileRule()

    @Test
    fun startup() =
        rule.collect(packageName = "com.example.sample", includeInStartupProfile = true) {
            pressHome()
            startActivityAndWait()
        }
}
```

## 14. Testing stack

**JUnit 4, 5 or 6?** Choose **JUnit 4.13.2**. The Compose test rule, `HiltAndroidRule`, the Robolectric runner and Roborazzi are all JUnit 4. JUnit 6 needs an extra third-party plugin, runs device tests only on API 35+, and Robolectric's own support for it is still experimental in 4.19-beta-1.

**Screenshot tests?** Choose **Roborazzi + Robolectric**. Paparazzi has no stable release for AGP 9, and Google's preview screenshot testing is experimental and changing DSL.

`src/test/resources/robolectric.properties`
```properties
sdk=36
application=android.app.Application
```
The `application` line stops Robolectric from starting the real `@HiltAndroidApp` class.

```kotlin
package com.example.sample.feature.catalog.impl

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.sample.core.designsystem.AppTheme
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class CatalogScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun catalog() {
        var opened: String? = null
        composeRule.setContent {
            AppTheme {
                CatalogScreen("name", onProductClick = { opened = it }, onSortClick = {}, onScanClick = {})
            }
        }
        composeRule.onNodeWithText("Open product").performClick()
        assertThat(opened).isEqualTo("1")
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/catalog.png")
    }
}
```
```kotlin
package com.example.sample.feature.catalog.impl

import app.cash.turbine.test
import com.example.sample.core.database.ProductDao
import com.example.sample.core.database.ProductEntity
import com.example.sample.feature.catalog.api.ProductDetailKey
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

class ProductDetailViewModelTest {
    @Before
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `emits loading then content`() =
        runTest {
            val dao = mockk<ProductDao> { every { observeAll() } returns flowOf(listOf(ProductEntity("1", "Milk"))) }
            ProductDetailViewModel(ProductDetailKey("1"), dao).uiState.test {
                assertThat(awaitItem()).isEqualTo(ProductDetailUiState.Loading)
                assertThat(awaitItem()).isEqualTo(ProductDetailUiState.Content("Milk"))
            }
        }
}
```
```kotlin
package com.example.sample.core.network

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.Test
import retrofit2.create

class CatalogApiTest {
    @Test
    fun `parses products and ignores unknown keys`() =
        runTest {
            MockWebServer().use { server ->
                server.enqueue(MockResponse(body = """[{"id":"1","name":"Milk","extra":1}]"""))
                server.start()
                val api: CatalogApi =
                    NetworkModule.createRetrofit(server.url("/").toString(), NetworkModule.json()).create()
                assertThat(api.products()).containsExactly(ProductDto("1", "Milk"))
            }
        }
}
```

Robolectric asks for `--add-opens` JVM flags on Java 17+ (https://robolectric.org/getting-started/). The sample test passed on JDK 21 without them, so add them only if a test fails with an `InaccessibleObjectException`.
