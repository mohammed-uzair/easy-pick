# Waves 0 and 1 - Foundation

Wave 0 is run by the orchestrator, one card after the other. Wave 1 batches: A = P1-01. B = P1-02, P1-04, P1-05. C = P1-03, P1-06, P1-07. D = P1-08, alone and last.
Needs the owner: the old credentials (see P0-01, only the owner can do this), a confirmation if the emulator image in P1-06 asks for a licence.
RB = `$H/.revamp/reference-build`. It must exist and be green before P1-01 starts. DS = `$H/.revamp/research/03-data-backend-spec.md`, FS = `$H/.revamp/research/02-feature-spec.md`, VG = `$H/.revamp/research/04-versions-and-guidance.md`.

## Wave 0 - Prepare the repository

### P0-01 Keep the old app readable
Depends: -. Skills: none. Tests: none. Run by: orchestrator.
**Goal** The 2022 app stays available for reading, outside the new code.
**Owns** the local tag `legacy-2022`, the folder `LEGACY_DIR` of `config.sh`
**Steps**
1. `git -C $H diff -- .idea`. It must show only settings written by the IDE. Then ask the owner to close the project in Android Studio and run `git -C $H restore .idea`. If anything else is changed, stop and ask.
   Check: `git -C $H status --short` lists no line that starts with ` M`.
2. `git -C $H tag legacy-2022 main`. Do not push the tag: it would keep removed files reachable.
3. `. $H/.revamp/config.sh && git -C $H worktree add --detach "$LEGACY_DIR" legacy-2022 && chmod -R a-w "$LEGACY_DIR"`
   Check: `git -C "$LEGACY_DIR" describe --tags` prints `legacy-2022`. `touch "$LEGACY_DIR/x"` fails with "Permission denied".
4. Read `$H/.revamp/local/security-notes.md` (owner's machine only) and tell the owner in one line what to replace, without values. If the file is missing, skip this step.
**Done when** Both checks pass and the owner was told.

### P0-02 Rename the main branch
Depends: P0-01. Skills: none. Tests: none. Run by: orchestrator.
**Done** 2026-12-23, on the owner's request. The branch is `main` on GitHub and locally, `BASE_BRANCH` in `config.sh` is `main`, and the GitHub ruleset "No master branch" blocks creating `refs/heads/master` for everyone. Nothing left to run.

### P0-03 Repository settings
Depends: P0-02. Skills: none. Tests: none. Run by: orchestrator.
**Goal** GitHub warns about weak dependencies and refuses pushed secrets.
**Owns** settings of the GitHub repository
**Steps**
1. `gh api -X PUT repos/mohammed-uzair/easy-pick/vulnerability-alerts`. Leave automatic security pull requests off: updates come on Mondays only.
2. Pipe `{"security_and_analysis":{"secret_scanning":{"status":"enabled"},"secret_scanning_push_protection":{"status":"enabled"}}}` into `gh api -X PATCH repos/mohammed-uzair/easy-pick --input -`.
3. `gh repo edit mohammed-uzair/easy-pick --description "Warehouse picking app for Android. Jetpack Compose, MVI, offline first." --add-topic android,kotlin,jetpack-compose,material3,mvi,offline-first,hilt,multi-module`
**Done when** `gh api repos/mohammed-uzair/easy-pick/vulnerability-alerts -i` answers 204, `gh api repos/mohammed-uzair/easy-pick --jq '.security_and_analysis | .secret_scanning.status, .secret_scanning_push_protection.status'` prints `enabled` twice, and `gh repo view` shows the new description. Secret scanning will report the old key; that is expected.

## Wave 1 - Foundation

### P1-01 New Gradle skeleton
Depends: P0-03. Skills: none. Tests: none.
**Goal** The 2020 build is gone. The new build contains every module of the plan, empty and green.
**Owns** every path in the repository except `README.md`, `OWNER.md`, `.github/**`, `.claude/**`, `.revamp/**`, `mock-api/**` and `LICENSE`
**Read first** Architecture 2, 3, 10, 11; VG 1, 5, 6; every build file in RB.
**Steps**
1. Delete the old app:
   `git rm -rq .idea '*_ui/*' assets business buildSrc common data data_source easy_pick machine_learning repository keystore.properties build.gradle.kts settings.gradle.kts gradle.properties gradlew gradlew.bat gradle .gitignore`
   Check: `git ls-files ':!.claude' ':!.revamp' ':!mock-api'` prints exactly `LICENSE` and `README.md`.
2. Copy from RB: `gradle/`, `gradlew`, `gradlew.bat`, `gradle.properties`, `settings.gradle.kts`, `build.gradle.kts`, `.editorconfig`, `build-logic/`, `config/`, `app/`, `baselineprofile/`. Don't copy `local.properties`, `build/`, `.gradle/`, `.kotlin/`, nor any sample feature.
3. Write `.gitignore`. Keep every rule of the current one that stops build output and secrets, so none of it can reach `main`: `build/`, `**/build/`, `.gradle/`, `.kotlin/`, `out/`, `local.properties`, `*.apk`, `*.aab`, `*.class`, `*.hprof`, `.revamp/secrets/`, `.revamp/local/`, `google-services.json`, `keystore.properties`, `*.jks`, `*.keystore`, and `!gradle-wrapper.jar`. Add `.idea/`, `*.iml`, `.DS_Store`, `captures/`, `.externalNativeBuild/`, `.cxx/`. Don't add names of local tools: they are excluded in `.git/info/exclude`.
4. `gradle/libs.versions.toml`. Remove the entries no module uses: `coil-network-okhttp`, `coil-test`, `play-services-code-scanner`, `androidx-compose-ui-text-google-fonts`, `kotlinx-datetime` (the app uses `java.time`), their versions, and the `coil` bundle. Add what is missing from this list:

   | Alias | Module or plugin id | Version |
   |---|---|---|
   | `androidx-datastore` | `androidx.datastore:datastore` | as `androidxDatastore` |
   | `androidx-work-testing` | `androidx.work:work-testing` | as `androidxWork` |
   | `androidx-compose-ui-test-junit4-accessibility` | `androidx.compose.ui:ui-test-junit4-accessibility` | from the BOM |
   | `okhttp-mockwebserver-junit4` | `com.squareup.okhttp3:mockwebserver3-junit4` | from the OkHttp BOM |
   | `firebase-bom` | `com.google.firebase:firebase-bom` | 35.3.0 |
   | `firebase-analytics`, `firebase-crashlytics` | `com.google.firebase:firebase-analytics`, `...:firebase-crashlytics` | from the Firebase BOM |
   | `mixpanel-android` | `com.mixpanel.android:mixpanel-android` | 8.14.0 |
   | plugin `google-services` | `com.google.gms.google-services` | 4.6.0 |
   | plugin `firebase-crashlytics` | `com.google.firebase.crashlytics` | 3.0.8 |

   Check: `grep -cE '^junit4 = \{' gradle/libs.versions.toml` prints `1`, and that line names `junit:junit`.
5. `settings.gradle.kts`: `rootProject.name = "easy-pick"` and exactly these modules: `:app`, `:baselineprofile`, `:core:analytics`, `:core:common`, `:core:data`, `:core:database`, `:core:datastore`, `:core:designsystem`, `:core:domain`, `:core:model`, `:core:mvi`, `:core:navigation`, `:core:network`, `:core:scanner`, `:core:testing`, `:core:ui`, `:feature:home`, `:feature:onboarding`, `:feature:picking`, `:feature:routes`, `:feature:settings`, `:feature:statistics`, `:feature:tickets`.
6. Root `build.gradle.kts`: add the plugins `google-services` and `firebase-crashlytics` with `apply false`.
7. Convention plugin `android.feature`: add `:core:common`, `:core:ui` and `:core:analytics` to its `implementation` modules.
8. One `build.gradle.kts` per module. Where RB has the module, copy its file and make it match this table. Namespaces follow the module path. Libraries need no manifest.

   | Module | Plugins (`easypick.` left out) | Modules | Libraries |
   |---|---|---|---|
   | `:core:model` | `jvm.library` | - | - |
   | `:core:domain` | `jvm.library` | api `model` | - |
   | `:core:common` | `android.library`, `hilt` | - | coroutines-core; test: `unit-test` |
   | `:core:mvi` | `android.library`, `android.compose` | - | `lifecycle-compose`; test: `unit-test` |
   | `:core:navigation` | `android.library`, `android.compose`, `hilt`, serialization | - | as in RB; test: `unit-test` |
   | `:core:designsystem` | `android.library`, `android.compose`, roborazzi | - | test: `unit-test`, `robolectric-test` |
   | `:core:ui` | `android.library`, `android.compose`, `hilt`, roborazzi | `model`, `domain`, `designsystem` | collections-immutable; test: `:core:testing`, `unit-test`, `robolectric-test` |
   | `:core:network` | `android.library`, `hilt`, serialization | api `domain`; `model`, `common` | as in RB; test: `unit-test`, mockwebserver-junit4 |
   | `:core:database` | `android.library`, `android.room`, `hilt` | `model`, `domain`, `common` | test: as in RB |
   | `:core:datastore` | `android.library`, `hilt`, serialization | `model`, `domain`, `common` | androidx-datastore, serialization-json, timber; test: `unit-test` |
   | `:core:analytics` | `android.library`, `hilt` | `model`, `common` | firebase-bom, firebase-analytics, firebase-crashlytics, mixpanel-android, timber; test: `unit-test`, `robolectric-test` |
   | `:core:data` | `android.library`, `hilt` | `model`, `domain`, `common`, `network`, `database`, `datastore`, `analytics` | work-runtime, androidx-hilt-work, ksp androidx-hilt-compiler, timber; test: `:core:testing`, `unit-test`, `robolectric-test`, work-testing |
   | `:core:scanner` | `android.library`, `android.compose`, `hilt`, roborazzi | `model`, `common`, `designsystem` | `camera`, `lifecycle-compose`, activity-compose; test: `:core:testing`, `unit-test`, `robolectric-test` |
   | `:core:testing` | `android.library`, `android.compose` | api `model`, api `domain`; `designsystem` | api `unit-test`, api `robolectric-test`, api ui-test-junit4-accessibility |
   | each `:feature:*` | `android.feature` | from the plugin | test: `robolectric-test` |
   | also `:feature:routes`, `:feature:picking` | | | activity-compose |
   | also `:feature:tickets` | | | activity-compose, coil-compose |
   | also `:feature:settings` | | | appcompat |

   A module with the roborazzi plugin writes its images to `src/test/screenshots`, like the feature plugin does.
9. `app/build.gradle.kts`: start from RB. It depends on all core modules except `testing`, and on all features. No product flavors, only `debug` and `release`: leave the flavors out of the convention plugins too, and the quality tasks use the `debug` variant names. `versionCode = 20000`, `versionName = "2.0.0"`. Apply `com.google.gms.google-services` and `com.google.firebase.crashlytics` only inside `if (file("google-services.json").exists())`.
10. `app/src`: the RB application class with `Timber.DebugTree` planted only when `BuildConfig.DEBUG` (turn on `buildConfig`), and a `MainActivity` that shows the text "Easy Pick" from `strings.xml`. Remove the camera permission from the manifest (P5-01 adds it) and the deep link code. Keep the locale service and the removed WorkManager initializer. Keep only the string `app_name`, also in `values-ar`.
11. Commit in two steps: `Remove the 2020 app and its build`, then `Add the new multi-module build`.
**Tests** None. The build itself is the test.
**Done when**
- `verify.sh gradle projects` is green and `grep -cE "Project ':(core|feature):|Project ':(app|baselineprofile)'" build/verify.log` prints `23`.
- `verify.sh gradle :app:assembleDebug :app:assembleRelease :baselineprofile:assemble` ends with BUILD SUCCESSFUL.
- `verify.sh full` is green.
- `git ls-files | grep -iE '^\.idea/|keystore|google-services|\.(jks|iml)$'` prints nothing.

### P1-02 CI, updates and front page
Depends: P1-01. Skills: none. Tests: none.
**Goal** Every push is checked, updates arrive on Monday, and visitors see what this is.
**Owns** `.github/**`, `OWNER.md`, `README.md`
**Read first** `$H/.revamp/drafts/README.md`; `decisions.md`.
**Steps**
1. `.github/workflows/ci.yml`: on push to `main`, on pull requests, and by hand. Permissions `contents: read`. One run per branch, older pull request runs are cancelled. One job on `ubuntu-latest`, 45 minutes at most: checkout, Temurin JDK 21, `gradle/actions/setup-gradle`, `./gradlew qualityFull`, and on failure upload `**/build/reports/**` and `**/build/outputs/roborazzi/**`.
2. Before the Gradle step: if the secret `GOOGLE_SERVICES_JSON` is not empty, decode it with `base64 -d` into `app/google-services.json`. Pass the secrets `GOOGLE_SERVICES_JSON` and `MIXPANEL_TOKEN` as environment variables. An empty secret must not fail the run.
3. Pin every action to a full commit hash with the version as a comment. Get them with `gh api repos/<owner>/<repo>/releases/latest --jq .tag_name` and `gh api repos/<owner>/<repo>/commits/<tag> --jq .sha`.
4. `.github/dependabot.yml`: ecosystems `gradle` and `github-actions`, directory `/`, weekly on Monday. Gradle groups in this order: `toolchain` (`org.jetbrains.kotlin*`, `com.google.devtools.ksp*`, `com.google.dagger*`, `com.android.*`, `dev.detekt*`, `io.nlopez.compose.rules*`), then `libraries` (`*`, minor and patch). GitHub Actions: one group with `*`.
5. `OWNER.md`: Mohammed Uzair, `https://github.com/mohammed-uzair`, `https://mohammeduzair.com`. No email address.
6. `README.md`: copy the draft. Change the analytics row to "Firebase Analytics, Crashlytics and Mixpanel, all optional". Under the introduction add: "**Status.** The rebuild is in progress. The build, the module structure and the quality gates are in place. The screens follow."
**Tests** None.
**Done when** `ruby -ryaml -e 'ARGV.each { |f| YAML.load_file(f) }' .github/workflows/ci.yml .github/dependabot.yml` prints nothing. `$H/.revamp/bin/guard.sh text README.md` and the same for `OWNER.md` print nothing. After integration `gh run list --branch main --limit 1` shows success.

### P1-03 Module rules and coverage scope
Depends: P1-01, P1-04. Skills: none. Tests: none.
**Goal** A forbidden module dependency or untested logic fails the build, for every module.
**Owns** `build-logic/convention/src/main/kotlin/ModuleRules.kt`, `build.gradle.kts` (root), `config/**`
**Read first** Architecture 3 and 11; `ModuleRules.kt`.
**Steps**
1. Make the rule map equal to the table in architecture 3, line by line. `:core:scanner` may use `model, common, designsystem, navigation`. No feature may use `:core:scanner`: remove the entries of `:feature:routes` and `:feature:picking`.
2. Prove it. Add `implementation(project(":core:data"))` to `feature/home/build.gradle.kts` and run `verify.sh gradle :feature:home:checkModuleDependencies`.
   Check: it fails with ":feature:home must not depend on :core:data". Undo the change.
3. Prove it for the test helpers in the same way with `implementation(project(":core:testing"))`. It must fail; `testImplementation` must pass. Undo.
4. Coverage scope in the root build file: `core.domain.*`, `core.data.*`, `feature.*ViewModel*`. Leave out generated Hilt and Room classes and `*.di.*`. Minimum 80 % lines.
5. Prove it. Add a public function with 40 separate statements and no test to `:core:domain` and run `verify.sh gradle koverVerify`.
   Check: it fails and names the rule. Undo.
**Tests** The three proofs above. Paste the failing lines into the final message.
**Done when** `verify.sh full` is green, `git status` is clean, and the map has an entry for every core module and falls back to the feature rule for `:feature:*`.

### P1-04 Models, rules and contracts
Depends: P1-01. Skills: write-tests. Tests: own.
**Goal** The language of the app in pure Kotlin, with every rule tested.
**Owns** `core/model/**`, `core/domain/**`, `core/common/**`
**Read first** DS 12.1, 13.1, 13.2, 14.1 (codes), 15.4; FS 6.1 to 6.6; `decisions.md`.
**Steps**
1. `:core:model`: the models of DS 13.1, plus `productCount: Int` on `Route` and `barcode: String?` on `Product`. Dates are `java.time`. Then:
   - `ListFilter` with `SortField`, `Category`, `ProductType` exactly as in FS 6.6.
   - `AppSettings` with the fields and defaults listed in P2-04, `ThemeSetting { SYSTEM, LIGHT, DARK }`.
   - `Pick` also has `sent: Boolean`: true when it was already submitted (architecture 7).
   - `TicketType` (DS 14.2), `NewTicket(type, description, attachments: List<String>)` where an attachment is a content address as text, `@JvmInline value class TicketNumber(val value: String)`.
   - `sealed interface StatisticsRange { LastDays(days: Int); Between(from: LocalDate, to: LocalDate) }`.
2. `:core:domain`: copy `Outcome`, `map` and `AppError` from RB. `ApiErrorCode` has every code of DS 14.1 plus `UNKNOWN`. `PendingSubmission(routeNumber, state, errorCode: ApiErrorCode?)` with `SubmissionState { PENDING, FAILED }`.
3. The repository interfaces of DS 15.4, except that `StatisticsRepository` is `suspend fun papersSaved(range: StatisticsRange): Outcome<PapersSaved>`. `SettingsRepository` has one suspend function per setting and `suspend fun setWorkDay(depotCode: String, salesDate: LocalDate?, discardPicks: Boolean = false): WorkDayResult` with `WorkDayResult { CHANGED, PICKS_WAITING }`.
4. Rules as pure functions:
   ```kotlin
   fun Quantity.normalised(unitsPerCrate: Int): NormalisedQuantity          // Valid(quantity, units) or InvalidUnitsPerCrate(quantity)
   fun pickStatus(picked: Quantity, freshLoad: Quantity, unitsPerCrate: Int): PickStatus
   fun routeStatusAfterSubmit(picks: List<PickStatus>): RouteStatus?        // null means nothing was picked
   fun Route.access(): RouteAccess                                          // ALLOWED, ALREADY_SERVED, HELD_BY_OTHER
   fun List<Route>.matching(query: String, filter: ListFilter, arabic: Boolean): List<Route>
   fun List<Product>.matching(query: String, filter: ListFilter, arabic: Boolean): List<Product>
   ```
   Negative input fails `require`. Units per crate of 0 or less gives `InvalidUnitsPerCrate` and keeps the input; a pick on such a product is `PICKED` when any amount was entered. Search and filter follow the "Rule" lines of FS 6.1 to 6.3, not the old behaviour. Search uses the Arabic name when `arabic` is true and a name exists.
5. `:core:common`: qualifiers `@IoDispatcher`, `@DefaultDispatcher`, `@ApplicationScope`; `suspendRunCatching`, which rethrows `CancellationException`; a Hilt module that provides both dispatchers, an application scope with a `SupervisorJob`, and `Clock.systemDefaultZone()`.
**Tests** Every vector of DS 12.1 and FS 6.4 (with units per crate 0 as described above). Every row of both status tables in DS 13.2. Search in upper and lower case, by number, by Arabic name. OR inside a facet, AND between facets. A sort alone keeps all items (bug B16). Ties sort by number. `suspendRunCatching` lets a cancellation through.
**Done when** `verify.sh quick :core:model :core:domain :core:common` is green. `grep -rn "import android" core/model core/domain` prints nothing.

### P1-05 Design system
Depends: P1-01. Skills: build-feature. Tests: own.
**Goal** Theme, tokens and the components every screen uses.
**Owns** `core/designsystem/**`
**Read first** Architecture 9; FS 4.2 to 4.5, 9.3 to 9.5; VG 9; `EasyPickTheme.kt` in RB.
**Steps**
1. Copy the theme from RB and remove its dynamic colour (the `dynamicColor` parameter and the `dynamic*ColorScheme` calls). Fill both colour schemes from FS 9.3. Roles that table leaves out:

   | Role | Light | Dark |
   |---|---|---|
   | surfaceContainerLowest / surfaceContainerHighest | #FFFFFF / #DCDCDC | #0D0D0D / #343434 |
   | surfaceDim / surfaceBright | #DADADA / #FAFAFA | #121212 / #383838 |
   | surfaceVariant | #E4E4E4 | #44464F |
   | inverseSurface / inverseOnSurface | #2F3033 / #F1F0F4 | #E1E1E1 / #23273A |
   | inversePrimary | #8CD494 | #2E6B38 |
   | surfaceTint, scrim | primary, #000000 | primary, #000000 |

   The "fixed" roles are the same in both themes: `primaryFixed` is the light `primaryContainer`, `primaryFixedDim` the dark `primary`, `onPrimaryFixed` and `onPrimaryFixedVariant` the light `onPrimaryContainer`. Secondary and tertiary the same way.
2. Spacing: `extraSmall 4, small 8, compact 12, medium 16, large 24, extraLarge 32`, and `touchTarget 56`. Shapes: small 8 dp, extraLarge 28 dp, the rest Material defaults. Type: Material defaults plus `TextStyle.tabular()`, which turns on the font feature `tnum`.
3. `EasyPickTheme.status` with `open`, `inProgress`, `partial`, `done`. Each is a `StatusStyle(container, content, icon)`. Colours: last line of FS 9.3, warning colours from its table. Icons are vector drawables: outlined circle, play, half circle, check. RB has `StatusStyle(container, content)` and `StatusColors(done)`: add `icon` and the other three. Keep the name `LocalStatusColors`, which `lint.xml` and `detekt.yml` allow.
4. Components, all stateless, each with a light and a dark preview:
   - `CurvedHeader(heightFraction, modifier, content)` drawn with a `Shape`
   - `EasyPickTopBar(title, onBack, actions)`; no back button when `onBack` is null
   - `PrimaryButton(text, onClick, isBusy)`; busy shows progress in the button and ignores taps
   - `SearchField(query, onQueryChange, onSubmit, trailing)`
   - `FilterButton(activeCount, onClick)` with a badge
   - `CountDisplay(label, count)` with tabular figures
   - `LoadingState(text)`, `MessageState(title, message, actionLabel, onAction)`
   - `OfflineBanner(text, actionLabel, onAction)`
   - `EasyPickDialog(title, message, confirmLabel, onConfirm, dismissLabel, onDismiss)`
   Experimental Material APIs are opted into here only and never appear in a public signature.
5. No text in this module: the caller passes it. Content descriptions are parameters too.
**Tests** Contrast of every text pair, light and dark, status styles included, is at least 4.5, as a unit test over the colour tables. One screenshot test per component, light and dark, with `captureRoboImage` as in VG 14 and a `changeThreshold` of `0.0001f`. Record with `verify.sh gradle :core:designsystem:recordRoborazziDebug`.
**Done when** `verify.sh quick :core:designsystem` and `verify.sh gradle :core:designsystem:verifyRoborazziDebug` are green. `grep -rhiE "route|product|pick" core/designsystem/src/main --include="*.kt" | grep -viE "easy.?pick"` prints nothing.

### P1-06 MVI base, navigation and app shell
Depends: P1-05. Skills: build-feature. Tests: own.
**Goal** The app starts, shows four tabs and can open every destination of the plan.
**Owns** `core/mvi/**`, `core/navigation/**`, `app/src/**`, `app/build.gradle.kts (test dependencies only)`
**Read first** Architecture 4, 5, 8; VG 8.4 to 8.10, 12; the same modules in RB.
**Steps**
1. Copy `:core:mvi` and `:core:navigation` from RB. Remove the sample keys.
2. `Keys.kt`, all `@Serializable`: `OnboardingKey`, `HomeKey`, `RoutesKey`, `ProductsKey(routeNumber: Int)`, `PickKey(routeNumber: Int, productNumber: Int)`, `StatisticsKey`, `SettingsKey`, `ComponentCatalogueKey`, `LicencesKey`, `TicketKey`, `ScannerKey(purpose: ScanPurpose)` with `ScanPurpose { ROUTE, PRODUCT }` and `val ScanPurpose.resultKey: String` for the result bus. The filter sheet is state of its screen, not a key.
3. `MainActivity` and `EasyPickApp.kt` from RB: `EasyPickTheme`, `NavigationSuiteScaffold`, `NavDisplay` with the dialog, bottom sheet and list-detail strategies in this order. Start destination: `HomeKey`. P4-05 adds onboarding in front of it.
4. Tabs in this order: Home, Routes, Statistics, Settings, each with an icon and a text from `strings.xml`. The bar becomes a rail on wider windows by itself. It is hidden when the current key is not one of the four.
5. `PlaceholderEntry.kt`: the `fallback` parameter of `entryProvider` shows a `MessageState` with the text "This screen is not built yet". P5-03 deletes it when all screens exist.
6. Launcher icon: adaptive, background #59AB61, white crate as a vector foreground, monochrome layer. Splash screen with the same icon.
**Tests** `Navigator`: a tab switch keeps the other back stacks, back on a tab returns to Home, back on Home leaves the app. Every key survives serialisation. Robolectric: the shell shows four tabs, the bar is gone on `ProductsKey`.
**After integration, main session** Needs an emulator image; none is installed. Install `system-images;android-36.1;google_apis_playstore;x86_64` in Android Studio's device manager and create the device `easypick`. Then write the skill `$H/.claude/skills/run-app/SKILL.md`: start the emulator, install `debug`, open the app, tap by text, take a screenshot, read the log of the app's process. Try every command before it is written down. Move its row in `skills-register.md` to "Active".
**Done when** `verify.sh quick :core:mvi :core:navigation :app` is green. On the emulator the app starts and all four tabs open. `$H/.revamp/bin/skill-check.py run-app` prints `ok`.

### P1-07 Test kit
Depends: P1-04, P1-05. Skills: write-tests. Tests: own.
**Goal** Tests of all later cards are short and alike.
**Owns** `core/testing/**`
**Read first** VG 14; `:core:testing` in RB; the interfaces of P1-04.
**Steps**
1. Copy `:core:testing` from RB: dispatcher rule, screenshot helper, `robolectric.properties`, and `FakeDepotRepository` as the model for step 3. Delete the sample fake when the new ones exist.
2. Builders with defaults for `Route`, `Product`, `Pick`, `PendingSubmission`, `AppSettings`: `testRoute(number = 140, ...)`.
3. One fake per repository interface: `FakeRouteRepository`, `FakePickingRepository`, `FakeStatisticsRepository`, `FakeTicketRepository`, `FakeSettingsRepository`, in the shape of `FakeDepotRepository`: data in a `MutableStateFlow` changed with `emit(...)`; for each suspend call a `var on<Call>: suspend (arguments) -> result` that answers success by default, so a test can fail a call or hold it open with a `CompletableDeferred`; a list or counter of the calls received. No mocking library in this module.
4. Keep RB's `ScreenshotTest` as it is: `capture(name, fontScale = 1f, layoutDirection = LayoutDirection.Ltr, content)` wraps the content in `EasyPickTheme` and writes `<name>_light.png` and `<name>_dark.png`. Large text and right to left are the caller's arguments. Keep `CHANGE_THRESHOLD = 0.0001f`: CI renders on another system, and a larger value hides a changed letter.
**Tests** One test per fake: it emits its start value, a replaced `on<Call>` decides the answer, a call is recorded.
**Done when** `verify.sh quick :core:testing` is green and `verify.sh gradle checkModuleDependencies` is green: only test configurations use this module.

### P1-08 Replace the history with one clean commit
Depends: P1-01, P1-02, P1-03, P1-04, P1-05, P1-06, P1-07, P1-09, P1-10, P1-11. Skills: none. Tests: none. Run by: orchestrator.
**Goal** `mohammed-uzair/easy-pick` is kept, and its branch history is one clean commit with today's files.
**Owns** the history of `main`, other branches and tags on GitHub, the folder `$H/../EasyPick-history-backup`
The owner approved exactly this on 2026-12-23, one time. It approves no other force push.
**Steps**
1. All wave 1 tasks are `done`, the main checkout is on `main`, clean and equal to `origin/main`, and CI on it is green.
2. Back up outside the repository: `git clone --mirror https://github.com/mohammed-uzair/easy-pick.git $H/../EasyPick-history-backup/easy-pick.git`, then `git -C $H/../EasyPick-history-backup/easy-pick.git bundle create ../easy-pick.bundle --all`.
   Check: `git -C $H/../EasyPick-history-backup/easy-pick.git bundle verify ../easy-pick.bundle` succeeds. Never push or share the backup.
3. Create a root commit with the tree of `main`, configured identity, no parent, no trailers: `git -C $H commit-tree 'main^{tree}' -m "Add Easy Pick as a multi-module Android app"`. Note its hash (`NEW`) and the current `origin/main` (`OLD`).
   Check: `git -C $H rev-parse NEW^{tree}` equals `git -C $H rev-parse main^{tree}`. `git -C $H log -1 --format=%B NEW` shows only the subject.
4. `$H/.revamp/bin/guard.sh tree` prints nothing.
5. Force push `main` only, once: `git -C $H push --force-with-lease=main:OLD origin NEW:refs/heads/main`.
   The pre-bash hook and the pre-push guard block this in an agent shell. Don't change the hook, `guard.sh`, `integrate.sh` or permission settings, and don't reword the command to get past them. If it is blocked, stop, report to the owner and give them the command with the real hashes to run in their own terminal.
6. After the push: `git -C $H update-ref refs/heads/main NEW OLD`, then `git -C $H fetch --prune origin`. Delete every other branch and tag on GitHub, if any (`git -C $H ls-remote --heads --tags origin` lists them). The local tag `legacy-2022` stays and is never pushed.
7. Verify: `gh api repos/mohammed-uzair/easy-pick/contributors --jq '.[].login'` lists only the owner (GitHub may take a day to recount), and `gh run list --branch main --limit 1` shows success for `NEW`.
8. Tell the owner: the pages of old pull requests still show old commits, and only GitHub Support can purge them.
**Done when** `main` on GitHub has one commit whose tree equals the one before, CI is green, contributors were checked and the owner was told.

### P1-09 Update the test-only Bouncy Castle
Depends: P1-01. Skills: none. Tests: none.
**Goal** Unit tests run on a Bouncy Castle without the known vulnerabilities of 1.86.
**Owns** `gradle/libs.versions.toml`, `build-logic/convention/src/main/kotlin/Extensions.kt`
**Read first** `Extensions.kt`; the `robolectric` entries of the version catalog.
**Steps**
1. Add version `bouncycastle = "1.87"` and library `bouncycastle-provider` (`org.bouncycastle:bcprov-jdk18on`) to the catalog.
2. In `configureAndroid`, add it as a dependency constraint of `implementation`, with a comment that Robolectric asks for an older version. `:core:testing` exports Robolectric from its main source set, so `testImplementation` alone would miss it. A constraint raises the version only where the library is already resolved and ships nothing.
3. Check: `verify.sh gradle :core:testing:dependencyInsight --configuration debugUnitTestRuntimeClasspath --dependency bcprov` shows 1.87; the same for every other module with Robolectric tests.
4. Check: `:app:dependencyInsight --configuration releaseRuntimeClasspath --dependency bcprov` finds nothing.
**Tests** None; the existing tests run on the new version.
**Done when** Every module classpath that has `bcprov-jdk18on` through Robolectric resolves 1.87 or newer (the Android lint tool brings its own and is not part of this card), no runtime classpath of the app has it, and `verify.sh full` is green.

### P1-10 Describe the project without history in the README
Depends: P1-02. Skills: none. Tests: none.
**Goal** The README describes the app as it is. No public text mentions an earlier version, a revamp or a rebuild (owner decision).
**Owns** `README.md`
**Read first** `README.md`; `state/decisions.md`, "Public wording".
**Steps**
1. Delete the paragraph about the first version and the rebuild.
2. Start the status paragraph with "**Status.** In development." and keep its facts.
3. Check: `git grep -niE 'rebuil|revamp|2020|first version|legacy' -- . ':!.claude' ':!.revamp' ':!.gitignore'` prints nothing.
**Tests** None.
**Done when** The check is empty and the status still says what is not built yet.

### P1-11 Lock dependency versions
Depends: P1-03, P1-06, P1-07, P1-09. Skills: none. Tests: none.
**Goal** Every resolved version is in a committed lock file, a stale file fails CI, and one command rewrites them all.
**Owns** `build.gradle.kts`, `settings.gradle.kts`, `build-logic/settings.gradle.kts`, `build-logic/convention/build.gradle.kts`, `build-logic/convention/src/**`, `config/check-locks.sh`, `.github/workflows/ci.yml`, `README.md` (Development section), every `*.lockfile`, `.revamp/bin/verify.sh`, `.claude/CLAUDE.md`, `.claude/skills/{update-dependencies,build-feature,build-data-layer,write-tests,run-wave}/SKILL.md`
**Read first** https://docs.gradle.org/current/userguide/dependency_locking.html; `QualityConventionPlugin.kt`; `ci.yml`; `verify.sh`.
The harness files under `.claude/` and `.revamp/` are edited in `$H` by the main session, not in the worktree.
**Steps**
1. Lock every project configuration: `dependencyLocking { lockAllConfigurations() }` for all projects of the app build and of `build-logic`.
2. Lock the plugin classpaths, which step 1 does not cover: `buildscript { configurations.classpath { resolutionStrategy.activateDependencyLocking() } }` at the top of the root build file (writes `buildscript-gradle.lockfile`), of `build-logic/convention/build.gradle.kts`, and in both settings files (expected `settings-gradle.lockfile`; the Gradle page does not describe it, so check that it appears and report if it does not).
   Approved change after review: no `buildscript` block in the two settings files. The version catalog's resolution replaces that classpath in `settings-gradle.lockfile` (Gradle 9.9.4), so the blocks locked nothing; the file is still written without them.
3. Register a task `resolveAndLockAll` in every project: not compatible with the configuration cache, resolves `incoming.resolutionResult.allDependencies` of every resolvable configuration, and fails on any unresolved dependency. Register a root task `lockDependencies` that depends on all of them, `build-logic` included (`gradle.includedBuild("build-logic")`).
4. Generate: `verify.sh gradle lockDependencies --write-locks`. Commit every lock file. Check: each module with dependencies and `build-logic/convention` has a `gradle.lockfile`, the root has `buildscript-gradle.lockfile`.
5. `config/check-locks.sh`: record the content of all `*.lockfile` files (tracked or not), run `./gradlew lockDependencies --write-locks`, and exit 1 with the changed file names and the regenerate command if anything differs.
6. CI: run the script after `qualityFull`. `permissions` stays `contents: read`; CI never commits. `verify.sh full` runs the same script.
7. Proofs, each undone afterwards, failing lines pasted into the final message: change a version in the catalog; add a dependency to one module; remove one; change a dependency of `build-logic`. The script fails each time.
8. Check that a run without `google-services.json` and one with it give the same lock files. A difference would fail CI on forks and Dependabot: report it.
9. README, Development: the regenerate command `./gradlew lockDependencies --write-locks`.
10. `.claude/CLAUDE.md`: a code rule "A change of dependencies or versions ends with `verify.sh gradle lockDependencies --write-locks`; the changed lock files are committed with it and count as owned by the card. After a rebase conflict in a lock file, regenerate it; never merge by hand." Add one line that says the same to `build-feature`, `build-data-layer` and `write-tests`. In `run-wave`: lock files do not count as overlapping "Owns" lists.
11. `update-dependencies`: after the check-out, if `config/check-locks.sh` fails, commit the rewritten files on the pull request branch as `Refresh dependency lock files` and push. Say why: Dependabot rewrites only `gradle.lockfile` files, not the `buildscript` and `settings` ones or those of `build-logic` when the catalog changes, and it keeps the old file without failing when its Gradle run fails.
**Tests** The proofs of step 7.
**Done when** `verify.sh full` is green, running the script twice on a clean checkout changes nothing, and CI is green. If `guard.sh tree` blocks a lock file line, stop and report it.

### Demo check for wave 1
1. The app starts from a cold start with the splash screen and no crash.
2. Home, Routes, Statistics and Settings open and show the placeholder.
3. Rotation keeps the selected tab. Dark theme changes the colours.
4. Back on Statistics returns to Home, back on Home leaves the app.
