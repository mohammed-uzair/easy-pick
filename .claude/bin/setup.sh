#!/bin/bash
# Prepares a machine: installs the git hooks and lists what is missing. Safe to run again.
#   setup.sh          install the hooks, then check
#   setup.sh check    only check
# The hooks of every worktree live in the main checkout's .git and call .claude/bin/guard.sh there.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/config.sh"
GUARD="$HARNESS_ROOT/.claude/bin/guard.sh"
HOOKS="$(cd "$HARNESS_ROOT" && cd "$(git rev-parse --git-common-dir)" && pwd)/hooks"
missing=0
need() { echo "MISSING  $1"; missing=1; }
note() { echo "optional $1"; }

case "${1:-install}" in
  install)
    [ -x "$GUARD" ] || { echo "no $GUARD: the main checkout must be on a commit that has it" >&2; exit 1; }
    mkdir -p "$HOOKS" "$LOCAL_DIR"
    for mode in pre-commit commit-msg pre-push; do
      hook="$HOOKS/$mode"
      if [ -e "$hook" ] && ! grep -q 'guard\.sh' "$hook"; then
        echo "$hook is not ours; not replacing it" >&2; exit 1
      fi
      printf '#!/bin/bash\nexec "%s" %s "$@"\n' "$GUARD" "$mode" > "$hook"
      chmod +x "$hook"
    done
    echo "ok       git hooks installed" ;;
  check) ;;
  *) sed -n '2,5p' "$0" >&2; exit 64 ;;
esac

for mode in pre-commit commit-msg pre-push; do
  grep -qF "\"$GUARD\" $mode" "$HOOKS/$mode" 2>/dev/null && [ -x "$HOOKS/$mode" ] || need "git hook $mode that calls $GUARD: run setup.sh"
done
[ -n "$GIT_NAME" ] && [ -n "$GIT_EMAIL" ] || need "commit identity (git user.name and user.email): the owner sets it"
[ -f "$LOCAL_DIR/guard-patterns.sh" ] || need "$LOCAL_DIR/guard-patterns.sh: the owner writes PRIVATE_RE='name|name' and BRAND_RE='name' (extended regular expressions, never committed)"
[ -d "${HARNESS_JAVA_HOME:-/Applications/Android Studio.app/Contents/jbr/Contents/Home}" ] || need "JDK 25: install Android Studio or set HARNESS_JAVA_HOME"
[ -d "${ANDROID_HOME:-$HOME/Library/Android/sdk}" ] || need "Android SDK: install it with Android Studio or set ANDROID_HOME"
command -v python3 > /dev/null || need "python3, which the hooks need"
command -v gh > /dev/null && gh auth status > /dev/null 2>&1 || need "GitHub CLI, signed in: the owner runs 'gh auth login'"
[ -f "$HARNESS_ROOT/app/google-services.json" ] || note "app/google-services.json: without it the app builds with Firebase off"
[ -f "$LOCAL_DIR/config.sh" ] || note "$LOCAL_DIR/config.sh: pins GIT_NAME and GIT_EMAIL, else git's own setting counts"
[ $missing = 0 ] && echo "ok       ready"
exit $missing
