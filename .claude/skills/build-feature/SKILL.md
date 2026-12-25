---
name: build-feature
description: Builds a screen of Easy Pick from a task card - contract, ViewModel, Compose screen, Navigation 3 entry, strings and previews - in the shape of the compiled reference feature. Use when a task card adds or changes a screen, sheet or destination in a feature module, and whenever code under feature/ or core/ui changes.
model: claude-sonnet-5-6
effort: medium
---
# Build a feature

A subagent runs no build, in a batch or not: skip every `verify.sh` step here and report what the main session should run.

The reference feature is `$H/feature/routes/`: contract, ViewModel, screen, dialogs, filter, navigation and tests. Copy its shape. Its APIs (Navigation 3, Material 3, lifecycle) are newer than what you remember, so take signatures from the code, never from memory.

File paths above the code blocks in the reference files are relative to `$H`.

Read before writing:
- [references/mvi.md](references/mvi.md): contract, ViewModel, state function, effects
- [references/compose.md](references/compose.md): screen, states, tokens, insets, accessibility, previews
- [references/navigation.md](references/navigation.md): keys, entries, assisted injection, sheets

## Workflow
Do the steps in order. Don't start one until the check of the step before holds.

In a batch, run no build: skip every check and command below that calls `verify.sh`, and check by reading the code instead. The one batch build compiles, tests, formats and records images; fix what it sends back for your module. A missing key or shared piece belongs to the shared step: report it.

1. **List the behaviour.** From the card and its spec sections, write down every screen state, user action and one-time event.
   Check: each one has a home: a state field, an intent or an effect.
2. **Keys.** Add missing keys to `core/navigation/.../Keys.kt`. If the card doesn't own that file, stop and report.
   Check: keys carry ids only.
3. **Contract** (`XContract.kt`): state with defaults, intents named after what the user did, effects.
   Check: `XState()` is a correct first frame.
4. **ViewModel** (`XViewModel.kt`) with its pure state function.
   Check: the state function and ViewModel tests pass (skill `write-tests`).
5. **Screen** (`XScreen.kt`): Route, stateless Screen, private pieces, samples, previews. Add every string to `values/` and `values-ar/`.
   Check: there is a sample, and so a preview, for each state from step 1.
6. **Navigation** (`XNavigation.kt`): one entry per key.
   Check: `$H/.revamp/bin/verify.sh gradle :app:assembleDebug` succeeds. A wrong Hilt or key setup only shows here.
7. **UI and screenshot tests** (skill `write-tests`). Open every PNG and look at it.
   Check: no cut-off text, no left-aligned Arabic, dark images are dark.
8. `$H/.revamp/bin/verify.sh gradle spotlessApply`, then `$H/.revamp/bin/verify.sh quick :feature:x`, then `$H/.revamp/bin/verify.sh gradle :feature:x:qualityFull` (lint and images).
   Builds are queued one at a time: a waiting command is normal, so don't start a second one; run long ones in the background.
   Check: all succeed. Fix the cause, never suppress.

Changed a dependency or a version? End with `$H/.revamp/bin/verify.sh gradle lockDependencies --write-locks` and commit the changed lock files.

## Easy to get wrong
| Do | Because |
|---|---|
| Keep only what the user or a running call changed in the ViewModel; combine it with the repository flow | A copied list goes stale when the database changes |
| Set the busy flag before `viewModelScope.launch` | A double tap arrives before the coroutine runs |
| Treat a refresh as running until the query started after it has answered | Otherwise one frame says the list is empty |
| When polling succeeds again, load what failed and clear the error | The offline banner stays on a working connection |
| Keep typed search text in `SavedStateHandle` | The field restores its text after process death, and the list would not match it |
| Put the shown name in the UI model with `displayedName` | A second copy of the language rule drifts from search and sort |
| Launch `showSnackbar` in a separate scope | It suspends, and the next effect would wait |
| Use `SearchField` of the design system | Text fed back through a flow drops characters |
| Wrap clicks that navigate in `dropUnlessResumed` | A tap during the transition opens the screen twice |
| Use the `ListItem(onClick = ...)` overload | The `headlineContent` overload is deprecated |
| Name the Hilt object like its file, `XNavigation` | ktlint rejects a file whose only declaration has another name |
| Give a second destination its own `YScreen.kt` | detekt allows 11 functions per file, previews included |
| Read strings in callbacks with `LocalResources.current` | Compose lint rejects `LocalContext.current.getString` |
| Paint a status with `StatusChip` | Colour alone is not a signal |
| Depend on repository interfaces only | A feature can't see `:core:data`, network or database |

## Rules from review
- A test whose name says "with and without X" acts and asserts in both cases.
- No `@field:` or other use-site target on a qualifier annotation unless the compiler needs it.

## When the reference doesn't show it
- A confirmation or information dialog is state (`dialog: XDialog?`), drawn by the Screen, closed by an intent. A dialog that is its own destination uses `DialogSceneStrategy`, already installed in `:app`.
- Error texts: `AppError.toUiText()` of `:core:ui`.
- A destination with arguments or a bottom sheet: see the navigation reference.
- Anything else: read the library's documentation or sources. If that doesn't settle it, stop and report.
