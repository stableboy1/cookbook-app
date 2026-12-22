#!/usr/bin/env bash
# Installs the APK on a running emulator and walks through the main flows:
# update over the previous build (data kept), add a recipe, force-stop and reopen,
# search, import/export (best effort, the system file picker varies), settings,
# sharing and the Dutch translation.
# Saves screenshots along the way. Exits non-zero on any failure.
set -euo pipefail

APK="$1"
SHOTS="$2"
PREVIOUS_APK="${3:-}"   # optional: last published build, to test updating over it
PKG="${PKG:-io.github.stableboy1.cookbook}"  # Yummi Beta: io.github.stableboy1.cookbook.beta
# Which parts to run (CI runs them as parallel jobs): core, backup, social.
PARTS="${PARTS:-core backup social}"
has_part() { case " $PARTS " in *" $1 "*) return 0 ;; esac; return 1; }
mkdir -p "$SHOTS"
STEP=0

shot() {
  STEP=$((STEP + 1))
  adb exec-out screencap -p > "$SHOTS/$(printf '%02d' $STEP)-$1.png"
}

DUMP_ERRORS=0
dump() {
  # A stale file must never pass for the current screen.
  adb shell rm -f /sdcard/ui.xml >/dev/null 2>&1 || true
  local out
  out=$(adb shell uiautomator dump /sdcard/ui.xml 2>&1 || true)
  if ! echo "$out" | grep -q "dumped to"; then
    DUMP_ERRORS=$((DUMP_ERRORS + 1))
    # Shown as an annotation (job logs can't be read from everywhere); a few are enough.
    echo "$(date +%T) dump failed: ${out:0:200}" >> "$SHOTS/diag.txt"
    echo '<hierarchy/>'
    return 0
  fi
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
# The emulator's Pixel Launcher sometimes hangs. Its invisible "isn't responding" dialog then
# becomes the window uiautomator reads, so no app text is ever found: hide such dialogs.
adb shell settings put global hide_error_dialogs 1 >/dev/null 2>&1 || true

dismiss_anr() {
  local pos
  pos="$(dump | python3 -c '
import sys, re, xml.etree.ElementTree as ET
root = ET.fromstring(sys.stdin.read())
texts = [n.get("text") for n in root.iter("node")]
if any((t or "").endswith("isn\x27t responding") for t in texts):
    for n in root.iter("node"):
        if n.get("text") in ("Close app", "Wait"):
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

# The welcome tour on a fresh install can appear late (after launch() looked): skip it when it's in the way.
skip_tour() {
  local pos
  pos="$(find_node "Welcome to Yummi")"
  if [ -n "$pos" ]; then
    echo "$(date +%T) tour in the way, Skip at $(find_node Skip)" >> "$SHOTS/diag.txt"
    adb shell input tap $(find_node "Skip") 2>/dev/null || true
    sleep 1.5
  fi
  # "What's new" after the update test.
  pos="$(find_node "Got it")"
  if [ -n "$pos" ]; then
    adb shell input tap $pos 2>/dev/null || true
    sleep 1.5
  fi
}

wait_for() {
  for n in $(seq 1 30); do
    if [ -n "$(find_node "$1")" ]; then return 0; fi
    [ $((n % 3)) -eq 0 ] && skip_tour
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
  for n in $(seq 1 30); do
    if [ -n "$(find_prefix "$1")" ]; then return 0; fi
    [ $((n % 3)) -eq 0 ] && skip_tour
    dismiss_anr
    sleep 1
  done
  echo "FAILED: nothing starting with '$1' found on screen"
  shot "missing-prefix"
  adb logcat -d -t 400 > "$SHOTS/logcat.txt" || true
  exit 1
}

# Taps the spot found by the same screen dump (a second dump can miss it mid-animation).
tap() {
  local pos=""
  for _ in $(seq 1 30); do
    pos="$(find_node "$1")"
    [ -n "$pos" ] && break
    dismiss_anr
    sleep 1
  done
  [ -n "$pos" ] || wait_for "$1"   # reports the failure with a screenshot
  # shellcheck disable=SC2086
  adb shell input tap $pos
  sleep 0.4
}

# Opens a recipe from Home. Only a recipe page is needed, so if "$1" isn't on screen
# (the list is longer than the screen), any recipe that is will do.
open_recipe() {
  local pos
  pos="$(find_node "$1")"
  for t in "Pancakes" "Chocolate mousse" "Greek yogurt bowl" "Lentil salad" "Belgian beef stew" "Overnight oats"; do
    [ -n "$pos" ] && break
    pos="$(find_node "$t")"
  done
  if [ -z "$pos" ]; then tap "$1"; return; fi
  # shellcheck disable=SC2086
  adb shell input tap $pos
  sleep 1
}

keyboard_shown() {
  adb shell dumpsys input_method 2>/dev/null | grep -q "mInputShown=true"
}

# Escape usually closes the keyboard; slow emulators sometimes ignore it, so check and retry.
hide_keyboard() {
  adb shell input keyevent 111
  sleep 0.5
  for _ in 1 2 3; do
    keyboard_shown || return 0
    adb shell input keyevent 111
    sleep 1
  done
  if keyboard_shown; then adb shell input keyevent 4; sleep 1; fi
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
  # A new, empty cookbook first shows the short welcome tour: check it, then skip it (a cold start can be slow).
  local shown=""
  for i in $(seq 1 30); do
    if [ -n "$(find_node "Skip")" ]; then
      # Tap until it's gone: a tap during the tour's fade-in can be ignored.
      [ -z "$shown" ] && { shot welcome; echo "$(date +%T) tour at launch" >> "$SHOTS/diag.txt"; }
      shown=1
      tap "Skip"
      sleep 1.5
      continue
    fi
    [ -n "$shown" ] && break
    # After an update the What's new card covers Home.
    if [ -n "$(find_node "Got it")" ]; then shot whats-new; tap "Got it"; sleep 1.5; break; fi
    # The tour can appear a moment after the home screen: wait a little before deciding there is none.
    [ "$i" -ge 10 ] && [ -n "$(find_node "Add recipe")" ] && break
    sleep 1
  done
}

# Settings is taller than the screen: scroll down if the item isn't visible yet.
tap_in_settings() {
  sleep 0.5
  # Settings is longer than the screen: scroll down step by step, then back up.
  for _ in 1 2 3 4; do
    [ -n "$(find_node "$1")" ] && break
    adb shell input swipe 540 1800 540 700 300   # scroll down
    sleep 1
  done
  if [ -z "$(find_node "$1")" ]; then
    for _ in 1 2 3 4; do adb shell input swipe 540 700 540 1800 300; done   # scroll up
    sleep 1
  fi
  tap "$1"
}

open_settings_item() {
  tap "Settings"
  tap_in_settings "$1"
  sleep 3
}

# For parts that run without "core": a favorite recipe called "Test pancakes".
# Opens the add-recipe screen. The first tap after a cold start can get lost: try again.
# The bowl on Home (Add recipe) opens the New recipe page straight away. Build 154, which the
# update test may start from, shows a menu first.
new_recipe() {
  sleep 2
  for _ in 1 2 3; do
    tap "Add recipe"
    sleep 1.5
    if [ -n "$(find_node "Type it yourself")" ]; then tap "Type it yourself"; sleep 1.5; fi
    [ -n "$(find_node "New recipe")" ] && return 0
  done
  wait_for "New recipe"
}

quick_recipe() {
  new_recipe
  tap "Title"
  type_text "Test pancakes"
  hide_keyboard
  tap "Save"
  wait_for "Add to favorites"
  tap "Add to favorites"
  wait_for "Remove from favorites"
  tap "Back"
  wait_for_prefix "Test pancakes"
}

# Sort lives in the Filter sheet (as chips); Back closes the sheet.
sort_by() {
  tap "Filter"
  wait_for "Filter and sort"
  tap "$1"
  sleep 1
  adb shell input keyevent 4
  sleep 2
}

# Taps the first node whose text starts with "$1".
tap_prefix() {
  wait_for_prefix "$1"
  local pos
  pos="$(find_prefix "$1")"
  # shellcheck disable=SC2086
  adb shell input tap $pos
  sleep 0.5
}

adb logcat -c
# Start clean, whatever the emulator image holds.
adb uninstall "$PKG" >/dev/null 2>&1 || true

# 1. Update test: a recipe made in the previous build must survive installing this one.
PREV_OK=""
if has_part core && [ -n "$PREVIOUS_APK" ] && [ -f "$PREVIOUS_APK" ]; then
  echo "Update test: installing the previous build first."
  PREV_OUT=$(adb install "$PREVIOUS_APK" 2>&1) && PREV_OK=1
  echo "$PREV_OUT" | tee "$SHOTS/update-test.txt"
  [ -n "$PREV_OK" ] || echo "::warning::Couldn't install the previous build (${PREV_OUT//$'\n'/ }); update test skipped."
fi
if [ -n "$PREV_OK" ]; then
  launch
  wait_for "Add recipe"
  new_recipe
  tap "Title"
  type_text "Old version recipe"
  hide_keyboard
    tap "Save"
  sleep 2
  adb shell am force-stop "$PKG"
  INSTALL_OUT=$(adb install -r "$APK" 2>&1 || true)
  echo "$INSTALL_OUT"
  if echo "$INSTALL_OUT" | grep -q "UPDATE_INCOMPATIBLE"; then
    # Happens once, when the signing key changes: the old app has to be removed first.
    echo "::warning::New signing key: this build can't update the previous one (expected once)."
    adb uninstall "$PKG"
    adb install "$APK"
    launch
  else
    launch
    wait_for_prefix "Old"
    check_alive
    shot updated-over-previous-build
    echo "Update test passed: recipe from the previous build is still there."
  fi
else
  adb install -r "$APK"
  launch
fi

wait_for "Yummi"
sleep 2
check_alive
shot home

if ! has_part core; then
  quick_recipe
else
# ---------- Part: core (add, edit, detail, cooking, share, search) ----------
new_recipe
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
  # A new photo opens the pan-and-zoom frame.
  wait_for "Use photo"
  adb shell input swipe 540 1100 300 1100 400
  sleep 1
  shot photo-adjust
  tap "Use photo"
  sleep 2
else
  echo "WARNING: could not find a photo in the picker; continuing without photo."
  adb shell input keyevent 4
  sleep 2
fi
wait_for "New recipe"
check_alive

tap "Title"
type_text "Test pancakes"
hide_keyboard
shot add-step1-filled

tap "Next"
wait_for "Add ingredient"
tap "Qty"
type_text "200"
hide_keyboard
tap "Unit"
shot unit-dropdown
tap "gr"
tap "Ingredient"
type_text "flour"
hide_keyboard
shot add-step2-ingredients

# Free text mode: the row becomes "200 gr flour"; add one more line.
tap "Free text"
tap "Add ingredient"
type_text "Salt to taste"
sleep 1
shot add-step2-free-text-keyboard
hide_keyboard
shot add-step2-free-text

# Paste a list: each line becomes its own ingredient.
tap "Paste a list"
tap "Ingredients, one per line"
type_text "2 eggs"
adb shell input keyevent 66
type_text "300 ml milk"
hide_keyboard
shot paste-dialog
tap "Add"
wait_for "2 eggs"
wait_for "300 ml milk"
shot add-step2-pasted

tap "Next"
tap "Describe this step"
type_text "Mix everything and rest 1 min"
# The keyboard's "Next" key (bottom right on the emulator keyboard) must open a new step.
for n in 2 3 4 5; do
  adb shell input tap 993 2181
  sleep 1
  type_text "Step number $n"
done
sleep 1
wait_for "Step number 5"   # exact match: each step is its own field, not a new line
shot add-step3-many-steps-keyboard
hide_keyboard
shot add-step3-many-steps

tap "Next"
tap "Servings"
type_text "4"
hide_keyboard
tap "e.g. Make sure the chicken cooks for at least 15 minutes."
type_text "Serve warm"
hide_keyboard
shot add-step4-extra-info

tap "Next"
tap "Add a tag"
type_text "Breakfast"
adb shell input keyevent 66    # Enter adds the tag
sleep 1
hide_keyboard
shot add-step5-tags

tap "Save"
wait_for "Add to favorites"
check_alive
shot detail

# Timer: the timer sheet starts a 1 minute timer; it shows at the bottom; stop it.
tap "More options"   # the timer sits behind the three dots, except while cooking
tap "Timer"
wait_for "New timer"
shot timer-sheet
tap "1 min"
tap "Start"
sleep 2
# Android 13+: the first timer asks to allow notifications (for the background alarm).
pos=$(find_node "Allow")
if [ -n "$pos" ]; then shot notification-permission; adb shell input tap $pos; sleep 1; fi
wait_for "Stop timer"
wait_for_prefix "00:5"
shot timer-running
# The countdown notification and the phone alarm are set (log only).
adb shell dumpsys notification --noredact 2>/dev/null | grep -q "timers_running" \
  && echo "Timer notification: shown" || echo "Timer notification: NOT shown"
adb shell dumpsys alarm 2>/dev/null | grep -q "TIMER_DONE" \
  && echo "Timer alarm: scheduled" || echo "Timer alarm: NOT scheduled"
tap "Stop timer"
sleep 1
check_alive

# Keep screen on while a recipe is open (best effort check).
if adb shell dumpsys window windows 2>/dev/null | grep -q "KEEP_SCREEN_ON"; then
  echo "Keep-screen-on is active on the recipe page."
else
  echo "WARNING: could not confirm keep-screen-on from dumpsys."
fi

# Cooking mode: one step at a time; + and - change the number of people and every amount.
adb shell input swipe 540 1800 540 700 300
sleep 1
wait_for "For 4 people"
tap "More people"
wait_for "For 5 people"
shot scaled-people
tap "Back to 4"
wait_for "For 4 people"
# "Start cooking" is always at the bottom of the page.
tap "Start cooking"
wait_for "Ingredients"
shot cooking-ingredients
tap "Steps"
wait_for_prefix "Step 1 of"
shot cooking-mode
tap "Next step"
wait_for_prefix "Step 2 of"
tap "Stop cooking"
sleep 1
# The page is where you left it; the heart sits in the top bar only near the top of the page.
for _ in 1 2 3; do
  [ -n "$(find_node "Add to favorites")" ] && break
  adb shell input swipe 540 700 540 1800 300; sleep 1
done
wait_for "Add to favorites"
adb shell input swipe 540 700 540 1800 300
sleep 1
check_alive

# Share: options sheet, then Android's share sheet (best effort: its look varies).
tap "Share"
wait_for "Share…"
shot share-options
tap "Share…"
sleep 3
shot share-chooser
if [ -n "$(find_node "Share recipe via")" ]; then echo "Share sheet opened."; else echo "WARNING: share sheet not confirmed."; fi
adb shell input keyevent 4
sleep 2
wait_for "Add to favorites"
check_alive

# Share again with the recipe file, then open that file as if it was tapped in WhatsApp:
# the app offers to add it, and says it's already there.
tap "Share"
tap "Add recipe file"
shot share-options-with-file
tap "Share…"
sleep 3
shot share-chooser-with-file
adb shell input keyevent 4
sleep 2
check_alive
adb shell am start -n "$PKG/io.github.stableboy1.cookbook.MainActivity" -a android.intent.action.VIEW -t application/zip \
  -d "content://$PKG.fileprovider/share/recipe/Test%20pancakes%20-%20cookbook.zip" >/dev/null
wait_for "Add to your cookbook?"
shot incoming-recipe-file
tap "Add"
wait_for "You already have this recipe."
shot incoming-recipe-result
tap "Close"
check_alive
# The file opened a second app window on top; go back to the recipe page.
if [ -z "$(find_node "Add to favorites")" ]; then adb shell input keyevent 4; sleep 2; fi
wait_for "Add to favorites"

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

# The layout button cycles: 2 per row -> 3 per row -> list -> 2 per row.
tap "Show 3 per row"
wait_for "Show as list"
shot home-grid3
tap "Show as list"
wait_for "Show as grid"
shot home-list

tap "Search recipes or ingredients"
type_text "flour"
sleep 1
wait_for "Test pancakes"
hide_keyboard
shot search-by-ingredient
tap "Clear search"
# Search also looks in the steps (accents: see TextSearchTest).
tap "Search recipes or ingredients"
type_text "everything"
sleep 1
wait_for "Test pancakes"
hide_keyboard
shot search-in-steps
tap "Clear search"

# Tablet look (screenshots only): pretend the screen is a 1280×800 dp tablet.
tap "Show as grid"
adb shell wm size 2560x1600; adb shell wm density 320
sleep 4
shot tablet-home
pos=$(find_node "Test pancakes")
if [ -n "$pos" ]; then
  adb shell input tap $pos
  sleep 3
  shot tablet-recipe
  adb shell input keyevent 4
  sleep 2
fi
adb shell wm size reset; adb shell wm density reset
sleep 3
check_alive
fi

if has_part backup; then
# ---------- Part: backup (import/export, settings, filters, Dutch, web import) ----------

# Import the demo recipes (best effort: depends on the system file picker).
adb push "$(dirname "$0")/../demo/demo-recipes.json" /sdcard/Download/demo-recipes.json >/dev/null || true
open_settings_item "Put back a backup"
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
shot settings-after-import

# Export (best effort).
tap_in_settings "Back up now"
sleep 3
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

# Share backup (best effort): the share sheet should open with the zip.
tap_in_settings "Send a backup by mail or to Drive"
sleep 4
shot share-backup-chooser
if [ -n "$(find_node "Send backup via")" ]; then echo "Backup share sheet opened."; else echo "WARNING: backup share sheet not confirmed."; fi
adb shell input keyevent 4
sleep 2
check_alive

# Milestone 2 + filters: tags and sort are in the Filter sheet, the chosen ones show on Home.
tap "Back"
launch
wait_for "Yummi"
tap "Filter"
wait_for "Filter and sort"
if [ -n "$(find_node "Find a tag")" ]; then
  tap "Find a tag"
  type_text "Break"
  hide_keyboard
fi
tap "Breakfast"
sleep 1
shot filter-sheet
# The button counts along: "Show 1 recipe", "Show 3 recipes"... ("Show first" is a title.)
for n in "1 recipe" "2 recipes" "3 recipes" "4 recipes" "5 recipes" "6 recipes"; do
  if [ -n "$(find_node "Show $n")" ]; then tap "Show $n"; break; fi
done
wait_for "Clear filters"
shot filter-one-tag
tap "Clear filters"
sleep 1
shot filters-cleared

sort_by "Newest"
shot sort-newest-first
sort_by "Favorites"

# Rating, a new collection and the meal plan on the recipe page.
open_recipe "Test pancakes"
wait_for "Edit"
tap "4 stars"
wait_for "4 out of 5"
sleep 1
tap "Collection"
wait_for "Collections"
tap "E.g. Fancy dinner"
type_text "Weeknight"
hide_keyboard
tap "Create"
sleep 1
shot collection-sheet
adb shell input keyevent 4
sleep 1
wait_for "Weeknight"
shot detail-rated
# Tap the leaf to mark as vegetarian, then again to undo.
tap "Vegetarian"
wait_for "Marked as vegetarian"
shot detail-vegetarian
tap "Vegetarian"
wait_for "No longer marked as vegetarian"
# Plan: the week view shows what's already planned; the month view is a calendar.
tap "Plan"
wait_for "Which day?"
sleep 1
shot plan-picker-week
tap "Month"
sleep 1
shot plan-picker-month
adb shell input keyevent 4
sleep 1
check_alive
tap "Back"
wait_for "Yummi"
# Collections can sit past the edge of the chip row: slide it, and back afterwards.
row_y=$(find_node "All recipes" | cut -d' ' -f2)
if [ -z "$(find_prefix "Weeknight")" ]; then adb shell input swipe 800 "$row_y" 300 "$row_y" 300; sleep 1; fi
tap_prefix "Weeknight"
sleep 1
shot home-collection
if [ -z "$(find_node "All recipes")" ]; then adb shell input swipe 300 "$row_y" 900 "$row_y" 300; sleep 1; fi
tap "All recipes"
sleep 1
shot home-continue
tap "Week"
wait_for "Today"
shot meal-plan
# The wheel: spin a 5-day menu and put it on the calendar from next Monday.
tap "Spin"
wait_for "What shall I cook?"
tap "5 days"
tap "Spin 5 times"
sleep 3
shot wheel-spinning
# Skip lands the remaining spins at once (the slow emulator may already be done).
if [ -n "$(find_node "Skip")" ]; then tap "Skip"; sleep 2; shot wheel-skipped; else sleep 10; fi
# The menu is below the wheel: scroll down to it.
for _ in 1 2 3; do
  [ -n "$(find_node "Add to calendar")" ] && break
  adb shell input swipe 540 1800 540 600 300
  sleep 1.5
done
wait_for "Add to calendar"
shot wheel-week-menu
check_alive
tap "Add to calendar"
tap "Next Monday"
wait_for "Put this week on the list"
sleep 1
shot plan-week-menu
# Move (behind ⋮): pick a recipe, then the banner explains where to tap.
tap_prefix "Options for "
tap "Move to another day"
sleep 1
shot plan-moving
tap "Cancel"
check_alive
# Shopping list: add the week's meals and a typed item, then tick it off.
tap "Shopping list"
tap "Add recipes"
wait_for_prefix "Add this week"
tap_prefix "Add this week"
sleep 2
shot shopping-week
tap "Add an item"
type_text "Napkins"
adb shell input keyevent 66
sleep 1
hide_keyboard
# It goes to its own aisle, which can be below the screen when the list is long.
for _ in 1 2 3 4 5; do
  [ -n "$(find_node "Napkins")" ] && break
  adb shell input swipe 540 1700 540 900 300; sleep 1
done
wait_for "Napkins"
# Ticking it off moves it down into "In your basket" (below the screen).
tap "Napkins"
sleep 2
shot shopping-ticked
check_alive
tap "Back"
wait_for "Yummi"

open_settings_item "Manage tags"
wait_for "Breakfast"
check_alive
shot manage-tags
tap "Back"
wait_for "Settings"
shot settings

# Theme: dark, then back to following the phone (the default).
tap_in_settings "Dark"
sleep 2
check_alive
shot settings-dark
tap "Back"
wait_for "Yummi"
shot home-dark
open_recipe "Test pancakes"
wait_for "Edit"
shot detail-dark
tap "Back"
open_settings_item "Phone"
check_alive

# Keep screen on can be switched off (on its own page).
tap_in_settings "Timer and screen"
tap "Keep screen on"
sleep 1
shot keep-screen-off
tap "Back"
wait_for "Settings"
tap "Back"
open_recipe "Test pancakes"
wait_for "Edit"
if adb shell dumpsys window windows 2>/dev/null | grep -q "KEEP_SCREEN_ON"; then
  echo "WARNING: screen still kept on after switching it off."
else
  echo "Keep-screen-on switched off."
fi
tap "Back"
open_settings_item "Timer and screen"
tap "Keep screen on"   # back on for the next run
tap "Back"
wait_for "Settings"

# Dutch: the whole app switches, then back to English.
tap_in_settings "Nederlands"
wait_for "Instellingen"
check_alive
shot settings-dutch
tap "Terug"
wait_for "Recept toevoegen"
shot home-dutch
open_recipe "Test pancakes"
wait_for "Bewerken"
shot detail-dutch
tap "Terug"
tap "Instellingen"
tap_in_settings "English"
wait_for "Settings"
tap "Back"
wait_for "Add recipe"
check_alive

# Import from web pages / other apps' HTML exports (best effort: the file picker varies).
adb push "$(dirname "$0")/../demo/demo-import.html" /sdcard/Download/demo-import.html >/dev/null || true
open_settings_item "Bring in recipes"
tap "Import web pages or exports"
if [ -z "$(find_node "demo-import.html")" ]; then
  [ -n "$(find_node "Show roots")" ] && adb shell input tap $(find_node "Show roots") && sleep 2
  [ -n "$(find_node "Downloads")" ] && adb shell input tap $(find_node "Downloads") && sleep 3
fi
POS="$(find_node "demo-import.html")"
if [ -n "$POS" ]; then
  # shellcheck disable=SC2086
  adb shell input tap $POS
  sleep 1
  # Multiple selection: a tap may only select the file; confirm if the picker asks.
  [ -n "$(find_node "Select")" ] && adb shell input tap $(find_node "Select") && sleep 2
  [ -n "$(find_node "SELECT")" ] && adb shell input tap $(find_node "SELECT") && sleep 2
  wait_for "Found 2 recipes"
  shot html-import-preview
  tap "Import (2)"
  wait_for "Imported 2 recipes"
  shot html-import-result
  tap "Close"
  echo "HTML import passed."
else
  echo "WARNING: could not find the HTML demo file in the picker; skipped HTML import test."
  adb shell input keyevent 4
  sleep 2
fi
check_alive

# A page shared from the browser opens "Import from a link" with the address filled in.
adb shell am start -n "$PKG/io.github.stableboy1.cookbook.MainActivity" -a android.intent.action.SEND -t text/plain \
  --es android.intent.extra.TEXT "'Try this https://example.com/recipe'" >/dev/null
wait_for "Import from a link"
shot import-link-shared
tap "Cancel"
check_alive

# Android's own backup (Google account) keeps nothing of an app over 25 MB. With 40 MB of photos the
# recipes must still come back after removing and reinstalling the app (Android's test transport).
adb root >/dev/null 2>&1 || true
sleep 3
adb wait-for-device
OWNER="$(adb shell stat -c %u "/data/data/$PKG" | tr -d '\r')"
adb shell "mkdir -p /data/data/$PKG/files/photos; for i in \$(seq 1 40); do head -c 1000000 /dev/urandom > /data/data/$PKG/files/photos/test\$i.jpg; done; chown -R $OWNER:$OWNER /data/data/$PKG/files; restorecon -R /data/data/$PKG/files"
adb shell input keyevent 3
sleep 2
adb shell bmgr enable true
adb shell bmgr transport com.android.localtransport/.LocalTransport
adb shell settings put secure backup_local_transport_parameters 'is_encrypted=true'
adb shell bmgr backupnow "$PKG" > "$SHOTS/bmgr.txt" 2>&1 || true
if ! grep -q "$PKG with result: Success" "$SHOTS/bmgr.txt"; then
  echo "FAILED: Android backup: $(tail -3 "$SHOTS/bmgr.txt")"
  adb logcat -d | grep -iE "backup" | tail -60 > "$SHOTS/bmgr-log.txt" || true
  exit 1
fi
adb uninstall "$PKG" >/dev/null
adb install "$APK" >/dev/null
adb shell "ls /data/data/$PKG/databases; ls /data/data/$PKG/files/photos | wc -l" >> "$SHOTS/bmgr.txt" 2>&1 || true
launch
shot restored-from-android-backup
tap "Search recipes or ingredients"
type_text "pancakes"
wait_for_prefix "Test pancakes"
shot restored-recipe
echo "Android backup kept the recipes, with 40 MB of photos on the phone."
check_alive
fi

if has_part social; then
# ---------- Part: social (account, Feed, comments, Chats, delete account) ----------
# Friends: the account screen opens from Feed on Home (fresh start, also checks
# the app starts fine with the online part).
adb shell am force-stop "$PKG"
launch
wait_for "Yummi"
tap "Feed"
tap "Create a free account"
wait_for "Create account"
wait_for "Continue with Google"
shot friends-signed-out
# Best effort: create a throwaway account on the server, check Friends, then delete it again.
# Needs the server tables (Supabase migration); without them this only warns.
CI_USER="ci_$(date +%s | tail -c 9)"
tap "Your name"
type_text "CI test"
hide_keyboard
tap "Username"
type_text "$CI_USER"
hide_keyboard
tap "Email"
type_text "$CI_USER@example.com"
hide_keyboard
tap "Password"
type_text "Ci-test-pass-2026"
hide_keyboard
tap "Repeat password"
type_text "Ci-test-pass-2026"
hide_keyboard
# "Create account" is both the chip and the button; the button is the last one.
POS="$(dump | python3 -c '
import sys, re, xml.etree.ElementTree as ET
hits = [n for n in ET.fromstring(sys.stdin.read()).iter("node") if n.get("text") == "Create account"]
if hits:
    x1, y1, x2, y2 = map(int, re.findall(r"\d+", hits[-1].get("bounds")))
    print((x1 + x2) // 2, (y1 + y2) // 2)
')"
# shellcheck disable=SC2086
[ -n "$POS" ] && adb shell input tap $POS
SIGNED_IN=""
sleep 3
shot friends-sign-up-message   # catches an error message before it fades
for _ in $(seq 1 25); do
  if [ -n "$(find_node "Your friends (0)")" ]; then SIGNED_IN=1; break; fi
  sleep 1
done
shot friends-after-sign-up
{ adb logcat -d | grep -E "CookbookSocial|System.out|FATAL|supabase" | tail -60; } > "$SHOTS/social-log.txt" || true
if [ -n "$SIGNED_IN" ]; then
  echo "Account created; friends screen shown."
  tap "Edit profile"
  wait_for "Your profile"
  shot profile
  # Profile picture from the gallery (best effort: the picker varies).
  tap "Gallery"
  sleep 3
  POS="$(find_prefix "Photo taken")"
  if [ -z "$POS" ]; then POS="$(find_prefix "Photo")"; fi
  if [ -n "$POS" ]; then
    # shellcheck disable=SC2086
    adb shell input tap $POS
    wait_for "Use photo"
    tap "Use photo"
    sleep 3
    shot profile-photo
    if [ -n "$(find_prefix "Something went wrong")" ]; then
      echo "FAILED: profile picture upload"
      { adb logcat -d | grep CookbookSocial | tail -5; } || true
      exit 1
    fi
    echo "Profile picture uploaded."
  else
    echo "WARNING: no photo in the picker; skipped profile picture."
    adb shell input keyevent 4
    sleep 2
  fi
  # Share a recipe on the Feed, and see it there (checks the server rules for posts).
  adb shell input keyevent 4   # profile -> friends
  sleep 1
  adb shell input keyevent 4   # friends -> feed
  sleep 1
  adb shell input keyevent 4   # feed -> home
  sleep 2
  wait_for_prefix "Test pancakes"
  # shellcheck disable=SC2046
  adb shell input tap $(find_prefix "Test pancakes")
  wait_for "Edit"
  tap "Share"
  wait_for "All friends"
  tap "All friends"
  shot share-with-friends
  tap "Post on the Feed"
  sleep 6   # the "Shared" message can fade before a screen dump; the Feed check below is what counts
  adb shell input keyevent 4
  sleep 2
  tap "Feed"
  wait_for_prefix "Test pancakes"
  wait_for "Comments"
  shot feed-with-post
  echo "Post shows on the Feed."
  # Step 3: like, comment, Chats tab, "Friends can see my recipes".
  tap "Like"
  wait_for "Unlike"
  tap "Comments"
  wait_for "Add a comment"
  tap "Add a comment"
  type_text "Looks good"
  hide_keyboard
  tap "Send comment"
  wait_for_prefix "Looks"
  tap "Like comment"
  wait_for "Remove like"
  tap "Reply"
  wait_for_prefix "Replying to"
  tap "Write a reply"
  type_text "Thanks"
  hide_keyboard
  tap "Send comment"
  wait_for "Add a comment"     # the field empties once the reply is saved
  wait_for_prefix "Thanks"
  shot comments
  adb shell input keyevent 4
  sleep 1
  tap "Chats"
  wait_for_prefix "No chats yet"
  shot chats-tab
  # Notifications: your own likes and comments never notify you, so the list is empty.
  tap "Notifications"
  wait_for_prefix "Nothing yet"
  shot notifications
  adb shell input keyevent 4
  sleep 1
  tap "Friends"
  tap "Friends can see my recipes"
  sleep 8
  shot share-recipes-on
  echo "Like, comment, Chats and recipe sharing ran."
  tap "Edit profile"
  wait_for "Your profile"
  adb shell input swipe 540 1800 540 700 300
  sleep 1
  tap "Delete account"
  wait_for "Delete your account?"
  tap "Delete account"
  wait_for "Create account"
  echo "Account deleted again."
  adb shell input keyevent 4   # friends -> feed
  sleep 1
else
  echo "WARNING: sign-up didn't finish (server not ready?); see friends-after-sign-up screenshot."
  dump > "$SHOTS/friends-ui.xml" || true
fi
adb shell input keyevent 4
sleep 2
check_alive
fi

echo "Smoke test passed ($PARTS)."
