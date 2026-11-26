# Store privacy forms: answers

What to enter in Google Play's **Data safety** form and Apple's **App Privacy** labels, from what the app does today (A11). Change these whenever the app starts collecting something new. The privacy policy (`privacy-policy.md`) must say the same thing.

## Google Play: Data safety

**Data collection and security**
- Does your app collect or share any of the required user data types? **Yes**
- Is all of the user data collected by your app encrypted in transit? **Yes** (HTTPS to Supabase and EmailJS)
- Do you provide a way for users to request that their data is deleted? **Yes**: in the app (Account, Delete account) and at [ACCOUNT DELETION URL]

**Data types collected** (none are *shared*: Supabase and EmailJS are service providers working for us, which Play does not count as sharing)

| Category | Type | Collected | Optional? | Purposes | Notes |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Personal info | Name | Yes | Required for an account | App functionality, Account management | Never shown to other users |
| Personal info | Email address | Yes | Required for an account | App functionality, Account management, Developer communications | Claim emails only |
| Personal info | User IDs | Yes | Required for an account | App functionality, Account management | |
| Photos and videos | Photos | Yes | Optional | App functionality | Report, proof and profile photos; location data removed on the phone |
| Messages | Other in-app messages | Yes | Optional | App functionality | Handover chat after an approved claim |
| App activity | Other user-generated content | Yes | Optional | App functionality | Reports (item, description, building, floor, time), claims (proof) and return confirmations (time, and which lost reports to close with it) and hidden chats (time) |

**Not collected:** location (approximate or precise; the building and floor are typed by the user about an item and fall under user-generated content), financial info, health, contacts, calendar, audio, files, web history, app interactions, crash logs, diagnostics, device IDs, advertising IDs.

**Processed only on the phone** (not "collected" under Play's definition, since it never leaves the device): the offline copy of open reports, the search index, reports waiting to be sent, the theme choice.

## Apple: App Privacy

- Data used to track you: **None**
- Data linked to you:
  - **Contact Info**: Name, Email Address. Used for App Functionality.
  - **User Content**: Photos or Videos, Other User Content (reports, claims, chat messages). Used for App Functionality.
  - **Identifiers**: User ID. Used for App Functionality.
- Data not linked to you: **None**
- Not collected: Location, Health, Financial Info, Contacts, Browsing or Search History, Usage Data, Diagnostics, Purchases, Sensitive Info.

## Permissions the app asks for

| Platform | Permission | When | Why |
| :--- | :--- | :--- | :--- |
| Android | Internet, network state | Always (no prompt) | Reach Supabase; know when the phone is offline |
| Android, iPhone | Camera | When you take a photo of an item, a proof or your profile | The photo |
| iPhone | Photo library | When you choose a photo | The photo |

The map library's location permissions are removed from the Android build (`AndroidManifest.xml`), and the app never asks for location on iPhone.
