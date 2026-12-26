#!/bin/bash
# Blocks anything that must never reach the public repo.
# Usage:
#   guard.sh pre-commit                 staged changes + identity
#   guard.sh commit-msg <file>          commit message
#   guard.sh pre-push                   reads git's pre-push stdin
#   guard.sh range <base> [head]        every commit and added line in base..head
#   guard.sh text <file>                PR title/body, release notes, any text to publish
#   guard.sh tree                       every tracked file in the current checkout
#   guard.sh protected <base> [head]    lists changes that only the owner may publish
set -u
export LC_ALL=C
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/config.sh"

# Names of assistants, vendors and models, and attribution phrases.
AI_RE='claude|anthropic|chatgpt|openai|copilot|gemini|cursor\.(sh|com|ai)|codex|co-authored-by|generated (with|by) .*(ai|agent|assistant|llm)|ai[- ](generated|assisted)|🤖'
MODEL_RE='(^|[^a-z])(sonnet|opus|haiku|llm|subagent)([^a-z]|$)'
# Private names and the former brand (the brand is allowed in deleted lines only).
# The patterns name what must not be published, so they live in an untracked file that sets both variables.
PRIVATE_RE=''; BRAND_RE=''
PATTERNS="$LOCAL_DIR/guard-patterns.sh"
[ -f "$PATTERNS" ] && . "$PATTERNS"
SECRET_RE='AIza[0-9A-Za-z_-]{30,}|-----BEGIN [A-Z ]*PRIVATE KEY|gh[pousr]_[0-9A-Za-z]{30,}|github_pat_[0-9A-Za-z_]{30,}|(store|key)Password *= *"[^"$]+"|(STORE|KEY)_PASSWORD *= *[^ $]+'
PATH_RE='/[U]sers/[a-z]+/'
FILE_RE='(^|/)(keystore\.properties|google-services\.json|local\.properties|[^/]*\.(jks|keystore|p12|pem)|\.env[^/]*|AGENTS\.md|\.mcp\.json|settings\.local\.json|\.DS_Store)(/|$)|^\.claude/(secrets|local)/|(^([^.]|\.[^c]).*/)CLAUDE[^/]*(/|$)|^CLAUDE\.(local|[^/]*\.local)[^/]*$'
# The only top-level dot folders that may be tracked. Any other one holds a tool's local data.
DOT_FOLDERS='claude|github'
# The development harness may name assistants and models; every other check applies to it too.
HARNESS=(':(top).claude' ':(top)CLAUDE.md')
OUTSIDE=(':(top,exclude).claude' ':(top,exclude)CLAUDE.md')
BIN=(':(exclude)*.png' ':(exclude)*.webp' ':(exclude)*.jar')
# What protects the repository. Agents may propose a change; the owner reads and pushes it. Any case: the file system may ignore it.
PROTECTED=(':(top,icase).claude/bin/guard.sh' ':(top,icase).claude/bin/config.sh' ':(top,icase).claude/bin/setup.sh'
  ':(top,icase,glob)**/.claude/settings*.json' ':(top,icase,glob)**/.claude/hooks' ':(top,icase,glob)**/.claude/hooks/**'
  ':(top,icase,glob)**/.githooks/**' ':(top,icase,glob)**/.husky/**')

# Checks run inside pipelines (subshells), so failures are recorded in a file: a variable would be lost.
FLAG="$(mktemp -t guard)" || exit 1
trap 'rm -f "$FLAG"' EXIT
# True in an agent's shell. The owner's own terminal is never restricted to a branch.
agent_shell() { [ "${CLAUDECODE:-0}" = "1" ]; }
# $1 message $2 details $3 how many lines of them to show
fail() { echo x >> "$FLAG"; echo "GUARD BLOCKED: $1" >&2; [ -n "${2:-}" ] && printf '%s\n' "$2" | head -n "${3:-5}" | cut -c1-160 | sed 's/^/    /' >&2; return 0; }

# Without the patterns the name checks find nothing. An agent must not take that for a pass.
check_patterns() {
  [ -f "$PATTERNS" ] && return 0
  if agent_shell; then fail "no $PATTERNS: private and former names can't be checked (recovery guide, 'Guard')"
  else echo "guard: no $PATTERNS, so private and former names are not checked" >&2; fi
}
# $1 label $2 pattern $3 message, stdin text. An empty pattern checks nothing.
match() { local hit; [ -n "$2" ] || return 0; hit="$(grep -aniE "$2")" && fail "$1: $3" "$hit"; return 0; }
check_text() { # $1 label, stdin text
  local text; text="$(cat)"
  printf '%s\n' "$text" | match "$1" "$AI_RE" "assistant/vendor name or attribution"
  printf '%s\n' "$text" | match "$1" "$MODEL_RE" "model or agent wording"
  printf '%s\n' "$text" | match "$1" "$PRIVATE_RE" "private name"
  printf '%s\n' "$text" | match "$1" "$BRAND_RE" "former brand name"
  return 0
}
check_code() { # $1 label $2 "harness" allows assistant names, stdin added lines
  local text hit; text="$(cat)"
  [ "${2:-}" = harness ] || printf '%s\n' "$text" | match "$1" "$AI_RE" "assistant/vendor name or attribution"
  printf '%s\n' "$text" | match "$1" "$PRIVATE_RE" "private name"
  printf '%s\n' "$text" | match "$1" "$BRAND_RE" "former brand name"
  printf '%s\n' "$text" | grep -aqE "$SECRET_RE" && fail "$1: looks like a secret (value not shown)"
  hit="$(printf '%s\n' "$text" | grep -anE "$PATH_RE")"     && fail "$1: absolute home path" "$hit"
  return 0
}
check_files() { # stdin file names that exist after the change
  local names hit; names="$(cat)"
  hit="$(printf '%s\n' "$names" | grep -aiE "$FILE_RE")" && fail "file must not be tracked" "$hit"
  hit="$(printf '%s\n' "$names" | grep -aE '^\.[^/]+/' | grep -avE "^\.($DOT_FOLDERS)/")" && fail "folder must not be tracked" "$hit"
  return 0
}
check_ident() { # $1 label $2 "Name <email>"
  [ "$2" = "$GIT_NAME <$GIT_EMAIL>" ] || fail "$1 is '$2', expected '$GIT_NAME <$GIT_EMAIL>'"
}
# Prints the commits of $1..$2 as "<base id>..<head id>". An end that names no commit would leave nothing
# to check, and nothing to check looks like a pass.
span() {
  local base head
  base="$([ -n "$1" ] && git rev-parse -q --verify "$1^{commit}" 2>/dev/null)" || { fail "base '$1' is not a commit, so nothing was checked"; return 1; }
  head="$([ -n "$2" ] && git rev-parse -q --verify "$2^{commit}" 2>/dev/null)" || { fail "head '$2' is not a commit, so nothing was checked"; return 1; }
  echo "$base..$head"
}
check_protected() { # $1 base $2 head. Every commit counts, also one that a later commit undoes.
  local range hit; range="$(span "$1" "$2")" || return 0
  hit="$(git log -m --full-history --no-renames --format= --name-only "$range" -- "${PROTECTED[@]}")" || { fail "can't read the commits $1..$2"; return 0; }
  [ -z "$hit" ] || fail "protected files changed; the owner reads and pushes these" "$(printf '%s\n' "$hit" | sort -u)" 1000
}
added() { sed -n '/^+++ /d; s/^+//p'; }

check_range() { # $1 base $2 head
  local range list sha; range="$(span "$1" "$2")" || return 0
  list="$(git rev-list "$range")" || { fail "can't read the commits $1..$2"; return 0; }
  [ -n "$list" ] || echo "guard: no commits in $1..$2" >&2
  for sha in $list; do
    git log -1 --format='%B' "$sha" | check_text "message of $(git rev-parse --short "$sha")"
    check_ident "author of $(git rev-parse --short "$sha")" "$(git log -1 --format='%an <%ae>' "$sha")"
    local committer; committer="$(git log -1 --format='%cn <%ce>' "$sha")"
    [ "$committer" = "GitHub <noreply""@github.com>" ] || check_ident "committer of $(git rev-parse --short "$sha")" "$committer"
    git show --format= --no-ext-diff --text -U0 "$sha" -- . "${OUTSIDE[@]}" "${BIN[@]}" | added | check_code "added lines in $(git rev-parse --short "$sha")"
    git show --format= --no-ext-diff --text -U0 "$sha" -- "${HARNESS[@]}" "${BIN[@]}" | added | check_code "added harness lines in $(git rev-parse --short "$sha")" harness
    git show --format= --name-only --diff-filter=ACMR "$sha" | check_files
  done
}

case "${1:-}" in pre-commit|commit-msg|pre-push|range|text|tree) check_patterns ;; esac
case "${1:-}" in
  pre-commit)
    check_ident "author"    "$(git var GIT_AUTHOR_IDENT    | sed -E 's/ [0-9]+ [+-][0-9]+$//')"
    check_ident "committer" "$(git var GIT_COMMITTER_IDENT | sed -E 's/ [0-9]+ [+-][0-9]+$//')"
    git diff --cached --name-only --diff-filter=ACMR | check_files
    git diff --cached --no-ext-diff --text -U0 -- . "${OUTSIDE[@]}" "${BIN[@]}" | added | check_code "staged lines"
    git diff --cached --no-ext-diff --text -U0 -- "${HARNESS[@]}" "${BIN[@]}" | added | check_code "staged harness lines" harness
    branch="$(git symbolic-ref --short -q HEAD || true)"
    [ "$branch" = "$BASE_BRANCH" ] && agent_shell && fail "agents don't commit on '$branch'; use a ticket branch in its own worktree (.claude/bin/worktree.sh)"
    ;;
  commit-msg) grep -v '^#' "$2" | check_text "commit message" ;;
  pre-push)
    while read -r _ local_sha remote_ref remote_sha; do
      case "$local_sha" in *[!0]*) ;; *) continue ;; esac   # branch deletion
      printf '%s\n' "$remote_ref" | check_text "branch name"
      [ "$remote_ref" = "refs/heads/$BASE_BRANCH" ] && agent_shell && fail "agents don't push $BASE_BRANCH; it changes only by merging a reviewed pull request"
      if git cat-file -e "$remote_sha^{commit}" 2>/dev/null; then base="$remote_sha"
      else base="$(git merge-base "origin/$BASE_BRANCH" "$local_sha")" ||
        { fail "$remote_ref shares no commit with origin/$BASE_BRANCH, so what is new can't be checked"; continue; }; fi
      check_range "$base" "$local_sha"
      if agent_shell; then check_protected "$base" "$local_sha"; fi
    done ;;
  range) check_range "${2:-}" "${3-HEAD}" ;;
  protected) check_protected "${2:-}" "${3-HEAD}" ;;
  text)  check_text "$2" < "$2" ;;
  tree)
    git ls-files | check_files
    [ -z "$BRAND_RE" ] || { hit="$(git ls-files | grep -iE "$BRAND_RE" | head -5)"; [ -n "$hit" ] && fail "former brand name in a path" "$hit"; }
    names="$PRIVATE_RE${PRIVATE_RE:+${BRAND_RE:+|}}$BRAND_RE"
    git ls-files -z -- . "${OUTSIDE[@]}" | xargs -0 grep -aIniE "$AI_RE${names:+|$names}" 2>/dev/null | check_code "tracked files"
    [ -z "$names" ] || git ls-files -z -- "${HARNESS[@]}" | xargs -0 grep -aIniE "$names" 2>/dev/null | check_code "harness files" harness
    hit="$(git ls-files -z | xargs -0 grep -aIlE "$SECRET_RE|$PATH_RE" 2>/dev/null)"
    [ -n "$hit" ] && fail "secret or home path in" "$hit"
    ;;
  *) sed -n '2,10p' "$0"; exit 64 ;;
esac
[ ! -s "$FLAG" ] || { echo "Fix the content. Never bypass this with --no-verify." >&2; exit 1; }
