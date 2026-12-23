# Runbook: connect Firebase (used once, task P6-04, main session only)
Needs first: the final application id in `.revamp/state/decisions.md`. A Firebase Android app can't change its package name later.

1. Load the Chrome tools and open https://console.firebase.google.com in a new tab. The signed-in account must be the owner's Google account for this project (ask if unsure). If another account is active, ask the user to switch; never type a password.
2. Create a project named "Easy Pick" on the free Spark plan. Never add billing. Decline Gemini and any other optional extra.
3. Turn on Google Analytics. When terms have to be accepted, stop and ask the user to accept them in the tab.
4. Register four Android apps, one per variant: `com.mohammeduzair.easypick`, `com.mohammeduzair.easypick.debug`, `com.mohammeduzair.easypick.demo`, `com.mohammeduzair.easypick.demo.debug`. A variant that is missing in the file fails to build.
5. After the fourth app, download `google-services.json` to `app/google-services.json` in the main checkout. It is ignored by git and stays that way; `worktree.sh` copies it into new worktrees.
6. Store it for CI: `base64 -i app/google-services.json | gh secret set GOOGLE_SERVICES_JSON`. Never print the file or the encoded text.
7. Restrict the project's Android API key in Google Cloud console to the four package names plus their signing certificate SHA-1.
8. Confirm with a debug build, analytics consent switched on in Settings, and `adb shell setprop debug.firebase.analytics.app <application id>`; the event must show in DebugView.
9. Record project id and date in `.revamp/state/decisions.md` (no keys).

The app must still build and run with no `google-services.json`: events go to the log.
