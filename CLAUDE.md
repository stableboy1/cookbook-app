# Notes for Claude

- Owner has no PC: every change is verified through GitHub Actions. Pushes to `claude/**` publish **Yummi Beta** only and park the production `candidate`; production changes only via the Promote workflow (`promote.yml`), started by Seppe. See RELEASING.md. Emulator smoke test: `scripts/smoke-test.sh` (update it when UI texts change).
- Channel switch: `YUMMI_CHANNEL=beta` → generated `BuildChannel.BETA` (server, site, Firebase app, app id). Beta must never use production data.
- Builds and unit tests can run locally (Android SDK in /opt/android-sdk, local.properties); emulator tests run in CI only. Web app: `composeApp/src/wasmJsMain` (see `scripts/web-smoke.js`).
- Versions are pinned for stability in `gradle/libs.versions.toml` (CMP 1.10.3 set, Kotlin 2.3.20). Upgrade deliberately, one family at a time.
- Room 3 (`androidx.room3`, KSP only, DAO functions suspend or Flow). Room schema is exported (`composeApp/schemas`, commit new versions from the `ci-screenshots` release zip). Any entity change needs a version bump + migration, or users lose data. CI tests updating over the last published build.
- Backup format (`BackupService`) must stay backward compatible: add fields with defaults only.
- Release signing key: `keystore/release.jks.enc` (encrypted), password only in the `SIGNING_PASSWORD` GitHub secret; CI decrypts it. `keystore/sideload.jks` is the old key, now only for debug builds. Never commit the decrypted key.
- All user-facing text goes in `composeResources/values/strings.xml` and `values-nl/strings.xml`. Use ’ instead of escaped apostrophes.
- Save usage: put `[quick]` in the commit message for low-risk changes (skips the emulator test); wait for CI with one blocking loop, not repeated polls.
- Friends use production. Never change or remove existing Supabase tables/columns or Room data in a way older app versions can't handle: only add.
- Server rules are tested by `supabase/tests/run.sh` (plain Postgres; CI runs it before every migration). A new table or rule gets a check in `rules.sql`.
- Shared recipes carry the device in their number (`SharedIds`): a device only touches its own online copies.
- Keep docs and BACKLOG.md concise.
