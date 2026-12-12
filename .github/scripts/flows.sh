#!/usr/bin/env bash
set -uo pipefail
APK="${1:?apk}"
PKG=com.youssef.nazla
OUT=flows-out
mkdir -p "$OUT"
: > "$OUT/log.txt"
say() { echo "$@" | tee -a "$OUT/log.txt"; }
shot() { adb exec-out screencap -p > "$OUT/$1.png"; say "screenshot $1"; }
hide_ime() { if adb shell dumpsys input_method | grep -q "mInputShown=true"; then adb shell input keyevent 4 > /dev/null 2>&1; sleep 1; fi; }
tap_text() {
  adb shell uiautomator dump /sdcard/t.xml > /dev/null 2>&1
  adb shell cat /sdcard/t.xml > /tmp/t.xml
  python3 - "$1" <<'PY' > /tmp/xy
import re,sys
label=sys.argv[1]
s=open('/tmp/t.xml').read()
for m in re.finditer(r'<node[^>]*>', s):
    t=m.group(0)
    tx=re.search(r'text="([^"]*)"',t)
    if tx and tx.group(1)==label:
        b=re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',t)
        if b:
            print((int(b.group(1))+int(b.group(3)))//2,(int(b.group(2))+int(b.group(4)))//2)
            break
PY
  x=$(awk '{print $1}' /tmp/xy); y=$(awk '{print $2}' /tmp/xy)
  if [ -n "${x:-}" ]; then adb shell input tap "$x" "$y"; say "tapped $1 at $x,$y"; else say "not found: $1"; fi
}

adb uninstall "$PKG" > /dev/null 2>&1
adb install -r "$APK" 2>&1 | tee -a "$OUT/log.txt"
adb shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS > /dev/null 2>&1
adb shell run-as "$PKG" mkdir -p files > /dev/null 2>&1
adb shell "run-as $PKG sh -c 'cat > files/v.mp4'" < /tmp/vertical.mp4
say "media: $(adb shell run-as "$PKG" stat -c %s files/v.mp4 | tr -d '\r') bytes"

adb shell am start -n "$PKG/.MainActivity" > /dev/null
sleep 5
adb shell input tap 540 450
sleep 1
adb shell input text "file:///data/user/0/$PKG/files/v.mp4"
sleep 1
hide_ime
adb shell input tap 540 625
sleep 9
hide_ime
sleep 1
shot 01-card
adb shell uiautomator dump /sdcard/c.xml > /dev/null 2>&1
adb shell cat /sdcard/c.xml > "$OUT/ui-card.xml"

adb shell input tap 215 450
sleep 3
shot 02-cleared
adb shell uiautomator dump /sdcard/x.xml > /dev/null 2>&1
adb shell cat /sdcard/x.xml > "$OUT/ui-cleared.xml"

adb shell input tap 540 450
sleep 1
adb shell input text "file:///data/user/0/$PKG/files/v.mp4"
sleep 1
hide_ime
adb shell input tap 540 625
sleep 9
hide_ime
tap_text "حفظ"
sleep 4
shot 03-toast
adb shell uiautomator dump /sdcard/t2.xml > /dev/null 2>&1
adb shell cat /sdcard/t2.xml > "$OUT/ui-toast.xml"
say "== done"
