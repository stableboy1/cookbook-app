# Backlog

## Settings + sharing (built, waiting for Seppe’s test)
- ⚙ Settings page: theme Light / Dark / Like my phone (default), keep screen on, language, Manage tags, Export, Share backup (mail, Drive), Import, version
- Share a recipe as plain text (photo on by default) through Android’s share sheet
- Full Dutch translation (`values-nl/strings.xml`); tbsp/tsp show as el/tl in Dutch

## Import + photo framing (built, waiting for Seppe’s test)
- Pan and zoom to frame a photo (4:3) after taking or picking it; Adjust button on the photo
- Import web pages or other apps’ HTML exports (several files at once), and import from a link (https only, text only, 3 MB max, no home-network addresses); share a page from Chrome to the app

## Friends step 1 + timer + Google sign-in (built, waiting for Seppe’s test)
- Accounts (email + password, or Google), profile picture, username search, friend requests, invite
- Kitchen timer: tap a time in a step, or the ⏱ sheet; running timers float at the bottom and ring when done
- Import: choose one of the page’s photos (downloaded only after “Show photos”)

## Friends step 2 + review round (built, waiting for Seppe’s test)
- Share a recipe on the Feed or to friends; direct shares live in a Chats tab, not on the Feed
- Review fixes; release key in GitHub Secrets (`SIGNING_PASSWORD`); CI refuses database downgrades
- Search everywhere (steps, extra info, tags) ignoring accents; units dl, cl, cup, pinch, piece
- Scale ½×–3×, cooking mode, tick off ingredients, reorder rows, backup reminder, servings + time (DB v3)

## Friends step 3 (build 47, waiting for Seppe’s test)
- Likes, comments (post owner can remove any), “I made this” photo replies, messages in Chats
- “Friends can see my recipes” (off by default): tap a friend to browse and save their recipes

## Overnight round (waiting for Seppe’s test)
- Photos stored by file name (groundwork for the iPhone web app); unused photos and old temp files cleaned up
- Calm “You’re offline” banner on Feed, Chats and Friends; clearer messages for common server and Google sign-in errors
- Faster CI: emulator snapshot, test split in 3 parallel parts, only affected parts run

## Collections + meal plan round (build 65+, waiting for Seppe’s test)
- Vegetarian leaf, my rating (stars), difficulty; all usable as filters (DB v4)
- Home: Filter sheet (vegetarian, rating, difficulty, searchable tags, sort) + tag suggestions while typing; Favorites chip; collections row (long-press to rename/delete); “Continue with” last opened recipe
- Collections on the recipe page; Plan a day; Meal plan week view (move/swap, remove)
- Recipe wheel (filters; 1 recipe or a 5/7/x-day menu, then add to the calendar)
- Animations: save tick, “I made this” burst, timer bell, badge bounce, photo grows into the recipe page

## Notifications + shopping round (build 68+)
- In-app notifications (bell on the Feed): likes, comments, replies, friend requests, shares, posts, messages
- Tap a name in comments: add as friend (messages stay friends-only)
- Timer: vibrate on, sound off by default (Settings)
- Forgot password with an emailed code (needs Brevo SMTP + `{{ .Token }}` in the Supabase template)
- Unsaved recipe draft kept; time on cards, time filter, “Quickest first”
- Unit converter + “Metric” toggle (cups → ml only, never grams; oz/lb → g; °F → °C)
- Shopping list tab in Meal plan (from a recipe, picked recipes, or this week; sums equal items; share) (DB v5)
- Feed: post a photo (camera or gallery) with optional text
- Later: scan a cookbook page (ML Kit text recognition + review)
- Timers keep counting and ring with the app closed or the phone locked (countdown notification, “Stop” button)
- Website on Cloudflare Pages (seppes-cookbook.pages.dev): APK download, privacy policy; “Check for updates” in Settings

## Polish round (build 79+)
- Editor: keyboard “Next” between two filled steps (or ingredients) inserts a new one in between
- Recipe text size Smaller / Normal / Larger (Settings); tablet layouts (two columns on the recipe page, centered screens)
- Web import fills servings and time; Feed: one “New post” button; “I made this” without a photo

## Before sharing with friends (Dec 19)
- App renamed to Yummi (app, web app, site, texts); invites and shared recipes carry the download link; Play Protect tip on the site
- Push notifications: Settings switch “Notifications on this device”; Android via Firebase (needs Seppe’s Firebase app values + `FIREBASE_SERVICE_ACCOUNT` secret), iPhone/iPad via Web Push from the Home Screen app; sent by the `push` Edge Function

## Milestone 2 (done)
- Tag filters combine (AND) with “Clear tags”; sort: favorites first (default), newest first, A to Z
- Manage tags (rename, rename onto another tag = merge, delete with warning); remove a tag on the recipe page (with Undo)
- Dark mode switch in ⋮ (light by default); screen stays on while a recipe is open
- Paste a list of ingredients (one per line, amounts like “200 gr” recognised); add steps restyled like the tags step

## Milestone 4
- iOS: Xcode project, camera/photo library picker, export/import picker, share sheet, language switch, CI build on macOS

## Later / ideas
- Keep the Supabase server awake from Cloudflare (a scheduled Worker) once the repo is private again; today a GitHub Actions job pings it
- “Download my data” for the online account; own email sender (Brevo) for password reset mails
- Keep an unsaved draft if Android closes the app while the camera is open
- Accessibility pass (much later): TalkBack labels on icon-only buttons, 48 dp tap targets
