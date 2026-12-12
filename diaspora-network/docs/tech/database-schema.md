# Hodi — Database schema reference

> Generated on 2026-12-11 (functions section regenerated after the security hardening the same day) from the schema files in `supabase/schema/` after applying them to a clean PostgreSQL 16 database (`supabase/test/000_supabase_stub.sql` stands in for Supabase internals locally). Source of truth = the SQL files; regenerate this document after schema changes (apply the schema to a scratch database with `supabase/test/run_tests.sh` and read the catalog: `pg_policies`, `information_schema.routines`, `pg_trigger`).

## Files and apply order

| # | File | Purpose |
|---|---|---|
| 1 | `001_core.sql` | Extensions (`pg_trgm`), enums, all 37 tables, indexes, constraints |
| 2 | `002_helpers.sql` | Creates the non-exposed `private` schema with the `SECURITY DEFINER` predicates used by RLS (`private.is_staff`, `private.can_view_community_content`, `private.is_blocked_between`, …), rate limiter, audit + notification writers, blocked-link trigger |
| 3 | `003_triggers.sql` | Business rules enforced in the database: signup bootstrap, protected columns, counters, membership sync, message-request limits, RSVP capacity, report snapshots, consent enforcement |
| 4 | `004_rls.sql` | Row Level Security on every table + all policies |
| 5 | `005_rpc.sql` | Client-callable RPCs (messaging, communities, feed, map, search, GDPR export/delete, moderation, admin) and least-privilege `EXECUTE` grants |
| 6 | `006_storage_realtime.sql` | Storage buckets + object policies, Realtime publication |
| 7 | `007_seed_reference.sql` | Reference data: ~72 European cities, feature flags, blocked link domains |
| 8 | `008_demo_seed.sql` | **Synthetic demo content** (`is_demo = true`, fictional, no passwords). Remove before launch: `select public.purge_demo_data();` |

All files are idempotent (`create … if not exists`, `create or replace`, `drop policy if exists`) so they can be re-applied.

## Design principles

1. **Never rely on the frontend for authorization.** Every table has RLS enabled; writes that need business rules go through triggers or `SECURITY DEFINER` RPCs that re-check the caller (`auth.uid()`).
2. **Protected columns.** Clients cannot write counters (`member_count`, `comment_count`, `going_count`…), moderation fields (`removed_at`, `is_verified`, `is_featured`), ownership (`author_id`, `organizer_id`) or `is_demo`. `BEFORE` triggers overwrite them unless the write comes from a trusted internal context (`private.is_internal()`: an RPC that set `app.internal = on`, or a server context with no end-user JWT role — anon callers are never trusted).
3. **Data minimisation.** No phone number column for users. Heritage tags live in a separate table (`profile_heritage`) that requires an explicit consent record (`heritage_affiliations`) and is private by default; consent withdrawal deletes them. `last_active_at` lives in owner-only `user_settings`.
4. **Messaging confidentiality.** Staff have no RLS path to `messages`. Message content reaches moderators only as a snapshot inside a report filed by a participant.
5. **Blocking is enforced server-side** in RLS (profiles, posts, comments), triggers (messages, comments, reactions, follows) and RPCs (DM start, inbox, search).
6. **Rate limits** in `enforce_rate_limit()` (staff exempt): posts 10/10 min, comments 30/5 min, reactions 120/10 min, messages 60/min, cold DMs 20/day, communities 3/day, events 10/day, business submissions 5/day, reports 20/hour, follows 100/hour, RSVPs 60/hour, community joins 30/hour, group chats 10/day, appeals 5/day, feedback 10/day.
7. **DSA notice & action:** `reports` (with immutable snapshot, optional illegal-content notice fields) → `moderation_actions` (policy ground + statement of reasons, never `automated`) → `appeals` (reviewed by a different moderator unless super admin) → reporter and affected user notified.

## Roles

| Role | Where | Powers |
|---|---|---|
| `anon` | not signed in | read cities, public communities, public upcoming events, approved businesses, public profiles (only if `profile_visibility = public`), feature flags; `get_city_activity()`, `get_map_items()` |
| `authenticated` | any signed-in user | everything a member can do, subject to RLS, blocks, restrictions and rate limits |
| `user_roles.role` = `moderator` | staff | reports queue, take/resolve moderation actions, appeals (not own decisions) |
| `admin` | staff | + user/role management (not super_admin), verification, featuring, business review, announcements, feature flags |
| `super_admin` | owner | + grant admin/super_admin, purge demo data. Bootstrap once in the SQL console: `select public.bootstrap_super_admin('<owner e-mail>');` |
| Community roles | per community | owner > admin > moderator > member (`manage_community_member()` enforces hierarchy) |

## Enums

| enum | values |
|---|---|
| `account_status` | active, restricted, suspended, banned |
| `app_role` | user, moderator, admin, super_admin |
| `appeal_status` | open, upheld, reversed |
| `business_status` | pending, approved, rejected, suspended |
| `community_role` | owner, admin, moderator, member |
| `community_visibility` | public, private, hidden |
| `conversation_type` | direct, group, community |
| `event_mode` | in_person, online, hybrid |
| `event_visibility` | public, community, private |
| `membership_status` | active, pending, banned |
| `moderation_action_type` | warn, remove_content, restore_content, restrict, suspend, ban, lift_restriction, dismiss_report |
| `participant_status` | active, request, left, declined |
| `post_visibility` | public, followers, community |
| `report_reason` | harassment, hate, spam, scam, impersonation, violence, sexual_content, child_safety, self_harm, illegal, privacy, misinformation, other |
| `report_status` | open, in_review, actioned, dismissed |
| `report_target` | user, post, comment, message, community, event, event_comment, business |
| `rsvp_status` | going, interested, not_going |

## Tables

### `account_restrictions`

| column | type | null | default |
|---|---|---|---|
| `user_id` | uuid | no |  |
| `status` | account_status | no | `'active'::account_status` |
| `until` | timestamp with time zone | yes |  |
| `reason` | text | yes |  |
| `updated_by` | uuid | yes |  |
| `updated_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `restrictions_read` (select)

### `announcements`

| column | type | null | default |
|---|---|---|---|
| `id` | uuid | no | `gen_random_uuid()` |
| `title` | text | no |  |
| `body` | text | no |  |
| `city_id` | text | yes |  |
| `starts_at` | timestamp with time zone | no | `now()` |
| `ends_at` | timestamp with time zone | yes |  |
| `is_active` | boolean | no | `true` |
| `created_by` | uuid | yes |  |
| `created_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `announcements_read` (select), `announcements_write` (all)

### `appeals`

| column | type | null | default |
|---|---|---|---|
| `id` | uuid | no | `gen_random_uuid()` |
| `moderation_action_id` | uuid | no |  |
| `user_id` | uuid | no |  |
| `body` | text | no |  |
| `status` | appeal_status | no | `'open'::appeal_status` |
| `resolver_id` | uuid | yes |  |
| `resolution_note` | text | yes |  |
| `created_at` | timestamp with time zone | no | `now()` |
| `resolved_at` | timestamp with time zone | yes |  |

RLS: enabled · policies: `appeals_insert` (insert), `appeals_read` (select), `appeals_update` (update)

### `audit_logs`

| column | type | null | default |
|---|---|---|---|
| `id` | bigint | no |  |
| `actor_id` | uuid | yes |  |
| `action` | text | no |  |
| `entity_type` | text | yes |  |
| `entity_id` | text | yes |  |
| `details` | jsonb | no | `'{}'::jsonb` |
| `created_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `audit_read` (select)

### `blocked_domains`

| column | type | null | default |
|---|---|---|---|
| `domain` | text | no |  |
| `reason` | text | yes |  |
| `created_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `blocked_domains_read` (select), `blocked_domains_write` (all)

### `blocks`

| column | type | null | default |
|---|---|---|---|
| `blocker_id` | uuid | no |  |
| `blocked_id` | uuid | no |  |
| `created_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `blocks_delete` (delete), `blocks_insert` (insert), `blocks_read` (select)

### `businesses`

| column | type | null | default |
|---|---|---|---|
| `id` | uuid | no | `gen_random_uuid()` |
| `slug` | text | no |  |
| `name` | text | no |  |
| `category` | text | no |  |
| `description` | text | yes |  |
| `city_id` | text | yes |  |
| `address` | text | yes |  |
| `lat` | double precision | yes |  |
| `lng` | double precision | yes |  |
| `phone` | text | yes |  |
| `website` | text | yes |  |
| `instagram` | text | yes |  |
| `opening_hours` | jsonb | yes |  |
| `logo_url` | text | yes |  |
| `cover_url` | text | yes |  |
| `owner_id` | uuid | yes |  |
| `submitted_by` | uuid | yes |  |
| `status` | business_status | no | `'pending'::business_status` |
| `is_verified` | boolean | no | `false` |
| `is_featured` | boolean | no | `false` |
| `is_demo` | boolean | no | `false` |
| `created_at` | timestamp with time zone | no | `now()` |
| `updated_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `businesses_delete` (delete), `businesses_insert` (insert), `businesses_read` (select), `businesses_read_anon` (select), `businesses_update` (update)

### `cities`

| column | type | null | default |
|---|---|---|---|
| `id` | text | no |  |
| `name` | text | no |  |
| `country_code` | character(2) | no |  |
| `lat` | double precision | no |  |
| `lng` | double precision | no |  |
| `timezone` | text | no | `'Europe/Berlin'::text` |
| `is_launch_city` | boolean | no | `false` |
| `created_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `cities_admin_write` (all), `cities_read` (select)

### `comments`

| column | type | null | default |
|---|---|---|---|
| `id` | uuid | no | `gen_random_uuid()` |
| `post_id` | uuid | no |  |
| `author_id` | uuid | no |  |
| `parent_id` | uuid | yes |  |
| `body` | text | no |  |
| `is_demo` | boolean | no | `false` |
| `removed_at` | timestamp with time zone | yes |  |
| `created_at` | timestamp with time zone | no | `now()` |
| `updated_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `comments_delete` (delete), `comments_insert` (insert), `comments_read` (select), `comments_update` (update)

### `communities`

| column | type | null | default |
|---|---|---|---|
| `id` | uuid | no | `gen_random_uuid()` |
| `slug` | text | no |  |
| `name` | text | no |  |
| `tagline` | text | yes |  |
| `description` | text | yes |  |
| `category` | text | no | `'other'::text` |
| `visibility` | community_visibility | no | `'public'::community_visibility` |
| `requires_approval` | boolean | no | `false` |
| `city_id` | text | yes |  |
| `country_code` | character(2) | yes |  |
| `avatar_url` | text | yes |  |
| `cover_url` | text | yes |  |
| `rules` | text | yes |  |
| `created_by` | uuid | yes |  |
| `member_count` | integer | no | `0` |
| `is_verified` | boolean | no | `false` |
| `is_demo` | boolean | no | `false` |
| `removed_at` | timestamp with time zone | yes |  |
| `created_at` | timestamp with time zone | no | `now()` |
| `updated_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `communities_delete` (delete), `communities_insert` (insert), `communities_read` (select), `communities_read_anon` (select), `communities_update` (update)

### `community_invites`

| column | type | null | default |
|---|---|---|---|
| `id` | uuid | no | `gen_random_uuid()` |
| `community_id` | uuid | no |  |
| `code` | text | no | `substr(md5((gen_random_uuid())::text), 1, 18)` |
| `created_by` | uuid | yes |  |
| `expires_at` | timestamp with time zone | yes |  |
| `max_uses` | integer | yes |  |
| `uses` | integer | no | `0` |
| `created_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `invites_delete` (delete), `invites_insert` (insert), `invites_read` (select)

### `community_members`

| column | type | null | default |
|---|---|---|---|
| `community_id` | uuid | no |  |
| `user_id` | uuid | no |  |
| `role` | community_role | no | `'member'::community_role` |
| `status` | membership_status | no | `'active'::membership_status` |
| `is_hidden` | boolean | no | `false` |
| `joined_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `members_join` (insert), `members_leave` (delete), `members_read` (select)

### `consent_records`

| column | type | null | default |
|---|---|---|---|
| `id` | uuid | no | `gen_random_uuid()` |
| `user_id` | uuid | no |  |
| `purpose` | text | no |  |
| `version` | text | no |  |
| `granted` | boolean | no |  |
| `source` | text | no | `'web'::text` |
| `created_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `consent_insert` (insert), `consent_read` (select)

### `conversation_participants`

| column | type | null | default |
|---|---|---|---|
| `conversation_id` | uuid | no |  |
| `user_id` | uuid | no |  |
| `role` | text | no | `'member'::text` |
| `status` | participant_status | no | `'active'::participant_status` |
| `last_read_at` | timestamp with time zone | yes |  |
| `muted_until` | timestamp with time zone | yes |  |
| `joined_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `participants_read` (select), `participants_update_own` (update)

### `conversations`

| column | type | null | default |
|---|---|---|---|
| `id` | uuid | no | `gen_random_uuid()` |
| `type` | conversation_type | no |  |
| `title` | text | yes |  |
| `avatar_url` | text | yes |  |
| `community_id` | uuid | yes |  |
| `created_by` | uuid | yes |  |
| `last_message_at` | timestamp with time zone | yes |  |
| `created_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `conversations_read` (select)

### `event_attendees`

| column | type | null | default |
|---|---|---|---|
| `event_id` | uuid | no |  |
| `user_id` | uuid | no |  |
| `status` | rsvp_status | no | `'going'::rsvp_status` |
| `created_at` | timestamp with time zone | no | `now()` |
| `updated_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `attendees_delete` (delete), `attendees_insert` (insert), `attendees_read` (select), `attendees_update` (update)

### `event_comments`

| column | type | null | default |
|---|---|---|---|
| `id` | uuid | no | `gen_random_uuid()` |
| `event_id` | uuid | no |  |
| `author_id` | uuid | no |  |
| `body` | text | no |  |
| `is_demo` | boolean | no | `false` |
| `removed_at` | timestamp with time zone | yes |  |
| `created_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `ev_comments_delete` (delete), `ev_comments_insert` (insert), `ev_comments_read` (select)

### `event_invites`

| column | type | null | default |
|---|---|---|---|
| `event_id` | uuid | no |  |
| `user_id` | uuid | no |  |
| `invited_by` | uuid | yes |  |
| `created_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `invites_ev_delete` (delete), `invites_ev_insert` (insert), `invites_ev_read` (select)

Triggers: `trg_event_invite_notify` → `notify_event_invite()`: sends the invitee an `event_invite` notification (`data.event_title`, `data.starts_at`) for scheduled, not-removed events; at most 100 invitations per user per day (`RATE_LIMITED`).

### `events`

| column | type | null | default |
|---|---|---|---|
| `id` | uuid | no | `gen_random_uuid()` |
| `title` | text | no |  |
| `description` | text | yes |  |
| `cover_url` | text | yes |  |
| `category` | text | no | `'meetup'::text` |
| `starts_at` | timestamp with time zone | no |  |
| `ends_at` | timestamp with time zone | yes |  |
| `timezone` | text | no | `'Europe/Berlin'::text` |
| `mode` | event_mode | no | `'in_person'::event_mode` |
| `venue_name` | text | yes |  |
| `address` | text | yes |  |
| `city_id` | text | yes |  |
| `lat` | double precision | yes |  |
| `lng` | double precision | yes |  |
| `online_url` | text | yes |  |
| `ticket_url` | text | yes |  |
| `price_info` | text | yes |  |
| `capacity` | integer | yes |  |
| `community_id` | uuid | yes |  |
| `organizer_id` | uuid | yes |  |
| `visibility` | event_visibility | no | `'public'::event_visibility` |
| `attendee_visibility` | text | no | `'attendees'::text` |
| `status` | text | no | `'scheduled'::text` |
| `going_count` | integer | no | `0` |
| `interested_count` | integer | no | `0` |
| `is_featured` | boolean | no | `false` |
| `is_demo` | boolean | no | `false` |
| `removed_at` | timestamp with time zone | yes |  |
| `created_at` | timestamp with time zone | no | `now()` |
| `updated_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `events_delete` (delete), `events_insert` (insert), `events_read` (select), `events_read_anon` (select), `events_update` (update)

Column privileges: `anon` and `authenticated` may select every column **except `online_url`** (the meeting link). Clients read it with `get_event_online_url(p_event)`; insert and update of `online_url` are unaffected. A `select *` on `events` fails with `42501`.

Triggers: `trg_event_before` (organiser, protected columns, link blocklist, city-centre pin when no venue pin is given and the event is not online-only), `trg_events_links`, `trg_events_updated_at`, `trg_event_cancelled_notify` (status `scheduled` → `cancelled`) and `trg_event_deleted_notify` (organiser deletes an upcoming event): both send `event_cancelled` to everyone going or interested, with `data.reason` `cancelled` or `deleted` (account deletion sends reason `organiser_left` from `delete_my_account()`; moderation removals do not use this path).

### `feature_flags`

| column | type | null | default |
|---|---|---|---|
| `key` | text | no |  |
| `enabled` | boolean | no | `false` |
| `description` | text | yes |  |
| `updated_by` | uuid | yes |  |
| `updated_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `flags_read` (select), `flags_write` (all)

### `feedback`

| column | type | null | default |
|---|---|---|---|
| `id` | uuid | no | `gen_random_uuid()` |
| `user_id` | uuid | yes |  |
| `category` | text | no | `'general'::text` |
| `body` | text | no |  |
| `page` | text | yes |  |
| `status` | text | no | `'new'::text` |
| `created_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `feedback_insert` (insert), `feedback_read` (select), `feedback_update` (update)

### `follows`

| column | type | null | default |
|---|---|---|---|
| `follower_id` | uuid | no |  |
| `followee_id` | uuid | no |  |
| `created_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `follows_delete` (delete), `follows_insert` (insert), `follows_read` (select)

### `message_attachments`

| column | type | null | default |
|---|---|---|---|
| `id` | uuid | no | `gen_random_uuid()` |
| `message_id` | uuid | no |  |
| `storage_path` | text | no |  |
| `mime_type` | text | no |  |
| `width` | integer | yes |  |
| `height` | integer | yes |  |
| `created_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `attachments_insert` (insert), `attachments_read` (select)

### `messages`

| column | type | null | default |
|---|---|---|---|
| `id` | uuid | no | `gen_random_uuid()` |
| `conversation_id` | uuid | no |  |
| `sender_id` | uuid | yes |  |
| `body` | text | yes |  |
| `reply_to_id` | uuid | yes |  |
| `is_demo` | boolean | no | `false` |
| `created_at` | timestamp with time zone | no | `now()` |
| `edited_at` | timestamp with time zone | yes |  |
| `deleted_at` | timestamp with time zone | yes |  |

RLS: enabled · policies: `messages_insert` (insert), `messages_read` (select), `messages_update_own` (update)

### `moderation_actions`

| column | type | null | default |
|---|---|---|---|
| `id` | uuid | no | `gen_random_uuid()` |
| `moderator_id` | uuid | yes |  |
| `action` | moderation_action_type | no |  |
| `target_type` | report_target | no |  |
| `target_id` | uuid | no |  |
| `target_user_id` | uuid | yes |  |
| `report_id` | uuid | yes |  |
| `policy_ground` | text | no |  |
| `reason` | text | no |  |
| `automated` | boolean | no | `false` |
| `expires_at` | timestamp with time zone | yes |  |
| `created_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `modactions_read` (select)

### `notifications`

| column | type | null | default |
|---|---|---|---|
| `id` | uuid | no | `gen_random_uuid()` |
| `user_id` | uuid | no |  |
| `type` | text | no |  |
| `actor_id` | uuid | yes |  |
| `entity_type` | text | yes |  |
| `entity_id` | uuid | yes |  |
| `data` | jsonb | no | `'{}'::jsonb` |
| `read_at` | timestamp with time zone | yes |  |
| `created_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `notifications_delete` (delete), `notifications_read` (select), `notifications_update` (update)

### `post_media`

| column | type | null | default |
|---|---|---|---|
| `id` | uuid | no | `gen_random_uuid()` |
| `post_id` | uuid | no |  |
| `storage_path` | text | no |  |
| `width` | integer | yes |  |
| `height` | integer | yes |  |
| `alt_text` | text | yes |  |
| `position` | smallint | no | `0` |
| `created_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `post_media_delete` (delete), `post_media_insert` (insert), `post_media_read` (select)

### `posts`

| column | type | null | default |
|---|---|---|---|
| `id` | uuid | no | `gen_random_uuid()` |
| `author_id` | uuid | no |  |
| `community_id` | uuid | yes |  |
| `body` | text | no | `''::text` |
| `visibility` | post_visibility | no | `'public'::post_visibility` |
| `city_id` | text | yes |  |
| `shared_post_id` | uuid | yes |  |
| `event_id` | uuid | yes |  |
| `is_pinned` | boolean | no | `false` |
| `comment_count` | integer | no | `0` |
| `reaction_count` | integer | no | `0` |
| `is_demo` | boolean | no | `false` |
| `removed_at` | timestamp with time zone | yes |  |
| `removed_reason` | text | yes |  |
| `created_at` | timestamp with time zone | no | `now()` |
| `updated_at` | timestamp with time zone | no | `now()` |
| `edited_at` | timestamp with time zone | yes |  |

RLS: enabled · policies: `posts_delete` (delete), `posts_insert` (insert), `posts_read` (select), `posts_update` (update)

### `profile_heritage`

| column | type | null | default |
|---|---|---|---|
| `user_id` | uuid | no |  |
| `tags` | text[] | no | `'{}'::text[]` |
| `visibility` | text | no | `'private'::text` |
| `updated_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `heritage_delete` (delete), `heritage_insert` (insert), `heritage_read` (select), `heritage_update` (update)

### `profiles`

| column | type | null | default |
|---|---|---|---|
| `id` | uuid | no |  |
| `username` | text | no |  |
| `display_name` | text | no |  |
| `bio` | text | yes |  |
| `avatar_url` | text | yes |  |
| `cover_url` | text | yes |  |
| `city_id` | text | yes |  |
| `languages` | text[] | no | `'{}'::text[]` |
| `interests` | text[] | no | `'{}'::text[]` |
| `profile_visibility` | text | no | `'members'::text` |
| `is_verified` | boolean | no | `false` |
| `is_demo` | boolean | no | `false` |
| `age_confirmed_at` | timestamp with time zone | yes |  |
| `onboarding_completed` | boolean | no | `false` |
| `referred_by` | uuid | yes |  |
| `created_at` | timestamp with time zone | no | `now()` |
| `updated_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `profiles_read_members` (select), `profiles_read_public` (select), `profiles_update_own` (update)

### `push_tokens`

| column | type | null | default |
|---|---|---|---|
| `id` | uuid | no | `gen_random_uuid()` |
| `user_id` | uuid | no |  |
| `token` | text | no |  |
| `platform` | text | no |  |
| `created_at` | timestamp with time zone | no | `now()` |
| `last_seen_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `push_delete` (delete), `push_insert` (insert), `push_read` (select), `push_update` (update)

### `rate_limit_events`

| column | type | null | default |
|---|---|---|---|
| `id` | bigint | no |  |
| `user_id` | uuid | no |  |
| `action` | text | no |  |
| `created_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: none

### `reactions`

| column | type | null | default |
|---|---|---|---|
| `post_id` | uuid | no |  |
| `user_id` | uuid | no |  |
| `type` | text | no | `'love'::text` |
| `created_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `reactions_delete` (delete), `reactions_insert` (insert), `reactions_read` (select), `reactions_update` (update)

### `reports`

| column | type | null | default |
|---|---|---|---|
| `id` | uuid | no | `gen_random_uuid()` |
| `reporter_id` | uuid | yes |  |
| `target_type` | report_target | no |  |
| `target_id` | uuid | no |  |
| `target_user_id` | uuid | yes |  |
| `reason` | report_reason | no |  |
| `details` | text | yes |  |
| `illegal_content_notice` | boolean | no | `false` |
| `snapshot` | jsonb | yes |  |
| `status` | report_status | no | `'open'::report_status` |
| `assigned_to` | uuid | yes |  |
| `resolution_note` | text | yes |  |
| `created_at` | timestamp with time zone | no | `now()` |
| `updated_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `reports_insert` (insert), `reports_read` (select), `reports_update` (update)

### `saved_posts`

| column | type | null | default |
|---|---|---|---|
| `user_id` | uuid | no |  |
| `post_id` | uuid | no |  |
| `created_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `saved_delete` (delete), `saved_insert` (insert), `saved_read` (select)

### `user_roles`

| column | type | null | default |
|---|---|---|---|
| `id` | uuid | no | `gen_random_uuid()` |
| `user_id` | uuid | no |  |
| `role` | app_role | no |  |
| `granted_by` | uuid | yes |  |
| `created_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `roles_read` (select)

### `user_settings`

| column | type | null | default |
|---|---|---|---|
| `user_id` | uuid | no |  |
| `dm_policy` | text | no | `'requests'::text` |
| `show_read_receipts` | boolean | no | `true` |
| `show_typing` | boolean | no | `true` |
| `discoverable` | boolean | no | `true` |
| `event_attendance_visibility` | text | no | `'attendees'::text` |
| `notify_push` | jsonb | no | `'{"events": true, "follows": true, "comments": true, "messag` |
| `notify_email` | jsonb | no | `'{"safety": true, "product": false}'::jsonb` |
| `locale` | text | no | `'en'::text` |
| `theme` | text | no | `'system'::text` |
| `reduced_motion` | boolean | no | `false` |
| `last_active_at` | timestamp with time zone | yes |  |
| `updated_at` | timestamp with time zone | no | `now()` |

RLS: enabled · policies: `settings_own_read` (select), `settings_own_update` (update)


## Functions

`definer` = `SECURITY DEFINER` with a pinned `search_path`; every definer RPC re-checks the caller itself (`auth.uid()`, roles from `user_roles`). "server only" = no client role can execute it (run as `postgres`/service role, e.g. from the SQL editor or a scheduled job). Trigger functions are not listed.

### Client API (`public` schema, exposed through the Data API)

| function | returns | security | executable by |
|---|---|---|---|
| `add_group_members(p_conversation uuid, p_members uuid[])` | integer | definer | authenticated |
| `admin_list_users(p_query text, p_limit integer, p_offset integer)` | TABLE(id uuid, username text, display_name text, avatar_url text, city_id text, is_verified boolean, is_demo boolean, created_at timestamp with time zone, last_active_at timestamp with time zone, status account_status, restriction_until timestamp with time zone, roles app_role[]) | definer | authenticated |
| `admin_review_business(p_business uuid, p_status business_status, p_note text)` | void | definer | authenticated |
| `admin_set_featured(p_kind text, p_id uuid, p_featured boolean)` | void | definer | authenticated |
| `admin_set_role(p_user uuid, p_role app_role, p_grant boolean)` | void | definer | authenticated |
| `admin_set_verified(p_kind text, p_id uuid, p_verified boolean)` | void | definer | authenticated |
| `admin_stats()` | jsonb | definer | authenticated |
| `bootstrap_super_admin(p_email text)` | void | definer | — (server only) |
| `create_group_conversation(p_title text, p_members uuid[])` | uuid | definer | authenticated |
| `delete_my_account()` | void | definer | authenticated |
| `export_my_data()` | jsonb | definer | authenticated |
| `get_city_activity()` | TABLE(city_id text, name text, country_code character, lat double precision, lng double precision, communities bigint, upcoming_events bigint, members bigint) | definer | anon, authenticated |
| `get_feed(p_tab text, p_before timestamp with time zone, p_limit integer, p_city text, p_community uuid, p_author uuid)` | SETOF posts | invoker | authenticated |
| `get_inbox()` | TABLE(conversation_id uuid, type conversation_type, title text, avatar_url text, community_id uuid, my_status participant_status, muted_until timestamp with time zone, last_message_at timestamp with time zone, last_message_body text, last_message_sender uuid, unread_count bigint, other_user_id uuid, other_username text, other_display_name text, other_avatar_url text, other_is_verified boolean) | definer | authenticated |
| `get_event_online_url(p_event uuid)` | text | definer | authenticated |
| `get_my_blocked_accounts()` | TABLE(blocked_id uuid, username text, display_name text, avatar_url text, blocked_at timestamp with time zone) | definer | authenticated |
| `get_map_items(p_kinds text[])` | TABLE(kind text, id uuid, title text, subtitle text, category text, slug text, city_id text, lat double precision, lng double precision, starts_at timestamp with time zone, member_count integer, is_featured boolean) | invoker | anon, authenticated |
| `get_read_receipts(p_conversation uuid)` | TABLE(user_id uuid, last_read_at timestamp with time zone) | definer | authenticated |
| `join_community_with_invite(p_code text)` | uuid | definer | authenticated |
| `leave_conversation(p_conversation uuid)` | void | definer | authenticated |
| `manage_community_member(p_community uuid, p_user uuid, p_action text)` | void | definer | authenticated |
| `mark_conversation_read(p_conversation uuid)` | void | invoker | authenticated |
| `mod_resolve_appeal(p_appeal uuid, p_reverse boolean, p_note text)` | void | definer | authenticated |
| `mod_resolve_report(p_report uuid, p_action moderation_action_type, p_policy text, p_reason text, p_suspend_days integer)` | uuid | definer | authenticated |
| `mod_set_report_status(p_report uuid, p_status report_status)` | void | definer | authenticated |
| `mod_take_action(p_target_type report_target, p_target_id uuid, p_action moderation_action_type, p_policy text, p_reason text, p_suspend_days integer)` | uuid | definer | authenticated |
| `purge_demo_data()` | jsonb | definer | — (server only) |
| `respond_message_request(p_conversation uuid, p_accept boolean)` | void | definer | authenticated |
| `run_retention()` | jsonb | definer | — (server only) |
| `search_all(p_query text)` | jsonb | definer | authenticated |
| `set_membership_hidden(p_community uuid, p_hidden boolean)` | void | definer | authenticated |
| `start_direct_conversation(p_other uuid)` | uuid | definer | authenticated |
| `touch_last_active()` | void | definer | authenticated |
| `typing_allowed(p_user uuid)` | boolean | definer | authenticated |

### Internal helpers (`private` schema, NOT exposed through the Data API)

These are called by RLS policies, triggers and the RPCs above. `EXECUTE` is granted to `authenticated`/`anon` only where a policy evaluated as that role must call the function; the `private` schema is not in the Data API's exposed schemas, so none of them can be called over HTTP (`/rest/v1/rpc/...`). Test T32 asserts that no helper is left in `public`.

| function | returns | security | executable by (inside SQL only) |
|---|---|---|---|
| `_apply_moderation(p_target_type report_target, p_target_id uuid, p_action moderation_action_type, p_policy text, p_reason text, p_report uuid, p_suspend_days integer)` | uuid | definer | — (server only) |
| `_require_auth()` | uuid | invoker | authenticated |
| `_require_staff()` | uuid | definer | authenticated |
| `account_status_of(_uid uuid)` | account_status | definer | anon, authenticated |
| `add_people_to_group(_conv uuid, _inviter uuid, _members uuid[], _title text)` | integer | definer | — (server only) |
| `can_admin_community(_cid uuid, _uid uuid)` | boolean | definer | anon, authenticated |
| `can_create(_uid uuid)` | boolean | definer | authenticated |
| `can_moderate_community(_cid uuid, _uid uuid)` | boolean | definer | anon, authenticated |
| `can_see_participant(_conv uuid, _uid uuid, _viewer uuid)` | boolean | definer | authenticated |
| `can_post(_uid uuid)` | boolean | definer | authenticated |
| `can_view_attendee(_event uuid, _attendee uuid, _viewer uuid)` | boolean | definer | anon, authenticated |
| `can_view_community_content(_cid uuid, _uid uuid)` | boolean | definer | anon, authenticated |
| `chat_path_conversation(_name text)` | uuid | invoker | authenticated |
| `community_role_of(_cid uuid, _uid uuid)` | community_role | definer | anon, authenticated |
| `contains_blocked_link(_text text)` | boolean | definer | authenticated |
| `enforce_rate_limit(_uid uuid, _action text, _max integer, _window interval)` | void | definer | — (server only) |
| `group_invite_status(_inviter uuid, _invitee uuid)` | participant_status | definer | — (server only) |
| `has_any_membership(_cid uuid, _uid uuid)` | boolean | definer | anon, authenticated |
| `has_role(_uid uuid, _role app_role)` | boolean | definer | anon, authenticated |
| `is_admin(_uid uuid)` | boolean | definer | anon, authenticated |
| `is_blocked_between(_a uuid, _b uuid)` | boolean | definer | anon, authenticated |
| `is_community_member(_cid uuid, _uid uuid)` | boolean | definer | anon, authenticated |
| `is_conversation_participant(_conv uuid, _uid uuid, _include_requests boolean)` | boolean | definer | anon, authenticated |
| `is_event_attendee(_event uuid, _uid uuid)` | boolean | definer | anon, authenticated |
| `is_event_manager(_event uuid, _uid uuid)` | boolean | definer | anon, authenticated |
| `is_following(_follower uuid, _followee uuid)` | boolean | definer | anon, authenticated |
| `is_internal()` | boolean | invoker | anon, authenticated |
| `is_staff(_uid uuid)` | boolean | definer | anon, authenticated |
| `notify_user(_user uuid, _type text, _actor uuid, _entity_type text, _entity_id uuid, _data jsonb)` | void | definer | — (server only) |
| `write_audit(_action text, _entity_type text, _entity_id text, _details jsonb)` | void | definer | — (server only) |

## Storage buckets

| bucket | public | limit | MIME | write | read |
|---|---|---|---|---|---|
| `avatars` | yes | 5 MB | jpeg/png/webp | own folder `<uid>/…` | anyone with the public URL; listing only within the own folder (T29) |
| `covers` | yes | 8 MB | jpeg/png/webp | own folder | as avatars |
| `post-media` | no | 10 MB | jpeg/png/webp/gif | own folder | the uploader, plus anyone who can see the post that attaches the file (`post_media.storage_path`), via signed URLs (T35) |
| `chat-media` | no | 10 MB | jpeg/png/webp/gif | active participants of `<conversation_id>/…` | participants only (signed URLs); staff only for files attached to a reported message |

## Realtime

Publication `supabase_realtime` includes `messages`, `notifications`, `comments`, `event_attendees`. `conversation_participants` is deliberately **not** published (its rows carry other participants' read state; clients refetch `get_inbox()` instead). Realtime `postgres_changes` respects RLS, so a client only receives rows it can `select`. Typing indicators use broadcast channels (`conversation:<conversation_id>`); the client first checks `typing_allowed(p_user)`, which requires an active shared conversation and respects the other user's `show_typing` setting.

## Retention-relevant behaviour

- Account deletion (`delete_my_account()`): deletes the `auth.users` row → cascades to profile and all personal rows; message bodies the user sent are nulled; rate-limit rows are deleted; communities the user owned are handed to the next admin, else moderator, else longest-standing member (who is notified with `community_ownership`); upcoming events the user organised are deleted and their attendees receive an `event_cancelled` notification; an audit row stores only an md5 hash of the id.
- Suspension/ban (`mod_take_action` / `mod_resolve_report`): also deletes the user's `auth.sessions` rows so refresh tokens stop working immediately (access tokens expire with their normal JWT lifetime).
- `run_retention()` (server only; periods are **proposals** pending owner/DPO sign-off, see `docs/legal/drafts/data-retention-policy.md`): deletes `rate_limit_events` > 2 days, read notifications > 180 days and all notifications > 365 days, clears report evidence snapshots 12 months after a report was closed, purges removed posts/comments 6 months after removal (posts only if no appeal is open), audit logs > 3 years and closed feedback > 2 years. It must be scheduled daily once `pg_cron` is enabled on the project (not installed on Lovable Cloud as of 2026-12-11; see the launch checklist).
- Reports/moderation actions survive account deletion with the user reference set to null (DSA record keeping).

## Verification

`supabase/test/rls_security_tests.sql` runs **44** adversarial authorization and behaviour tests (T00–T43) in one transaction and always rolls everything back (safe on a live database). `supabase/test/run_tests.sh` runs it locally; the GitHub Actions workflow `hodi-db-security-tests.yml` runs it on every change under `diaspora-network/supabase/`.

- Local (PostgreSQL 16, clean build of 001–008, and again after re-applying 001–008 on top for idempotency): **44 passed, 0 failed** (2026-12-12).
- Lovable Cloud (PostgreSQL 17, the real project database), 2026-12-12: **44 passed, 0 failed**, the full current suite including the Realtime channel test T36 — evidence in `docs/qa/rls-cloud-run.md` (an earlier run on 2026-12-11 passed 36/36 on the suite before T36).
