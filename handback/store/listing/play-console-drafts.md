# Play Console drafts (not submitted)

Status: **DRAFT**. Nothing here has been entered in Play Console, submitted or approved. Every answer below describes the code at the commit that contains this file; re-check it against the shipped build before you submit.

## App details
| Field | Draft value | Source |
|---|---|---|
| App name (default, en-US) | `store/en-US/title.txt` | Working title. The name check rates "Placeback" as HIGH conflict risk (`docs/market/name-check.md`): **owner decision required before listing** |
| App or game | App | |
| Free or paid | **Paid**: €2.99 in Germany, one-time purchase. Once published as paid, an app can never become free and then paid again | brief |
| Category | **Productivity** (alternative: Tools) | The core loop is a checklist and hand-over, not a utility |
| Tags (pick up to 5 in Console) | Checklist, Organizer, Home moving, Event planning, Productivity | candidates only; Console offers a fixed tag list |
| Contact e-mail | **BLOCKED**: needs the publisher's support address | owner |
| Website | optional; the privacy page below can be hosted there | |
| Privacy policy URL | **BLOCKED**: `store/privacy/index.html` is ready but not hosted (public upload not authorized) | |

## Content rating (IARC questionnaire): expected answers
Category: "Utility, Productivity, Communication, or Other".
- Violence, fear, sexuality, profanity, drugs, gambling: **No** to all.
- User interaction / users can communicate or share content with others: **No**. The app has no network access. Exporting a PDF/text/archive goes through the Android share sheet to apps the user picks; Placeback has no in-app sharing, chat or accounts.
- Shares location: **No**. GPS EXIF is stripped from every exported photo copy; the app requests no location permission.
- Digital purchases: **No** (paid up front, no IAP).
- Expected result (not obtained): PEGI 3 / USK 0 / ESRB Everyone. The actual rating is issued by IARC on submission.

## Data safety form: draft answers
- Does the app collect or share any of the required user data types? **No.**
  - The merged manifest has no INTERNET or network-state permission (`evidence/release/audit.json`), so the app cannot transmit data off the device itself.
  - Photos, notes and counts stay in app-private storage. They leave the device only when the user chooses Share / Save to files. Under Play's definitions that is a user-initiated transfer, not collection by the developer. Re-confirm this against current Play guidance before submitting.
- Is data encrypted in transit? Not applicable (no transmission).
- Can users request data deletion? Yes, in the app: delete a job, "Delete all data" in Settings, or uninstall. The app explains that exported copies live wherever the user put them.
- Independent security review: none.
- Ads: **No ads.** Target audience: 18+ (adults handling rentals, events and moves); not designed for children.

## Store listing assets per locale
`store/<play-code>/`: title.txt (≤30), short.txt (≤80), full.txt (≤4000), release-notes.txt, alt-text.json, captions.srt, video-title.txt, video-description.txt, keywords-research.md, experiment/, feature.png (1024×500), phone/01–06.png (1080×1920), tablet/01–04.png (1920×1080). The promo video is `store/<play-code>/promo.mp4` (not committed; see `release/status.md`). On Play it must be a YouTube URL, so it has to be uploaded to the publisher's YouTube channel, which is **not authorized** here.

## Not done here (needs the owner)
Developer account, payments profile, merchant tax setup, store listing entry, YouTube upload, privacy-page hosting, content-rating submission, closed test, production release.
