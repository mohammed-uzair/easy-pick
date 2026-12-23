#!/bin/bash
# One isolated checkout per task, so parallel agents never share files.
#   worktree.sh new <task-id> <slug>   -> prints the worktree path (branch: task/<id>-<slug>)
#   worktree.sh path <task-id>         -> prints the path of an existing worktree
#   worktree.sh sync <task-id>         -> rebases the task branch on the latest base branch
#   worktree.sh done <task-id>         -> removes the worktree and local branch once integrated
#   worktree.sh list
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"; . "$ROOT/.revamp/config.sh"; ROOT="$REVAMP_ROOT"
G() { git -C "$ROOT" "$@"; }
find_wt() { local d; for d in "$WORKTREES_DIR/$1"-*; do [ -d "$d" ] && { echo "$d"; return 0; }; done; echo "no worktree for $1" >&2; return 1; }
case "${1:-}" in
  new)
    id="$2"; slug="$3"
    [[ "$id" =~ ^P[0-9]+-[0-9]{2}$ && "$slug" =~ ^[a-z0-9-]+$ ]] || { echo "usage: worktree.sh new P1-03 short-slug" >&2; exit 64; }
    dir="$WORKTREES_DIR/$id-$slug"; branch="task/$(echo "$id" | tr 'P' 'p')-$slug"
    [ -d "$dir" ] && { echo "$dir"; exit 0; }
    mkdir -p "$WORKTREES_DIR"
    G fetch -q origin "$BASE_BRANCH"
    # Start from whichever base is ahead: local integrations may not be pushed yet.
    start="$BASE_BRANCH"; G merge-base --is-ancestor "$BASE_BRANCH" "origin/$BASE_BRANCH" && start="origin/$BASE_BRANCH"
    G worktree add -q --no-track -b "$branch" "$dir" "$start" >&2
    for f in local.properties app/google-services.json; do
      if [ -f "$ROOT/$f" ]; then mkdir -p "$dir/$(dirname "$f")"; cp "$ROOT/$f" "$dir/$f"; fi
    done
    echo "$dir" ;;
  path) find_wt "$2" ;;
  sync)
    d="$(find_wt "$2")"; G fetch -q origin "$BASE_BRANCH"
    start="$BASE_BRANCH"; G merge-base --is-ancestor "$BASE_BRANCH" "origin/$BASE_BRANCH" && start="origin/$BASE_BRANCH"
    git -C "$d" rebase "$start" ;;
  done)
    d="$(find_wt "$2")"; b="$(git -C "$d" branch --show-current)"
    [ -z "$(git -C "$d" status --porcelain)" ] || { echo "uncommitted work in $d; not removing" >&2; exit 1; }
    [ -f "$ROOT/.revamp/state/integrated/$2" ] || { echo "$2 is not integrated; not removing" >&2; exit 1; }
    G worktree remove "$d"; G branch -D "$b" ;;
  list) G worktree list ;;
  *) sed -n '2,8p' "$0"; exit 64 ;;
esac
