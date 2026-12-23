# Wave 7 - Server (optional)

Only on the owner's request. The Android build never depends on it.

### P7-01 Ktor server
Depends: P2-02. Skills: none. Tests: own.
**Goal** The v1 contract as a small server in `server/`, an independent Gradle build.
**Owns** `server/**`
**Read first** DS 13 and 14; DS 2.4 (mistakes not to repeat).
**Steps** 1. Current Ktor, kotlinx.serialization, status pages with problem+json. 2. In-memory store with the same rules and seed as `:core:network-fake`. 3. Container file and a run command in the README.
**Tests** The contract tests of P2-02 run against the server through a base URL.

### P7-02 Live flavor
Depends: P7-01, P4-04. Skills: write-tests. Tests: own.
**Goal** The app works against the server on a local network.
**Owns** `app/src/live/**`, `app/build.gradle.kts`
**Steps** 1. `ServerSettings` binding. 2. Cleartext only in the `live` debug source set. 3. Test connection uses `/api/v1/health`.
**Done when** Claim, pick, submit and discard work on two emulators at once, and the second one sees the lock.
