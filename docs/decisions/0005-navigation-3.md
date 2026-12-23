# 5. Navigation 3

## Context
Features must not depend on each other, yet screens have to link to each other.

## Decision
- Use Navigation 3 with serializable keys in `:core:navigation` that carry only ids and small values.
- Each module contributes its screens through a Hilt set, so `:app` does not list them.
- The shell keeps one back stack per tab.

## Consequences
- A feature navigates by key without knowing who shows it.
- The back stack is plain state the app owns.
- A key with no screen yet shows a placeholder; feature screens are planned.
