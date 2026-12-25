# 8. A hosted server

Supersedes [4. Static files as the backend](0004-static-backend.md).

## Context
Static files cannot change state, so claims, picks and tickets never left the device and nothing was shared between devices.

## Decision
- The app calls Easy Pick's own server, hosted on Northflank, over REST and JSON. No write is answered on the device.
- There are two environments. `release` uses production; `debug` and all other build types use staging.
- The addresses are the hostnames Northflank gives the services, built into the app.
- There are no accounts. Each installation gets an anonymous token from the server, keeps it, and sends it to that server only. A refused token is replaced by a new one.
- Tests run against `:core:mockapi`, not against a hosted server.

## Consequences
- Devices see each other's claims and submits.
- The first start needs a network and a running server.
- Moving the server to another address or host needs an app update.
- The server tells installations apart by the token. The app sends no device identifier.
- The server counts the sheets of paper saved; the device keeps no count of its own.
- CI fails when shipped code names a paste or file host, or has a fake-answer interceptor (`config/check-no-mocks.sh`).
