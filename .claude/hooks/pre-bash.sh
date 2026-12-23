#!/bin/bash
# Stops an agent from going around the repo rules. Exit 2 blocks the call and tells the agent why.
cmd="$(python3 -c 'import json,sys; print(json.load(sys.stdin).get("tool_input",{}).get("command",""))')"
deny() { echo "$1" >&2; exit 2; }
printf '%s' "$cmd" | grep -qE 'git .*(--no-verify|core\.hooksPath)|git .*commit .* -[a-zA-Z]*n[a-zA-Z]* ' && deny "The git hooks must run. Fix what the guard reports."
printf '%s' "$cmd" | grep -qE 'REVAMP_GATE=|CLAUDECODE=' && ! printf '%s' "$cmd" | grep -q 'integrate\.sh' && deny "Only .revamp/bin/integrate.sh may open the gate."
printf '%s' "$cmd" | grep -qE 'git .*push .*(--force|-f( |$)|\+)' && deny "No force pushes."
printf '%s' "$cmd" | grep -qE 'git .*clean .*-[a-zA-Z]*[xX]' && deny "git clean -x would delete this harness."
printf '%s' "$cmd" | grep -qE 'gh pr create' && deny "This project has no pull requests except Dependabot's. Use review.sh and integrate.sh."
exit 0
