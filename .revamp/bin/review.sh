#!/bin/bash
# Replaces pull request approval: a verdict is tied to the exact content of a diff.
#   review.sh id <task-id>                        fingerprint of the task's current diff
#   review.sh diff <task-id>                      the diff to review
#   review.sh record <task-id> APPROVED|CHANGES   stores the verdict; notes are read from stdin
#   review.sh check <task-id>                     exit 0 only if the current diff is APPROVED
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"; . "$ROOT/.revamp/config.sh"; ROOT="$REVAMP_ROOT"
[ $# -ge 2 ] || { sed -n '2,7p' "$0"; exit 64; }
WT="$("$ROOT/.revamp/bin/worktree.sh" path "$2")"; DIR="$ROOT/.revamp/state/reviews"; mkdir -p "$DIR"
base() { git -C "$WT" merge-base "$BASE_BRANCH" HEAD; }
# Hashes modes, old and new blob ids and paths: any change to a reviewed file, whitespace and binary included, voids it.
# No parents or line numbers, so it survives a rebase unless the base touched the same files (then review again).
fingerprint() { git -C "$WT" diff-tree -r -z --no-renames --no-abbrev --ignore-submodules=none "$(base)" HEAD | git hash-object --stdin; }
clean() { [ -z "$(git -C "$WT" status --porcelain)" ] || { echo "uncommitted changes in $WT; commit first" >&2; exit 1; }; }
case "$1" in
  id) clean; fingerprint ;;
  diff) git -C "$WT" diff --stat "$(base)" HEAD; git -C "$WT" diff "$(base)" HEAD ;;
  record) clean; case "$3" in APPROVED|CHANGES) ;; *) echo "verdict must be APPROVED or CHANGES" >&2; exit 64 ;; esac
    f="$DIR/$2.md"; { echo "## $(date '+%Y-%m-%d %H:%M') $3 $(fingerprint)"; cat; echo; } >> "$f"; echo "$f" ;;
  check) clean; f="$DIR/$2.md"; [ -f "$f" ] || { echo "$2 has no review" >&2; exit 1; }
    last="$(grep -E '^## [0-9-]+ [0-9:]+ (APPROVED|CHANGES) ' "$f" | tail -1)"; id="$(fingerprint)"
    case "$last" in *" APPROVED $id") echo "$2 approved" ;; *) echo "$2 not approved for its current content (last: $last; now: $id)" >&2; exit 1 ;; esac ;;
esac
