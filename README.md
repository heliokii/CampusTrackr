# CampusTrackr

A lost and found that gets things back to their owners. Report it, search it in plain words, prove it's yours, and arrange the return without giving out your number.

CS Bootcamp 2026 · Pre-Bootcamp Project Proposal · Team **git inet** · Pilot site: BatStateU Alangilan

A native app for Android and iPhone, built with Flutter, on a Supabase backend.

## What's in this repository

| Path | What it is |
| --- | --- |
| [`mobile/`](mobile/) | The app (Flutter). |
| [`supabase/`](supabase/) | Database migrations (schema, row-level security, seed) and RLS checks. |
| [`scripts/gen-seed.mjs`](scripts/gen-seed.mjs) | Writes the seed SQL from the campus map data and the category list. |
| [`campus-map/`](campus-map/) | The Alangilan campus from OpenStreetMap: 17 buildings and their floors. |
| [`CampusTrackr_Proposal.html`](CampusTrackr_Proposal.html) | The proposal as a web page. Works offline; open it in a browser. |
| [`CampusTrackr-Project-Documentation.md`](CampusTrackr-Project-Documentation.md) | Full documentation: the proposal (Part I), UI/UX design (Part II), system documentation (Part III). |
| [`DESIGN.md`](DESIGN.md) | The design system: tokens, components and rules. |
| [`CLAUDE.md`](CLAUDE.md) | Build rules and the milestone plan. |

The first build was a React web app; it is retired and kept at git tag `web-m2`.

## Quickstart

Install the [Flutter SDK](https://docs.flutter.dev/get-started) (3.50 stable) and, for Android, Android Studio with the Android SDK; accept the SDK licences with `flutter doctor --android-licenses`.

```bash
cd mobile
flutter run          # on an Android phone or emulator, demo mode (sample data, accounts off)
flutter analyze
flutter test         # unit and widget tests at 360dp, light and dark
```

Every push also builds a demo APK in GitHub Actions (artifact `campustrackr-demo-apk`) that testers can install on an Android phone.

## Connect Supabase

1. In the Supabase SQL editor, run `supabase/migrations/0001_core.sql`, then `0002_seed.sql`.
2. In Authentication → Email templates, make "Confirm signup" and "Reset password" include the 6-digit code, `{{ .Token }}`. The app confirms accounts and resets passwords by code, not by link.
3. Copy `mobile/env.example.json` to `mobile/env.json` (it's gitignored) and fill in the API URL (`https://<project>.supabase.co`, not the dashboard address) and the publishable key. Never put the secret key in the app.
4. Run `flutter run --dart-define-from-file=env.json`.

After changing `campus-map/batstateu-alangilan.geojson` or `mobile/assets/data/categories.json`, regenerate the seed with `node scripts/gen-seed.mjs` and check it with `node --test scripts/gen-seed.test.mjs`.

Map data © OpenStreetMap contributors (ODbL).
