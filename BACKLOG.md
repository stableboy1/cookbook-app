# Backlog

Done features are in the app; history is in git. This file lists only what's open.
Roadmap and decisions: see the review doc linked in the project (Dec 21).

## Next: a robust core (review of Dec 22, linked in the project), before new features
1. Cookbook page scan: straighten and clean the photo, layout without headings, a check screen; test on Seppe's real pages, then set `PAGE_SCAN_READY` (EditScreen.kt) to true
2. Bad internet: stay signed in offline, iPhone app starts from the device on weak wifi (sw.js)
3. Feed/Chats: download photos once, older messages per chat; complete manual backup (week plan, shopping list, settings); weekly encrypted server backup
4. Block a person, signed-in tests (Feed, Chats, sharing), timers that survive a restart, a private place for the signing key

Add a `whats_new_N` note for each beta friends should hear about.

## Later
- Recipe card image to share on Instagram/TikTok, iPhone clipboard link import
- Keep the Supabase server awake from Cloudflare (scheduled Worker) once the repo is private
- Older iPhones without WebAssembly GC (before iOS 18.2): plain-JS fallback
- Amounts under each cooking step (“For this step: 300 gr kipgehakt”). Seppe likes it; first the app must recognize the same ingredient typed differently
- “Download my data” for the online account
- Accessibility pass: TalkBack labels on icon-only buttons, 48 dp tap targets
