---
name: write-tests
description: Writes tests for Easy Pick that fail when behaviour breaks - state function, ViewModel, UI interaction and screenshot tests - with the helpers in core testing, and records and checks golden images. Use when a ticket asks for tests, a screen or ViewModel changed, or a screenshot check fails.
model: claude-sonnet-5-6
effort: medium
---
# Write tests

Test behaviour through public results: state, effects, calls on a fake, intents sent. Use fakes, not mocks: a test that only checks which method was called passes while the app is broken.

Compiled examples: `$H/feature/routes/src/test/`. The code to copy is in [references/examples.md](references/examples.md).

File paths above the code blocks in the reference files are relative to `$H`.

A subagent writes the tests but runs nothing: no `verify.sh`, no recording, no break-and-see-fail run. The main session runs them and records the images; then open every PNG of your module and commit it. Make sure by reading that each test asserts what its line protects; the reviewer checks that.

## Which test
| Question | Test | Runs on |
|---|---|---|
| What does the screen show for this data and input? | State function, plain JUnit | JVM |
| What happens after an intent: calls, effects, order, double tap? | ViewModel with fake and Turbine | JVM |
| Does a tap or typing send the right intent? Does the Route handle effects? | Compose UI test | Robolectric |
| Does each state look right, in light, dark, large text, Arabic? | Screenshot test | Robolectric |

Changed a dependency or a version? End with `$H/.claude/bin/verify.sh gradle lockDependencies --write-locks` and commit the changed lock files.

## Helpers in `:core:testing`
| Helper | Use |
|---|---|
| `MainDispatcherRule` | Every ViewModel test. New coroutines are queued: call `runCurrent()` to run them |
| One fake per repository (`FakeRouteRepository`, `FakePickingRepository` and so on) | `emit(...)` changes the data; an `on<Call>` lambda (`onRefreshRoutes`, `onClaim`) fails a call or holds it open with a `CompletableDeferred`; recorded calls (`claimedNumbers`, `refreshRoutesCount`) |
| `assertAccessible()` | Once for each state a UI test builds: every control has a label and is at least 48 dp. Fix what it finds |
| `TestClock`, `TEST_NOW`, `TEST_ZONE` (`:core:testclock`) | Wherever code takes a `Clock` or `TimeZone`. No test reads the system time |
| `ScreenshotTest` | Base class; `capture(name, fontScale, layoutDirection) { }` writes the light and dark image |

A new repository gets a fake of the same kind there, in a ticket whose "Files" include `core/testing/**`.

## Names
A sentence in backticks that states the behaviour: `a failed refresh keeps the content and reports the error`. For a bug, name the correct behaviour, not the bug number.

## Cover at least
First load, failure with and without content, retry, each action's success and failure, double tap on anything that calls a repository, and every bug the ticket lists.

## Traps
| Symptom | Cause and fix |
|---|---|
| State is still the initial one | Nothing collects it: use `state.test { }`, then `runCurrent()` and `expectMostRecentItem()` |
| "Unconsumed events" after `turbineScope` | Await each effect, or `cancelAndIgnoreRemainingEvents()` on the state turbine |
| A snackbar is gone before the assert | Set `composeRule.mainClock.autoAdvance = false` and advance by hand |
| Robolectric fails to start | A UI test needs `@Config(sdk = [37], application = Application::class)`; `ScreenshotTest` has it already |

## Screenshots
Goldens live in `src/test/screenshots/` of the module and are committed.

1. Record: `$H/.claude/bin/verify.sh gradle :feature:x:recordRoborazziDebug`
2. Open every new or changed PNG. A recorded golden is accepted as correct, so a wrong one hides the bug.
3. Check: `$H/.claude/bin/verify.sh gradle :feature:x:verifyRoborazziDebug`

Builds are queued one at a time: a waiting command is normal, so don't start a second one; run long ones in the background.

`verify.sh quick` runs the tests without comparing images; only `verifyRoborazziDebug` and `qualityFull` compare. After a failure, look at the `_compare.png` under the module's `build/outputs/roborazzi/`. Record again only when the change is intended.

`ScreenshotTest` sets `CHANGE_THRESHOLD = 0.0001f`, which allows 0.01 % of pixels to differ, for text edges that render differently on the CI machine. Don't raise it to get green.

## Show that a test can fail
For each new behaviour test, break the line it protects (remove the guard, drop the `error =` assignment), run the test, see it fail, then restore the line. A test that stays green proves nothing: strengthen it. For screenshots, change one visible string, run the check, see it fail, restore.
