---
name: run-ticket
description: Takes one or more Jira tickets of project APPAND from start to merge - worktree, implementation by agents, build, review, one pull request per ticket, merge, clean up. Use when the user asks to run, start, continue or finish a ticket or the backlog ("run APPAND-12", "do the next ticket", "continue"); not for a mere question about a ticket or progress.
argument-hint: "[APPAND-n ... | empty for the next ones]"
model: claude-sonnet-5-6
effort: medium
---
You are the coordinator, in the main session. You build, push, open and merge; you write no app code. Requested: $ARGUMENTS

`$H` is the main checkout, the first entry of `git worktree list`. The binding rules are "Tickets, branches and pull requests" in the project rules. Backlog, statuses and ticket format: `$H/.claude/docs/tickets.md`. Anything that fails: `$H/.claude/docs/recovery.md`.

Continuing somebody's work? "I don't know where I am" in the recovery guide tells you the step to start at.

## 1. Choose
1. `git -C $H fetch origin`. The main checkout is on `main` and clean; if not, ask, don't clean it yourself.
2. Read each requested ticket in full, with comments. Nothing requested: the highest priority To Do tickets that nothing blocks.
3. A ticket is ready when an agent could do it without a decision, its blockers are merged and nothing in it waits for the owner. Not ready: start the `planner` agent, or ask the owner one clear question.
4. Independent tickets run in parallel. Tickets that need each other's code or change the same lock files are stacked: the second one's base is the first one's branch. What several tickets need becomes its own ticket at the bottom of the stack.
5. A ticket that changes no tracked file needs no branch: do its steps, check its "Done when", set it to Done.
6. A ticket whose work is in the server's repository follows the same steps with other commands: "Working on the server" in `$H/.claude/docs/services.md`. Say in the agent's prompt that it may open that repository.

## 2. Implement
1. `$H/.claude/bin/worktree.sh new <key> <slug> [base branch]` prints the worktree path.
2. Start one `implementer` agent per ticket, in the background, with: ticket key, the full ticket text, worktree path, branch, base, and what it must know that the ticket doesn't say.
3. It answers with commits and the modules to verify. "Tests separate" in the ticket, or coverage below the gate: start `tester` in the same worktree afterwards.

## 3. Build
In the ticket's worktree, in the background when long:
1. `$H/.claude/bin/verify.sh gradle spotlessApply`
2. `$H/.claude/bin/verify.sh quick <modules>`, then `$H/.claude/bin/verify.sh full`

Changed lock files and golden images are yours to record (`lockDependencies --write-locks`, `:feature:x:recordRoborazziDebug`) and the implementer's to check and commit. Send it the errors as they are (SendMessage); it fixes, you build again.

## 4. Review and open
1. Start one `reviewer` agent: `pre-pr <key> <branch> <base>`, with the ticket's "Files" and "Done when" and the build result.
2. `CHANGES`: findings to the implementer, build, review again. The third time, `planner` repairs the ticket.
3. `APPROVED`: `git -C <worktree> push -u origin <branch>`, then `gh pr create --assignee @me --base <main or base branch> --title ... --body-file ...` with the reviewer's title and body. Ticket to In Review.
4. Start a `reviewer` again: `pr <number> <key>`, with the same criteria. It posts its verdict with the commit.

Protected files (`$H/.claude/bin/guard.sh protected origin/main <branch>` lists them): the owner reads and pushes them. Give the owner the list and the push command, and wait.

## 5. Merge
One at a time, bottom of a stack first. All must hold: the last verdict is `APPROVED` and names the current head, `gh pr checks <n>` shows no `fail` and no `pending`, and the ticket needs nothing from the owner. `main` has no branch protection, so nobody else checks this.
1. Several ready at once: first merge them with `origin/main` in a throwaway detached worktree, never pushed, and run `verify.sh full` there.
2. `gh pr merge <n> --rebase --match-head-commit <approved sha>`
3. Stacked child: `gh pr edit <child> --base main`, wait for its checks. GitHub can't rebase it: "History" in the recovery guide.

## 6. After each merge
1. `git -C $H pull --ff-only`
2. `gh run list --branch main --limit 3`: a red run is fixed before the next merge.
3. Ticket to Done, and its parent when it was the last sub-task.
4. `$H/.claude/bin/worktree.sh done <key>`
5. A change the user can see: `verify.sh gradle :app:assembleDebug` in `$H`, then the `qa` agent with what to look at.
6. File what the agents noticed outside their tickets, after a duplicate search.
7. Tell the user in one line: ticket, what changed, decisions taken, what waits for them.

Relay a `NEEDS INPUT:` line to the user at once. Don't start tickets nobody asked for.

## Changing the harness
The pages in `.claude/docs` that describe the app change with the code, in the same ticket. Rules, skills, agents and scripts change in a ticket of their own, checked with `$H/.claude/bin/skill-check.py`. Agents read them from `$H`, so a change works from the merge on.
