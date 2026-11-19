# CampusTrackr

A lost and found that gets things back to their owners. Report it, search it in plain words, prove it's yours, and arrange the return without giving out your number.

CS Bootcamp 2026 · Pre-Bootcamp Project Proposal · Team **git inet** · Pilot site: BatStateU Alangilan

## What's in this repository

| Path | What it is |
| --- | --- |
| [`CampusTrackr_Proposal.html`](CampusTrackr_Proposal.html) | The proposal as a web page. Works offline; open it in a browser. |
| [`CampusTrackr-Project-Documentation.md`](CampusTrackr-Project-Documentation.md) | Full documentation: the proposal (Part I), UI/UX design (Part II), system documentation (Part III). |
| [`DESIGN.md`](DESIGN.md) | The design system: tokens, components and rules. |
| [`CLAUDE.md`](CLAUDE.md) | Build rules and the milestone plan. |
| [`campus-map/`](campus-map/) | 3D map prototype of the Alangilan campus, divided by floor. |
| `.impeccable/design.json` | Design system sidecar for the impeccable tooling. |

## Quickstart

The app is built in milestones; see the build plan in [`CLAUDE.md`](CLAUDE.md). Without Supabase keys in `.env` it runs in demo mode on made-up sample reports.

```bash
npm install
npm run dev          # http://localhost:5173
npm run test:unit    # unit checks
npm test             # build + Playwright (360px and 1440px, light and dark, axe)
```

To connect the backend: copy `.env.example` to `.env`, add the Supabase URL and anon key, and run `supabase/migrations/0001_core.sql` then `0002_seed.sql` in the Supabase SQL editor.

### Mobile app (Flutter)

CampusTrackr is moving to a native app for Android and iPhone in [`mobile/`](mobile/), on the same Supabase backend. Install the [Flutter SDK](https://docs.flutter.dev/get-started) (3.50 stable) and, for Android, Android Studio with the Android SDK; accept the SDK licences with `flutter doctor --android-licenses`.

```bash
cd mobile
flutter run          # on an Android phone or emulator, demo mode
flutter analyze
flutter test         # unit and widget tests at 360dp, light and dark
```

Every push also builds a demo APK in GitHub Actions (artifact `campustrackr-demo-apk`) that testers can install on an Android phone.

To connect the app to Supabase: copy `mobile/env.example.json` to `mobile/env.json` (it's gitignored), fill in the project URL and the publishable (anon) key, and run `flutter run --dart-define-from-file=env.json`. In the Supabase dashboard, the "Confirm signup" and "Reset password" email templates must include the 6-digit code, `{{ .Token }}`, because the app confirms accounts and resets passwords by code instead of by link.

To try the map prototype, serve its folder over HTTP (browsers block `fetch` on `file://`):

```bash
python -m http.server 8000 -d campus-map
```

Map data © OpenStreetMap contributors (ODbL).
