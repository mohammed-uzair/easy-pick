# Plan changes

| Date | Card | Change | Why |
|---|---|---|---|
| 2026-12-23 | P0-01 to P1-07 | Added `02-foundation.md` | Page was missing |
| 2026-12-23 | P2-06, P6-06 | Mixpanel as third tracker, runbook and card for Mixpanel and Aikido | Owner decision |
| 2026-12-23 | Architecture 4 | Input flow and state builder replace the reducer | Same shape as the reference build |
| 2026-12-23 | Architecture 2, 3, P5-01 | `:core:common` is an Android module; the scanner installs its own entry, features don't depend on it | Hilt bindings need it; Routes needed the scanner too but wasn't allowed to |
| 2026-12-23 | Architecture 9 | Four neutral status styles | The design system must not know the domain |
| 2026-12-23 | P2-02, P2-05, P4-04 | Demo options, server address, device id and consent have an owner | No card implemented them |
| 2026-12-23 | P2-06, runbook-firebase | Consent decides in every build type; four Firebase apps | DebugView needs a debug build; the demo variants had no app |
| 2026-12-23 | P4-04, P4-05, P5-03 | Way into Tickets, owned files in `:app` and picking | Tickets could not be reached; steps touched files the cards didn't own |
| 2026-12-23 | P5-02 | Depends on P5-03 | Both change `feature/picking` |
| 2026-12-23 | P6-02 | Path of the baseline profile | Differs from the plugin's output |
| 2026-12-23 | All waves | Exact dependencies, demo checks | `run-wave` and `qa` need them |
| 2026-12-23 | P1-08, P2-01 to P2-06 | New card: one clean commit after wave 1; data cards depend on it | Owner decision |
| 2026-12-23 | Architecture 6, P2-01 to P2-03, data spec | `ServerFailure` for 5xx, no `INTERNAL_ERROR`, Room 3 converter and driver notes | Match the compiled reference code |
- 2026-12-23, P1-05, P1-07, P2-01, P2-03, P2-04, P2-05, P3-01, P3-02, P4-01: fixed the screenshot threshold and fake shape, and decided the points an implementer would have had to guess (`state/decisions.md`). Why: harness review.
- 2026-12-23, 09, P1-01: added `mock-api/` with the static responses; P1-01 leaves it alone. Why: owner decision.
- 2026-12-23, architecture 2, 3, 7, 10, P1-01, P1-04, P1-06, P2-01, P2-03 to P2-05, P4-01, P4-04, P5-04, P6-01 to P6-05, 08, 09: no flavors, the app reads from GitHub, writes are answered on the device, local tables keep the user's changes; P2-02, P7-01 and P7-02 removed. Why: owner decision.
- 2026-12-23, architecture 7, P1-04, P2-01, P2-04, P2-05, P4-03: statistics ranges count back from the newest date in the data; `X-Device-Id` and the device id removed; papers saved rule confirmed. Why: owner decision.
- 2026-12-23, architecture 9, P1-05, P2-04, P4-04, P4-05: light and dark only, dynamic colour removed. Why: owner decision.
- 2026-12-23, P1-10, P6-05, P6-07, drafts: no public text about a revamp, rebuild or earlier version; new last card removes `.revamp`. Why: owner decision.
- 2026-12-23, P6-07, P1-06: P6-07 ends with a second history rewrite, pushed by the owner; P1-06 also owns the test dependencies in `app/build.gradle.kts`. Why: owner decision.
- 2026-12-23, P1-11, P1-08: new card for Gradle dependency lock files; P1-08 also depends on P1-09 to P1-11. Why: owner decision.
