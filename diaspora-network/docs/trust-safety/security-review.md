# Hodi: Security and Privacy Review of the Implemented System

| | |
|---|---|
| Status | Draft v0.1, internal design and code review, **not a penetration test** |
| Date | 2026-12-11 |
| Scope | `supabase/schema/001_core.sql`–`008_demo_seed.sql`, `supabase/test/`, `app/` (Capacitor Android shell), `docs/tech/*.md` |
| Not in scope | The Lovable frontend source (not in this repository), the live Lovable Cloud / Supabase project configuration, hosting infrastructure, third-party SDKs |
| Reviewer | Documentation review prepared with AI assistance for the owner; no independent security firm has reviewed Hodi yet |
| Related | `docs/trust-safety/trust-safety-playbook.md`, `docs/product/prd.md`, `docs/legal/compliance-assessment.md` §3.4, §6.4, §13 |

> The repository is public. This document contains no secrets, keys, hostnames of private systems or personal data. Do not add any.

---

## 1. Summary

Hodi's backend puts authorization in the database: row-level security (RLS) on all 37 tables (102 policies), `SECURITY DEFINER` functions with pinned `search_path` for every privileged operation, triggers that protect server-owned columns, least-privilege `EXECUTE` grants and storage policies per bucket. A 40-case authorization and behaviour test suite passes on PostgreSQL 16 with a Supabase stub (clean build and re-apply, 2026-12-12, §8); the 36-case version of the suite passed on the live Lovable Cloud database on 2026-12-11 (`docs/qa/rls-cloud-run.md`).

The design is sound for a pre-launch MVP. The first pass found **one high-severity functional defect** (group chats fail, F-01), **three medium findings** (group invitations bypass messaging safety once F-01 is fixed, F-02; helper functions leak hidden memberships, RSVPs, blocks and staff identity to anyone, F-03; link-blocklist gaps, F-04) and a set of low and informational items (§6). Several issues found earlier in development were fixed and are covered by tests (§9). **Update 2026-12-11/12:** F-01–F-08, F-11 (database part), F-18, F-19, F-22, F-23, F-25 and the 18+ part of F-10 are fixed with tests; the status of every finding is in the §6 table.

The main **release blockers** are not in the code: authentication settings (email confirmation, CAPTCHA, leaked-password protection, MFA for staff), a second super admin and break-glass procedure, custom SMTP, a scheduled retention job, a DPIA, a dependency audit and a penetration test of the live project before public launch (§7).

**Severity scale.** *High*: likely to cause serious harm to users or block launch. *Medium*: exploitable by an ordinary user or visitor with meaningful privacy or safety impact. *Low*: limited impact or needs unusual conditions. *Info*: hardening or design note. Ratings are qualitative (likelihood × impact) and should be re-assessed in the penetration test.

---

## 2. Method

1. Read the schema, helper functions, triggers, RLS policies, RPCs, storage and realtime configuration, and the Android project files.
2. Applied the schema to a scratch PostgreSQL 16 database using the repository's stub (`supabase/test/000_supabase_stub.sql`, which emulates `auth.uid()`, `auth.role()`, the `anon`/`authenticated` roles, `storage.objects` and `storage.foldername`) and ran `supabase/test/rls_security_tests.sql`: **30 passed** (the suite at the time of the review; it has since grown to 43 tests, all passing locally and on Lovable Cloud, see §8).
3. Ran additional, throw-away probe scripts (not committed; each ran in one transaction that was rolled back) to confirm or reject suspected gaps. Results are quoted in the findings as "verified locally 2026-12-11".
4. Queried the catalog for RLS coverage, function grants and `search_path` pinning (§5).

**Limits.** The stub is not Supabase: PostgREST, GoTrue (Auth), Storage API and Realtime authorization were not exercised. The schema changed during the review day (several fixes landed in the working tree); results reflect the files as of 2026-12-11 ~22:40 UTC. Re-run the suite after every schema change.

---

## 3. System overview and trust boundaries

```
 Web app / PWA (Lovable)      Android app (Capacitor WebView, bundled assets)
        │  publishable (anon) key + user JWT                 │
        ▼                                                    ▼
 ┌──────────────────────── Lovable Cloud (Supabase) ─────────────────────────┐
 │ Auth (email/password, Google)  PostgREST (tables + RPC)  Storage  Realtime │
 │                └──────────── PostgreSQL: RLS, triggers, SECURITY DEFINER ──┘
 │ service role: server-only (Edge Functions, SQL console) — never in clients │
 └────────────────────────────────────────────────────────────────────────────┘
        │ planned: FCM HTTP v1 (push)      external: OpenFreeMap tiles, Google Sign-In
```

| Boundary | Trust assumption |
|---|---|
| Client → PostgREST/Storage/Realtime | **Untrusted.** Every request carries either the `anon` role or an `authenticated` JWT. All authorization happens in the database. |
| `anon` role | Untrusted and **never** treated as internal (§5.4). May read only public communities, public events, public profiles, approved businesses, map and city aggregates. |
| `authenticated` role | Untrusted beyond its own `auth.uid()`; RLS and triggers enforce ownership, membership, blocks and account standing. |
| Staff (`moderator`, `admin`, `super_admin` in `user_roles`) | Trusted for moderation within RPC checks; **no** path to private messages (§5.8). |
| Service role / SQL console / migrations | Fully trusted. Only server-side; required for `bootstrap_super_admin`, `purge_demo_data`, `run_retention`. |
| Lovable Cloud / Supabase as processor | Trusted processor under a DPA (to be concluded and recorded; `compliance-assessment.md` §3.9). |

---

## 4. Assets and data sensitivity

| Asset | Sensitivity | Why |
|---|---|---|
| Private messages and chat images | High | Confidentiality of communications (TDDDG § 3 if NI-ICS [COUNSEL]); may reveal health, sexuality, residence status |
| Heritage tags | High (GDPR Art. 9 risk) | May reveal ethnic or national origin; consent-gated |
| Membership of faith, country, culture, language or LGBTQ+ communities; hidden memberships | High | May reveal religion, origin or sexuality |
| RSVPs to faith or sensitive events | High | Same as above, plus physical location at a time |
| Blocks | Medium | Reveal conflict between people |
| Account standing and moderation history | Medium | Reputation, possible harassment target |
| Staff identity (who is a moderator) | Medium | Targeting of moderators |
| Email addresses, auth credentials | High | Account takeover |
| Report snapshots | Medium–High | Copies of possibly harmful or personal content |
| Event addresses | Medium | Private homes |

---

## 5. Controls implemented

### 5.1 Row-level security on every table

- RLS is enabled on **all 37 tables** in `public` (`004_rls.sql` top loop); catalog check: 37/37 with `rowsecurity = true`, **102 policies**.
- Tables with no client access at all: `rate_limit_events` (no policies).
- Read policies combine ownership, visibility, membership (`can_view_community_content`), follow relationships, block checks (`is_blocked_between`, both directions) and staff role (`is_staff`).
- Signed-out visitors (`anon`) only have explicit policies for public communities, public events, `public` profiles, approved businesses, cities and feature flags (test T24).

### 5.2 Least-privilege `EXECUTE` grants

PostgreSQL grants `EXECUTE` on new functions to `PUBLIC` by default, and PostgREST exposes every function in `public` as an RPC. `005_rpc.sql` (final block) therefore revokes `EXECUTE` from `PUBLIC` and `anon` on every function in the schema, grants it back to `authenticated` except for server-only functions, and re-grants `anon` only where needed.

| Group | Functions | Callable by |
|---|---|---|
| Server-only | `_apply_moderation`, `enforce_rate_limit`, `notify_user`, `write_audit`, `bootstrap_super_admin`, `purge_demo_data`, `run_retention` | Service role / SQL console only (catalog check) |
| Public read RPCs | `get_map_items`, `get_city_activity` | `anon`, `authenticated` |
| RLS predicates and trigger functions | e.g. `is_blocked_between`, `is_community_member`, `can_view_attendee`, `has_role` | `anon` and `authenticated` (needed because policies call them) — **see F-03** |
| Everything else (user and staff RPCs) | e.g. `start_direct_conversation`, `mod_resolve_report` | `authenticated`; staff RPCs additionally check the role inside (`_require_staff`, `is_admin`) |

All **79** `SECURITY DEFINER` functions pin `search_path` (catalog check: none without it), preventing search-path hijacking.

### 5.3 Protected columns

`BEFORE INSERT/UPDATE` triggers in `003_triggers.sql` overwrite or revert fields that clients must not control:

| Table | Server-owned fields | Trigger |
|---|---|---|
| `profiles` | `is_verified`, `is_demo`, `id`, `created_at`, existing `referred_by` | `protect_profile` (T01) |
| `posts`, `comments`, `events`, `event_comments` | author/organizer, counters, `removed_at`/`removed_reason`, `is_demo`, `is_featured` | `before_post`, `before_comment`, `before_event`, `before_event_comment` (T25) |
| `community_members` | role, status on insert; role/status changes only via `manage_community_member` | `before_member_insert`, `block_member_update` (T05, T07) |
| `businesses` | `status`, `is_verified`, `is_featured`, `owner_id`; material edits reset to `pending` | `before_business` (T21) |
| `conversation_participants` | status, role | `protect_participant` |
| `reports`, `appeals` | reporter/appellant, status, snapshot, resolver | `before_report`, `before_appeal` (T18, T28) |
| `notifications` | everything except `read_at` | `protect_notification` |
| `consent_records`, `push_tokens`, `saved_posts`, `profile_heritage` | `user_id` forced to `auth.uid()` | `force_owner_user_id` |
| `user_roles` | no client writes; only `admin_set_role` | RLS (T02) |

### 5.4 `is_internal()` and why `anon` is never trusted

Server-side code sometimes needs to write protected columns (e.g. counters, moderation fields). It signals this with a transaction-local setting:

```sql
-- 003_triggers.sql
select coalesce(current_setting('app.internal', true), '') = 'on'
    or (auth.uid() is null and coalesce(auth.role(), '') not in ('anon', 'authenticated'));
```

- `app.internal` is set with `set_config(..., true)` (transaction-local) only inside `SECURITY DEFINER` functions and reset before they return. Clients cannot call `set_config` through PostgREST because `pg_catalog` is not an exposed schema [verify in the penetration test].
- A missing user id alone is **not** enough: API callers using the publishable key without a session also have `auth.uid() = null`, but their role is `anon`. Only callers with no end-user role (service role, SQL console, migrations) count as internal. Test T24h asserts that `anon` is never internal.

### 5.5 Rate limits

`enforce_rate_limit(user, action, max, window)` (`002_helpers.sql`) counts rows in `rate_limit_events` and raises `RATE_LIMITED`; staff are exempt. Limits per action are listed in `docs/product/prd.md` §5.2 (e.g. posts 10/10 min, messages 60/min, cold DMs 20/day, reports 20/h). Test T15. Rows are deleted after 2 days by `run_retention()` (once scheduled) and on account deletion.

### 5.6 Storage

| Bucket | Public | Size / types | Policies (`006_storage_realtime.sql`) |
|---|---|---|---|
| `avatars`, `covers` | Yes (served by URL) | 5 MB / 8 MB, JPEG, PNG, WebP | Write, update, delete only in `<uid>/`; listing only of the own folder, so nobody can enumerate other users' files (T29) |
| `post-media` | No | 10 MB, + GIF | Write in own folder; **read by any signed-in user** (F-08) |
| `chat-media` | No | 10 MB, + GIF | Read for participants (`active` or `request`) of the conversation in the path, **only while the file is attached to a message there that has not been unsent or removed** (F-29); the uploader can always read their own files; insert for active participants; delete by owner (T26, T43); staff read only for images listed in a message report snapshot (`hodi_chat_media_reported`) |

Private files are displayed through **signed URLs** valid for 3,600 s (`docs/tech/api.md`). Size limits and MIME allow-lists are set on the buckets.

### 5.7 Messaging confidentiality

- Conversations, participants, messages and attachments are readable only by participants (T12). Request recipients can preview messages and images before accepting.
- **No staff access:** there is no RLS path for staff to conversations, participants or messages (T13), and no Admin Center function returns them. Staff see a message only as a report snapshot filed by a participant: text plus the image paths, and the storage policy then allows opening exactly those images.
- Read receipts are reciprocal (`get_read_receipts`); other participants cannot read `last_read_at` or `muted_until` directly (column privileges, T27). `conversation_participants` is not published to Realtime.
- Unsent or removed messages have their text erased and their attachment rows deleted (`after_message_erased`).
- Not end-to-end encrypted; the product must not claim E2EE.

### 5.8 Consent enforcement

- Heritage tags require a current `heritage_affiliations` consent (`check_heritage_consent`, `CONSENT_REQUIRED`), default to `private`, and are deleted when consent is withdrawn (`on_consent_record`) (T16).
- Withdrawing `push_notifications` consent deletes push tokens.
- Terms/Privacy/18+ consents are recorded by the client but not required by the database before content creation (F-10).

### 5.9 Location privacy and k-anonymity

- Users never appear on the map; the app requests no location permission.
- Communities are placed at the city centroid plus a deterministic offset (~±2.8 km); hidden communities are excluded (`get_map_items`).
- `get_city_activity` returns member counts below 10 as 0 (k = 10) (verified locally: a small city shows 0). Residual: F-16.

### 5.10 Moderation integrity

- Every action requires a policy ground and a reason (≥ 5 characters), is recorded in `moderation_actions` with `automated = false`, written to `audit_logs`, and produces a statement-of-reasons notification with trigger, automation flags, scope and redress (`_apply_moderation`).
- Staff accounts can only be sanctioned by a `super_admin`.
- Appeals are decided by a different moderator (exception: `super_admin`), are open to the affected user and the reporter, and reversals are applied by the system (T18, T28).
- Role changes follow a hierarchy (`admin_set_role`: admins grant `moderator` only).

### 5.11 Data-subject rights

- `export_my_data()` returns a JSON export of the user's data, including storage paths of their images (T23).
- `delete_my_account()` erases sent message text and attachment rows, deletes organised events and owned businesses, hands owned communities to the next active admin/moderator/member, removes rate-limit rows and the user's id from audit logs, then deletes the Auth user (cascade) (T23–T23f).

### 5.12 Android app hardening

| Setting | Value | Where |
|---|---|---|
| Backups | `allowBackup="false"`, `fullBackupContent="false"`, `dataExtractionRules` excluding all domains for cloud backup and device transfer | `AndroidManifest.xml`, `res/xml/data_extraction_rules.xml` |
| Cleartext traffic | `usesCleartextTraffic="false"`; `allowMixedContent: false` | Manifest, `capacitor.config.ts` |
| WebView debugging | `webContentsDebuggingEnabled: false` | `capacitor.config.ts` |
| Origin | `androidScheme: 'https'` (secure context for the bundled app) | `capacitor.config.ts` |
| Code shrinking | `minifyEnabled true`, `shrinkResources true` | `app/build.gradle` |
| Permissions | Declared by the app: `INTERNET`, `POST_NOTIFICATIONS` (asked in context). Added by the Capacitor plugins in the merged manifest (dry-run build 2026-12-12, `aapt dump badging`): `VIBRATE` (haptics), `ACCESS_NETWORK_STATE` (network status), `WAKE_LOCK` and `com.google.android.c2dm.permission.RECEIVE` (push via Firebase). No location, contacts, phone, SMS, camera or storage permissions | Merged manifest |
| Exported components | Main activity only (launcher + deep links); FileProvider not exported and limited to `Pictures/` and `cache/share/` | Manifest, `res/xml/file_paths.xml` |
| SDK levels | minSdk 26, compile/target 37 | `variables.gradle` |
| Deep links | Custom scheme `media.butterweiche.hodi://`; verified App Links prepared but commented out until a domain exists | Manifest (F-12) |

---

## 6. Open findings

Status as of 2026-12-12 (fifth pass, after reviewing the web app's phase 2C report; every database fix below is covered by an automated test, and the web-app fixes F-30 and F-31 were retested in the browser (`docs/qa/testing-report.md` §4.2); all 44 tests pass locally and, in a full run on 2026-12-12, on the live Lovable Cloud database — `docs/qa/rls-cloud-run.md`). IDs are stable; other documents refer to them.

| ID | Title | Severity | Status |
|---|---|---|---|
| F-01 | Group chat creation and adding members fail with a type error | **High** (functional) | **Fixed** 2026-12-11 (T31) |
| F-02 | Group invitations bypass DM policy, cold-DM limit and the 3-message cap | Medium (latent until F-01 is fixed) | **Fixed** 2026-12-11 (T31) |
| F-03 | Helper functions reveal hidden memberships, RSVPs, blocks, staff identity and account standing | Medium | **Fixed** 2026-12-11 (T32) |
| F-04 | Link blocklist not applied to several fields | Medium | **Fixed** 2026-12-11 (T33) |
| F-05 | Approved business listings could be edited without re-review | Medium | **Fixed** 2026-12-11 (residual in F-04) |
| F-06 | Message reports lacked images; staff could not review image abuse | Medium | **Fixed** 2026-12-11 |
| F-07 | Suspended and banned users can still react, RSVP, join and save; bans don't end sessions | Low–Medium | **Fixed** 2026-12-11 (T34, T20b); saving posts still allowed (private, no effect on others) |
| F-08 | Post images readable by any signed-in user regardless of post visibility | Low | **Fixed** 2026-12-11 (T35) |
| F-09 | Account-deletion side effects | Low | Partly fixed 2026-12-11 (attendees now notified, T23g) |
| F-10 | 18+ and Terms acceptance not enforced server-side | Low | **18+ fixed** 2026-12-11 (T30); Terms acceptance still client-recorded |
| F-11 | Realtime broadcast (typing) channels not authorised | Low | **Fixed in the database** 2026-12-11 (T36); client must join with `private: true` |
| F-12 | Custom-scheme deep links can be claimed by other apps | Low | Open (needs domain) |
| F-13 | RSVP capacity check is not concurrency-safe | Info | Open |
| F-14 | EXIF/GPS metadata only stripped client-side | Low | Open |
| F-15 | Retention job exists but is not scheduled; periods unconfirmed | Info | Partly fixed 2026-12-11 |
| F-16 | Residual re-identification through differencing of city counts | Info | Accepted (monitor) |
| F-17 | Community-moderator deletions are hard deletes without audit or statement of reasons | Low | Open |
| F-18 | Broad FileProvider path and Cordova `<access origin="*">` | Info | **Fixed** 2026-12-11 (FileProvider narrowed; Cordova access list unused) |
| F-19 | Device-to-device transfer rules not set | Info | **Fixed** 2026-12-11 (`dataExtractionRules`); verify on a device |
| F-20 | Notification excerpts outlive deleted or removed comments | Info | Open |
| F-21 | Moderation `reason` text is readable by the reporter | Info | Process control |
| F-22 | Inbox previewed the latest group message to people only invited to the group | Medium | **Fixed** 2026-12-12 (T31c2) |
| F-23 | Hidden community memberships visible through the community chat (participant list, read receipts) | Medium | **Fixed** 2026-12-12 (T39) for lists and receipts; messages a hidden member sends still show their name |
| F-24 | A super admin can decide an appeal against their own decision | Low | Open — accepted while only one staff member exists; remove the exception when a second reviewer exists (B4) |
| F-25 | Blocked accounts could not be listed by name for unblocking | Info (functional) | **Fixed** 2026-12-12 (`get_my_blocked_accounts()`, T38) |
| F-26 | Online meeting links readable by anyone who can read the event, signed-out visitors included | Medium | **Fixed** 2026-12-12 (column privileges + `get_event_online_url()`, T40) |
| F-27 | Search showed events organised by people the searcher blocked or was blocked by | Low | **Fixed** 2026-12-12 (T41) |
| F-28 | Private-event invitations sent no notification and had no rate limit | Info (functional) | **Fixed** 2026-12-12 (`notify_event_invite`, T42) |
| F-29 | Chat images stayed visible after a photo-only message was unsent or removed; participants could open uploads that were never attached to a message | Medium | **Fixed** 2026-12-12 (trigger, attach and read policies, T43); file deletion still open (B14) |
| F-30 | A community invite opened while signed out is kept on the device without expiry and applied at the next sign-in, also for a different person on a shared device | Low | **Fixed** 2026-12-12 in the web app (`ed5c51d`: 24 h expiry, Join / Not now, cleared on sign-out); retested in the browser (`docs/qa/testing-report.md` §4.2) |
| F-31 | Unsending a chat image leaves the file in storage (unreadable to others since F-29) | Low | **Fixed** 2026-12-12 in the web app (`ed5c51d`: the uploader's file is deleted after unsending; storage checked 1 → 0 files, testing report §4.2); files of messages erased by moderators or account deletion: B14 |

### F-01 Group chats fail (High, functional) — fixed

**Fixed 2026-12-11:** status values are cast to `participant_status`; group creation and adding members are covered by T31. Original finding:


- **Where:** `005_rpc.sql` `create_group_conversation`, `add_group_members`.
- **What:** inserting participants uses a `CASE` expression returning `text` into the `participant_status` enum column. Any call that adds at least one member fails with `column "status" is of type participant_status but expression is of type text`; `add_group_members` always fails. Creating a group with no members works. Verified locally 2026-12-11. No test covers group chats. The `group_chats` flag is on.
- **Fix:** cast the expression (`::public.participant_status`) and add tests for group creation, adding members, request status and leaving.

### F-02 Group invitations bypass messaging safety (Medium, latent) — fixed

**Fixed 2026-12-11** (`private.group_invite_status`, `private.add_people_to_group`): an invitee who follows the inviter or allows messages from everyone joins as `active`; with `requests` they get an invitation (`request`) that counts against the cold-DM limit (20/day) and they **cannot read the group** until they accept; with `following_only` they are not added at all; blocked users are skipped; groups are capped at 100 people on creation and when adding (`GROUP_FULL`); only group owners/admins can add people. Tested in T31. Original finding:


- **What (verified with a locally patched copy of the function):** once F-01 is fixed, any active user can add a stranger, including one with DM policy `following_only`, to a group; the stranger joins in `request` status, receives a `group_invite` notification, and the creator can post unlimited messages that the request-status member can read. The cold-DM limit (20/day) and the 3-message cap of direct requests do not apply. `add_group_members` has no 100-member cap (creation allows 100 invitees plus the creator).
- **Fix:** apply `dm_policy` to invitations (`following_only` → refuse; `requests` → invitation only), count invitations against `message_request`, hide group messages from request-status members until they accept (or apply the 3-message cap), enforce the cap in `add_group_members`. Add tests.

### F-03 Helper functions leak private relationships (Medium) — fixed

**Fixed 2026-12-11** with option (1): all predicates and internal writers moved to a `private` schema that PostgREST does not expose; `typing_allowed` (the only predicate-like RPC left in `public`) answers only about people the caller shares an active conversation with. `anon` can execute only `get_city_activity` and `get_map_items`. T32 asserts no helper remains in `public`. Original finding:


- **Where:** RLS helper functions in `002_helpers.sql` and `005_rpc.sql` are `SECURITY DEFINER`, take arbitrary user and object ids, and are executable by `anon` and `authenticated` (they must be, because policies call them), and PostgREST exposes them as RPCs.
- **What (verified locally as `anon` and as an unrelated user):**
  - `is_community_member(community, user)` returns `true` and `community_role_of` returns `member` for a **hidden** membership in a **private faith** community — while RLS correctly hides the row itself.
  - `is_event_attendee(event, user)` returns `true` for an `organizer_only` event and a user whose attendance setting is `only_me`.
  - `is_blocked_between(a, b)` reveals whether two accounts block each other (test T14e only checks the authenticated path).
  - `is_staff(user)` / `has_role(user, 'moderator')` reveal who the moderators are; `account_status_of(user)` reveals `suspended`/`banned`.
  - Others with the same pattern: `is_following`, `is_conversation_participant`, `has_any_membership`, `can_view_attendee`, `is_event_manager`.
- **Impact:** anyone who knows or enumerates user ids (they appear in public content and API responses) can learn special-category-adjacent facts (faith or origin community membership, attendance at sensitive events), targets moderators and learns who blocked whom. This undermines the hidden-membership and attendee-privacy promises.
- **Fix options:** (1) move the predicates to a non-exposed schema (e.g. `private`) and reference them from policies there — PostgREST does not expose it; or (2) make every predicate answer only about `auth.uid()` (e.g. `am_i_member(community)`) and require the caller to be one of the parties; (3) keep `has_role`/`is_staff` callable only for `auth.uid()`. Then revoke `EXECUTE` from `anon` where not needed and add tests that call each predicate as `anon` and as an unrelated user.

### F-04 Link blocklist gaps (Medium) — fixed

**Fixed 2026-12-11:** a generic trigger (`private.reject_blocked_links`) checks changed values on insert and update of profiles (display name, bio), communities (name, tagline, description, rules), events (title, description, venue, online and ticket URLs), businesses (name, description, website, Instagram, address), group titles, comment edits and announcements; bare domains are matched too. Event comments cannot be edited. Tested in T33. Original finding:


- **Where:** `contains_blocked_link` is called for new posts and post edits, new comments, new events (description), new event comments, messages and message edits.
- **What (verified locally):** links to blocked domains are **accepted** in comment edits, profile bios, event description edits, event `ticket_url` and `online_url`, community descriptions and rules. Business fields (website, description, Instagram) and group titles are not checked either; business edits now return to staff review (F-05), which limits that path.
- **Fix:** one generic check on insert **and** update for every user-controlled text and URL column; tests per table.

### F-05 Business edits after approval (Medium) — fixed

Previously an owner could change the name, website or description of an approved listing without review (verified earlier on 2026-12-11). Now `before_business` sets an approved listing back to `pending` on any material change (name, category, description, website, Instagram, address, phone) — verified locally. Residual: blocklist not applied (F-04).

### F-06 Message report evidence (Medium) — fixed

Previously the message-report snapshot held only text and staff had no way to see a reported image. Now the snapshot includes attachment paths and `hodi_chat_media_reported` lets staff open exactly those images. Removing a message remains irreversible (text erased) by design; the snapshot preserves the evidence.

### F-07 Restrictions incomplete (Low–Medium) — fixed

**Fixed 2026-12-11:** reactions, RSVPs (except withdrawing with `not_going`), community joins (incl. invite codes) and follows now require `can_post`; suspensions and bans delete the user's `auth.sessions`, so refresh tokens stop working (access tokens expire at their normal JWT lifetime). Blocking, reporting and appealing remain possible by design. Saving posts is still allowed (private bookmark, no effect on others). Tested in T34 and T20b. Original finding:


- **What (verified locally):** a **banned** user can still add reactions, RSVP, join communities and save posts (these paths do not call `can_post`); posting is correctly refused. A ban does not revoke sessions or block sign-in at the Auth level. (Reporting and appealing remain possible, which is intended.)
- **Impact:** banned harassers can keep reacting to a target's posts, appear in attendee lists and join communities.
- **Fix:** add `can_post` (or a dedicated `can_interact`) to `before_reaction`, `before_rsvp`, `before_member_insert` and the saved-posts insert policy; on `ban`, also ban the Auth user (server-side admin API from an Edge Function) and document the "read-only" vs "no sign-in" decision in the Moderation Policy. Add tests.

### F-08 Post images readable by any signed-in user (Low) — fixed

**Fixed 2026-12-11:** the `post-media` read policy allows the uploader, plus anyone who can see a post whose `post_media.storage_path` is the object (post RLS applies inside the check). Deleting storage objects when posts are purged remains a follow-up (orphan cleanup, B14). Tested in T35. Original finding:


- **What (verified locally):** the `post-media` read policy allows any `authenticated` user to read any object. Paths are random UUIDs, so exploitation needs the path, but paths leak through API responses to anyone who could once see the post (followers-only, community posts, later removed posts).
- **Fix:** read policy that resolves the object to its `post_media` row and applies the post's visibility (or serve via an Edge Function issuing signed URLs after a visibility check). Delete storage objects when a post is deleted or purged.

### F-09 Account-deletion side effects (Low) — partly fixed

Fixed on 2026-12-11: replies by other users no longer disappear when a parent comment's author deletes their account (`comments.parent_id` now `on delete set null`); rate-limit rows and audit actor ids are removed; the deletion audit entry no longer stores a hash of the user id (a hash of a known UUID is re-identifiable); owned communities are handed over. Remaining:

- `consent_records` are deleted with the account, so proof of consent is lost (compliance proposal: keep for life of consent + 3 years; PRD Q4) [COUNSEL].
- ~~Events organised by the user are deleted without notifying attendees~~ — fixed 2026-12-11: attendees of upcoming events receive an `event_cancelled` notification (T23g).
- Chat image **files** (and post images not deleted by the client) stay in storage as orphans. Since F-29 an orphaned chat image can no longer be opened by other participants, only by its uploader (and by staff while listed in a report snapshot).
- Report snapshots keep the deleted user's reported content until `run_retention()` clears them (12 months after closure).

### F-10 18+ and Terms not enforced server-side (Low) — 18+ fixed

**18+ fixed 2026-12-11:** `profiles.age_confirmed_at` is set from the signup metadata or a one-time client update, always replaced by server time, and can never be cleared; `can_post` (posting, comments, reactions, RSVPs, joins, follows) requires it (T30). **Still open:** acceptance of the current Terms version is recorded by the client in `consent_records` but not required server-side. Original finding:


Consent rows and `age_confirmed_at` are written by the client; a user who skips the client step can still post (verified locally). Google Play's UGC policy expects acceptance of terms before users can create content. Fix: a `can_post` condition requiring current `terms` and `age_18_plus` consents (with versions), plus a test.

### F-11 Realtime broadcast channels not authorised (Low) — fixed in the database

**Fixed 2026-12-11:** Realtime Authorization policies on `realtime.messages` (`hodi_conversation_channel_read` / `_write`) allow broadcast and presence on topic `conversation:<id>` only for active participants of that conversation; malformed topics grant nothing (T36, which runs against the real `realtime.messages` on Lovable Cloud). **Remaining:** the client must join with `{ config: { private: true } }` (requested from Lovable in step 2C), and if the project exposes the Realtime setting "Allow public access", the owner should turn it off so public channels cannot be used at all. Original finding:


Typing indicators use broadcast channels named `typing:<conversation_id>`; the schema defines no Realtime authorization for broadcast, and `typing_allowed` is checked by the client. Anyone who knows a conversation id could listen to or spoof typing events. Fix: Supabase Realtime private channels with policies on `realtime.messages` limited to participants, or drop the feature until then.

### F-12 Custom-scheme deep links (Low)

`media.butterweiche.hodi://auth/callback` is used for OAuth and password-reset returns. Any app can register the same scheme and intercept the redirect. Fix: use the PKCE flow for all redirects (the code is useless without the verifier), enable verified App Links (`autoVerify`, `assetlinks.json`) once `[PRODUCTION_DOMAIN]` exists, and allow only exact redirect URLs in the Auth settings.

### F-13 RSVP capacity race (Info)

`before_rsvp` counts `going` rows and compares with capacity without locking; two concurrent RSVPs for the last seat can both succeed. Impact is small (free events, no ticketing). Fix when ticketing arrives: lock the event row (`select … for update`) or use a counter with a check constraint.

### F-14 EXIF only stripped client-side (Low)

Images are re-encoded to WebP by the client (which drops EXIF/GPS), but a modified client or direct API upload can store images with GPS coordinates in `post-media` and `chat-media` (public `avatars`/`covers` too). Fix: server-side re-encode or metadata strip (Edge Function on upload, or image transformation on read) before public launch; at least for public buckets.

### F-15 Retention (Info) — partly fixed

`run_retention()` (server-only) now implements proposed periods (rate-limit events 2 days; read notifications 180 days, all 365; report snapshots cleared 12 months after closure; removed posts and comments purged after 6 months unless an appeal is open; audit logs 3 years; done feedback 2 years). It is **not scheduled** and the periods await owner/DPO sign-off (`data-retention-policy.md`). Removed events, communities and moderation records have no retention rule yet.

### F-16 k-anonymity residual (Info)

Counts below 10 are hidden, but differencing over time (a city moving from 0 to 10 after one join) or across aggregates can reveal small changes. Acceptable for city-level counts; do not add finer-grained public aggregates (per community category, per neighbourhood) without the same review.

### F-17 Community-moderator deletions (Low)

Community owners, admins and moderators delete posts and comments with a hard `DELETE` (RLS allows it). There is no audit entry, no statement of reasons to the author, no evidence kept and no appeal. Mitigation now: organiser guidelines ask moderators to report possibly illegal content to Hodi instead of deleting it (playbook §14). Fix (tooling v2): soft removal with reason, audit and author notification.

### F-18 Android path and origin breadth (Info) — fixed

**Fixed 2026-12-11.** `file_paths.xml` now exposes only `external-files-path` `Pictures/` (the folder Capacitor's WebChromeClient uses for camera captures from `<input type="file" capture>`) and `cache-path` `share/`. `config.xml` is generated by `npx cap sync` and only configures Cordova plugins; the project installs no Cordova plugins, and Capacitor does not enforce the Cordova `<access>` list (in-app navigation is governed by `server.allowNavigation`, which is not set). The file is left as generated. Original finding:

`file_paths.xml` exposes `external-path` and `cache-path` with `path="."` through the (non-exported) FileProvider, and the Cordova `config.xml` contains `<access origin="*"/>`. Neither is exploitable on its own, but both are broader than needed. Fix: narrow FileProvider paths to the folders the app uses; restrict the Cordova access list or confirm it is unused by Capacitor.

### F-19 Device-to-device transfer (Info) — fixed

**Fixed 2026-12-11.** `res/xml/data_extraction_rules.xml` excludes the `root`, `file`, `database`, `sharedpref` and `external` domains for both `<cloud-backup>` and `<device-transfer>`, and the manifest references it with `android:dataExtractionRules` (Android 12+). `allowBackup="false"` and `fullBackupContent="false"` stay for Android 8–11. Still to do: confirm on a physical Android 12+ device that a device-to-device transfer does not carry the session. Original finding:

On Android 12+, `allowBackup="false"` may not exclude device-to-device migration for apps targeting API 31+, which could copy the WebView's stored session. Fix: add `android:dataExtractionRules` excluding all domains for cloud backup and device transfer (verify against current Android documentation).

### F-20 Notification excerpts (Info)

`comment` notifications store the first 120 characters of the comment. When the comment is deleted or removed, the excerpt stays in the recipient's notification until retention removes it (180/365 days). Fix: delete or redact related notifications on comment deletion and removal.

### F-21 Reasons visible to reporters (Info)

Reporters can read the `moderation_actions` row for decisions on their reports (needed for DSA Art. 20 complaints), including the free-text `reason` written for the affected user. Control: moderators write reasons that contain no personal data beyond what the reporter already knows (playbook §8.1). Optional fix: a separate reporter-facing summary field.

### F-22 Group-invite inbox preview (Medium) — fixed

Found while syncing the legal drafts with the code. `get_inbox()` is `SECURITY DEFINER` and returned `last_message_body` and `last_message_sender` for every conversation the caller was in, including group chats where the caller only holds an invitation (`status = 'request'`), although RLS hides those messages until the invitation is accepted. **Fixed 2026-12-12:** both columns are `null` for group/community rows in `request` status (direct message requests keep their preview, because the recipient may read a direct request before answering). Test T31c2.

### F-23 Hidden memberships in community chats (Medium) — fixed for lists and receipts

`set_membership_hidden()` hid a member from the community's member list, but every community member is also a participant of the community chat, and `participants_read` and `get_read_receipts()` listed all participants. **Fixed 2026-12-12:** `private.can_see_participant()` hides participants whose membership is hidden from other members (themselves, staff and the community's moderators still see them); used by `participants_read` and `get_read_receipts()`. Test T39. Residual: a hidden member who writes in the community chat is visible as the sender of their messages — the app should say so next to the "Hide my membership" switch.

### F-24 Super admins may review appeals against their own decisions (Low)

`mod_resolve_appeal()` refuses a moderator reviewing their own decision, except for `super_admin`. This keeps appeals answerable while the operator has a single staff member, but it contradicts the playbook's "different moderator" principle. Fix when a second reviewer exists (B4): remove the exception, or require a second super admin.

### F-25 Blocked-accounts list (Info, functional) — fixed

Profiles RLS hides blocked users from the blocker too, so Settings → Blocked accounts could only show "@unknown". **Fixed 2026-12-12:** `get_my_blocked_accounts()` returns id, username, display name, avatar and block date for the caller's own blocks only (never who blocked the caller; not callable by `anon`). Test T38.

### F-26 Online meeting links exposed (Medium) — fixed

Found while reviewing the web app's events pages. `events.online_url` (the video-call link of an online event) was an ordinary column, so anyone allowed to read the event row — for public events every signed-in member and every signed-out visitor through the anonymous key — could read the link without RSVPing. Organisers reasonably expect only attendees to get it; a leaked link invites gate-crashing and harassment ("zoom-bombing"). **Fixed 2026-12-12:** `anon` and `authenticated` have `SELECT` on every `events` column except `online_url` (a `select *` on events now fails, so clients name their columns); `get_event_online_url(p_event)` returns the link to the organiser, event managers and staff, and to signed-in attendees whose RSVP is `going` or `interested` on a scheduled, not-removed event, unless a block separates them from the organiser. Writing the link on insert/update is unchanged. Test T40. Residual: anyone can RSVP "interested" to a public event and then read the link — organisers who need a closed call should make the event private (invitation only) or use the call provider's waiting room.

### F-27 Search ignored blocks for events (Low) — fixed

`search_all()` filtered blocked people out of profile results but not events they organised. **Fixed 2026-12-12:** event results skip organisers on either side of a block. Every search section also returns `is_demo`, so the app can label demo content in search results as everywhere else. Test T41.

### F-28 Private-event invitations (Info, functional) — fixed

Organisers could insert `event_invites` rows (RLS already limited this to event managers and refused blocked invitees), but the invitee was never told and nothing limited invitation volume. **Fixed 2026-12-12:** trigger `notify_event_invite` sends an `event_invite` notification (event title and start time in `data`) for scheduled, not-removed events and enforces 100 invitations per user per day (`RATE_LIMITED`). Test T42 also confirms that only event managers (organiser, community moderators, staff) can invite and that the private event becomes visible to the invitee only.

### F-29 Chat images after unsend or removal (Medium) — fixed

Found while reviewing the web app's phase 2C report, which noted that unsending only clears the text. Two gaps: (1) attachment rows were deleted only when a message's **text** was erased, so unsending, or a moderator removing, a photo-only message (no text) left the attachment row, and the image stayed visible to every participant; (2) the `chat-media` read policy let any participant open **any** file under the conversation's folder, including uploads that were never attached and images of unsent messages. **Fixed 2026-12-12:** the `after_message_erased` trigger also fires when `deleted_at` is set; `attachments_insert` requires the file to be the sender's own upload on a message that is not deleted (no re-attaching someone else's or an unsent image); `hodi_chat_media_read` lets participants open a file only while it is attached to a live message of that conversation, and lets the uploader open their own files (so the app can delete them). Test T43 (seven assertions). Residual: the **file** itself stays in storage until deleted — by the app on unsend (requested from the web app), or by the clean-up job (B14). Staff access via report snapshots (`hodi_chat_media_reported`) is unchanged.

### F-30 Pending invite on shared devices (Low) — fixed in the web app

Found in browser QA (journey 3). The web app keeps a community invite opened while signed out in `localStorage` with no expiry and joins the next account that signs in on that device. On a shared or borrowed phone, someone else could be joined to a community they never chose; for a private faith or support community that membership can itself be sensitive. Fix in the web app: expire the stored code after 24 hours, keep it only in the tab that opened it where possible, and show the community with a Join button instead of joining automatically. **Fixed 2026-12-12** (Lovable commit `ed5c51d`): the stored value carries a timestamp and is ignored and removed after 24 hours; after sign-in the person returns to the invite page and must press **Join** (or **Not now**); the value is cleared on sign-out, after use and when declined. It is still written to `localStorage` as well as `sessionStorage`, so that an email-confirmation link opened in a new tab can resume it; with the expiry and the explicit Join step this is acceptable. The invite page cannot show the community's name before joining, because invite codes are readable only by community moderators. Retested in the browser (testing report §4.2).

### F-31 Chat image files after unsend (Low) — fixed in the web app

After F-29, an unsent image can only be opened by its uploader, but the file stays in storage. The uploader's delete is allowed by the storage policy (checked live, B12), so the web app should delete the file when unsending; files of messages erased by moderators or account deletion need the clean-up job (B14). **Fixed 2026-12-12** (Lovable commit `ed5c51d`): unsending reads the message's attachment paths, unsends, then deletes the files; if attaching a photo fails after the message was created, the message is unsent and the upload removed (Q7). Retested: storage listing 1 file → 0 files after unsending (testing report §4.2).

---

## 7. Release blockers and open risks

### 7.1 Before closed beta

| # | Item | Notes |
|---|---|---|
| B1 | ~~Fix F-01 and F-02~~ **done** 2026-12-11 | T31 passes locally and on the live database |
| B2 | Auth settings: **email confirmation on**, **leaked-password protection on**, minimum password length ≥ 10, **CAPTCHA** on sign-up and password reset | Live project settings |
| B3 | **MFA (TOTP) for all staff accounts**; staff RPCs check the session's assurance level (`aal2`) | Code change + settings |
| B4 | **Second super admin** and a written **break-glass procedure** (hosting-provider owner access with hardware-key MFA, key rotation steps) | Single point of failure today |
| B5 | **Custom SMTP** with SPF, DKIM, DMARC on `[PRODUCTION_DOMAIN]` for auth and safety emails | Default sender is rate-limited and not branded |
| B6 | Exact redirect URL allow-list and PKCE for OAuth/password reset (F-12 part 1) | Auth settings |
| B7 | Demo data purged (`purge_demo_data()`), `bootstrap_super_admin` run once and then revoked | SQL console |
| B8 | Secrets: service role key only in server-side environments; rotate any key ever pasted into chats, tickets or the repo; enable secret scanning on the public GitHub repository | Process |
| B9 | DPA with Lovable / Supabase recorded; EU region confirmed | `compliance-assessment.md` §3.9 |

### 7.2 Before public launch

| # | Item | Notes |
|---|---|---|
| B10 | F-03, F-04, F-07, F-08 and the 18+ part of F-10 **done** 2026-12-11 (T30–T35); still open: Terms acceptance server-side (F-10), EXIF stripping server-side (F-14) | Tests for each |
| B11 | **Penetration test** of the live project (PostgREST, RPCs, Storage, Realtime, Auth flows, Android app) by an independent tester; fix high findings | Scope this document's §6 as input |
| B12 | **DPIA** completed (`compliance-assessment.md` §13 screening says required) and DPO appointed `[DPO_NAME_AND_CONTACT]` | Legal |
| B13 | **Dependency audit**: `npm audit` / OSV scan of the web app and Capacitor plugins, Gradle dependency check; Dependabot or equivalent on the repository; pin versions | Web app source lives in the Lovable project (no GitHub link yet); connect it to a repository so it can be scanned |
| B14 | **Storage orphan cleanup**: delete post and chat images when posts are deleted/purged, messages unsent/removed, accounts deleted | Edge Function or scheduled job |
| B15 | **Push credentials**: FCM service-account JSON stored only as an Edge Function secret, least-privilege service account, payloads without message content, token deletion on sign-out and consent withdrawal | Blocked on owner's Firebase project |
| B16 | Schedule `run_retention()` (pg_cron) with signed-off periods (F-15) | |
| B17 | Monitoring and alerting: failed sign-ins spike, rate-limit spikes, error rates; database backups / point-in-time recovery enabled and a restore tested | Depends on plan |
| B18 | Web security headers for the production domain: CSP (allow Supabase, OpenFreeMap, Google Sign-In only), HSTS, `X-Content-Type-Options`, `Referrer-Policy`, `frame-ancestors 'none'` | Lovable hosting configuration |
| B19 | Realtime private channels for typing (F-11) or feature off | Database policies done (T36); client joins with `private: true`; owner turns off public channel access |
| B20 | Verified App Links (F-12 part 2) | Needs domain |
| B21 | Incident response and breach-notification runbook rehearsed (playbook §15.4) | Tabletop exercise |

### 7.3 Accepted or monitored risks

- No end-to-end encryption (deliberate; messages are encrypted in transit and at rest by the provider).
- Self-declared 18+ without age assurance (`compliance-assessment.md` §3.3, §6.6) — revisit when JuSchG § 24a applies.
- k-anonymity residual (F-16).
- Single region / single provider dependency (Lovable Cloud).

---

## 8. Test evidence

`supabase/test/rls_security_tests.sql` runs as a single `DO` block on top of `000_supabase_stub.sql` and the schema; it ends with an exception (`TEST RESULT: n passed`) so all test data is rolled back. Run on 2026-12-12 against the working tree: **44 passed, 0 failed** (clean build, then again after re-applying all schema files). The same 44 tests passed on the live Lovable Cloud database on 2026-12-12 (`docs/qa/rls-cloud-run.md`). `supabase/test/run_tests.sh` does both runs; the GitHub Actions workflow `hodi-db-security-tests.yml` runs it on every schema change.

How to run (local PostgreSQL 16 or later):

```bash
createdb hodi_test
for f in supabase/test/000_supabase_stub.sql supabase/schema/00{1,2,3,4,5,6,7,8}_*.sql; do
  psql -v ON_ERROR_STOP=1 -d hodi_test -f "$f"; done
psql -d hodi_test -f supabase/test/rls_security_tests.sql   # expect "TEST RESULT: 44 passed"
# or: PGUSER=postgres supabase/test/run_tests.sh hodi_test
```

| Test | What it proves |
|---|---|
| T00 | Sign-up creates profile, settings and base role; username is lowercased |
| T01 | A user cannot verify themselves (`is_verified` reverted) |
| T02 | A user cannot grant themselves roles |
| T03 | `user_settings` are readable and writable by the owner only |
| T04 | Creating a community makes the creator owner and creates the community chat |
| T05 | Joins: public → active; private → pending; client-supplied role/status are overridden |
| T06 | Pending members cannot read private community posts or post into them |
| T07 | Members cannot change roles or remove the owner |
| T08 | Followers-only posts are visible only to followers |
| T09 | Approval grants access to private content and sends `join_approved` |
| T10 | Outsiders cannot read private posts or member lists; public posts are visible |
| T11 | Cold DMs land as requests; the recipient can only reply after accepting |
| T12 | Non-participants can neither read nor write a conversation |
| T13 | Admins cannot browse private messages (secrecy of communications) |
| T14 | Blocking stops messages, profile views, new DMs and follows; a third authenticated user cannot probe the block (anonymous probing: F-03) |
| T15 | Post rate limit (10 per 10 minutes) |
| T16 | Heritage tags need consent, default to private and are erased on withdrawal |
| T17 | Event capacity, attendee-list privacy and `going_count` |
| T18 | Report → snapshot → human decision with reasons → reporter informed → appeal decided by a different moderator → content restored |
| T19 | Admin RPCs are staff-only |
| T20 | Suspended accounts cannot post |
| T21 | Business listings stay pending until reviewed; no self-verification or self-featuring |
| T22 | Members can hide their membership; community moderators still see it |
| T25 | Engagement counters are maintained by the server and cannot be written by clients |
| T26 | Storage: own-folder writes; chat media readable only by participants |
| T27 | Read receipts cannot be bypassed through the participants table (column privileges) |
| T28 | Reporters can see and appeal decisions on their reports; reversing a dismissal reopens the report; unrelated users cannot appeal |
| T29 | Public buckets cannot be listed beyond the own folder |
| T23 | Data export; account deletion erases message text, removes rate-limit rows, hands communities over and deletes organised events |
| T24 | Anonymous visitors: public communities and events only; no posts or members-only profiles; no admin, purge or feature-flag access; `anon` never treated as internal |
| T30 | 18+ declaration gates posting; write-once, server-timestamped (F-10) |
| T31 | Group chats: DM consent rules for invitees, no history (and no inbox preview) before accepting, admin-only adds, 100-person cap (F-01, F-02, F-22) |
| T32 | Helper predicates are not callable through the API; typing status scoped to shared conversations (F-03) |
| T33 | Blocked links rejected in bios, descriptions, URLs and edits (F-04, F-05) |
| T34 | Suspended accounts: no reactions, RSVPs, joins or follows; blocking and reporting still work (F-07) |
| T35 | Post images follow post visibility (F-08) |
| T36 | Realtime typing/presence channels `conversation:<id>`: participants only (F-11) |
| T37 | Organiser cancels or deletes an event: going/interested attendees notified once |
| T38 | Blocked-accounts list returns only the caller's own blocks (F-25) |
| T39 | Hidden memberships stay hidden in community chat participant lists and read receipts (F-23) |
| T40 | Online meeting links: not readable from the table; `get_event_online_url()` gives them to the organiser and to going/interested attendees only; not callable signed out (F-26) |
| T41 | Search results carry the demo flag and hide events of blocked organisers (F-27) |
| T42 | Private-event invitations: organiser-only, invitee notified, event visible only to invitees (F-28) |
| T43 | Chat images: participants open only attached files; nobody attaches someone else's upload; unsending or a moderator's removal of a photo-only message hides the image from others; the uploader keeps access to delete it (F-29) |

**Not covered by tests (add before beta):** message-request 3-message cap and `DM_CLOSED` (verified only by local probes), `get_map_items(null)` and k-anonymity (verified only by local probes), business re-review on edit (verified only by local probe).

---

## 9. Findings fixed during development

| # | Finding | Impact before fix | Fix | Evidence |
|---|---|---|---|---|
| a | **Engagement and RSVP counters silently reverted.** The protected-column triggers on `posts` and `events` reverted *every* change to `comment_count`, `reaction_count`, `going_count` and `interested_count`, including the server's own counter updates, so counters stayed at 0. | Wrong counts shown on posts and events | Counter triggers (`after_comment`, `after_reaction`, `after_rsvp`) perform internal writes with `app.internal = on`; client writes are still reverted | T25, T17d |
| b | **Anonymous API callers treated as trusted.** `is_internal()` returned true whenever `auth.uid()` was null — which is also the case for `anon` requests with the publishable key — so every guard built on it (protected-column triggers, the server-only check in `purge_demo_data`) treated anonymous callers as the server; `purge_demo_data` was callable by `anon`. | Anyone on the internet could call server-only maintenance and would have bypassed column protections wherever a write path existed | `is_internal()` requires `app.internal = on` or a caller whose role is neither `anon` nor `authenticated`; `purge_demo_data`, `bootstrap_super_admin` and `run_retention` are server-only (no `EXECUTE` for `anon`/`authenticated` plus an internal guard) | T24f, T24g, T24h, T24i |
| c | **`is_demo` settable by clients.** `handle_new_user` read `is_demo` from user metadata, which the client controls at sign-up. | Real accounts could disguise themselves as demo content (and be purged, or excluded from stats) | `is_demo` comes only from server-controlled app metadata (`raw_app_meta_data`); `protect_profile` keeps it immutable | `003_triggers.sql` `handle_new_user`; T00/T01 |
| d | **Default `PUBLIC EXECUTE` on all functions.** Every function, including internal helpers and server-only maintenance functions, was callable via PostgREST RPC by anyone. | Internal functions (notification writer, audit writer, rate-limit helper, moderation core) callable directly | Revoke loop in `005_rpc.sql`: revoke from `PUBLIC` and `anon`, grant `authenticated` except the server-only list, re-grant `anon` only for public RPCs and RLS predicates | Catalog check §5.2; T24 (residual exposure of predicates: F-03) |
| e | **`get_map_items(null)` returned nothing.** `kind = any(null)` is never true, so a client passing `null` for "all kinds" got an empty map. | Empty map | `coalesce(p_kinds, array['community','event','business'])` | Verified locally (16 items with `null`) |
| f | **City member counts could reveal tiny populations.** `get_city_activity` returned exact member counts per city, so a count of 1–2 in a small city could identify people. | Re-identification of members in small cities | Counts below 10 returned as 0 (k = 10) | Verified locally (small city shows 0) |
| g | **Read receipts bypassable.** Other participants could select `last_read_at` from `conversation_participants` directly, defeating the reciprocal `show_read_receipts` rule; the table was also streamed via Realtime. | Privacy setting ineffective | Column-level `SELECT` grants without `last_read_at`/`muted_until`; table removed from the Realtime publication | T27 |
| h | **Avatar and cover enumeration.** The public-bucket `SELECT` policy allowed listing all objects. | Enumeration of all users' images | Listing limited to the own folder (files stay reachable by URL) | T29 |
| i | **Reporters could not contest decisions (DSA Art. 20).** Only affected users could appeal. | Missing complaint route for notice submitters | Reporters can read decisions on their reports and appeal; reversing a dismissal reopens the report | T28 |
| j | **Deletion left identifiers.** Rate-limit rows and audit actor ids kept the deleted user's UUID; the deletion audit entry stored an md5 of the id (re-identifiable by hashing known ids). | Pseudonymous data retained after erasure | Rows deleted / ids nulled; audit entry stores no identifier | T23d |
| k | **Approved businesses editable without review** (F-05), **message reports without images** (F-06), **replies lost on account deletion** (F-09 part) | See §6 | See §6 | Local probes 2026-12-11 |
| l | **Statement of reasons incomplete.** The moderation notification lacked trigger source, automation flags, territorial scope and redress text required by DSA Art. 17(3). | Non-compliant SoR | Payload extended in `_apply_moderation` | Code review |

Items g–l were fixed on 2026-12-11 and committed in `2064440`.

---

## 10. Pre-launch security checklist

**Database and API**
- [ ] All tests in `supabase/test/rls_security_tests.sql` pass on the **live** project's schema version (re-apply migrations in order; record the commit)
- [x] New tests for F-01, F-02, F-03, F-04, F-07, F-08, F-10, F-11 written and passing (T30–T36; CI workflow `hodi-db-security-tests.yml`)
- [x] Catalog check: every `public` table has RLS; every `SECURITY DEFINER` function pins `search_path`; `anon` can execute only the intended functions (run on the live database 2026-12-11, `docs/qa/rls-cloud-run.md`; repeat before launch)
- [ ] `purge_demo_data()` run; demo count in `admin_stats` is 0
- [ ] `run_retention()` scheduled; periods signed off
- [ ] Backups / PITR enabled; restore tested

**Authentication**
- [ ] Email confirmation on; CAPTCHA on sign-up and reset; leaked-password protection on; password policy set
- [ ] Redirect URL allow-list exact; PKCE flow; Google OAuth client restricted to production origins
- [ ] Staff MFA enforced; `aal2` check in staff RPCs
- [ ] Two super admins; break-glass procedure written and tested
- [ ] Custom SMTP with SPF/DKIM/DMARC

**Storage**
- [ ] Bucket size limits and MIME allow-lists verified in the live project
- [x] Post-media read policy tied to post visibility (F-08)
- [ ] Server-side EXIF stripping (F-14)
- [ ] Orphan cleanup job (B14)

**Realtime and push**
- [ ] Only `messages`, `notifications`, `comments`, `event_attendees` published; RLS verified through Realtime in the live project
- [ ] Typing channels private or feature off (F-11): database policies done; client must join with `private: true`; owner turns off public Realtime channel access in the Supabase settings
- [ ] FCM credentials only in Edge Function secrets; payloads content-free

**Android**
- [ ] Release AAB signed with the upload key; Play App Signing enabled; keystore stored outside the repository with a backup
- [x] `webContentsDebuggingEnabled: false`, cleartext off, backups off, data-extraction rules set (F-19); device check of device-to-device transfer still open
- [ ] App Links verified (F-12); [x] FileProvider paths narrowed (F-18)
- [ ] Play Data safety form matches actual data flows (no analytics SDKs)

**Web**
- [ ] Security headers (CSP, HSTS, Referrer-Policy, X-Content-Type-Options, frame-ancestors)
- [ ] No third-party scripts before consent (Google Sign-In loads on click)

**Process**
- [ ] Dependency audit clean or triaged; automated dependency alerts on
- [ ] Secret scanning on the public repository; no secrets in history
- [ ] Penetration test done; high findings fixed; report stored privately
- [ ] DPIA final; DPO appointed; records of processing; DPAs on file
- [ ] Incident response and breach runbook rehearsed (playbook §15)

---

## 11. References

- Repository files as cited (state of 2026-12-11).
- `docs/legal/compliance-assessment.md` §3.4 (privacy by design checklist), §3.9 (processors), §6.4 (TDDDG § 3), §10 (Google Play), §13 (DPIA screening) — sources accessed 2026-12.
- `docs/tech/architecture.md`, `docs/tech/api.md`, `docs/tech/database-schema.md`.
- GDPR Art. 25 (data protection by design and by default), Art. 32 (security of processing), Art. 33–34 (breach notification) — as summarised in the compliance assessment (accessed 2026-12).
- STRIDE threat categories (Spoofing, Tampering, Repudiation, Information disclosure, Denial of service, Elevation of privilege) — threat model in Appendix A.

---

## Appendix A. Threat model (STRIDE)

| # | Category | Threat | Component | Mitigation in place | Residual / finding |
|---|---|---|---|---|---|
| S1 | Spoofing | Account takeover through weak, reused or leaked passwords | Auth | Supabase Auth password hashing; rate limits on Auth endpoints (provider) | Leaked-password protection, CAPTCHA, password policy not yet confirmed (B2); no member MFA |
| S2 | Spoofing | Staff account takeover leading to mass moderation abuse or data access | Auth, Admin RPCs | Role checks in every staff RPC; staff cannot read messages; audit log | No MFA enforcement (B3); single super admin (B4) |
| S3 | Spoofing | Impersonation of community leaders, organisations, embassies | Profiles, communities | Admin-only verification badge; `impersonation` report reason | Verification criteria are process only (playbook §13.4) |
| S4 | Spoofing | OAuth / reset redirect intercepted by a malicious app | Android deep links | Custom scheme only | F-12 |
| S5 | Spoofing | Anonymous caller treated as a trusted server context | DB (`is_internal`) | Role-aware `is_internal()` | Fixed (§9 b); T24h |
| T1 | Tampering | Client sets `is_verified`, roles, counters, statuses, owners | Tables | Protected-column triggers, RLS `WITH CHECK` | Covered by T01, T02, T05, T07, T21, T25 |
| T2 | Tampering | Overwriting or deleting other users' files | Storage | Own-folder insert/update/delete policies | T26 |
| T3 | Tampering | Altering reports, snapshots, moderation records | Reports, moderation | Only staff update; snapshot immutable; actions only via RPC; audit | — |
| T4 | Tampering | Sending into conversations one is not active in | Messaging | `before_message` participant and status checks | Groups F-02 |
| R1 | Repudiation | Moderator denies taking an action | Moderation | `moderation_actions` + `audit_logs` with moderator id | Community-moderator deletions not logged (F-17) |
| R2 | Repudiation | Admin denies changing roles, flags or blocklist | Admin | `audit_logs` for role, verification, featuring and moderation; feature-flag and blocklist changes rely on table history | Add audit triggers on `feature_flags`, `blocked_domains`, `announcements` [recommendation] |
| I1 | Information disclosure | Reading other people's private messages | Messaging | Participant-only RLS; no staff path; column privileges | T12, T13, T27 |
| I2 | Information disclosure | Learning hidden memberships, sensitive RSVPs, blocks, moderators | Helper RPCs | RLS hides rows | **F-03** |
| I3 | Information disclosure | Reading images of posts one may not see | Storage | Path secrecy only | F-08 |
| I4 | Information disclosure | Locating users | Map | No user locations; centroid + offset; k = 10 | F-16 (residual); EXIF F-14 |
| I5 | Information disclosure | Special-category data exposure (heritage) | Heritage tags | Consent gate, private default, deletion on withdrawal | T16 |
| I6 | Information disclosure | Typing events visible to outsiders | Realtime broadcast | Client check only | F-11 |
| I7 | Information disclosure | Session theft from device | Android | No backups, no debugging, HTTPS only | F-19 |
| I8 | Information disclosure | Data retained after deletion or removal | Deletion, retention | Deletion RPC; retention function | F-09, F-15, F-20 |
| D1 | Denial of service | Spam floods (posts, DMs, reports) | All write paths | Per-action rate limits; cold-DM cap; link blocklist | Limits hard-coded; no bulk moderation tool |
| D2 | Denial of service | Mass fake sign-ups | Auth | — | CAPTCHA (B2) |
| D3 | Denial of service | Expensive queries (search, feed) | RPCs | Result caps (8 per type, ≤ 50 per page), minimum query length | Load test before launch; search service later |
| D4 | Denial of service | Storage exhaustion | Storage | Per-file size limits and MIME lists | No per-user quota; orphan cleanup (B14) |
| E1 | Elevation of privilege | Self-promotion to staff or community roles | Roles, membership | `admin_set_role` hierarchy; `manage_community_member` hierarchy | T02, T07 |
| E2 | Elevation of privilege | Calling server-only functions | RPC | Revoke loop; internal guards | T24f (§9 d) |
| E3 | Elevation of privilege | Search-path hijacking in definer functions | DB | `search_path` pinned on all 79 definer functions | — |
| E4 | Elevation of privilege | Restricted users keep acting | Account standing | `can_post`, `can_create` on main write paths | F-07 |
| E5 | Elevation of privilege | Bypassing DM consent through groups | Messaging | Direct DMs only | F-02 |
| E6 | Elevation of privilege | Minors or users who never accepted Terms creating content | Onboarding | Client step only | F-10 |
