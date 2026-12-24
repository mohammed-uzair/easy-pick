# 6. Analytics behind consent

## Context
Usage and crash data help, but need the user's permission, and the app must build without any account.

## Decision
- Code talks to an `AnalyticsTracker` interface with typed events.
- Firebase (with Crashlytics) and Mixpanel are optional: each is used only when configured.
- Nothing is sent to them until the user consents. Consent is off by default. Debug builds also write events to the device log.
- Experiments use Mixpanel feature flags. Without consent nothing is assigned or recorded, and the app behaves as the control variant.
- After consent the install is identified by the random id Mixpanel generates, shown as the Mixpanel distinct id and the Crashlytics user id. It is not tied to a person or a device identifier. Withdrawing consent clears it and requests deletion of the Mixpanel profile, which needs a connection at that moment, and a later consent creates a new one.

## Consequences
- A clone without keys builds and runs.
- Services can be swapped without touching the callers.
- The user gives or withdraws consent in Settings.
