#!/usr/bin/env bash
set -euo pipefail
mkdir -p emulator-results
adb shell wm size 1536x720
adb shell wm density 180
adb install -r -g apk/app-debug.apk
adb shell am start -W -n com.h3lm.car/.MainActivity
sleep 5
adb shell pidof com.h3lm.car
adb exec-out screencap -p > emulator-results/dashboard.png
adb shell uiautomator dump /sdcard/h3lm-ui.xml >/dev/null
adb pull /sdcard/h3lm-ui.xml emulator-results/dashboard.xml
grep -q 'com.h3lm.car' emulator-results/dashboard.xml
adb logcat -d -s AndroidRuntime:E > emulator-results/android-runtime.txt
if grep -q 'Process: com.h3lm.car' emulator-results/android-runtime.txt; then
  echo "H3LM crashed during smoke test"
  exit 1
fi
