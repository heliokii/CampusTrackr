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
| Repository | `[REPO URL]` |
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

- **Framework:** React 19 + Vite 7, JavaScript (JSX), React Router 7
- **Styling:** Tailwind CSS 4 + Headless UI; tokens from `DESIGN.md` in `frontend/src/index.css`
- **Icons:** Lucide React only (outline by default, one stroke weight per surface)
- **Toasts:** React Hot Toast, styled as the `DESIGN.md` toast
- **Backend:** Supabase (PostgreSQL, Auth, Storage, Realtime, RLS)
- **Email:** EmailJS (submitted, approved, rejected **(proposed)**)
- **On-device AI:** Transformers.js with `all-MiniLM-L6-v2`; vectors in IndexedDB (Dexie.js)
- **Map:** MapLibre GL JS + GeoJSON from OpenStreetMap (no paid map key)
- **Fonts:** Archivo (variable, with the width axis) and IBM Plex Mono 500, self-hosted. Suggested source: Fontsource packages **(proposed; new dependency, ask first)**
- **Tests:** Playwright · **CI/CD:** GitHub Actions + Vercel · **Package manager:** npm

```bash
npm install
npm run dev            # http://localhost:5173
npm run build          # must pass before any commit
npx playwright test    # must pass before any commit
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

- Tables: `profiles`, `items`, `claims`, `notifications`, `conversations`, `messages` (documentation section 15).
- Item status: `active` → `pending_claim` → `resolved`; back to `active` when a claim is rejected. Claim status: `pending` → `approved` or `rejected`.
- **Never render** `items.contact_name`, `items.email_address`, `items.user_email`, `claims.claimer_name` or `claims.claimer_email` in any public view, card, chat header or notification. Show "a verified student" instead.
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
- **Numbers everywhere:** a ticket above every page title (`REPORT · 02 / 04`), two-digit indexes, `3F` floor names, `tabular-nums` on anything that counts.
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
frontend/src/
  index.css              # tokens (light + dark), fonts, base styles
  pages/                 # one file per route
  components/<area>/     # existing feature folders
  components/ui/         # signature components (proposed)
frontend/utils/          # Supabase, storage, email, keyword matching
tests/                   # Playwright
```

- Function components with hooks; one component per file; named exports for new files.
- Keep the existing folders and aliases (`@components`, `@pages`, `@utils`).
- Commit style: conventional commits (`feat(report): add floor picker`).

## 10. Working agreement for Claude

- Read this file and `DESIGN.md` first. Ask before changing routes, the data model or the section structure of the docs.
- Build one screen at a time; run `npm run build` and `npx playwright test` after each.
- Check every new screen at 360px and 1440px, in light and dark.
- No new dependencies without asking (fonts included).
- Don't add features the proposal doesn't name; mark any needed extension as **(proposed)** in the docs.
- Missing detail means a clearly marked placeholder, not a guess.
- End each task with: what changed, what's still open.

## 11. Open items

- [ ] Names for the 12 unnamed Alangilan buildings (with the campus)
- [ ] Repository and deployed URLs
- [ ] Prices for Campus, Multi-campus and Venue plans (after the pilot)
- [ ] EmailJS template for rejected claims (`VITE_EMAILJS_TEMPLATE_CLAIM_REJECTED`)
- [ ] Where the theme setting lives (Account is the default) and whether dark mode ships in P0
- [ ] Retention period for resolved reports (RA 10173)
- [ ] Routes for the map (`/map`) and desk queue (`/desk`)
- [ ] Filipino copy pass
