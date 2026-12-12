#!/usr/bin/env bash
set -uo pipefail
APK="${1:?apk}"
PKG=com.youssef.nazla
OUT=inline-out
mkdir -p "$OUT"
: > "$OUT/log.txt"
say() { echo "$@" | tee -a "$OUT/log.txt"; }
shot() { adb exec-out screencap -p > "$OUT/$1.png"; say "screenshot $1"; }
dump() { adb shell uiautomator dump /sdcard/u.xml > /dev/null 2>&1; adb shell cat /sdcard/u.xml > "$OUT/ui-$1.xml"; }
hide_ime() {
  if adb shell dumpsys input_method | grep -q "mInputShown=true"; then
    adb shell input keyevent 4 > /dev/null 2>&1
    sleep 1
  fi
}

adb uninstall "$PKG" > /dev/null 2>&1
adb install -r "$APK" 2>&1 | tee -a "$OUT/log.txt"
adb shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS > /dev/null 2>&1

put() { # remote-name local-path
  adb shell run-as "$PKG" mkdir -p files > /dev/null 2>&1
  adb shell "run-as $PKG sh -c 'cat > files/$1'" < "$2"
  size=$(adb shell run-as "$PKG" stat -c %s "files/$1" 2>/dev/null | tr -d '\r')
  say "media $1 = ${size:-0} bytes"
  if [ "${size:-0}" -lt 10000 ]; then say "FAIL: $1 did not land in the app"; exit 1; fi
}
put v.mp4 /tmp/vertical.mp4
put w.mp4 /tmp/wide.mp4
put s.mp4 /tmp/square.mp4

fetch() { # file label
  adb shell am force-stop "$PKG"
  adb shell am start -n "$PKG/.MainActivity" > /dev/null
  sleep 5
  adb shell input tap 540 450
  sleep 1
  adb shell input text "file:///data/user/0/$PKG/files/$1"
  sleep 1
  hide_ime
  adb shell input tap 540 625
  sleep 9
  hide_ime
  sleep 1
  # Bring the card's last row above the floating bar before the capture.
  adb shell input swipe 540 1500 540 500 220
  sleep 1
  adb shell input swipe 540 1500 540 700 220
  sleep 2
}

say "== vertical 9:16"
fetch v.mp4 vertical
shot 01-vertical
dump vertical

say "== landscape 16:9"
fetch w.mp4 wide
shot 02-wide
dump wide

say "== square 1:1"
fetch s.mp4 square
shot 03-square
dump square

say "== done"
