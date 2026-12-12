#!/usr/bin/env bash
set -uo pipefail
APK="${1:?apk}"
PKG=com.youssef.nazla
OUT=notice-out
mkdir -p "$OUT"
: > "$OUT/log.txt"
say() { echo "$@" | tee -a "$OUT/log.txt"; }

adb uninstall "$PKG" > /dev/null 2>&1
adb install -r "$APK" 2>&1 | tee -a "$OUT/log.txt"
say "installed: $(adb shell dumpsys package "$PKG" | grep -m1 versionName | tr -d '\r')"
adb shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS > /dev/null 2>&1
adb shell am start -n "$PKG/.MainActivity" > /dev/null
say "waiting for the quiet update check"
sleep 15
adb exec-out screencap -p > "$OUT/01-green-card.png"
adb shell uiautomator dump /sdcard/u.xml > /dev/null 2>&1
adb shell cat /sdcard/u.xml > "$OUT/ui-home.xml"
adb shell cmd statusbar expand-notifications > /dev/null 2>&1
sleep 3
adb exec-out screencap -p > "$OUT/02-notification.png"
adb shell uiautomator dump /sdcard/u2.xml > /dev/null 2>&1
adb shell cat /sdcard/u2.xml > "$OUT/ui-shade.xml"
say "== done"
