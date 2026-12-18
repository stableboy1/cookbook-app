# Cookbook

Seppe’s cookbook: a personal, offline recipe app. Android first, iOS later.
Kotlin Multiplatform + Compose Multiplatform + Material 3, Room (KMP) database.

## Install on your Android phone

Every push builds a signed APK in GitHub Actions and publishes it as the **latest** release.

1. On your phone, open the repo's **Releases** page (signed in to GitHub) and tap **Cookbook.apk** under "latest".
2. Open the downloaded file. The first time, Android asks to allow installs from your browser: tap **Settings**, turn on **Allow from this source**, go back.
3. Tap **Install**. If Play Protect warns about an unknown app, tap **More details → Install anyway**.
4. Updating: repeat the steps. Every build is signed with the same key, so it installs over the old version and keeps your recipes.

## Backup and demo recipes

Settings (⚙) → **Export recipes** saves a `.zip` with all recipes and photos. **Import recipes** reads such a `.zip`, or a `.json` file like `demo/demo-recipes.json` (10 demo recipes, also attached to the latest release). Recipes whose title already exists are skipped. **Share backup** sends the same `.zip` by mail or to Drive.

## Project layout

- `composeApp/src/commonMain` — shared UI, view models, Room database (used by Android and iOS)
- `composeApp/src/androidMain` — Android entry point, camera/gallery, photo compression
- `composeApp/src/iosMain` — iOS entry point (scaffold, milestone 4)
- `composeApp/schemas` — exported Room schemas (needed for future migrations)
- `scripts/smoke-test.sh` — emulator check run in CI (update over previous build, add recipe, restart, search, import/export, settings, sharing, Dutch)
- `demo/demo-recipes.json` — demo recipes for Import (checked by a unit test)

See [BACKLOG.md](BACKLOG.md) for what's next.

## License

© Seppe. All rights reserved; not licensed for reuse. Fonts: see `licenses/` (SIL Open Font License).
