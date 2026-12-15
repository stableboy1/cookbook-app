# Cookbook

A personal, offline recipe app. Android first, iOS later.
Kotlin Multiplatform + Compose Multiplatform + Material 3, Room (KMP) database.

## Install on your Android phone

Every push builds a signed APK in GitHub Actions and publishes it as the **latest** release.

1. On your phone, open the repo's **Releases** page (signed in to GitHub) and tap **Cookbook.apk** under "latest".
2. Open the downloaded file. The first time, Android asks to allow installs from your browser: tap **Settings**, turn on **Allow from this source**, go back.
3. Tap **Install**. If Play Protect warns about an unknown app, tap **More details → Install anyway**.
4. Updating: repeat the steps. Every build is signed with the same key, so it installs over the old version and keeps your recipes.

## Project layout

- `composeApp/src/commonMain` — shared UI, view models, Room database (used by Android and iOS)
- `composeApp/src/androidMain` — Android entry point, camera/gallery, photo compression
- `composeApp/src/iosMain` — iOS entry point (scaffold, milestone 3)
- `composeApp/schemas` — exported Room schemas (needed for future migrations)
- `scripts/smoke-test.sh` — emulator check run in CI (add recipe, restart, still there)

See [BACKLOG.md](BACKLOG.md) for what's next.
