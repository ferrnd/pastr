#!/usr/bin/env bash
# Runs on a booted emulator: shares a link with Pastr, downloads it and checks the saved file.
# Usage: test.sh <apk> <quality> <url> <expected codec>
set -euo pipefail
apk=$1 quality=$2 url=$3 codec=$4

tap() { # taps the first element whose text is $1
  for _ in $(seq 10); do
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
    xy=$(adb shell cat /sdcard/ui.xml | grep -oiP "text=\"$1\"[^>]*?bounds=\"\[\K\d+,\d+\]\[\d+,\d+" | head -1 | tr -c '0-9\n' ' ') || true
    if [ -n "$xy" ]; then
      read -r x1 y1 x2 y2 <<<"$xy"
      adb shell input tap $(((x1 + x2) / 2)) $(((y1 + y2) / 2))
      return
    fi
    sleep 1
  done
  echo "'$1' not on screen"; return 1
}
finish() { adb exec-out screencap -p > end.png; adb logcat -d -s Pastr AndroidRuntime; }
trap finish EXIT

adb install "$apk"
adb shell am start -W -n io.github.ferrnd.pastr/pastr.MainActivity -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT "'look at this $url'"
sleep 3
if [ "$quality" != Best ]; then tap Best; sleep 1; tap "$quality"; sleep 1; fi
adb exec-out screencap -p > start.png
tap Download

for _ in $(seq 60); do
  name=$(adb shell ls /sdcard/Download | tr -d '\r' | head -1)
  if [ -n "$name" ]; then break; fi
  if adb logcat -d -s Pastr:E | grep -q "download failed"; then exit 1; fi
  sleep 3
done
sleep 5
adb pull "/sdcard/Download/$name" out
ffprobe -v error -show_entries stream=codec_name,width,height,bit_rate -of csv=p=0 out | tee streams.txt
grep -qE "$codec" streams.txt
