# Wave 5 - Devices, languages, accessibility

Batches: A = P5-01, P5-03. B = P5-02. C = P5-04. D = P5-05.
Needs the owner: nothing.

### P5-01 Scanner
Depends: P3-03. Skills: build-feature, write-tests. Tests: own.
**Goal** Read a barcode with the camera behind an interface that tests can replace.
**Owns** `core/scanner/**`
**Read first** FS 8 (rebuild list). Write it new; don't open the old sample code.
**Steps**
1. `BarcodeReader` turns camera frames into `Flow<ScannedCode>`. CameraX for preview and analysis, ML Kit for decoding, formats EAN-13, EAN-8, Code 128, QR.
2. `ScannerScreen(onResult, onClose)`: preview, frame overlay with a cut-out, hint text, torch, close. A code counts when it is inside the frame in 2 frames in a row. It is delivered once.
3. Permission states: explain, ask, denied with a link to system settings, no camera on the device.
4. The camera is released when the screen stops.
5. `ScannerNavigation.kt` installs the entry for `ScannerKey`. It sends the text through the result bus with `purpose.resultKey` and goes back. Add `:core:navigation` and the `navigation3` bundle to this module's build file.
**Tests** Frame matching and the two-frame rule as pure functions, each permission state as a screenshot, one result for repeated frames.
**Done when** The manifest has `CAMERA` with `required="false"` for the feature.

### P5-02 Scan and voice in the lists
**Found while building P5-01** (check on the emulator in P5-02, once the scanner can be opened)
- Preview and overlay line up in portrait and landscape; the cut-out matches what counts; all four formats decode.
- Permission ask, deny, settings and return; camera indicator off after close or background.
- Torch after background needs a real phone: list it for the owner.
- Later: a dismissed first permission dialog shows "denied"; a camera error reads as "no camera" with no retry.
Depends: P5-01, P5-03, P4-02. Skills: build-feature, write-tests. Tests: own.
**Goal** Find routes and products without typing.
**Owns** `feature/routes/**`, `feature/picking/**`
**Read first** FS 5.7 (voice, barcode), 7.1, 8 (routes and products lines).
**Steps**
1. Scan button in both search fields. It opens `ScannerKey`; the screen receives the text once with `ResultEffect` and its own result key.
2. Routes: exactly one match opens the claim dialog, otherwise the text goes to the search field. Products: a known barcode opens the pick sheet; an unknown one gives negative feedback and a message.
3. Microphone button with the system speech dialog; hidden when no speech service exists. "start serving 140" opens the claim dialog of route 140. Without a number, show a hint. Everything else is search text.
**Tests** Command parsing (with number, without, other words, digits spoken with spaces), scan result cases, delivery once.
**Done when** Bugs B8 and B17 have tests.

### P5-03 Large screens
Depends: P4-02, P4-03, P4-05, P4-06. Skills: build-feature. Tests: own.
**Goal** Warehouse tablets show the list and the pick panel side by side.
**Owns** `app/**`, `core/navigation/**`, `feature/picking/**/*Navigation.kt`
**Read first** Skill `build-feature` (scenes); FS 13 last line.
**Steps**
1. List and detail scene for Products and Pick on expanded width; bottom sheet on compact width.
2. The bar already becomes a rail on wider windows (P1-06). Show it in the screenshots.
   Delete `PlaceholderEntry.kt` and its text; an unknown key is an error again. Until P5-02 nothing opens `ScannerKey`.
3. No orientation lock. State survives rotation and resizing.
**Tests** Screenshots at phone, foldable and tablet sizes. Resizing keeps the entered quantity.
**Done when** The same back stack drives all sizes.

### P5-04 English and Arabic
Depends: P5-02, P5-03, P4-05, P4-06. Skills: build-feature. Tests: own.
**Goal** English is the default, Arabic is complete and works right to left. No other language.
**Owns** `**/res/values/strings.xml`, `**/res/values-ar/strings.xml`, `app/src/main/res/xml/**`, `app/build.gradle.kts` (locale config only)
**Read first** FS 11.
**Steps**
1. Collect the English texts. Same wording for the same action everywhere. Plurals for all counts.
2. Write a glossary first and use it for every text: crate, piece, route, depot, fresh load, pick. Then translate every key to Arabic, with all six Arabic plural forms. Don't reuse the old Arabic file: it has wrong words.
3. Every route and product in `mock-api/` already has `nameArabic`. The app shows it when the app language is Arabic, else the English name.
4. Generated locale config with `en` and `ar`, and the per-app language setting.
5. Numbers and dates through the locale.
**Tests** Lint `MissingTranslation` and `ExtraTranslation` are errors. Screenshots of Routes, Products and Pick in Arabic.
**Done when** Only `values` and `values-ar` exist. No key is missing. Changing the language keeps the current screen and its input.

### P5-05 Accessibility pass
Depends: P5-04. Skills: build-feature, write-tests. Tests: own.
**Goal** The app works with TalkBack, large text and a keyboard.
**Owns** `feature/**`, `core/ui/**`, `core/designsystem/**`
**Steps**
1. Accessibility checks on in all UI tests. Fix every finding.
2. Rows are one node with a full description. Dialogs announce their title. Changes of status are announced politely.
3. Font scale 2.0 without cut text on Routes, Products, Pick, Settings.
4. Extend the contrast test of P1-05: icons and outlines at least 3.0.
**Tests** As above.
**Done when** The contrast test covers light and dark.

### Demo check for wave 5
1. The scanner asks for the camera, handles "denied", and closes cleanly.
2. On a tablet the product list and the pick panel are side by side.
3. Arabic: Routes, Products and Pick run right to left, with no English text left.
4. Font scale 2.0 cuts no text. TalkBack reads a route row as one sentence.
