# Wave 6 - Production and showcase

Batches: A = P6-01, P6-03. B = P6-02. C = P6-04, then P6-06. D = P6-05. E = P6-07, alone and last.
Needs the owner: P6-04 (Google account), P6-06 (Aikido account; the Mixpanel account and project are done), a new signing key for P6-01, and a last look at the README.

### P6-01 Release build
**Found while building P2-06** (handle in P6-01 and P6-04)
- `AppOpened` sent before stored consent is read goes only to the log: whoever sends it waits for consent.
- The `Application` injects the tracker, so the stored consent choice reaches the SDKs on every launch.
- A withdrawn consent may stop automatic crash capture only from the next launch; consider `deleteUnsentReports` so cached reports are not sent after a later opt-in.
- Check the merged release manifest for the AD_ID permission and remove it.

Depends: P5-05. Skills: none. Tests: own.
**Goal** A small, signed, minified release anyone can build.
**Owns** `app/build.gradle.kts`, `app/*.pro`, `.github/workflows/release.yml`, `version.properties`
**Steps**
1. R8 full mode with resource shrinking. Keep rules only with a comment that names the reason.
2. Version from `version.properties`; version code computed as major * 10000 + minor * 100 + patch.
3. Signing from environment variables `SIGNING_STORE_FILE`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`; debug key when they are missing.
4. Release workflow on a `v*` tag: `google-services.json` and the Mixpanel token from secrets as in `ci.yml`, full verification, signed bundle and APK, GitHub release with notes from the commit list, checksums.
5. Data extraction rules exclude the database and settings.
**Tests** `verify.sh gradle :app:assembleRelease`, install it, open each screen once.
**Done when** The minified release APK runs through claim, pick and submit.

### P6-02 Performance
Depends: P6-01. Skills: none. Tests: own.
**Goal** Fast start and smooth lists, measured.
**Owns** `baselineprofile/**`, `app/src/release/generated/baselineProfiles/**`
**Steps**
1. Generate a baseline profile: start, open Routes, scroll, claim, open the pick sheet.
2. Macrobenchmarks for cold start and list scrolling, with and without the profile.
3. Compose compiler reports: no unstable parameters on list rows.
**Done when** The numbers before and after are in `$H/.revamp/state/performance.md` for the README.

### P6-03 End-to-end test
Depends: P5-05. Skills: write-tests. Tests: own.
**Goal** One journey that proves the app works.
**Owns** `app/src/androidTest/**`, `app/src/debug/**`, `app/build.gradle.kts` (test setup only), `.github/workflows/device-tests.yml`
**Steps**
1. Replace `BaseUrlModule` in the test with a MockWebServer that serves the files of `mock-api/v1/`, so no test needs GitHub. Allow cleartext to `localhost` in the debug build only. Journey: start, skip onboarding, open Routes, claim 140, pick 3 products, finish, see "Partially served".
2. Same journey offline: the server drops connections before finishing, see "Waiting to sync", let it answer again, run the work with `WorkManagerTestInitHelper`, see the new status.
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

### P6-08 SonarQube Cloud
Depends: P1-11. Skills: none. Tests: none. Owner request; runs early, next to P3-02.
**Goal** SonarQube Cloud analyses `easy-pick` in CI with test coverage, and every build stays green without an account.
**Owns** `gradle/libs.versions.toml`, root `build.gradle.kts`, `build-logic/**` if needed, `.github/workflows/ci.yml`, lock files, the README Development section
**Steps**
1. Check the current SonarQube Cloud docs for the Gradle plugin version, properties and free plan. Add the plugin through the version catalog.
2. Organisation `mohammed-uzair`, project key `mohammed-uzair_easy-pick`, host `https://sonarcloud.io`, coverage from the Kover XML report. Confirm the Kover path by generating it.
3. CI: a step or job that runs the analysis on pushes to `main` only, and only when the `SONAR_TOKEN` secret exists. No token in any file; `permissions` stay `contents: read`; actions pinned as the others are.
4. Update lock files with `verify.sh gradle lockDependencies --write-locks`.
**Done when** `verify.sh full` is green without a token, `verify.sh gradle :sonar --dry-run` resolves, and the workflow skips the analysis without the secret.

### P6-09 Fix the SonarQube findings
Depends: P6-08. Skills: none. Tests: own. Owner request; runs early. Its dependency is only the dashboard, not the P6-08 commit.
**Goal** The 21 open findings on `mohammed-uzair_easy-pick` (public API `https://sonarcloud.io/api/issues/search?componentKeys=mohammed-uzair_easy-pick&branch=main&resolved=false&ps=100`) are fixed in code.
**Owns** the files the findings name, their tests, and the app manifest
**Steps**
1. Security: cleartext traffic off (`xml:S5332`); the database and settings are not backed up (`xml:S6358`).
2. Code: reduce the complexity of `DefaultSettingsRepository` without changing behaviour; remove the useless elvis; constants in `ModuleRules.kt`.
3. `kotlin:S6517`: use `fun interface` only where it is safe (never for Retrofit or Hilt-generated shapes it would break). List any left, with the reason; no suppressions and no rule switched off.
**Done when** `verify.sh full` is green and each finding is fixed or listed with a reason.

### P6-05 README and repository page
Depends: P6-01, P6-02, P6-03, P6-04, P6-06. Skills: none. Tests: none. Run by: main session.
**Goal** A recruiter understands the project in one minute.
**Owns** `README.md`, `docs/**`, `CONTRIBUTING.md`
**Steps**
1. New screenshots (light, dark, tablet, Arabic) and one short recording of picking a route. No old mockups.
2. README: what it is, recording, try it in one command, module diagram, five decisions with their reason, testing, performance numbers. Describe the app as it is: nothing about an earlier version, a revamp or a rebuild (`state/decisions.md`, "Public wording").
3. `docs/architecture.md` and one short decision record per major choice.
4. Repository description, topics, website link, social preview.
**Done when** `git clone` plus the one command from the README gives a running app with sample data on a clean machine. `guard.sh text` passes on every page.

### P6-07 Remove the planning folder
Depends: every other card, P9 cards included. Skills: none. Tests: none. Run by: main session, not through `run-wave`: it removes the harness it would run on.
**Goal** `.revamp` is gone from the repository and the disk, what stays works without it, and the branch history is one clean commit with no old account name, assistant name or revamp wording.
**Owns** `.revamp/**`, `.claude/**`, `.gitignore`, `.git/hooks/{commit-msg,pre-commit,pre-push}`, `.git/info/exclude`, `$H-worktrees`, the history of `main`, other branches and tags on GitHub, the folder `$H/../EasyPick-history-backup`
The owner approved this second history rewrite (`state/decisions.md`). It approves one force push, run by the owner.
**Steps**
1. All other cards are `done`, `main` is clean and equal to `origin/main`, CI is green, and no task worktree is left.
2. The git hooks run `.revamp/bin/guard.sh`: without it every commit fails. Ask the owner whether to keep the checks. Keep: move `guard.sh` and its config to `.claude/bin/`, the private patterns to an untracked file under `.claude/` that `.gitignore` lists, and point the hooks there. Drop: delete the three hooks.
3. Move what later work still needs into `.claude/`: the build script (`verify.sh`, with the JDK choice) to `.claude/bin/`, and any plan or research fact that `CLAUDE.md` or a kept skill points to, rewritten briefly in `.claude/`.
4. Keep the skills `build-feature`, `build-data-layer`, `write-tests` and `update-dependencies`. Delete the skills and agents that only served the planned work (`run-wave`, `review-task`, `show-status`, `refactor`, and the agents that read cards).
5. Fix `CLAUDE.md`, the kept skills, `settings.json` (script permissions, extra directories) and the hook script: no path into `.revamp`, no card or wave, no wording about a revamp, rebuild or earlier version.
6. Remove the `.revamp/` lines from `.gitignore`. Keep ignoring whatever step 2 keeps untracked.
7. List the local-only files (`.revamp/secrets/`, `.revamp/local/`, `.revamp/drafts/`, other untracked files under `.revamp`, `$H-worktrees`, the tag `legacy-2022`, `$H/../EasyPick-history-backup`). Ask the owner which to move elsewhere and which to delete. Delete nothing on this list without a yes, and delete only in step 16. Never print secret values. Check first that release and CI secrets exist outside `.revamp`.
8. Copy this card and the private patterns (`.revamp/local/guard-patterns.sh`) to `$H/../EasyPick-history-backup/`: the next step removes them, and steps 10 to 15 need them.
9. Remove the harness from the repository: `git rm -r .revamp`, and `git rm -r --cached .claude` (and `CLAUDE.md` if tracked), which stay on disk. List them in `.git/info/exclude`, not in `.gitignore`, so no public file names them. Commit as `Remove development planning files`, run the full build with the moved script, push. CI is green.
10. Back up outside the repository: `git clone --mirror https://github.com/mohammed-uzair/easy-pick.git $H/../EasyPick-history-backup/easy-pick-final.git`, then `git -C $H/../EasyPick-history-backup/easy-pick-final.git bundle create ../easy-pick-final.bundle --all`.
    Check: `git -C $H/../EasyPick-history-backup/easy-pick-final.git bundle verify ../easy-pick-final.bundle` succeeds. Never push or share the backup.
11. Create a root commit with the tree of `main`, configured identity, no parent, no trailers: `git -C $H commit-tree 'main^{tree}' -m "Add Easy Pick as a multi-module Android app"`. Note its hash (`NEW`) and the current `origin/main` (`OLD`).
    Check: `git -C $H rev-parse NEW^{tree}` equals `git -C $H rev-parse main^{tree}`. `git -C $H log -1 --format=%B NEW` shows only the subject.
12. Check `NEW` before it is pushed. With `RE='claude|anthropic|co-authored-by|revamp|rebuil|2020|first version|legacy'` plus the private and former brand names of the saved patterns: `git -C $H grep -niE "$RE" NEW`, `git -C $H ls-tree -r --name-only NEW | grep -iE "$RE"` and `git -C $H log --format='%an %ae %cn %ce %B' NEW | grep -iE "$RE"` all print nothing. A hit that is not what the pattern is meant for (a number, third-party text) goes to the owner; any other is fixed on `main` first, then repeat from step 11.
13. The owner runs the force push from their own terminal, with the real hashes: `git -C $H push --force-with-lease=main:OLD origin NEW:refs/heads/main`. Agents are blocked from it: don't try it, don't reword it, and don't change hooks or permission settings. Give the owner the command and wait.
14. After the push: `git -C $H update-ref refs/heads/main NEW OLD`, then `git -C $H fetch --prune origin`. Delete every other branch and tag on GitHub, if any (`git -C $H ls-remote --heads --tags origin` lists them; close open Dependabot pull requests first). Local tags and backups are never pushed.
15. Verify: `gh api repos/mohammed-uzair/easy-pick/commits --jq length` prints 1, `gh api repos/mohammed-uzair/easy-pick/contributors --jq '.[].login'` lists only the owner (GitHub may take a day to recount), and `gh run list --branch main --limit 1` shows success for `NEW`.
16. Delete what the owner confirmed in step 7, the rest of `.revamp` and the copies of step 8 included. Tell the owner: old pull request pages and direct commit links still show old commits, and only GitHub Support can purge them.
**Done when** `test ! -e .revamp` succeeds, `main` on GitHub has one commit, the checks of step 12 print nothing, a test commit passes the remaining hooks, and CI is green.

### Demo check for wave 6
1. The minified release APK runs through claim, pick, submit, scan and statistics.
2. Consent off: no event leaves. Consent on: `AppOpened` arrives in both services.
3. A clean clone starts with the one command from the README.
