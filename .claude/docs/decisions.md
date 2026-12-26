# Owner decisions in force

Only the owner changes these. A ticket that conflicts with one stops and asks. A new decision replaces its row here, in the pull request that follows it; technical choices go into `docs/decisions/` as a numbered record.

## Product
| Topic | Decision |
|---|---|
| Name | "Easy Pick", id `com.mohammeduzair.easypick`, repository `easy-pick` |
| Purpose | A production-ready app that shows recruiters and engineers good Android and system design. Describe it as a product, never as a demo |
| Public wording | Describe the app as it is now, without the history of the project |
| Languages | English (default) and machine-translated Arabic, nothing else |
| Themes | System, Light, Dark. No dynamic colour |
| Links | The app doesn't use the owner's website or domain, for links, files or the server |
| Seed data | Invented names only |
| Voice | Push-to-talk only, never always listening |

## Technology
| Topic | Decision |
|---|---|
| Versions | Latest stable, one exception in `.claude/docs/versions.md` |
| Build types | `debug` and `release` only; no flavors, no fake server, no server address setting |
| Server | Easy Pick's own on Northflank: staging and production. `mock-api/v1/` is test data only |
| Protocols | REST now. GraphQL, WebSockets and server-sent events later, each with its own use case in the app (APPAND-70) |
| Identity | No accounts, no device id. An anonymous installation token |
| Papers saved | The server counts, the device keeps no count |
| Backend repository | `easy-pick-backend` is private, without CI and repository rules; its production code is tested locally. Who may open it: `.claude/docs/services.md`. No database backups, by choice |
| Lock files | Committed for every module; a stale one fails CI, and CI never writes |

## Services
| Topic | Decision |
|---|---|
| Cost | Free plans only. Never add a card, start a trial or accept terms for the owner |
| Analytics | Firebase Analytics and Crashlytics, and Mixpanel (EU) when a token exists. No session replay, no autocapture. Consent is off by default in every build type |
| Keys | Always newly created for this app. A value found in a file or in git history is never used |

## Way of working
| Topic | Decision |
|---|---|
| Changes | One ticket, one branch, one reviewed pull request. The main session writes no app code, agents do |
| Agents and skills | All run on `claude-sonnet-5-6` with medium effort; `.claude/bin/skill-check.py` checks it |
| Attribution | No assistant appears as author, committer, co-author or in public text. Only `.claude/` may name tools and models |
| Branch | `main` only; a ruleset blocks a branch called `master` |
| History of `main` | **Pending the owner.** Approved on 2026-12-23: replace it once by one clean commit, with a single force push that only the owner runs. `.claude` stays tracked. Tracked in Jira; until the owner starts it, nobody prepares or runs any part of it |
| Progress | One line in chat for each finished ticket, with the decisions taken |
| Only the owner | Types passwords and second factors, accepts terms, force pushes, and publishes changes of hooks, the guard and permission settings |
