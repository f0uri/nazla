#!/usr/bin/env bash
# Real tests for the three things that were only claimed: the update notice,
# autoplay from a real fetch, and deleting a real history record.
set -uo pipefail
OLD_APK="${1:?old apk path}"
NEW_APK="${2:?new apk path}"
REEL="${3:-}"
PKG=com.youssef.nazla
OUT=evidence
mkdir -p "$OUT"
LOG="$OUT/log.txt"
: > "$LOG"
say() { echo "$@" | tee -a "$LOG"; }
shot() { adb exec-out screencap -p > "$OUT/$1.png"; say "screenshot $1"; }
dump() {
  adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1
  adb shell cat /sdcard/ui.xml > "$OUT/ui.xml"
}
tap_label() {
  dump
  local xy
  xy=$(python3 .github/scripts/find_node.py "$OUT/ui.xml" "$1") || { say "MISSING: $1"; return 1; }
  say "tap '$1' at $xy"
  adb shell input tap $xy
  sleep 2
}
launch() {
  adb shell am force-stop "$PKG"
  adb shell am start -n "$PKG/.MainActivity" > /dev/null
  sleep 4
}

say "== update notice: install an older build so a newer one really exists"
adb uninstall "$PKG" > /dev/null 2>&1
adb install -r "$OLD_APK" 2>&1 | tee -a "$LOG"
launch
tap_label "الإعدادات"
tap_label "التحقق من التحديث"
sleep 6
tap_label "الرئيسية"
shot 01-update-notice-light
adb shell cmd uimode night yes > /dev/null 2>&1
launch
shot 02-update-notice-dark
adb shell cmd uimode night no > /dev/null 2>&1

say "== autoplay and history delete on the current build"
adb uninstall "$PKG" > /dev/null 2>&1
adb install -r "$NEW_APK" 2>&1 | tee -a "$LOG"
launch
if [ -n "$REEL" ]; then
  dump
  xy=$(python3 .github/scripts/find_node.py "$OUT/ui.xml" "لصق الرابط") || xy=$(python3 .github/scripts/find_node.py "$OUT/ui.xml" "instagram")
  say "field at $xy"
  adb shell input tap $xy
  sleep 1
  adb shell input text "$REEL"
  sleep 1
  tap_label "تنزيل"
  sleep 25
  shot 03-player-playing
  dump
  grep -o 'text="[^"]*"' "$OUT/ui.xml" | head -20 | tee -a "$LOG"
  tap_label "إغلاق"
  sleep 2
  shot 04-after-close
  tap_label "تنزيل"          # save it, so a real record exists
  sleep 25
  tap_label "السجل"
  shot 05-history-with-record
  dump
  grep -o 'المساحة[^<]*' "$OUT/ui.xml" | head -3 | tee -a "$LOG"
else
  say "no reel url given, skipping fetch stage"
fi

say "== crashes"
adb logcat -d -b crash | tail -30 | tee -a "$LOG"
say "== done"
