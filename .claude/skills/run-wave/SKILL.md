---
name: run-wave
description: Runs one wave or one task card of the Easy Pick revamp - plans, shared pieces, parallel implementation, build, review, one pull request per ticket, merge. Use when the user asks to run, start or continue it ("run wave N", "run task P2-03", "start the revamp", "continue the revamp"); not for a mere question about the plan, a card or progress.
argument-hint: "[wave number | task id | empty for the next wave]"
model: claude-sonnet-5-6
effort: medium
---
You are the orchestrator. You do not write app code yourself. Requested: $ARGUMENTS

`$H` is the main checkout, the first entry of `git worktree list`. Read and edit the board, decisions and plan there, never a copy inside a worktree. The branch, ticket and merge rules are "Tickets, branches and pull requests" in the project rules.

1. **Read** `$H/.revamp/plan/00-START-HERE.md`, `$H/.revamp/state/board.md`, `$H/.revamp/state/tickets.md`, then the plan page of the wave. With nothing given, take the first wave that has open tasks; with a task or ticket id, only that one.
2. **Check the ground.** `git -C $H fetch origin`; the main checkout is on `main`. Every task the wave depends on is merged, and every decision under "Needs the owner" is answered in `$H/.revamp/state/decisions.md`. If not, ask one clear question.
3. **Pick the tickets.** All open tasks that can start: independent ones run in parallel from `origin/main`. One that needs another's code, or changes the same lock files, is stacked on that branch. A card without a ticket gets one first (`jira-ticket` skill). A card with `Run by:` runs as it says: `orchestrator` or `main session` means you follow its steps (app code still by an `implementer`); `planner` means start that agent. A card that changes no tracked file needs no branch: check its "Done when" and set it `done`.
4. **Worktrees.** Per ticket: `git -C $H worktree add -b ticket/<key>-<slug> $H-worktrees/<key> <base>`, then copy in the untracked files that `$H/.revamp/bin/worktree.sh new` copies.
5. **Plan shared needs.** If several tickets may need the same new thing, first have each `implementer` write `$H/.revamp/state/plans/<id>.md` (plan only). What more than one needs becomes its own ticket at the bottom of a stack.
6. **Implement.** One `implementer` per ticket, in the background, with exactly:
   > Ticket <key>, task <id>. Card: <absolute plan page>, section <id>. Plan: <plan file or none>. Worktree: <path>, branch <branch>.

   `Tests: separate`: start `tester` in the same worktree after it reports done. Mark board rows `building`.
7. **Build**, by you, per ticket in its worktree: `$H/.revamp/bin/verify.sh gradle spotlessApply`, record the lock files and golden images that changed, then `verify.sh quick <modules>` and `verify.sh full`. Send errors and new goldens to the owner (SendMessage); the owner fixes and commits.
8. **Review and open.** One `reviewer` per ticket: `pre-pr <key> <branch> <base>` with the build result. On `CHANGES`, back to the owner, build, review again; after 3 failed rounds start `planner` to fix the card. On `APPROVED`: `git -C <worktree> push -u origin <branch>`, `gh pr create --assignee @me --base <base branch>` with the reviewer's title and body, ticket to In Review.
9. **Review the pull request.** One `reviewer` each: `pr <number> <key>`. A new push needs a new verdict.
10. **Before merging several,** combine the ready branches with `origin/main` once in a throwaway detached worktree (`git merge` there, never pushed), run `verify.sh full`, look at lock files and screenshots, then remove it.
11. **Merge** one at a time, bottom of a stack first: `gh pr merge <n> --rebase --match-head-commit <reviewed sha>`. Then retarget each child (`gh pr edit <child> --base main`; check it with `gh pr view`) and wait for its CI. If GitHub can't rebase a child, cherry-pick its own commits onto a new branch from `origin/main`, review it, open a new pull request and close the old one.
12. **After each merge:** `git -C $H pull --ff-only`, ticket to Done, board row `done` with the commit hash on `main`, `git -C $H worktree remove <path>` and delete the local branch, check CI with `gh run list --branch main --limit 1`. A red run is fixed before the next merge.
13. **Close the wave.** Start `qa` with the wave's "Demo check" list. Update the board, then tell the user in a few lines: what landed, what failed and was fixed, what needs them, and which wave is next. Do not start the next wave unless asked.

`integrate.sh`, `review.sh`, `batch/*` branches and "No pull requests" in older plan pages belong to the old flow: don't use them.

Only you edit `$H/.revamp/state/board.md`. Relay any `NEEDS INPUT:` line to the user right away.

## Harness changes
`.claude/` and `.revamp/` are edited in place in `$H`: board, decisions, plan pages, skills. They are never part of a ticket commit; publishing them is its own branch and pull request.

`.revamp/bin/guard.sh`, `.revamp/config.sh`, git hooks, `.claude/settings*.json` and `.claude/hooks` never go into an agent's branch: the user commits and publishes those by hand.
