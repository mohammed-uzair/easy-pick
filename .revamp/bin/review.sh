#!/bin/bash
# Replaces pull request approval: a verdict is tied to the exact content of a diff.
#   review.sh id <task-id>                        fingerprint of the task's current diff
#   review.sh diff <task-id>                      the diff to review
#   review.sh record <task-id> APPROVED|CHANGES   stores the verdict; notes are read from stdin
#   review.sh check <task-id>                     exit 0 only if the current diff is APPROVED
# Batch mode: the main checkout is on batch/<name>; .revamp/state/batches/<name> has one line per task: <task-id> <path> [path...]
#   review.sh id|diff batch <name> [task-id]      one task's paths, or the whole batch
#   review.sh record batch <name> <task-id> APPROVED|CHANGES
#   review.sh check batch <name> [task-id]        without a task: every task approved and every changed file belongs to one
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"; . "$ROOT/.revamp/config.sh"; ROOT="$REVAMP_ROOT"
usage() { sed -n '2,10p' "$0"; exit 64; }
[ $# -ge 2 ] || usage
DIR="$ROOT/.revamp/state/reviews"; mkdir -p "$DIR"
if [ "$2" = batch ]; then WT="$ROOT"; else WT="$("$ROOT/.revamp/bin/worktree.sh" path "$2")"; fi
base() { git -C "$WT" merge-base "$BASE_BRANCH" HEAD; }
# Hashes modes, old and new blob ids and paths: any change to a reviewed file, whitespace and binary included, voids it.
# No parents or line numbers, so it survives a rebase unless the base touched the same files (then review again).
fingerprint() { git -C "$WT" diff-tree -r -z --no-renames --no-abbrev --ignore-submodules=none "$(base)" HEAD -- "$@" | git hash-object --stdin; }
clean() { [ -z "$(git -C "$WT" status --porcelain)" ] || { echo "uncommitted changes in $WT; commit first" >&2; exit 1; }; }
verdict() { case "$1" in APPROVED|CHANGES) ;; *) echo "verdict must be APPROVED or CHANGES" >&2; exit 64 ;; esac; }
store() { { echo "## $(date '+%Y-%m-%d %H:%M') $2 $3"; cat; echo; } >> "$1"; echo "$1"; }
approved() { # $1 label $2 review file $3 current fingerprint
  local last; [ -f "$2" ] || { echo "$1 has no review" >&2; return 1; }
  last="$(grep -E '^## [0-9-]+ [0-9:]+ (APPROVED|CHANGES) ' "$2" | tail -1)"
  case "$last" in *" APPROVED $3") echo "$1 approved" ;; *) echo "$1 not approved for its current content (last: $last; now: $3)" >&2; return 1 ;; esac
}

# Batch mode. .revamp/state is bookkeeping written while the batch runs: never part of a verdict or of the clean check.
STATE=':(top,exclude).revamp/state'
tasks() { awk '$1 !~ /^#/ && NF { print $1 }' "$MANIFEST"; }
spec() { # $1 task -> SPEC, the pathspec of what it owns
  local p; SPEC=()
  while IFS= read -r p; do SPEC+=(":(top,literal)$p"); done < <(awk -v t="$1" '$1 == t { for (i = 2; i <= NF; i++) print $i }' "$MANIFEST")
  [ ${#SPEC[@]} -gt 0 ] || { echo "$1 is not in $MANIFEST" >&2; exit 1; }
  SPEC+=("$STATE")
}
changed() { git -C "$WT" diff-tree -r --no-renames --name-only --ignore-submodules=none "$(base)" HEAD -- "$@"; }
unmodified() { # pathspecs
  local dirty; dirty="$(git -C "$WT" status --porcelain --untracked-files=normal -- "$@")"
  [ -z "$dirty" ] || { printf 'uncommitted changes; commit first:\n%s\n' "$dirty" >&2; exit 1; }
}
check_task() {
  local files now; spec "$1"; files="$(changed "${SPEC[@]}")"
  [ -n "$files" ] || { echo "$1 changed nothing in its paths" >&2; return 1; }
  now="$(fingerprint "${SPEC[@]}")"; approved "$1" "$DIR/batch-$NAME.$1.md" "$now"
}
batch() { # $1 command $2 name [$3 task] [$4 verdict]
  local cmd="$1" t all owned="" missing bad=0 now f
  NAME="$2"; t="${3:-}"; MANIFEST="$ROOT/.revamp/state/batches/$NAME"
  [[ "$NAME" =~ ^[a-z0-9][a-z0-9-]*$ ]] || usage
  [ "$(git -C "$WT" branch --show-current)" = "batch/$NAME" ] || { echo "the main checkout must be on batch/$NAME" >&2; exit 1; }
  [ -f "$MANIFEST" ] || { echo "no task list: $MANIFEST" >&2; exit 1; }
  awk '$1 !~ /^#/ && NF && (NF < 2 || $1 !~ /^[A-Za-z0-9][A-Za-z0-9_-]*$/ || seen[$1]++) { bad = 1 } END { exit bad }' "$MANIFEST" &&
    [ -n "$(tasks)" ] || { echo "bad task list $MANIFEST: one line per task, '<task-id> <path> [path...]', ids unique" >&2; exit 1; }
  case "$cmd" in
    id) if [ -n "$t" ]; then spec "$t"; unmodified "${SPEC[@]}"; fingerprint "${SPEC[@]}"; else unmodified ':(top)' "$STATE"; fingerprint ':(top)' "$STATE"; fi ;;
    diff) if [ -n "$t" ]; then spec "$t"; else SPEC=(':(top)' "$STATE"); fi
      git -C "$WT" diff --stat "$(base)" HEAD -- "${SPEC[@]}"; git -C "$WT" diff "$(base)" HEAD -- "${SPEC[@]}" ;;
    record) [ -n "$t" ] && [ $# -ge 4 ] || usage; verdict "$4"; spec "$t"; unmodified "${SPEC[@]}"
      [ -n "$(changed "${SPEC[@]}")" ] || { echo "$t changed nothing in its paths" >&2; exit 1; }
      now="$(fingerprint "${SPEC[@]}")"; store "$DIR/batch-$NAME.$t.md" "$4" "$now" ;;
    check) if [ -n "$t" ]; then spec "$t"; unmodified "${SPEC[@]}"; check_task "$t"; return; fi
      unmodified ':(top)' "$STATE"
      all="$(changed ':(top)' "$STATE")"; [ -n "$all" ] || { echo "batch/$NAME has nothing to integrate" >&2; exit 1; }
      for t in $(tasks); do
        check_task "$t" || bad=1
        spec "$t"; f="$(changed "${SPEC[@]}")"; owned="$owned$f"$'\n'
      done
      missing="$(comm -23 <(printf '%s\n' "$all" | sort -u) <(printf '%s\n' "$owned" | sort -u))"
      [ -z "$missing" ] || { printf 'changed but owned by no task, so never reviewed:\n%s\n' "$missing" >&2; bad=1; }
      return $bad ;;
    *) usage ;;
  esac
}
if [ "$2" = batch ]; then [ $# -ge 3 ] || usage; batch "$1" "${@:3}"; exit; fi

case "$1" in
  id) clean; fingerprint ;;
  diff) git -C "$WT" diff --stat "$(base)" HEAD; git -C "$WT" diff "$(base)" HEAD ;;
  record) clean; verdict "$3"; now="$(fingerprint)"; store "$DIR/$2.md" "$3" "$now" ;;
  check) clean; now="$(fingerprint)"; approved "$2" "$DIR/$2.md" "$now" ;;
  *) usage ;;
esac
