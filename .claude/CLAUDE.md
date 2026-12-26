# Project rules

Easy Pick is a warehouse picking app: choose a route, pick its products, submit, see the paper saved. The repository is public and its readers are engineers and recruiters. `$H` below is the main checkout, the first entry of `git worktree list`; the harness (`$H/.claude`) is always read from there.

## Where to start
| You are | Do |
|---|---|
| The main session, asked for work | A ticket: skill `run-ticket`. A change without a ticket: `refactor`. Progress: `show-status`. Library updates: `update-dependencies` |
| An agent started for one ticket | Follow your prompt and your agent file. These rules bind you |
| Taking over, lost, or something failed or was refused | `$H/.claude/docs/recovery.md` |
| On a new machine | `$H/.claude/bin/setup.sh check`, and tell the owner what is missing |

## Where to look
| Need | File |
|---|---|
| What each screen does, domain rules | `$H/.claude/docs/product.md` |
| Modules, dependency rules, MVI, errors, time, gates | `$H/.claude/docs/architecture.md` |
| Server contract, environments, tables, offline and sync | `$H/.claude/docs/data-and-sync.md` |
| Owner decisions in force | `$H/.claude/docs/decisions.md` |
| Backlog, ticket format, statuses | `$H/.claude/docs/tickets.md` |
| Work on the server, its hosting, CI, secrets, releases, analytics accounts | `$H/.claude/docs/services.md` |
| Library traps (versions: `gradle/libs.versions.toml`) | `$H/.claude/docs/versions.md` |
| What readers of the repository see | `README.md`, `docs/architecture.md`, `docs/development.md`, `docs/performance.md`, `docs/decisions/` |

If they disagree: owner decisions, then these rules, then the ticket, then a skill. Report the conflict. The code shows what is, not what should be.

## Commands (main session only)
**Subagents never build or compile**: no `verify.sh`, `gradle` or `gradlew`, a hook refuses them. This overrides any ticket or skill step: skip it and report what needs checking. The main session builds, in the ticket's worktree, and sends errors back.

| Purpose | Command |
|---|---|
| Fast check of the modules you changed | `$H/.claude/bin/verify.sh quick :module [:module]` |
| Everything CI's quality job runs | `$H/.claude/bin/verify.sh full` |
| Any other Gradle task | `$H/.claude/bin/verify.sh gradle <task>` |
| Fix formatting | `$H/.claude/bin/verify.sh gradle spotlessApply` |
| Worktree of a ticket | `$H/.claude/bin/worktree.sh new <key> <slug>` |

Never call `./gradlew` directly: it picks the wrong JDK. Builds are queued, one at a time: a waiting command is normal, don't start a second one; run long ones in the background.

## Tickets, branches and pull requests
These rules bind every agent; prompts don't repeat them.
- One ticket (Jira project `APPAND`), one branch `ticket/<key>-<slug>` from `main`, one worktree in `$H-worktrees`, one pull request. Stack a branch on another only for a real dependency or shared lock files.
- Work only in your worktree and only on your ticket. Never check out, switch or edit the main checkout. Never open any project outside this repository and its worktrees, with one exception: the server's own repository, by the rules of "Working on the server" in `$H/.claude/docs/services.md`. `$H-worktrees/legacy` is a read-only archive: leave it alone.
- No merge commits in a ticket branch (GitHub can't rebase them) and no force push. If a pushed branch must change history, make a new clean branch and pull request and close the old one.
- Ticket status follows the work: the implementer sets **In Progress** when starting; the coordinator sets **In Review** when the pull request opens and **Done** when it merges.
- `pr-review` runs before the pull request is opened and again on it. The pull request is assigned to its creator (`--assignee @me`).
- Only the coordinator (the main session) pushes, opens and merges, by rebase-and-merge; a hook refuses it to agents. Merge only with `APPROVED` for the current head and with every check of `gh pr checks` finished and green: `main` has no branch protection, so nothing else stops a bad merge. Nobody pushes to `main` directly.
- Hooks, the guard and permission settings are published only by the owner. Never weaken one to get past it.
- The git stash is shared by all worktrees: don't use it. Set work aside in a commit on your branch.
- Blocked, or something only the owner can give (path, decision, password, denied permission)? Send the main agent one line starting `NEEDS INPUT:` with SendMessage, then stop and wait; don't guess or work around it.

## Browser
The owner is working in their own browser: don't disturb it.
- Use a connector or CLI first (Jira, Confluence and Northflank tools, `gh`); open a page only when none can do the job.
- If built-in browser tools (`mcp__Claude_Browser__*`) exist in the session, use them. It has its own sign-ins: ask the owner to sign in there, never sign in for them.
- Otherwise use Chrome only in Claude's own tab group and window, which the owner keeps on another desktop: never the owner's tabs, don't open other windows, don't bring it forward, close your tabs when done but keep the window.

## Code rules
1. Kotlin only, Compose only, Kotlin DSL only. No XML layouts, Fragments, LiveData, kapt, Gson, Moshi.
2. Versions only in `gradle/libs.versions.toml`. A module build file applies one convention plugin and lists its own dependencies.
3. Package root `com.mohammeduzair.easypick`. Module `:feature:routes` is `com.mohammeduzair.easypick.feature.routes`.
4. Everything is `internal` unless another module needs it.
5. DTOs never leave `:core:network`, entities never leave `:core:database` and `:core:data`. Screens see domain or UI models.
6. Suspend and Flow only. Dispatchers, `Clock` and `TimeZone` are injected. Never catch `CancellationException`; never use plain `runCatching` around suspend calls.
7. User-visible text comes from `strings.xml` of the feature, in English and Arabic. Never show exception text.
8. Colours, type, shape and spacing come from the theme. No hex colours and no raw `dp` for spacing in features.
9. Comments only for a reason the code can't show. No commented-out code, no TODO.
10. No new dependency unless the ticket names it.
11. A change of dependencies or versions ends with `verify.sh gradle lockDependencies --write-locks`; the changed lock files are committed with it and belong to the ticket. On a conflict in a lock file, regenerate it; never merge by hand.
12. Never weaken a check to get a green build: no suppression, baseline entry, ignored or deleted test, or lower threshold.

## Public repository rules
- No name of an AI assistant, vendor or model, and no wording that suggests one, in app code, comments, docs, commits, branches or pull request text and comments. Only the harness files in `.claude/` may name them.
- No name from the former brand or any other project. The app is "Easy Pick".
- No secrets, no home folder paths, no real customer names. Seed data is invented. Never open `keystore.properties`, `google-services.json` or `.claude/secrets`.
- Commit identity is already configured. Don't change git config. Hooks must run.

## Commits
Imperative, at most 72 characters, describes the change to the app: `Add offline route list`. A body only when the reason is not obvious. No trailers.
