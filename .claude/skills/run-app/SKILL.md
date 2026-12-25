---
name: run-app
description: Runs Easy Pick on an emulator - start it, install the debug build, open the app, tap by text, take screenshots and read the app's log. Use when a change has to be seen on a device, a merged change has to be checked, or the user asks to run or screenshot the app.
model: claude-sonnet-5-6
effort: medium
---
# Run the app

Device: the AVD `Pixel_10_Pro`. Don't create a device, download an image, wipe data or uninstall anything but `com.mohammeduzair.easypick.debug`.

Each command call is a new shell, so start every block below with this line:

```bash
export PATH="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools:${ANDROID_HOME:-$HOME/Library/Android/sdk}/emulator:$PATH"; APP=com.mohammeduzair.easypick.debug; H=$(git worktree list --porcelain | head -1 | cut -d' ' -f2-); OUT="${TMPDIR:-/tmp}/run-app"; mkdir -p "$OUT"
```

Save screenshots in your scratchpad if you have one: set `OUT` to it. Never save them in the repository.

## 1. Start the emulator
Run `adb devices`. If an emulator is listed as `device`, use it and leave it running at the end. Otherwise start one, and remember that you did:

```bash
nohup emulator -avd Pixel_10_Pro -gpu host -no-window -no-audio -no-boot-anim -no-snapshot-save > "$OUT/emulator.log" 2>&1 &
adb wait-for-device
until [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ]; do sleep 5; done
sleep 15; adb shell input keyevent KEYCODE_WAKEUP; adb shell wm dismiss-keyguard
```

With more than one device attached, also `export ANDROID_SERIAL=<serial from adb devices>`.

## 2. Build and install
Run inside the checkout you want to see. A subagent doesn't build: it runs only the `adb install` part on the APK the main session built, and reports if there is none.

```bash
"$H/.claude/bin/verify.sh" gradle :app:assembleDebug && adb install -r "$(git rev-parse --show-toplevel)/app/build/outputs/apk/debug/app-debug.apk"
```

Builds are queued one at a time: a waiting command is normal, so don't start a second one; run long ones in the background.

Expected: `BUILD SUCCESSFUL`, then `Success`.

## 3. Cold start

```bash
adb shell am force-stop $APP; adb logcat -b crash -c
adb shell am start -n $APP/com.mohammeduzair.easypick.MainActivity
adb exec-out screencap -p > "$OUT/splash.png"
sleep 8; adb exec-out screencap -p > "$OUT/start.png"
```

Read both images. The first one may still show the splash screen.

## 4. Tap by text
[tap.sh](tap.sh) taps the element with exactly this text or content description, and fails with `not on screen` if there is none.

```bash
"$H/.claude/skills/run-app/tap.sh" Routes; sleep 2; adb exec-out screencap -p > "$OUT/routes.png"
```

Back: `adb shell input keyevent KEYCODE_BACK`. Which app is in front:

```bash
adb shell dumpsys activity activities | grep -m1 topResumedActivity
```

## 5. Rotation and dark theme
Set, take a screenshot, then always restore.

```bash
adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1
sleep 4; adb exec-out screencap -p > "$OUT/landscape.png"
adb shell settings put system user_rotation 0; adb shell settings put system accelerometer_rotation 1
adb shell cmd uimode night yes; sleep 3; adb exec-out screencap -p > "$OUT/dark.png"
adb shell cmd uimode night no
```

## 6. Read the log
The app's process only, then crashes (also from a process that has died):

```bash
adb logcat -d --pid=$(adb shell pidof -s $APP) '*:W' | tail -40
adb logcat -d -b crash | tail -40
```

An empty crash buffer means no crash since step 3.

## 7. Stop
Only if you started the emulator in step 1:

```bash
adb emu kill
```
