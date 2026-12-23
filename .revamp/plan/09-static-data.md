# Static API data

Static JSON copies of the v1 responses (research 03, section 14). Source files: `$H/.revamp/drafts/static-api/`. Data is invented. Depot `101`, sales date 2026-12-23.

## Status
10 of 21 responses are on Pastebin (Unlisted, JSON, never expire), each checked byte for byte against its source, ignoring line endings. A free account allows only 10 Unlisted pastes, so 11 are local files until the owner decides: publish them as Public, or keep them local.

## Repository copies
Owner decision, 2026-12-23: every file is also in the repository, under `mock-api/v1/`, named after its endpoint (see `mock-api/README.md`). The repository URLs below work only after the owner has pushed `mock-api/` to the main branch. When a response changes, change the file in `mock-api/`.

## Endpoint to paste
| Endpoint | Paste | Raw URL | Repository raw URL |
|---|---|---|---|
| `GET /api/v1/health` | not created | local only: `drafts/static-api/health.json` | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/health.json |
| `GET /api/v1/depots/101/routes` | `easyPick_routes` | https://pastebin.com/raw/LZquTLFT | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes.json |
| `GET /api/v1/depots/101/route-statuses` | `easyPick_routeStatuses` | https://pastebin.com/raw/2x6zWPXx | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/route-statuses.json |
| `GET /api/v1/depots/101/routes/129` | not created | local only: `drafts/static-api/route129.json` | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/129.json |
| `GET /api/v1/depots/101/routes/105/products` | `easyPick_products105` | https://pastebin.com/raw/S6mwKZnV | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/105/products.json |
| `GET /api/v1/depots/101/routes/110/products` | `easyPick_products110` | https://pastebin.com/raw/6i7NqC93 | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/110/products.json |
| `GET /api/v1/depots/101/routes/114/products` | `easyPick_products114` | https://pastebin.com/raw/jVipNCGH | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/114/products.json |
| `GET /api/v1/depots/101/routes/129/products` | `easyPick_products129` | https://pastebin.com/raw/DiBkWpYa | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/129/products.json |
| `GET /api/v1/depots/101/routes/134/products` | `easyPick_products134` | https://pastebin.com/raw/Ktz9uxex | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/134/products.json |
| `GET /api/v1/depots/101/routes/140/products` | `easyPick_products140` | https://pastebin.com/raw/T39F2cEL | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/140/products.json |
| `GET /api/v1/depots/101/routes/143/products` | `easyPick_products143` | https://pastebin.com/raw/5JtEHE1b | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/143/products.json |
| `GET /api/v1/depots/101/routes/152/products` | not created | local only: `drafts/static-api/products152.json` | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/152/products.json |
| `GET /api/v1/depots/101/routes/167/products` | not created | local only: `drafts/static-api/products167.json` | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/167/products.json |
| `GET /api/v1/depots/101/routes/196/products` | not created | local only: `drafts/static-api/products196.json` | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/196/products.json |
| `GET /api/v1/depots/101/routes/211/products` | not created | local only: `drafts/static-api/products211.json` | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/211/products.json |
| `GET /api/v1/depots/101/routes/236/products` | not created | local only: `drafts/static-api/products236.json` | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/236/products.json |
| `GET /api/v1/depots/101/statistics/papers-saved?from=2026-11-23&to=2026-12-23` | `easyPick_papersSaved` | https://pastebin.com/raw/4t8ag1xG | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/statistics/papers-saved.json |
| `PUT /api/v1/depots/101/routes/129/lock (200)` | not created | local only: `drafts/static-api/lockRoute129.json` | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/129/lock.put.json |
| `PUT /api/v1/depots/101/routes/129/picks (200)` | not created | local only: `drafts/static-api/submitPicks129.json` | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/129/picks.put.json |
| `POST /api/v1/tickets (201)` | not created | local only: `drafts/static-api/createTicket.json` | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/tickets.post.json |
| `problem+json, 409 ROUTE_LOCKED` | not created | local only: `drafts/static-api/errorRouteLocked.json` | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/errors/route-locked.json |

`DELETE .../lock` answers 204 with no body, so it has no file. Raw URLs are served as `text/plain`, not `application/json` or `application/problem+json`, always with status 200. Anyone with a link can read an Unlisted paste.

Assumption: the spec names no body for `/health`; the file uses `{"status":"UP"}`.

## What static files cannot do
- Writes: lock, unlock, submit and tickets. Their files are only example responses; nothing changes.
- Per-request values: `date`, `group`, `from` and `to`, and any other depot. `lock` is fixed, not computed for the calling device.
- Errors, status codes and state changes between polls.

## How the app should use them
Keep the `demo` flavor with its in-process fake backend as the default: it works offline and handles writes. These pastes are a showcase, not a dependency.

Smallest card for a read-only source (only if wanted):
- **Depends** P2-01. **Owns** an interceptor in `core/network` or a small module, wired in debug builds only, off by default.
- Map the `GET` paths above to raw URLs from one table in code; ignore query parameters; set `Content-Type: application/json`.
- Any other method or unmapped path returns 405 or 404 as problem+json.
- Needs a published paste for every route that can be opened, so decide the paste limit first.
- **Tests** MockWebServer: mapped path, unmapped path, write refused, host unreachable maps to `Offline`.
