# CampusTrackr

A lost and found that gets things back to their owners. Report it, search it in plain words, prove it's yours, and arrange the return without giving out your number.

CS Bootcamp 2026 · Pre-Bootcamp Project Proposal · Team **git inet** · Pilot site: BatStateU Alangilan

A native Android app built with Kotlin and Jetpack Compose on a Supabase backend.

## What's in this repository

| Path | What it is |
| --- | --- |
| [`android/`](android/) | The native Android app (Kotlin + Jetpack Compose). |
| [`supabase/`](supabase/) | Database migrations (schema, row-level security, seed, grants), Edge Functions, and RLS checks. |
| [`scripts/gen-seed.mjs`](scripts/gen-seed.mjs) | Writes the seed SQL from the campus map data and the category list. |
| [`campus-map/`](campus-map/) | The Alangilan campus from OpenStreetMap: 17 buildings and their floors. |
| [`CampusTrackr_Proposal.html`](CampusTrackr_Proposal.html) | The proposal as a web page. Works offline; open it in a browser. |
| [`CampusTrackr-Project-Documentation.md`](CampusTrackr-Project-Documentation.md) | Full documentation: the proposal (Part I), UI/UX design (Part II), system documentation (Part III). |
| [`DESIGN.md`](DESIGN.md) | The design system: tokens, components and rules. |
| [`CLAUDE.md`](CLAUDE.md) | Build rules and the milestone plan. |

Earlier builds are archived at git tags: the React web app (M0 to M2) at `web-m2` and the Flutter app (A0 to A11) at `flutter-v1`.

## Quickstart

Install [Android Studio](https://developer.android.com/studio) with JDK 21 and Android SDK (API 36/37):

```bash
cd android
./gradlew testDebugUnitTest lintDebug assembleRelease
# Install the split release APK matching your device ABI (most phones take app-arm64-v8a-release.apk)
```

Without `android/env.properties`, the app builds in demo mode (sample data, accounts off). Every push builds demo split APKs in GitHub Actions (artifact `campustrackr-android-demo-apk`) that testers can install on an Android phone.

## Connect Supabase

1. In the Supabase SQL editor, run `supabase/migrations/0001_core.sql` through `0009_grants.sql` in order, and deploy `supabase/functions/delete-account` and `notify-email`.
2. In Authentication → Email templates, make "Confirm signup" and "Reset password" include the 6-digit code, `{{ .Token }}`. The app confirms accounts and resets passwords by code, not by link.
3. Copy `android/env.example.properties` to `android/env.properties` (it's gitignored) and fill in `SUPABASE_URL` (`https://<project>.supabase.co`) and `SUPABASE_PUBLISHABLE_KEY` (the public key; never the secret key).
4. Build or run from `android/` (`./gradlew assembleRelease` or open `android/` in Android Studio).

After changing `campus-map/batstateu-alangilan.geojson` or `android/app/src/main/assets/data/categories.json`, regenerate the seed with `node scripts/gen-seed.mjs` and check it with `node --test scripts/gen-seed.test.mjs`.

Map data © OpenStreetMap contributors (ODbL).
