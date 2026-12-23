#!/usr/bin/env bash
# Fails when the lock files differ from what the build resolves now. It leaves the new files in place.
set -euo pipefail
cd "$(dirname "$0")/.."

# One line per lock file, tracked or not: checksum and path.
snapshot() {
  find . \( -name .git -o -name .gradle -o -name build \) -prune -o -type f -name '*.lockfile' -print |
    while IFS= read -r file; do
      printf '%s %s\n' "$(cksum <"$file" | tr ' ' -)" "$file"
    done |
    LC_ALL=C sort # comm needs whole lines in order
}

before="$(snapshot)"
./gradlew --console=plain lockDependencies --write-locks
after="$(snapshot)"

if [ "$before" != "$after" ]; then
  echo "Stale dependency lock files:" >&2
  LC_ALL=C comm -3 <(echo "$before") <(echo "$after") | awk 'NF {print "  " $NF}' | LC_ALL=C sort -u >&2
  echo "Run ./gradlew lockDependencies --write-locks and commit the changed files." >&2
  exit 1
fi
echo "Lock files are current."
