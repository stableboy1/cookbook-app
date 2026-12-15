#!/usr/bin/env bash
# Installs the APK on a running emulator and walks through milestone 1's "done" check:
# add a recipe, force-stop the app, reopen it, and find the recipe again.
# Saves screenshots along the way. Exits non-zero on any failure.
set -euo pipefail

APK="$1"
SHOTS="$2"
PKG="io.github.stableboy1.cookbook"
mkdir -p "$SHOTS"
STEP=0

shot() {
  STEP=$((STEP + 1))
  adb exec-out screencap -p > "$SHOTS/$(printf '%02d' $STEP)-$1.png"
}

dump() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
  adb exec-out cat /sdcard/ui.xml
}

# Prints "x y" of the center of the first node whose text, content-desc or hint equals $1.
find_node() {
  dump | python3 -c '
import sys, re, xml.etree.ElementTree as ET
want = sys.argv[1]
root = ET.fromstring(sys.stdin.read())
for n in root.iter("node"):
    if want in (n.get("text"), n.get("content-desc"), n.get("hint")):
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
' "$1"
}

# Like find_node, but matches the start of text or content-desc.
find_prefix() {
  dump | python3 -c '
import sys, re, xml.etree.ElementTree as ET
want = sys.argv[1]
root = ET.fromstring(sys.stdin.read())
for n in root.iter("node"):
    if (n.get("text") or "").startswith(want) or (n.get("content-desc") or "").startswith(want):
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
' "$1"
}

# Slow CI emulators sometimes show "<system app> isn't responding": tap "Wait" and go on.
dismiss_anr() {
  local pos
  pos="$(dump | python3 -c '
import sys, re, xml.etree.ElementTree as ET
root = ET.fromstring(sys.stdin.read())
texts = [n.get("text") for n in root.iter("node")]
if any((t or "").endswith("isn\x27t responding") for t in texts):
    for n in root.iter("node"):
        if n.get("text") == "Wait":
            x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
            print((x1 + x2) // 2, (y1 + y2) // 2)
            break
')"
  if [ -n "$pos" ]; then
    echo "Dismissed a system 'not responding' dialog."
    # shellcheck disable=SC2086
    adb shell input tap $pos
    sleep 2
  fi
}

wait_for() {
  for _ in $(seq 1 30); do
    if [ -n "$(find_node "$1")" ]; then return 0; fi
    dismiss_anr
    sleep 1
  done
  echo "FAILED: '$1' not found on screen"
  shot "missing-$(echo "$1" | tr -c 'a-zA-Z0-9' '_')"
  dump > "$SHOTS/last-ui.xml" || true
  adb logcat -d -t 400 > "$SHOTS/logcat.txt" || true
  exit 1
}

tap() {
  wait_for "$1"
  # shellcheck disable=SC2046
  adb shell input tap $(find_node "$1")
  sleep 1
}

type_text() {
  adb shell input text "$(echo "$1" | sed 's/ /%s/g')"
  sleep 0.5
}

check_alive() {
  if ! adb shell pidof "$PKG" >/dev/null; then
    echo "FAILED: app is not running (crash?)"
    adb logcat -d -t 400 > "$SHOTS/logcat.txt" || true
    exit 1
  fi
}

# A large test photo in the gallery (checks picking + downscaling).
# Shared storage can take a moment after boot; retry, and never fail the test on this.
for _ in $(seq 1 20); do
  if adb shell mkdir -p /sdcard/Pictures >/dev/null 2>&1 &&
     adb push "$(dirname "$0")/test-photo.jpg" /sdcard/Pictures/test-photo.jpg >/dev/null 2>&1; then
    echo "Test photo pushed."
    break
  fi
  sleep 3
done
adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Pictures/test-photo.jpg >/dev/null || true
adb shell content call --uri content://media/external/file --method scan_volume --arg external_primary >/dev/null 2>&1 || true
sleep 3

adb install -r "$APK"
adb logcat -c
adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null
wait_for "Cookbook"
sleep 2
check_alive
shot home-empty

tap "Add recipe"
wait_for "New recipe"
shot add-step1

# Photo from gallery. The system picker UI differs per version, so this part is best effort.
tap "Gallery"
sleep 3
shot photo-picker
dump > "$SHOTS/photo-picker-ui.xml" || true
POS="$(find_prefix "Photo taken")"
if [ -z "$POS" ]; then POS="$(find_prefix "Photo")"; fi
if [ -n "$POS" ]; then
  # shellcheck disable=SC2086
  adb shell input tap $POS
  sleep 4
  echo "Picked a photo from the gallery."
else
  echo "WARNING: could not find a photo in the picker; continuing without photo."
  adb shell input keyevent 4
  sleep 2
fi
wait_for "New recipe"
check_alive
shot add-step1-photo

tap "Title"
type_text "Test pancakes"
adb shell input keyevent 111   # hide keyboard (Escape)
sleep 1
shot add-step1-filled

tap "Next"
wait_for "Add ingredient"
tap "Qty"
type_text "200"
tap "Unit"
type_text "g"
tap "Ingredient"
type_text "flour"
adb shell input keyevent 111
sleep 1
shot add-step2-ingredients

tap "Next"
tap "Describe this step"
type_text "Mix and fry"
adb shell input keyevent 111
sleep 1
shot add-step3-steps

tap "Next"
tap "Add a tag"
type_text "Breakfast"
adb shell input keyevent 66    # Enter adds the tag
sleep 1
adb shell input keyevent 111
sleep 1
shot add-step4-tags

# Save from the bottom bar of the last step.
tap "Save"
wait_for "Ingredients"
check_alive
shot detail

tap "Add to favorites"
wait_for "Remove from favorites"
shot detail-favorite

tap "Back"
wait_for "Test pancakes"
shot home-grid

# Restart the app completely: the recipe must still be there.
adb shell am force-stop "$PKG"
sleep 1
adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null
wait_for "Test pancakes"
check_alive
shot home-after-restart

tap "Show as list"
wait_for "Show as grid"
shot home-list

tap "Search recipes or ingredients"
type_text "flour"
sleep 1
wait_for "Test pancakes"
adb shell input keyevent 111
sleep 1
shot search-by-ingredient

echo "Smoke test passed."
