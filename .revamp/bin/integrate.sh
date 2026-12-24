#!/bin/bash
# Moves one reviewed task onto the base branch. No pull request: this script is the gate.
#   integrate.sh <task-id> [--no-push]
# Order: rebase -> review still valid -> guard -> full verification -> review again -> push -> fast-forward.
# Moves a whole reviewed batch, built in the main checkout on batch/<name>, in one go:
#   integrate.sh --batch <name> [--no-push]
# Order: clean tree -> every task's review valid -> guard -> one full verification -> reviews again -> push -> fast-forward. No rebase.
# Both modes: a push needs the local base branch to equal origin's, so nothing unreviewed rides along. After --no-push
# the owner publishes by hand. Changes to the guard, its config, hooks or harness settings are refused: the owner commits those.
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"; . "$ROOT/.revamp/config.sh"; ROOT="$REVAMP_ROOT"; BIN="$ROOT/.revamp/bin"
batch=""; if [ "${1:-}" = "--batch" ]; then batch="${2:?batch name}"; shift; fi
id="${1:?task id}"; push=1; [ "${2:-}" = "--no-push" ] && push=0
lock="$ROOT/.revamp/state/integrate.lock"
mkdir "$lock" 2>/dev/null || { echo "another integration is running. NEXT: wait for it. If none is running, tell the user about $lock." >&2; exit 1; }
trap 'rmdir "$lock"' EXIT

# What protects the repository is never moved by this script. Any case: the file system may ignore it.
PROTECTED=(':(top,icase).revamp/bin/guard.sh' ':(top,icase).revamp/config.sh' ':(top,icase,glob)**/.claude/settings*.json'
  ':(top,icase,glob)**/.claude/hooks' ':(top,icase,glob)**/.claude/hooks/**'
  ':(top,icase,glob)**/.githooks/**' ':(top,icase,glob)**/.husky/**')
refuse_protected() { # $1 checkout $2 head. Every commit counts, also one that a later commit undoes.
  local hit; hit="$(git -C "$1" log -m --full-history --no-renames --format= --name-only "$BASE_BRANCH..$2" -- "${PROTECTED[@]}")"
  [ -z "$hit" ] || { echo "protected files changed:" >&2; printf '%s\n' "$hit" | sort -u >&2
    echo "NEXT: take these changes out of the commits and tell the user: only they commit these, by hand." >&2; exit 7; }
}
require_published() {
  [ $push = 0 ] || [ "$(git -C "$ROOT" rev-parse "refs/heads/$BASE_BRANCH")" = "$(git -C "$ROOT" rev-parse "refs/remotes/origin/$BASE_BRANCH")" ] ||
    { echo "local $BASE_BRANCH differs from origin/$BASE_BRANCH: it holds commits this run can't review. NEXT: tell the user, or use --no-push." >&2; exit 8; }
}

integrate_batch() {
  local branch="batch/$batch" base="refs/heads/$BASE_BRANCH" start head t
  clean_tree() { [ -z "$(git -C "$ROOT" status --porcelain --untracked-files=normal -- ':(top)' ':(top,exclude).revamp/state')" ]; }
  [ "$(git -C "$ROOT" branch --show-current)" = "$branch" ] || { echo "main checkout must be on $branch" >&2; exit 1; }
  [ -z "$(git -C "$ROOT" worktree list --porcelain | grep -x "branch $base")" ] || { echo "$BASE_BRANCH is checked out in a worktree; it can't be moved from here" >&2; exit 1; }
  clean_tree || { echo "uncommitted changes outside .revamp/state. NEXT: each owner commits its own paths, then review again." >&2; exit 1; }
  git -C "$ROOT" fetch -q origin "$BASE_BRANCH"
  if git -C "$ROOT" merge-base --is-ancestor "$base" "origin/$BASE_BRANCH"; then git -C "$ROOT" update-ref "$base" "origin/$BASE_BRANCH" "$(git -C "$ROOT" rev-parse "$base")"; fi
  require_published
  start="$(git -C "$ROOT" rev-parse "$base")"; head="$(git -C "$ROOT" rev-parse HEAD)"
  git -C "$ROOT" merge-base --is-ancestor "$base" "$head" && git -C "$ROOT" merge-base --is-ancestor "origin/$BASE_BRANCH" "$head" ||
    { echo "CONFLICT: $BASE_BRANCH moved. NEXT: once every owner is done, rebase $branch on it, then review again." >&2; exit 2; }
  refuse_protected "$ROOT" "$head"
  "$BIN/review.sh" check batch "$batch" || { echo "NEXT: run the reviewer agent on the tasks named above." >&2; exit 3; }
  ( cd "$ROOT" && "$BIN/guard.sh" range "$BASE_BRANCH" "$head" ) || { echo "NEXT: fix or reword the commit, then review again." >&2; exit 4; }
  ( cd "$ROOT" && "$BIN/verify.sh" full ) || { echo "NEXT: send each error to the owner of its module, commit, review those tasks again." >&2; exit 5; }
  # The build takes long and others share this checkout: what moves must be exactly what was reviewed and built.
  [ "$(git -C "$ROOT" rev-parse HEAD)" = "$head" ] && [ "$(git -C "$ROOT" rev-parse "$base")" = "$start" ] &&
    [ "$(git -C "$ROOT" branch --show-current)" = "$branch" ] && clean_tree ||
    { echo "the checkout changed during the build. NEXT: wait for every owner, then run this again." >&2; exit 6; }
  "$BIN/review.sh" check batch "$batch" || { echo "NEXT: a verdict changed during the build; see the tasks named above." >&2; exit 3; }
  # Push first: if it fails, the local base branch has not moved and this command can simply be run again.
  if [ $push = 1 ]; then REVAMP_GATE=1 git -C "$ROOT" push origin "$head:$base"; fi
  git -C "$ROOT" merge-base --is-ancestor "$base" "$head"
  git -C "$ROOT" update-ref "$base" "$head" "$start"
  mkdir -p "$ROOT/.revamp/state/integrated"
  for t in "batch-$batch" $(awk '$1 !~ /^#/ && NF { print $1 }' "$ROOT/.revamp/state/batches/$batch"); do echo "$head" > "$ROOT/.revamp/state/integrated/$t"; done
  echo "batch $batch integrated at $(git -C "$ROOT" rev-parse --short "$head"). NEXT: git switch $BASE_BRANCH"
}
if [ -n "$batch" ]; then integrate_batch; exit 0; fi

wt="$("$BIN/worktree.sh" path "$id")"; branch="$(git -C "$wt" branch --show-current)"
[ "$(git -C "$ROOT" branch --show-current)" = "$BASE_BRANCH" ] || { echo "main checkout must be on $BASE_BRANCH" >&2; exit 1; }
git -C "$ROOT" fetch -q origin "$BASE_BRANCH"
if git -C "$ROOT" merge-base --is-ancestor "$BASE_BRANCH" "origin/$BASE_BRANCH"; then git -C "$ROOT" merge -q --ff-only "origin/$BASE_BRANCH"; fi
require_published
start="$(git -C "$ROOT" rev-parse HEAD)"
"$BIN/worktree.sh" sync "$id" || { git -C "$wt" rebase --abort || true; echo "CONFLICT. NEXT: rebase in $wt keeping both intentions, run verify.sh full, then review again." >&2; exit 2; }
head="$(git -C "$wt" rev-parse HEAD)"
refuse_protected "$wt" "$head"
"$BIN/review.sh" check "$id" || { echo "NEXT: run the reviewer agent on $id again." >&2; exit 3; }
( cd "$wt" && "$BIN/guard.sh" range "$BASE_BRANCH" "$head" ) || { echo "NEXT: fix or reword the commit in $wt, then review again." >&2; exit 4; }
( cd "$wt" && "$BIN/verify.sh" full ) || { echo "NEXT: fix the cause in $wt, commit, then review again." >&2; exit 5; }
[ "$(git -C "$wt" rev-parse HEAD)" = "$head" ] && [ "$(git -C "$ROOT" rev-parse HEAD)" = "$start" ] &&
  [ "$(git -C "$ROOT" branch --show-current)" = "$BASE_BRANCH" ] ||
  { echo "a branch changed during the build. NEXT: run this again." >&2; exit 6; }
"$BIN/review.sh" check "$id" || { echo "NEXT: the verdict changed during the build; see above." >&2; exit 3; }
# Push first: if it fails, the local base branch has not moved and this command can simply be run again.
if [ $push = 1 ]; then REVAMP_GATE=1 git -C "$ROOT" push origin "$head:refs/heads/$BASE_BRANCH"; fi
git -C "$ROOT" merge -q --ff-only "$head"
mkdir -p "$ROOT/.revamp/state/integrated"; echo "$head" > "$ROOT/.revamp/state/integrated/$id"
echo "$id integrated at $(git -C "$ROOT" rev-parse --short HEAD)"
