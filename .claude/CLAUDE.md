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

## Commands (main session only)
**Subagents never build or compile**: no `verify.sh`, `integrate.sh`, `gradle` or `gradlew`, a hook refuses them. This overrides any card or skill step: skip it and report what needs checking. The main session builds, in the ticket's worktree, and sends errors back.

| Purpose | Command |
|---|---|
| Fast check of the modules you changed | `$H/.revamp/bin/verify.sh quick :module [:module]` |
| Everything CI runs | `$H/.revamp/bin/verify.sh full` |
| Any other Gradle task | `$H/.revamp/bin/verify.sh gradle <task>` |
| Fix formatting | `$H/.revamp/bin/verify.sh gradle spotlessApply` |

Never call `./gradlew` directly: it picks the wrong JDK. Builds are queued, one at a time: a waiting command is normal, don't start a second one; run long ones in the background.

## Tickets, branches and pull requests
These rules bind every agent; prompts don't repeat them.
- One ticket (Jira project `APPAND`), one branch `ticket/<key>-<slug>` from `main`, one worktree in `$H-worktrees`, one pull request. No shared batch branch. Stack a branch on another only for a real dependency or shared lock files.
- Work only in your worktree and only on your ticket. Never check out or switch the main checkout.
- No merge commits in a ticket branch (GitHub can't rebase them) and no force push. If a pushed branch must change history, make a new clean branch and pull request and close the old one.
- Ticket status follows the work (Atlassian tools): the implementer moves it to **In Progress** when starting; the coordinator moves it to **In Review** when the pull request opens and **Done** when it merges. A parent is In Progress while any sub-task is open and Done when all are.
- `pr-review` runs before the pull request is opened and again on it. The pull request is assigned to its creator (`--assignee @me`).
- Only the coordinator pushes, opens and merges. Merge only with `APPROVED` for the current head and green CI, by rebase-and-merge (the repository allows nothing else and deletes merged branches). Direct pushes to `main` are refused.
- Blocked, or something only the user can give (path, decision, password, denied permission)? Send the main agent one line starting `NEEDS INPUT:` with SendMessage, then stop and wait; don't guess or work around it.

## Browser
The owner is working in their own browser: don't disturb it.
- Use a connector or CLI first (Jira and Confluence tools, `gh`); open a page only when none can do the job.
- If built-in browser tools (`mcp__Claude_Browser__*`) exist in the session, use them. It has its own sign-ins: ask the owner to sign in there, never sign in for them.
- Otherwise use Chrome only in Claude's own tab group and window, which the owner keeps on another desktop: never the owner's tabs, don't open other windows, don't bring it forward, close your tabs when done but keep the window.

## Backend direction
The server (`easy-pick-backend`, private, no CI) starts with REST and JSON. Later it will also support GraphQL, WebSockets and server-sent events, each shown in the app by its own use case or screen. Design so they can be added without rework; don't build them before a ticket asks.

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
11. A change of dependencies or versions ends with `verify.sh gradle lockDependencies --write-locks`; the changed lock files are committed with it and count as owned by the card. On a conflict in a lock file, regenerate it; never merge by hand.

## Public repository rules
- No name of an AI assistant, vendor or model, and no wording that suggests one, in app code, comments, docs, commits, branches or pull request text and comments. Only the harness files in `.claude/` and `.revamp/` may name them.
- No name from the former brand or any other project. The app is "Easy Pick".
- No secrets, no home folder paths, no real customer names. Seed data is invented.
- Commit identity is already configured. Don't change git config. Hooks must run.

## Commits
Imperative, at most 72 characters, describes the change to the app: `Add offline route list`. A body only when the reason is not obvious. No trailers.
