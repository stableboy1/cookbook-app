# Backlog

## Settings + sharing (built, waiting for Seppe’s test)
- ⚙ Settings page: theme Light / Dark / Like my phone (default), keep screen on, language, Manage tags, Export, Share backup (mail, Drive), Import, version
- Share a recipe as plain text (photo on by default) through Android’s share sheet
- Full Dutch translation (`values-nl/strings.xml`); tbsp/tsp show as el/tl in Dutch

## Import + photo framing (built, waiting for Seppe’s test)
- Pan and zoom to frame a photo (4:3) after taking or picking it; Adjust button on the photo
- Import web pages or other apps’ HTML exports (several files at once), and import from a link (https only, text only, 3 MB max, no home-network addresses); share a page from Chrome to the app

## Next: friends and feed (design first)
- Accounts (username + password + email, or Google), profile picture, friends by link or username
- Share a recipe to a friend; Feed with everything you and your friends share; likes, comments, “I made this” photos

## Milestone 2 (done)
- Tag filters combine (AND) with “Clear tags”; sort: favorites first (default), newest first, A to Z
- Manage tags (rename, rename onto another tag = merge, delete with warning); remove a tag on the recipe page (with Undo)
- Dark mode switch in ⋮ (light by default); screen stays on while a recipe is open
- Paste a list of ingredients (one per line, amounts like “200 gr” recognised); add steps restyled like the tags step

## Milestone 4
- iOS: Xcode project, camera/photo library picker, export/import picker, share sheet, language switch, CI build on macOS

## Later / ideas
- “Check for updates” in Settings, once it’s decided how others get the app
- Download the photo when importing from a link (Seppe: not automatically; maybe as an option)
- Keep an unsaved draft if Android closes the app while the camera is open
