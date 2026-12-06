#!/usr/bin/env bash
# Full-size screenshots for README/site: tools/capture.sh ru|en  (needs the -Pdemo -Pshots -Pdemolang=<lang> build installed)
export ANDROID_SERIAL=${ANDROID_SERIAL:-d7a925e6} MSYS_NO_PATHCONV=1
lang=$1; out=docs/screenshots/$lang; mkdir -p "$out"
st=$(adb shell dumpsys telephony.registry | grep -m1 mCallState | tr -dc 0-9)
[ "$st" = "0" ] || { echo "call active, abort"; exit 1; }
adb shell am force-stop app.bloomling.demo; adb shell pm clear app.bloomling.demo >/dev/null
adb shell am start -n app.bloomling.demo/app.bloomling.MainActivity >/dev/null; sleep 5
n=1
for o in garden mark walk valley book:1 book:0; do
  adb shell am force-stop app.bloomling.demo
  adb shell am start -n app.bloomling.demo/app.bloomling.MainActivity --es open "$o" >/dev/null; sleep 6
  case $o in garden) name=garden;; mark) name=talk;; walk) name=postcard;; valley) name=valley;; book:1) name=calendar;; book:0) name=guests;; esac
  adb exec-out screencap -p > "$out/$n-$name.png"; n=$((n+1))
done
adb shell am force-stop app.bloomling.demo
