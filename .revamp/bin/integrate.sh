#!/bin/bash
# Moves one reviewed task onto the base branch. No pull request: this script is the gate.
#   integrate.sh <task-id> [--no-push]
# Order: rebase -> review still valid -> guard -> full verification -> fast-forward -> push.
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"; . "$ROOT/.revamp/config.sh"; ROOT="$REVAMP_ROOT"; BIN="$ROOT/.revamp/bin"
id="${1:?task id}"; push=1; [ "${2:-}" = "--no-push" ] && push=0
lock="$ROOT/.revamp/state/integrate.lock"
mkdir "$lock" 2>/dev/null || { echo "another integration is running. NEXT: wait for it. If none is running, tell the user about $lock." >&2; exit 1; }
trap 'rmdir "$lock"' EXIT
wt="$("$BIN/worktree.sh" path "$id")"; branch="$(git -C "$wt" branch --show-current)"
[ "$(git -C "$ROOT" branch --show-current)" = "$BASE_BRANCH" ] || { echo "main checkout must be on $BASE_BRANCH" >&2; exit 1; }
git -C "$ROOT" fetch -q origin "$BASE_BRANCH"
if git -C "$ROOT" merge-base --is-ancestor "$BASE_BRANCH" "origin/$BASE_BRANCH"; then git -C "$ROOT" merge -q --ff-only "origin/$BASE_BRANCH"; fi
"$BIN/worktree.sh" sync "$id" || { git -C "$wt" rebase --abort || true; echo "CONFLICT. NEXT: rebase in $wt keeping both intentions, run verify.sh full, then review again." >&2; exit 2; }
"$BIN/review.sh" check "$id" || { echo "NEXT: run the reviewer agent on $id again." >&2; exit 3; }
( cd "$wt" && "$BIN/guard.sh" range "$BASE_BRANCH" HEAD ) || { echo "NEXT: fix or reword the commit in $wt, then review again." >&2; exit 4; }
( cd "$wt" && "$BIN/verify.sh" full ) || { echo "NEXT: fix the cause in $wt, commit, then review again." >&2; exit 5; }
git -C "$ROOT" merge -q --ff-only "$branch"
mkdir -p "$ROOT/.revamp/state/integrated"; git -C "$ROOT" rev-parse HEAD > "$ROOT/.revamp/state/integrated/$id"
if [ $push = 1 ]; then REVAMP_GATE=1 git -C "$ROOT" push origin "$BASE_BRANCH"; fi
echo "$id integrated at $(git -C "$ROOT" rev-parse --short HEAD)"
