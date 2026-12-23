# Project rules

Easy Pick is a warehouse picking app: choose a route, pick its products, submit, see the paper saved. It is a public showcase of current Android practice. Harness root, called `$H` below: the main checkout, which is the first entry of `git worktree list`.

## Where to look
| Need | File |
|---|---|
| Modules, dependency rules, MVI, errors, offline | `$H/.revamp/plan/01-architecture.md` |
| Exact library versions and APIs | `$H/.revamp/research/04-versions-and-guidance.md` |
| What a screen must do | `$H/.revamp/research/02-feature-spec.md` |
| Domain rules, API contract, database, sync | `$H/.revamp/research/03-data-backend-spec.md`, part B |
| Owner decisions (they win over research files) | `$H/.revamp/state/decisions.md` |

Old source: `$H-worktrees/legacy`. Read it to understand behaviour. Never copy code from it. Never open any project outside this repository and its worktrees.

## Commands (run inside your worktree; in a batch, see below)
| Purpose | Command |
|---|---|
| Fast check of the modules you changed | `$H/.revamp/bin/verify.sh quick :module [:module]` |
| Everything CI runs | `$H/.revamp/bin/verify.sh full` |
| Any other Gradle task | `$H/.revamp/bin/verify.sh gradle <task>` |
| Fix formatting | `$H/.revamp/bin/verify.sh gradle spotlessApply` |

Never call `./gradlew` directly: it picks the wrong JDK. Builds are queued, one at a time: a waiting command is normal, don't start a second one; run long ones in the background.

## Batch mode
The default for a wave: everyone works in `$H` on `batch/<name>`, without worktrees. When your prompt says batch:
- Plan first, as a file only. Code comes after the coordinator has built and verified the shared pieces.
- One owner per module. Edit only your own paths. Use what the shared step provides; don't write a second copy.
- No builds or Gradle calls, formatting included: one build runs for everyone after all owners are done, and its errors come back to you by module.
- Commit only your paths: `git add <paths>`, then `git commit -m "..." -- <paths>`. Never `git add -A`, `commit -a`, stash, reset, checkout, switch or rebase: others are working in the same checkout. If `index.lock` exists, wait and retry; don't delete it.

## Code rules
1. Kotlin only, Compose only, Kotlin DSL only. No XML layouts, Fragments, LiveData, kapt, Gson, Moshi.
2. Versions only in `gradle/libs.versions.toml`. A module build file applies one convention plugin and lists its own dependencies.
3. Package root `com.mohammeduzair.easypick`. Module `:feature:routes` is `com.mohammeduzair.easypick.feature.routes`.
4. Everything is `internal` unless another module needs it.
5. DTOs never leave `:core:network`, entities never leave `:core:database` and `:core:data`. Screens see domain or UI models.
6. Suspend and Flow only. Dispatchers are injected. Never catch `CancellationException`; never use plain `runCatching` around suspend calls.
7. User-visible text comes from `strings.xml` of the feature. Never show exception text.
8. Colours, type, shape and spacing come from the theme. No hex colours and no raw `dp` for spacing in features.
9. Comments only for a reason the code can't show. No commented-out code, no TODO.
10. No new dependency unless the card names it.
11. A change of dependencies or versions ends with `verify.sh gradle lockDependencies --write-locks`; the changed lock files are committed with it and count as owned by the card. After a rebase conflict in a lock file, regenerate it; never merge by hand.

## Public repository rules
- No name of an AI assistant, vendor or model, and no wording that suggests one, in app code, comments, docs, commits or branches. Only the harness files in `.claude/` and `.revamp/` may name them.
- No name from the former brand or any other project. The app is "Easy Pick".
- No secrets, no home folder paths, no real customer names. Seed data is invented.
- Commit identity is already configured. Don't change git config. Hooks must run.

## Commits
Imperative, at most 72 characters, describes the change to the app: `Add offline route list`. A body only when the reason is not obvious. No trailers.
