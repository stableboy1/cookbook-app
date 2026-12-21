# Backlog

Done features are in the app; history is in git. This file lists only what's open.
Roadmap and decisions: see the review doc linked in the project (Dec 21).

## Next
1. Beta and production channels (Yummi Beta app, beta web address, second Supabase project, promote/rollback)
2. Quick wins: done in beta (Report a problem, double-tap like, photo viewer, suggested tags, What's new, video links). Add a `whats_new_N` note for each beta friends should hear about.
3. Social: profile page (recipes, friends), Friends pane instead of Shared recipes, showcase gallery (3 dishes), photos in messages
4. Shopping list: categories, duplicates, combine quantities, manual corrections
5. Recipe card image to share on Instagram/TikTok, iPhone clipboard link import, animation pass, bug/UX sweep

## Later
- Keep the Supabase server awake from Cloudflare (scheduled Worker) once the repo is private
- Older iPhones without WebAssembly GC (before iOS 18.2): plain-JS fallback
- Scan a cookbook page (ML Kit text recognition + review)
- “Download my data” for the online account
- Accessibility pass: TalkBack labels on icon-only buttons, 48 dp tap targets
