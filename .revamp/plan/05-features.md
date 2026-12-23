# Wave 4 - Features

Copy the shape of `:feature:routes`. Batches: A = P4-01, P4-03, P4-04. B = P4-02, P4-05, P4-06.
Needs the owner: nothing.

### P4-01 Product list
Depends: P3-03. Skills: build-feature, write-tests. Tests: own.
**Goal** The picker sees what to load for one route and finishes or discards it.
**Owns** `feature/picking/**` except `feature/picking/**/pick/**`
**Read first** FS 5.8 (rebuild rules, verdict), 6.1 to 6.3; DS 13.2 (route status on submit), DS 15.5.
**Steps**
1. `ProductsKey(routeNumber)`. The ViewModel gets the number through assisted injection. State belongs to one route.
2. State: products with their pick, `pickedCount`, `totalCount`, query, filter, `isRefreshing`, `error`, `dialog`. Counts come from the full list.
3. Row: status chip, number, name, and three labelled values: Truck, Fresh, Total.
4. Header: route name, linear progress, "57 of 63 picked".
5. Tap opens `PickKey(routeNumber, productNumber)`. Submitting a search with exactly one result opens that product.
6. A route whose submission is `FAILED` shows "Try again" (calls `submit`, which claims again when the lock was lost) and "Discard". "Finish route": nothing picked shows an information dialog; open items ask "6 items are still open. Finish anyway?"; then `submit` and return to Routes with one message.
7. Back with unsent picks (`Pick.sent` is false) asks: Keep picks and leave, Discard, Cancel. Discard works offline and leaves sent picks.
8. The visible order of product numbers reaches the pick sheet through `VisibleProductOrder`, an `@ActivityRetainedScoped` class in this module that maps a route number to a list of product numbers. Not through navigation arguments.
**Tests** ViewModel: counts, filter keeps picks, search single result, finish with none, some and all picked, back dialog, discard offline. Screenshots as in P3-02.
**Done when** Bugs B4 and B10 to B14 and B16 each have a test.

### P4-02 Pick sheet
**Found while building P2-05** (handle and test in P4-02)
- The pick sheet never passes negative crates or pieces: `savePick` rejects them.

Depends: P4-01. Skills: build-feature, write-tests. Tests: own.
**Goal** The fastest possible entry of crates and pieces, by touch, keyboard or scanner gun. This is the showcase of the app.
**Owns** `feature/picking/**/pick/**`
**Read first** FS 5.9 (all), 6.4; DS 12.1 (test vectors), 13.2.
**Names in the code** `Quantity.normalised(unitsPerCrate)` returns `NormalisedQuantity` (`Valid` or `InvalidUnitsPerCrate`); `PickingRepository.products(routeNumber)` and `savePick(routeNumber, productNumber, quantity)`; `FeedbackPlayer.positive()`; `VisibleProductOrder` (`visibleOrder[routeNumber]`, empty after process death); `BottomSheetSceneStrategy.bottomSheet()`; assisted injection as in `ProductsNavigation.kt`. `QuantityStepper` does not exist yet.
**Steps**
1. Bottom sheet destination for `PickKey`, installed by its own `PickNavigation.kt`. It shows number, name, status, units per crate, truck and fresh values, target.
2. `QuantityStepper` for crates and pieces: minus, digits field (at most 4 digits), plus, 56 dp targets, long press repeats.
3. Live line: "4 crates, 15 pieces = 175 units", normalised by the domain function.
4. Buttons: "Confirm and next" (primary), "Skip", "Previous". After the last product the sheet closes.
5. Hardware keys: Enter in crates moves to pieces, Enter in pieces confirms, Up and Down change the product without saving. Pieces has the initial focus with its text selected.
6. Reopening a product shows the saved quantity.
7. Units per crate of 0 or less: show a warning, keep the pieces, block conversion.
8. Positive feedback on confirm.
**Tests** All vectors of DS 12.1 and FS 6.4 through the ViewModel; next and previous follow the visible, filtered order; last product closes; saved values come back; key events in a UI test.
**Done when** A whole route can be picked with Enter and digits alone, shown by a UI test over 3 products.

### P4-03 Statistics
Depends: P3-03. Skills: build-feature, write-tests. Tests: own.
**Goal** Show the paper saved in a chart drawn with Compose.
**Owns** `feature/statistics/**`
**Read first** FS 5.11; DS 12.2, 14.2 (papers saved).
**Steps**
1. Range chips: 7, 30 (default), 90 days, Custom. Custom opens the Material date range picker; future days are disabled, at most 366 days. Chips send `StatisticsRange.LastDays`, which counts back from the newest date in the data (architecture 7); Custom sends `Between`.
2. Header: total with the locale's grouping, label "Sheets of paper saved".
3. `LineChart` on `Canvas`: smooth line, area fill, 4 date labels, 3 value labels, a marker with value and date on tap and drag. Colours from tokens. No chart library.
4. For screen readers the chart is one node with a summary: total, highest day, lowest day.
5. States: loading placeholder, empty, error with Retry. A new range keeps the old chart until data arrives.
**Tests** The range each chip and Custom sends, chart scaling as pure functions (single day, all equal values, zero), ViewModel states, screenshots.
**Done when** Bug B15 has a test. Point positions are computed outside the draw scope.

### P4-04 Settings
Depends: P3-03. Skills: build-feature, write-tests. Tests: own.
**Goal** One place for work setup, appearance and information.
**Owns** `feature/settings/**`
**Read first** FS 5.5 and 5.6 (verdict and FIX rules), 5.12 (verdict).
**Steps**
1. Work setup: sales date (today plus or minus 2 days, other days disabled), depot code (1 to 6 digits, error under the field; only `101` has data), route group. Changing depot or date with unsent picks asks first.
2. Appearance: theme (System by default, Light, Dark), language (System, English, Arabic; applied with `AppCompatDelegate.setApplicationLocales`).
3. Behaviour: sounds, analytics consent with one sentence of explanation.
4. About: version, link to the repository, "Report a problem" (opens `TicketKey`), licences (`LicencesKey`, a list written by hand from the version catalog), component catalogue (`ComponentCatalogueKey`).
5. Every change applies at once and never leaves the screen.
**Tests** Validation, date limits, warning with unsent picks.
**Done when** Theme changes without an activity restart.

### P4-05 Home and onboarding
Depends: P4-04, P3-03. Skills: build-feature, write-tests. Tests: own.
**Goal** A calm start: what is my day, and continue where I left off.
**Owns** `feature/home/**`, `feature/onboarding/**`, `app/src/main/kotlin/**/{MainActivity,EasyPickApp}.kt`, `app/src/test/**`
**Read first** FS 5.1, 5.2, 5.4 (verdicts), 3.2.
**Names in the code** `HomeKey`, `OnboardingKey`; `AppSettings.onboardingCompleted` and `SettingsRepository.setOnboardingCompleted`; `RouteLock.HELD_BY_ME`; `PickingRepository.pendingSubmissions`; `placeholderEntry` in `:app` stands in for destinations without a feature.
**Steps**
1. Onboarding: 4 pages (find routes fast, scan, pick offline, save paper) with indicator, Next, Skip, Done. Drawn with vector illustrations. Shown once, then removed from the back stack.
2. Home: depot and date, progress of served routes, "Continue route 140" card when this device holds a lock, a "Waiting to sync" card when submissions are pending, shortcuts to Routes, Statistics, Settings.
3. While onboarding is not completed, `EasyPickApp` shows a separate `NavDisplay` with only `OnboardingKey` instead of the shell. Completing it writes the setting, and the shell with Home takes its place. The splash screen stays until settings are read. The theme setting is applied here too.
**Tests** Start destination, continue card appears and disappears, back from Home leaves the app.
**Done when** Bug B9 has a test.

### P4-06 Tickets
Depends: P3-03. Skills: build-feature, write-tests. Tests: own.
**Goal** Report a problem with text and pictures.
**Owns** `feature/tickets/**`
**Read first** FS 5.13; DS 14.2 (tickets).
**Steps**
1. Type chips (Bug default, Crash, UI issue, Feature, Feedback), text field with counter (at most 1000), photo picker (images, at most 6), thumbnails with remove.
2. Send is enabled with non-blank text. Progress is shown in the button. Success shows the ticket number and goes back once. Failure keeps the input and offers Retry.
3. Input survives rotation and process death.
**Tests** Validation, 6 file limit, success once, failure keeps input, saved state.
**Done when** No storage permission is declared.

### Demo check for wave 4
1. First start shows onboarding once, then Home.
2. Claim route 140, pick three products with Enter and digits only, finish it, see "Partially served".
3. Airplane mode: finishing a picked route shows "Waiting to sync". Back online: it syncs, and a refresh keeps the new status.
4. Statistics shows 7, 30 and 90 days. The marker follows a drag.
5. Theme and sounds change at once. A ticket with one picture shows its number.
