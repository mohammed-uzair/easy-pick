# Static API data

Static JSON copies of the v1 responses (research 03, section 14). **The app reads the repository copies under `mock-api/v1/`** (`01-architecture.md`, section 7). Pastes and drafts are old copies the app does not use. Source files: `$H/.revamp/drafts/static-api/`. Data is invented. Depot `101`, sales date 2026-12-23.

## Status
10 of 21 responses are on Pastebin (Unlisted, JSON, never expire), each checked byte for byte against its source, ignoring line endings. A free account allows only 10 Unlisted pastes, so 11 are local files until the owner decides: publish them as Public, or keep them local.

## Repository copies
Owner decision, 2026-12-23: every file is also in the repository, under `mock-api/v1/`, named after its endpoint (see `mock-api/README.md`). When a response changes, change the file in `mock-api/`.

## Endpoint to paste
| Endpoint | Paste | Raw URL | Repository raw URL |
|---|---|---|---|
| `GET health` | not created | local only: `drafts/static-api/health.json` | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/health.json |
| `GET depots/101/routes` | `easyPick_routes` | https://pastebin.com/raw/LZquTLFT | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes.json |
| `GET depots/101/route-statuses` | `easyPick_routeStatuses` | https://pastebin.com/raw/2x6zWPXx | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/route-statuses.json |
| `GET depots/101/routes/129` | not created | local only: `drafts/static-api/route129.json` | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/129.json |
| `GET depots/101/routes/105/products` | `easyPick_products105` | https://pastebin.com/raw/S6mwKZnV | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/105/products.json |
| `GET depots/101/routes/110/products` | `easyPick_products110` | https://pastebin.com/raw/6i7NqC93 | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/110/products.json |
| `GET depots/101/routes/114/products` | `easyPick_products114` | https://pastebin.com/raw/jVipNCGH | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/114/products.json |
| `GET depots/101/routes/129/products` | `easyPick_products129` | https://pastebin.com/raw/DiBkWpYa | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/129/products.json |
| `GET depots/101/routes/134/products` | `easyPick_products134` | https://pastebin.com/raw/Ktz9uxex | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/134/products.json |
| `GET depots/101/routes/140/products` | `easyPick_products140` | https://pastebin.com/raw/T39F2cEL | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/140/products.json |
| `GET depots/101/routes/143/products` | `easyPick_products143` | https://pastebin.com/raw/5JtEHE1b | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/143/products.json |
| `GET depots/101/routes/152/products` | not created | local only: `drafts/static-api/products152.json` | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/152/products.json |
| `GET depots/101/routes/167/products` | not created | local only: `drafts/static-api/products167.json` | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/167/products.json |
| `GET depots/101/routes/196/products` | not created | local only: `drafts/static-api/products196.json` | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/196/products.json |
| `GET depots/101/routes/211/products` | not created | local only: `drafts/static-api/products211.json` | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/211/products.json |
| `GET depots/101/routes/236/products` | not created | local only: `drafts/static-api/products236.json` | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/236/products.json |
| `GET depots/101/statistics/papers-saved?from=2026-11-23&to=2026-12-23` | `easyPick_papersSaved` | https://pastebin.com/raw/4t8ag1xG | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/statistics/papers-saved.json |
| `PUT depots/101/routes/129/lock (200)` | not created | local only: `drafts/static-api/lockRoute129.json` | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/129/lock.put.json |
| `PUT depots/101/routes/129/picks (200)` | not created | local only: `drafts/static-api/submitPicks129.json` | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/depots/101/routes/129/picks.put.json |
| `POST tickets (201)` | not created | local only: `drafts/static-api/createTicket.json` | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/tickets.post.json |
| `problem+json, 409 ROUTE_LOCKED` | not created | local only: `drafts/static-api/errorRouteLocked.json` | https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/errors/route-locked.json |

`DELETE .../lock` answers 204 with no body, so it has no file. Raw URLs are served as `text/plain`, not `application/json` or `application/problem+json`, always with status 200. Anyone with a link can read an Unlisted paste.

Assumption: the spec names no body for `/health`; the file uses `{"status":"UP"}`.

## What static files cannot do
- Writes: lock, unlock, submit and tickets. Their files are only example responses; nothing changes.
- Per-request values: `date`, `group`, `from` and `to`, and any other depot. `lock` is fixed, not computed for the calling device.
- Errors, status codes and state changes between polls.

## How the app uses them
GET requests read these files; `from`, `to`, `date` and `group` are ignored. Writes never leave the device: an interceptor answers them (`01-architecture.md`, section 7). The example write files are not requested, except `tickets.post.json`.

## Proxyman mocks (by hand)
Response bodies are in `$H/.revamp/static-api/`: `success/`, `empty/` and `error/`. No Proxyman rules have been created.

**Free plan limit.** Proxyman's licence page says 2 rules for each debugging tool (the pricing page says 1); neither was tested here. So all endpoints and states cannot be set up side by side without Pro. Keep one rule per endpoint you are testing and switch its state by changing the body and status. MCP on the free plan allows 100 tool calls per Proxyman session.

**Load a state**
1. Tools > Map Local, turn the tool on and add a rule. Name it `easyPick_<endpoint>_<state>`.
2. Set the method and URL from the table: `https://raw.githubusercontent.com/mohammed-uzair/easy-pick/main/mock-api/v1/` plus the path with `.json`. Keep subpath matching off. Requests with a query need the pattern to allow it (for example, end it with `?*`).
3. Paste the file into the editor, or select it as a local file. Set the status code and `Content-Type`: `application/json` for success and empty, `application/problem+json` for errors.
4. Switch state by replacing body, status and content type, then send a fresh request. With Pro, create one rule per state and enable only the success one.

| Endpoint (method, path after `v1/`, add `.json`) | Success (status, `success/` file) | Empty (200, `empty/` file) | Errors (`error/` files) |
|---|---|---|---|
| `health`: GET `health` | 200 `health.json` | none | 500 |
| `routes`: GET `depots/101/routes` | 200 `routes.json` | `routes.json` | 404 `DEPOT_NOT_FOUND`, 500 |
| `routeStatuses`: GET `depots/101/route-statuses` | 200 `routeStatuses.json` | `routeStatuses.json` | 404 `DEPOT_NOT_FOUND`, 500 |
| `route`: GET `depots/101/routes/129` | 200 `route129.json` | none | 404 `ROUTE_NOT_FOUND`, 500 |
| `products`: GET `depots/101/routes/{route}/products` | 200 `products{route}.json` | `products.json` (says route 129) | 404 `ROUTE_NOT_FOUND`, 500 |
| `papersSaved`: GET `depots/101/statistics/papers-saved` | 200 `papersSaved.json` | `papersSaved.json` | 400 `INVALID_REQUEST`, 500 |

Writes cannot be mocked in Proxyman, because no write request leaves the app.

Error files are named `<status>_<code>.json`; the 500 one is `500_SERVER_ERROR.json` and has no `code`.

**Android device or emulator**
- Proxy: an emulator can use Proxyman's Android Emulator automatic setup (Certificate menu). On a phone, set the Wi-Fi proxy to the Mac's address and Proxyman's port (default 9090), on the same network.
- Certificate: install Proxyman's CA on the device and enable SSL Proxying for the host.
- A debug-only network security config must trust user certificates (`<debug-overrides>` with `<certificates src="user" />`). Release builds must not.
