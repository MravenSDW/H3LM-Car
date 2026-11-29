#!/usr/bin/env bash
set -euo pipefail
mkdir -p emulator-results
adb shell wm size 1536x720
adb shell wm density 180
adb shell settings put secure immersive_mode_confirmations confirmed
adb install -r -g apk/app-debug.apk
adb shell am start -W -n com.h3lm.car/.MainActivity
sleep 6
adb shell pidof com.h3lm.car
adb exec-out screencap -p > emulator-results/dashboard.png
adb shell uiautomator dump /sdcard/h3lm-ui.xml >/dev/null
adb pull /sdcard/h3lm-ui.xml emulator-results/dashboard.xml
grep -q 'com.h3lm.car' emulator-results/dashboard.xml
for entry in "navigation:212" "media:325" "apps:438" "garage:551" "settings:664"; do
  name="${entry%:*}"
  y="${entry#*:}"
  adb shell input tap 55 "$y"
  sleep 2
  adb exec-out screencap -p > "emulator-results/$name.png"
  adb shell uiautomator dump /sdcard/h3lm-ui.xml >/dev/null
  adb pull /sdcard/h3lm-ui.xml "emulator-results/$name.xml"
  grep -q 'com.h3lm.car' "emulator-results/$name.xml"
done
adb shell input tap 810 240
sleep 2
adb exec-out screencap -p > emulator-results/appearance.png
adb shell uiautomator dump /sdcard/h3lm-ui.xml >/dev/null
adb pull /sdcard/h3lm-ui.xml emulator-results/appearance.xml
grep -q 'Wygląd' emulator-results/appearance.xml
adb logcat -d -s AndroidRuntime:E > emulator-results/android-runtime.txt
if grep -q 'Process: com.h3lm.car' emulator-results/android-runtime.txt; then
  echo "H3LM crashed during smoke test"
  exit 1
fi
