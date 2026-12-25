# 8. A hosted server

Supersedes [4. Static files as the backend](0004-static-backend.md).

## Context
Static files cannot change state, so claims, picks and tickets never left the device and nothing was shared between devices.

## Decision
- The app calls a hosted Easy Pick server over REST and JSON. No write is answered on the device.
- The address is built into the app: `release` uses production, all other build types use staging.
- Tests run against `:core:mockapi`, not against a hosted server.

## Consequences
- Devices see each other's claims and submits.
- The first start needs a network and a running server.
- Moving the server to another address needs an app update.
