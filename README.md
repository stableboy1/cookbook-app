# Yummi

A personal recipe app shared with friends: recipes, meal plan, shopping list, Feed, chats.
Kotlin Multiplatform + Compose Multiplatform + Material 3, Room database, Supabase for the social part.

## Install

- **Android:** download from https://seppes-cookbook.pages.dev and open the file (allow installs from the browser once; Play Protect: *More details → Install anyway*). Updates install over the old version and keep your recipes.
- **iPhone/iPad:** open https://seppes-cookbook.pages.dev/app in Safari and add it to the Home Screen.

## Project layout

- `composeApp/src/commonMain` — shared UI, view models, Room database
- `composeApp/src/androidMain` — Android: camera/gallery, photos, timers, push
- `composeApp/src/wasmJsMain` — iPhone/iPad web app (Kotlin/Wasm) and its browser helpers
- `composeApp/schemas` — exported Room schemas (needed for migrations)
- `supabase/` — server database rules (migrations) and the push Edge Function
- `functions/` — Cloudflare Pages Function for safe link import on the web
- `site/` — the website (download page, privacy policy)
- `scripts/` — CI checks: emulator smoke test, web smoke test, Safari workaround
- `demo/` — demo files used by tests

See [BACKLOG.md](BACKLOG.md) for what's next.

## License

© Seppe. All rights reserved; not licensed for reuse. Fonts: see `licenses/` (SIL Open Font License).
