#!/usr/bin/env bash
# Installs the APK on a running emulator and walks through the main flows:
# update over the previous build (data kept), add a recipe, force-stop and reopen,
# search, and import/export (best effort, the system file picker varies).
# Saves screenshots along the way. Exits non-zero on any failure.
set -euo pipefail

APK="$1"
SHOTS="$2"
PREVIOUS_APK="${3:-}"   # optional: last published build, to test updating over it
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

# Like wait_for, but matches the start of a text (slow emulator typing can cut text short).
wait_for_prefix() {
  for _ in $(seq 1 30); do
    if [ -n "$(find_prefix "$1")" ]; then return 0; fi
    dismiss_anr
    sleep 1
  done
  echo "FAILED: nothing starting with '$1' found on screen"
  shot "missing-prefix"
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

launch() {
  adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null
}

open_menu_item() {
  tap "Menu"
  tap "$1"
  sleep 3
}

adb logcat -c

# 1. Update test: a recipe made in the previous build must survive installing this one.
if [ -n "$PREVIOUS_APK" ] && [ -f "$PREVIOUS_APK" ]; then
  adb install "$PREVIOUS_APK"
  launch
  tap "Add recipe"
  tap "Title"
  type_text "Old version recipe"
  adb shell input keyevent 111
  sleep 1
  tap "Save"
  sleep 2
  adb shell am force-stop "$PKG"
  adb install -r "$APK"
  launch
  wait_for_prefix "Old version"
  check_alive
  shot updated-over-previous-build
  echo "Update test passed: recipe from the previous build is still there."
else
  adb install -r "$APK"
  launch
fi

wait_for "Seppe’s cookbook"
sleep 2
check_alive
shot home

tap "Add recipe"
wait_for "New recipe"
shot add-step1

# Photo from gallery. The system picker UI differs per version, so this part is best effort.
tap "Gallery"
sleep 3
shot photo-picker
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

tap "Title"
type_text "Test pancakes"
adb shell input keyevent 111
sleep 1
shot add-step1-filled

tap "Next"
wait_for "Add ingredient"
tap "Qty"
type_text "200"
adb shell input keyevent 111
sleep 1
tap "Unit"
shot unit-dropdown
tap "gr"
tap "Ingredient"
type_text "flour"
adb shell input keyevent 111
sleep 1
shot add-step2-ingredients

# Free text mode: the row becomes "200 gr flour"; add one more line.
tap "Free text"
tap "Add ingredient"
type_text "Salt to taste"
sleep 1
shot add-step2-free-text-keyboard
adb shell input keyevent 111
sleep 1
shot add-step2-free-text

# Paste a list: each line becomes its own ingredient.
tap "Paste a list"
tap "Ingredients, one per line"
type_text "2 eggs"
adb shell input keyevent 66
type_text "300 ml milk"
adb shell input keyevent 111
sleep 1
shot paste-dialog
tap "Add"
wait_for "2 eggs"
wait_for "300 ml milk"
shot add-step2-pasted

tap "Next"
tap "Describe this step"
type_text "Mix everything"
# The keyboard's "Next" key (bottom right on the emulator keyboard) must open a new step.
for n in 2 3 4 5; do
  adb shell input tap 993 2181
  sleep 1
  type_text "Step number $n"
done
sleep 1
wait_for "Step number 5"   # exact match: each step is its own field, not a new line
shot add-step3-many-steps-keyboard
adb shell input keyevent 111
sleep 1
shot add-step3-many-steps

tap "Next"
tap "e.g. Make sure the chicken cooks for at least 15 minutes."
type_text "Serve warm"
adb shell input keyevent 111
sleep 1
shot add-step4-extra-info

tap "Next"
tap "Add a tag"
type_text "Breakfast"
adb shell input keyevent 66    # Enter adds the tag
sleep 1
adb shell input keyevent 111
sleep 1
shot add-step5-tags

tap "Save"
wait_for "Add to favorites"
check_alive
shot detail

# Keep screen on while a recipe is open (best effort check).
if adb shell dumpsys window windows 2>/dev/null | grep -q "KEEP_SCREEN_ON"; then
  echo "Keep-screen-on is active on the recipe page."
else
  echo "WARNING: could not confirm keep-screen-on from dumpsys."
fi

# Remove a tag from this recipe, then undo.
tap "Options for tag Breakfast"
shot tag-menu
tap "Remove from this recipe"
wait_for "Undo"
shot tag-removed
tap "Undo"
sleep 2
wait_for "Options for tag Breakfast"

tap "Add to favorites"
wait_for "Remove from favorites"
tap "Back"
wait_for "Test pancakes"
shot home-grid

# Restart the app completely: the recipe must still be there.
adb shell am force-stop "$PKG"
sleep 1
launch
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
tap "Clear search"

# Import the demo recipes (best effort: depends on the system file picker).
adb push "$(dirname "$0")/../demo/demo-recipes.json" /sdcard/Download/demo-recipes.json >/dev/null || true
open_menu_item "Import recipes"
shot import-picker
if [ -z "$(find_node "demo-recipes.json")" ]; then
  [ -n "$(find_node "Show roots")" ] && adb shell input tap $(find_node "Show roots") && sleep 2
  [ -n "$(find_node "Downloads")" ] && adb shell input tap $(find_node "Downloads") && sleep 3
fi
POS="$(find_node "demo-recipes.json")"
if [ -n "$POS" ]; then
  # shellcheck disable=SC2086
  adb shell input tap $POS
  sleep 4
  shot import-result
  if [ -n "$(find_node "Imported 10 recipes")" ] || [ -n "$(find_node "Chocolate mousse")" ]; then
    echo "Import test passed."
  else
    echo "WARNING: import result not confirmed on screen."
  fi
  check_alive
else
  echo "WARNING: could not find the demo file in the system picker; skipped import test."
  adb shell input keyevent 4
  sleep 2
fi
shot home-after-import

# Export (best effort).
open_menu_item "Export recipes"
shot export-picker
POS="$(find_node "SAVE")"
if [ -z "$POS" ]; then POS="$(find_node "Save")"; fi
if [ -n "$POS" ]; then
  # shellcheck disable=SC2086
  adb shell input tap $POS
  sleep 1
  shot export-result
  if [ -n "$(find_prefix "Exported")" ]; then echo "Export test passed."; else echo "WARNING: export result not confirmed."; fi
  check_alive
else
  echo "WARNING: could not find the save button in the system picker; skipped export test."
  adb shell input keyevent 4
fi

# Milestone 2: combined tag filters, sorting, manage tags, dark mode.
launch
wait_for "Seppe’s cookbook"
tap "Breakfast"
wait_for "Clear tags"
shot filter-one-tag
POS="$(find_node "Vegetarian")"
if [ -n "$POS" ]; then
  # shellcheck disable=SC2086
  adb shell input tap $POS
  sleep 1
  shot filter-two-tags
fi
tap "Clear tags"
sleep 1
shot filters-cleared

open_menu_item "Newest first"
shot sort-newest-first
open_menu_item "Favorites first"

open_menu_item "Manage tags"
wait_for "Breakfast"
check_alive
shot manage-tags
tap "Back"

open_menu_item "Dark mode"
wait_for "Seppe’s cookbook"
check_alive
shot home-dark
tap "Test pancakes"
wait_for "Edit"
shot detail-dark
tap "Back"
open_menu_item "Dark mode"   # back to light for the next run
check_alive

echo "Smoke test passed."
