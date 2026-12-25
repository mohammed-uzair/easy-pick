# Paths and names for the scripts in .claude/bin, which all source this file.
# The root is always the main checkout, also when a script runs from a ticket worktree.
_cfg="$(cd "$(dirname "${BASH_SOURCE[0]:-$0}")" && pwd)"
HARNESS_ROOT="$(env -u GIT_DIR -u GIT_WORK_TREE -u GIT_COMMON_DIR git -C "$_cfg" worktree list --porcelain 2>/dev/null | sed -n '1s/^worktree //p')"
[ -n "$HARNESS_ROOT" ] || HARNESS_ROOT="${_cfg%/.claude/bin}"
WORKTREES_DIR="$HARNESS_ROOT-worktrees"
BASE_BRANCH="main"
# Untracked, only in the main checkout: config.sh, guard-patterns.sh and the build queue.
LOCAL_DIR="$HARNESS_ROOT/.claude/local"
# The only identity allowed to commit. $LOCAL_DIR/config.sh pins it; without it the configured one counts.
GIT_NAME="$(git -C "$HARNESS_ROOT" config user.name)"
GIT_EMAIL="$(git -C "$HARNESS_ROOT" config user.email)"
if [ -f "$LOCAL_DIR/config.sh" ]; then . "$LOCAL_DIR/config.sh"; fi
