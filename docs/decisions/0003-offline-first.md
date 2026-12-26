# 3. Offline first with Room

## Context
Network coverage in a warehouse can be patchy. Picked quantities must not get lost.

## Decision
- Room is the only source for routes, products and picks; refreshes write into it. Statistics come from the network and settings from DataStore.
- What the user did lives in separate tables. A refresh never overwrites unsent work.
- Writes go to the [hosted server](0008-hosted-server.md). It decides who holds a route and counts the paper saved.
- Sent picks follow the server once nothing on the route waits to be sent.
- Submissions go into an outbox and are sent by WorkManager, which retries connection and server failures.
- A refused submission is marked as failed and keeps its picks.
- A discard, or a change of depot or date, that can't reach the server leaves the release of the lock to WorkManager. A new claim of the route cancels it.

## Consequences
- Picking and submitting work offline.
- Claiming a route needs a connection, unless this device already holds it and has its products.
- Reads merge server and local tables, which adds mapping code.
- Changing depot or date clears the work data, and is refused while picks are unsent unless the user discards them.
