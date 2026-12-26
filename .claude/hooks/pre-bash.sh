#!/bin/bash
# Stops an agent from going around the repo rules. Exit 2 blocks the call and tells the agent why.
input="$(cat)"
cmd="$(printf '%s' "$input" | python3 -c 'import json,sys; print(json.load(sys.stdin).get("tool_input",{}).get("command",""))')"
deny() { echo "$1" >&2; exit 2; }
# Any failure of the check blocks, so it can't be skipped by breaking it.
printf '%s' "$input" | python3 -I "$(dirname "${BASH_SOURCE[0]}")/subagent-build.py"
case $? in
  0) ;;
  4) deny "Only the main session opens and merges pull requests. Report that the branch is ready." ;;
  *) deny "Subagents never build or compile: no verify.sh, gradle or gradlew. Report what needs checking; the main session builds. Only writing text that names them? Use the Write or Edit tool." ;;
esac
printf '%s' "$cmd" | grep -qE 'git .*(--no-verify|core\.hooksPath)|git .*commit( .*)? -[a-zA-Z]*n[a-zA-Z]*( |$)' && deny "The git hooks must run. Fix what the guard reports."
printf '%s' "$cmd" | grep -qE '_GATE=|CLAUDECODE=' && deny "The guard tells an agent's shell by this variable. Don't set it."
printf '%s' "$cmd" | grep -qE 'git .*push .*(--force|-f( |$)|\+)' && deny "No force pushes."
printf '%s' "$cmd" | grep -qE 'git .*clean .*-[a-zA-Z]*[xX]' && deny "git clean -x would delete this harness."
exit 0
