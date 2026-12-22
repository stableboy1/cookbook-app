# Backlog

Done features are in the app; history is in git. This file lists only what's open.
Roadmap and decisions: see the review doc linked in the project (Dec 21).

## Next
1. Recipe card image to share on Instagram/TikTok, iPhone clipboard link import
2. Add a `whats_new_N` note for each beta friends should hear about
3. Cookbook page scan reads badly on real phones: improve it, then set `PAGE_SCAN_READY` (EditScreen.kt) to true

## Later
- Keep the Supabase server awake from Cloudflare (scheduled Worker) once the repo is private
- Older iPhones without WebAssembly GC (before iOS 18.2): plain-JS fallback
- Amounts under each cooking step (“For this step: 300 gr kipgehakt”). Seppe likes it; first the app must recognize the same ingredient typed differently
- “Download my data” for the online account
- Accessibility pass: TalkBack labels on icon-only buttons, 48 dp tap targets
