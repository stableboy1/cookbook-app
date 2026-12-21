#!/usr/bin/env bash
# Puts the website (site/) online on Cloudflare Pages, with the Android APK, version.json
# (the app's update check) and the iPhone/iPad web app under /app.
#   beta: beta.seppes-cookbook.pages.dev (Cloudflare branch "beta")
#   prod: seppes-cookbook.pages.dev (production branch "main")
# Usage: deploy-site.sh <beta|prod> <Cookbook.apk> <web app folder> <build number>
# Needs CLOUDFLARE_API_TOKEN and CLOUDFLARE_ACCOUNT_ID. Run from the repo root (functions/ is read from there).
set -euo pipefail
CHANNEL=$1 APK=$2 WEB=$3 RUN=$4
case "$CHANNEL" in
  beta) BRANCH=beta; SITE=https://beta.seppes-cookbook.pages.dev ;;
  prod) BRANCH=main; SITE=https://seppes-cookbook.pages.dev ;;
  *) echo "::error::Unknown channel $CHANNEL"; exit 1 ;;
esac
# A deploy replaces the whole site, so a missing web app would take the iPhone app offline.
if [ ! -f "$WEB/index.html" ]; then
  echo "::error::No web app to put online ($WEB): $CHANNEL website not updated."
  exit 1
fi
OUT=$(mktemp -d)
cp -r site/. "$OUT/"
cp -r "$WEB" "$OUT/app"
cp "$APK" "$OUT/Cookbook.apk"
printf '{"versionCode": %s, "versionName": "0.1.%s", "apk": "%s/Cookbook.apk"}\n' "$RUN" "$RUN" "$SITE" > "$OUT/version.json"
if [ "$CHANNEL" = beta ]; then
  sed -i 's|<title>Yummi</title>|<title>Yummi Beta</title>|; s|<h1>Yummi</h1>|<h1>Yummi Beta</h1>|; s|</header>|</header>\n  <div class="card tip"><p style="margin:0"><strong>Test version.</strong> Yummi Beta has its own test data and installs next to the normal Yummi app. For the real app, go to <a href="https://seppes-cookbook.pages.dev">seppes-cookbook.pages.dev</a>.</p></div>|' "$OUT/index.html"
  printf '/*\n  X-Robots-Tag: noindex\n' >> "$OUT/_headers"
fi
# Creates the project the first time (fails harmlessly once it exists).
npx --yes wrangler@4 pages project create seppes-cookbook --production-branch=main > create.log 2>&1 || true
if ! npx --yes wrangler@4 pages deploy "$OUT" --project-name=seppes-cookbook --branch="$BRANCH" --commit-dirty=true > deploy.log 2>&1; then
  cat create.log deploy.log
  echo "::error::Cloudflare deploy failed: $(grep -iE 'error|✘' create.log deploy.log | tail -3 | tr '\n' ' ')"
  exit 1
fi
tail -5 deploy.log
