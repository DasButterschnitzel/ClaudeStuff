# RLS / authorization test run against Lovable Cloud (live database)

- Date: 2026-12-11
- Target: Lovable Cloud database of project `7678654f-5f6f-4da9-b5b0-c5a23956bb97` (PostgreSQL 17, Supabase)
- Script: `supabase/test/rls_security_tests.sql` (minified with whitespace/comments stripped; logic identical; the minified copy was first verified locally: 36 passed)
- Method: the whole suite is a single `DO` block executed via the Lovable `query_database` tool. It impersonates users exactly like PostgREST (`SET LOCAL ROLE authenticated|anon` + `request.jwt.claims`) and always ends with `RAISE EXCEPTION 'TEST RESULT ...'`, so every row it creates (test users, posts, messages, storage rows) is rolled back. The error status of the call is therefore the expected outcome; a failing assertion would instead raise `FAIL Txx: ...`.

## Result (verbatim from the database)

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

## Cloud state verified in the same session (read-only query)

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

- Client-side behaviour (to be covered by the browser QA in `testing-report.md`; not done yet).
- PostgREST/HTTP layer, Auth rate limits, email flows, and Storage API (the tests insert into `storage.objects` directly, which exercises the same RLS policies the Storage API enforces).
- Load/performance and penetration testing by a third party (recommended before public launch).
