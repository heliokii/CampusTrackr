# CLAUDE.md: CampusTrackr

> **Scope.** This file governs CampusTrackr only. The `../CLAUDE.md` in the parent folder belongs to the Helioki portfolio site; none of its rules (black-and-white palette, Inter Tight, Lenis, GSAP, Next.js) apply here.
>
> Anything marked **(proposed)** is a default chosen so the build isn't blocked; the team may change it. Anything in `[BRACKETS]` still needs the team's input. Don't guess at those; use a visible placeholder.

## 1. Project overview

CampusTrackr is a lost and found that gets things back to their owners: report it, search it in plain words, prove it's yours, and arrange the return without giving out your number. It is a native Android app built with Kotlin and Jetpack Compose, piloting at BatStateU Alangilan.

| Field | Value |
|---|---|
| Product | CampusTrackr (wordmark: `Campus` in ink, `Trackr` in found-tag orange) |
| Team | git inet |
| Event | CS Bootcamp 2026, Pre-Bootcamp Project Proposal |
| Category | Student and Campus Solutions |
| Theme | Build the Way Forward ("Every lost thing deserves a way back.") |
| Pilot site | Batangas State University, Alangilan Campus, Batangas City |
| Platform | Native Android (`android/`, Kotlin + Jetpack Compose, `minSdk = 26`, `targetSdk = 36`, `compileSdk = 37`) |
| Repository | https://github.com/heliokii/CampusTrackr (private) |
| Store listing | `[GOOGLE PLAY URL]` (A11) |
| Locale | `en_PH`, timezone `Asia/Manila` |

Earlier builds are archived at git tags: the React web app (M0 to M2) at `web-m2` and the Flutter app (A0 to A11) at `flutter-v1`; restore any file with `git checkout <tag> -- <path>`.

**Sources of truth**

| Question | File |
|---|---|
| What does it look like? | `DESIGN.md` (normative tokens and components) and `CampusTrackr_Proposal.html` (the reference rendering for motifs and type; its white-and-navy flat palette predates the matte restyle) |
| What does it do, and for whom? | `CampusTrackr-Project-Documentation.md`, Part I and Part II |
| How is it built? | `CampusTrackr-Project-Documentation.md`, Part III, and this file |

When they disagree, `DESIGN.md` wins on visuals and the documentation wins on product behavior. Flag the conflict in your task summary.

## 2. Tech stack

- **Framework:** Kotlin + Jetpack Compose (BOM `2026.08.00`, Material 3 primitives styled by `DESIGN.md` with zero ripples and no Material elevation; depth comes from `theme/Depth.kt`) in `android/`
- **Routing:** `androidx.navigation:navigation-compose` (`AppRoute` `@Serializable` routes + persistent `TabsShell` preserving tab & 3D map state)
- **State & DI:** `ViewModel`, `StateFlow`, manual `AppContainer` (`AppContainer.kt`); zero Hilt/Koin/KSP codegen
- **Styling:** `DESIGN.md` tokens in `android/app/src/main/java/io/github/heliokii/campustrackr/theme/Tokens.kt` (`AppColors`, `AppType`, `AppRadius`, `AppMotion`, `CampusTrackrTheme`)
- **Icons:** Lucide only (`com.composables:icons-lucide-android`), one stroke weight per surface
- **Fonts:** Archivo variable TTF (weight and width axes via `FontVariation.Settings`) and IBM Plex Mono Medium TTF in `android/app/src/main/res/font/` (OFL)
- **Backend:** Supabase (PostgreSQL, Auth, Storage, Realtime, Edge Functions, RLS) through `supabase-kt` + `ktor-client-okhttp`
- **Email:** EmailJS, called by a Supabase Edge Function (`supabase/functions/notify-email`) when a notification is written: claim received, approved, rejected. Never from the app, which holds no other student's email and no EmailJS key (A4)
- **On-device AI:** ONNX Runtime (`com.microsoft.onnxruntime:onnxruntime-android`) with `all-MiniLM-L6-v2` (int8, `android/app/src/main/assets/models/`), WordPiece in Kotlin, vectors in SQLite (`SQLiteOpenHelper`), A8
- **Map:** `org.maplibre.gl:android-sdk` (`TextureView` mode) + GeoJSON from OpenStreetMap (no paid map key), A7
- **Offline:** open reports cache and queued reports in SQLite (`offline.db`, `data/Offline.kt`); `ConnectivityManager.NetworkCallback` for network state, A9
- **Tests:** `./gradlew testDebugUnitTest` (JUnit 4 + Robolectric + Compose UI tests at `360dp` in light/dark & `2.0f` font scale) and `./gradlew lintDebug`; seed check runs with `node --test` · **CI:** GitHub Actions builds split demo release APKs
- **Demo mode:** with blank keys in `BuildConfig`, the app runs on sample data (`DemoItems`), shows a `DEMO DATA` stamp, and keeps accounts off. CI runs in demo mode without secrets
- **Keys:** `android/env.properties` (gitignored; copy `android/env.example.properties`) with `SUPABASE_URL` (`https://<project>.supabase.co`) and `SUPABASE_PUBLISHABLE_KEY` (never the secret key)

```bash
cd android
./gradlew testDebugUnitTest                     # unit and Robolectric Compose UI tests
./gradlew lintDebug assembleRelease             # lint check + split release APKs
node --test ../scripts/gen-seed.test.mjs        # must pass before any commit
node ../scripts/gen-seed.mjs                    # after changing the campus GeoJSON or categories.json
```

## 3. Information architecture

| Path | Screen | Guard | One-line intent |
|---|---|---|---|
| `/`, `/browse` | Browse | Public | Find my item fast, even offline |
| `/home` | Home | Public | Explain the app in ten seconds; send to Lost or Found |
| `/item/:id` | Item details | Public, claim needs sign-in | Decide "is this mine?" and claim |
| `/report` | Report wizard | Protected | Four steps: Type, What, Where and when, Review |
| `/manage-dashboard` | Dashboard | Protected | Tabs: Responses received, My claims, My reports |
| `/chat`, `/chat/:id` | Chat list, thread | Protected | Plan the handover privately (the thread id is the claim's) |
| `/auth`, `/forgot-password` | Account access | Public | Sign in, register (with consent), reset by email code |
| `/account` | Account | Protected | Profile, stats, theme setting |
| `/map` **(proposed)** | Campus map | Public | Pick building and floor; view or report there |
| `/desk` **(proposed)** | Desk queue | Desk role | Intake and release surrendered items |

The bottom bar (A3) holds Browse, Map, Report, Activity and Chat; the header holds the wordmark and the account action. Screen-by-screen layouts and states: documentation, Part II, section 4.

## 4. Data and privacy

- Schema lives in `supabase/migrations/` (`0001_core.sql` through `0014_chat_hide.sql`; never edit a migration that has been applied, add a new one). `0002_seed.sql` is generated by `scripts/gen-seed.mjs` from `campus-map/batstateu-alangilan.geojson` and `android/app/src/main/assets/data/categories.json`; regenerate it instead of editing it.
- Tables: `profiles`, `buildings`, `categories`, `items`, `item_photos` (0001); `claims`, `notifications` (A4); `conversations`, `messages` (A5; the return confirmation times, 0010); `return_closes` (0011, no API access); `desk_items` (A10, staff only). Documentation section 15.
- Location is `(building_id, floor)`. `building_id` is the building `id` in the GeoJSON (`cics`, `ceafa`, `bldg-01`, …).
- Item status: `active` → `pending_claim` → `resolved`; back to `active` when a claim is rejected; `archived` after the term limit. Claim status: `pending` → `approved` or `rejected`.
- **No contact data on items or claims.** Emails live only in Supabase Auth. `profiles` holds no email or phone. Never show a reporter's or claimant's name in public views; show "a verified student" instead.
- Proof text and proof photos are visible only to the item's reporter and desk staff. Enforce this with RLS policies, not just the UI.
- The API roles cannot read `items.reporter_id` (column grants in `0003_storage.sql`); select columns by name, never `*`. Policies still compare it; anything else that asks "is this mine?" calls `public.owns_item(id)`. "My reports" (A4) needs an RPC built on it.
- Report photos live in the public `item-photos` bucket at `<item id>/<position>.webp`; only the item's reporter can add or remove them, and nobody can list the bucket.
- Claims: one pending claim per item at a time; only found reports can be claimed, never your own. A claim, its proof and its proof photo (private `proofs` bucket, signed links) are readable only by the claimant, the item's reporter and desk staff. A decision is made once. Notifications hold no text, only kind and item.
- Chat exists only after a claim is approved.
- Swiping a chat hides it from that person's list only (`hide_chat` / `unhide_chat`, 0014; decided 2026-11-26). A newer message brings it back; nothing is deleted.
- A return closes only when both the finder and the owner confirm it (`confirm_return`, undone with `withdraw_return`; decided 2026-11-26). The desk's `release_item` is unchanged.
- Ask for consent at registration (Data Privacy Act of 2012, RA 10173). Collect only what is needed.
- Students delete their own account in the app (A11): files first, then the auth user, so everything else goes by cascade. Keep `store/privacy-policy.md` and `store/data-safety.md` true whenever the app starts collecting something new.
- OpenStreetMap attribution stays visible on every map and wherever building data is shown: `© OpenStreetMap contributors (ODbL)`.
- Never invent items, users, return counts, metrics or testimonials. Seed and demo data must be clearly fake (`Sample item`).

## 5. Design principles

**North Star: "The Way Back."** Matte paper and graphite ink, soft raised and inset surfaces, one found-tag orange, lost-and-found shapes (tag, ticket, dashed path, floor slabs). Read `DESIGN.md` before any UI work.

| Token | Light | Dark **(proposed)** | Use |
|---|---|---|---|
| `page` | `#EEF0F3` | `#1B1C1F` | background and every raised or inset surface |
| `tint` | `#E4E7EC` | `#232528` | solid cards, incoming bubble |
| `tint2` | `#D9DDE3` | `#2C2E32` | thumbnails, deeper fills |
| `ink` | `#1B1C1F` | `#EDEDEB` | headings, primary buttons, edges of cards that need action |
| `text` | `#2E3238` | `#C9CACD` | body copy |
| `muted` | `#575C64` | `#A0A3A9` | secondary text |
| `line` | `#D3D7DD` | `#2F3135` | decorative rules only |
| `edge` **(proposed)** | `#7E848D` | `#6E727A` | 3:1 edge of fields, pickers, checkboxes |
| `focus` **(proposed)** | `#A8350A` | `#FF5B1F` | 2px focus edge |
| `accent` | `#FF5B1F` | `#FF5B1F` | found, picked, now |
| `accentInk` | `#A8350A` | `#FF7A45` | small orange text, thin orange lines on light |
| `inverse` | `#1B1C1F` | `#2C2E32` | dark cards, toasts, "The need" block |
| `inverseText` | `#D4D5D8` | `#C9CACD` | body text on inverse |
| `danger` **(proposed)** | `#B3222A` | `#FF8A80` | form errors only |
| `shadeLight`, `shadeDark` **(proposed)** | white 90%, `#B8BEC7` 60% | `#2A2C30`, `#0B0C0D` 80% | the raised/inset shadow pair only |

**Wiring:** every token is a field of `AppColors` in `android/app/src/main/java/io/github/heliokii/campustrackr/theme/Tokens.kt` (`AppColors.Light`, `AppColors.Dark`); composables read `LocalAppColors.current`. Type styles are `AppType` (Archivo with weight and width axes, IBM Plex Mono stamps); `CampusTrackrTheme(themeSetting)` builds the Material 3 theme. Theme follows the phone until the user picks System / Light / Dark in Account (A6).

**Rules**
- **One Orange Rule:** orange means found, picked or now. Never a button fill, decoration or section background; one orange element per component.
- **Rust for Words:** orange text under 24px on light surfaces uses `accentInk`.
- **Edge:** fields, pickers, checkboxes and the photo dropzone keep a 1.5px `edge` (3:1); buttons, chips and cards need none. `line` is decoration only.
- **Soft Press:** one light source (top left), one shadow pair: `Modifier.raised` at rest, `Modifier.inset` when pressed, picked or holding input (`theme/Depth.kt`; put `raised` before `clip`). No other shadows, no gradients, no glass blur, no colored shadows. Depth never carries a state alone.
- **Dashed means unfinished:** dashed lines mark open paths (open reports, empty dropzones, future phases).
- **Numbers everywhere:** a ticket above the page title when it carries data the title doesn't (`REPORT · 02 / 04`, `FOUND · CICS · 3F`, a count), two-digit indexes, `3F` floor names, tabular figures on anything that counts.
- **Type:** Archivo for everything readable, width axis 104–120% on headings only; IBM Plex Mono 500 uppercase for labels and stamps, never sentences.
- No hex outside `Tokens.kt`; tokens only. Exception: map data colors (building pastels) in the map module.
- Phones first (360dp and up); controls are 48dp tall. Large titles collapse into the bar; behavior follows each platform (see `DESIGN.md`, Layout).

**Signature composables** in `android/app/src/main/java/io/github/heliokii/campustrackr/ui/signature/`: `Ticket`, `FoundTag`, `StatusTag`, `ReturnPath`, `FloorPicker`, `MatchReason`, `Segmented`, `OfflineBanner`. Build each once and reuse it; specs are in `DESIGN.md`, Components.

## 6. Motion

- Durations: 150ms state changes and closes, 250ms opens and tab slides, 350–400ms toasts, 500ms badge pop. House curve `AppMotion.HouseEasing` (`CubicBezierEasing(.22, .8, .24, 1)`).
- Press feedback: `PressScale` (0.96). Animate transform and opacity, never layout.
- Page transitions are the platform's: predictive back on Android.
- Haptics: selection click on picks, light impact on success, medium impact on a form error.
- Map: camera moves over 900ms, instant under reduced motion. Build the map only when its screen opens.
- Load the embedding model after the first frame (idle or first search focus), never on the start-up path.
- When the phone asks for reduced motion (`AppMotion.isReduced`, `AppMotion.duration`: animator duration scale 0): instant transitions, final states shown.

## 7. Copy and voice

Calm, plain, short. Sentence case, verbs on buttons, digits for numbers, no exclamation marks. Use the proposal's own lines where they fit ("Report it. Find it. Prove it. Get it back.", "Every lost thing deserves a way back."). Microcopy table: documentation, Part II, section 8. Prices read "Set after pilot". Filipino copy is an open item; don't machine-translate.

## 8. Performance and accessibility

- **Targets (proposed):** cold start under 2s and smooth 60fps scrolling on a mid-range Android; APK under 40 MB before the search model (A8 measures the model's cost).
- **WCAG 2.2 AA** in both themes: contrast per `DESIGN.md`; a 2px orange focus edge; touch targets 48dp; text that scales to 200% without breaking; status always in words; screen reader labels on every control, with errors and toasts announced.
- Compose UI tests (Robolectric, `w360dp`) render the screens in light and dark and at `fontScale = 2.0f`, and assert 48dp on key targets. They do not run automated contrast or label checks (the Flutter build's guideline tests did; see section 11).
- Images: compressed WebP uploads with explicit sizes; alt text from item name and description.

## 9. File and code conventions

```
.github/workflows/ci.yml   # unit + Compose UI tests, lint, seed check, split release APKs
supabase/migrations/       # SQL, 0001_core.sql through 0014_chat_hide.sql
supabase/tests/            # RLS checks (run against a scratch Postgres)
supabase/functions/        # notify-email: emails a new notification; delete-account: deletes a student's account (Supabase CLI)
scripts/                   # gen-seed.mjs: seed SQL from the GeoJSON and categories
campus-map/                # batstateu-alangilan.geojson: the 17 buildings and their floors
store/                     # release steps, store listing, privacy policy, Data safety answers, pilot data plan
android/
  env.example.properties   # Supabase keys template (copy to env.properties, gitignored)
  app/src/main/
    assets/data/           # categories.json, batstateu-alangilan.geojson (synced by scripts/gen-seed.mjs)
    assets/models/         # all-MiniLM-L6-v2-qint8.onnx, vocab.txt
    res/font/              # archivo.ttf (variable), ibm_plex_mono_medium.ttf
    java/io/github/heliokii/campustrackr/
      MainActivity.kt      # edge-to-edge, Places init, AppContainer
      CampusTrackrApp.kt   # persistent TabsShell, NavHost overlays, theme, snacks
      AppContainer.kt      # manual DI container
      navigation/          # Routes.kt (@Serializable routes + safeNext)
      theme/               # Tokens.kt (AppColors, AppType, radii, motion)
      data/                # Supabase client, auth, format, places, items, search, claims, chat, account, settings, offline, campus map, semantic, desk, demo items
      ui/signature/        # signature composables (Ticket, FoundTag, StatusTag, ReturnPath, FloorPicker, ...)
      ui/form/             # Field, FormError, InlineError, ConsentCheck, PickerField, SearchField, PhotoField
      ui/common/           # AppScaffold, BottomBar, Wordmark, PressScale, PrimaryButton, ChoiceSheet, ...
      ui/screens/          # 15 Jetpack Compose screens
  app/src/test/            # JUnit + Robolectric unit and Compose UI tests
```

- Colors only through `LocalAppColors.current`; text styles from `AppType`.
- Pure logic (matching, mapping, parsing, validation) gets a unit test in `android/app/src/test/`.
- Commit style: conventional commits (`feat(report): add floor picker`).

## 10. Working agreement for Claude

- Read this file and `DESIGN.md` first. Ask before changing routes, the data model or the section structure of the docs.
- Build one screen at a time; run `./gradlew testDebugUnitTest lintDebug` (from `android/`) and the seed check after each.
- Work milestone by milestone (section 12) on a feature branch; one conventional commit per milestone; tick its boxes in section 12 in the same commit.
- Check every new screen on a 360dp phone in light and dark, and at 200% text.
- No new dependencies without asking (fonts included).
- Don't add features the proposal doesn't name; mark any needed extension as **(proposed)** in the docs.
- Missing detail means a clearly marked placeholder, not a guess.
- End each task with: what changed, what's still open.

## 11. Open items

- [ ] Names for the 12 unnamed Alangilan buildings (with the campus)
- [x] Repository URL (https://github.com/heliokii/CampusTrackr)
- [x] Supabase: run `0001_core.sql` through `0009_grants.sql` in the project's SQL editor; keys go in `android/env.properties`
- [ ] Supabase email templates "Confirm signup" and "Reset password" must show the code (`{{ .Token }}`), and the email OTP length must stay 6 (the app's code field takes 6 digits)
- [x] Application ID for the app stores: `io.github.heliokii.campustrackr` (A11)
- [ ] Owner of the Google Play Console account (A11); the upload keystore and `key.properties` (`store/README.md`), kept where two team members can reach them
- [ ] Publish the privacy policy (`store/privacy-policy.md`) at a public URL and a page for deletion requests without the app; fill its `[BRACKETS]` (controller, contact, DPO, Supabase region, retention) with the campus
- [ ] Supabase: run `0008_deletion.sql`, then `supabase functions deploy delete-account`
- [ ] Supabase: run `0012_realtime.sql` (claims and chats; until then only notifications arrive live). Reports are never published to Realtime, which could send `items.reporter_id`: Browse polls every 30 s and other screens reload when opened. Then check the report → claim → approve → return loop on two phones with no pull to refresh
- [ ] Feature graphic for Google Play (1024 × 500) and the store screenshots (`store/listing.md`)
- [ ] Prices for Campus, Multi-campus and Venue plans (after the pilot)
- [ ] Emails: deploy `supabase/functions/notify-email`, set its secrets, add the database webhook and the EmailJS templates (documentation section 17.3); the template for rejected claims still needs its wording
- [ ] Supabase: run `0004_claims.sql` after `0003_storage.sql`, then `0005_chat.sql`, `0006_account.sql` and `0007_desk.sql`; make the desk accounts staff in the SQL editor (`update public.profiles set role = 'desk' where id = '<user id>'`)
- [ ] Whether dark mode ships in the first release (the theme setting lives in Account, A6)
- [ ] Retention period for resolved reports (RA 10173)
- [x] Paths for the map (`/map`, built in A7) and desk queue (`/desk`, built in A10)
- [ ] Names for the map: the 3D map draws no text labels (no glyph server offline); decide whether to bundle glyphs for building abbreviations
- [ ] On a phone (A7, A8, A9): see the 3D map draw and respond to taps; time the model's load and one query on a mid-range Android; check "water bottle" finds the vacuum tumbler in airplane mode (demo build); against Supabase, load Browse, restart in airplane mode (saved reports, banner, an item opens), file a report offline and see it sent with a toast when the network returns. The emulator on the dev PC hung at start-up in A7 and A8
- [ ] Retune the meaning threshold (0.28) on the pilot's real reports; decide whether Possible matches on the item screen should use meaning too
- [ ] App size (measured on the Flutter build in A8; re-measure the Kotlin split APKs): the universal release APK was 181.8 MB (three ABIs); per phone (arm64) about 84 MB, of which search adds about 52 MB (full ONNX Runtime 28.6 MB, model 23 MB) and the map about 11 MB. Over the 40 MB target: decide between a reduced ONNX Runtime build (only this model's operators), downloading the model after install, or accepting the size; ship an app bundle or per-ABI APKs to testers either way
- [ ] A domain for app links: Share sends plain text (item, place, "Search for it on CampusTrackr") until Android App Links can point at `/item/:id`
- [ ] Filipino copy pass
- [ ] Two-sided returns: what happens to a report where only one side ever confirms (a reminder after a few days, archiving it with the term limit, or handing it to the desk)
- [ ] Supabase: run `0010_return_confirmation.sql` before shipping a build that has it (the chat reads its columns, and older builds can no longer mark a handover returned)
- [ ] Supabase: run `0011_return_closes_lost.sql` after `0010` (without it, an owner who ticks a lost report can't confirm the return)
- [ ] Supabase: run `0013_return_notifications.sql` after `0011` (without it, "Confirm it too" stays in the bell after an undo or a completed return), and redeploy `notify-email`
- [ ] Supabase: run `0014_chat_hide.sql` before shipping a build that has it (the app reads its columns, so chats fail to load without it)
- [ ] Email wording for `return_confirmed` and `returned` (placeholders in `notify-email`), their EmailJS templates and the secrets `EMAILJS_TEMPLATE_RETURN_CONFIRMED` and `EMAILJS_TEMPLATE_RETURNED`
- [ ] Offline (A9): offline cards show the category placeholder (photos aren't cached on the phone); a queued report the server keeps refusing stays counted with no way to discard it; a half-filled form isn't kept across a restart
- [ ] Before the pilot: keep the session in encrypted storage (supabase-kt keeps it in SharedPreferences by default, sandboxed but not encrypted), add crash reporting, and honor the phone's Bold Text setting (the variable font's weight is set explicitly)
- [ ] Automated accessibility checks in the Compose tests (contrast, labels, 48dp targets on every screen and sheet in both themes), which the Flutter build had. Token contrast is covered by `TokensContrastTest`; rendered screens are not
- [ ] Matte restyle (2026-11-28): tune `shadeLight` / `shadeDark` on a real phone in both themes (checked only in Robolectric renders), and check that Browse scrolls smoothly with two blurred shadows per card on a mid-range Android

## 12. Build plan

Milestones run in order. Each one ends with `./gradlew testDebugUnitTest lintDebug` and the seed check green, screens checked on a 360dp phone in light and dark, and a commit that ticks its boxes here. Dependencies are asked for when their milestone starts.

**Archived web build (M0 to M2, git tag `web-m2`).** The React web app built the foundation, the Supabase schema with RLS and the seed, sign-in, browse with keyword search and filters, and item details. The schema, seed and RLS checks carry over unchanged; A2 ports browse and item details into the app.

**Archived Flutter build (A0 to A11, git tag `flutter-v1`).** The milestones below were first built in Flutter for Android and iPhone, then ported to Kotlin + Jetpack Compose for Android only (PR #2, `refactor/dart-to-kotlin`). The boxes describe the Kotlin app.

### A0 · Foundation ✓
- [x] Kotlin + Jetpack Compose in `android/` (`minSdk = 26`, `targetSdk = 36`, `compileSdk = 37`)
- [x] `DESIGN.md` tokens as `AppColors` (light + dark) and `AppType`; Archivo and IBM Plex Mono bundled; theme follows the phone
- [x] App shell (header with wordmark), 404 screen, placeholder Browse screen for `/` and `/browse`
- [x] Signature composables: `Ticket`, `FoundTag`, `StatusTag`, `ReturnPath`, `FloorPicker`, `MatchReason`
- [x] Compose UI tests (Robolectric) at 360dp in light and dark; CI job builds demo APKs (artifact)
- Deps: `navigation-compose`, `kotlinx-serialization-json`
- **Done when:** tests and lint pass, and the screens match the web rendering in both themes.

### A1 · Accounts and native feel ✓ (live sign-in waits for the Supabase setup, section 11)
- [x] Native feel: large titles that collapse into the bar, hairline only while content is under it, predictive back, edge-to-edge, haptics on picks, errors and success, keyboard dismisses on drag, launch screen in the brand page color (no white flash in dark mode)
- [x] `data/SupabaseClient.kt`: keys from `android/env.properties` into `BuildConfig` (gitignored; copy `env.example.properties`), demo mode without them
- [x] `data/Auth.kt`: session, sign in, create account with consent, confirm email and reset password by 6-digit code **(proposed: replaces the web's emailed links, so no website is needed)**, plain-words messages and checks
- [x] `/auth` (segmented Sign in / Create account), `/forgot-password` (email, then code and new password on one screen), header Sign in / Sign out; `/auth` redirects signed-in people to `?next=` (same-app paths only)
- [x] Forms work with password managers and one-time-code autofill; errors are spoken when they appear; release builds get the `INTERNET` permission
- Deps: `supabase-kt` (auth, postgrest, storage, realtime, functions), `ktor-client-okhttp`, `icons-lucide-android`
- **Done when:** tests and lint pass (360dp in light and dark, 200% text); the debug APK runs on the emulator.

### A2 · Browse and item details ✓ (the ONNX spike moved to A8)
- [x] Data layer ported from `web-m2`: items, buildings (from the GeoJSON, copied into `android/app/src/main/assets/data/` by the seed script), categories (`assets/data/categories.json`), demo data, keyword search with match reasons (diacritics folded)
- [x] `/` and `/browse`: ticket with item count, search, filters (Lost / Found, category, building, floor), item cards with status tag and match reason, loading / empty / error states, OpenStreetMap credit
- [x] `/item/:id`: ticket, title, photo or placeholder, found tag, Return Path, description, **Sign in to claim** for guests (`/auth?next=`), not-found state
- [x] Extras **(proposed)**: pull to refresh on Browse, full-screen photo with pinch zoom, **Share** (text only, see section 11), **Possible matches** on the item screen (open reports of the other kind that share words, same category first, at most 3)
- Spike: moved to A8, to be measured on a real mid-range phone rather than an emulator
- Deps: `coil-compose` (photos); Share uses the Android share sheet (`Intent.ACTION_SEND`)
- **Done when:** a search for "tumbler" finds the sample tumbler; filters keep their state; item screens show the found tag and Return Path; no reporter identity appears anywhere.

### A3 · Report wizard ✓ (the live end-to-end check waits for `0003_storage.sql` on the project, section 11)
- [x] Bottom bar (Browse, Report, then Map, Claims, Chat as they land), 48dp targets with labels
- [x] `/report` in four steps (Type, What, Where and when, Review) with ticket `REPORT · 0N / 04`; values kept when going back
- [x] Camera or gallery photo, compressed to WebP on the phone, uploaded to the `item-photos` bucket (migration `0003_storage.sql`), dashed dropzone
- [x] Building list + `FloorPicker`; time defaults to now (Asia/Manila)
- [x] After submit: the item screen plus **Possible matches** from keyword search
- [x] Extras **(proposed)**: up to 3 photos per report (EXIF, including location, is dropped when compressing); **Report it lost** / **Report it found** from an empty search or a lost report, carrying the words into the form (a link opens step 2 with the words; a touched draft asks Replace or Keep first)
- [x] Reporter privacy: `0003_storage.sql` also stops the API roles reading `items.reporter_id` (see section 4)
- Deps: none (camera and photo picker through `ActivityResultContracts`, WebP through `Bitmap.compress`)
- **Done when:** a signed-in user files lost and found reports end to end against Supabase.

### A4 · Claims, dashboard, notifications ✓ (live two-account check and emails wait for the setup in section 11)
- [x] Migration `0004_claims.sql`: `claims`, `notifications`, private `proofs` bucket, triggers that write notifications, RLS (proof visible only to claimant, reporter, desk)
- [x] Claim sheet with a privacy note; Return Path moves to Claimed
- [x] `/manage-dashboard` tabs: Responses received, My claims, My reports; Approve / Reject with optional reason
- [x] Bell with unread badge (Realtime); emails on submit, approve, reject from the `notify-email` Edge Function, not the app (decided in A4: the app must never hold another student's email or the EmailJS keys)
- [x] One claim at a time per item (decided in A4); Claims is the third tab; the bell opens a sheet, no new route (decided in A4)
- Deps: none (the planned `emailjs` package isn't needed)
- **Done when:** claim → approve and claim → reject both work for two test accounts, with emails and notifications.

### A5 · Chat ✓ (the live two-account check waits for `0005_chat.sql` on the project, section 11)
- [x] Migration `0005_chat.sql`: `conversations` (created when a claim is approved, keyed by the claim), `messages`, RLS for the two participants; the owner still reads the item once it is returned
- [x] `/chat` list and thread (`/chat/:id`, the claim id; decided in A5), realtime messages announced to screen readers, handover chips, **Mark as returned** → item `resolved`
- [x] **Open chat** on approved claims (Claims tab and item screen); Chat is the fourth tab (Map joins in A7)
- Deps: none
- **Done when:** two accounts chat in real time and the item reaches Returned.

### A6 · Home and account ✓ (avatar upload waits for `0006_account.sql` on the project, section 11)
- [x] `/home` as the first-launch welcome screen, also reachable from Account **(proposed)**: wordmark, pitch, Lost / Found actions, three steps
- [x] `/account`: profile, avatar upload (private `avatars` bucket, migration `0006_account.sql`), stats, theme setting (System / Light / Dark) saved on the phone
- [x] The header's account icon opens Account, where Sign out now lives (decided in A6)
- Deps: `datastore-preferences`
- **Done when:** Home matches the proposal cover in both themes; the theme choice survives a restart.

### A7 · Campus map ✓
- [x] `/map`: MapLibre with the GeoJSON floors, building list panel, `FloorPicker`, **View items here** / **Report here**, hotspot tint by active items, OpenStreetMap attribution
- [x] Map picker inside the report wizard (the map screen as a picker, no route of its own)
- [x] Map is the second tab; no text labels on the map, so it needs no glyph server and works offline (decided in A7); the map runs in `TextureView` mode
- Deps: `org.maplibre.gl:android-sdk`
- **Done when:** screen reader users can do everything through the building list.

### A8 · Offline semantic search (built; the phone check and the spike's timings wait for a real Android, section 11)
- [ ] Spike first (moved from A2): `all-MiniLM-L6-v2` through ONNX Runtime on a real mid-range Android (load time, embed time, APK size). APK size measured on the Flutter build (see section 11); load and embed times not yet, since no phone or working emulator was at hand
- [x] `all-MiniLM-L6-v2` bundled (int8 ARM64 ONNX, 23 MB), WordPiece tokenizer in Kotlin (tested against Hugging Face's ids), vectors in SQLite, BM25 + vectors fused with RRF (plus a named building, decided in A8)
- [x] Match reasons `SAME MEANING`, `EXACT WORD`, `SAME BUILDING`
- [x] Model loads as an idle task after Browse's first frame; search falls back to keywords until it is ready or if it can't load
- Deps: `onnxruntime-android` (vectors in the platform's `SQLiteOpenHelper`)
- **Done when:** "water bottle" finds "vacuum tumbler" with the network off.

### A9 · Offline ✓ (the airplane-mode check on a phone waits for a real Android, section 11)
- [x] Catalog cached in SQLite (`offline.db`: the last list of open reports, kept after every load and used when a load gets no answer, 10 s timeout); an item tapped offline opens from it
- [x] Offline banner (`OfflineBanner`, ink strip under the bar) on Browse ("Searching items saved on this phone, last updated 9:42 AM.") and Report
- [x] Reports filed with no answer from the server wait on the phone (with photos) and go out when the connection returns, at start-up, or when their account signs in, with a toast; Report shows how many wait **(proposed)**
- [x] The phone picks each report's id, so a report sent twice (an answer lost in a dead zone) is filed once **(proposed; no migration)**; queued reports stay after sign-out and go only as their own account (decided in A9)
- Deps: none (`ConnectivityManager.NetworkCallback`, `SQLiteOpenHelper`)
- **Done when:** Browse and search work in airplane mode.

### A10 · Security desk ✓ (the live desk-account check waits for `0007_desk.sql` on the project, section 11)
- [x] Migration `0007_desk.sql`: `desk_items` (shelf or box, logged by and when, released by, when and to which claim), readable and writable only by staff; `release_item()` releases on an approved claim, once, and closes the report (decided in A10: a table of its own, so shelves never reach students)
- [x] `/desk` (route decided in A10): **Log a surrendered item** (one-page intake: name, category, description, photos, where it was found, shelf), queue tabs On shelf / To release / Released, claims checked with the proof on the card, **Release to owner** with a confirm sheet and the record of who released it
- [x] Students who open `/desk` are told it is for the desk (and RLS gives them nothing); staff reach it from Account
- Deps: none
- **Done when:** a desk account logs, checks and releases an item; students cannot open `/desk`.

### A11 · Release (the app's side is done; the store accounts and campus decisions are the team's, section 11)
- [x] Application ID `io.github.heliokii.campustrackr` (decided in A11); app icon (a found tag on ink: legacy, adaptive and themed icons in `res/mipmap-*`, drawn in the Flutter build); release signing from `android/key.properties` (gitignored)
- [x] Store listing, privacy policy and Data safety / App Privacy answers in `store/` (RA 10173), with `[BRACKETS]` for the campus's answers
- [x] **Delete account** in Account **(proposed: Google Play and RA 10173 require it)**: the `delete-account` Edge Function removes the student's files and auth user, migration `0008_deletion.sql` reopens items their claims held; desk accounts are closed by the campus admin
- [ ] Google Play: closed test (12 testers for 14 days for new personal accounts; check the current rule), then production (steps in `store/README.md`)
- [ ] Accessibility guideline checks on every screen and sheet in both themes (the Flutter widget tests had them; the Compose tests don't yet, section 11)
- [x] Docs synced (sections 15 to 18); CI uploads one APK per processor type
- [ ] Pilot data plan agreed with the campus (`store/pilot-data-plan.md`)
- **Done when:** the app is in the stores for the pilot and the open items in section 11 are resolved or owned.
