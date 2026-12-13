# Hodi — testing report

Status: **web QA complete** (2026-12-12), including a retest of the fix pass for the browser findings (§4.2). Sections 1–4 and 6 are complete; Android (section 5) has been built but not run on a device. Nothing in this file is a projection: every result was observed, and anything not run is marked as such.

## 1. Test setup

| Item | Value |
|---|---|
| Backend | Lovable Cloud (managed Supabase, PostgreSQL 17) of project `7678654f-5f6f-4da9-b5b0-c5a23956bb97`: the real, shared backend of web and Android app |
| Clients used | `fetch` against the public REST, Auth and Storage endpoints with the publishable (anonymous) key; Playwright Chromium for the browser journeys |
| Test accounts | Three accounts created for QA only, flagged `is_demo = true`, on reserved `example.com` addresses (no email is sent): `qa_amara` and `qa_kofi` (members), `qa_mod` (moderator). Passwords exist only in the tester's environment, never in this repository. The accounts are deleted after QA (section 6). |
| Not used | Real users' data. The database held no real (non-demo) accounts when QA started. |
| Web build under test | Lovable project at commit `70da29dc` (end of step 2C), built with `bun run build:mobile` (the same static bundle the Android app ships) and served on `127.0.0.1`; the Lovable preview URL is not reachable from the test environment. Chromium with Playwright's Pixel 7 profile (412 × 915 CSS px, touch); not a real phone. |
| Web build for the fix-pass retest (§4.2) | Lovable project at commit `ed5c51d` (fix pass for F-30, F-31 and Q1–Q7), copied through the Lovable read API, installed with `bun install --frozen-lockfile` from Lovable's own lockfile, built with `bun run build:mobile` and served the same way. Checks on the copy: `tsc` 0 errors, vitest 67/67, ESLint 0 errors (11 warnings, unchanged) |

## 2. Database authorization suite (live database)

`supabase/test/rls_security_tests.sql`, 44 tests (T00–T43), run as one transaction that always rolls back: **44 passed, 0 failed** on 2026-12-12 (run 3, after the F-29 fix; the 43-test run before it also passed). Full output and method: [`rls-cloud-run.md`](rls-cloud-run.md).

## 3. HTTP-layer authorization checks (live backend)

The database suite impersonates users inside SQL. These checks go through the real API gateway instead — PostgREST, GoTrue (sign-in with email and password) and the Storage API — exactly as the app and any attacker with the public key would. Run on 2026-12-12 at 08:05 UTC: **37 passed, 0 failed**.

| ID | Check | Result | HTTP |
|---|---|---|---|
| A00 | QA accounts sign in through GoTrue (email + password) | PASS | 200 |
| A01 | Signed-out visitor cannot select `events.online_url` (column privilege, `42501`) | PASS | 401 |
| A02 | Signed-out visitor can list public events (without the meeting link) | PASS | 200 |
| A03 | Signed-out visitor reads no posts | PASS | 200, empty |
| A04 | Signed-out visitor reads no member profiles | PASS | 200, empty |
| A05 | Signed-out visitor reads no messages | PASS | 200, empty |
| A06 | Signed-out visitor cannot call `admin_stats`, `purge_demo_data`, `get_event_online_url`, `get_inbox`, `export_my_data`, `delete_my_account` (6 checks) | PASS | 401 |
| A07 | Internal helpers `is_staff`, `is_blocked_between`, `enforce_rate_limit`, `notify_user` are not reachable over HTTP (4 checks) | PASS | 404 |
| A08 | Signed-out visitor cannot write feature flags | PASS | 401 |
| A09 | Signed-out visitor sees only public communities | PASS | 200 |
| A10 | A member cannot verify themselves (`is_verified` stays false) | PASS | 200, value unchanged |
| A11 | A member cannot edit someone else's profile | PASS | 200, 0 rows |
| A12 | A member cannot grant themselves `admin` | PASS | 403 |
| A13 | A member cannot call `admin_set_role` | PASS | 400 |
| A14 | A member cannot call `admin_stats` or `admin_list_users` (2 checks) | PASS | 400 |
| A15 | A member cannot read someone else's settings | PASS | 200, empty |
| A16 | A member cannot read the audit log | PASS | 200, empty |
| A17 | A member sees no reports except their own | PASS | 200, empty |
| A18 | A member cannot create notifications for someone else | PASS | 403 |
| A19 | A member cannot read another member's heritage data | PASS | 200, empty |
| A20 | Read receipts cannot be selected from the participants table | PASS | 403 |
| A21 | A member cannot select `events.online_url` directly | PASS | 403 |
| A22 | A member cannot upload into someone else's avatar folder | PASS | 400 (RLS) |
| A23 | A member can upload into their own avatar folder | PASS | 200 |
| A24 | A member can delete their own upload | PASS | 200 |
| A25 | A member cannot list someone else's avatar folder | PASS | 200, empty |
| A26 | A moderator can open `admin_stats` | PASS | 200 |
| A27 | A moderator cannot make themselves admin | PASS | 400 |

The checks that need a real conversation between two members (B01–B05: a moderator who is not a participant cannot read, write, detect or list a private conversation) run after the browser messaging journey in section 4.

### 3.2 Messaging and chat images (live backend)

Run on 2026-12-12 at 08:57 UTC on the real conversation created in journey 6 below (`qa_amara` ↔ `qa_kofi`, after Kofi answered Karibu): **14 passed, 0 failed**. B06–B12 exercise the F-29 fix through the real Storage API.

| ID | Check | Result | HTTP |
|---|---|---|---|
| B01 | Participant reads the conversation | PASS | 200 |
| B02 | Moderator (staff, not a participant) reads nothing of the private conversation | PASS | 200, empty |
| B03 | Non-participant cannot post into the conversation | PASS | 400 |
| B04 | Non-participant cannot see that the conversation exists | PASS | 200, empty |
| B05 | Non-participant cannot list the conversation's images | PASS | 200, empty |
| B06 | Participant uploads a chat image into the conversation folder | PASS | 200 |
| B07 | The other participant cannot open an upload that is not attached to a message | PASS | 400 |
| B08 | Sender attaches the upload to a photo-only message | PASS | 201 |
| B09 | The other participant opens the attached image (signed URL; bytes match) | PASS | 200 |
| B10 | A participant cannot attach someone else's upload to their own message | PASS | 403 |
| B11a | Unsending the photo-only message removes its attachment row | PASS | 200, empty |
| B11b | The other participant can no longer open the unsent image | PASS | 400 |
| B12 | The uploader can still delete their own unsent image | PASS | 200 |

## 4. Browser journeys

Run on 2026-12-12 between 08:46 and 09:09 UTC with the three QA accounts, against the live backend. Screenshots: [`screenshots/`](screenshots/) (47 images, reduced to 540 px wide; none shows an email address). "Pass" means the behaviour was observed in the page and, where stated, confirmed on the server.

| # | Journey | Result | Evidence |
|---|---|---|---|
| 1 | **Signed out:** landing, draft legal pages, public account-deletion page, event list (demo events labelled "Demo"), sign-in; an invite link while signed out is kept for after sign-up | Pass | `01`–`06` |
| 2 | **Sign-in and onboarding:** email + password sign-in; an account without recorded Terms consent gets the "Two quick things" screen (18+, Terms); onboarding in 6 steps: city, languages and interests, photo and bio (photo upload), who can message you (requests is the default), heritage (optional, explicit consent, skipped), communities nearby (joined one) | Pass | `07`, `10`–`15` |
| 3 | **Pending invite after onboarding:** the invite opened while signed out was resumed automatically after onboarding (here an invalid code, answered with "This invite link has expired") | Pass (see Q2, F-30) | `04` |
| 4 | **Feed:** composer with picture; the app asks for an image description before posting; post appears at the top; another member reacts (Fire) and comments; the author is notified of both | Pass | `16`–`18`, `31`, `32`, `40` |
| 5 | **Report and moderation:** Kofi reports the post (reason Spam, details); the moderator sees it in the Admin Center with the stored snapshot, starts review and removes it with policy ground and statement of reasons; the post disappears for others; the author sees the decision, the rule, the statement and "Made by a human moderator", and appeals; the reporter gets "Update on your report"; the moderator who decided cannot decide the appeal: the server refuses with "A different moderator must review this appeal" | Pass | `33`, `35`–`38`, `40`, `41`, `43`–`45` |
| 6 | **Two-account messaging:** Amara finds `@qa_kofi` and says Hodi; the banner says up to 3 messages until Karibu; Kofi sees it under Requests with a preview, opens it (Karibu / Decline / Block / Report) and answers Karibu; while Kofi types, Amara sees "QA Kofi is typing…"; Kofi's reply arrives live on Amara's open screen; Amara's next message shows "Seen" | Pass (see Q1) | `21`, `23`–`26`, `28` |
| 7 | **Unauthorised access in the browser:** a member opening `/admin` and `/admin/users` gets "This door is for staff only" (403 page); the moderator opening the URL of the private conversation gets "This conversation isn't available" | Pass | `46`, `47` |
| 8 | **Events:** Amara creates an online event with a meeting link; Kofi sees "The link is shown once you're going or interested" and no link in the page; after "Interested" the link appears; signed out, the page holds no link (checked in the HTML) | Pass | `51`, `53`, `54`, `63` |
| 9 | **Map, search, communities, calendar, discover:** map with city-level pins for communities, events and businesses and the notice that people are never shown; search for "Afrobeats" returns the demo community; community page with Chat tab; personal calendar; Discover for Berlin | Pass | `55`, `56`, `58`–`60` |
| 10 | **Data export:** Settings → Download my data gives `hodi-data-export-2026-12-12.json` (8.5 kB, 30 sections) with the member's own posts and sent messages, and no other member's message text or email address | Pass | (file not committed: it holds the QA account's email) |
| 11 | **Blocking:** Kofi blocks Amara from her profile (confirmation says she is not told); Amara can no longer open Kofi's profile and the conversation disappears for her; Kofi's Settings list her under Blocked accounts with Unblock | Pass | `61` |
| 12 | **Account deletion on the web** (`/delete-account`, the page linked from Google Play): signed in more than 10 minutes ago, so the password is asked again ("Confirm it's me"), then "Type DELETE"; afterwards the app is signed out and the password no longer works (GoTrue 400). Done for all three QA accounts; database results in section 6 | Pass | `03`, `64`, `65` |

Console: no application errors except React warning #418 (hydration mismatch, Q3). No failed network requests except the expected ones: the refused appeal decision (400), the invalid invite code (400) and the sign-out call after account deletion (403, the user no longer exists). Hosts contacted: the Lovable Cloud backend, and `tiles.openfreemap.org` for map tiles (documented in the draft privacy and cookie policies).

### 4.1 Findings from the browser journeys

Security findings get IDs in [`../trust-safety/security-review.md`](../trust-safety/security-review.md) §6; the others are product defects for the web app.

| ID | Finding | Severity | Status |
|---|---|---|---|
| F-30 | A community invite opened while signed out is stored in `localStorage` **without expiry** and used at the next sign-in on that device, so on a shared device the next person to sign in is joined to someone else's community without being asked. | Low | **Fixed** in the web app (`ed5c51d`, 24 h expiry, Join / Not now, cleared on sign-out); retested §4.2 |
| F-31 | Unsending a chat image clears the message but leaves the file in storage. Since F-29 nobody but the uploader can open it, but the file is kept. The uploader is allowed to delete it, so the app should do that on unsend. | Low (data minimisation) | **Fixed** in the web app (`ed5c51d`: the app deletes the uploader's file after unsending); retested §4.2. Server-side clean-up of other orphans stays B14 |
| Q1 | The "Waiting for … to say Karibu" banner stays on the sender's screen after the other person accepted and replied (until reload). | Minor | **Fixed** (`ed5c51d`); retested §4.2 |
| Q2 | An invite code that does not exist is reported as "This invite link has expired". | Minor | **Fixed** (`ed5c51d`); retested §4.2 |
| Q3 | The static mobile bundle holds the prerendered landing page; started on any other path (deep link, reload) React logs error #418 and renders on the client. Harmless, but it fills logs. | Minor | Open |
| Q4 | Admin report detail shows the snapshot's "Created at" as a raw ISO timestamp. | Minor | **Fixed** (`ed5c51d`); retested §4.2 |
| Q5 | The "Two quick things" consent screen after sign-in can be left by opening another page. The 18+ declaration is still enforced by the database (T30); Terms acceptance is not enforced server-side (open finding F-10). | Minor (see F-10) | **Fixed** in the web app (`ed5c51d`: the consent screen replaces every page except sign-in, legal pages and account deletion); retested §4.2. Server-side Terms enforcement is still F-10 |
| Q6 | The appeals queue shows Uphold / Reverse to the moderator whose decision is appealed; the server refuses correctly, but the buttons could be hidden. | Minor | **Fixed** (`ed5c51d`); retested §4.2 |
| Q7 | If attaching an image fails after the message was created, the message stays as an empty photo-only message. | Minor | **Fixed in code** (`ed5c51d`: the message is unsent and the upload removed); reviewed, not reproducible in the browser |


### 4.2 Fix-pass retest (2026-12-12, about 10:05–10:20 UTC)

Lovable's agent fixed F-30, F-31 and Q1–Q7 in one client-only change (commit `ed5c51d`; no database change). The affected journeys were run again on that build against the live backend, with three freshly created QA accounts (same set-up as §1). Screenshots: `screenshots/fix-f01-*.png` … `fix-f13-*.png`.

| Finding | What was done | Observed | Result |
|---|---|---|---|
| F-30 | Opened `/join/QAINVALID1` signed out | Invite stored as `{code, at}` (code and timestamp) in session and local storage | Pass |
| F-30 | Signed in, accepted the consent step, finished onboarding | Back on the invite page with **Join** and **Not now**; nothing joined automatically; the stored copy was cleared | Pass (`fix-f04`) |
| F-30 | Stored a fresh invite, signed out from Settings | Stored invite removed | Pass |
| F-30 | Stored an invite dated 25 hours ago while signed out, then signed in | Landed on `/home`, not on the invite; the stale value was removed | Pass (`fix-f06`) |
| Q2 | Pressed **Join** on the invalid code | "This invite link isn't valid or has expired." (the server answered 400 INVALID_INVITE) | Pass (`fix-f05`) |
| Q5 | After sign-in, opened `/home`, `/messages`, `/admin` and `/onboarding` without answering the consent step | The "Two quick things" step was shown instead of each page; `/legal/privacy` stayed readable; after ticking both boxes onboarding started | Pass (`fix-f02`, `fix-f03`) |
| Q1 | Amara sent a Hodi to Kofi; Kofi said Karibu and replied | The "Waiting for QA Kofi to say Karibu" banner disappeared on Amara's open screen when the reply arrived, without reload | Pass (`fix-f07`, `fix-f08`) |
| F-31 | Amara sent a photo, then unsent it from the message menu | Storage listing of the conversation folder: 1 file after sending, **0 files** after unsending; both sides show "Message unsent" and no image (the only remaining image on Kofi's screen is Amara's public avatar) | Pass (`fix-f09`–`fix-f11`) |
| Q4 | The moderator opened a new report | The snapshot shows "Created at 12 Dec 2026, 10:15" instead of an ISO timestamp | Pass (`fix-f12`) |
| Q6 | The moderator removed the post (Spam, with a statement of reasons); Amara appealed from the decision notice; the same moderator opened Appeals | The appeal is listed with "A different moderator must review this appeal." and no Uphold / Reverse buttons | Pass (`fix-f13`) |
| Q7 | — | Not reproducible from the browser (needs the attachment insert to fail); covered by code review of `Conversation.tsx` | Not run |
| Q3 | — | Not part of the fix pass; React warning #418 still appears when the static bundle starts on a path other than `/` | Open |

Console and network: only React warning #418 (Q3), the expected 400 for the invalid invite and the expected 403 on sign-out after account deletion.

## 5. Android

Debug APK, unsigned release APK and AAB were built from the **step-2C** web app on 2026-12-12 (versionCode 2, 0.2.0) and rebuilt after the fix pass (Lovable `ed5c51d`, versionCode 3, 0.3.0, [`../tech/android-build.md`](../tech/android-build.md) §7.3), and checked statically: package, SDK levels, signing, permissions, exported components, manifest hardening and the bundled web app ([`../tech/android-build.md`](../tech/android-build.md) §7.2). The bundle inside the APK is the same `dist-mobile/` that passed the browser journeys in section 4. No emulator or device is available in this environment, so **nothing has been run on Android yet**: native behaviour (back button, keyboard, status bar, splash, offline banner, share sheet, haptics, deep links, push) is untested (blocker OB-26).

## 6. Clean-up

Done on 2026-12-12 at about 09:10 UTC; the database was checked afterwards with one read-only query.

- All three QA accounts were deleted **through the app** (journey 12), which also tested deletion: the post with its image, reaction and comment, the avatar, the online event, the community membership (member count back to 4) and all notifications of the QA accounts are gone; the five chat messages were kept as erased rows (no sender, no text) and their attachment rows are gone; the moderation record and the report stayed without names, as the deletion page says.
- Result of the check: **8 auth users (all demo), 0 non-demo profiles, 0 QA accounts, 0 storage objects created during QA**.
- Then removed by hand (one statement, approved in the Lovable tool): the now-empty QA conversation, and the anonymised QA report and its moderation action, so that pre-launch moderation statistics hold no test cases. Four audit-log entries (one moderation action, three account deletions; no personal data) were kept.
- Still in storage: one `chat-media` file left by Lovable's own test chat on 2026-12-12 at 08:18 UTC, before this QA run (its conversation and its uploader no longer exist). Since F-29 no member can open it; it needs the Storage API or the clean-up job (B14).

**Retest clean-up (§4.2), about 10:20 UTC.** The three retest accounts were deleted through the app again. A read-only check found 8 auth users (all demo), 0 QA accounts, 0 non-demo profiles, the QA post gone, the appeal gone, 3 erased messages without attachments, and in `chat-media` only the one older file above (no file from the retest). Then removed by hand (one statement, approved in the Lovable tool): the empty retest conversation, the anonymised report and its moderation action (1 each). Audit-log entries were kept. The database check before the retest also showed no account left over from Lovable's own browser check of the fix pass.
