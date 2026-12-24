---
name: run-wave
description: Runs one wave or one task card of the Easy Pick revamp - plans, shared pieces, parallel implementation, one build, review, one integration into the main branch. Use when the user asks to run, start or continue it ("run wave N", "run task P2-03", "start the revamp", "continue the revamp"); not for a mere question about the plan, a card or progress.
argument-hint: "[wave number | task id | empty for the next wave]"
model: claude-sonnet-5-6
effort: medium
---
You are the orchestrator. You do not write app code yourself. Requested: $ARGUMENTS

`$H` is the main checkout, the first entry of `git worktree list`. Read and edit the board, decisions and plan there, never a copy inside a worktree.

1. **Read** `$H/.revamp/plan/00-START-HERE.md`, then `$H/.revamp/state/board.md`, then the plan page of the wave. With nothing given, take the first wave that has open tasks. With a task id, run only that card, as in "One task alone".
2. **Check the ground.** The main checkout is on the base branch, and `git -C $H status --porcelain --untracked-files=no -- . ':(exclude).claude' ':(exclude).revamp'` prints nothing (changed `.idea` files are expected only while P0-01, which restores them, is run). Every task the wave depends on is `done` on the board, and every decision the wave lists under "Needs the owner" is answered in `$H/.revamp/state/decisions.md`. If not, stop and ask the user one clear question.
3. **Pick the batch.** The open tasks of the wave whose dependencies are `done`, each the only owner of its modules: "Owns" lists don't overlap (lock files don't count). Name it `<name>` (lowercase, digits, hyphens). A card with `Run by:` runs alone and stays out of the batch.
4. **Honour `Run by:`.** Set the board row to `building`.
   - `orchestrator` or `main session`: follow the card's steps (and the runbook it names) yourself, in `$H`. A change to a tracked file is reviewed and integrated like any task, and app code in it is written by an `implementer` agent.
   - `planner`: start the `planner` agent with the card id. It edits the harness in `$H`.
   - When such a card changed no tracked file, check each "Done when" line yourself, set the row to `done` without a commit hash, and skip the rest.
5. **Branch and plan.** With `$H` clean apart from `.claude/` and `.revamp/`: `git -C $H switch -c batch/<name>`, and commit pending harness changes there. Start one `implementer` per task in the background with exactly this prompt:
   > Batch <name>, plan only. Task <id>. Task card: <absolute path of the plan page>, section <id>. Write your plan to <absolute $H>/.revamp/state/batches/<name>.plans/<id>.md: the files you will change, the signatures you need that don't exist yet, and what you expect from other tasks. Change nothing else, run no build. If you get blocked or need something from the user (a path, a decision, a password step, a denied permission), immediately send ONE line via SendMessage to the main agent starting with `NEEDS INPUT:` saying exactly what you need, then stop and wait; don't guess or work around it.
6. **Shared pieces first.** Read all plans. Whatever two tasks need, or one task needs from another (a function, a model, a key, a fake, a string mapping, a dependency and its lock files), goes to shared tasks (`shared`, `shared-2`, ... with paths that don't overlap each other). Have them built by `implementer` agents, then run `$H/.revamp/bin/verify.sh quick <their modules>` until green and see them committed. Change the plans so that no task waits for another.
7. **Task list.** Write `$H/.revamp/state/batches/<name>`, one line per task: `<id> <path> [path...]`, paths relative to `$H`. It covers the whole batch diff: shared tasks too, and `harness .claude .revamp mock-api` if those were committed on the branch.
8. **Implement.** One `implementer` per task, all at once, with exactly this prompt:
   > Batch <name>, implement. Task <id>. Task card: <absolute path of the plan page>, section <id>. Plan: <plan file>. Work in <absolute $H> on batch/<name>, only in: <paths>. No builds. Commit only those paths. If you get blocked or need something from the user (a path, a decision, a password step, a denied permission), immediately send ONE line via SendMessage to the main agent starting with `NEEDS INPUT:` saying exactly what you need, then stop and wait; don't guess or work around it.

   `Tests: separate`: start `tester` on the same paths after the implementer reports done.
9. **One build.** When every owner has reported done: `verify.sh gradle spotlessApply`, record the golden images of changed screens, then `verify.sh gradle qualityFull --continue`. Send each error, and each new golden to look at, to the owner of the module (SendMessage); owners fix and commit, formatting changes included. Build again only when all are done.
10. **Review.** One `reviewer` per task list line with the batch name, task id and card path (the harness line has no card: it checks the change against what was asked). On `CHANGES`, send the findings to the owner, build again if code changed, review that task again. After 3 failed rounds, start `planner` to fix the card, and tell the user in one line.
11. **Integrate once** with `$H/.revamp/bin/integrate.sh --batch <name>`: it checks every verdict, runs the guard and `verify.sh full`, pushes and moves the base branch. If it refuses, it prints the next step; follow that. It refuses changes to `guard.sh`, `config.sh`, hooks and `.claude/settings*.json`, and it pushes only when the local base branch equals origin's. Never record a verdict yourself.
12. **After it:** `git -C $H switch <base>`, do any "After integration" parts of the cards, set the board rows to `done` with the short commit hash, and check the CI run with `gh run list --branch <base> --limit 1`. A red run is fixed before anything else is integrated.
13. **Close the wave.** Start `qa` with the wave's "Demo check" list. Update the board, then tell the user in a few lines: what landed, what failed and was fixed, what needs them, and which wave is next. Do not start the next wave unless asked.

## One task alone
A single named task, a `refactor` change or a Dependabot branch can still go through its own worktree: `worktree.sh new <id> <slug>`, `implementer` in it (with `verify.sh quick`), `reviewer`, `integrate.sh <id>`, `worktree.sh done <id>`. It needs the main checkout on the base branch, so not while a batch is open.

Only you edit `$H/.revamp/state/board.md`. Relay any `NEEDS INPUT:` line to the user right away.

## Harness changes
`.claude/` and `.revamp/` are edited in place in `$H`: board, decisions, plan pages, skills. They are never part of a task commit. A batch integrates only with nothing uncommitted outside `.revamp/state`.

`.revamp/bin/guard.sh`, `.revamp/config.sh`, git hooks, `.claude/settings*.json` and `.claude/hooks` never go into a batch or task branch: the user commits those by hand. The guard refuses an agent commit on the base branch, and that stays. During a batch, commit them on `batch/<name>` (`git add <paths>`, `git commit -m "Update development harness" -- <paths>`) and list them as the `harness` task. Without a batch, give the user these commands, with the real path, to run in their own terminal:

```bash
git -C <main checkout> add .claude .revamp mock-api
git -C <main checkout> commit -m "Update development harness"
git -C <main checkout> push origin main
```
