---
name: review-task
description: Reviews a finished task branch against its card and records APPROVED or CHANGES. Use when a task is ready for review or the user asks to review a task id.
argument-hint: "<task-id> | batch <name> <task-id>"
model: claude-sonnet-5-6
effort: medium
---
Task under review: $ARGUMENTS

`$H` is the main checkout, the first entry of `git worktree list`.

**Batch task** (`batch <name> <task-id>`): the code is in `$H` on `batch/<name>`; the task's paths are its line in `$H/.revamp/state/batches/<name>`. Use `review.sh diff batch <name> <task-id>` and `review.sh record batch <name> <task-id> APPROVED|CHANGES`, run no build (skip step 2: the one batch build covers it, and `integrate.sh --batch` runs `full` again), and read "Owns" as those paths. The verdict covers only those paths.

1. Read the task card. Then `$H/.revamp/bin/review.sh diff <id>`. Then open every changed file in full in the worktree.
2. Run `$H/.revamp/bin/verify.sh quick <changed modules>` in the worktree. A red build is an automatic `CHANGES`.
   Builds are queued one at a time: a waiting command is normal, so don't start a second one; run long ones in the background. Don't repeat a `full` build: `integrate.sh` runs it anyway.
3. Check, in this order. A finding needs a file, a line and a concrete way it goes wrong.
   - **Card:** every acceptance line is met. Nothing outside the "Owns" list changed.
   - **Weakened checks:** read the diff for each of these; any one is `CHANGES` unless the card asks for it: a new `@Suppress` or `@SuppressLint` (the only allowed one is `TooGenericExceptionCaught` on `safeApiCall`), a new or grown baseline file or `baseline` setting, a deleted test or test file, `@Ignore`, a removed or loosened assertion, a lower coverage minimum, a higher screenshot `CHANGE_THRESHOLD`, a disabled lint or detekt rule, a golden image recorded again without a visible change the card asks for.
   - **Correctness:** compare behaviour with the feature spec section the card names. Look at cancellation, process death, rotation, empty and error states, double taps, offline.
   - **Architecture:** dependency rules of `$H/.revamp/plan/01-architecture.md`. No Android types in contract modules, no DTO or entity outside data modules, no repository call from a composable.
   - **MVI:** one immutable state, intents in, a private input flow plus a pure top-level state builder, effects only for things that can't be state.
   - **Compose:** screen is split into route and stateless content, tokens instead of raw colours, dp or text sizes, strings from resources, content descriptions, 48dp targets, previews for each state.
   - **Tests:** they would fail if the behaviour broke. No test of a constant or of a mock.
   - **Public repo:** `$H/.revamp/bin/guard.sh range <base> HEAD` passes. Comments explain why, not what. Nothing reads like a note to a colleague or to a tool.
4. Record it: pipe the notes into `$H/.revamp/bin/review.sh record <id> APPROVED` or `... CHANGES`.
   - `CHANGES` only for things that must be fixed. Put optional ideas under "Later" and approve.
   - Each finding: `file:line`, what is wrong, what to do instead.
5. Never edit the code you review.
