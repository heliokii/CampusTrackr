# Campus**Trackr**

**A lost and found that gets things back to their owners.** Report it, search it in plain words, prove it's yours, and arrange the return without giving out your number.

| | |
| :--- | :--- |
| `EVENT` | CS Bootcamp 2026 · Pre-Bootcamp Project Proposal |
| `TEAM` | git inet |
| `CATEGORY` | Student and Campus Solutions |
| `PLATFORM` | Web app, installable as a PWA on Android, iPhone and desktop |
| `PILOT SITE` | Batangas State University, Alangilan Campus, Batangas City |
| `THEME` | Build the Way Forward |

> **Companion files.** The presentation version of this proposal is [`CampusTrackr_Proposal.html`](CampusTrackr_Proposal.html) (works offline; open it in a browser). The pilot map prototype is in [`campus-map/`](campus-map/). The visual system is specified in [`DESIGN.md`](DESIGN.md), and the build rules for the app are in [`CLAUDE.md`](CLAUDE.md).

### Contents

**Part I · The Proposal**
`A` [Proposed Project Title](#a--proposed-project-title) ·
`B` [Problem or Need Identified](#b--problem-or-need-identified) ·
`C` [Brief Description of the Proposed Solution](#c--brief-description-of-the-proposed-solution) ·
`D` [General and Specific Objectives](#d--general-and-specific-objectives) ·
`E` [Target Users or Beneficiaries](#e--target-users-or-beneficiaries) ·
`F` [Proposed Key Features or Functionalities](#f--proposed-key-features-or-functionalities) ·
`G` [Proposed Technologies or Tools](#g--proposed-technologies-or-tools) ·
`H` [Scalability and Business Model](#h--scalability-and-business-model) ·
`★` [Alignment with the Theme](#--alignment-with-the-theme)

**Part II · UI/UX Design**
`01` [Design Concept: The Way Back](#1-design-concept-the-way-back) ·
`02` [Tokens at a Glance](#2-tokens-at-a-glance) ·
`03` [From Proposal to App: Signature Motifs](#3-from-proposal-to-app-signature-motifs) ·
`04` [Screens](#4-screens) ·
`05` [Flows and States](#5-flows-and-states) ·
`06` [Motion](#6-motion) ·
`07` [Accessibility](#7-accessibility) ·
`08` [UX Writing](#8-ux-writing) ·
`09` [Offline, Empty, Error and Privacy States](#9-offline-empty-error-and-privacy-states)

**Part III · System Documentation**
`10` [System Architecture](#10-system-architecture) ·
`11` [Operational Lifecycle](#11-operational-lifecycle) ·
`12` [On-Device AI Semantic Search](#12-on-device-ai-semantic-search) ·
`13` [Interactive 3D Campus Map](#13-interactive-3d-campus-map) ·
`14` [Application Routing and Page Index](#14-application-routing-and-page-index) ·
`15` [Database Schema and Data Modeling](#15-database-schema-and-data-modeling) ·
`16` [Codebase Directory Organization](#16-codebase-directory-organization) ·
`17` [Development Setup](#17-development-setup) ·
`18` [Quality Assurance and CI/CD](#18-quality-assurance-and-cicd) ·
`19` [Refinement Roadmap](#19-refinement-roadmap) ·
`20` [Glossary](#20-glossary)

---

# Part I · The Proposal

## A · Proposed Project Title

`PROPOSED PROJECT TITLE · 01 / 09`

**CampusTrackr**

**CampusTrackr:** An Intelligent, Privacy-Preserving, and Offline-First Lost and Found Management System with On-Device AI Semantic Search and Geospatial Campus Navigation

**Campus** is where it starts. **Trackr** is the promise: every report is tracked from the moment it is filed until the item is back in its owner's hands. One place replaces scattered posts and unlisted boxes behind desks, so a found item and its owner can actually meet.

| `01` Verified claims | `02` Private chat | `03` Offline AI search | `04` 3D campus map |
| :--- | :--- | :--- | :--- |
| Ownership is proven before anything changes hands. | Finder and owner talk inside the app. No numbers exchanged. | Describe the item in plain words. Works without signal. | Pick a building and floor to see what was found there. |

---

## B · Problem or Need Identified

`PROBLEM OR NEED IDENTIFIED · 02 / 09`

**Losing something is universal. On campus, it costs more.**

*Your hand reaches for your phone, wallet, or keys, and finds nothing.*

Everyone knows that moment. You retrace your steps, ask strangers who can only shrug, and wonder whether an honest person picked it up. Now put that moment on a campus, where thousands of students move between lecture halls, laboratories, canteens, and offices every day.

| # | Problem | What happens | Impact |
| :--- | :--- | :--- | :--- |
| `01` | **High-stakes items** | A lost ID can mean being stopped at the gate or turned away from an exam. A lost laptop can hold a semester of code and thesis drafts. | `Classes and exams disrupted` |
| `02` | **The finder's dilemma** | Most finders want to help, but there is no known place to surrender an item. It ends up in a box behind a desk that nobody outside that room knows about. | `Found items stay hidden` |
| `03` | **Posts that sink** | Students post in Facebook groups, group chats, and Discord servers. Within hours the post is buried under memes and announcements. | `Reports lost in the feed` |
| `04` | **Privacy and false claims** | Public posts expose names and phone numbers. Anyone can claim a valuable item with a vague description and no proof. | `Scams and harassment` |
| `05` | **Signal dead zones** | Concrete halls and laboratories often have weak Wi-Fi and mobile data, so cloud-only apps fail right when a student needs them. | `Search fails offline` |

### B.1 · The longer story

**High-stakes losses.** An ID card opens campus gates, dormitories, libraries and exam rooms; without it, a student can be turned away. A laptop holds capstone code, thesis drafts and class notes. A missing scientific calculator, lab kit or textbook can mean failing a laboratory exercise that same afternoon.

**The finder's dilemma.** A student finds a graphing calculator or a pair of earbuds in a 300-seat hall five minutes before the next class arrives. There is no known place to surrender it. If they hand it to a department assistant or a building guard, it goes into an uncataloged box behind a desk, invisible to anyone outside that room.

**Posts that sink.** Without a dedicated channel, students post across unofficial Facebook groups, Telegram and Viber chats, Reddit threads and Discord servers: *"Lost green Hydro Flask near Science Building 3rd floor."* Within hours the post sits under event flyers, club announcements and roommate searches.

**Privacy and fraud.** Public posts often include full names, mobile numbers and social media links. That invites spam and harassment, and it lets dishonest people claim valuable electronics with a vague description and no proof.

**Connectivity.** Basement laboratories, concrete lecture halls and study pods often have weak or congested Wi-Fi and mobile data. When students notice a loss, they are often in exactly the places where cloud-only apps fail to load.

> **`THE NEED`**
> One trusted place to report and search, proof of ownership before any handover, private contact between strangers, and search that still works without a signal.

---

## C · Brief Description of the Proposed Solution

`BRIEF DESCRIPTION OF THE PROPOSED SOLUTION · 03 / 09`

**Report it. Find it. Prove it. Get it back.**

CampusTrackr is a web app, installable as a PWA, that replaces scattered posts and unlisted boxes with one searchable catalog. Every report carries a photo, a time, and the building and floor where it happened, picked on a 3D map of the campus. It starts on university campuses and is built to grow beyond them (see [section H](#h--scalability-and-business-model)).

| Step | | |
| :---: | :--- | :--- |
| `1` | **Report** | The finder or the owner files a report: photo, category, description, and the building and floor. |
| `2` | **Match** | Search in plain words. The app compares meaning, not just keywords, and suggests likely matches. |
| `3` | **Claim and return** | The owner proves the item is theirs. Once the finder approves, a private chat opens to set a safe handover spot on campus. |

### C.1 · Example: search that understands, even offline

```
┌───────────────────────────────────────────────────────────────┐
│ ⌕  water bottle left at engineering lobby▌                    │
├───────────────────────────────────────────────────────────────┤
│ ▢  Vacuum tumbler, black                                      │
│    Found · CEAFA lobby, 1st floor                             │
│    [ SAME MEANING · 0 SHARED WORDS ]                          │
├───────────────────────────────────────────────────────────────┤
│ ▢  Blue lunch box with stickers                    (dimmed)   │
│    Found · CICS, 3rd floor                                    │
│    [ WEAKER MATCH ]                                           │
└───────────────────────────────────────────────────────────────┘
```

Keyword search misses a "vacuum tumbler" when you type "water bottle". CampusTrackr's search model runs inside the browser, so it matches by meaning, keeps queries on the phone, costs nothing per search, and works in dead zones.

### C.2 · The four pillars in detail

1. **Verified claims.** Before an item is released or contact is opened, the claimant gives proof the finder can check: a serial number, a hidden mark, a receipt, or a photo. The finder (or the security desk) approves or rejects.
2. **Private in-app chat.** When a claim is approved, a private chat opens for the two people involved. They agree on a handover point on campus, such as the University Library guard desk, without exchanging phone numbers or social accounts.
3. **Offline AI semantic search.** An embedding model runs in the browser. Students describe the item in everyday words (*"matte black water bottle with anime sticker near the engineering lobby yesterday"*), and the search matches by meaning and synonyms against items saved on the device. It keeps working without a connection.
4. **3D campus map, divided by floor.** Buildings are drawn as 3D blocks split into floors. Tap a building to see what was found there or to tag where a report happened. Color shows where losses happen most.

---

## D · General and Specific Objectives

`GENERAL AND SPECIFIC OBJECTIVES · 04 / 09`

**Objectives of the project**

`GENERAL OBJECTIVE`
To design, develop, and implement an intelligent, privacy-preserving, and offline-capable lost and found platform that centralizes reporting, automates discovery through AI semantic search, protects user identity, and raises the return rate of lost belongings across a university campus.

`SPECIFIC OBJECTIVES`

| # | Objective | Description |
| :--- | :--- | :--- |
| `01` | **Centralize reporting** | Replace scattered informal channels with one synchronized catalog of lost and found items across departments and facilities. |
| `02` | **Prevent false claims** | Require evidence, such as serial numbers, hidden marks, receipts, or photos, before any item changes status or hands. |
| `03` | **Protect privacy** | Let finders and claimants coordinate through in-app chat without exposing phone numbers or social accounts. |
| `04` | **Search offline with AI** | Run a vector embedding model in the browser (WebAssembly or WebGPU) that understands descriptive queries and works without a connection. |
| `05` | **Map the campus in 3D** | Build an interactive 3D map with each building divided by floor, for location tagging and building-level filtering. |
| `06` | **Inform campus decisions** | Model a star-schema data warehouse that measures claim conversion and loss frequency by category and location. |

---

## E · Target Users or Beneficiaries

`TARGET USERS OR BENEFICIARIES · 05 / 09`

**Who benefits from CampusTrackr**

| Tier | Group | Value |
| :--- | :--- | :--- |
| `PRIMARY` | **Students** (undergraduate and graduate) | Recover IDs, laptops, notes, calculators, and keys quickly through a clear and private process. |
| `PRIMARY` | **Finders** (students and faculty) | A known, effortless way to report what they find without walking the campus looking for the owner or taking on liability. |
| `PRIMARY` | **Security officers and desk custodians** | Digital records replace paper logbooks and cardboard boxes, and every claim arrives with documented proof. |
| `SECONDARY` | **Administration and facilities** | Reports show where and when losses happen, to guide guard placement, lighting, and awareness drives. |
| `SECONDARY` | **Visitors and parents** | Guests on campus for enrollment or events can search and claim without joining a student group chat. |
| `FUTURE` | **Venue operators** | Malls, terminals, airports, hospitals, and event organizers that run their own lost and found desks. See [section H](#h--scalability-and-business-model). |

---

## F · Proposed Key Features or Functionalities

`PROPOSED KEY FEATURES OR FUNCTIONALITIES · 06 / 09`

**Key features**

```
┌─────────────────────────────┬─────────────────────────────┬─────────────────────────────┬─────────────────────────────┐
│ REPORTING                01 │ SEARCH                   02 │ TRUST                    03 │ PRIVACY                  04 │
│ Dual-mode reporting         │ Offline AI semantic search  │ Claim verification          │ Private in-app chat         │
│ • "I lost something"        │ • Plain-language queries    │ • Details not in the photo  │ • Opens on approval         │
│ • "I found something"       │ • Exact brands, room codes  │ • Receipts or proof photos  │ • No contacts exchanged     │
│ • Photos, building, floor   │ • Works without signal      │ • Approve or reject         │ • Handover spot on campus   │
├─────────────────────────────┴─────────────────────────────┼─────────────────────────────┼─────────────────────────────┤
│ MAP                                                    05 │ ALERTS                   06 │ MANAGEMENT               07 │
│ 3D campus map, divided by floor                           │ Notifications               │ Management dashboard        │
│ • Every building a 3D block, split into floors   ▱ 5F     │ • In-app bell, unread count │ • Responses received        │
│ • Tap to see items or tag a report               ▱ 4F     │ • Email on submit, approve, │ • Claims I submitted        │
│ • Color shows loss hotspots                      ▰ 3F ◄   │   reject                    │ • My reports, live status   │
├───────────────────────────────────────────────────────────┴─────────────────────────────┴─────────────────────────────┤
│ DESK                                                                                                               08 │
│ Security desk role · log surrendered items · check proof · release from a shared queue                                │
└───────────────────────────────────────────────────────────────────────────────────────────────────────────────────────┘
```

| # | Category | Feature | What it does | Where |
| :--- | :--- | :--- | :--- | :--- |
| `01` | `REPORTING` | **Dual-mode reporting** | One guided form for "I lost something" and "I found something": item, category, description, building and floor, time, and photos stored in secure cloud buckets. | `/report` |
| `02` | `SEARCH` | **Offline AI semantic search** | Plain-language queries matched by meaning, plus exact keywords for brands, room codes, and serial numbers (hybrid scoring). On-device embeddings via WebAssembly or WebGPU; no per-search API cost. | `/browse` |
| `03` | `TRUST` | **Claim verification** | Claimants state details not visible in the photo or upload receipts. The finder approves or rejects. Protects high-value electronics from false claims. | `/item/:id` |
| `04` | `PRIVACY` | **Private in-app chat** | Opens automatically when a claim is approved, so both sides arrange the handover without sharing contacts. | `/chat` |
| `05` | `MAP` | **3D campus map, divided by floor** | Every building is its own 3D block, split into floors. Tap one to see what was found there or to tag where a report happened. Color shows loss hotspots. | `/map` *(proposed)*, report form |
| `06` | `ALERTS` | **Notifications** | In-app bell with unread counts, plus email (EmailJS) when a claim is submitted, approved, or rejected. | header |
| `07` | `MANAGEMENT` | **Management dashboard** | Three tabs: responses received (claims on my reports), claims I submitted, and my reports with live status. | `/manage-dashboard` |
| `08` | `DESK` | **Security desk role** | Desk staff log surrendered items, check proof, and release items from a shared queue. Part of the P0 pilot. | `/desk` *(proposed)* |

---

## G · Proposed Technologies or Tools

`PROPOSED TECHNOLOGIES OR TOOLS · 07 / 09`

**Technologies and tools**

| `LAYER` | `TOOL` | `ROLE` |
| :--- | :--- | :--- |
| `FRONTEND` | **React 19 and Vite 7** | Fast single-page app with instant reloads during development. |
| `STYLING` | **Tailwind CSS 4 and Headless UI** | Accessible, mobile-first components with light and dark themes. Tokens come from [`DESIGN.md`](DESIGN.md). |
| `ICONS` | **Lucide React** | One consistent outline icon set. |
| `ROUTING` | **React Router 7** | Page routes with sign-in guards on protected screens. |
| `ON-DEVICE AI` | **Transformers.js with all-MiniLM-L6-v2** | Creates search embeddings in the browser through WebAssembly or WebGPU. |
| `LOCAL STORAGE` | **IndexedDB (Dexie.js)** | Keeps the catalog and its vectors on the device for offline search. |
| `3D MAP` | **MapLibre GL JS and GeoJSON** | Extrudes building footprints from OpenStreetMap into floors, with no paid map key. |
| `BACKEND` | **Supabase (PostgreSQL)** | Database, sign-in, real-time chat, row-level security, and photo storage. |
| `EMAIL` | **EmailJS** | Sends claim submitted, approved, and rejected emails. |
| `TESTING` | **Playwright** | End-to-end checks of browsing, sign-in, and reporting. |
| `DELIVERY` | **GitHub Actions and Vercel** | Builds and tests every change, then deploys the app. |

Every tool is open source or has a free tier, so a single-campus pilot can run without license costs. Light and dark themes share one set of tokens: matte white and matte black, with the proposal's found-tag orange ([Part II, section 2](#2-tokens-at-a-glance)).

---

## H · Scalability and Business Model

`SCALABILITY AND BUSINESS MODEL · 08 / 09`

**Start on one campus. Grow to every place people lose things.**

Losing things is not a campus problem. It is a people problem. Wherever crowds move, from malls to bus terminals, airports, hospitals, and events, someone runs a lost and found desk with a logbook and a box. CampusTrackr starts on campus because a campus is the best place to prove the model.

### H.1 · Why campus first

| `01` Dense, daily crowds | `02` Verified users | `03` A new cohort every year | `04` No working system today |
| :--- | :--- | :--- | :--- |
| Thousands of people in a few buildings means many reports and fast feedback. | School email accounts give every user a real identity, which makes claims safer. | Freshmen arrive each school year, and orientation week is a built-in launch moment. | Facebook groups and desk boxes are the bar to beat. |

### H.2 · Pilot site: BatStateU Alangilan

The pilot covers the Alangilan campus in Batangas City. Its building footprints already exist in OpenStreetMap: 17 structures, five of them named. Each building is split into floors so a report can say exactly where an item was found. The other 12 structures, including a six-storey building, will be named with help from the campus before launch.

| Building | Floors (from OSM) | Notes |
| :--- | :---: | :--- |
| CICS Building | 5 | College of Informatics and Computing Sciences |
| Albert Einstein Building (CEAFA) | 5 | Height tagged as 20 m |
| Student Service Center | 3 | Cashier, assessment, infirmary (1F); registrar (2F); CTI (3F) |
| Ralph G. Recto Building (RGR) | 3 | |
| Sparta Gymnasium | 1 | Basketball court |
| 12 unnamed structures | 1 to 6 | To be named with help from the campus before launch |

The interactive version runs inside the proposal HTML (section H.2) and in [`campus-map/`](campus-map/). Map details are in [section 13](#13-interactive-3d-campus-map).

### H.3 · Expansion roadmap

| Phase | Scope | Who pays | What the product adds |
| :--- | :--- | :--- | :--- |
| `P0 · NOW` **Alangilan pilot** | One campus, run with the security office and student council | Free pilot | Core app, 3D Alangilan map divided by floor, security desk role |
| `P1` **BatStateU system** | The other campuses, such as Pablo Borbon, Lipa, Malvar, and Nasugbu | The university, one subscription for all campuses | Multi-campus accounts, per-campus maps, central admin view |
| `P2` **Other universities** | State universities and colleges, and private schools | Each school, per campus | Self-service onboarding, school sign-in (SSO), map import from OpenStreetMap |
| `P3` **Public venues** | Malls, bus and rail terminals, airports, hospitals, and events | Venue operators | Staff intake mode, storage shelf tracking, guest claims without a school account |

### H.4 · Why it scales

| `COST` | `DATA` | `MAPS` | `REACH` |
| :--- | :--- | :--- | :--- |
| **AI runs on the user's device.** No per-search cloud fees, so costs do not climb with every query. | **One platform, many sites.** Multi-tenant Supabase with row-level security keeps each organization's data separate ([section 19.1](#191-database-normalization-and-integrity)). | **Maps from open data.** OpenStreetMap footprints give a new site a starting map instead of a blank model. | **No app store.** A PWA installs from a link or QR poster and updates for everyone at once. |

### H.5 · Business model

**Finders and owners never pay. Institutions do.**

CampusTrackr is business-to-business software as a service (SaaS). The people who lose and find things use it free, with no ads and no data sold. The organization that runs the lost and found desk pays, because CampusTrackr saves staff time, clears physical clutter, settles ownership disputes with proof, and shows where losses happen.

| `REVENUE 01` | `REVENUE 02` | `REVENUE 03` |
| :--- | :--- | :--- |
| **Site subscription.** A yearly fee per campus or venue, tiered by size and features. | **Setup and mapping.** A one-time fee to import and check the site's buildings and floors and train desk staff. | **Enterprise add-ons.** Single sign-on, analytics reports from the data warehouse ([section 15.2](#152-analytical-star-schema-data-warehouse)), API access, and custom branding. |

**Plans**

| Plan | Includes | Price |
| :--- | :--- | :--- |
| **Pilot** | One launch campus · all core features · direct support from the team | Free |
| **Campus** | One site · security desk roles · standard loss reports | Set after pilot |
| **Multi-campus** | Several campuses, one admin · search across campuses · school sign-in (SSO) | Set after pilot |
| **Venue** | Malls, terminals, hospitals · staff intake and shelf tracking · guest claims, service agreement | Set after pilot |

### H.6 · Business model canvas

| Block | Content |
| :--- | :--- |
| `KEY PARTNERS` | Campus security office, Office of Student Affairs, student council, OpenStreetMap community, Supabase and Vercel |
| `KEY ACTIVITIES` | Building and running the platform, mapping sites, onboarding desk staff |
| `KEY RESOURCES` | Offline AI search, 3D site maps, claim verification flow, the team |
| `VALUE PROPOSITION` | For people: get lost things back safely, for free. For institutions: one digital lost and found desk, fewer disputes, and data on where losses happen |
| `CUSTOMER RELATIONSHIPS` | Self-service for users. Onboarding and support for institutions |
| `CHANNELS` | Orientation week, student council pages, QR posters at desks and gates, school-to-school referrals |
| `CUSTOMER SEGMENTS` | Payers: universities first, then venues. Users: students, staff, and visitors |
| `COST STRUCTURE` | Hosting and database, email, development, and onboarding time. AI search adds no cloud cost |
| `REVENUE STREAMS` | Site subscriptions, setup and mapping fees, enterprise add-ons |

### H.7 · What the pilot will measure

No results exist yet. These are the metrics the pilot will collect:

| `01` Return rate | `02` Time to return | `03` Claim quality | `04` Adoption |
| :--- | :--- | :--- | :--- |
| Share of found-item reports that end with the item returned. | Time from the first report to the handover. | Approved versus rejected claims, and disputes raised. | Weekly active users and items logged by desk staff. |

### H.8 · Risks and how we handle them

| Risk | Mitigation |
| :--- | :--- |
| **Cold start:** few reports, few matches | Security desks log every surrendered item from day one, and the launch happens during orientation week. |
| **False claims** | Evidence-based verification. The finder or the desk approves each claim before release. |
| **Personal data** (Data Privacy Act of 2012, RA 10173) | Collect only what is needed, never show contact details publicly, ask for consent at sign-up, and delete resolved reports after a set period. |
| **Desk staff adoption** | A short intake form built for desk staff, and QR posters that send finders to the right desk. |

---

## ★ · Alignment with the Theme

`ALIGNMENT WITH THE THEME · BUILD THE WAY FORWARD · 09 / 09`

**Every lost thing deserves a way back.**

Building the way forward starts with the way back: a clear, safe path from the person who finds an item to the person who lost it.

| `THE WAY BACK` | `BUILT FOR REAL CONDITIONS` | `THE WAY FORWARD` |
| :--- | :--- | :--- |
| **Returned by proof, not luck.** Items reach their owners through verified claims and private chat instead of public posts and guesswork. | **Works where students are.** Offline search, a map divided by building and floor, and no exposed contact details. | **From one campus outward.** A model proven at Alangilan that grows to the BatStateU system, other schools, and public venues. |

**CampusTrackr turns the worst minute of someone's day into *a clear path home* for what they lost.**

<sub>CampusTrackr by git inet · CS Bootcamp 2026 Pre-Bootcamp Project Proposal · Map data © OpenStreetMap contributors (ODbL), retrieved October 2026</sub>

---

# Part II · UI/UX Design

The app keeps the proposal's motifs, type and orange; its surfaces moved from flat white-and-navy paper to a matte, soft-pressed style (decided 2026-11-28). [`DESIGN.md`](DESIGN.md) holds the normative tokens and component specs; this part explains how they apply to each screen. Items marked *(proposed)* extend the proposal into screens it did not draw.

## 1. Design Concept: The Way Back

The North Star comes from the Theme section: **every lost thing deserves a way back.** The interface draws that path.

- **Matte paper and graphite ink.** The calm materials of a lost and found desk: matte paper, graphite text, ruled tables, mono stamps, cards pressed softly out of the page.
- **One orange meaning.** Found-tag orange means *found, picked, or now*: a found item, the chosen floor, the current step, an unread message. It is never a plain button color.
- **Dashed means still on the way.** A dashed line is an open path (an unresolved report, an empty dropzone, a future phase). Solid means done.
- **Numbers everywhere.** Tickets (`A`, `02 / 09`), step counters (`Report · 03 / 04`), floor names (`3F`). They keep a stressed user oriented.
- **Calm under stress.** People open this app at the worst minute of their day. Plain words, big targets, one clear next step per screen.

## 2. Tokens at a Glance

| Role | Light | Dark *(proposed)* | Use | Contrast |
| :--- | :--- | :--- | :--- | :--- |
| `page` | `#EEF0F3` | `#1B1C1F` | Background and every raised or inset surface | |
| `tint` | `#E4E7EC` | `#232528` | Solid cards, incoming bubbles | |
| `tint-2` | `#D9DDE3` | `#2C2E32` | Thumbnails, deeper fills | |
| `ink` | `#1B1C1F` | `#EDEDEB` | Headings, primary buttons, edges of cards that need action | 14.9:1 / 14.5:1 |
| `text` | `#2E3238` | `#C9CACD` | Body copy | 11.3:1 / 10.4:1 |
| `muted` | `#575C64` | `#A0A3A9` | Secondary text, captions, table heads | 5.9:1 / 6.7:1 |
| `line` | `#D3D7DD` | `#2F3135` | Decorative rules only | n/a |
| `edge` *(proposed)* | `#7E848D` | `#6E727A` | Edges of fields, pickers, checkboxes | 3.3:1 / 3.5:1 |
| `focus` *(proposed)* | `#A8350A` | `#FF5B1F` | Focus edge | 5.8:1 / 5.5:1 |
| `accent` | `#FF5B1F` | `#FF5B1F` | Found, picked, now | 2.7:1 on the light page (large/fills only); 5.5:1 on charcoal |
| `accent-ink` | `#A8350A` | `#FF7A45` | Small orange text | 5.8:1 / 6.6:1 |
| `danger` *(proposed)* | `#B3222A` | `#FF8A80` | Form errors only, with icon and text | 5.8:1 / 7.5:1 |

**Type:** Archivo (variable, wide and heavy for headings) and IBM Plex Mono 500 (uppercase labels, counters, stamps). **Shape:** 9px buttons, 14px cards, 22px modals, pills for links and badges. **Depth:** soft; surfaces rest raised and sink inset when pressed, picked or holding input, under one top-left light (`DESIGN.md`, Elevation & Depth).

## 3. From Proposal to App: Signature Motifs

| Proposal motif | Where it lives in the app |
| :--- | :--- |
| **Found tag** (orange luggage tag with a string, cover) | Item details header (Category, Where, When, Status), the report review step, a small status tag on every item card. |
| **Ticket** (orange letter block + ink strip with counter) | Kicker above every page title: `Browse · 128 ITEMS`, `Report · 02 / 04`, `Claim · ITEM 0042`. |
| **Dashed step line** (Report → Match → Claim, last step orange) | The **Return Path** tracker on item, claim and chat screens: Reported → Claimed → Approved → Returned. |
| **Skewed floor slabs** (feature 05, map panel) | Floor picker in the report form and on the map; floor filter in Browse. |
| **Pill contents links** (cover) | Filter chips in Browse; quick links on Home. |
| **Search demo** (water bottle → vacuum tumbler) | Browse results show a "match reason" chip: `SAME MEANING`, `EXACT WORD`, `SAME BUILDING`. |
| **Problems list** (index, title, impact chip) | Dashboard claim rows: index, item, proof summary, status chip. |
| **Dot field** (cursor gravity behind the page) | Home hero only, with a fine pointer. Off on touch, off with reduced motion, sleeps when still. |
| **Isometric campus** (cover figure) | Home hero and empty states ("Nothing found on this floor yet"). |
| **Dark Theme section** | The dark theme palette, and inverse blocks such as "The need" and toasts. |

## 4. Screens

Each screen has one `h1` (Page Title) and at most one primary ink button. A ticket sits above the title only when it carries data the title doesn't (a count, a step, a status, a place). Layout is mobile first; the desktop notes say what changes at 1000px and up.

### 4.1 Home · `/home`

- **Purpose:** explain the app in ten seconds and send people to the right action.
- **Layout:** the proposal cover. Mono top rule (`BATSTATEU ALANGILAN · CAMPUSTRACKR`), the wordmark Campus**Trackr**, the pitch with the highlighter mark, two actions: **I lost something** (primary) and **I found something** (secondary). Isometric campus figure beside the pitch on desktop, below it on mobile. Then the three steps with the dashed line, the search example, and the four pillars.
- **Live numbers:** show real counts only (items returned this term). Hide the line when the count is zero. Never show placeholder statistics.
- **In the app *(proposed)*:** the welcome screen at launch until the student has left it by one of its two actions, then from the header wordmark on the tabs and from Account (**About CampusTrackr**). Top rule `BATSTATEU ALANGILAN · CAMPUSTRACKR`, the wordmark, the pitch with the highlighter mark, **I lost something** (Browse filtered to Found: search first, with **Report it lost** on hand) and **I found something** (a found report on step 2, signing in first), then the three steps on a dashed line. **I lost something** marks the welcome as seen on this phone; **I found something** does once the student is signed in, so someone who stops at sign-in sees it again next launch. The isometric figure, dot field, search demo, pillars and live numbers are left for later; the public can't count returned items yet, so the live line stays hidden.

### 4.2 Browse · `/` and `/browse`

- **Purpose:** find my item, fast, even offline.
- **Layout:** ticket `BROWSE · {n} ITEMS`, the search field (full width, 16px radius, ink edge), then filter chips: Lost / Found, category, building, floor. Results as item cards in a 1 / 2 / 3-column grid, each with a status tag, building and floor in mono, relative time, and a match reason chip when a search is active. Pagination shows `01 / 12` in tabular mono.
- **States:** skeleton cards while loading; an empty state with a next step; an offline banner when searching saved items.
- **In the app *(proposed)*:** results are one scrolling list instead of pages, each report a compact row (thumbnail, tag, name, place, time). Pull down to reload. Floor slabs appear once a building with more than one floor is picked. While the Found filter is on, **Report it lost** also sits above the results. An empty search offers **Report it lost** (or **Report it found** while the Lost filter is on), carrying the search words into the report.
- **Offline (A9):** every load keeps a copy of the open reports on the phone. With no answer from the server (airplane mode, a dead zone, Wi-Fi without internet; after 10 s), Browse shows that copy under the offline banner ("Searching items saved on this phone, last updated 9:42 AM."), and search, filters and meaning work on it. A report tapped offline opens from the copy. Photos aren't saved, so offline cards show the category placeholder. When the network returns, the fresh reports replace the copy and the banner leaves.

### 4.3 Item details · `/item/:id`

- **Purpose:** decide "is this mine?" and act.
- **Layout:** ticket `FOUND · CICS · 3F`, page title (item name), photo (4:3, inside outline), the **found tag** with Category, Where, When, Status. Then the **Return Path** and the description. On desktop the photo and tag sit side by side (7fr / 5fr).
- **Actions:** **Claim this item** (primary) for signed-in visitors; **Sign in to claim** for guests; **View claims** for the reporter. A small map shows the building with the floor in orange *(proposed)*.
- **Privacy:** no name, email or phone of the reporter is ever shown. "Reported by a verified student" is the most this page says.
- **In the app *(proposed)*:** tap the photo to open it full screen with pinch zoom. **Share** sends the item name and place as plain text (a link comes once the project has a domain). **Possible matches** lists up to 3 open reports of the other kind (lost for a found item, found for a lost one) that share words with this one, same category first, each with its match reason.

### 4.4 Report wizard · `/report` (protected)

Four steps, one per screen on mobile, with the ticket counting `REPORT · 01 / 04`:

1. **Type:** two large cards, **I lost something** / **I found something**.
2. **What:** item name, category chips, description ("Color, brand, stickers, marks"), photos in the dashed dropzone (turns solid when filled). For found items, a reminder: *"Leave out one detail only the owner would know. You'll use it to check claims."*
3. **Where and when:** pick a building from a list or the map, then a floor with the floor picker; date and time with sensible defaults ("Today, around now").
4. **Review:** the report shown as a found tag. **Submit report** (primary).

After submit: a toast, the new item's page, and a **Possible matches** panel when the keyword or semantic engine finds candidates. Entered values persist when going back (WCAG 3.3.7) and as an offline draft.

*In the app (proposed):* Report is a tab, so a half-filled report survives a look at Browse. Up to 3 photos, compressed to WebP on the phone, with their location data removed. Guests who tap Report sign in first and come back to the form. **Report it lost** (on an empty search or a found report) and **Report it found** (on a lost report) always open the form at step 2 with the words already in the name. A form opened by one of these opens over the screen it was tapped on, so Back from step 2 returns there (a search keeps its words); leaving it with nothing added puts the Report tab back on step 1. If that would overwrite an unfinished report, a sheet asks first: **Replace** or **Keep**. The map's **Report here** asks the same way. A shortcut tapped while a report is still sending waits: once it is sent, the form shows step 2 with the new words instead of opening the filed report; if sending fails, the unsent report stays and the shortcut is dropped. After submit, Back from the new report returns to where the report was started: the tab the student came from (Browse by default), or the item screen or Home. Over an item screen or Home the form opens on top of it, and Back at the step it opened on returns there. The Report tab then shows step 1 again.

*Offline (A9):* a report that gets no answer from the server (after 15 s) waits on the phone with its photos, and the form starts fresh with the toast "Saved on this phone. It sends when you're back online." It goes out when the connection returns, at the next start, or when its account signs in again, with a toast ("Your saved report was sent."). While offline the form shows the banner "Your report saves on this phone and sends when you're back online.", and step 1 shows how many reports wait *(proposed)*. The phone picks each report's id, so a report whose answer was lost and is sent again is filed once *(proposed)*. A half-filled form isn't kept across a restart; only submitted reports wait.

### 4.5 Claim modal · on `/item/:id` (protected)

- **Fields:** "Describe something not visible in the photo" (required textarea, e.g. a scratch, a sticker on the back, the lock screen), optional proof photo or receipt.
- **Privacy note:** *"The finder sees your proof. Your contact details stay hidden."*
- **After submit:** the Return Path moves to **Claimed**, and a toast confirms that the finder was notified.
- Focus is trapped while open; Escape or **Cancel** returns focus to **Claim this item**.
- **In the app:** a bottom sheet. One claim at a time: while a claim waits, others see "Someone has claimed this item" and can't claim; a rejection reopens the item, and the claimant sees the finder's reason and can try again. The claimant's item screen moves its Return Path to Claimed, then Approved.

### 4.6 Management dashboard · `/manage-dashboard` (protected)

- **Tabs:** segmented control with a sliding pill: **Responses received**, **My claims**, **My reports**, each with a tabular count.
- **Claim rows:** index `01`, item thumbnail and name, proof text and proof photo, status chip, then **Approve claim** (primary) or **Reject** (secondary; asks for an optional reason that goes in the email).
- **My reports:** each row shows its Return Path in compact form and a **Mark as returned** action once a chat exists.
- **In the app:** the bottom bar calls this tab **Activity**, since it holds reports as well as claims. On first open it shows **Responses** if a claim waits for your decision, otherwise **My claims** if you have any, otherwise **Responses**; with neither, it picks again once there is something. After that it keeps your pick while the app runs, except that tapping a claim on your report (and **View claims** on your own item) goes to **Responses**.
- **In the app:** approved claim cards under **Responses** and **My claims**, and the item screen, show **Mark as returned** to the finder and the owner, then the waiting text with **Undo**. **My reports** has no return action of its own.

### 4.7 Chat · `/chat` (protected)

- **Layout:** conversation list (item name, small status tag, last message, time) and the thread. On mobile, list and thread are separate screens that slide side by side.
- **Thread header:** item name, compact Return Path, **Mark as returned** (both sides; the report closes when both have confirmed).
- **Handover helpers** *(proposed)*: suggested meeting points as chips (Library guard desk, CICS lobby, Student Service Center).
- **Bubbles:** own in ink, other in tint; timestamps in muted mono. New messages are announced through a polite `role="log"` region.
- **In the app *(proposed)*:** the Chat tab lists one chat per approved claim (item, Approved or Returned, the last message); the thread at `/chat/:id` covers the bottom bar, and its id is the claim's. The two people are "the finder" and "the owner" to each other, never names. The thread header shows `STEP 03 / 04 · APPROVED` instead of the full Return Path, with **View report**, and **Mark as returned** for both (a confirm sheet). After the first confirmation the stamp reads `STEP 04 / 05 · OWNER TO CONFIRM` (or `FINDER`; `YOU TO CONFIRM` for the person still to confirm), and the person who confirmed sees "Waiting for the owner to confirm" (or "the finder") with an **Undo** button under it. Each side that has confirmed also has a line among the messages, at its time: "You marked this returned · Nov 26, 2:14 PM" or "The owner marked this returned · …"; **Undo** removes the line, on both phones. The second one closes the report: "Returned. This report is now closed." A meeting-point chip writes "Can we meet at the CICS lobby?" into the message without sending it. Claim rows on the Activity tab and the item screen offer **Open chat** once a claim is approved, with the same **Mark as returned** and **Undo** as the thread. The owner's confirm sheet lists their own open lost reports, all unticked; ticked ones close when both have confirmed. The chat stays open after the return; there are no read receipts or message notifications yet. Swiping a chat row left or right hides that chat from this student's list only, with the toast "Chat hidden." and **Undo**; screen readers get a "Hide chat" action instead of the gesture. It comes back when a message newer than the hide time arrives. The other person's list, the messages and the handover record don't change.

### 4.8 Sign in and register · `/auth`

- Tabs **Sign in** / **Create account**. School email preferred. Password managers and paste allowed (WCAG 3.3.8).
- Registration includes a consent checkbox that links to the privacy notice (RA 10173). Errors are specific: *"That email already has an account. Sign in instead?"*

### 4.9 Account · `/account` (protected)

- Profile card with avatar upload (photo outline applies), activity stats in tabular numbers (reports filed, items returned, claims made), and a theme setting *(proposed: System / Light / Dark)*.
- **In the app *(proposed)*:** the header's account icon opens it (Sign out moved here). The profile card shows the photo or initials, the name and the email, marked "Only you see this"; tapping the photo takes or picks a new one (512px WebP, private `avatars` bucket). "Items returned" counts both ways home: your found reports marked returned and the items you got back. A lost report closed with a return isn't counted a second time. The theme choice is kept on the phone and works without the network. The name can't be edited yet.

- **Delete account (A11, *proposed*: required by Google Play and RA 10173):** a text button under **Sign out** opens a sheet ("Delete your account?": profile, reports, claims, chats and photos are deleted, waiting claims are withdrawn, it can't be undone) with **Delete my account**. The `delete-account` Edge Function removes the files, then the auth user; the app clears the reports waiting on the phone, signs out and goes to Browse with the toast "Your account is deleted.", with nothing left to go Back to. Desk and admin accounts are told the campus security office closes them. Desk staff also get **Open the security desk** here.

### 4.10 Forgot and reset password · `/forgot-password`, `/reset-password`

- One field per screen, ticket `ACCOUNT · RESET`, a clear success message that does not reveal whether an email has an account.

### 4.11 Campus map · `/map` *(proposed route)*

- The proposal's H.2 map as a full screen. A panel (left on desktop, bottom sheet on mobile) lists buildings with floor pips; picking one shows its name, floors and the floor picker, then **View items here** and **Report here**.
- Picking floor N hides the floors above it. Building color tints by active reports (hotspot), and the panel states the count in words.
- Keyboard and screen-reader users use the building list; the map canvas is a supplement, not the only path.
- **In the app *(proposed)*:** Map is the second tab, under the same header as the other tabs (wordmark, bell, account). The 3D campus fills the rest of the screen (inline style with a background only, so no tile server and no network); the panel is a bottom sheet with the 17 buildings (floor pips, open reports as a two-digit count), and a picked building shows its kicker, name, floors and **FloorPicker** with counts. Tapping a slab on the map picks that building and floor. **View items here** opens Browse filtered to the building and floor (`/browse?building=&floor=`); **Report here** opens the report form with the place filled in. The report wizard's step 3 has **Pick on the map**, the same screen as a picker (no header) with **Use this place** pinned under the panel, so it never scrolls out of view. There are no text labels on the map (a glyph server would need the network); the panel names everything. The OpenStreetMap credit sits on the map, where the panel can never cover it, and under the building. Switching tabs closes the keyboard. In dark mode the ground, site and roads take the dark page, tint and line colors; the building pastels stay.

### 4.12 Security desk queue · `/desk` *(proposed, desk role)*

- **Intake:** a short form for surrendered items (photo, category, building, floor, shelf or box number).
- **Queue:** a table with mono headers (`ITEM`, `WHERE`, `SHELF`, `CLAIMS`, `STATUS`), filters by status, and a release step that shows the proof and records who released the item.
- **In the app (A10):** staff open it from Account. A ticket counts the items on the shelves. **Log a surrendered item** opens a one-page intake (name, category, description, photos, where it was found, shelf or box), which files a found report from the desk account and records the shelf; trying again after a failure files it once. The queue has three tabs, On shelf / To release / Released, and each item is a stacked row (the table under 680px): the shelf, the status in words (`ON SHELF`, `CLAIM TO CHECK`, `TO RELEASE`, `RELEASED`), the item and place, then the proof with **Approve claim** / **Reject**, or **Release to owner**, which asks the desk to check a detail from the proof before the handover and records who released it. Anyone else who opens `/desk` reads "This page is for the security desk."; the database gives them nothing either. Claims on desk items also reach the logging account's Activity tab, and approving one opens the usual handover chat with that account.

### 4.13 Header and notifications

- Header: small wordmark, nav, bell with an orange unread badge (tabular count, hidden at zero), account menu. Under 680px, a bottom bar with Browse, Map, Report, Activity, Chat (44px targets, labels under icons).
- Bell dropdown: newest first, unread rows marked with a 3px orange left bar and the word "New".
- **In the app:** the bell sits in the header of Browse and Activity for signed-in people and opens a bottom sheet; opening it marks everything read. A claim on your report opens the Activity tab on **Responses**; a reply to your claim opens the item. New notifications arrive through Realtime.

## 5. Flows and States

### 5.1 Item status

```mermaid
stateDiagram-v2
    [*] --> active: report filed
    active --> pending_claim: claim submitted
    pending_claim --> active: claim rejected
    pending_claim --> resolved: claim approved and handover done
    active --> archived: unresolved after the term limit (proposed)
    resolved --> [*]
    archived --> [*]
```

### 5.2 Claim status

```mermaid
stateDiagram-v2
    [*] --> pending: proof submitted
    pending --> approved: finder or desk approves
    pending --> rejected: finder or desk rejects
    approved --> [*]: chat opens
    rejected --> [*]: claimant notified
```

### 5.3 Return Path labels

| Step | Shown when | Database state |
| :--- | :--- | :--- |
| `1` Reported | The report exists | `items.status = active` |
| `2` Claimed | A claim is waiting | `claims.status = pending` |
| `3` Approved | Proof accepted, chat open | `claims.status = approved` |
| `4` Returned | Both sides confirmed (orange) | `items.status = resolved` |

While only one side has confirmed, step 3 stays current and its label changes from Approved to "Owner to confirm" or "Finder to confirm", whoever still has to, or "You to confirm" for that person (`conversations.finder_confirmed_at` / `owner_confirmed_at`, one of them set). The status row then reads "Waiting for the owner (or finder) to confirm", or "Waiting for you to confirm": nobody is told to wait for their own role. The count stays at 4 steps throughout.

The item screen's status row reads the same step, from the report's status and the claim this person can see: "Waiting for its owner" or "Still missing" (1), "Claim pending" (2), "Claim approved" (3), "Returned" (4). An archived report reads "Archived". Students who can't see the claim stay on step 2 until the item is returned. Cards say the same words: the chips on My claims and Responses (a rejection stays "Not approved") and on My reports. Item cards show no chip while a report is open and unclaimed; Browse and Possible matches don't read claims, so they say "Claim pending" until the item is returned.

### 5.4 Report wizard

```mermaid
flowchart LR
    T["01 Type<br/>Lost or Found"] --> W["02 What<br/>name, category, photos"]
    W --> L["03 Where and when<br/>building, floor, time"]
    L --> R["04 Review<br/>found tag preview"]
    R -->|Submit report| S["Item page<br/>plus possible matches"]
    R -.->|Back keeps values| L
```

## 6. Motion

Slow to arrive, quick to leave, and never the only signal. Durations follow the transitions.dev scale; the house curve is the proposal's `--ease: cubic-bezier(.22,.8,.24,1)`.

| Interaction | Duration | Easing | Detail |
| :--- | :--- | :--- | :--- |
| Button press | instant | n/a | `scale(0.96)` on `:active`, transform only |
| Hover fills, chip and link states | 150ms | `--ease` | color and border-color only |
| Tabs pill slide | 250ms | `--ease` | transform and width |
| Modal open / close | 250ms / 150ms | `--ease` | scale 0.96 ↔ 1 with fade |
| Toast in / out | 400ms / 350ms | `--ease` | rise 8px with fade |
| Badge appear | 500ms | `cubic-bezier(0.34, 1.36, 0.64, 1)` | small pop when the count goes from 0 |
| List ↔ thread (mobile chat) | 250ms | `--ease` | side-by-side slide, 8px |
| Skeleton pulse | loop | linear | replaced by content with a 400ms cross-fade |
| Section reveal (Home only) | 800ms | `--ease` | rise 16px with fade, once |
| Map fly to building | 900ms | MapLibre default | 0ms under reduced motion |
| Dot field (Home only) | rAF | spring | eases in about 0.6s and out about 0.9s, sleeps when still |

Work screens (Browse, Report, Dashboard, Chat) get no scroll reveals. Under `prefers-reduced-motion: reduce`, reveals, the dot field, the caret blink and map flights are off, and every final state shows at once.

## 7. Accessibility

Target: WCAG 2.2 AA on every screen, both themes.

| Area | Rule |
| :--- | :--- |
| **Contrast** | Text pairs in [section 2](#2-tokens-at-a-glance) are 4.5:1 or more. Found-tag orange on white is used only for fills and large type. Control edges are ink (3:1 or more). |
| **Focus** | Visible on every control: 2px orange outline, 3px offset. Focus order follows reading order. |
| **Target size** | 24×24px minimum (2.5.8); 44×44px on touch, including floor buttons and the bottom bar. |
| **Keyboard** | Every action works without a pointer. The map has a building list and floor buttons as its keyboard path; Escape clears the selection. Modals trap focus and return it to the trigger. |
| **Dragging** | Map rotate and tilt have button alternatives (navigation control); dropzones also open a file picker (2.5.7). |
| **Color alone** | Status is always written: "Found", "Lost", "3rd floor", "Approved". Return Path steps carry labels. |
| **Live regions** | Toasts and notifications: polite. Chat: `role="log"`. Form errors: summary at the top plus `aria-describedby` on each field. |
| **Forms** | Labels above fields, helper text below, specific error text, values kept on error (3.3.1, 3.3.3, 3.3.7). Paste and password managers allowed (3.3.8). |
| **Images** | Item photos use the item name and description as alt text; proof photos say "Proof photo from the claimant". Decorative figures are `aria-hidden`. |
| **Reflow and zoom** | No horizontal scroll at 320px; usable at 200% text zoom. |
| **Language** | `lang="en"` (locale `en_PH`); a Filipino copy pass is an open item. |

## 8. UX Writing

Plain, short, calm. Sentence case. Verbs on buttons. Digits for numbers. No exclamation marks. Talk to the user as "you".

| Moment | Copy |
| :--- | :--- |
| Primary actions | **I lost something** · **I found something** · **Claim this item** · **Approve claim** · **Reject** · **Mark as returned** · **View items here** · **Report here** |
| Bottom bar tab for claims and reports | **Activity** |
| Search placeholder | "Describe it: color, brand, place" (one line at 360dp) |
| Empty search | "Nothing matches yet. Try other words, or report it lost so the finder can find you." (filters but no words: "Try other filters, or …") |
| Empty Found or Lost list, nothing searched | "No found reports yet." / "No lost reports yet." with "Check back later, or report it lost so the finder can find you." (Lost: "… report it found so the owner can find it.") |
| Empty floor (map) | "Nothing found on the 3rd floor yet." |
| Report filed | "Report filed." |
| Account deleted | "Your account is deleted." |
| Delete account failed | "Couldn't delete the account. Try again later." · with no connection: "Couldn't delete the account. Check your connection and try again." |
| Account stats, screen reader | "1 report filed" · "2 reports filed" · "1 item returned" · "1 claim made" |
| Return path, one side confirmed | "Step 03 / 04 · Owner to confirm" (or "Finder to confirm"; "You to confirm" for the person who still has to) |
| Claim privacy note | "The finder sees your proof. Your contact details stay hidden." |
| Claim sent | "Claim sent. We'll tell you when the finder replies." |
| Approved | "Claim approved. A private chat is open to plan the handover." |
| Returned | "Returned. This report is now closed." |
| Confirm sheet | "Do this once you have it back. The report closes when the finder confirms too." (the finder reads "once the owner has it back … when the owner confirms too") |
| Confirm sheet, owner's lost reports | "Close your lost reports too" · "Ticked reports close when the return is complete." · "Couldn't load your lost reports. You can still mark this as returned." |
| One side confirmed | "Confirmed. Waiting for the owner to confirm." (toast) · "Waiting for the owner to confirm" with **Undo** · "Waiting for you to confirm" (to the other side) |
| Chat line, return | "You marked this returned · {time}" · "The owner marked this returned · {time}" (or "The finder") |
| Undo failed | "Couldn't undo that. Check your connection and try again." |
| Bell, empty | "Nothing yet. You'll hear here when someone claims your report, the finder replies to your claim, or a return is confirmed." |
| Bell, return | "The finder confirmed the return of {item}. Confirm it too." (or "The owner") · "Both sides confirmed the return of {item}." |
| Chat hidden | "Chat hidden." (toast) with **Undo** · behind a swiped row: "Hide" · screen reader action: "Hide chat" |
| Every chat hidden | "No chats in your list." · "A hidden chat comes back when a new message arrives." |
| Hide failed | "Couldn't hide that chat. Check your connection and try again." |
| Unfinished report | "Replace your unfinished report?" · "Replace starts a new one and clears what you typed. Keep goes back to it." · **Replace** · **Keep** |
| Offline | "Offline. Searching items saved on this phone, last updated 9:42 AM." |
| Field error | "Add a detail that isn't in the photo, like a mark or a sticker." |
| Pricing | "Set after pilot" (never invent prices, counts or testimonials) |

## 9. Offline, Empty, Error and Privacy States

- **Offline:** an ink banner under the header (`OFFLINE` stamp plus plain text). Search runs on saved items and vectors. New reports save as drafts and send when the connection returns, with a toast when they do. *In the app (A9):* the banner shows on Browse and Report and is read out when it appears; the copy of the open reports and the waiting reports live in SQLite on the phone (section 15.1, "On the phone"). Claims, the dashboard, chat and Account still need a connection and say so ("Check your connection and try again.").
- **Loading:** skeleton cards in deep tint; never a full-screen spinner on Browse.
- **Empty:** the isometric campus or a single tag illustration, one sentence, one next step.
- **Errors:** say what happened and what to do next, keep the user's input, and offer **Try again**.
- **Privacy in the UI:** contact details are never shown in public views, item cards or chat headers. Proof text and proof photos are visible only to the finder and desk staff. Chat opens only after approval. Resolved reports are removed after a set period (open item: length of that period).

---

# Part III · System Documentation

## 10. System Architecture

```
┌────────────────────────────────────────────────────────────────────────┐
│                        PRESENTATION LAYER (Android)                    │
│  Kotlin  │  Jetpack Compose  │  navigation-compose  │  Lucide icons    │
│  DESIGN.md tokens (AppColors, AppType)  │  Archivo + IBM Plex Mono     │
└──────────────────────────────────┬─────────────────────────────────────┘
                                   │
┌──────────────────────────────────▼─────────────────────────────────────┐
│                       CLIENT LOGIC & AI RUNTIME                        │
│  AuthController  │  keyword matching (lexical engine, A2)              │
│  ONNX Runtime (on-device embeddings, A8)  │  SQLite cache (A8, A9)     │
└──────────────────────────────────┬─────────────────────────────────────┘
                                   │
                  ┌────────────────┴────────────────┐
                  ▼                                 ▼
┌───────────────────────────────────┐    ┌───────────────────────────────┐
│       SUPABASE BaaS PLATFORM      │    │     EXTERNAL COMMUNICATIONS   │
│ • PostgreSQL (Relational DB)      │    │ • EmailJS Transactional API   │
│ • Supabase Auth (JWT & Sessions)  │    │   - Claim Submitted Notice    │
│ • Supabase Storage (S3-compatible)│    │   - Claim Approved Notice     │
│ • Supabase Realtime (WebSockets)  │    │   - Claim Rejected (proposed) │
└───────────────────────────────────┘    └───────────────────────────────┘
```

---

## 11. Operational Lifecycle

```mermaid
sequenceDiagram
    autonumber
    actor Finder as Student A (Finder)
    actor Loser as Student B (Owner)
    participant UI as CampusTrackr App
    participant DB as Supabase PostgreSQL
    participant Storage as Supabase Storage
    participant Email as EmailJS Service

    Finder->>UI: Reports Found Item (Photo + Description + Building + Floor)
    UI->>Storage: Uploads item image to /item-photos/{userId}/
    UI->>DB: Inserts row into "items" table (status: active)
    UI->>UI: Runs keyword matching against existing "lost" reports

    Loser->>UI: Browses catalog or searches for lost item
    Loser->>UI: Clicks "Claim this item", submits proof details & photo
    UI->>DB: Inserts claim into "claims" table (status: pending)
    UI->>DB: Inserts alert into "notifications" table
    UI->>Email: Triggers "Claim Submitted" email to Finder

    Finder->>UI: Opens /manage-dashboard -> "Responses received"
    Finder->>UI: Checks the proof and clicks "Approve claim"
    UI->>DB: Updates claim status to "approved"
    UI->>DB: Creates record in "conversations" linking both users
    UI->>Email: Triggers "Claim Approved" email to Owner

    Finder->>UI: Opens /chat to agree on a handover point
    Loser->>UI: Responds in /chat (real-time messaging)
    Note over Finder,Loser: Physical handover completed on campus
    Finder->>UI: Taps "Mark as returned"
    UI->>DB: confirm_return: one side, the owner is told
    Loser->>UI: Taps "Mark as returned"
    UI->>DB: confirm_return: both sides, status "resolved" (hidden from active Browse)
```

---

## 12. On-Device AI Semantic Search

```
┌──────────────────────────────────────────────────────────────────────────────────┐
│                     HYBRID SEARCH PIPELINE (ON THE DEVICE)                       │
│                                                                                  │
│   User input: "Lost black hydro flask with sticker near Library 2nd floor"       │
│                                      │                                           │
│                 ┌────────────────────┴────────────────────┐                      │
│                 ▼                                         ▼                      │
│        [LEXICAL BM25 MATCHER]                    [DENSE SEMANTIC AI]             │
│    Tokenize, stem, stopwords               ONNX Runtime (all-MiniLM-L6-v2)       │
│    Exact names, room codes, serials        384-dimensional query embedding       │
│                 │                                         │                      │
│                 └────────────────────┬────────────────────┘                      │
│                                      ▼                                           │
│                    [RECIPROCAL RANK FUSION (RRF)]                                │
│                    Weighted hybrid ranking                                       │
│                                      │                                           │
│                                      ▼                                           │
│                 [LOCAL SQLITE STORAGE ON THE PHONE]                              │
│                 • Results computed on the device, no network round trip          │
│                 • Works offline once model and catalog are cached                │
│                 • No external AI API, so no per-search cost                      │
│                 • Speed to be measured in the pilot                              │
└──────────────────────────────────────────────────────────────────────────────────┘
```

**Why on-device semantic search?** Keyword matching fails when people describe the same thing in different words: a search for *"water bottle"* misses an item reported as *"vacuum tumbler"*. And campuses have dead zones where cloud APIs cannot be reached.

Running an embedding model on the phone with **ONNX Runtime** and comparing it against vectors stored in **SQLite** gives three things (A8; a spike in A2 measures load time, embed time and app size first):

1. **Natural language.** People describe items the way they think of them: color, brand, marks, location.
2. **Privacy and no network wait.** The query is processed on the user's device; nothing is sent to a third-party AI provider.
3. **Offline use.** The model ships inside the app and the catalog vectors are stored on the phone, so search keeps working without a connection.

The match reason shown in the UI ([section 3](#3-from-proposal-to-app-signature-motifs)) comes from this pipeline: a high semantic score with no shared tokens shows `SAME MEANING`; a BM25 hit on a token shows `EXACT WORD`.

**In the app (A8):**

- **Model:** `sentence-transformers/all-MiniLM-L6-v2`, the int8 ONNX file made for ARM64 CPUs (23 MB, `android/app/src/main/assets/models/`, Apache 2.0, see `NOTICE.txt`), run through `onnxruntime-android` (ONNX Runtime 1.28). Inputs are `input_ids`, `attention_mask` and `token_type_ids` (int64); the output `last_hidden_state` is mean-pooled and scaled to length 1, as the model's sentence-transformers configuration does.
- **Tokenizer:** BERT WordPiece in Kotlin (`data/WordPiece.kt`, uncased, accents stripped, punctuation split, 256 tokens at most). `WordPieceTest.kt` checks it against ids from Hugging Face's `BertWordPieceTokenizer` on the same vocabulary (`app/src/test/resources/wordpiece.json`).
- **Vectors:** each open report is read once as "name. description" and stored in SQLite (`SQLiteOpenHelper`, one file per model) with the exact text it came from. A report whose words change is read again; the rest come back from the file at launch.
- **Ranking:** three rankings are fused with RRF (k = 60). Words use BM25 (k1 1.2, b 0.75) over the same folded words as before. Meaning keeps reports at a cosine of 0.28 or more; on the demo reports, "water bottle" scores 0.36 for the vacuum tumbler and 0.26 for a backpack *(threshold tuned on 13 sample reports; retune on pilot data)*. The third is a building the query names, by abbreviation or full name. Each result shows one reason: `EXACT WORD · …` when it shares words, else `SAME MEANING`, else `SAME BUILDING · CICS`.
- **When it loads:** after Browse's first frame, as an idle task, never on the start-up path. The query is read 250 ms after typing stops. Until the model is ready, or if it can't load, search runs on words and buildings alone. Possible matches on the item screen still use keywords.
- **Measured on this PC (Python, onnxruntime 1.31, the same model and ids):** "water bottle" ranks the green water bottle first (0.68) and the vacuum tumbler second (0.36). The load and embed times on a real mid-range Android, and the done-when check on a phone, are still to do (CLAUDE.md, section 11).
- **App size (measured on the Flutter build; re-measure the Kotlin APKs):** search adds about 52 MB per phone (the full ONNX Runtime library, 28.6 MB on arm64, and the 23 MB model); the arm64 install is about 84 MB, over the 40 MB target. Options are in CLAUDE.md, section 11.

---

## 13. Interactive 3D Campus Map

```
                  ┌──────────────────────┐
                 /                      /│
                /   CICS BUILDING      / │  ◄── Extruded 3D footprint, split into floors
               /   (5 active items)   /  │
              ├──────────────────────┤   │
              │                      │   │
              │   [View items here]  │   │  ◄── Building panel
              │   [Report here]      │  /
              └──────────────────────┘ /
               ────────────────────────
                  Campus base map
```

**Capabilities**

1. **Building extrusion.** Buildings are raised 3D shapes drawn by **MapLibre** (`org.maplibre.gl:android-sdk`, A7) from GeoJSON footprint polygons.
2. **Building-level filtering.** Picking a building shows only the items reported there.
3. **One-tap location tagging.** In the report form, users pick the building and floor on the map, which sets standard location IDs.
4. **Hotspot coloring.** Buildings shift color with their number of active reports, showing where losses happen most. The count is also written in the panel.
5. **Floor division.** Each building is split into stacked floor slabs, so a report is tagged as *(site, building, floor)*, for example *CICS Building, 3rd floor*. Picking a floor hides the floors above it so lower floors stay reachable.

**Pilot map data (BatStateU Alangilan)**

- **In the proposal:** the same map runs offline inside [`CampusTrackr_Proposal.html`](CampusTrackr_Proposal.html), section H.2 (library and data inlined).
- **Data:** [`campus-map/batstateu-alangilan.geojson`](campus-map/batstateu-alangilan.geojson), the single source of buildings and floors for the app and the database seed. The browser prototype that drew it (`campus-map/index.html`) is retired with the web app and kept at git tag `web-m2`; A7 rebuilds the map in the app.
- **Source:** OpenStreetMap campus boundary (way `489736729`) and the 17 building footprints inside it. Data © OpenStreetMap contributors, ODbL; attribution must stay visible on every map.
- **Heights:** the OSM `height` tag when present, otherwise `building:levels × 3.5 m`; buildings with no level count are drawn as one floor. Heights are approximate.
- **Unnamed buildings:** carry a visible placeholder name (`Building NN (name needed)`) and `name_verified: false` until the campus confirms them.
- **Refresh query (Overpass):**
  ```
  [out:json];way(489736729)->.c;.c out geom;
  .c map_to_area->.a;way["building"](area.a);out geom tags;
  ```

---

## 14. Application Routing and Page Index

Screens are `@Serializable` routes (`navigation/Routes.kt`) in a `navigation-compose` `NavHost` (`CampusTrackrApp.kt`); the five tabs live in a persistent `TabsShell`. The paths below are the proposal's routes, kept as the names of those screens. UX notes for each screen are in [section 4](#4-screens).

| Path | Screen (`ui/screens/`) | Guard | Purpose |
| :--- | :--- | :--- | :--- |
| `/` | `BrowseScreen.kt` | Public | Default screen; searchable directory of all active items (placeholder until A2). |
| `/browse` | `BrowseScreen.kt` | Public | Item directory with search, filters and item cards. |
| `/home` | `HomeScreen.kt` (A6) | Public | Welcome explaining the report, match, claim and return flow; shown at launch until used, then opened from the header wordmark *(proposed)*. |
| `/item/:id` | `ItemScreen.kt` (A2) | Public (claiming requires sign-in) | Item photos, description, location, Return Path and the claim sheet. |
| `/auth` | `AuthScreen.kt` | Public | Sign in, or create an account with consent and confirm it with a 6-digit email code. |
| `/forgot-password` | `ForgotPasswordScreen.kt` | Public | Email, then the 6-digit code and a new password on one screen *(proposed: replaces the web's emailed link and `/reset-password`)*. |
| `/report` | `ReportScreen.kt` (A3) | **Protected** | Four-step report wizard ("I lost something" / "I found something"). |
| `/account` | `AccountScreen.kt` (A6) | **Protected** | Profile, avatar, activity statistics, theme setting. |
| `/manage-dashboard` | `DashboardScreen.kt` (A4) | **Protected** | Three tabs for incoming claims, submitted claims, and filed reports. |
| `/chat` | `ChatScreen.kt` (A5) | **Protected** | The Chat tab: one private chat per approved claim. |
| `/chat/:id` *(proposed)* | `ThreadScreen.kt` (A5) | **Protected** (the two people in it) | Real-time messages between the finder and the owner, keyed by the claim id; **Mark as returned**. |
| `/map` *(proposed)* | `MapScreen.kt` (A7) | Public | 3D campus map with building list and floor picker. |
| `/desk` *(proposed)* | `DeskScreen.kt` (A10) | **Protected (desk role)** | Intake and release queue for security desk staff. |

Unknown paths open the not-found screen (`NotFoundScreen.kt`).

---

## 15. Database Schema and Data Modeling

### 15.1 Operational database schema (Supabase / PostgreSQL)

The build starts from the cleaned-up schema in [section 19.1](#191-database-normalization-and-integrity): no contact fields, status enums, location as building and floor, several photos per item. Migrations live in `supabase/migrations/`, one per milestone. `0001_core.sql` and `0002_seed.sql` exist today; claims, notifications and chat arrive with M4 and M5. Multi-campus tables (`organizations`, `sites`) wait until P1.

```mermaid
erDiagram
    PROFILES ||--o{ ITEMS : "reports"
    BUILDINGS ||--o{ ITEMS : "located_in"
    CATEGORIES ||--o{ ITEMS : "classifies"
    ITEMS ||--o{ ITEM_PHOTOS : "has"
    ITEMS ||--o{ CLAIMS : "receives (M4)"
    PROFILES ||--o{ CLAIMS : "submits (M4)"
    PROFILES ||--o{ NOTIFICATIONS : "receives (M4)"
    CLAIMS ||--o| CONVERSATIONS : "opens (M5)"
    CONVERSATIONS ||--o{ MESSAGES : "contains (M5)"
    ITEMS ||--o| DESK_ITEMS : "kept at the desk (A10)"

    PROFILES {
        uuid id PK "auth.users id"
        text full_name "never shown to others"
        text avatar_path
        user_role role "student, desk, admin"
        timestamptz consent_at
        timestamptz created_at
    }

    BUILDINGS {
        text id PK "GeoJSON id: cics, ceafa, bldg-01"
        text name
        text abbr
        smallint levels
        boolean name_verified
    }

    CATEGORIES {
        text id PK
        text label
        smallint position
    }

    ITEMS {
        uuid id PK
        uuid reporter_id FK
        report_type report_type "lost, found"
        text item_name
        text category_id FK
        text description
        text building_id FK
        smallint floor "1 to building levels"
        timestamptz happened_at
        item_status status "active, pending_claim, resolved, archived"
        timestamptz created_at
        timestamptz updated_at
    }

    ITEM_PHOTOS {
        uuid id PK
        uuid item_id FK
        text path "item-photos bucket"
        smallint position
    }

    CLAIMS {
        uuid id PK
        uuid item_id FK
        uuid claimant_id FK
        text proof_text
        text proof_photo_path "private proofs bucket"
        claim_status status "pending, approved, rejected"
        text reject_reason
        timestamptz created_at
    }

    NOTIFICATIONS {
        uuid id PK
        uuid user_id FK
        uuid item_id FK
        uuid claim_id FK
        text type
        boolean is_read
        timestamptz created_at
    }

    CONVERSATIONS {
        uuid claim_id PK "the approved claim; also the chat's id"
        uuid item_id FK
        uuid finder_id FK
        uuid owner_id FK
        timestamptz finder_confirmed_at "0010"
        timestamptz owner_confirmed_at "0010"
        timestamptz finder_hidden_at "0014"
        timestamptz owner_hidden_at "0014"
        timestamptz created_at
    }

    MESSAGES {
        uuid id PK
        uuid conversation_id FK "conversations.claim_id"
        uuid sender_id FK
        text body "1 to 2000 characters"
        timestamptz created_at
    }

    DESK_ITEMS {
        uuid item_id PK "a found report"
        text shelf "1 to 40 characters"
        uuid logged_by FK
        timestamptz logged_at
        uuid released_by FK
        timestamptz released_at
        uuid claim_id FK "the approved claim"
    }
```

**Rules enforced in the database (`0001_core.sql`):**
- Row-level security on every table. Visitors read only `active` and `pending_claim` items; reporters and desk staff also see their closed reports.
- Signed-in users can only report as themselves. They can't change `reporter_id` or their own `role` (column-level grants).
- A trigger rejects a floor that doesn't exist in the building.
- A trigger creates the profile on sign-up and stores the consent time from the sign-up form.
- Emails stay in Supabase Auth; no table copies them.

**Seed (`0002_seed.sql`):** generated by `node scripts/gen-seed.mjs` from `campus-map/batstateu-alangilan.geojson` (17 buildings) and `android/app/src/main/assets/data/categories.json` (12 categories, the same list the app uses). A unit check fails if the committed file is out of date.

**Claims and notifications (`0004_claims.sql`):** `claims` (item, claimant, proof, proof photo path, status `pending` / `approved` / `rejected`, optional rejection reason, decided time) with one pending claim per item; `notifications` (recipient, kind `claim_received` / `claim_approved` / `claim_rejected`, item, claim, read time) with no text. Triggers hold the item (`pending_claim`) when a claim arrives, reopen it on rejection, and write the notifications. A guard trigger lets the finder or desk decide once and the claimant attach one proof photo. Proof photos live in the private `proofs` bucket at `<claim id>/0.webp`, readable by the claimant, the reporter and desk staff through signed links. `my_items()` lists the caller's own reports. Notifications are published to Realtime.

**Handover chat (`0005_chat.sql`):** a trigger opens one `conversations` row when a claim goes from pending to approved, keyed by that claim (`claim_id` is the primary key, so the chat needs no id of its own), with the item, the finder (the item's reporter) and the owner (the claimant). Only those two read the chat and its `messages` (`in_conversation()`), and they can only write as themselves; the API roles may insert just `conversation_id` and `body`, and nobody edits or deletes a message. A new item policy lets the owner keep reading the item after it is returned. Marking it returned is `0010`, below. Messages are published to Realtime. *(Proposed changes to the planned model: no `last_message_at`, since the list sorts by its last message, and no `is_read`, since there are no read receipts yet.)* The two can see each other's user ids, which link to nothing: profiles are read-own and `items.reporter_id` stays hidden.

**Two-sided returns (`0010_return_confirmation.sql`):** `conversations` gains `finder_confirmed_at` and `owner_confirmed_at` (nullable; the API roles can't write them). Two security-definer functions, for the chat's two people only, on an approved claim whose report isn't resolved: `confirm_return(claim_id)` sets the caller's time (a second call changes nothing) and returns true when that closed the report; `withdraw_return(claim_id)` clears it. The first confirmation writes a `return_confirmed` notification to the other side and the report stays `pending_claim`; the second sets it `resolved` and writes `returned` to both. Notifications hold the kind and item (and claim) only, no text. A trigger on `items` refuses a student's direct update to `resolved` while the report has an approved claim *(proposed: otherwise the finder could still close it alone)*; the desk's `release_item()` is unchanged.

**Closing lost reports with a return (`0011_return_closes_lost.sql`):** `confirm_return(claim_id, lost_item_ids)` also takes an optional list of the caller's own active lost reports; anything else in it is ignored. They wait in `return_closes` (claim, item; no access for the API roles, so the other side never learns what was ticked) and are set `resolved` when the return resolves. `withdraw_return` drops the caller's ticks. A report the desk releases with `release_item()` closes no ticked lost reports.

**No stale return notifications (`0013_return_notifications.sql`):** `withdraw_return` removes the `return_confirmed` notification that the caller's confirmation sent to the other side, and the `confirm_return` that resolves a report removes the claim's `return_confirmed` notification. No other notification is touched.

**Hiding a chat (`0014_chat_hide.sql`):** `conversations` gains `finder_hidden_at` and `owner_hidden_at` (nullable; the API roles can't write them). Two security-definer functions, for the chat's two people only: `hide_chat(claim_id)` sets the caller's own time and `unhide_chat(claim_id)` clears it. The app leaves a chat off that person's list while no message is newer than their time. Nothing is deleted. The other person's list is unaffected, though the row policy lets them read both times *(the app never shows the other side's)*.

**Deleting an account (`0008_deletion.sql`, A11):** the `delete-account` Edge Function checks the caller's session, refuses desk and admin accounts, removes the student's report photos, proof photos (theirs and those on claims to their reports) and profile photo, then deletes the auth user; profiles, reports, claims, notifications and chats go by cascade. A trigger reopens an item (`active`) when a pending or approved claim on it is deleted this way. The desk keeps its release time, with the releaser and the claim emptied.

**Live updates (`0012_realtime.sql`):** `claims` and `conversations` are published to Realtime (row policies still apply); `messages` has been since `0005`. `items` is deliberately not: Realtime may not apply column grants, so a report row could carry `reporter_id`. Reports reach the app by asking instead. The app has one change signal: it fires after the student's own report, claim, decision, return or account deletion, and on Realtime changes to their notifications, claims, conversations and messages. Browse, the item screen, Activity, Chats, the bell and the chat header reload when it fires and when they come back into view; Browse also asks every 30 seconds, which is how new and returned reports show up while it is open.

**Security desk (`0007_desk.sql`):** `desk_items` (the item, its shelf or box, who logged it and when, who released it, when, and the approved claim it went to), readable only by staff (`is_staff()`: the `desk` and `admin` roles, set in the SQL editor). Staff may insert only the item and the shelf, as themselves, and only for found reports; nobody updates or deletes a row. `release_item(item)` (security definer) needs staff, an approved claim and an unreleased row, records the release and closes the report (`resolved`). Desk items are ordinary found reports filed from the desk account, so claims, notifications and the handover chat work as for any report.

**Profile photos (`0006_account.sql`):** a private `avatars` bucket (WebP, 1 MB) where each person reads, adds, replaces and removes only `<their user id>/avatar.webp`, recorded in `profiles.avatar_path` and shown through signed links. Nobody else sees a name or a photo.

**Reporter privacy and photos (`0003_storage.sql`):** the API roles can select every `items` column except `reporter_id`; row policies still compare it, and `public.owns_item(id)` (security definer) answers "is this mine?" for the photo policies. Report photos live in the public `item-photos` bucket (WebP only, 5 MB) at `<item id>/<position>.webp`; only the item's reporter can add or remove them, and the bucket can't be listed.

**SQL checks:** `supabase/tests/prelude.sql` stands in for Supabase's `auth` and `storage` schemas and API roles on plain Postgres; `supabase/tests/rls.sql` asserts the rules above (visibility, impersonation, role escalation, floor range, reporter privacy, photo uploads). Run both, with the migrations in between, against a scratch Postgres (for example `docker run postgres:17`).

**On the phone (A9, SQLite, not in Supabase):** `offline.db` holds `catalog` (one row: the last list of open reports as JSON of the public columns, never `reporter_id`, and when it came), `reports` (reports waiting to be sent: the insert row with its id, the account, when it was filed) and `report_photos` (their WebP photos, one per row). A waiting report leaves the phone only once it is filed, and only as the account that filed it; it stays after sign-out. The search vectors are a separate file (`vectors-minilm-l6-v2-qint8.db`, section 12). Both files sit in the app's private storage and aren't encrypted.

### 15.2 Analytical star schema (data warehouse)

```mermaid
erDiagram
    FACT_ITEM_ACTIVITY }o--|| DIM_DATE : date_key
    FACT_ITEM_ACTIVITY }o--|| DIM_ITEM : item_key
    FACT_ITEM_ACTIVITY }o--|| DIM_USER : user_key
    FACT_ITEM_ACTIVITY }o--|| DIM_LOCATION : location_key
    FACT_ITEM_ACTIVITY }o--|| DIM_CATEGORY : category_key
    FACT_ITEM_ACTIVITY }o--|| DIM_REPORT_TYPE : report_type_key
    FACT_ITEM_ACTIVITY }o--|| DIM_CLAIM_STATUS : claim_status_key

    FACT_ITEM_ACTIVITY {
        int fact_id PK
        int date_key FK
        int item_key FK
        int user_key FK
        int location_key FK
        int category_key FK
        int report_type_key FK
        int claim_status_key FK
        int report_count
        int claim_count
        int approved_count
        int resolved_count
    }

    DIM_DATE {
        int date_key PK
        int day
        int month
        int quarter
        int year
        string weekday
    }

    DIM_LOCATION {
        int location_key PK
        string location_name
        string building_zone
    }

    DIM_CATEGORY {
        int category_key PK
        string category_name
    }
```

---

## 16. Codebase Directory Organization

```
CampusTrackr/
├── .github/workflows/ci.yml      # Unit and Compose UI tests, lint, seed check, demo APKs
├── campus-map/
│   └── batstateu-alangilan.geojson  # Source of building and floor data (OpenStreetMap)
├── android/                      # The app (Kotlin + Jetpack Compose, Android)
│   ├── gradle/libs.versions.toml # Dependency versions
│   ├── env.example.properties    # Supabase keys template (copy to env.properties, gitignored)
│   └── app/src/
│       ├── main/
│       │   ├── AndroidManifest.xml  # Permissions, launch theme, predictive back
│       │   ├── res/font/         # archivo.ttf (variable), ibm_plex_mono_medium.ttf
│       │   ├── assets/data/      # categories.json (also seeds the database), the campus GeoJSON
│       │   ├── assets/models/    # all-MiniLM-L6-v2 (int8 ONNX), vocab.txt, NOTICE.txt (A8)
│       │   └── java/io/github/heliokii/campustrackr/
│       │       ├── MainActivity.kt      # Edge-to-edge, backend start-up
│       │       ├── CampusTrackrApp.kt   # TabsShell, NavHost, theme, toasts
│       │       ├── AppContainer.kt      # Manual dependency container
│       │       ├── navigation/Routes.kt # @Serializable routes, safe ?next= paths
│       │       ├── theme/Tokens.kt      # DESIGN.md tokens: AppColors, AppType, radii, motion, theme
│       │       ├── data/                # SupabaseClient (client or demo mode), Auth, Format, Items, Search, Semantic, WordPiece, Claims, Chat, Notifications, Account, Settings, Offline (saved reports, waiting reports, network state; A9), CampusMap, Desk, DemoItems
│       │       └── ui/
│       │           ├── screens/         # Home, Browse, Map, Item, ClaimSheet, Report, Dashboard, Chat, Thread, Account, Desk, DeskIntake, Auth, ForgotPassword, NotFound
│       │           ├── signature/       # Ticket, FoundTag, StatusTag, ReturnPath, FloorPicker, MatchReason, Segmented, OfflineBanner
│       │           ├── form/            # Field, FormError, InlineError, ConsentCheck, PickerField, SearchField, PhotoField
│       │           └── common/          # AppScaffold, BottomBar, Wordmark, PressScale, PrimaryButton, ChoiceSheet, AccountButton, DemoNotice, StatusChip, ProofPhoto, ...
│       └── test/                 # JUnit + Robolectric unit and Compose UI tests (360dp, light and dark, 200% text)
├── scripts/gen-seed.mjs          # GeoJSON + categories → 0002_seed.sql (+ gen-seed.test.mjs)
├── supabase/
│   ├── migrations/               # 0001_core.sql to 0014_chat_hide.sql (never edit an applied one)
│   ├── functions/                # notify-email (claim emails), delete-account (A11)
│   └── tests/                    # prelude.sql (Supabase stand-ins), rls.sql (assertions)
├── CLAUDE.md · DESIGN.md · README.md
├── store/                        # release steps, store listing, privacy policy, Data safety answers, pilot data plan (A11)
└── CampusTrackr_Proposal.html · CampusTrackr-Project-Documentation.md
```

The retired web app (React, M0 to M2) is kept at git tag `web-m2`, and the retired Flutter app (A0 to A11, Android and iPhone) at `flutter-v1`.

---

## 17. Development Setup

### 17.1 Keys (`android/env.properties`)

Copy `android/env.example.properties` to `android/env.properties` (gitignored). Gradle reads it at build time into `BuildConfig`; a `-PSUPABASE_URL=...` property overrides the file. With the keys blank, the app runs in **demo mode**: made-up sample reports and a `DEMO DATA` notice, with accounts turned off.

```properties
SUPABASE_URL=https://your-project.supabase.co
SUPABASE_PUBLISHABLE_KEY=sb_publishable_...
```

`SUPABASE_URL` is the API URL, not the dashboard address. The publishable key is the public anon key; never put the secret key in the app. EmailJS keys join this file in A4.

**Connecting Supabase:** run `supabase/migrations/0001_core.sql` and `0002_seed.sql` in order in the SQL editor, and make the "Confirm signup" and "Reset password" email templates include the 6-digit code, `{{ .Token }}`.

### 17.2 CLI commands

Android Studio with JDK 21 and the Android SDK (API 36 and 37, licences accepted), and Node 20+ for the seed script. Without `ANDROID_HOME`, `android/local.properties` (gitignored) names the SDK with `sdk.dir=`.

| Command (from `android/`) | Action |
| :--- | :--- |
| `./gradlew installDebug` | Installs the app on a connected Android phone or emulator (against Supabase when `env.properties` has keys, demo mode otherwise). |
| `./gradlew testDebugUnitTest` | Unit and Compose UI tests (Robolectric); must pass before any commit. |
| `./gradlew lintDebug` | Android lint; must pass before any commit. |
| `./gradlew assembleRelease` | Builds one APK per processor type, signed with the debug key unless `android/key.properties` exists, for testers. |
| `./gradlew bundleRelease` | Builds the app bundle for Google Play, signed with the upload key (`store/README.md`). |
| `node ../scripts/gen-seed.mjs` | Regenerates `0002_seed.sql` after the GeoJSON or categories change. |
| `node --test ../scripts/gen-seed.test.mjs` | Checks that the seed is up to date. |

### 17.3 Email notifications (`supabase/functions/notify-email`)

The app never sends email: it has no other student's address and holds no EmailJS key. A database webhook calls an Edge Function for each new notification; the function reads the recipient's address from Supabase Auth and sends through EmailJS.

1. EmailJS: create a service, and one template per kind (claim received, approved, rejected; return confirmed, returned) that uses `{{to_email}}` as the recipient and `{{message}}`, `{{item_name}}` and `{{reason}}` in the body. Under Account, Security, allow the API for non-browser applications.
2. `supabase functions deploy notify-email --no-verify-jwt` (the webhook authenticates with its own header instead).
3. `supabase secrets set WEBHOOK_SECRET=... EMAILJS_SERVICE_ID=... EMAILJS_PUBLIC_KEY=... EMAILJS_PRIVATE_KEY=... EMAILJS_TEMPLATE_CLAIM_RECEIVED=... EMAILJS_TEMPLATE_CLAIM_APPROVED=... EMAILJS_TEMPLATE_CLAIM_REJECTED=... EMAILJS_TEMPLATE_RETURN_CONFIRMED=... EMAILJS_TEMPLATE_RETURNED=...` (a missing template means that kind sends no email).
4. Dashboard, Database, Webhooks: on `public.notifications` INSERT, call the `notify-email` function with the header `x-webhook-secret` set to the same secret.

---

## 18. Quality Assurance and CI/CD

### 18.1 Tests (`android/app/src/test/`)

JUnit 4 with Robolectric, so the Compose UI tests run on the computer without a phone. Screen tests use a 360dp phone (`w360dp-h780dp`) in light and dark, many also at 200% text (`fontScale = 2.0f`), on demo data or stand-ins (`AppHarness.kt`):

- **`UiScreensTest.kt`**: the signature composables at 360dp in light and dark at 200% text; Home, Browse, Item, Auth, Forgot password and Not found render.
- **`AppShellTest.kt`**: Browse to an item and back in both themes; stand-in claims, chats and notifications reach their screens.
- **`LargeTextTest.kt`** and **`TabChromeTest.kt`**: the header, bottom bar, wordmark and handover chips stay whole at 200% text; switching tabs closes the keyboard; the Map tab keeps its header; a picked floor keeps **Use this place** in view.
- **`AuthAndRoutesTest.kt`**: safe `?next=` paths, sign-up and 6-digit code checks, paths mapped to routes.
- **`SearchAndFormatTest.kt`**: Manila times and ordinals, "tumbler" and building search, Possible matches, status words, share text.
- **`WordPieceTest.kt`**: the Kotlin tokenizer gives Hugging Face's ids (`test/resources/wordpiece.json`), lowercases, strips accents, splits punctuation, cuts long text to 256 and maps a word with no pieces to `[UNK]`.
- **`SemanticTest.kt`**: pooling, BM25, RRF, "water bottle" finding the vacuum tumbler by meaning (with stand-in vectors), the reason text, cached vectors in SQLite, and keyword search going on without the model.
- **`CampusMapTest.kt`**: the campus and its floor slabs from the bundled GeoJSON.
- **`ReportTest.kt`** and **`LandingSpotsTest.kt`**: each step's checks, shortcuts that fill the form (Replace or Keep), a failed send that keeps its draft, the queue stopping offline; where Back lands after filing, from each place a report can start.
- **`ClaimsTest.kt`**, **`CardStatusTest.kt`** and **`ActivityTabTest.kt`**: proof length checks, parsing that keeps proof text private, each card's status from the viewer's side, and which Activity sub-tab opens.
- **`ChatTest.kt`** and **`ChatHideTest.kt`**: message checks, meeting suggestions, merging Realtime messages without duplicates, and hiding a chat by swipe (Undo, a screen reader action, back on a new message, kept when the hide fails).
- **`ReturnTest.kt`**, **`ReturnAnywhereTest.kt`** and **`ReturnLiveTest.kt`**: both sides confirm and undo (in the chat, the item screen and both claim cards), the second confirmation closes the report, the waiting step and its words, and the other side's change showing up by itself.
- **`LiveUpdatesTest.kt`**, **`NotificationsTest.kt`** and **`AnnouncementsTest.kt`**: the change signal updates the bell, cards, item status and chat header; Browse polls; reports are never listened to on Realtime; live changes are announced to screen readers.
- **`HomeTest.kt`** and **`AccountAndSettingsTest.kt`**: Home's actions and when it counts as seen; initials, the returned count, theme and welcome kept in the settings store.
- **`DeskTest.kt`**: the shelf check and where a desk item stands (released, approved claim).
- **`OfflineTest.kt`**: the SQLite store keeps the catalog and waiting reports with photos; a load with no answer or a timeout falls back to the copy; the waiting count while offline; the banner's words.
- **From A3**, the full journey (sign in, report an item with a photo, see it in the catalog) runs against a test Supabase project.

### 18.2 GitHub Actions CI (`.github/workflows/ci.yml`)

Runs on every push and pull request to `main`:

1. Checks out the repository and sets up JDK 21 (Temurin) and Gradle.
2. `./gradlew testDebugUnitTest lintDebug assembleRelease` from `android/`.
3. `node --test ../scripts/gen-seed.test.mjs` (the seed matches the campus data and categories).
4. Uploads the split release APKs as the `campustrackr-android-demo-apk` artifact (one APK per processor type; most phones take `app-arm64-v8a-release.apk`) for 14 days. No secrets are needed: CI builds run in demo mode.

### 18.3 Design checks

- Contrast of every token pair in [`DESIGN.md`](DESIGN.md) stays at AA in both themes.
- The Compose tests check layout at 360dp, both themes and 200% text, and 48dp on key targets. They run no automated contrast or label checks yet (CLAUDE.md, section 11).
- Screens are checked by eye on a 360dp phone, in light and dark, and at 200% text, on the Android emulator.

---

## 19. Refinement Roadmap

### 19.1 Database normalization and integrity

Items 1 to 5 and 7 are built into `0001_core.sql` (M1), since the database started fresh; item 6 waits for P1.

1. **Remove redundant contact fields.** Drop `contact_name`, `email_address`, `claimer_name`, and `claimer_email` from `items` and `claims`; reference `profiles.id` instead, so data never goes stale and is never exposed by accident.
2. **Controlled reference tables.** Move `category` and `location` into `item_categories` and `campus_locations` with foreign keys, ending typos and format drift.
3. **Photo relation.** Replace the single `photo_url` with a one-to-many `item_photos` table for multiple photos and thumbnail sizes.
4. **Strict status ENUMs.** Replace free-text statuses with PostgreSQL ENUM types: items `active`, `pending_claim`, `resolved`, `archived`; claims `pending`, `approved`, `rejected`.
5. **Indexing.** Add a composite index on `(status, created_at, category)` so pagination stays fast as the catalog grows.
6. **Multi-tenancy.** Add `organizations` and `sites` tables, put an `org_id` on `items`, `claims`, and `conversations`, and enforce row-level security per organization so one deployment serves many campuses and venues ([section H](#h--scalability-and-business-model)).
7. **Location as (site, building, floor).** Replace free-text `location` with `site_id`, `building_id`, and `floor`, where `building_id` matches the building `id` in the site's GeoJSON map.

### 19.2 Feature enhancements

1. **On-device vector search.** Ship ONNX Runtime with vectors stored in SQLite for offline semantic search, and show the match reason in results (A8).
2. **3D campus map.** Ship MapLibre (`org.maplibre.gl:android-sdk`) extrusion layers from the campus footprints, with hotspot coloring and one-tap location tagging (A7).
3. **Security desk role.** Role-based access so desk officers manage storage shelves, intake surrendered items, and settle contested claims (P0 pilot scope).
4. **Auto-expiry.** Archive unresolved reports after a set academic-term threshold (for example 90 days).
5. **UI system.** Move the app to the [`DESIGN.md`](DESIGN.md) tokens and signature components (Ticket, Found Tag, Return Path, Floor Picker), light and dark.

---

## 20. Glossary

| Term | Definition |
| :--- | :--- |
| **BaaS** | **Backend as a Service.** A cloud service model (e.g., Supabase) that provides database, authentication, and storage out of the box. |
| **Beachhead market** | The first, narrow market a product wins before expanding; for CampusTrackr, a single university campus. |
| **Claim** | A formal request by a user asserting ownership of a found item, supported by proof. |
| **Design token** | A named design value (color, type size, radius) shared by design and code; defined in [`DESIGN.md`](DESIGN.md). |
| **Extrusion** | In map rendering, raising a 2D building outline along the vertical axis to make a 3D block. |
| **Flutter** | Google's toolkit for one app on Android and iPhone from a single Dart codebase; CampusTrackr's A0 to A11 build used it (archived at git tag `flutter-v1`). |
| **Found tag** | The orange luggage-tag shape that marks a found item in the interface. |
| **IndexedDB** | A browser database for larger structured data. The proposal's web plan used it for the offline catalog; the app uses SQLite instead. |
| **Jetpack Compose** | Android's toolkit for building screens in Kotlin code; CampusTrackr's app is built with it. |
| **Multi-tenancy** | One deployment serving many organizations, with each organization's data kept separate (here, by row-level security). |
| **ODbL** | **Open Database License.** The license for OpenStreetMap data; it allows reuse with attribution. |
| **OLTP** | **Online Transaction Processing.** The operational database that handles day-to-day inserts and updates. |
| **ONNX Runtime** | A library that runs machine learning models on the phone with no server; the app uses it for search embeddings. |
| **OSM** | **OpenStreetMap.** A free, community-built world map, used here for campus building footprints. |
| **PWA** | **Progressive Web App.** A web app with a service worker and manifest, installable and usable offline. The proposal's first plan; the product is now a native app. |
| **Return Path** | The four-step tracker (Reported, Claimed, Approved, Returned) shown on item, claim and chat screens. |
| **RLS** | **Row-Level Security.** A PostgreSQL feature that limits which rows a user can read or change, based on their signed-in identity. |
| **SaaS** | **Software as a Service.** Software sold as a subscription and run by the vendor; CampusTrackr's business model ([section H](#h--scalability-and-business-model)). |
| **Semantic search** | Search by meaning using vector embeddings, rather than literal keyword matching. |
| **SQLite** | A small database stored in a file on the phone; the app keeps the offline catalog and search vectors in it. |
| **Star schema** | An analytics database design with a central fact table surrounded by dimension tables. |
| **Ticket** | The numbered label (orange block plus ink strip) that heads every section and screen. |
| **Transformers.js** | A library that runs machine learning models in the browser through WebAssembly or WebGPU. The proposal's web plan; the app uses ONNX Runtime. |
| **WCAG** | **Web Content Accessibility Guidelines.** CampusTrackr targets version 2.2, level AA. |
