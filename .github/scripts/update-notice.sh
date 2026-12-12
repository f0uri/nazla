#!/usr/bin/env bash
set -uo pipefail
APK="${1:?apk}"
PKG=com.youssef.nazla
OUT=notice-out
mkdir -p "$OUT"
: > "$OUT/log.txt"
say() { echo "$@" | tee -a "$OUT/log.txt"; }

say "--- emulator network ---"
adb shell ping -c 2 api.github.com 2>&1 | tail -3 | tee -a "$OUT/log.txt"
adb shell 'toybox wget -q -O - https://api.github.com/repos/f0uri/nazla/releases/latest 2>&1 | head -c 400' 2>&1 | tee -a "$OUT/log.txt"
say ""

adb uninstall "$PKG" > /dev/null 2>&1
adb install -r "$APK" 2>&1 | tee -a "$OUT/log.txt"
say "installed: $(adb shell dumpsys package "$PKG" | grep -m1 versionName | tr -d '\r')"
adb shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS > /dev/null 2>&1
adb shell am start -n "$PKG/.MainActivity" > /dev/null
say "waiting for the quiet update check"
start=$(date +%s)
for i in $(seq 1 12); do
  sleep 5
  adb shell uiautomator dump /sdcard/probe.xml > /dev/null 2>&1
  if adb shell cat /sdcard/probe.xml | grep -q "يتوفر تحديث جديد"; then
    say "card appeared after $(( $(date +%s) - start ))s"
    break
  fi
done
say "--- app log ---"
pid=$(adb shell pidof "$PKG" | tr -d '\r')
say "pid=$pid"
adb logcat -d --pid="$pid" 2>/dev/null | tail -60 | tee -a "$OUT/log.txt"
adb logcat -d | grep -iE "okhttp|github|SSL|UnknownHost|timeout" | tail -20 | tee -a "$OUT/log.txt"
adb exec-out screencap -p > "$OUT/01-green-card.png"
adb shell uiautomator dump /sdcard/u.xml > /dev/null 2>&1
adb shell cat /sdcard/u.xml > "$OUT/ui-home.xml"
adb shell cmd statusbar expand-notifications > /dev/null 2>&1
sleep 3
adb exec-out screencap -p > "$OUT/02-notification.png"
adb shell uiautomator dump /sdcard/u2.xml > /dev/null 2>&1
adb shell cat /sdcard/u2.xml > "$OUT/ui-shade.xml"
say "== done"
