#!/bin/bash
# One worktree and one branch per Jira ticket, so parallel agents never share files.
#   worktree.sh new <APPAND-n> <slug> [base]   -> prints the worktree path (branch ticket/appand-n-slug)
#   worktree.sh path <APPAND-n>                -> prints the path of an existing worktree
#   worktree.sh sync <APPAND-n>                -> rebases a branch that was never pushed on the latest main
#   worktree.sh done <APPAND-n>                -> removes the worktree and local branch once its pull request is merged
#   worktree.sh list
# The base is origin/main. Name another ticket's branch only to stack on it.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/config.sh"
G() { git -C "$HARNESS_ROOT" "$@"; }
usage() { sed -n '2,8p' "$0" >&2; exit 64; }
stop() { echo "$1" >&2; exit 1; }
key() { local k; k="$(echo "${1:-}" | tr '[:upper:]' '[:lower:]')"; [[ "$k" =~ ^appand-[0-9]+$ ]] || return 1; echo "$k"; }
case "${1:-}" in
  new|path|sync|done) id="$(key "${2:-}")" || usage; dir="$WORKTREES_DIR/$id" ;;
  list) ;;
  *) usage ;;
esac
case "$1" in path|sync|done) [ -d "$dir" ] || stop "no worktree for $id" ;; esac
case "$1" in
  new)
    slug="${3:-}"; base="${4:-origin/$BASE_BRANCH}"; branch="ticket/$id-$slug"
    [[ "$slug" =~ ^[a-z0-9]+(-[a-z0-9]+)*$ ]] || usage
    if [ -d "$dir" ]; then
      [ "$(git -C "$dir" branch --show-current)" = "$branch" ] || stop "$dir exists on another branch"
      echo "$dir"; exit 0
    fi
    mkdir -p "$WORKTREES_DIR"
    G fetch -q origin
    # --no-track: with an upstream of origin/main a plain push would aim at main.
    G worktree add -q --no-track -b "$branch" "$dir" "$base" >&2
    # Untracked files the build needs. They are copied unread and stay ignored.
    for f in local.properties app/google-services.json; do
      if [ -f "$HARNESS_ROOT/$f" ]; then mkdir -p "$dir/$(dirname "$f")"; cp "$HARNESS_ROOT/$f" "$dir/$f"; fi
    done
    echo "$dir" ;;
  path) echo "$dir" ;;
  sync)
    branch="$(git -C "$dir" branch --show-current)"
    G fetch -q origin
    # A rebased branch that is already on GitHub would need a force push, which is not allowed.
    ! G show-ref -q "refs/remotes/origin/$branch" || stop "$branch is pushed; make a new branch from origin/$BASE_BRANCH and cherry-pick (recovery guide)"
    git -C "$dir" rebase "origin/$BASE_BRANCH" ;;
  done)
    branch="$(git -C "$dir" branch --show-current)"
    [ -n "$branch" ] || stop "$dir is on no branch; not removing"
    [ -z "$(git -C "$dir" status --porcelain)" ] || stop "uncommitted work in $dir; not removing"
    head="$(git -C "$dir" rev-parse HEAD)"
    # Merging rebases, so main holds other commit ids. The merged pull request names the last commit it took.
    merged="$(cd "$dir" && gh pr list --head "$branch" --state merged --json headRefOid --jq '.[].headRefOid')" || stop "can't ask GitHub about $branch; not removing"
    grep -qx "$head" <<< "$merged" || stop "$branch at $head is not merged; not removing"
    G worktree remove "$dir"; G branch -D "$branch" ;;
  list) G worktree list ;;
esac
