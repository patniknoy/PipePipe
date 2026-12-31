#!/usr/bin/env bash
# Runs inside the emulator step. Installs the app, pinches it, collects the results.
set -x
P=InfinityLoop1309.NewPipeEnhanced.portraitzoom
APP=$(ls PipePipeClient/app/build/outputs/apk/debug/*x86_64*.apk)
TEST=$(ls PipePipeClient/app/build/outputs/apk/androidTest/debug/*.apk)
adb install -g -t "$APP" && adb install -g -t "$TEST"
adb shell settings put system accelerometer_rotation 0
adb shell settings put global hide_error_dialogs 1
adb shell wm size 540x1200; adb shell wm density 210
sleep 60
adb shell am instrument -w -e class org.schabi.newpipe.player.PinchPortraitTest \
  -e clip "https://raw.githubusercontent.com/$GITHUB_REPOSITORY/$GITHUB_SHA/.github/pinch-test/clip.mp4" \
  "$P.test/androidx.test.runner.AndroidJUnitRunner" > instrument.txt 2>&1
cat instrument.txt
mkdir -p results; adb pull "/sdcard/Android/data/$P/files/." results/; cp instrument.txt results/
adb logcat -d | grep -E "PINCHTEST|AndroidRuntime|TestRunner|ExoPlayer|PipePipe" | tail -300 > results/log.txt
true
