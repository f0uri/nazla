#!/usr/bin/env bash
set -uo pipefail
OLD_APK="${1:?old apk}"
NEW_APK="${2:?debug apk}"
CLIP="${3:?clip}"
PKG=com.youssef.nazla
OUT=real-out
mkdir -p "$OUT"
LOG="$OUT/log.txt"
: > "$LOG"
say() { echo "$@" | tee -a "$LOG"; }
shot() { adb exec-out screencap -p > "$OUT/$1.png"; say "screenshot $1"; }
dump() { adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1; adb shell cat /sdcard/ui.xml > "$OUT/ui.xml"; }
tap_label() {
  dump
  local xy
  xy=$(python3 .github/scripts/find_node.py "$OUT/ui.xml" "$1") || { say "MISSING: $1"; return 1; }
  say "tap $1 at $xy"; adb shell input tap $xy; sleep 2
}
launch() { adb shell am force-stop "$PKG"; adb shell am start -n "$PKG/.MainActivity" > /dev/null; sleep 4; }
say "== 1. update notice: older build against the real release list"
adb uninstall "$PKG" > /dev/null 2>&1
adb install -r "$OLD_APK" 2>&1 | tee -a "$LOG"
adb shell cmd uimode night no > /dev/null 2>&1
launch
tap_label "الإعدادات"
tap_label "التحقق من التحديث"
sleep 8
tap_label "الرئيسية"
shot 01-update-notice-light
adb shell cmd uimode night yes > /dev/null 2>&1
launch
shot 02-update-notice-dark
adb shell cmd uimode night no > /dev/null 2>&1
say "== 2. autoplay from a local clip through the real fetch path"
adb uninstall "$PKG" > /dev/null 2>&1
adb install -r "$NEW_APK" 2>&1 | tee -a "$LOG"
adb push "$CLIP" /data/local/tmp/test.mp4 > /dev/null
adb shell run-as "$PKG" cp /data/local/tmp/test.mp4 files/test.mp4
adb shell run-as "$PKG" ls -l files/ | tee -a "$LOG"
launch
dump
xy=$(python3 .github/scripts/find_node.py "$OUT/ui.xml" "لصق الرابط")
say "field at $xy"
adb shell input tap $xy
sleep 1
adb shell input text "file:///data/user/0/$PKG/files/test.mp4"
sleep 1
shot 03-typed
tap_label "تنزيل"
sleep 12
shot 04-player-playing
adb shell dumpsys media_session | grep -i "state=" | head -3 | tee -a "$LOG"
tap_label "إغلاق المشغل"
sleep 2
shot 05-back-from-player
say "== 3. delete a real saved record"
adb shell am force-stop "$PKG"
adb shell run-as "$PKG" sh -c "mkdir -p shared_prefs; cat > shared_prefs/nazla_history.xml <<XML" 
<?xml version="1.0" encoding="utf-8" standalone="yes" ?>
<map>
  <string name="items">[{"code":"TEST1","title":"مقطع تجريبي","author":"test.user","path":"Movies/Nazla/test.mp4","uri":"file:///data/user/0/com.youssef.nazla/files/test.mp4","size":12345678,"savedAt":1765000000000,"thumb":"","quality":"1080p"}]</string>
</map>
XML
adb shell run-as "$PKG" cat shared_prefs/nazla_history.xml | tee -a "$LOG"
launch
tap_label "السجل"
sleep 1
shot 06-history-before
dump
grep -o "المساحة[^<]*" "$OUT/ui.xml" | head -2 | tee -a "$LOG"
tap_label "حذف"
sleep 2
shot 07-history-after
dump
grep -o "المساحة[^<]*" "$OUT/ui.xml" | head -2 | tee -a "$LOG"
adb shell run-as "$PKG" cat shared_prefs/nazla_history.xml | tee -a "$LOG"
say "== crashes"
adb logcat -d -b crash | tail -20 | tee -a "$LOG"
say "== done"
