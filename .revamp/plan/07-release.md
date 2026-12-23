# Wave 6 - Production and showcase

Batches: A = P6-01, P6-03. B = P6-02. C = P6-04, then P6-06. D = P6-05.
Needs the owner: P6-04 (Google account), P6-06 (Aikido account; the Mixpanel account and project are done), a new signing key for P6-01, and a last look at the README.

### P6-01 Release build
Depends: P5-05. Skills: none. Tests: own.
**Goal** A small, signed, minified release anyone can build.
**Owns** `app/build.gradle.kts`, `app/*.pro`, `.github/workflows/release.yml`, `version.properties`
**Steps**
1. R8 full mode with resource shrinking. Keep rules only with a comment that names the reason.
2. Version from `version.properties`; version code computed as major * 10000 + minor * 100 + patch.
3. Signing from environment variables `SIGNING_STORE_FILE`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`; debug key when they are missing.
4. Release workflow on a `v*` tag: `google-services.json` and the Mixpanel token from secrets as in `ci.yml`, full verification, signed bundle and demo APK, GitHub release with notes from the commit list, checksums.
5. Data extraction rules exclude the database and settings.
**Tests** `verify.sh gradle :app:assembleDemoRelease`, install it, open each screen once.
**Done when** The minified demo APK runs through claim, pick and submit.

### P6-02 Performance
Depends: P6-01. Skills: none. Tests: own.
**Goal** Fast start and smooth lists, measured.
**Owns** `baselineprofile/**`, `app/src/*/generated/baselineProfiles/**`
**Steps**
1. Generate a baseline profile: start, open Routes, scroll, claim, open the pick sheet.
2. Macrobenchmarks for cold start and list scrolling, with and without the profile.
3. Compose compiler reports: no unstable parameters on list rows.
**Done when** The numbers before and after are in `$H/.revamp/state/performance.md` for the README.

### P6-03 End-to-end test
Depends: P5-05. Skills: write-tests. Tests: own.
**Goal** One journey that proves the app works.
**Owns** `app/src/androidTest/**`, `.github/workflows/device-tests.yml`
**Steps**
1. Demo flavor, no delay: start, skip onboarding, open Routes, claim 140, pick 3 products, finish, see "Partially served".
2. Same journey offline: finish without network, see "Waiting to sync", go online, see the new status.
3. Weekly and manual workflow on an emulator.
**Done when** Both journeys pass 5 times in a row.

### P6-04 Connect Firebase
Depends: P2-06, P6-01. Skills: none. Tests: none. Run by: main session following `runbook-firebase.md`.
**Goal** Analytics and crash reports arrive in the owner's project.
**Done when** `AppOpened` shows in DebugView and a test crash shows in Crashlytics. CI builds with the secret, and without it.

### P6-06 Connect Mixpanel and Aikido
Depends: P1-01, P2-06, P6-04. Skills: none. Tests: none. Run by: main session following `runbook-mixpanel-aikido.md`.
**Goal** Mixpanel receives the same events, and Aikido scans the repository. Both stay free and optional.
**Owns** accounts and repository secrets, `decisions.md`; no app code
**Steps**
1. Part A of the runbook. Done: Mixpanel account and project "EasyPick" (EU), token in `$H/.revamp/secrets/mixpanel.properties`, read as `MIXPANEL_TOKEN` (Gradle property or environment variable). Open: session replay and autocapture check, CI secret, live-view check.
2. Part B: Aikido on the free Developer plan. Only after the old code is out of the branch history (P1-08).
3. Look at Aikido's first results. A real finding becomes a card in `99-manual.md`.
**Done when** With consent, `AppOpened` shows in Mixpanel's live view; without consent nothing arrives. The Aikido scan of `easy-pick` has finished and its open findings are listed for the owner. A build without the token is still green.

### P6-05 README and repository page
Depends: P6-01, P6-02, P6-03, P6-04, P6-06. Skills: none. Tests: none. Run by: main session.
**Goal** A recruiter understands the project in one minute.
**Owns** `README.md`, `docs/**`, `CONTRIBUTING.md`
**Steps**
1. New screenshots (light, dark, tablet, Arabic) and one short recording of picking a route. No old mockups.
2. README: what it is, recording, try it in one command, module diagram, five decisions with their reason, testing, performance numbers, before and after 2020.
3. `docs/architecture.md` and one short decision record per major choice.
4. Repository description, topics, website link, social preview.
**Done when** `git clone` plus the one command from the README gives a running demo on a clean machine. `guard.sh text` passes on every page.

### Demo check for wave 6
1. The minified demo APK runs through claim, pick, submit, scan and statistics.
2. Consent off: no event leaves. Consent on: `AppOpened` arrives in both services.
3. A clean clone starts with the one command from the README.
