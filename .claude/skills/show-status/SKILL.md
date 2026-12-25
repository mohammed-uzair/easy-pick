---
name: show-status
description: Shows where the work on Easy Pick stands - done, running, blocked, next. Use when the user asks for progress, what is done, how much is left, or what is next.
model: claude-sonnet-5-6
effort: medium
---
Worktrees:
!`git worktree list`

Open pull requests:
!`gh pr list --json number,title,headRefName,mergeable --jq '.[] | "#\(.number) \(.headRefName) \(.title) [\(.mergeable)]"' 2>/dev/null || echo "could not ask GitHub"`

Last merges:
!`git fetch -q origin 2>/dev/null; git log origin/main --format='%h %ar %s' -5`

Latest runs on main:
!`gh run list --branch main --limit 3 2>/dev/null || true`

Now ask Jira for the open tickets with the queries in `.claude/docs/tickets.md`.

Answer in at most 8 lines: what is in progress, in review and open, anything waiting on the user, and the next command to type. Point out what doesn't fit together: a ticket in progress without a worktree, a merged one that isn't Done, a worktree whose pull request is merged. Report only what these sources show.
