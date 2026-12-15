# Notes for Claude

- Owner has no PC: every change is verified through GitHub Actions (`.github/workflows/android.yml`): build release APK, emulator smoke test (`scripts/smoke-test.sh`, update it when UI texts change), publish `latest` release.
- This sandbox can't reach dl.google.com, so Android builds can't run locally; push and read CI logs.
- Versions are pinned for stability in `gradle/libs.versions.toml` (CMP 1.9.3 set). Upgrade deliberately, one family at a time.
- Room schema is exported (`composeApp/schemas`, commit new versions from the `ci-screenshots` release zip). Any entity change needs a version bump + migration, or users lose data. CI tests updating over the last published build.
- Backup format (`BackupService`) must stay backward compatible: add fields with defaults only.
- Signing key `keystore/sideload.jks` is committed on purpose (sideload only) so updates install over the old app.
- All user-facing text goes in `composeResources/values/strings.xml` (Dutch later). Use ’ instead of escaped apostrophes.
- Keep docs and BACKLOG.md concise.
