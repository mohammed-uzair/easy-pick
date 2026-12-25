#!/bin/bash
# The only way agents run builds, so every result is comparable.
#   verify.sh quick :feature:routes :core:data   format + static analysis + unit tests of the named modules
#   verify.sh full                               what CI's quality job runs; required before a pull request
#   verify.sh gradle <args...>                   any other Gradle call with the right JDK
# Run it from inside the ticket's worktree. Full log: build/verify.log
# One build at a time across all worktrees: a later call waits its turn, first come, first served.
set -uo pipefail
BIN="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"; . "$BIN/config.sh"
TOP="$(git rev-parse --show-toplevel)" && cd "$TOP" || exit 1
export JAVA_HOME="${HARNESS_JAVA_HOME:-/Applications/Android Studio.app/Contents/jbr/Contents/Home}"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
mkdir -p build; LOG=build/verify.log
run() {
  echo "\$ ./gradlew $*" | tee "$LOG"
  ./gradlew --console=plain "$@" >> "$LOG" 2>&1; local rc=$?
  if [ $rc -ne 0 ]; then
    echo "FAILED (exit $rc). Relevant lines:"
    grep -nE '^e: |^w: .*error|FAILED|^\* What went wrong|error:|AssertionError|Execution failed|Could not resolve|Lint found' "$LOG" | head -40
    echo "Full log: $TOP/$LOG"
  else grep -E 'BUILD SUCCESSFUL|actionable' "$LOG"; fi
  return $rc
}
# The queue is one file per caller, t.<number>.<pid>, in the main checkout. The lowest live number builds.
# There is no separate lock to take over: a ticket whose process is gone is simply deleted.
QUEUE="$LOCAL_DIR/build-queue"; TICKET=""
alive() {
  local cmd; cmd="$(ps -ww -p "$1" -o command= 2>/dev/null)"
  case "$cmd" in *verify.sh*) return 0 ;; '') kill -0 "$1" 2>/dev/null ;; *) return 1 ;; esac   # else the PID was reused
}
number() { local n="${1##*/t.}"; echo "${n%%.*}"; }
acquire() {
  local f max n mine clash ahead said=""
  # Called from inside a run that already has its turn: waiting would deadlock.
  if [ -n "${VERIFY_QUEUE_PID:-}" ]; then
    for f in "$QUEUE"/t.*."$VERIFY_QUEUE_PID"; do [ -e "$f" ] && alive "$VERIFY_QUEUE_PID" && return 0; done
  fi
  mkdir -p "$QUEUE" || exit 1
  [ -f "$QUEUE/.gitignore" ] || echo '*' > "$QUEUE/.gitignore"   # keeps the queue out of git status
  trap '[ -z "$TICKET" ] || rm -f "$TICKET"' EXIT
  trap 'exit 129' HUP; trap 'exit 130' INT; trap 'exit 143' TERM
  # Take max+1, then back off if anyone holds that number or a higher one, so nobody can slip in ahead.
  while :; do
    max=0
    for f in "$QUEUE"/t.*; do [ -e "$f" ] || continue; n="$(number "$f")"; [ "$n" -le "$max" ] || max=$n; done
    mine=$((max + 1)); TICKET="$QUEUE/t.$mine.$$"; : > "$TICKET" || exit 1
    clash=0
    for f in "$QUEUE"/t.*; do
      [ -e "$f" ] && [ "$f" != "$TICKET" ] && [ "$(number "$f")" -ge "$mine" ] && clash=1
    done
    [ $clash = 1 ] || break
    rm -f "$TICKET"; sleep "0.$((RANDOM % 9 + 1))"
  done
  while :; do
    ahead=0
    for f in "$QUEUE"/t.*; do
      [ -e "$f" ] && [ "$(number "$f")" -lt "$mine" ] || continue
      if alive "${f##*.}"; then ahead=$((ahead + 1)); else rm -f "$f"; fi
    done
    [ $ahead -gt 0 ] || break
    if [ -z "$said" ] || [ $((SECONDS - said)) -ge "${VERIFY_QUEUE_NOTICE:-60}" ]; then
      echo "QUEUED: $ahead build(s) ahead. Waiting is normal; don't start a second one."; said=$SECONDS
    fi
    sleep "${VERIFY_QUEUE_POLL:-5}"
  done
  export VERIFY_QUEUE_PID=$$
}
case "${1:-}" in
  quick) [ $# -gt 1 ] || { echo "name at least one module"; exit 64; } ;;
  full|gradle) ;;
  *) sed -n '2,8p' "$0"; exit 64 ;;
esac
acquire
case "$1" in
  quick) shift
    tasks=(spotlessCheck); for m in "$@"; do tasks+=("$m:qualityQuick"); done; run "${tasks[@]}" ;;
  full) run qualityFull || exit
    # A branch cut before lock files existed has no script; CI has its own step, so a removed one still fails there.
    if [ -e config/check-locks.sh ]; then
      echo "\$ config/check-locks.sh"
      config/check-locks.sh >> "$LOG" 2>&1 || { sed -n '/^Stale dependency/,$p;/What went wrong/,+8p' "$LOG"; echo "Full log: $TOP/$LOG"; exit 1; }
    fi
    for check in config/check-time.sh config/check-no-mocks.sh; do
      [ -e "$check" ] || continue
      echo "\$ $check"
      "$check" 2>&1 | tee -a "$LOG" || exit 1
    done
    "$BIN/guard.sh" tree ;;
  gradle) shift; run "$@" ;;
esac
