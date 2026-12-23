#!/bin/bash
# The only way agents run builds, so every result is comparable.
#   verify.sh quick :feature:routes :core:data   format + static analysis + unit tests of the named modules
#   verify.sh full                               what CI runs; required before integration
#   verify.sh gradle <args...>                   any other Gradle call with the right JDK
# Run it from inside the task worktree. Full log: build/verify.log
set -uo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"; . "$ROOT/.revamp/config.sh"
TOP="$(git rev-parse --show-toplevel)" && cd "$TOP" || exit 1
export JAVA_HOME="${REVAMP_JAVA_HOME:-/Applications/Android Studio.app/Contents/jbr/Contents/Home}"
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
case "${1:-}" in
  quick) shift; [ $# -gt 0 ] || { echo "name at least one module"; exit 64; }
    tasks=(spotlessCheck); for m in "$@"; do tasks+=("$m:qualityQuick"); done; run "${tasks[@]}" ;;
  full) run qualityFull || exit
    # A branch cut before lock files existed has no script; CI has its own step, so a removed one still fails there.
    if [ -e config/check-locks.sh ]; then
      echo "\$ config/check-locks.sh"
      config/check-locks.sh >> "$LOG" 2>&1 || { sed -n '/^Stale dependency/,$p;/What went wrong/,+8p' "$LOG"; echo "Full log: $TOP/$LOG"; exit 1; }
    fi
    "$ROOT/.revamp/bin/guard.sh" tree ;;
  gradle) shift; run "$@" ;;
  *) sed -n '2,7p' "$0"; exit 64 ;;
esac
