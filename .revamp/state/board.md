# Board

Status: open, building, review, done, blocked. Only the orchestrator edits this file.

| Task | Title | Depends | Page | Status | Commit |
|---|---|---|---|---|---|
| P0-01 | Keep the old app readable | - | `02-foundation.md` | done | |
| P0-02 | Rename the main branch | P0-01 | `02-foundation.md` | done | |
| P0-03 | Repository settings | P0-02 | `02-foundation.md` | done | |
| P1-01 | New Gradle skeleton | P0-03 | `02-foundation.md` | done | 65222c6 |
| P1-02 | CI, updates and front page | P1-01 | `02-foundation.md` | done | 4f72e58 |
| P1-03 | Module rules and coverage scope | P1-01, P1-04 | `02-foundation.md` | done | 1297722 |
| P1-04 | Models, rules and contracts | P1-01 | `02-foundation.md` | done | b403c09 |
| P1-05 | Design system | P1-01 | `02-foundation.md` | done | e108063 |
| P1-06 | MVI base, navigation and app shell | P1-05 | `02-foundation.md` | done | 4cadc8c |
| P1-07 | Test kit | P1-04, P1-05 | `02-foundation.md` | done | 374e854 |
| P1-08 | Replace the history with one clean commit | P1-01, P1-02, P1-03, P1-04, P1-05, P1-06, P1-07, P1-09, P1-10, P1-11 | `02-foundation.md` | blocked | |
| P1-09 | Update the test-only Bouncy Castle | P1-01 | `02-foundation.md` | done | e8219c6 |
| P1-10 | Describe the project without history in the README | P1-02 | `02-foundation.md` | done | fb4ce22 |
| P1-11 | Lock dependency versions | P1-03, P1-06, P1-07, P1-09 | `02-foundation.md` | done | 182ca27 |
| P2-01 | API client | P1-04 | `03-data.md` | done | 3fd91df |
| P2-03 | Database | P1-04 | `03-data.md` | done | b8ba299 |
| P2-04 | Settings store | P1-04 | `03-data.md` | done | ce65781 |
| P2-05 | Repositories and sync | P1-07, P2-01, P2-03, P2-04, P2-06 | `03-data.md` | done | e7e1ea9 |
| P2-06 | Analytics | P1-04 | `03-data.md` | done | 4479b03 |
| P3-01 | Shared domain UI | P1-05, P1-07, P2-05 | `04-reference-feature.md` | done | 049df76 |
| P3-02 | Routes | P3-01, P1-06, P1-07 | `04-reference-feature.md` | done | a286427 |
| P3-03 | Freeze the pattern | P3-02 | `04-reference-feature.md` | done | c5f3a2c |
| P4-01 | Product list | P3-03 | `05-features.md` | done | 32f1202 |
| P4-02 | Pick sheet | P4-01 | `05-features.md` | building | |
| P4-03 | Statistics | P3-03 | `05-features.md` | done | 36e63ba |
| P4-04 | Settings | P3-03 | `05-features.md` | done | 2f5db32 |
| P4-05 | Home and onboarding | P4-04, P3-03 | `05-features.md` | building | |
| P4-06 | Tickets | P3-03 | `05-features.md` | done | eecfe92 |
| P5-01 | Scanner | P3-03 | `06-devices.md` | done | 40cc4f4 |
| P5-02 | Scan and voice in the lists | P5-01, P5-03, P4-02 | `06-devices.md` | open | |
| P5-03 | Large screens | P4-02, P4-03, P4-05, P4-06 | `06-devices.md` | open | |
| P5-04 | English and Arabic | P5-02, P5-03, P4-05, P4-06 | `06-devices.md` | open | |
| P5-05 | Accessibility pass | P5-04 | `06-devices.md` | open | |
| P6-01 | Release build | P5-05 | `07-release.md` | open | |
| P6-02 | Performance | P6-01 | `07-release.md` | open | |
| P6-03 | End-to-end test | P5-05 | `07-release.md` | open | |
| P6-04 | Connect Firebase | P2-06, P6-01 | `07-release.md` | open | |
| P6-06 | Connect Mixpanel and Aikido | P1-01, P2-06, P6-04 | `07-release.md` | open | |
| P6-08 | SonarQube Cloud | P1-11 | `07-release.md` | done | ac415c6 |
| P6-09 | Fix the SonarQube findings | P6-08 | `07-release.md` | done | ea1accf |
| P6-05 | README and repository page | P6-01, P6-02, P6-03, P6-04, P6-06 | `07-release.md` | open | |
| P6-07 | Remove the planning folder | all other tasks, P9 cards included | `07-release.md` | open | |

P1-08 is not run on its own: the one history replacement in P6-07 covers it. Its backup steps still apply there.
