#!/usr/bin/env bash
# Installs نغمة, walks its tabs in light and in dark, and captures what it looks like.
set -uo pipefail
APK="${1:?apk path}"
PKG=com.youssef.naghma
OUT=naghma-out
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
  sleep 5
}
say "== install"
adb install -r "$APK" 2>&1 | tee -a "$LOG"
adb shell cmd uimode night no > /dev/null 2>&1
say "== light"
launch
shot 01-light-home
tap_label "المكتبة"
shot 02-light-library
tap_label "الإعدادات"
shot 03-light-settings
say "== dark"
adb shell cmd uimode night yes > /dev/null 2>&1
launch
shot 04-dark-home
tap_label "المكتبة"
shot 05-dark-library
tap_label "الإعدادات"
shot 06-dark-settings
say "== done"
