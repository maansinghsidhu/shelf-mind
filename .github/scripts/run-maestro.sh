#!/usr/bin/env bash
set -euo pipefail

APP_ID="io.appfactory.shelfmind"
LOCALES=(en es pt-BR fr de it ja ko zh-CN hi id tr ar)

mkdir -p maestro-artifacts/buttons maestro-artifacts/i18n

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

tap_resource_id() {
  local target_id="$1"
  local dump_file="/tmp/uidump_${RANDOM}.xml"
  adb shell uiautomator dump /sdcard/uidump.xml >/dev/null 2>&1 || true
  adb pull /sdcard/uidump.xml "$dump_file" >/dev/null 2>&1 || true
  if [ ! -f "$dump_file" ]; then
    return 1
  fi
  local coords
  coords=$(python3 - "$dump_file" "$target_id" <<'PY'
import re, sys, xml.etree.ElementTree as ET
path, target = sys.argv[1], sys.argv[2]
try:
    root = ET.parse(path).getroot()
except Exception:
    sys.exit(0)
for node in root.iter("node"):
    rid = node.attrib.get("resource-id", "")
    if rid == target or rid.endswith(f":id/{target}"):
        b = node.attrib.get("bounds", "")
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", b)
        if m:
            x1, y1, x2, y2 = map(int, m.groups())
            print(f"{(x1 + x2) // 2} {(y1 + y2) // 2}")
            sys.exit(0)
PY
)
  rm -f "$dump_file"
  if [ -n "$coords" ]; then
    adb shell input tap $coords
    return 0
  fi
  return 1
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
  adb shell monkey -p "$APP_ID" -c android.intent.category.LAUNCHER 1
  sleep 4
fi

echo "Collecting Maestro button screenshots..."
find . "$HOME/.maestro" -type f -name "[0-9][0-9]_*.png" ! -path "./maestro-artifacts/buttons/*" -exec cp -f {} maestro-artifacts/buttons/ \; 2>/dev/null || true
echo "Collected $(find maestro-artifacts/buttons -maxdepth 1 -name '*.png' | wc -l) button screenshots."

adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

echo "Running 13-locale real emulator screenshot sweep..."
LOCALE_EXIT=0
for LOCALE in "${LOCALES[@]}"; do
  echo "=== Locale sweep: $LOCALE ==="
  adb shell pm clear "$APP_ID" >/dev/null
  adb shell cmd locale set-app-locales "$APP_ID" --locales "$LOCALE"
  adb logcat -c
  adb shell am start -W -n "$APP_ID/.MainActivity" >/dev/null
  sleep 3
  dismiss_anr

  # Populate localized sample kitchen items if button is visible (scroll once if needed)
  if ! tap_resource_id "btn_load_sample"; then
    adb shell input swipe 540 1650 540 900 300 || true
    sleep 1
    tap_resource_id "btn_load_sample" || true
  fi
  sleep 2
  # Scroll back to top so Shelf header + stat cards + top items are framed cleanly
  adb shell input swipe 540 900 540 1800 300 || true
  sleep 1
  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_01_home.png"

  # Navigate to Settings tab and capture localized Settings screen
  tap_resource_id "tab_settings" || true
  sleep 2
  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_02_settings.png"

  if adb logcat -d | grep -q "FATAL EXCEPTION"; then
    echo "ERROR: FATAL EXCEPTION detected in logcat for locale $LOCALE"
    adb logcat -d | tail -n 80
    LOCALE_EXIT=1
  fi
done

adb shell cmd locale set-app-locales "$APP_ID" --locales "" || true

echo "Generating contact sheets..."
if ! python3 -c "import PIL" 2>/dev/null; then
  python3 -m pip install -q --break-system-packages pillow 2>/dev/null || python3 -m pip install -q pillow 2>/dev/null || (sudo apt-get update -qq && sudo apt-get install -y -qq python3-pil) || true
fi
python3 - <<'PY'
import glob, math, os
from PIL import Image, ImageDraw

def make_sheet(pattern, out_path, cols=4, thumb_w=360):
    files = sorted(glob.glob(pattern))
    if not files:
        print(f"No images matched {pattern}")
        return
    thumbs = []
    for f in files:
        try:
            im = Image.open(f).convert("RGB")
            ratio = thumb_w / im.width
            th = int(im.height * ratio)
            im = im.resize((thumb_w, th), Image.Resampling.LANCZOS)
            thumbs.append((os.path.basename(f), im))
        except Exception as e:
            print(f"Skip {f}: {e}")
    if not thumbs:
        return
    cell_h = max(im.height for _, im in thumbs) + 34
    rows = math.ceil(len(thumbs) / cols)
    sheet = Image.new("RGB", (cols * thumb_w, rows * cell_h), (24, 24, 24))
    draw = ImageDraw.Draw(sheet)
    for idx, (name, im) in enumerate(thumbs):
        r, c = divmod(idx, cols)
        x, y = c * thumb_w, r * cell_h
        sheet.paste(im, (x, y + 28))
        draw.text((x + 8, y + 6), name[:46], fill=(240, 240, 240))
    sheet.save(out_path)
    print(f"Saved contact sheet {out_path} ({len(thumbs)} images)")

make_sheet("maestro-artifacts/buttons/*.png", "maestro-artifacts/buttons_contact_sheet.png", cols=5, thumb_w=320)
make_sheet("maestro-artifacts/i18n/*_01_home.png", "maestro-artifacts/i18n_contact_sheet.png", cols=4, thumb_w=360)
make_sheet("maestro-artifacts/i18n/*_02_settings.png", "maestro-artifacts/i18n_settings_contact_sheet.png", cols=4, thumb_w=360)
PY

if [ "$MAESTRO_EXIT" -ne 0 ] || [ "$LOCALE_EXIT" -ne 0 ]; then
  exit 1
fi
