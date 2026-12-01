#!/usr/bin/env bash
set -euo pipefail

mkdir -p maestro-artifacts

echo "Installing Maestro CLI..."
curl -Ls "https://get.maestro.mobile.dev" | bash
export PATH="$HOME/.maestro/bin:$PATH"
maestro --version

APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
if [ -z "$APK" ]; then
  echo "ERROR: Could not find fossDebug APK under app/build/outputs/apk/foss/debug"
  exit 1
fi
echo "Installing $APK..."
adb install -r "$APK"

# Suppress background ANR/crash dialogs and dismiss any lingering boot-time System UI ANR
adb shell settings put secure anr_show_background 0 || true
adb shell settings put global show_first_crash_dialog 0 || true
adb shell wm dismiss-keyguard || true
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS || true
sleep 5

dismiss_anr() {
  local dump
  adb shell uiautomator dump /sdcard/uidump.xml >/dev/null 2>&1 || true
  dump=$(adb shell cat /sdcard/uidump.xml 2>/dev/null || true)
  if echo "$dump" | grep -q "isn't responding"; then
    echo "Dismissing System UI / ANR dialog..."
    local coords
    coords=$(echo "$dump" | grep -oE 'text="Wait"[^>]*bounds="\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]"' | grep -oE '\[[0-9]+,[0-9]+\]' | head -n 2 | tr -d '[]' | paste -sd,)
    if [ -n "$coords" ]; then
      IFS=',' read -r x1 y1 x2 y2 <<< "$coords"
      adb shell input tap $(( (x1 + x2) / 2 )) $(( (y1 + y2) / 2 )) || true
      sleep 2
    fi
  fi
}

dismiss_anr

# Start background screen recording (max 180s) for PR visual review
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
if [ -d ".maestro" ] && [ -n "$(find .maestro -maxdepth 1 \( -name '*.yaml' -o -name '*.yml' \))" ]; then
  maestro test .maestro/ \
    --format junit \
    --output maestro-artifacts/maestro-report.xml \
    --debug-output maestro-artifacts/debug || MAESTRO_EXIT=$?
else
  echo "No .maestro/*.yaml flows found; capturing launch screenshot only."
  adb shell monkey -p io.appfactory.shelfmind -c android.intent.category.LAUNCHER 1
  sleep 4
fi

adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

exit $MAESTRO_EXIT
