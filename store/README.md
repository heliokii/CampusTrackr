# Releasing CampusTrackr

Steps for the store releases (A11). The app's side is ready: application ID `io.github.heliokii.campustrackr`, app icon, release signing, account deletion, and the texts in this folder. The accounts, keys and campus decisions are the team's.

| File | What it is |
| :--- | :--- |
| `listing.md` | Store name, descriptions, keywords, screenshot list, release notes |
| `privacy-policy.md` | The privacy policy to publish at a public URL (RA 10173) |
| `data-safety.md` | Answers for Play's Data safety form and Apple's App Privacy labels |
| `pilot-data-plan.md` | Roles, access, retention and requests, to agree with the campus |

## Before either store

1. Fill the `[BRACKETS]` in `privacy-policy.md` with the campus (controller, contact, DPO, retention, Supabase region) and publish it at a public URL, for example GitHub Pages on the repository.
2. Give students a way to ask for deletion without the app ([ACCOUNT DELETION URL]): a page with the contact email is enough.
3. Set up Supabase (CLAUDE.md section 11): migrations `0001` to `0008`, the email templates with the 6-digit code, the `notify-email` function, and `supabase functions deploy delete-account`.
4. Set the version in `mobile/pubspec.yaml` (`version: 1.0.0+1`; the number after `+` goes up by one for every upload).

## Google Play

1. **Upload key**, once, kept safe and out of git:
   ```bash
   keytool -genkey -v -keystore ~/campustrackr-upload.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
   ```
   Then `mobile/android/key.properties` (gitignored):
   ```properties
   storePassword=<the keystore password>
   keyPassword=<the key password>
   keyAlias=upload
   storeFile=<absolute path to campustrackr-upload.jks>
   ```
   Without this file, release builds are signed with the debug key, which Play refuses.
2. **Build** an app bundle against Supabase: `cd mobile && flutter build appbundle --release --dart-define-from-file=env.json`. Play then serves each phone only its own processor's code (about 84 MB on arm64, CLAUDE.md section 11).
3. **Play Console** ([PLAY CONSOLE OWNER]): create the app (CampusTrackr, free), turn on Play App Signing, fill the store listing from `listing.md`, the Data safety form from `data-safety.md`, the privacy policy URL, the account deletion URL, content rating, target audience (18 and over, or 13 and over if first-year students may be younger), and ads (none).
4. **Closed test:** a new personal developer account needs at least 12 testers opted in for 14 days in a row before it may apply for production (check the current rule in Play Console). Invite the testers by email list, upload the bundle to the closed track, and keep it running for the 14 days.
5. **Production:** apply from the Dashboard, answer the questions about the test, then roll out.

## iPhone (App Store)

1. **Apple Developer Program** ([APPLE ACCOUNT OWNER], USD 99 a year). In App Store Connect, create the app with bundle ID `io.github.heliokii.campustrackr`.
2. **Codemagic** (a cloud Mac, so no Mac is needed): connect the repository, then in Team settings add an App Store Connect API key integration named `CAMPUSTRACKR_ASC_KEY`, and an environment variable group `supabase` with `SUPABASE_URL` and `SUPABASE_PUBLISHABLE_KEY` (the public key only). The workflow is in `codemagic.yaml` at the repository root.
3. Run the `ios-testflight` workflow. It builds, signs and uploads to TestFlight. Add testers in App Store Connect.
4. Fill App Privacy from `data-safety.md`, the listing from `listing.md`, and the privacy policy URL, then submit for review. Apple checks that accounts can be deleted in the app (Account, Delete account).

## After each release

- Tick A11 in CLAUDE.md section 12 once the app is live, and close the matching open items in section 11.
- Keep the upload keystore and its passwords somewhere two team members can reach. A lost upload key can be reset through Play support, but it takes days.
