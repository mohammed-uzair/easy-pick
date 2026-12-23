# Single source of truth for the harness. Sourced by every script in .revamp/bin.
# The root is always the main checkout, also when a script runs from a task worktree.
_cfg="$(cd "$(dirname "${BASH_SOURCE[0]:-$0}")" && pwd)"
REVAMP_ROOT="$(env -u GIT_DIR -u GIT_WORK_TREE -u GIT_COMMON_DIR git -C "$_cfg" worktree list --porcelain 2>/dev/null | sed -n '1s/^worktree //p')"
[ -n "$REVAMP_ROOT" ] || REVAMP_ROOT="${_cfg%/.revamp}"
WORKTREES_DIR="$REVAMP_ROOT-worktrees"
LEGACY_DIR="$WORKTREES_DIR/legacy"          # read-only checkout of the 2022 app
GH_REPO="mohammed-uzair/easy-pick"
BASE_BRANCH="main"
# The only identity allowed to commit. .revamp/local/config.sh (untracked) pins it; without it the configured one counts.
GIT_NAME="$(git -C "$REVAMP_ROOT" config user.name)"
GIT_EMAIL="$(git -C "$REVAMP_ROOT" config user.email)"
[ -f "$REVAMP_ROOT/.revamp/local/config.sh" ] && . "$REVAMP_ROOT/.revamp/local/config.sh"
MAX_PARALLEL_IMPLEMENTERS=3                  # each one runs its own Gradle daemon
