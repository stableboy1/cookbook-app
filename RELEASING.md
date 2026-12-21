# Releasing Yummi: beta first, then production

Friends use production. Every change is tested in **Yummi Beta** first.

| | Yummi Beta | Yummi (production) |
|---|---|---|
| Android app | `io.github.stableboy1.cookbook.beta`, orange icon, installs next to Yummi | `io.github.stableboy1.cookbook` |
| Website + iPhone/iPad app | beta.seppes-cookbook.pages.dev(/app) | seppes-cookbook.pages.dev(/app) |
| Server (Supabase) | beta project (test accounts and data) | `mffybfrcbfotryaeprvm` |
| GitHub release | `beta` | `latest` + `prod-<build>` archive |

## Flow
1. **Push to a `claude/**` branch.** CI builds the commit twice: Yummi Beta goes online right away (app, beta website, beta database migrations), and the production build of the same commit is parked as the `candidate` release.
2. **Test Yummi Beta** on your phone, iPhone and iPad.
3. **Promote**: GitHub → Actions → *Promote to production* → Run workflow (release `candidate`). It applies the database migrations to production, then publishes the exact candidate files: APK (update prompt), website and web app. It keeps a `prod-<build>` copy and moves `main` to that commit.
4. **Roll back**: run Promote with release `prod-<earlier build>`. Website and iPhone app go back at once. Android can't install an older build, so for Android push a fix (it gets a new build number) and promote that.

## Rules
- Database changes are additive only (new tables/columns with defaults); production gets them on Promote, before the new app. Never a downgrade of the Room database version (CI refuses).
- Migrations name the production project id; CI swaps in the beta id when applying to beta.
- `[quick]` in a commit message skips the emulator test (which runs on Yummi Beta and the beta server).
