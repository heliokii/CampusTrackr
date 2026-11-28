---
name: CampusTrackr
description: A lost and found that gets things back to their owners. The visual system of the CS Bootcamp 2026 proposal, carried into the app in matte, soft-pressed surfaces.
colors:
  page: "#EEF0F3"
  tint: "#E4E7EC"
  tint-2: "#D9DDE3"
  ink: "#1B1C1F"
  text: "#2E3238"
  muted: "#575C64"
  line: "#D3D7DD"
  edge: "#7E848D"
  focus: "#A8350A"
  accent: "#FF5B1F"
  accent-ink: "#A8350A"
  inverse: "#1B1C1F"
  inverse-text: "#D4D5D8"
  inverse-muted: "#A8ABB0"
  danger: "#B3222A"
  shade-light: "#FFFFFFE6"
  shade-dark: "#B8BEC799"
  map-ground: "#E6E8EC"
  map-road: "#CDD1D7"
  map-floor-selected: "#FFB59A"
  map-floor-hover: "#8FA6C4"
  page-dark: "#1B1C1F"
  tint-dark: "#232528"
  tint-2-dark: "#2C2E32"
  ink-dark: "#EDEDEB"
  text-dark: "#C9CACD"
  muted-dark: "#A0A3A9"
  line-dark: "#2F3135"
  edge-dark: "#6E727A"
  focus-dark: "#FF5B1F"
  accent-ink-dark: "#FF7A45"
  inverse-dark: "#2C2E32"
  inverse-text-dark: "#C9CACD"
  inverse-muted-dark: "#A0A3A9"
  danger-dark: "#FF8A80"
  shade-light-dark: "#2A2C30"
  shade-dark-dark: "#0B0C0DCC"
typography:
  wordmark:
    fontFamily: "Archivo, Segoe UI, system-ui, -apple-system, Roboto, Arial, sans-serif"
    fontSize: "clamp(36px, 12.2cqi, 168px)"
    fontWeight: 800
    lineHeight: 0.88
    letterSpacing: "-0.045em"
    fontVariation: "'wdth' 112"
  headline:
    fontFamily: "Archivo, Segoe UI, system-ui, -apple-system, Roboto, Arial, sans-serif"
    fontSize: "clamp(32px, 4.8vw, 62px)"
    fontWeight: 760
    lineHeight: 1.02
    letterSpacing: "-0.03em"
    fontVariation: "'wdth' 110"
  page-title:
    fontFamily: "Archivo, Segoe UI, system-ui, -apple-system, Roboto, Arial, sans-serif"
    fontSize: "clamp(26px, 3.6vw, 40px)"
    fontWeight: 760
    lineHeight: 1.1
    letterSpacing: "-0.025em"
    fontVariation: "'wdth' 108"
  statement:
    fontFamily: "Archivo, Segoe UI, system-ui, -apple-system, Roboto, Arial, sans-serif"
    fontSize: "clamp(26px, 3.2vw, 40px)"
    fontWeight: 700
    lineHeight: 1.15
    letterSpacing: "-0.02em"
    fontVariation: "'wdth' 106"
  title:
    fontFamily: "Archivo, Segoe UI, system-ui, -apple-system, Roboto, Arial, sans-serif"
    fontSize: "20px"
    fontWeight: 700
    lineHeight: 1.25
    letterSpacing: "-0.01em"
    fontVariation: "'wdth' 104"
  lead:
    fontFamily: "Archivo, Segoe UI, system-ui, -apple-system, Roboto, Arial, sans-serif"
    fontSize: "clamp(19px, 1.9vw, 23px)"
    fontWeight: 400
    lineHeight: 1.5
  body:
    fontFamily: "Archivo, Segoe UI, system-ui, -apple-system, Roboto, Arial, sans-serif"
    fontSize: "17.5px"
    fontWeight: 400
    lineHeight: 1.6
  body-ui:
    fontFamily: "Archivo, Segoe UI, system-ui, -apple-system, Roboto, Arial, sans-serif"
    fontSize: "16px"
    fontWeight: 400
    lineHeight: 1.5
  body-sm:
    fontFamily: "Archivo, Segoe UI, system-ui, -apple-system, Roboto, Arial, sans-serif"
    fontSize: "14px"
    fontWeight: 400
    lineHeight: 1.5
  wordmark-sm:
    fontFamily: "Archivo, Segoe UI, system-ui, -apple-system, Roboto, Arial, sans-serif"
    fontSize: "clamp(19px, 5.4vw, 22px)"
    fontWeight: 800
    lineHeight: 1
    letterSpacing: "-0.045em"
    fontVariation: "'wdth' 112"
  label:
    fontFamily: "IBM Plex Mono, ui-monospace, Cascadia Mono, SF Mono, Menlo, monospace"
    fontSize: "12px"
    fontWeight: 500
    lineHeight: 1.4
    letterSpacing: "0.08em"
  label-sm:
    fontFamily: "IBM Plex Mono, ui-monospace, Cascadia Mono, SF Mono, Menlo, monospace"
    fontSize: "11px"
    fontWeight: 500
    lineHeight: 1.4
    letterSpacing: "0.07em"
  ticket-number:
    fontFamily: "Archivo, Segoe UI, system-ui, -apple-system, Roboto, Arial, sans-serif"
    fontSize: "21px"
    fontWeight: 800
    lineHeight: 1
    fontVariation: "'wdth' 120"
rounded:
  xs: "5px"
  sm: "6px"
  md: "9px"
  tabs: "12px"
  lg: "14px"
  search: "16px"
  xl: "18px"
  2xl: "22px"
  pill: "999px"
spacing:
  gutter: "clamp(16px, 4vw, 48px)"
  section: "clamp(72px, 10vw, 128px)"
  stack: "18px"
  gap: "16px"
  card: "22px"
  container: "1200px"
components:
  button-primary:
    backgroundColor: "{colors.ink}"
    textColor: "{colors.page}"
    typography: "{typography.body-ui}"
    rounded: "{rounded.md}"
    padding: "10px 18px"
    height: "44px"
  button-primary-hover:
    backgroundColor: "{colors.text}"
    textColor: "{colors.page}"
  button-secondary:
    backgroundColor: "{colors.page}"
    textColor: "{colors.ink}"
    typography: "{typography.body-ui}"
    rounded: "{rounded.md}"
    padding: "10px 18px"
    height: "44px"
  button-secondary-hover:
    backgroundColor: "{colors.tint}"
    textColor: "{colors.ink}"
  pill-link:
    backgroundColor: "{colors.page}"
    textColor: "{colors.ink}"
    rounded: "{rounded.pill}"
    padding: "7px 14px 7px 8px"
  pill-link-hover:
    backgroundColor: "{colors.tint}"
    textColor: "{colors.ink}"
  chip:
    backgroundColor: "{colors.tint}"
    textColor: "{colors.ink}"
    typography: "{typography.label-sm}"
    rounded: "{rounded.sm}"
    padding: "4px 9px"
  chip-ink:
    backgroundColor: "{colors.ink}"
    textColor: "{colors.page}"
    typography: "{typography.label-sm}"
    rounded: "{rounded.sm}"
    padding: "4px 9px"
  chip-hot:
    backgroundColor: "{colors.page}"
    textColor: "{colors.accent-ink}"
    typography: "{typography.label-sm}"
    rounded: "{rounded.sm}"
    padding: "4px 9px"
  card:
    backgroundColor: "{colors.page}"
    textColor: "{colors.text}"
    rounded: "{rounded.lg}"
    padding: "22px 22px 24px"
  card-solid:
    backgroundColor: "{colors.tint}"
    textColor: "{colors.text}"
    rounded: "{rounded.lg}"
    padding: "22px 22px 24px"
  card-dark:
    backgroundColor: "{colors.inverse}"
    textColor: "{colors.inverse-text}"
    rounded: "{rounded.lg}"
    padding: "22px 22px 24px"
  search-field:
    backgroundColor: "{colors.page}"
    textColor: "{colors.ink}"
    rounded: "{rounded.search}"
    padding: "16px 18px"
  input:
    backgroundColor: "{colors.page}"
    textColor: "{colors.ink}"
    typography: "{typography.body-ui}"
    rounded: "{rounded.md}"
    padding: "12px 14px"
    height: "48px"
  floor-button:
    backgroundColor: "{colors.page}"
    textColor: "{colors.ink}"
    typography: "{typography.label-sm}"
    rounded: "{rounded.xs}"
    height: "44px"
  floor-button-pressed:
    backgroundColor: "{colors.accent}"
    textColor: "{colors.ink}"
  ticket-number:
    backgroundColor: "{colors.accent}"
    textColor: "{colors.ink}"
    typography: "{typography.ticket-number}"
    width: "50px"
  ticket-meta:
    backgroundColor: "{colors.ink}"
    textColor: "{colors.page}"
    typography: "{typography.label}"
    padding: "10px 16px 10px 18px"
  found-tag:
    backgroundColor: "{colors.accent}"
    textColor: "{colors.ink}"
    padding: "20px 22px 20px 58px"
  list-item-current:
    backgroundColor: "{colors.tint}"
    textColor: "{colors.ink}"
    rounded: "{rounded.md}"
    padding: "7px 8px"
  tabs-track:
    backgroundColor: "{colors.page}"
    rounded: "{rounded.tabs}"
    padding: "3px"
  tab-selected:
    backgroundColor: "{colors.page}"
    textColor: "{colors.ink}"
    rounded: "{rounded.md}"
    height: "40px"
  badge:
    backgroundColor: "{colors.accent}"
    textColor: "{colors.ink}"
    typography: "{typography.label-sm}"
    rounded: "{rounded.pill}"
    height: "18px"
  toast:
    backgroundColor: "{colors.inverse}"
    textColor: "{colors.inverse-text}"
    rounded: "{rounded.lg}"
    padding: "14px 16px"
  bubble-own:
    backgroundColor: "{colors.ink}"
    textColor: "{colors.page}"
    rounded: "{rounded.lg}"
    padding: "10px 14px"
  bubble-other:
    backgroundColor: "{colors.tint}"
    textColor: "{colors.ink}"
    rounded: "{rounded.lg}"
    padding: "10px 14px"
  modal:
    backgroundColor: "{colors.page}"
    textColor: "{colors.text}"
    rounded: "{rounded.2xl}"
    padding: "24px"
---

# Design System: CampusTrackr

This file is the source of truth for how CampusTrackr looks. The tokens in the frontmatter are normative; the prose explains where and why to use them. Everything here is taken from `CampusTrackr_Proposal.html` unless it is marked **(proposed)**, which means it extends the proposal into app screens the proposal did not draw. The one deliberate departure: the palette and depth (matte neutrals, soft raised and inset surfaces) replace the proposal's white-and-navy flat paper (decided 2026-11-28). The motifs, the type and the orange are still the proposal's. Product facts live in `CampusTrackr-Project-Documentation.md`; build rules live in `CLAUDE.md`.

## Overview

**Creative North Star: "The Way Back"**

Every lost thing deserves a way back. The system draws that path. A found item is an orange tag tied to a string; a report is a numbered ticket; the route from finder to owner is a dashed line that turns solid as each step completes, and the last stop is orange. The page itself is matte paper and graphite ink, the materials of a lost-and-found desk: logbook tables, mono stamps, cards pressed softly out of the page. Nothing competes with the moment an item is found.

The world is calm, precise and a little tactile. Type does most of the work: a wide, heavy Archivo for headings, a small uppercase IBM Plex Mono for every label, counter and stamp. Color is almost absent: graphite and its neutral grays carry structure, and one hot orange means "found, picked, or now" (the found item, the chosen floor, the current step, the new message). Depth is soft and physical: surfaces rise out of the page at rest and sink into it when pressed, lit from the top left, like embossed card stock.

Motion is slow to arrive and quick to leave. Content rises a few pixels into place, the map glides to a building, the campus dot field leans toward the cursor and settles. All of it stops under reduced motion, and the interface reads the same without it.

**Key Characteristics:**
- Matte paper and graphite ink with one orange signal; orange marks state, never decoration.
- Archivo, wide and heavy, for headings; IBM Plex Mono, uppercase, for labels, counters and stamps.
- Signature shapes from the lost-and-found world: the found tag, the ticket, the dashed return path, skewed floor slabs.
- Soft surfaces: raised at rest, inset when pressed, picked or holding input; fields keep a 3:1 edge.
- Numbering everywhere: `A`, `01 / 09`, `H.1`, `3F`.
- Works offline, in a dead zone, on a cheap phone, in bright sun: contrast and clarity before flourish.

## Colors

A neutral matte set, off-white by day and charcoal by night, with a single found-tag orange.

### Primary
- **Found-Tag Orange** (`accent`): the found item, the selected floor, the current or final step, unread counts, the focus ring, the ticket number block. Fills and large type only on light surfaces, because it is 2.7:1 on the matte page. On the charcoal page it passes for any size (5.5:1).
- **Tag Rust** (`accent-ink`): orange for small text on light surfaces: kickers such as `H.2`, problem indexes `01`, the "Same meaning" chip, the floor name in the map panel. 5.8:1 on page, 5.3:1 on tint, 4.9:1 on deep tint.
- **Ember** (`accent-ink-dark`, proposed): Tag Rust's role in the dark theme. 6.6:1 on the dark page, 5.3:1 on the deepest raised surface.

### Neutral
- **Matte Paper** (`page`): the page and every raised or inset surface on it. Off-white on purpose: a white highlight can't show on pure white.
- **Paper Tint** (`tint`): solid cards, the demo panel, the map list's current row, the incoming chat bubble.
- **Deep Tint** (`tint-2`): thumbnails, the campus site fill, one step deeper than tint.
- **Graphite Ink** (`ink`): headings, primary button fills, the ticket meta strip, the dark card, the outgoing chat bubble, the edge of a card that needs action. 14.9:1 on page.
- **Text** (`text`): body copy. 11.3:1 on page.
- **Muted** (`muted`): secondary text, table headers, figure captions, timestamps. 5.9:1 on page, 4.9:1 on deep tint (its lowest allowed surface).
- **Hairline** (`line`): table row rules, dashed section separators, the header rule while content scrolls under it. Decoration only, never the only edge of a control.
- **Edge** (`edge`, proposed): the 1.5px edge of fields, search, pickers and the photo dropzone. 3.3:1 on page, 3.0:1 on tint, so an empty field still shows.
- **Focus** (`focus`, proposed): the 2px focus edge. Tag Rust on the light page (Found-Tag Orange is only 2.7:1 there), Found-Tag Orange on the dark page.
- **Shades** (`shade-light`, `shade-dark`, proposed): the one highlight and shadow pair behind every raised and inset surface (see Elevation & Depth). Never used as fills or text.

### Inverse (graphite surfaces inside a light page)
- **Inverse** (`inverse`): the dark card, "The need" block, the business model value proposition, toasts.
- **Inverse Text** (`inverse-text`): body text on inverse, 11.6:1. Headings on inverse are white.
- **Inverse Muted** (`inverse-muted`): mono labels on inverse, 7.4:1.

### Status (proposed)
- **Alert Red** (`danger`, dark: `danger-dark`): form errors and invalid field edges only. Always paired with an icon and words, never color alone. 5.8:1 on page, 7.5:1 on the dark page. It is not used for "lost" items: lost and found differ by label and tag shape, not by red versus orange.

### Map
- **Map Ground** (`map-ground`), **Map Road** (`map-road`): the campus base layer.
- **Selected Building** (`map-floor-selected`) and **Hover Building** (`map-floor-hover`); the picked floor uses Found-Tag Orange.
- Building pastels (data colors, not UI tokens; each pair alternates by floor): `#C9D6E8/#B7C7DE`, `#D7CFE6/#C7BDDB`, `#CDE3D6/#BAD6C5`, `#E6DACA/#DACBB6`, `#E4CDD5/#D8BAC5`, `#D0E1E6/#BCD3DA`.
- Hotspot heat (proposed): tint the building's top floor from its pastel toward Selected Building as its active-report count rises; the count is also shown as text in the panel.

### Dark theme (proposed): matte black
The `-dark` keys replace their light twins in the dark theme. Night Page (`page-dark`) is charcoal, not pure black, because a shadow can't show on black; deeper fills step up through `tint-dark` and `tint-2-dark`; `ink-dark` turns off-white so headings and primary buttons invert; `line-dark` is the rule color. Found-Tag Orange stays the same. Inverse surfaces become `inverse-dark`, a lighter charcoal, not white. On charcoal the shade is faint, so depth comes mostly from the highlight (`shade-light-dark`). Checked pairs: text-dark on page-dark 10.4:1, muted-dark on tint-2-dark 5.4:1, ink-dark on tint-dark 13.1:1, accent on page-dark 5.5:1 (on tint-2-dark 4.4:1, so large type or fills only there). `TokensContrastTest` asserts the AA pairs of both themes.

### Named Rules
**The One Orange Rule.** Orange has one meaning: found, picked, or now. It belongs to found tags, the selected floor or row, the current or final step, unread counts, the ticket number block and the focus ring. It is never a generic button fill, a decoration or a section background, and within one component only one element is orange.

**The Rust for Words Rule.** Orange text under 24px (or under 18.66px bold) on a light surface uses Tag Rust, never Found-Tag Orange. So do thin orange lines that carry state on the light page: the focus edge and the picked report type's edge.

**The Edge Rule.** Anything you type into or pick from (input, textarea, search field, picker, checkbox, photo dropzone) keeps a 1.5px `edge`, because a soft shadow alone fails the 3:1 non-text contrast minimum and an empty field would vanish. Buttons, chips and cards are named by their label and need no edge. A card that still needs the student's action (an open chat, a pending claim, an item to release) carries a 1.5px ink edge on top of its raised surface. Hairline is for rules only.

## Typography

**Display Font:** Archivo, variable with weight and width axes (fallback: Segoe UI, system-ui, -apple-system, Roboto, Arial, sans-serif)
**Body Font:** Archivo
**Label/Mono Font:** IBM Plex Mono 500 (fallback: ui-monospace, Cascadia Mono, SF Mono, Menlo, monospace)

**Character:** A wide grotesk set heavy and tight, like a stencil on a storage box, against a small typewriter mono that reads like a desk stamp. Both are SIL Open Font License; self-host them so the app works offline.

### Hierarchy
- **Wordmark** (800, `clamp(36px, 12.2cqi, 168px)`, 0.88, width 112%): `Campus` in ink, `Trackr` in Found-Tag Orange. Cover and Home only.
- **Headline** (760, `clamp(32px, 4.8vw, 62px)`, 1.02, width 110%, max 19ch, balanced): section headings on Home and long pages.
- **Page Title** (760, `clamp(26px, 3.6vw, 40px)`, 1.1, width 108%, proposed): the one `h1` on each app screen.
- **Statement** (700, `clamp(26px, 3.2vw, 40px)`, 1.15, width 106%): pull lines such as "Your hand reaches for your phone…" and "Finders and owners never pay."
- **Title** (700, 20px, 1.25, width 104%): card and list headings. 18px inside dense lists.
- **Lead** (400, `clamp(19px, 1.9vw, 23px)`, 1.5, ink, max 56ch): the first paragraph under a headline.
- **Body** (400, 17.5px, 1.6, max 64ch, `text-wrap: pretty`): reading pages. Drops to 16.5px under 680px.
- **Body UI** (400, 16px, 1.5, proposed): app screens and every form input (16px stops iOS zoom on focus).
- **Body Small** (400, 14px, 1.5, proposed): helper and error text under fields, notes, filter pills, footer.
- **Wordmark Small** (800, `clamp(19px, 5.4vw, 22px)`, width 112%, proposed): the app header.
- **Label** (IBM Plex Mono 500, 12px, 0.08em, uppercase): kickers, counters, table headers, ticket meta, form labels' helper stamps. 11px (`label-sm`) inside chips and floor buttons.

### Named Rules
**The Stretch Rule.** Archivo's width axis (104% to 120%) is for headings, numbers and the wordmark only. Body and UI text stay at 100%.

**The Stamp Rule.** IBM Plex Mono is for short stamps: labels, counters, codes, dates, floor names. Never a sentence, never a button label longer than three words.

**The Steady Numbers Rule.** Counters, badges, timestamps, pagination and stats use `font-variant-numeric: tabular-nums` so changing digits never shift the layout.

## Layout

- **Container:** 1200px max, centered, side gutter `clamp(16px, 4vw, 48px)`. Holds from 320px to 1920px with no horizontal scroll.
- **Reading pages (Home, long docs):** sections spaced `clamp(72px, 10vw, 128px)` apart and divided by a 2px dashed Hairline rule. Headings carry a ticket above them.
- **App screens (proposed):** a 64px header with the wordmark at small size, nav and the notification bell; content starts with a ticket kicker and the page title. Under 680px, primary navigation moves to a bottom bar of five targets (Browse, Map, Report, Activity, Chat), each at least 44×44px with a label under its icon.
- **Grids:** 2, 3 and 4 columns with a 16px gap. 4 → 2 and 3 → 2 at 1000px; everything → 1 at 680px. Two-column splits (`5fr / 7fr`, `7fr / 5fr`) collapse to one column at 1000px.
- **Rhythm:** 18px between stacked paragraphs, 22px card padding, 44 to 56px between a heading block and its content.
- **Measure:** body at most 64ch, lead at most 56ch, headlines at most 19ch.
- **Sideways mode** (the proposal's horizontal desktop scroll) belongs to the proposal page only. App screens scroll vertically.
- **Native app (proposed):** the same tokens live in `android/app/src/main/java/io/github/heliokii/campustrackr/theme/Tokens.kt` (`AppColors`, `AppType`). Phone sizes are the clamp() values at 360px. Controls are 48dp tall, Android's minimum touch target, instead of 44px. Compose has no `text-transform`, so stamps are uppercased in code and screen readers get the original case. Focus shows a 2px `focus` edge on the control instead of an offset outline. The app is Android only (the Flutter build for iPhone is archived at git tag `flutter-v1`); behavior follows Android: the page title starts large and collapses into the 64px bar on scroll (the bar's hairline appears only while content is under it), back is predictive back, and picks, errors and successes come with a light haptic.

## Elevation & Depth

Soft by design (proposed, decided 2026-11-28; replaces the proposal's flat paper). Every surface is pressed out of one matte sheet. A **raised** surface casts a highlight up-left (`shade-light`) and a shadow down-right (`shade-dark`): 10dp blur, 4dp offset. An **inset** surface carries the same pair inside its edge: 6dp blur, 3dp offset. Raised means resting and tappable: cards, buttons, chips, the tab thumb, floor slabs. Inset means pressed, picked or holding input: a pressed button or card, the picked floor, the picked report type, fields, the tab track, notes, the selected sheet row. Rules still structure lists and tables: a 1.5px ink rule opens a list or table, 1px Hairline rules separate its rows, a 2px dashed rule separates sections. Overlays (sheets, dialogs, toasts, the map panel) separate themselves with a scrim, an ink edge or an inverse fill. The found tag casts one soft shadow with no highlight, like a real tag lying on the desk. The bottom bar casts a soft shadow upward instead of a hairline. The 3D map keeps its extruded floors.

In code: `Modifier.raised(c, shape, pressed)` and `Modifier.inset(c, shape)` in `android/app/src/main/java/io/github/heliokii/campustrackr/theme/Depth.kt`, built on Compose's `dropShadow` and `innerShadow`. Put `raised` before `clip`, or the clip cuts the shadow off.

### Named Rules
**The Soft Press Rule.** One light source, top left, and one shadow pair for the whole app. Raised at rest, inset when pressed or picked. No other shadows: no Material elevation, no colored or orange shadows, no glows, no gradients, no glass blur. Depth never carries a state alone: a pick also changes the fill, the edge or the words.

## Shapes

- **Radii:** 5px floor buttons and map labels, 6px chips, 9px buttons and list rows, 12px tab tracks, 14px cards and map panels, 16px search field, 18px map frame, 22px demo panels and modals, full pill for contents links and badges. Nested corners are concentric: outer radius = inner radius + padding (a 12px tab track with 3px padding holds 9px tabs).
- **Found tag:** an orange luggage tag with 26px clipped corners on the hole side, a 7px punched hole 26px from the edge, a faint ring around the hole and an ink string curving off the corner. Tilted −2.2° on the cover.
- **Ticket:** a two-part label. An orange number block 50px wide, then an ink strip with mono text; half-circle notches (6px) cut top and bottom where they meet, plus a dashed perforation line.
- **Floor slabs:** stacked bars skewed −12° to −14°, text counter-skewed upright, lowest floor at the bottom.
- **Return path:** 48px number circles on a dashed line; completed segments turn solid; the last circle fills orange.
- **Number discs:** 24px ink circles with a white mono letter, used in contents pills.

### Named Rules
**The Dashed Means Unfinished Rule.** A dashed line is a path still being travelled: an open report, a future roadmap phase, a section boundary. Solid means done or fixed. Never use dashed borders as plain decoration on controls (the "All floors" button is the one exception, because it is not a single floor).

## Components

### Buttons
Plain and firm, like a counter bell.
- **Shape:** gently rounded (9px), 44px tall, label in Body UI weight 600.
- **Primary:** Graphite Ink fill, Paper text, raised. Pressed it lightens to Text and sinks inset. One primary per view.
- **Secondary:** Paper fill, ink text, raised, no edge. Pressed it sinks inset.
- **Press:** `scale(0.96)` on `:active`, transition on `transform` only. Disabled: 55% opacity and `cursor: not-allowed`, with the reason in nearby text.
- **No orange buttons.** Actions are ink; orange is a state.

### Chips
- **Default:** Paper Tint fill, ink mono label, 6px radius. Categories and plain metadata.
- **Ink:** Graphite Ink fill, white label. Primary groupings ("Primary", "Desk").
- **Hot:** transparent with a 1.5px inset orange ring and Tag Rust text. The one highlighted fact in a group ("Same meaning · 0 shared words", "Future", "P0 · Now").
- **Filter chips (proposed):** a raised pill; selected state uses an ink fill with white text and `aria-pressed="true"`; pressed it sinks inset.

### Cards / Containers
- **Corner Style:** 14px.
- **Default:** Paper, raised, no edge, 22px padding. A mono kicker or number sits top left, a two-digit number top right in features.
- **Solid:** Paper Tint, no edge. Secondary or "coming next" content.
- **Dark:** Inverse fill, Paper headings, Inverse Text body, Inverse Muted labels. One per group at most, for the feature that deserves the stage (the 3D map).
- **Item card (proposed):** photo on top (4:3, 1px inside outline at 10% black, 10% white in dark), a small status tag (tag silhouette with a punched hole: **Found** in orange with graphite text, **Lost** in an ink fill with paper text), title, `CICS · 3F` in muted mono, relative time in tabular numbers. A grid of found items reads like a lost-and-found shelf.
- **Item card on phones (proposed):** a compact row so about five reports fit on a screen: a raised Paper card with a 14px radius (inset while pressed), an 88px square thumbnail on the left (9px radius, Deep Tint with the category icon when there is no photo), then the status tag, the title (18px, up to 3 lines), `CICS · 3F · 2 HOURS AGO` in muted mono and the match reason. The whole card is one button for screen readers, with the place said in words. The item screen keeps the large photo (4:3; 2:1 for the empty placeholder).

### Inputs / Fields
- **Search field:** an inset Paper well, 1.5px `edge`, 16px radius, search icon at 20px with a 2.2 stroke, query in ink weight 600. Results sit in the same frame, separated by Hairline rules; weak matches drop to 55% opacity. A blinking orange caret appears only in the static demo.
- **Text input / textarea (proposed):** an inset Paper well, 1.5px `edge`, 9px radius, 48px tall, Body UI text. Label above in Body UI weight 600; helper text below in muted 14px.
- **Focus:** 2px `focus` edge (Tag Rust on the light page, Found-Tag Orange on the dark one). Never remove it.
- **Error (proposed):** edge becomes Alert Red at 2px; message below with an alert icon, linked by `aria-describedby`. Values are kept.
- **Disabled:** Paper Tint fill, muted text.

### Navigation
- **Contents pills:** pill links with an ink number disc; hover darkens the edge to ink and fills Paper Tint.
- **List rows:** the map's building list. Hover fills Paper Tint; the current row gets Paper Tint plus a 3px orange inset bar on the left and `aria-current="true"`.
- **Tabs (proposed):** a segmented control on an inset Paper track (12px radius, 3px padding) with a raised Paper pill (9px) that slides to the selected tab. Counts sit in tabular mono beside labels.
- **Bottom bar (proposed, under 680px):** five labeled icons, active item ink with an orange 3px top bar, others muted. In the app the bar is 48px wide, centered over the icon, and the targets are at least 64dp tall. The bar casts a soft shadow upward instead of a top hairline. Labels stay on one line, so their text stops growing at 130%; the app header's wordmark shrinks instead of clipping.

### Ticket (signature)
The section and page kicker. A letter, step number or 20px icon in the orange block; label and counter (`02 / 09`, `Report · 03 / 04`, `Found · CICS · 3F`) in the ink strip, the counter in Inverse Muted. One ticket per page or section, above the heading, and only when it carries information the heading doesn't (a count, a step, a status, a place). Never a label that repeats the heading.

### Found Tag (signature)
The item's identity card: a definition list (Category, Where, When, Status) on an orange tag with a string. Used on the cover, the item details header, and the report review step. Text on the tag is always Graphite (5.5:1). The tag casts one soft shadow, like a real tag on the desk.

### Floor Picker (signature)
Skewed slab buttons, top floor first in the DOM order the eye expects (highest at top), plus an "All floors" dashed button. Floors rest raised; the pressed floor fills orange, sinks inset and carries `aria-pressed="true"`. "All floors" stays flat with its dashed edge. 26px tall in the dense desktop map panel; 44px tall on touch and in the report form.

### Return Path (signature, proposed)
Four circles on a dashed line: Reported, Claimed, Approved, Returned. Done steps are ink-outlined with a solid line behind them; the current step has an ink fill; Returned fills orange when reached. While only one side of a return has confirmed, step 3 stays current and reads "Owner to confirm" or "Finder to confirm" ("You to confirm" for the person who still has to) instead of Approved. Each step carries text, so the state never depends on color. Vertical under 680px.

### Tables
Mono uppercase headers in muted, a 1.5px ink rule under the header, 1px Hairline rules between rows, first column in ink weight 700. Under 680px each row becomes a stacked block.

### App extensions (proposed)
- **Modal:** Paper, 22px radius, 1.5px ink edge, 24px padding, max 560px. Opens with a 0.96 → 1 scale and fade over 250ms, closes over 150ms. Focus is trapped; Escape and a visible "Close" button release it to the trigger.
- **Toast:** Inverse fill, 14px radius, bottom center (above the bottom bar on mobile). Rises 400ms, leaves 350ms. Announced through a polite live region. It may carry one button (**Undo**): 48dp, a 1.5px `inverse-text` edge, since an ink edge doesn't show on the inverse fill.
- **Swipe to hide:** a chat row swipes left or right. Behind it, while it moves, a Deep Tint block with an eye-off icon and the word "Hide". Screen readers get a "Hide chat" action on the row instead.
- **Bell badge:** orange pill with an ink tabular count, 18px tall, top right of the bell. Hidden at zero.
- **Waiting for a return (proposed):** the waiting text in Body Small with an **Undo** secondary button 8px under it, one unit; full width on cards and the item screen, hugging its label in the chat header. In the thread, each confirmation is a centered muted Body Small line among the messages.
- **Chat bubbles:** own messages in Graphite Ink with Paper text, others in Paper Tint; 14px radius with the corner nearest the sender cut to 5px. Timestamps in muted mono.
- **Photo dropzone:** an inset Paper well with a dashed 1.5px `edge` (dashed because nothing is attached yet), 14px radius; the edge turns solid once photos are added.
- **Offline banner:** full-width ink strip under the header with a mono stamp `OFFLINE` and plain text ("Searching items saved on this phone, last updated 9:42 AM").
- **Skeletons:** Deep Tint blocks with a linear pulse; replaced by content with a short cross-fade. The app's first skeletons are static (no pulse), so there is nothing to switch off under reduced motion.
- **Choice sheet (proposed):** a bottom sheet for picking one option (category, building, photo source): Paper, 22px top corners, 1.5px ink edge, a drag handle, a title, then 48dp list rows; the current row sinks inset, with a 3px orange bar on the left and a check. Dismissing it changes nothing.
- **Photo viewer (proposed):** the item photo opens full screen with pinch zoom, a **Close** button and a `01 / 03` counter when there are several.

## Do's and Don'ts

### Do:
- **Do** keep Found-Tag Orange to its one meaning, found, picked or now, and to one orange element per component (The One Orange Rule).
- **Do** put a ticket above a page title or section heading when it carries data the heading doesn't (count, step, status, place), with two-digit numbers (`01 / 04`).
- **Do** give every field, picker and checkbox a 1.5px `edge`, and every control a 2px `focus` edge.
- **Do** keep hit areas at least 44×44px on touch screens and at least 24×24px everywhere (WCAG 2.5.8).
- **Do** use `tabular-nums` for counts, times and pagination, and `text-wrap: balance` on headings, `pretty` on body.
- **Do** give photos a 1px inside outline at 10% black (10% white in dark), never a tinted gray.
- **Do** say the status in words next to every color cue: "Found", "Lost", "3rd floor", "Approved".
- **Do** name transition properties explicitly; use `scale(0.96)` for press feedback.
- **Do** honor `prefers-reduced-motion`: no reveals, no dot field, no caret blink, instant map moves.

### Don't:
- **Don't** add shadows beyond the one raised and inset pair, or gradients or glassy blur (The Soft Press Rule). The one gradient allowed is the highlighter mark behind emphasized words in the pitch.
- **Don't** use Found-Tag Orange for small text on light surfaces; use Tag Rust.
- **Don't** fill a button with orange, or color "lost" items red.
- **Don't** use Hairline or a shadow as the only edge of an input.
- **Don't** stretch Archivo's width on body text, or set sentences in IBM Plex Mono.
- **Don't** show a phone number, email address or social handle anywhere in public views.
- **Don't** use `transition: all`, or animate layout properties when `transform` and `opacity` will do.
- **Don't** let decorative numbers compete with headings: they stay mono, small and muted or rust.
