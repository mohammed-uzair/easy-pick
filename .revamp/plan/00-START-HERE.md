# Easy Pick revamp - start here

Goal: turn a 2020 Fragment and XML app into a production-ready showcase of current Android practice. Compose, Material 3, MVI, Navigation 3, Hilt, offline first, strict quality gates.

## How work flows
```
task card -> worktree -> implementer -> (tester) -> reviewer -> integrate.sh -> main branch -> CI
```
No pull requests. The reviewer's approval is tied to the exact diff, and `integrate.sh` refuses anything without it.

## Pages
| Page | Wave | Result when done |
|---|---|---|
| `01-architecture.md` | - | Binding rules. Read once before any task |
| `02-foundation.md` | 0, 1 | Old app tagged and removed. New build, CI, Dependabot, OWNER.md, all modules, design system, navigation shell |
| `03-data.md` | 2 | API client reading from GitHub, database, settings, offline sync, analytics |
| `04-reference-feature.md` | 3 | Routes screen, complete. All later screens copy its shape |
| `05-features.md` | 4 | Picking, statistics, settings, home, onboarding, tickets |
| `06-devices.md` | 5 | Scanner, voice search, tablets, languages, accessibility |
| `07-release.md` | 6 | Release build, performance, Firebase, Mixpanel, Aikido, end-to-end test, README |
| `08-server.md` | - | Dropped. No server is part of the plan |
| `09-static-data.md` | - | Static JSON copies of the API responses. Reference only, no cards |
| `99-manual.md` | any | Changes the owner asks for by hand |

Waves run in order. Inside a wave, tasks run in parallel when their dependencies are done and their owned files differ.

## Card template
```
### P2-03 Title
Depends: task ids or -. Skills: names. Tests: own | separate | none. Run by: only when it is not an implementer.
**Goal** One sentence.
**Owns** Paths this task may create, change or delete. Nothing else.
**Read first** Exact files and sections.
**Steps** Numbered. Each one is doable without a design decision. "Check:" lines name a command and its expected result.
**Tests** What must be covered.
**Done when** Facts the reviewer can verify.
```

## Rules for every card
- `.claude/CLAUDE.md` wins over the card. The card wins over a research file.
- Modules and catalog entries already exist after P1-01. A card that needs another library or module is wrong: report it.
- `$H/.revamp/reference-build` holds proven code. When a card says "copy from RB", copy first and then change names; don't retype it.
- A new screenshot is recorded with `verify.sh gradle :module:recordRoborazziDebug`, looked at, and committed.
- A page ends with a "Demo check" list when its wave can be seen in the app. The `qa` agent works through it.
- Done means `verify.sh quick <modules>` is green and the work is committed.

## State
- `.revamp/state/board.md`: status of each task. Only the orchestrator edits it.
- `.revamp/state/decisions.md`: owner decisions and defaults.
- `.revamp/state/reviews/<id>.md`: findings and verdicts.
