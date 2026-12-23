---
name: show-status
description: Shows where the Easy Pick revamp stands - done, running, blocked, next. Use when the user asks for revamp progress, what is done, or what is next.
model: claude-sonnet-5-6
effort: medium
---
Board:
!`cat "${CLAUDE_PROJECT_DIR}/.revamp/state/board.md" 2>/dev/null || echo "no board yet"`

Worktrees:
!`git worktree list`

Latest runs:
!`gh run list --limit 3 2>/dev/null || true`

Answer in at most 8 lines: done / in progress / blocked counts for the current wave, anything waiting on the user, and the next command to type. Report only what is shown above.
