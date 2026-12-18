# Notes for Claude

- Owner has no PC: every change is verified through GitHub Actions (`.github/workflows/android.yml`): build release APK, emulator smoke test (`scripts/smoke-test.sh`, update it when UI texts change), publish `latest` release.
- Builds and unit tests can run locally (Android SDK in /opt/android-sdk, local.properties); emulator tests run in CI only. Web app: `composeApp/src/wasmJsMain` (see `scripts/web-smoke.js`).
- Versions are pinned for stability in `gradle/libs.versions.toml` (CMP 1.10.3 set, Kotlin 2.3.20). Upgrade deliberately, one family at a time.
- Room 3 (`androidx.room3`, KSP only, DAO functions suspend or Flow). Room schema is exported (`composeApp/schemas`, commit new versions from the `ci-screenshots` release zip). Any entity change needs a version bump + migration, or users lose data. CI tests updating over the last published build.
- Backup format (`BackupService`) must stay backward compatible: add fields with defaults only.
- Release signing key: `keystore/release.jks.enc` (encrypted), password only in the `SIGNING_PASSWORD` GitHub secret; CI decrypts it. `keystore/sideload.jks` is the old key, now only for debug builds. Never commit the decrypted key.
- All user-facing text goes in `composeResources/values/strings.xml` (Dutch later). Use ’ instead of escaped apostrophes.
- Keep docs and BACKLOG.md concise.
