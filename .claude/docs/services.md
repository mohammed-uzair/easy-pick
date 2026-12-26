# Services and releases

Every service is optional for a build. Project ids, account names and tokens are never written into a tracked file.

## Server (Northflank)
| Service | Deploys |
|---|---|
| `api-staging` | Each push to `main` of `easy-pick-backend`, by itself |
| `api` (production) | A build chosen by hand |

Both use one PostgreSQL addon with a schema each.
- **Promote**: test the backend locally, push, run its `scripts/smoke.sh <base url>` against staging, select that build for `api`, run the smoke test against production. Its README has the steps.
- **Roll back**: select the previous build for `api`. An older build doesn't undo database changes: read the migrations in between first.
- Order for a change of both: server first, and it must still serve the released app; then the app.
- Look, don't touch: use the Northflank tools (`get_deployment_status`, `get_runtime_logs`, `diagnose`). A promotion needs the owner's yes.

### Working on the server
The code is in the private repository `easy-pick-backend`. It is the only project outside this one that may be opened.
- **Who**: the main session, and an agent whose ticket says that the work is in that repository. Everybody else reads the contract in `.claude/docs/data-and-sync.md`.
- **Where**: the checkout is a sibling of the main checkout, `$H/../easy-pick-backend`, its ticket worktrees are in `$H/../easy-pick-backend-worktrees`. Not there: ask the owner, don't clone it.
- **Never open** its configuration, key and token files: `.env*`, local properties, key stores, anything that holds a value for a real server. Name a missing setting, never its value.
- Tickets, branches, reviews and merges work as here. `worktree.sh` and `verify.sh` are only for the app: use `git worktree add --no-track`, and the main session runs that repository's own `./gradlew check`. It has no CI, so that run on the reviewed commit takes the place of the green checks.
- It is private and this repository is public: nothing is copied from it into a page, commit or pull request here.

## GitHub
| Workflow | When | Fails on |
|---|---|---|
| `.github/workflows/ci.yml` | Pull requests, `main` | `qualityFull`, stale lock files, system time, a fake server |
| `.github/workflows/device-tests.yml` | Pull requests, `main` | Device journeys (`:app:ciApi37DebugAndroidTest`) |
| `.github/workflows/test-lab.yml` | Sundays, by hand | The same on Firebase Test Lab. GitHub switches the schedule off after 60 days without activity |
| `.github/workflows/release.yml` | Tag `v*` | See below |

Secrets: `GOOGLE_SERVICES_JSON`, `MIXPANEL_TOKEN`, `SIGNING_KEYSTORE`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`. Variables: `TEST_LAB_PROJECT_ID`, `TEST_LAB_WIF_PROVIDER`, `TEST_LAB_SERVICE_ACCOUNT`. Check which exist with `gh secret list` and `gh variable list`; the owner sets the values.

SonarQube Cloud analyses pushes to `main` and needs no stored token. Aikido scans every three days. Dependabot opens its pull requests on Mondays: skill `update-dependencies`.

## Release
1. Raise the version in `version.properties` through a normal ticket. Minor and patch stay below 100.
2. Check that the four `SIGNING_*` secrets exist, `main` is green and the server's production build serves this version.
3. The owner agrees, then the coordinator tags the merged commit `v<version>` and pushes the tag. The workflow refuses a tag that differs from the file, and builds, signs and publishes the GitHub release.
4. Install the published APK and claim, pick and submit once.

A bad release is fixed by a new version, never by moving a tag.

## Firebase and Mixpanel
- `app/google-services.json` lies only in the main checkout, `.claude/bin/worktree.sh` copies it. It holds both ids, with and without `.debug`: a build type missing in it doesn't build.
- The Mixpanel token is read from `MIXPANEL_TOKEN` (Gradle property or environment). The local copy is `mixpanel.properties` in `.claude/secrets/`. The app sends to the EU address; events sent elsewhere are lost.
- Check a tracker: debug build, switch consent on, restart, look for `app_opened` in the live view. For Firebase first run `adb shell setprop debug.firebase.analytics.app com.mohammeduzair.easypick.debug`. Then switch consent off: nothing may arrive.

## Measuring speed
Benchmarks are in `:baselineprofile`. Start the emulator with `-gpu host`: software graphics make every frame slow. Emulator figures compare two builds, they are not device numbers. After a change to the start or to the lists, generate the profile again and update `docs/performance.md`. For Compose stability, set `composeCompiler.reportsDestination` in a Gradle init script and compile `:app` for release.
