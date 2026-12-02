#!/usr/bin/env bash
set -euo pipefail
mkdir -p emulator-results
if [[ "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" = "28" ]]; then
  adb shell wm size 720x1536
else
  adb shell wm size 1536x720
fi
adb shell wm density 180
adb shell settings put secure immersive_mode_confirmations confirmed
if [[ -f previous/app-debug.apk ]]; then
  adb install -g previous/app-debug.apk
  adb shell am start -W -n com.h3lm.car/.MainActivity
  sleep 3
  adb shell am force-stop com.h3lm.car
  adb shell 'run-as com.h3lm.car mkdir -p shared_prefs'
  printf '%s' '<?xml version="1.0" encoding="utf-8" standalone="yes" ?><map><int name="theme" value="2"/><string name="car">Upgrade test profile</string><int name="odometer" value="12345"/><string name="appearance">Nocny</string></map>' | adb shell 'run-as com.h3lm.car tee shared_prefs/h3lm.xml >/dev/null'
fi
adb install -r -g apk/app-debug.apk
if [[ -f previous/app-debug.apk ]]; then
  adb shell run-as com.h3lm.car cat shared_prefs/h3lm.xml > emulator-results/upgrade-prefs.xml
  grep -q 'name="theme" value="2"' emulator-results/upgrade-prefs.xml
  grep -q 'Upgrade test profile' emulator-results/upgrade-prefs.xml
  grep -q 'name="odometer" value="12345"' emulator-results/upgrade-prefs.xml
  adb shell dumpsys package com.h3lm.car | grep 'versionCode=29' > emulator-results/upgrade-version.txt
fi
adb shell am start -W -n com.h3lm.car/.MainActivity
sleep 6
adb shell pidof com.h3lm.car
adb exec-out screencap -p > emulator-results/dashboard.png
adb shell uiautomator dump /sdcard/h3lm-ui.xml >/dev/null
adb pull /sdcard/h3lm-ui.xml emulator-results/dashboard.xml
grep -q 'com.h3lm.car' emulator-results/dashboard.xml
python3 - <<'PY'
import re, xml.etree.ElementTree as ET
nodes=[n for n in ET.parse('emulator-results/dashboard.xml').iter('node') if n.get('content-desc')=='⇄ Zmień układ']
assert len(nodes)==1, 'Expected one dashboard layout switch'
x1,y1,x2,y2=map(int,re.findall(r'\d+',nodes[0].get('bounds')))
assert y1>60, 'Layout switch must be inside the media card'
PY
adb shell input tap 240 86
sleep 2
adb exec-out screencap -p > emulator-results/place-search.png
adb shell uiautomator dump /sdcard/h3lm-ui.xml >/dev/null
adb pull /sdcard/h3lm-ui.xml emulator-results/place-search.xml
grep -q 'Szukaj adresu lub miejsca' emulator-results/place-search.xml
adb shell input keyevent 4
sleep 1
adb shell input keyevent 4
sleep 1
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
tap_text() {
  adb shell uiautomator dump /sdcard/h3lm-ui.xml >/dev/null
  adb pull /sdcard/h3lm-ui.xml /tmp/h3lm-ui.xml >/dev/null
  coords=$(python3 - "$1" "${2:-any}" <<'PY'
import re,sys,xml.etree.ElementTree as ET
for n in ET.parse('/tmp/h3lm-ui.xml').iter('node'):
    if (n.get('text') or '').casefold()==sys.argv[1].casefold() or (n.get('content-desc') or '').casefold()==sys.argv[1].casefold():
        x1,y1,x2,y2=map(int,re.findall(r'\d+',n.get('bounds')))
        if sys.argv[2]=="body" and ((x1+x2)//2<130 or n.get("clickable")!="true"): continue
        print((x1+x2)//2,(y1+y2)//2);break
else: sys.exit(1)
PY
)
  adb shell input tap $coords
  sleep 3
}
# Exercise app paging without assuming an exact number of installed apps.
adb shell input tap 55 438
sleep 3
adb shell uiautomator dump /sdcard/h3lm-ui.xml >/dev/null
adb pull /sdcard/h3lm-ui.xml emulator-results/apps-paging.xml >/dev/null
grep -q 'Następna strona aplikacji' emulator-results/apps-paging.xml
pages=$(python3 - <<'PY'
import re, xml.etree.ElementTree as ET
for n in ET.parse('emulator-results/apps-paging.xml').iter('node'):
    m=re.fullmatch(r'1 / (\d+)',n.get('text',''))
    if m: print(m.group(1));break
else: raise SystemExit('Missing page indicator')
PY
)
if [[ "$pages" -gt 1 ]]; then
  adb shell input swipe 1250 360 350 360 230
  sleep 1
  adb shell uiautomator dump /sdcard/h3lm-ui.xml >/dev/null
  adb pull /sdcard/h3lm-ui.xml emulator-results/apps-next.xml >/dev/null
  grep -q "2 / $pages" emulator-results/apps-next.xml
  tap_text "Poprzednia strona aplikacji"
  adb shell uiautomator dump /sdcard/h3lm-ui.xml >/dev/null
  adb pull /sdcard/h3lm-ui.xml emulator-results/apps-back.xml >/dev/null
  grep -q "1 / $pages" emulator-results/apps-back.xml
fi
adb shell input tap 55 664
sleep 1
adb shell input tap 810 240
sleep 2
for item in "Blue Precision:1" "Emerald:2" "Amber:3" "Carbon:4" "Red Precision:0"; do
  name="${item%:*}"
  idx="${item#*:}"
  tap_text "$name"
  adb shell run-as com.h3lm.car cat shared_prefs/h3lm.xml | grep -q "name=\"theme\" value=\"$idx\""
  adb exec-out screencap -p > "emulator-results/theme-$idx.png"
done
tap_text "Custom"
tap_text "Zastosuj"
adb shell run-as com.h3lm.car cat shared_prefs/h3lm.xml | grep -q 'name="theme" value="5"'
adb exec-out screencap -p > emulator-results/theme-5.png
tap_text "Red Precision"
tap_text "Dzienny"
adb shell run-as com.h3lm.car cat shared_prefs/h3lm.xml | grep -q '<string name="appearance">Dzienny</string>'
adb exec-out screencap -p > emulator-results/day.png
tap_text "Nocny"
adb shell am force-stop com.h3lm.car
adb shell am start -W -n com.h3lm.car/.MainActivity
sleep 4
adb shell run-as com.h3lm.car cat shared_prefs/h3lm.xml | grep -q '<string name="appearance">Nocny</string>'
adb exec-out screencap -p > emulator-results/restart.png
adb shell input tap 55 100
sleep 2
tap_text "⇄ Zmień układ"
adb shell run-as com.h3lm.car cat shared_prefs/h3lm.xml | grep -q 'name="dashboardMusicFocus" value="true"'
adb shell uiautomator dump /sdcard/h3lm-ui.xml >/dev/null
adb pull /sdcard/h3lm-ui.xml emulator-results/music-focus.xml
grep -q 'Mapa wstrzymana' emulator-results/music-focus.xml
adb exec-out screencap -p > emulator-results/music-focus.png
adb shell am force-stop com.h3lm.car
adb shell am start -W -n com.h3lm.car/.MainActivity
sleep 4
adb shell uiautomator dump /sdcard/h3lm-ui.xml >/dev/null
adb pull /sdcard/h3lm-ui.xml emulator-results/music-focus-restart.xml
grep -q 'Mapa wstrzymana' emulator-results/music-focus-restart.xml
tap_text "Pokaż mapę"
adb shell run-as com.h3lm.car cat shared_prefs/h3lm.xml | grep -q 'name="dashboardMusicFocus" value="false"'
adb shell input tap 55 664
sleep 2
tap_text "Ogólne"
tap_text "Centrum połączeń"
tap_text "Testuj połączenia"
adb shell uiautomator dump /sdcard/h3lm-ui.xml >/dev/null
adb pull /sdcard/h3lm-ui.xml emulator-results/connections.xml
grep -q 'Centrum połączeń' emulator-results/connections.xml
grep -q 'Dokładna lokalizacja' emulator-results/connections.xml
grep -q 'Satelity GNSS' emulator-results/connections.xml
grep -q 'Prędkość:' emulator-results/connections.xml
grep -q 'Limit OSM:' emulator-results/connections.xml
adb exec-out screencap -p > emulator-results/connections.png
adb shell input tap 55 325
sleep 2
tap_text "Szukaj"
adb shell uiautomator dump /sdcard/h3lm-ui.xml >/dev/null
adb pull /sdcard/h3lm-ui.xml emulator-results/spotify-search.xml
grep -q 'Utwór, wykonawca lub playlista' emulator-results/spotify-search.xml
adb exec-out screencap -p > emulator-results/spotify-search.png
grep -q "Dodaj do ulubionych H3LM" emulator-results/spotify-search.xml
tap_text "Odtwarzacz"
adb shell uiautomator dump /sdcard/h3lm-ui.xml >/dev/null
adb pull /sdcard/h3lm-ui.xml emulator-results/spotify-player.xml >/dev/null
grep -q "Dodaj do ulubionych H3LM" emulator-results/spotify-player.xml
for tab in "Offline" "Ulubione" "Ulubione H3LM" "Dla Ciebie"; do
  tap_text "$tab"
  adb shell uiautomator dump /sdcard/h3lm-ui.xml >/dev/null
  adb pull /sdcard/h3lm-ui.xml /tmp/h3lm-spotify-tab.xml >/dev/null
  case "$tab" in
    Offline) expected="Offline · Spotify";;
    Ulubione) expected="Polubione utwory · Spotify";;
    "Ulubione H3LM") expected="Ulubione zapisane w H3LM";;
    "Dla Ciebie") expected="Dla Ciebie · Spotify";;
  esac
  grep -q "$expected" /tmp/h3lm-spotify-tab.xml
  if [ "$tab" = "Offline" ]; then
    grep -q "+ Playlista" /tmp/h3lm-spotify-tab.xml
    tap_text "+ Playlista"
    adb shell uiautomator dump /sdcard/h3lm-ui.xml >/dev/null
    adb pull /sdcard/h3lm-ui.xml emulator-results/spotify-add-playlist.xml >/dev/null
    grep -q "Link do playlisty Spotify" emulator-results/spotify-add-playlist.xml
    tap_text "Anuluj"
  fi
  if [ "$tab" != "Dla Ciebie" ]; then
    ! grep -q 'Dla Ciebie · Spotify\|Polecane playlisty i Radio' /tmp/h3lm-spotify-tab.xml
  fi
done
for category in "Ogólne" "Wygląd" "Dashboard" "Multimedia" "Nawigacja" "System"; do
  adb shell input tap 55 664
  sleep 1
  echo "Testing settings category: $category"
  tap_text "$category" body
  adb shell uiautomator dump /sdcard/h3lm-ui.xml >/dev/null
  adb pull /sdcard/h3lm-ui.xml /tmp/h3lm-category.xml >/dev/null
  grep -q '‹' /tmp/h3lm-category.xml || { echo "Category did not open: $category"; exit 1; }
  case "$category" in Ogólne) expected="Centrum połączeń";; Wygląd) expected="Motywy i tryb ekranu";; Dashboard) expected="Układy i widżety";; Multimedia) expected="Konto i odtwarzanie";; Nawigacja) expected="Mapa i lokalizacja";; System) expected="Wydajność i diagnostyka";; esac
  grep -q "$expected" /tmp/h3lm-category.xml || { echo "Wrong contents: $category"; exit 1; }
done
adb shell input tap 55 212
sleep 2
tap_text "Moja lokalizacja · śledzenie aktywne"
adb emu geo fix 4.68 51.90
sleep 2
adb emu geo fix 4.681 51.901
sleep 2
adb shell uiautomator dump /sdcard/h3lm-ui.xml >/dev/null
adb pull /sdcard/h3lm-ui.xml emulator-results/gps-follow.xml
grep -q 'Moja lokalizacja · śledzenie aktywne' emulator-results/gps-follow.xml
adb exec-out screencap -p > emulator-results/gps-follow.png
adb shell input tap 55 551
sleep 2
tap_text "Pojazd"
adb shell uiautomator dump /sdcard/h3lm-ui.xml >/dev/null
adb pull /sdcard/h3lm-ui.xml emulator-results/garage-sport.xml
grep -q 'Przebieg' emulator-results/garage-sport.xml
grep -q 'Edytuj profil pojazdu' emulator-results/garage-sport.xml
adb exec-out screencap -p > emulator-results/garage-sport.png
tap_text "Serwis"
adb shell uiautomator dump /sdcard/h3lm-ui.xml >/dev/null
adb pull /sdcard/h3lm-ui.xml emulator-results/service-sport.xml
grep -q 'Harmonogram serwisowy' emulator-results/service-sport.xml
tap_text "Olej silnikowy + filtr"
adb shell uiautomator dump /sdcard/h3lm-ui.xml >/dev/null
adb pull /sdcard/h3lm-ui.xml emulator-results/service-edit.xml
grep -q 'Data ostatniego serwisu' emulator-results/service-edit.xml
adb shell input keyevent 4
adb exec-out screencap -p > emulator-results/service-sport.png
# Dashboard shortcuts: seed an installed launcher app in a disposable emulator profile.
adb shell am force-stop com.h3lm.car
adb shell 'run-as com.h3lm.car mkdir -p shared_prefs'
printf '%s' '<?xml version="1.0" encoding="utf-8" standalone="yes" ?><map><boolean name="appsWidget" value="true"/><set name="favorites"><string>com.android.settings</string></set></map>' | adb shell 'run-as com.h3lm.car tee shared_prefs/h3lm.xml >/dev/null'
adb shell am start -W -n com.h3lm.car/.MainActivity
sleep 5
adb shell uiautomator dump /sdcard/h3lm-ui.xml >/dev/null
adb pull /sdcard/h3lm-ui.xml emulator-results/dashboard-shortcuts.xml
grep -q 'Zarządzaj skrótami' emulator-results/dashboard-shortcuts.xml
grep -q 'Skrót: ' emulator-results/dashboard-shortcuts.xml
adb exec-out screencap -p > emulator-results/dashboard-shortcuts.png
adb logcat -d -s AndroidRuntime:E > emulator-results/android-runtime.txt
if grep -q 'Process: com.h3lm.car' emulator-results/android-runtime.txt; then
  echo "H3LM crashed during smoke test"
  exit 1
fi

