#!/usr/bin/env bash
# Installs the built APK on a real emulator, taps the controls, and records what happened.
set -uo pipefail
APK="${1:?apk path}"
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

say "== install"
adb install -r "$APK" 2>&1 | tee -a "$LOG"
say "== first launch"
launch
shot 01-first-launch
say "== settings, light"
tap_label "الإعدادات"
shot 02-settings-light
say "== tap the dark mode switch"
tap_label "الوضع الداكن"
shot 03-settings-dark
say "== cold restart"
launch
shot 04-after-restart-dark
tap_label "الإعدادات"
shot 05-settings-after-restart
say "== back to light through the same switch"
tap_label "الوضع الداكن"
shot 06-settings-light-again
launch
tap_label "الإعدادات"
shot 07-settings-after-restart-light
say "== text size ladder: largest step"
tap_label "حجم الخط"
shot 08-text-size-sheet
tap_label "تكبير 5"
shot 09-settings-largest
launch
tap_label "الإعدادات"
shot 10-settings-largest-after-restart
say "== crashes"
adb logcat -d -b crash | tail -40 | tee -a "$LOG"
adb logcat -d | grep -iE "FATAL|AndroidRuntime.*Exception" | tail -20 | tee -a "$LOG" || true
say "== done"
