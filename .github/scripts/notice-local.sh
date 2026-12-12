#!/usr/bin/env bash
set -uo pipefail
APK="${1:?apk}"
PKG=com.youssef.nazla
OUT=notice-out
mkdir -p "$OUT"
: > "$OUT/log.txt"
say() { echo "$@" | tee -a "$OUT/log.txt"; }
shot() { adb exec-out screencap -p > "$OUT/$1.png"; say "screenshot $1"; }

adb reverse tcp:8791 tcp:8791
say "reverse: $(adb reverse --list | tr -d '\r')"
adb uninstall "$PKG" > /dev/null 2>&1
adb install -r "$APK" 2>&1 | tee -a "$OUT/log.txt"
say "installed: $(adb shell dumpsys package "$PKG" | grep -m1 versionName | tr -d '\r')"
adb shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS > /dev/null 2>&1
adb shell am start -n "$PKG/.MainActivity" > /dev/null
start=$(date +%s)
for i in $(seq 1 12); do
  sleep 5
  adb shell uiautomator dump /sdcard/probe.xml > /dev/null 2>&1
  if adb shell cat /sdcard/probe.xml | grep -q "يتوفر تحديث جديد"; then
    say "card appeared after $(( $(date +%s) - start ))s"
    break
  fi
done
shot 01-green-card
adb shell uiautomator dump /sdcard/u.xml > /dev/null 2>&1
adb shell cat /sdcard/u.xml > "$OUT/ui-home.xml"
adb shell cmd statusbar expand-notifications > /dev/null 2>&1
sleep 3
shot 02-notification
adb shell uiautomator dump /sdcard/u2.xml > /dev/null 2>&1
adb shell cat /sdcard/u2.xml > "$OUT/ui-shade.xml"
say "--- app log ---"
pid=$(adb shell pidof "$PKG" | tr -d '\r')
adb logcat -d --pid="$pid" 2>/dev/null | grep -i "nazlaupdate" | tail -20 | tee -a "$OUT/log.txt"
say "== done"
