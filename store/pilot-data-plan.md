# Pilot data plan: BatStateU Alangilan

To agree with the campus before the pilot starts (A11). Items in [BRACKETS] need the campus's answer; the rest describes what the app does today.

## Roles

| Role | Who | Responsible for |
| :--- | :--- | :--- |
| Personal information controller | [CONTROLLER: e.g. the campus security office, or the university] | Deciding why and how data is used, answering data subject requests |
| Personal information processor | Team git inet (the developers), Supabase, EmailJS | Running the app for the controller |
| Data protection officer | [DPO NAME AND EMAIL] | Privacy questions, breach reports to the National Privacy Commission |
| Desk staff | [NAMES OR POSITIONS] | Logging and releasing items at the security desk |
| Admin | [WHO] | Making accounts desk staff, closing desk accounts, removing reports that break the rules |

## What is collected

See `privacy-policy.md`. In short: name and school email for accounts, reports with photos, claims with proof, handover chats, and desk records (shelf, who logged and released). No location, no phone numbers, no analytics.

## Access

- Students see open reports (never who filed them), their own account, their own claims and chats.
- Finders see the proof on claims for their own reports.
- Desk staff see every report, every claim's proof, and the desk records. Desk accounts are made in the Supabase SQL editor: `update public.profiles set role = 'desk' where id = '<user id>';`
- The developers can reach the database through the Supabase dashboard. [AGREE: who on the team holds dashboard access, and that it is used only for support and fixes]

## Retention

| Data | Kept for |
| :--- | :--- |
| Open reports | Until returned or closed |
| Returned and closed reports, their claims, chats and photos | [RETENTION PERIOD], then deleted (to build: a scheduled clean-up once the period is agreed) |
| Desk records | [RETENTION PERIOD FOR DESK RECORDS] |
| Accounts | Until the student deletes theirs (in the app) or the pilot ends |
| At the end of the pilot | [AGREE: delete everything, or hand it to the controller] |

## Requests and incidents

- **Deletion:** students delete their own account in the app (Account, Delete account), which removes their reports, claims, chats and photos. Requests without the app go to [CONTACT EMAIL] and are done by an admin within [DAYS].
- **Access and correction:** to [CONTACT EMAIL], answered within [DAYS].
- **Wrong or abusive reports:** desk staff or an admin close them. [AGREE: the rule for what gets removed]
- **Breach:** the developers tell the DPO within [HOURS]; the DPO decides on notifying the National Privacy Commission and the students affected (within 72 hours of knowing, under NPC Circular 16-03).

## Before launch

- [ ] Controller and DPO named, and this plan signed off
- [ ] Privacy policy published at a public URL, with the controller and contact filled in
- [ ] Retention periods agreed, and the clean-up built
- [ ] Desk accounts made for the desk staff
- [ ] Students told at orientation, with QR posters at the desk and gates (proposal, section H)
