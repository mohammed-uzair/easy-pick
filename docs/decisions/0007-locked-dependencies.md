# 7. Locked dependency versions

## Context
A build should resolve the same libraries on every machine, including the ones that arrive transitively.

## Decision
- Keep declared versions in `gradle/libs.versions.toml`.
- Commit Gradle lock files for all modules, `build-logic` and the plugin classpaths.
- CI fails on a stale lock file and never rewrites it.

## Consequences
- A version change shows up in review as a change to the lock files.
- After changing a dependency, the files have to be rewritten with `./gradlew lockDependencies --write-locks`.
- Dependabot proposes updates every week.
