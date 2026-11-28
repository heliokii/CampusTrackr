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
3. Set up Supabase (CLAUDE.md section 11): migrations `0001` to `0011`, the email templates with the 6-digit code, the `notify-email` function, and `supabase functions deploy delete-account`.
4. Set `versionCode` and `versionName` in `android/app/build.gradle.kts` (`versionCode` goes up by one for every upload).

## Google Play

1. **Upload key**, once, kept safe and out of git:
   ```bash
   keytool -genkey -v -keystore ~/campustrackr-upload.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
   ```
   Then `android/key.properties` (gitignored):
   ```properties
   storePassword=<the keystore password>
   keyPassword=<the key password>
   keyAlias=upload
   storeFile=<absolute path to campustrackr-upload.jks>
   ```
   Without this file, release builds are signed with the debug key, which Play refuses.
2. **Build** an app bundle against Supabase (`android/env.properties`): `cd android && ./gradlew bundleRelease`. Play then serves each phone only its own processor's code.
3. **Play Console** ([PLAY CONSOLE OWNER]): create the app (CampusTrackr, free), turn on Play App Signing, fill the store listing from `listing.md`, the Data safety form from `data-safety.md`, the privacy policy URL, the account deletion URL, content rating, target audience (18 and over, or 13 and over if first-year students may be younger), and ads (none).
4. **Closed test:** a new personal developer account needs at least 12 testers opted in for 14 days in a row before it may apply for production (check the current rule in Play Console). Invite the testers by email list, upload the bundle to the closed track, and keep it running for the 14 days.
5. **Production:** apply from the Dashboard, answer the questions about the test, then roll out.

## iPhone (App Store)

Not built: the Kotlin app is Android only. The Flutter build, with its Codemagic workflow for TestFlight, is archived at git tag `flutter-v1`. The App Store fields in `listing.md` and the App Privacy answers in `data-safety.md` are kept for a later iPhone app.

## After each release

- Tick A11 in CLAUDE.md section 12 once the app is live, and close the matching open items in section 11.
- Keep the upload keystore and its passwords somewhere two team members can reach. A lost upload key can be reset through Play support, but it takes days.
