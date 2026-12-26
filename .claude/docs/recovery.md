# When something goes wrong

Find the line that matches, do what it says. Three rules hold everywhere:
- Never get past a check by changing the check, skipping a hook, rewording a refused command, or handing it to another agent.
- The same failure twice after two different fixes: stop and report what you tried.
- Look before you delete or overwrite. Work that isn't yours is never touched.

## I don't know where I am
1. `git worktree list` and `git status`: the first entry is the main checkout, your ticket's folder is `<main checkout>-worktrees/appand-<n>`.
2. `git log --oneline origin/main..HEAD` shows what the ticket already has. `gh pr list --head <branch> --state all` shows its pull request.
3. The ticket in Jira says what is left. Its status and the pull request's comments say which step of the skill `run-ticket` comes next.
4. Continue from that step. Redo nothing that is committed, reviewed or merged.

| Off track | Do |
|---|---|
| Edited the main checkout or another ticket's worktree | Stop. If the edits are certainly yours, save them with `git diff > <scratchpad>/x.patch`, apply them in your worktree, then undo exactly those files. Else ask |
| Changed files outside the ticket | Undo them, report the idea |
| Ticket and code disagree | The code shows what is, the ticket what is wanted. If the ticket's facts are wrong, stop and report; the `planner` agent repairs it |
| Two rules disagree | Owner decisions, then project rules, then ticket, then skill. Report the conflict |
| Agent stopped or lost its context | Start a new one on the same worktree with the ticket key. Uncommitted work there is its predecessor's: read `git diff` first |
| Usage limit reached | Commit what is complete, leave the rest uncommitted, report the ticket, step and next action in one line. Whoever continues starts at the top of this section |

## Blocked
Something only the owner can give (path, decision, password, second factor, a denied permission): one line starting with `NEEDS INPUT:` to the main session, then wait. The main session passes it on at once. A refused tool call is a "no", not a puzzle. Do the parts that don't depend on it.

## Command refused by the hook
| Message | Do |
|---|---|
| Subagents never build | Report the modules to check. If you only wrote text that names a build script, use the Write or Edit tool instead of a shell heredoc |
| The git hooks must run | Fix what the guard reported. A long line that has `git`, `commit` and an option with an `n` in it is refused too: split unrelated commands |
| No force pushes | See "History" below |
| Only the main session opens and merges | Report the branch and its last commit; the coordinator does it after the review |
| git clean -x | Delete the build folders you mean, by name |

## Guard
| Message | Do |
|---|---|
| assistant/vendor name, model or agent wording | Reword. Only files in `.claude/` may name them, commit messages never |
| private name, former brand | Use an invented or neutral name |
| looks like a secret | Take it out. If it was ever pushed, tell the owner at once: it must be replaced, deleting is not enough |
| absolute home path | Use a relative path or derive it from `git worktree list` |
| file or folder must not be tracked | `git restore --staged <file>`; it stays local |
| author or committer is ... | The identity is the owner's to set. Ask, don't change git config |
| base or head is not a commit, or shares no commit | Nothing was checked. `git fetch origin`, then name an existing base. Still so: the branch doesn't come from `main`, see "History" |
| no guard-patterns.sh | The machine isn't set up: the owner puts the file into `.claude/local/` of the main checkout. `.claude/bin/setup.sh check` lists what else is missing |
| protected files changed | Hooks, guard and settings: the owner reads the change and pushes it |
| hook not found, `No such file or directory` on commit | The hooks point to a script that moved: the owner runs `.claude/bin/setup.sh` in the main checkout |

## Build
| Failure | Do |
|---|---|
| `QUEUED` | Normal. Wait, don't start a second build |
| Queue doesn't move | `ls .claude/local/build-queue` in the main checkout: the number behind the last dot is a process id. A dead one is skipped by itself; a live one is somebody's build |
| Wrong Java version, or Gradle can't find a JDK | Only `.claude/bin/verify.sh` picks the right one. Without Android Studio set `HARNESS_JAVA_HOME` |
| Lint crashes with an internal error on test sources | Known fault of the build tools: run the same command again. Twice in a row is a real failure |
| Formatting | `verify.sh gradle spotlessApply`, commit |
| Stale lock file | `verify.sh gradle lockDependencies --write-locks`, commit. A conflict in one: take either side, then regenerate |
| Module has no entry in `ModuleRules.kt` | See `.claude/docs/architecture.md`, "Who may depend on whom" |
| Coverage below 80 % | `tester` agent. Never lower the number |
| Screenshot differs | Open the `_compare.png`. Not intended: fix the code. Intended: record again and look at each image |
| Strange errors after a branch or version change | `verify.sh gradle clean`, once |
| Dependency can't be resolved | Network first, then the version in the catalog. Never add a repository |
| Green here, red in CI | CI tests the branch merged with `main`: build that merge in a throwaway worktree. Next suspects: a missing secret, the clock, image differences |

## Review and pull request
| Situation | Do |
|---|---|
| `CHANGES` | The implementer fixes all findings in new commits, build again, a new review of the new head |
| A finding looks wrong | Answer with file and line. The reviewer decides again; if both insist, the owner decides |
| `CHANGES` three times | Stop fixing. The `planner` agent repairs the ticket |
| Pushed after the approval | The approval is void, review again |
| Check pending or missing | Wait. `main` has no branch protection, so GitHub would let a red or unfinished one merge: only `gh pr checks` with no `fail` and no `pending` counts |
| Conflict with `main` | Branch never pushed: `.claude/bin/worktree.sh sync <key>`. Pushed: see "History" |
| `gh pr merge` says the head moved | Somebody pushed: review again. That is why the merge names the commit |
| Merge done, `main` turns red | Nothing else merges. Fix it with a new ticket, or revert the commits in a pull request |

## Push
| Failure | Do |
|---|---|
| HTTP 400, or the connection drops on a large push | Old git: put `GIT_CONFIG_PARAMETERS="'http.postBuffer=157286400' 'http.version=HTTP/1.1'"` in front of the push |
| A plain `git push` aims at `main` | The branch has `origin/main` as upstream: `git branch --unset-upstream`, then `git push -u origin <branch>`. `worktree.sh new` avoids it |
| Push to `main` refused | Right so: `main` changes only by merging a pull request |

## History
No force push, for nobody but the owner. If a pushed branch needs another history (conflict, a merge commit, a bad message), it gets a new branch in the same worktree. With nothing uncommitted there, and `<old>` for `ticket/<key>-<slug>`:
```bash
git -C <worktree> fetch origin
git -C <worktree> switch --no-track -c ticket/<key>-<slug>-2 origin/main
git -C <worktree> rev-list --reverse --no-merges --cherry-pick --right-only origin/main...<old>   # the commits to take
git -C <worktree> cherry-pick <those commits, in that order>
```
- "The previous cherry-pick is now empty": `main` has that commit already, `git cherry-pick --skip`.
- A conflict: solve it in the files, `git add` them, `git cherry-pick --continue`. In a lock file: regenerate it.
- A bad message: `git commit --amend` right after picking that commit, before the next one.

Then `git -C <worktree> diff <old> HEAD` shows only what came from `main`. Build, review, and the coordinator opens the new pull request, closes the old one with a link to it and deletes the old branch: `git -C <worktree> push origin --delete <old>`, then `git -C <worktree> branch -D <old>`. Left over, it looks like unmerged work.

## Device tests
| Failure | Do |
|---|---|
| Journey fails in CI | `gh run view <id> --log-failed`, then the uploaded report. Is it the journey or the emulator (no boot, install error)? Emulator: `gh run rerun <id> --failed`, once |
| The journey fails twice | Real until proven otherwise. Run it on the local emulator with the skill `run-app`. Never add a sleep or a retry to get it green |
| Fails only on some days | Something reads the real clock: tests use `TestClock` |
| Local emulator slow or black | Start it with `-gpu host` |

## Server
| Sign | Do |
|---|---|
| Debug app shows the offline state, network is fine | Staging: `get_deployment_status`, then `get_runtime_logs` of `api-staging` |
| Every call answers 401 | The app registers again once by itself. If it stays, the server lost its data or its key: tell the owner |
| Production is broken after a promotion | Roll back to the previous build (`.claude/docs/services.md`), with the owner's yes, then look for the cause on staging |
| Data is gone | There are no backups. Tell the owner first, try nothing |

## Harness
A page, skill or script here is wrong or out of date: finish your ticket by the code and the owner decisions, then report it. The coordinator files a ticket; `.claude/bin/skill-check.py` finds pages that name missing files.
