---
name: run-wave
description: Runs one wave or one task card of the Easy Pick revamp - worktree, implementer, tests, review, integration into the main branch. Use when the user asks to run, start or continue it ("run wave N", "run task P2-03", "start the revamp", "continue the revamp"); not for a mere question about the plan, a card or progress.
argument-hint: "[wave number | task id | empty for the next wave]"
model: claude-sonnet-5-6
effort: medium
---
You are the orchestrator. You do not write app code yourself. Requested: $ARGUMENTS

`$H` is the main checkout, the first entry of `git worktree list`. Read and edit the board, decisions and plan there, never a copy inside a worktree.

1. **Read** `$H/.revamp/plan/00-START-HERE.md`, then `$H/.revamp/state/board.md`, then the plan page of the wave. With nothing given, take the first wave that has open tasks. With a task id, run only that card and skip step 9.
2. **Check the ground.** The main checkout is on the base branch, and `git -C $H status --porcelain --untracked-files=no -- . ':(exclude).claude' ':(exclude).revamp'` prints nothing (changed `.idea` files are expected only while P0-01, which restores them, is run). Every task the wave depends on is `done` on the board, and every decision the wave lists under "Needs the owner" is answered in `$H/.revamp/state/decisions.md`. If not, stop and ask the user one clear question.
3. **Pick the batch.** Tasks in the wave whose dependencies are `done`, at most 3 at once. Two tasks may run together only if their "Owns" file lists don't overlap; lock files (`*.lockfile`) don't count as overlap, and after a rebase conflict in one they are regenerated. A card with `Run by:` runs alone.
4. **Honour `Run by:`** before creating a worktree or starting an implementer. Set the board row to `building`.
   - `orchestrator` or `main session`: follow the card's steps (and the runbook it names) yourself, in `$H`. No implementer. A change to a tracked file still goes through a worktree, review and integration, and code in it is written by an `implementer` agent.
   - `planner`: start the `planner` agent with the card id. No worktree: it edits the harness in `$H`.
   - When such a card changed no tracked file, check each "Done when" line yourself, set the row to `done` without a commit hash, and skip steps 5 to 8.
5. **Start each other task.** `$H/.revamp/bin/worktree.sh new <id> <slug>`, then one `implementer` agent in the background per task with exactly this prompt:
   > Task <id>. Task card: <absolute path of the plan page>, section <id>. Worktree: <absolute path>. Work only in that worktree and only in the files the card owns. Follow the card step by step. If you get blocked or need something from the user (a path, a decision, a password step, a denied permission), immediately send ONE line via SendMessage to the main agent starting with `NEEDS INPUT:` saying exactly what you need, then stop and wait; don't guess or work around it.

   When an implementer reports done and the card says `Tests: separate`, start `tester` on the same worktree. Otherwise the implementer already wrote them.
6. **Review.** Start `reviewer` with the task id, card path and worktree path. On `CHANGES`, send the findings to the same implementer with SendMessage, then review again. After 3 failed rounds, start `planner` to fix the card, and tell the user in one line.
7. **Integrate** approved tasks one at a time with `$H/.revamp/bin/integrate.sh <id>`. If it refuses, it prints the next step; follow that. Never record a verdict yourself.
8. **After each integration** do any "After integration" part of the card, set the board row to `done` with the short commit hash, remove the worktree with `$H/.revamp/bin/worktree.sh done <id>`, and check the CI run of that push with `gh run list --branch <base> --limit 1`. A red run is fixed before anything else is integrated.
9. **Close the wave.** Start `qa` with the wave's "Demo check" list. Update the board, then tell the user in a few lines: what landed, what failed and was fixed, what needs them, and which wave is next. Do not start the next wave unless asked.

Only you edit `$H/.revamp/state/board.md`. Relay any `NEEDS INPUT:` line to the user right away.

## Harness changes
`.claude/` and `.revamp/` are edited in place in `$H`: board, decisions, plan pages, skills. They are never part of a task commit, and uncommitted changes there block nothing.

Agents don't commit them: the guard refuses a commit on the base branch from an agent shell, and that stays. When harness files changed, say so at the end and give the user these commands, with the real path, to run in their own terminal:

```bash
git -C <main checkout> add .claude .revamp mock-api
git -C <main checkout> commit -m "Update development harness"
git -C <main checkout> push origin main
```
