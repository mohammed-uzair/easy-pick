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
