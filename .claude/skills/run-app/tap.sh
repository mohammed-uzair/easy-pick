#!/bin/bash
# Taps the first element whose text or content description equals $1.
set -euo pipefail
ADB="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb"
"$ADB" shell uiautomator dump /sdcard/ui.xml >/dev/null
xy=$("$ADB" exec-out cat /sdcard/ui.xml | python3 -I -c '
import re, sys, xml.etree.ElementTree as ET
for node in ET.fromstring(sys.stdin.buffer.read()).iter("node"):
    if sys.argv[1] in (node.get("text"), node.get("content-desc")):
        left, top, right, bottom = map(int, re.findall(r"\d+", node.get("bounds")))
        print((left + right) // 2, (top + bottom) // 2)
        sys.exit()
sys.exit("not on screen: " + sys.argv[1])
' "$1")
"$ADB" shell input tap $xy
