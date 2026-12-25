#!/usr/bin/env bash
# Fails when shipped code reads data from a paste or a file host, or answers requests itself.
set -euo pipefail
cd "$(dirname "$0")/.."

hosts='[Rr]aw\.[Gg]ithubusercontent\.com|[Pp]astebin'
interceptors='(^|[^A-Za-z0-9_])(Fake|Mock|Local)[A-Za-z0-9_]*Interceptor'

status=0
git grep -nE --untracked "$hosts|$interceptors" -- \
  ':(glob)**/src/main/**' ':(glob)**/src/debug/**' ':(glob)**/src/release/**' ':(glob)**/build.gradle.kts' \
  ':(exclude,glob)**/generated/baselineProfiles/**' ':(exclude).revamp' || status=$?

# git grep: 0 is a match, 1 is none, anything else means the search itself failed.
case "$status" in
  0)
    echo "Shipped code names a static or fake server above. Call the hosted server; keep fakes in tests." >&2
    exit 1
    ;;
  1) echo "Shipped code has no static or fake server." ;;
  *) exit "$status" ;;
esac
