# RLS / authorization test runs against Lovable Cloud (live database)

- Target: Lovable Cloud database of project `7678654f-5f6f-4da9-b5b0-c5a23956bb97` (PostgreSQL 17, Supabase)
- Method: the whole suite is a single `DO` block executed via the Lovable `query_database` tool. It impersonates users exactly like PostgREST (`SET LOCAL ROLE authenticated|anon` + `request.jwt.claims`) and always ends with `RAISE EXCEPTION 'TEST RESULT ...'`, so every row it creates (test users, posts, messages, storage rows) is rolled back. The error status of the call is therefore the expected outcome; a failing assertion would instead raise `FAIL Txx: ...`.
- Script: `supabase/test/rls_security_tests.sql`, sent with comments and indentation stripped (logic identical). Each stripped copy was first run locally and gave the same count.

| Run | Date | Suite | Result on Lovable Cloud |
|---|---|---|---|
| 3 (current) | 2026-12-12 | 44 tests, T00–T43 | **44 passed, 0 failed**, T36 (Realtime) executed, not skipped |
| 2 | 2026-12-12 | 43 tests, T00–T42 | 43 passed, 0 failed |
| 1 | 2026-12-11 | 36 tests (before T36) | 36 passed, 0 failed |

## Run 3 — 2026-12-12, full suite (44 tests)

Schema change applied to the cloud before this run (from `supabase/schema/` in this repository): the F-29 fix for chat images (`docs/trust-safety/security-review.md` §6).

- `after_message_erased` now also fires on `deleted_at`, so unsending or a moderator removing a photo-only message (no text) deletes its `message_attachments` rows (`003_triggers.sql`).
- `attachments_insert` requires that the file was uploaded by the sender and that the message is not deleted (`004_rls.sql`).
- `hodi_chat_media_read`: a participant can open a `chat-media` file only while it is attached to a message of that conversation that is still there; the uploader can always open (and so delete) their own file. New helper `private.chat_media_attached()` (`006_storage_realtime.sql`).
- One-off clean-up in the same change: attachment rows of messages that were already deleted.

Checked right after applying: the trigger fires on `body, deleted_at`; the new read and attach policies are in place; the helper exists; 11 `hodi_` storage policies, 102 public-schema policies.

Result (verbatim from the database):

```
ERROR:  P0001: TEST RESULT: 44 passed
 - T00 signup bootstrap creates profile/settings/role, lowercases username
 - T01 cannot self-verify
 - T02 cannot grant self roles
 - T03 user_settings are owner-only
 - T04 community creation: owner membership + community chat
 - T05 joins: public=active, private=pending, role forced to member
 - T06 private community content hidden from pending members
 - T07 members cannot change roles or remove owner
 - T08 followers-only posts
 - T09 approval grants access + notifies
 - T10 outsiders: no private posts/member lists, public posts visible
 - T11 cold DMs land as requests; reply only after accept
 - T12 DMs invisible and unwritable for non-participants
 - T13 admins cannot browse private messages
 - T14 blocking stops messages, profile view, DMs, follows; blocks not probeable
 - T15 post rate limit
 - T16 heritage: consent-gated, private default, erased on withdrawal
 - T17 events: capacity, attendee privacy, counters
 - T18 report -> snapshot -> human decision w/ reasons -> appeal by other moderator -> restore
 - T19 admin RPCs staff-only
 - T20 suspended accounts cannot post
 - T21 business listings pending until reviewed; no self-verification/featuring
 - T22 members can hide their membership
 - T25 engagement counters maintained server-side and not client-writable
 - T26 storage: own-folder writes, chat media participants-only
 - T27 read receipts only via reciprocal RPC (column privileges)
 - T28 notice submitters can appeal decisions on their reports
 - T29 public buckets not listable beyond own folder
 - T30 18+ declaration gates posting; write-once, server-timestamped
 - T31 group chats: DM consent rules, no history before accepting, admin-only adds, 100 cap
 - T32 helper predicates not exposed via the API; typing status scoped
 - T33 blocked links rejected in bios, descriptions, URLs and edits
 - T34 suspended: no reactions/RSVPs/joins/follows; blocking and reporting still work
 - T35 post images follow post visibility
 - T36 realtime typing channels: participants only
 - T37 event cancellation/deletion notifies going + interested only, once
 - T38 blocked-accounts list shows only my own blocks
 - T39 hidden memberships stay hidden in community chat participant lists
 - T40 online meeting links only for organiser and going/interested
 - T41 search carries the Demo flag and respects blocks
 - T42 private event invitations: organiser-only, invitee notified and admitted
 - T43 chat images: attached-only, own uploads only, hidden when unsent or removed
 - T23 GDPR export + deletion (messages erased, ids scrubbed, communities handed over, events removed)
 - T24 anonymous: public communities/events only; no admin/purge RPCs; never trusted
CONTEXT:  PL/pgSQL function inline_code_block line 902 at RAISE
```

## Run 2 — 2026-12-12, full suite (43 tests)

Schema changes applied to the cloud before this run, all from `supabase/schema/` in this repository (decision D04: the schema is owned here, not in Lovable migrations):

- 2026-12-11 evening / 2026-12-12 night: Realtime channel policies (T36), event-cancellation notifications (T37), `get_my_blocked_accounts()` (T38), hidden-membership filtering in community chats and read receipts (T39), masked inbox preview for group invitations (T31c2).
- 2026-12-12 morning: column privileges on `events` (everything except `online_url`) plus `get_event_online_url()` (T40); `search_all` returns `is_demo` and hides events of blocked organisers (T41); `notify_event_invite` trigger with a 100-per-day limit (T42). Checked right after applying: `online_url` is the only `events` column hidden from `anon` and `authenticated`; `anon` cannot execute `get_event_online_url`, `authenticated` can; the trigger exists; search results carry `is_demo`; 0 non-demo profiles and 0 non-demo auth users (no leftover test account from Lovable's own testing).

Result (verbatim from the database):

```
ERROR:  P0001: TEST RESULT: 43 passed
 - T00 signup bootstrap creates profile/settings/role, lowercases username
 - T01 cannot self-verify
 - T02 cannot grant self roles
 - T03 user_settings are owner-only
 - T04 community creation: owner membership + community chat
 - T05 joins: public=active, private=pending, role forced to member
 - T06 private community content hidden from pending members
 - T07 members cannot change roles or remove owner
 - T08 followers-only posts
 - T09 approval grants access + notifies
 - T10 outsiders: no private posts/member lists, public posts visible
 - T11 cold DMs land as requests; reply only after accept
 - T12 DMs invisible and unwritable for non-participants
 - T13 admins cannot browse private messages
 - T14 blocking stops messages, profile view, DMs, follows; blocks not probeable
 - T15 post rate limit
 - T16 heritage: consent-gated, private default, erased on withdrawal
 - T17 events: capacity, attendee privacy, counters
 - T18 report -> snapshot -> human decision w/ reasons -> appeal by other moderator -> restore
 - T19 admin RPCs staff-only
 - T20 suspended accounts cannot post
 - T21 business listings pending until reviewed; no self-verification/featuring
 - T22 members can hide their membership
 - T25 engagement counters maintained server-side and not client-writable
 - T26 storage: own-folder writes, chat media participants-only
 - T27 read receipts only via reciprocal RPC (column privileges)
 - T28 notice submitters can appeal decisions on their reports
 - T29 public buckets not listable beyond own folder
 - T30 18+ declaration gates posting; write-once, server-timestamped
 - T31 group chats: DM consent rules, no history before accepting, admin-only adds, 100 cap
 - T32 helper predicates not exposed via the API; typing status scoped
 - T33 blocked links rejected in bios, descriptions, URLs and edits
 - T34 suspended: no reactions/RSVPs/joins/follows; blocking and reporting still work
 - T35 post images follow post visibility
 - T36 realtime typing channels: participants only
 - T37 event cancellation/deletion notifies going + interested only, once
 - T38 blocked-accounts list shows only my own blocks
 - T39 hidden memberships stay hidden in community chat participant lists
 - T40 online meeting links only for organiser and going/interested
 - T41 search carries the Demo flag and respects blocks
 - T42 private event invitations: organiser-only, invitee notified and admitted
 - T23 GDPR export + deletion (messages erased, ids scrubbed, communities handed over, events removed)
 - T24 anonymous: public communities/events only; no admin/purge RPCs; never trusted
CONTEXT:  PL/pgSQL function inline_code_block line 858 at RAISE
```

T23 and T24 run last on purpose (they delete accounts and switch to the anonymous role), so they appear at the end of the list.

## Run 1 — 2026-12-11 (36 tests, before T36)

### Result (verbatim from the database)

```
ERROR:  P0001: TEST RESULT: 36 passed
 - T00 signup bootstrap creates profile/settings/role, lowercases username
 - T01 cannot self-verify
 - T02 cannot grant self roles
 - T03 user_settings are owner-only
 - T04 community creation: owner membership + community chat
 - T05 joins: public=active, private=pending, role forced to member
 - T06 private community content hidden from pending members
 - T07 members cannot change roles or remove owner
 - T08 followers-only posts
 - T09 approval grants access + notifies
 - T10 outsiders: no private posts/member lists, public posts visible
 - T11 cold DMs land as requests; reply only after accept
 - T12 DMs invisible and unwritable for non-participants
 - T13 admins cannot browse private messages
 - T14 blocking stops messages, profile view, DMs, follows; blocks not probeable
 - T15 post rate limit
 - T16 heritage: consent-gated, private default, erased on withdrawal
 - T17 events: capacity, attendee privacy, counters
 - T18 report -> snapshot -> human decision w/ reasons -> appeal by other moderator -> restore
 - T19 admin RPCs staff-only
 - T20 suspended accounts cannot post
 - T21 business listings pending until reviewed; no self-verification/featuring
 - T22 members can hide their membership
 - T25 engagement counters maintained server-side and not client-writable
 - T26 storage: own-folder writes, chat media participants-only
 - T27 read receipts only via reciprocal RPC (column privileges)
 - T28 notice submitters can appeal decisions on their reports
 - T29 public buckets not listable beyond own folder
 - T30 18+ declaration gates posting; write-once, server-timestamped
 - T31 group chats: DM consent rules, no history before accepting, admin-only adds, 100 cap
 - T32 helper predicates not exposed via the API; typing status scoped
 - T33 blocked links rejected in bios, descriptions, URLs and edits
 - T34 suspended: no reactions/RSVPs/joins/follows; blocking and reporting still work
 - T35 post images follow post visibility
 - T23 GDPR export + deletion (messages erased, ids scrubbed, communities handed over, events removed)
 - T24 anonymous: public communities/events only; no admin/purge RPCs; never trusted
CONTEXT:  PL/pgSQL function inline_code_block line 1 at RAISE
```

### Cloud state verified in the same session as run 1 (read-only query, 2026-12-11)

| Check | Result |
|---|---|
| Public tables / tables without RLS | 37 / 0 |
| RLS policies (public schema) | 102 |
| Storage policies (`hodi_*`) | 11 |
| Functions in `public` (API-exposed) / `private` (not exposed) | 64 / 30 |
| Non-trigger `public` functions executable by `anon` | `get_city_activity`, `get_map_items` only |
| Buckets | avatars (public), covers (public), post-media (private), chat-media (private) |
| Realtime publication | comments, event_attendees, messages, notifications (not conversation_participants) |
| Reference data | 72 cities |
| Demo data (flagged `is_demo`) | 8 personas, 7 communities, 6 events, 12 posts, 6 businesses |
| Real (non-demo) profiles | 0 |
| pg_cron | not installed (retention job must be scheduled after enabling it, see launch checklist) |

## What this does NOT cover

- Client-side behaviour: covered by the browser QA in [`testing-report.md`](testing-report.md) (12 journeys on the step-2C build, 2026-12-12).
- PostgREST/HTTP layer, Auth rate limits, email flows, and Storage API (the tests insert into `storage.objects` directly, which exercises the same RLS policies the Storage API enforces).
- Load/performance and penetration testing by a third party (recommended before public launch).
