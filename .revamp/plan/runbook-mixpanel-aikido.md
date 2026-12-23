# Runbook: connect Mixpanel and Aikido (used once, task P6-06, main session only)
Both use the owner's Google account. Its address is not written down here. If another account is active, ask the owner to switch. Never type a password, never add a card, never accept terms for the owner.
Plan facts were read from both pricing pages on 2026-12-23. Check them again before signing up. If a service is no longer free, stop and tell the owner.

## Part A - Mixpanel (free plan, no card, 1 million events a month)
1. Done 2026-12-23: the account exists.
2. Done 2026-12-23: project "EasyPick", **EU** data residency, timezone Europe/Berlin. The app sends to `https://api-eu.mixpanel.com`, and events sent to the wrong region are lost.
3. Leave session replay and autocapture off.
4. Done 2026-12-23: token and server URL are in `$H/.revamp/secrets/mixpanel.properties` (untracked). The build reads `MIXPANEL_TOKEN` from a Gradle property or environment variable; locally export it from that file before a Gradle run: `set -a; . $H/.revamp/secrets/mixpanel.properties; set +a`. Never copy the token into another file.
5. For CI, without the value appearing on screen or in another file: `sed -n 's/^MIXPANEL_TOKEN=//p' $H/.revamp/secrets/mixpanel.properties | tr -d '\n' | gh secret set MIXPANEL_TOKEN`.
6. Confirm: install a demo debug build, switch analytics consent on in Settings, restart the app. `AppOpened` shows in the live view. Switch consent off, open a route: nothing arrives.
7. Record the date and "EU residency" in `decisions.md`. No token.

## Part B - Aikido (Developer plan: free, no card, 2 users, 10 repositories, a new scan every 3 days)
Start only when P1-08 is done.
1. **Owner:** open https://www.aikido.dev, sign up, accept the terms.
2. **Owner:** connect GitHub and give access to **only** `easy-pick`, read access where there is a choice.
3. Choose the Developer plan. Don't start a paid trial.
4. Wait for the first scan. Findings from old commits still reachable through old pull request pages are possible: mark them resolved only after the owner has confirmed.
5. Known limits: checks on pull requests appear only under paid plans. Kotlin code analysis is supported. Whether it reads the Gradle version catalog was not confirmed: check that `retrofit` shows up in its dependency list. If not, Dependabot alerts remain the source for libraries.
6. Record the date and the result of step 5 in `decisions.md`.
