# Hodi — testing report

Status: **in progress** (2026-12-12). Sections 1–3 are complete; the browser journeys (section 4) run after Lovable step 2C and are filled in below as they are done. Nothing in this file is a projection: every result was observed, and anything not run is marked as such.

## 1. Test setup

| Item | Value |
|---|---|
| Backend | Lovable Cloud (managed Supabase, PostgreSQL 17) of project `7678654f-5f6f-4da9-b5b0-c5a23956bb97`: the real, shared backend of web and Android app |
| Clients used | `fetch` against the public REST, Auth and Storage endpoints with the publishable (anonymous) key; Playwright Chromium for the browser journeys |
| Test accounts | Three accounts created for QA only, flagged `is_demo = true`, on reserved `example.com` addresses (no email is sent): `qa_amara` and `qa_kofi` (members), `qa_mod` (moderator). Passwords exist only in the tester's environment, never in this repository. The accounts are deleted after QA (section 6). |
| Not used | Real users' data. The database held no real (non-demo) accounts when QA started. |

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

## 4. Browser journeys

Not run yet: they need the web app after Lovable step 2C (messages, notifications, Admin Center). Planned journeys, all on a phone viewport (Pixel 7) against the live backend, with screenshots in [`screenshots/`](screenshots/):

1. Signed-out visitor: landing, public community and event pages, protected pages redirect to sign-in.
2. Sign-in, onboarding, edit profile.
3. Post to the feed, react, comment.
4. Join a community; create an event; RSVP; online meeting link shown only after RSVP.
5. Map and search.
6. Two-account messaging: `qa_amara` says Hodi to `qa_kofi`, Kofi sees a request, accepts with Karibu, replies; Amara sees the reply.
7. Block and report from a conversation; the moderator handles the report in the Admin Center with a statement of reasons.
8. Settings: data export, privacy settings, account deletion page.

## 5. Android

Debug APK, unsigned release APK and AAB were built from the step-2A web app and checked statically ([`../tech/android-build.md`](../tech/android-build.md) §7.1). The build from the finished web app follows after step 2C (§7.2). No emulator or device is available in this environment, so nothing has been run on Android yet (blocker OB-26).

## 6. Clean-up

To be done after section 4: delete the three QA accounts and everything they created (posts, messages, conversations, uploads), then confirm that the database again holds 0 non-demo accounts.
