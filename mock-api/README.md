# Mock API

Static JSON copies of the v1 responses, with invented data: depot `101`, sales date 2026-12-23. They are only test data: the test server (`:core:mockapi`) starts with them and the network tests parse them. The app does not read them; it calls the hosted server.

Files under `v1/` follow the endpoint path:

| Endpoint | File |
|---|---|
| `GET /health` | `v1/health.json` |
| `GET /depots/101/routes` | `v1/depots/101/routes.json` |
| `GET /depots/101/route-statuses` | `v1/depots/101/route-statuses.json` |
| `GET /depots/101/routes/129` | `v1/depots/101/routes/129.json` |
| `GET /depots/101/routes/{route}/products` | `v1/depots/101/routes/{route}/products.json` |
| `GET /depots/101/statistics/papers-saved` | `v1/depots/101/statistics/papers-saved.json` |
| `PUT /depots/101/routes/129/lock` | `v1/depots/101/routes/129/lock.put.json` |
| `PUT /depots/101/routes/129/picks` | `v1/depots/101/routes/129/picks.put.json` |
| `POST /tickets` | `v1/tickets.post.json` |
| Error `409 ROUTE_LOCKED` | `v1/errors/route-locked.json` |

The write files are examples of the answers only. The test server keeps its own state for claims, submits and tickets.
