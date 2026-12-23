# Skill register

A skill is created only after its row here answers questions 1 to 3 and 5. After writing it, `.revamp/bin/skill-check.py` answers question 4, and a trial run on the model that will use it answers whether it works.

**The gate**
1. Right place? Rules that always apply go to `.claude/CLAUDE.md`. One card goes to the plan. A procedure used once is a runbook. Only something repeated becomes a skill, in `.claude/skills/` of this project.
2. Worth it? What goes wrong without it, how often is it used, and could a script or a linter do it instead?
3. Does it scale? It points to compiled code and to checks that fail the build. It doesn't restate what the model already knows.
4. Lean and well formed? `skill-check.py` passes.
5. Precise? Every command, file and API it names exists, and the expected result is stated.

Owner decision: no skill sets `disable-model-invocation`; Claude picks skills by itself, so a skill that changes things says in its description that it needs the user to ask for that action (`skill-check.py` fails the key).

## Active
| Skill | Goes wrong without it | Used | Precise because |
|---|---|---|---|
| `run-wave` | Agents collide, skip the review, or push unreviewed work | every wave and task | Scripts do each step and print the next one |
| `review-task` | Reviews drift into style opinions and miss the card | every task | Fixed order, verdict bound to the exact diff |
| `refactor` | Manual changes go around the gates | every change by hand | Uses the same card and scripts |
| `update-dependencies` | Monday updates pile up or break the build | weekly | Fixed order, green CI required |
| `show-status` | State is guessed from memory | often | Prints live state, reports only that |
| `build-feature` | Navigation 3 and current Compose APIs are newer than the model's knowledge, so it invents them; every screen gets another shape | every screen | Its samples come from the reference build, which compiles and passes the gates |
| `build-data-layer` | Refresh deletes picks, cancellation is swallowed, exceptions reach the screen | every data card | Its samples are a tested slice from API to repository in the reference build |
| `write-tests` | Tests that check mocks and can't fail | every card with code | It shows tests that ran in the reference build and demands that each one is seen failing |

## Planned
| Skill | Goes wrong without it | Written when |
|---|---|---|
| `run-app` | Each agent invents its own way to start an emulator and tap | when the first screen exists (P1-06) |

P3-03 replaces the samples of `build-feature`, `build-data-layer` and `write-tests` with code from the app.

## Rejected or moved
| Idea | Decision |
|---|---|
| `project-rules` | Moved to `.claude/CLAUDE.md`: always needed, so it must not depend on being triggered |
| `firebase-setup` | Moved to `runbook-firebase.md`: used once. Mixpanel and Aikido follow the same rule |
| `run-task` | Merged into `run-wave` |
| `integrate` | Dropped: `integrate.sh` prints the next step itself |
| `navigation`, `mvi`, `compose-ui`, `design-system` | One skill `build-feature` with reference files, because every screen needs all four |
| `module-setup` | Dropped: all modules are created once in P1-01 |
