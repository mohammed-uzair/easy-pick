# 4. Static files as the backend

## Context
Anyone should be able to clone and run the app without a server or an account.

## Decision
- Read sample data over HTTP from the [`mock-api`](../../mock-api) folder of this repository on GitHub.
- Answer writes on the device in an OkHttp interceptor, after first reading a file, so they fail offline like real calls.

## Consequences
- Retrofit, error handling and retries run as they would against a server.
- Nothing is shared between devices, and query parameters are ignored.
- There is no bundled data: the first start needs a network.
- Moving to a real server is planned to stay inside `:core:network`.
