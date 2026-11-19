# CLAUDE.md: CampusTrackr

> **Scope.** This file governs CampusTrackr only. The `../CLAUDE.md` in the parent folder belongs to the Helioki portfolio site; none of its rules (black-and-white palette, Inter Tight, Lenis, GSAP, Next.js) apply here.
>
> Anything marked **(proposed)** is a default chosen so the build isn't blocked; the team may change it. Anything in `[BRACKETS]` still needs the team's input. Don't guess at those; use a visible placeholder.
>
> This file sits beside the proposal. Copy it, with `DESIGN.md`, to the root of the `CampusTrackr/` app repository.

## 1. Project overview

CampusTrackr is a lost and found that gets things back to their owners: report it, search it in plain words, prove it's yours, and arrange the return without giving out your number. It is a React web app, installable as a PWA, piloting at BatStateU Alangilan.

| Field | Value |
|---|---|
| Product | CampusTrackr (wordmark: `Campus` in ink, `Trackr` in found-tag orange) |
| Team | git inet |
| Event | CS Bootcamp 2026, Pre-Bootcamp Project Proposal |
| Category | Student and Campus Solutions |
| Theme | Build the Way Forward ("Every lost thing deserves a way back.") |
| Pilot site | Batangas State University, Alangilan Campus, Batangas City |
| Platform | Web app + PWA (Android, iPhone, desktop) |
| Repository | https://github.com/heliokii/CampusTrackr (private) |
| Deployed URL | `[VERCEL URL]` |
| Locale | `en_PH`, timezone `Asia/Manila` |

**Sources of truth**

| Question | File |
|---|---|
| What does it look like? | `DESIGN.md` (normative tokens and components) and `CampusTrackr_Proposal.html` (the reference rendering) |
| What does it do, and for whom? | `CampusTrackr-Project-Documentation.md`, Part I and Part II |
| How is it built? | `CampusTrackr-Project-Documentation.md`, Part III, and this file |

When they disagree, `DESIGN.md` wins on visuals and the documentation wins on product behavior. Flag the conflict in your task summary.

## 2. Tech stack

- **Framework:** React 19 + Vite 7, JavaScript (JSX), React Router 7 (stay on 7; 8 exists). `@vitejs/plugin-react` stays on 5 because 6 needs Vite 8
- **Workspace:** npm workspace; the app lives in `frontend/`, scripts run from the root. Vite reads the root `.env` (`envDir: '..'`) and builds to the root `dist/`
- **Node:** 22 LTS in CI (Vite 7 needs 20.19+ or 22.12+)
- **Styling:** Tailwind CSS 4 + Headless UI; tokens from `DESIGN.md` in `frontend/src/index.css`. No `tailwind.config.js` or PostCSS config: Tailwind 4 is configured in CSS
- **Icons:** Lucide React only (outline by default, one stroke weight per surface)
- **Toasts:** React Hot Toast, styled as the `DESIGN.md` toast
- **Backend:** Supabase (PostgreSQL, Auth, Storage, Realtime, RLS)
- **Email:** EmailJS (submitted, approved, rejected **(proposed)**)
- **On-device AI:** Transformers.js with `all-MiniLM-L6-v2`; vectors in IndexedDB (Dexie.js)
- **Map:** MapLibre GL JS + GeoJSON from OpenStreetMap (no paid map key)
- **Fonts:** Archivo via `@fontsource-variable/archivo/wdth.css` (family name `Archivo Variable`, weight and width axes) and IBM Plex Mono 500 via `@fontsource/ibm-plex-mono`, self-hosted
- **Tests:** Playwright + `@axe-core/playwright`; unit checks with `node --test` · **CI/CD:** GitHub Actions + Vercel · **Package manager:** npm
- **Demo mode:** with no `VITE_SUPABASE_URL` in `.env`, the app runs on clearly fake sample data and shows a `DEMO DATA` stamp. CI runs in demo mode, so it needs no secrets
- **Mobile app (the new direction, section 12):** Flutter 3.50 stable (Dart 3.14) in `mobile/`, Android first, iPhone at release. Material comes from `package:material_ui/material_ui.dart` (`package:flutter/material.dart` is deprecated since 3.47). Routing with `go_router`, state with built-in `ChangeNotifier`. Fonts: the Archivo variable TTF and IBM Plex Mono Medium TTF in `mobile/assets/fonts/` (OFL). Same Supabase backend, same demo mode

```bash
npm install
npm run dev            # http://localhost:5173
npm run build          # must pass before any commit
npm run test:unit      # must pass before any commit
npm test               # Playwright against the production preview; must pass before any commit

cd mobile
flutter run            # on an Android phone or emulator (needs Android Studio and the SDK licences)
flutter analyze        # must pass before any commit
flutter test           # unit and widget tests at 360dp, light and dark; must pass before any commit
```

## 3. Information architecture

| Route | Screen | Guard | One-line intent |
|---|---|---|---|
| `/`, `/browse` | Browse | Public | Find my item fast, even offline |
| `/home` | Home | Public | Explain the app in ten seconds; send to Lost or Found |
| `/item/:id` | Item details | Public, claim needs sign-in | Decide "is this mine?" and claim |
| `/report` | Report wizard | Protected | Four steps: Type, What, Where and when, Review |
| `/manage-dashboard` | Dashboard | Protected | Tabs: Responses received, My claims, My reports |
| `/chat` | Chat | Protected | Plan the handover privately |
| `/auth`, `/forgot-password`, `/reset-password` | Account access | Public | Sign in, register (with consent), recover |
| `/account` | Account | Protected | Profile, stats, theme setting |
| `/map` **(proposed)** | Campus map | Public | Pick building and floor; view or report there |
| `/desk` **(proposed)** | Desk queue | Desk role | Intake and release surrendered items |

Screen-by-screen layouts and states: documentation, Part II, section 4.

## 4. Data and privacy

- Schema lives in `supabase/migrations/` (one file per milestone; never edit a migration that has been applied, add a new one). `0002_seed.sql` is generated by `scripts/gen-seed.mjs` from `campus-map/batstateu-alangilan.geojson` and `frontend/utils/categories.js`; regenerate it instead of editing it.
- Tables: `profiles`, `buildings`, `categories`, `items`, `item_photos` (M1); `claims`, `notifications` (M4); `conversations`, `messages` (M5). Documentation section 15.
- Location is `(building_id, floor)`. `building_id` is the building `id` in the GeoJSON (`cics`, `ceafa`, `bldg-01`, …).
- Item status: `active` → `pending_claim` → `resolved`; back to `active` when a claim is rejected; `archived` after the term limit. Claim status: `pending` → `approved` or `rejected`.
- **No contact data on items or claims.** Emails live only in Supabase Auth. `profiles` holds no email or phone. Never show a reporter's or claimant's name in public views; show "a verified student" instead.
- Proof text and proof photos are visible only to the item's reporter and desk staff. Enforce this with RLS policies, not just the UI.
- Chat exists only after a claim is approved.
- Ask for consent at registration (Data Privacy Act of 2012, RA 10173). Collect only what is needed.
- OpenStreetMap attribution stays visible on every map: `© OpenStreetMap contributors (ODbL)`.
- Never invent items, users, return counts, metrics or testimonials. Seed data must be clearly fake (`Sample item`).

## 5. Design principles

**North Star: "The Way Back."** Paper and navy ink, one found-tag orange, lost-and-found shapes (tag, ticket, dashed path, floor slabs). Read `DESIGN.md` before any UI work.

| Token | Light | Dark **(proposed)** | Use |
|---|---|---|---|
| `--color-page` | `#FFFFFF` | `#0F1B2D` | background |
| `--color-tint` | `#F1F4F8` | `#1A2940` | solid cards, hover, incoming bubble |
| `--color-tint-2` | `#E3E9F1` | `#22324A` | thumbnails, deeper fills |
| `--color-ink` | `#0F1B2D` | `#FFFFFF` | headings, control edges, primary buttons |
| `--color-text` | `#2A3647` | `#C9D3E0` | body copy |
| `--color-muted` | `#5B6879` | `#AAB6C6` | secondary text |
| `--color-line` | `#D3DAE4` | `#33445E` | decorative rules only |
| `--color-accent` | `#FF5B1F` | `#FF5B1F` | found, picked, now; focus ring |
| `--color-accent-ink` | `#B93A0B` | `#FF7A45` | small orange text |
| `--color-inverse` | `#0F1B2D` | `#22324A` | dark cards, toasts, "The need" block |
| `--color-inverse-text` | `#D5DDE8` | `#C9D3E0` | body text on inverse |
| `--color-danger` **(proposed)** | `#C0262D` | `#FF8A80` | form errors only |

**Tailwind 4 wiring** in `frontend/src/index.css`:

```css
@import "tailwindcss";
@custom-variant dark (&:where([data-theme="dark"], [data-theme="dark"] *));

@theme {
  --color-page: #FFFFFF;
  --color-ink: #0F1B2D;
  /* ...every light token from the table above... */
  --font-sans: "Archivo", "Segoe UI", system-ui, -apple-system, Roboto, Arial, sans-serif;
  --font-mono: "IBM Plex Mono", ui-monospace, "Cascadia Mono", "SF Mono", Menlo, monospace;
  --ease-house: cubic-bezier(.22, .8, .24, 1);
  --radius-card: 14px;
}

[data-theme="dark"] {
  --color-page: #0F1B2D;
  --color-ink: #FFFFFF;
  /* ...every dark token from the table above... */
}
```

Use utilities such as `bg-page`, `text-ink`, `border-ink`, `text-accent-ink`. Theme: follow `prefers-color-scheme` until the user picks System / Light / Dark in Account; store the choice in `localStorage` and set `data-theme` on `<html>` before first paint.

**Rules**
- **One Orange Rule:** orange means found, picked or now. Never a button fill, decoration or section background; one orange element per component.
- **Rust for Words:** orange text under 24px on light surfaces uses `accent-ink`.
- **Ink Edge:** every control has a 1.5px ink border; `line` is decoration only.
- **Flat Paper:** no shadows, no gradients, no glass blur. Depth = tint layers and ink rules.
- **Dashed means unfinished:** dashed lines mark open paths (open reports, empty dropzones, future phases).
- **Numbers everywhere:** a ticket above the page title when it carries data the title doesn't (`REPORT · 02 / 04`, `FOUND · CICS · 3F`, a count), two-digit indexes, `3F` floor names, `tabular-nums` on anything that counts.
- **Type:** Archivo for everything readable, width axis 104–120% on headings only; IBM Plex Mono 500 uppercase for labels and stamps, never sentences. Inputs at 16px.
- No hard-coded hex in components; tokens only. Exception: map data colors (building pastels) in the map module.
- Mobile first; holds from 320px to 1920px. Bottom bar under 680px **(proposed)**.

**Signature components** (in `frontend/src/components/ui/`, **proposed**): `Ticket`, `FoundTag`, `StatusTag`, `ReturnPath`, `FloorPicker`, `MatchReason`, `OfflineBanner`, `DotField`. Build each once and reuse it; specs are in `DESIGN.md`, Components.

## 6. Motion

- Durations from the transitions.dev scale: 150ms state changes and closes, 250ms opens and tab slides, 350–400ms toasts, 500ms badge pop. House curve `--ease-house`.
- Press feedback: `scale(0.96)` on `:active`. Never `transition: all`; animate `transform` and `opacity`.
- Section reveals (rise 16px, 800ms) on Home only. No scroll reveals on work screens.
- Dot field: Home hero only, fine pointer only, sleeps when still. Port the proposal's script; no animation library.
- Map: `flyTo` 900ms, 0ms under reduced motion. Build the map only when it nears the viewport.
- Load the embedding model after first paint (idle or first search focus), never on the critical path; cache it with the service worker.
- `prefers-reduced-motion: reduce`: no reveals, no dot field, no caret blink, instant map moves, final states shown.

## 7. Copy and voice

Calm, plain, short. Sentence case, verbs on buttons, digits for numbers, no exclamation marks. Use the proposal's own lines where they fit ("Report it. Find it. Prove it. Get it back.", "Every lost thing deserves a way back."). Microcopy table: documentation, Part II, section 8. Prices read "Set after pilot". Filipino copy is an open item; don't machine-translate.

## 8. Performance, accessibility, SEO

- **Targets (proposed):** Lighthouse 90+ on mobile for Browse and Item; LCP < 2.5s and CLS < 0.1 on a mid-range Android over 4G.
- **WCAG 2.2 AA** in both themes: contrast per `DESIGN.md`; visible 2px orange focus with 3px offset; targets 24px minimum and 44px on touch; modals trap focus and return it; the map's building list is its keyboard path; status always in words; `aria-live` for toasts and chat (`role="log"`).
- Images: compressed WebP uploads with explicit sizes; alt text from item name and description.
- Metadata on public pages (title, description, `og:*`, `theme-color` `#FFFFFF` light / `#0F1B2D` dark). Item pages never put personal data in metadata.

## 9. File and code conventions

```
package.json             # npm workspace root; all scripts run from here
.github/workflows/ci.yml # build, unit checks, Playwright (demo mode)
supabase/migrations/     # SQL, one file per milestone
scripts/                 # generators (seed SQL from GeoJSON)
tests/                   # Playwright specs
frontend/
  index.html             # meta, theme set before first paint
  vite.config.js         # aliases, envDir '..', outDir '../dist'
  utils/                 # data layer: supabase, items, buildings, categories, keyword matching
  src/
    index.css            # tokens (light + dark), fonts, base and component styles
    pages/               # one file per route
    components/ui/       # signature components: Ticket, FoundTag, StatusTag, ReturnPath, FloorPicker, MatchReason
    components/<area>/   # common, browse, item-details, auth, ...
mobile/                  # Flutter app (Android + iPhone)
  pubspec.yaml           # dependencies, bundled fonts
  assets/fonts/          # Archivo (variable), IBM Plex Mono Medium, OFL licences
  lib/
    app.dart             # router (paths mirror the web routes) and MaterialApp
    theme/tokens.dart    # AppColors (light + dark), AppType, radii, motion, buildTheme
    data/                # data layer, ported from frontend/utils as screens need it
    screens/             # one file per screen
    widgets/ui/          # signature widgets: Ticket, FoundTag, StatusTag, ReturnPath, FloorPicker, MatchReason
    widgets/common/      # AppScaffold, Wordmark, PressScale
  test/                  # unit and widget tests (flutter test)
```

- Function components with hooks; one component per file; named exports.
- In `mobile/`: one widget per file; colors only through `AppColors.of(context)`; pure logic gets a test in `mobile/test/`.
- Aliases: `@components`, `@pages`, `@utils`.
- Pure logic (matching, mapping, parsing) gets a `*.test.mjs` next to it, run by `npm run test:unit`.
- Commit style: conventional commits (`feat(report): add floor picker`).

## 10. Working agreement for Claude

- Read this file and `DESIGN.md` first. Ask before changing routes, the data model or the section structure of the docs.
- Build one screen at a time; run `npm run build`, `npm run test:unit` and `npm test` after each.
- Work milestone by milestone (section 12) on a feature branch; one conventional commit per milestone; tick its boxes in section 12 in the same commit.
- Check every new screen at 360px and 1440px, in light and dark.
- No new dependencies without asking (fonts included).
- Don't add features the proposal doesn't name; mark any needed extension as **(proposed)** in the docs.
- Missing detail means a clearly marked placeholder, not a guess.
- End each task with: what changed, what's still open.

## 11. Open items

- [ ] Names for the 12 unnamed Alangilan buildings (with the campus)
- [x] Repository URL (https://github.com/heliokii/CampusTrackr)
- [ ] Deployed URL (M11)
- [ ] Supabase project URL and anon key in `.env` (switches the app out of demo mode)
- [ ] Prices for Campus, Multi-campus and Venue plans (after the pilot)
- [ ] EmailJS template for rejected claims (`VITE_EMAILJS_TEMPLATE_CLAIM_REJECTED`)
- [ ] Where the theme setting lives (Account is the default) and whether dark mode ships in P0
- [ ] Retention period for resolved reports (RA 10173)
- [ ] Routes for the map (`/map`) and desk queue (`/desk`)
- [ ] Filipino copy pass
- [ ] Application ID for the app stores (`com.example.campustrackr` is a placeholder; Google Play rejects it)
- [ ] Owners of the Google Play Console and Apple Developer accounts (A11)
- [ ] Supabase email templates "Confirm signup" and "Reset password" must show the code (`{{ .Token }}`), and the email OTP length must stay 6 (the app's code field takes 6 digits)
- [ ] Before the pilot: keep the session in encrypted storage (supabase_flutter uses SharedPreferences by default, sandboxed but not encrypted), add crash reporting, and honor the phone's Bold Text setting (the variable font's weight is set explicitly)

## 12. Build plan

Milestones run in order. Each one ends with a green `npm run build`, `npm run test:unit` and `npm test`, screens checked at 360px and 1440px in light and dark, and a commit that ticks its boxes here. Dependencies listed for M0 to M2 are approved; later ones are asked for when their milestone starts.

### M0 · Foundation ✓
- [x] npm workspace (`package.json` at root, app in `frontend/`), `vite.config.js` with aliases, `envDir '..'`, `outDir '../dist'`
- [x] `index.html`: `lang="en"`, title, description, `theme-color` for light and dark, theme set from `localStorage` or `prefers-color-scheme` before first paint
- [x] `src/index.css`: every `DESIGN.md` token as a Tailwind 4 `@theme` variable, dark overrides on `[data-theme="dark"]`, fonts, focus ring, base type, button / chip / card / input component classes
- [x] App shell: skip link, header (small wordmark, nav, sign-in link), `main` landmark, 404 page. The bottom bar moved to M3: it needs at least three routes to be useful
- [x] Signature components in `components/ui/`: `Ticket`, `FoundTag`, `StatusTag`, `ReturnPath`, `FloorPicker`, `MatchReason`
- [x] CI (`.github/workflows/ci.yml`, Node 22), `vercel.json` SPA rewrite, `.env.example`
- Deps: `react`, `react-dom`, `react-router@7`, `lucide-react`, `@fontsource-variable/archivo`, `@fontsource/ibm-plex-mono`; dev `vite@7`, `@vitejs/plugin-react@5`, `tailwindcss@4`, `@tailwindcss/vite@4`, `@playwright/test`, `@axe-core/playwright`
- **Done when:** the shell renders with no axe serious or critical issues at 360px and 1440px, light and dark.

### M1 · Data and auth ✓ (live sign-in waits for the Supabase keys)
- [x] `supabase/migrations/0001_core.sql`: enums, `profiles` (no email), `buildings`, `categories`, `items`, `item_photos`, index on `(status, created_at desc, category_id)`, RLS, profile-on-sign-up trigger with consent time
- [x] `scripts/gen-seed.mjs` → `0002_seed.sql` (17 buildings from the GeoJSON, categories)
- [x] `utils/supabase.js` (client or demo mode), `utils/items.js`, `utils/buildings.js`, `utils/categories.js`, `utils/demo-data.js`
- [x] `/auth` (Sign in / Create account tabs, consent checkbox), `/forgot-password`, `/reset-password`, `ProtectedRoute`, session in context
- Deps: `@supabase/supabase-js`, `@headlessui/react`, `react-hot-toast`
- **Done when:** the migrations apply on a stubbed Postgres; as `anon` only visible items can be read and inserts fail; auth screens pass axe; in demo mode they explain that sign-in needs the backend.
- SQL checks: run `supabase/tests/prelude.sql`, the migrations, then `supabase/tests/rls.sql` against a scratch Postgres (psql in Docker, or PGlite). Passed on PGlite (Postgres 17) for M1.

### M2 · Browse and item details ✓
- [x] `/` and `/browse`: ticket with item count, search field, filter chips (Lost / Found, category, building, floor) kept in the URL, item cards with status tag and match reason, pagination, loading / empty / error states
- [x] `utils/findKeywordMatches.js` with unit checks (stopwords, token overlap, matched words)
- [x] `/item/:id`: ticket, page title, photo or placeholder, found tag (Category, Where, When, Status), Return Path, description, **Sign in to claim** for guests, 404 for unknown ids
- **Done when:** a search for "tumbler" finds the sample tumbler; filters survive reload; item pages show the found tag and Return Path; no reporter identity appears anywhere.

### M3 · Report wizard
- [ ] Mobile bottom bar (Browse, Report, then Map, Claims, Chat as they land), 44px targets with labels
- [ ] `/report` in four steps (Type, What, Where and when, Review) with ticket `REPORT · 0N / 04`; values kept when going back
- [ ] Photo upload to the `item-photos` bucket (migration `0003_storage.sql`), dashed dropzone, WebP compression in the browser
- [ ] Building list + `FloorPicker`; time defaults to now (Asia/Manila)
- [ ] After submit: item page plus **Possible matches** from keyword search
- **Done when:** a signed-in user files lost and found reports end to end; the Playwright report test passes against Supabase.

### M4 · Claims, dashboard, notifications
- [ ] Migration `0004_claims.sql`: `claims`, `notifications`, private `proofs` bucket, triggers that write notifications, RLS (proof visible only to claimant, reporter, desk)
- [ ] Claim modal (focus trap, privacy note), Return Path moves to Claimed
- [ ] `/manage-dashboard` tabs: Responses received, My claims, My reports; Approve / Reject with optional reason
- [ ] Bell with unread badge; EmailJS on submit, approve, reject
- Deps: `@emailjs/browser`
- **Done when:** claim → approve and claim → reject both work for two test accounts, with emails and notifications.

### M5 · Chat
- [ ] Migration `0005_chat.sql`: `conversations` (created when a claim is approved), `messages`, RLS for the two participants
- [ ] `/chat` list and thread (side by side on desktop, sliding on mobile), realtime messages, `role="log"`, handover chips, **Mark as returned** → item `resolved`
- **Done when:** two accounts chat in real time and the item reaches Returned.

### M6 · Home and account
- [ ] `/home`: cover (wordmark, pitch, Lost / Found actions, isometric campus), three steps, search example, dot field (fine pointer, reduced-motion off)
- [ ] `/account`: profile, avatar upload, stats, theme setting (System / Light / Dark)
- **Done when:** Home matches the proposal cover in both themes; theme choice survives reload.

### M7 · Campus map
- [ ] `/map`: MapLibre with the GeoJSON floors, building list panel, `FloorPicker`, **View items here** / **Report here**, hotspot tint by active items, OSM attribution
- [ ] Map picker inside the report wizard
- Deps: `maplibre-gl`
- **Done when:** keyboard users can do everything through the building list; the map loads only near the viewport.

### M8 · Offline semantic search
- [ ] Transformers.js (`all-MiniLM-L6-v2`) loaded after first paint, embeddings cached in IndexedDB via Dexie, BM25 + vectors fused with RRF
- [ ] Match reasons `SAME MEANING`, `EXACT WORD`, `SAME BUILDING`
- Deps: `@huggingface/transformers`, `dexie`
- **Done when:** "water bottle" finds "vacuum tumbler" with the network off.

### M9 · PWA and offline
- [ ] `vite-plugin-pwa` (manifest, icons, service worker caching app shell, model and catalog)
- [ ] Offline banner, report drafts queued and sent when back online
- Deps: `vite-plugin-pwa@1`
- **Done when:** installable on Android and desktop; Browse and search work in airplane mode.

### M10 · Security desk
- [ ] Migration for the `desk` role; `/desk` intake form (shelf or box number) and release queue with proof check and audit of who released
- **Done when:** a desk account logs, checks and releases an item; students cannot open `/desk`.

### M11 · Launch
- [ ] Vercel project and env vars, deployed URL in section 1
- [ ] axe and Lighthouse pass on every screen in both themes; docs synced (sections 15 to 18); pilot data plan with the campus
- Deps: `@vercel/analytics`
- **Done when:** the pilot URL is live and the open items in section 11 are resolved or owned.

### Mobile app (Flutter)

The team chose a native app for Android and iPhone, built with Flutter, on the same Supabase backend. The web app stays as built (M0 to M2) until the app reaches parity in A2; then it is tagged `web-m2` and removed, and M3 to M11 above are carried out as A3 to A11 in the app. Each milestone ends with `flutter analyze` and `flutter test` green and screens checked on a 360dp phone in light and dark. Dependencies are asked for when their milestone starts.

#### A0 · Foundation ✓
- [x] Flutter 3.50 stable; `mobile/` for Android and iOS (application ID is a placeholder, section 11)
- [x] `DESIGN.md` tokens as `AppColors` (light + dark) and `AppType`; Archivo and IBM Plex Mono bundled; theme follows the phone
- [x] App shell (header with wordmark), 404 screen, placeholder Browse screen for `/` and `/browse`
- [x] Signature widgets: `Ticket`, `FoundTag`, `StatusTag`, `ReturnPath`, `FloorPicker`, `MatchReason`
- [x] Widget tests at 360dp in light and dark with Flutter's tap-target, label and contrast guidelines; CI job builds a demo APK (artifact)
- Deps: `go_router`
- **Done when:** analyze and tests pass, and the screens match the web rendering in both themes.

#### A1 · Accounts and native feel ✓ (live sign-in waits for the Supabase keys)
- [x] Native feel on each platform: large titles that collapse into the bar, hairline only while content is under it, predictive back on Android and edge swipe on iOS, edge-to-edge, haptics on picks, errors and success, keyboard dismisses on drag, launch screen in the brand page color (no white flash in dark mode)
- [x] `lib/data/supabase.dart`: keys from `--dart-define-from-file=env.json` (gitignored; copy `env.example.json`), demo mode without them
- [x] `lib/data/auth.dart`: session, sign in, create account with consent, confirm email and reset password by 6-digit code **(proposed: replaces the web's emailed links, so no website is needed)**, plain-words messages and checks ported from the web
- [x] `/auth` (segmented Sign in / Create account), `/forgot-password` (email, then code and new password on one screen), header Sign in / Sign out; `/auth` redirects signed-in people to `?next=` (same-app paths only)
- [x] Forms work with password managers and one-time-code autofill; errors are spoken when they appear; release builds get the `INTERNET` permission
- Deps: `supabase_flutter`, `lucide_icons_flutter`
- **Done when:** analyze and tests pass (guidelines at 360dp in light and dark, 200% text); the debug APK runs on the emulator. Live sign-up and reset need a Supabase project and the email templates (section 11).

#### A2 to A11
- [ ] A2 · Browse and item details at web parity (data layer: items, buildings, categories, demo data, search), ONNX search spike, then retire the web app
- [ ] A3 · Report wizard and bottom bar (as M3) · A4 · Claims, dashboard, notifications (as M4) · A5 · Chat (as M5)
- [ ] A6 · Home and account, theme picker saved on the phone (as M6) · A7 · Campus map with `maplibre_gl` (as M7)
- [ ] A8 · Offline semantic search with ONNX Runtime (as M8) · A9 · Offline cache and queued drafts (replaces the PWA work in M9)
- [ ] A10 · Security desk (as M10) · A11 · Release: Google Play first, then iPhone via a cloud Mac and TestFlight
