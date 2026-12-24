# 1. Modules with enforced boundaries

## Context
Layering that only exists as a convention erodes with time.

## Decision
- Split the app into `:app`, `:core:*` and `:feature:*` modules.
- Configure them with convention plugins in `build-logic`, so a module lists little more than its dependencies.
- Keep an allow-list of dependencies per module; `checkModuleDependencies` fails on anything else.
- Keep domain models and rules in plain Kotlin modules.

## Consequences
- A wrong dependency fails the quality checks instead of waiting for a reviewer.
- Features can't reach each other or the storage and network code.
- A new module other than a feature needs an entry in the allow-list.
