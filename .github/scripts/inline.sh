#!/usr/bin/env bash
set -uo pipefail
APK="${1:?apk}"
PKG=com.youssef.nazla
OUT=inline-out
mkdir -p "$OUT"
: > "$OUT/log.txt"
say() { echo "$@" | tee -a "$OUT/log.txt"; }
shot() { adb exec-out screencap -p > "$OUT/$1.png"; say "screenshot $1"; }
adb uninstall "$PKG" > /dev/null 2>&1
adb install -r "$APK" 2>&1 | tee -a "$OUT/log.txt"
adb shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS > /dev/null 2>&1
adb push /tmp/vertical.mp4 "/sdcard/Android/data/$PKG/files/v.mp4" > /dev/null
adb push /tmp/wide.mp4 "/sdcard/Android/data/$PKG/files/w.mp4" > /dev/null
say "media: $(adb shell ls -l "/sdcard/Android/data/$PKG/files/" | tr -d '\r' | tr '\n' ' ')"
launch() { adb shell am force-stop "$PKG"; adb shell am start -n "$PKG/.MainActivity" > /dev/null; sleep 4; }
fetch() {
  launch
  adb shell input tap 540 450   # the URL field
  sleep 1
  adb shell input text "$1"
  sleep 1
  adb shell input tap 540 625   # تنزيل
  sleep 8
}
say "== vertical 9:16"
fetch "file:///sdcard/Android/data/$PKG/files/v.mp4"
shot 01-vertical
adb shell uiautomator dump /sdcard/u.xml > /dev/null 2>&1
adb shell cat /sdcard/u.xml > "$OUT/ui-vertical.xml"
say "== landscape 16:9"
fetch "file:///sdcard/Android/data/$PKG/files/w.mp4"
shot 02-wide
adb shell uiautomator dump /sdcard/u2.xml > /dev/null 2>&1
adb shell cat /sdcard/u2.xml > "$OUT/ui-wide.xml"
say "== done"
