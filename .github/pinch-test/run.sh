#!/usr/bin/env bash
# Runs inside the emulator step. Tests the old and the new version, collects the results.
P=InfinityLoop1309.NewPipeEnhanced.portraitzoom
adb shell settings put system accelerometer_rotation 0
adb shell settings put global hide_error_dialogs 1
adb shell settings put secure immersive_mode_confirmations confirmed
sleep 60
for v in original new; do
  adb install -g -t apk/$v.apk && adb install -g -t apk/$v-test.apk
  mkdir -p results/$v
  adb logcat -c
  adb shell am instrument -w -e class org.schabi.newpipe.player.PinchPortraitTest \
    -e clip "https://raw.githubusercontent.com/$GITHUB_REPOSITORY/$GITHUB_SHA/.github/pinch-test/clip.mp4" \
    "$P.test/androidx.test.runner.AndroidJUnitRunner" > results/$v/instrument.txt 2>&1
  adb pull "/sdcard/Android/data/$P/files/." results/$v/
  adb logcat -d | grep -E "PINCHTEST|FATAL|AndroidRuntime" | tail -100 > results/$v/log.txt
  adb uninstall $P.test; adb uninstall $P
done
true
