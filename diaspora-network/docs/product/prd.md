# Hodi: Product Requirements Document (MVP)

| | |
|---|---|
| Status | Draft v0.1, pre-launch |
| Date | 2026-12-11 |
| Operator | Butterweiche Media, Germany (`[OPERATOR_LEGAL_NAME]`) |
| Scope | MVP for web app/PWA and Android app on the shared Lovable Cloud (Supabase) backend |
| Source of truth for behaviour | `supabase/schema/001_core.sql` … `008_demo_seed.sql`; `docs/tech/api.md`; `docs/tech/database-schema.md` |
| Related | `docs/strategy/product-strategy.md`, `docs/trust-safety/trust-safety-playbook.md`, `docs/trust-safety/security-review.md`, `docs/launch/roadmap.md`, `docs/legal/compliance-assessment.md` |

**Conventions.** MUST / SHOULD / MAY as in RFC 2119. IDs: `US-` user story, `FR-` functional requirement, `AC-` acceptance criterion. Each requirement carries a status:

- **[BE]** enforced by the backend today (trigger, RLS policy or RPC). Acceptance criteria for [BE] items describe real, tested or code-reviewed behaviour.
- **[CL]** must be implemented in the client (web/Android); the backend does not enforce it.
- **[PLANNED]** not built yet; target phase in `docs/launch/roadmap.md`.
- **[DEFECT]** the backend behaves differently from the requirement today; see the finding ID in `docs/trust-safety/security-review.md` §6.

> No user research has been done. Personas are proto-personas (assumptions). Nothing in this PRD is evidence of user demand.

---

## 1. Overview

Hodi helps people of African heritage and their friends in European cities discover communities, events and Afro-owned businesses, and connect without sharing phone numbers. Launch market: Germany (Berlin and Frankfurt/Rhine-Main closed beta first). Language: English first, German second. Strategy and problem hypotheses: `docs/strategy/product-strategy.md` §2.

---

## 2. Goals and non-goals

### 2.1 Goals (MVP)

| ID | Goal | How we will know (proposal, measured in closed beta) |
|---|---|---|
| G1 | A newcomer finds and joins at least one relevant community or event in their first session | Activation rate (strategy §8): city set + ≥1 community joined or RSVP or follow within 7 days |
| G2 | Organizers can run a community and its events on Hodi without exchanging phone numbers | ≥10 active organizers per pilot city; organizers post or create events at least every 14 days |
| G3 | Members can reach strangers safely ("Send a Hodi" / "Karibu") | Hodi acceptance rate; blocks and reports per 1,000 accepted Hodis stay within guardrails |
| G4 | The service is legally launchable in Germany | All launch blockers in `compliance-assessment.md` §14 and security review §7 closed |
| G5 | The app is fast and accessible on a mid-range Android phone | Performance budgets (§9) and WCAG 2.1 AA checklist (§8) pass |

### 2.2 Non-goals (MVP)

No stories (`stories` flag off); no ticketing or payments (`ticketing` off); no dating features; no iOS app; no UK availability (`uk_availability` off); no end-to-end encryption claims; no user location tracking or "people near me"; no personalised feed ranking; no automated moderation decisions (`ai_triage` off); no scanning of private messages; no ads or paid placements sold; no video or audio uploads. Rationale: strategy §7.2.

---

## 3. Proto-personas (assumptions, not research findings)

These personas are **assumptions** derived from desk research (`market-research.md` §3–§7). They have not been validated. They exist to make trade-offs explicit and must be replaced by research-based personas after the interviews in strategy §9 (V2).

| ID | Proto-persona | Context (assumed) | Goals | Frustrations (hypotheses) | Design implications |
|---|---|---|---|---|---|
| PP1 | **The newcomer** | Arrived in a German city within the last year (work, family reunion, protection, training). Speaks English, French, Tigrinya, Somali or Arabic; German still basic. Android phone, prepaid data. | Find food, hair, a faith community and first friends; understand what is on. | Doesn't know which WhatsApp groups exist; nervous about giving out a phone number; generic forums are empty or outdated. | English-first copy; city picker at onboarding; no phone numbers; data-light pages; safety copy that never asks about residence status. |
| PP2 | **The student** | Bachelor's or master's student, 19–28, arrived recently or second-generation. | Find the African student association, parties, study and career events. | Student groups are fragile and change every semester. | `university` / `students` categories; event RSVP and calendar; community chats; fast onboarding. |
| PP3 | **The second-generation professional** | Afro-German or Afro-European, 25–45, German citizen, fluent in German. | Professional and social network with people who share their experience; family events. | "Expat" products don't fit; generic networks feel unsafe for Black users. | German UI; `professional` and `family` communities; strong privacy controls; no ethnicity labels. |
| PP4 | **The organizer** | Runs a hometown association, church group, student society or party series. Volunteers or small promoters. | Reach new members, manage join requests, publish events, keep a safe space. | Admin burden across many WhatsApp groups; spam; no RSVP overview. | Roles, approvals, invites, hidden communities, pinned posts, events with capacity, attendee privacy, `.ics` export. |
| PP5 | **The small business owner** | Afro shop, salon or barber, restaurant, photographer, DJ. Often a sole trader. | Be found by the community; show opening hours and location. | Generic ads are expensive; Google listing doesn't reach the community. | Business directory with review; map pin; guidance not to publish a private phone number. |
| PP6 | **The ally** | Friend, partner, colleague or culture fan. | Join public events and communities respectfully. | Unsure whether they are welcome. | Open sign-up; public communities; clear community rules. |
| PP7 | **The moderator (staff)** | Butterweiche Media staff member (today only the owner). | Resolve reports quickly and fairly; keep records for DSA. | Context switching; distressing content; no second reviewer yet. | Admin Center queues, templates, priority sorting, blur-by-default, audit log. |

---

## 4. Scope overview

| Area | Section | Backend status | Feature flag |
|---|---|---|---|
| Auth & onboarding | §6.1 | [BE] + [CL] | — |
| Profiles | §6.2 | [BE] | — |
| Feed & posts | §6.3 | [BE] | — |
| Communities | §6.4 | [BE] | — |
| Messaging incl. message requests | §6.5 | [BE]; group chats [DEFECT] F-01 | `group_chats` (on) |
| Events & calendar | §6.6 | [BE]; calendar and `.ics` [CL] | — |
| Map | §6.7 | [BE] | `map_3d` (on) |
| Businesses | §6.8 | [BE] | `business_directory` (on) |
| Notifications | §6.9 | In-app [BE]; push [PLANNED], blocked on owner's Firebase project | — |
| Search | §6.10 | [BE] | — |
| Settings & privacy | §6.11 | [BE] | — |
| Safety: reporting & blocking | §6.12 | [BE] | — |
| Admin Center | §6.13 | RPCs [BE]; UI [CL] | `ai_triage` (off) |
| Stories, ticketing, UK | — | Out of scope | `stories`, `ticketing`, `uk_availability` (all off) |

Feature flags are readable by everyone (`feature_flags`, `004_rls.sql`) and writable by admins. The client MUST hide flagged-off features entirely (no dead buttons).

---

## 5. Cross-cutting requirements

### 5.1 Error handling

Database errors carry a machine-readable prefix in `error.message` (`docs/tech/api.md`). The client MUST map them to localised copy and MUST NOT show raw database text.

| Prefix / code | Raised where (actual behaviour) | Suggested copy (EN) |
|---|---|---|
| `RATE_LIMITED` | Any rate-limited action (§5.2) | "You're doing that a lot. Try again in a few minutes." |
| `ACCOUNT_RESTRICTED` | Posting, commenting, messaging when suspended/banned; creating communities, events, businesses, groups or cold DMs when restricted, suspended or banned | "Your account can't do this right now. See Settings → Account status." |
| `BLOCKED` | Follow, comment, react, message or start a DM across a block; **also** sending a message after the recipient declined the request | "You can't interact with this account." |
| `BLOCKED_LINK` | Link to a blocked domain in a new post, post edit, new comment, new event (description), new event comment, new message or message edit | "That link isn't allowed on Hodi." |
| `CONSENT_REQUIRED` | Saving heritage tags without a current consent record | Open the heritage consent sheet |
| `INVITE_ONLY` | Direct join of a hidden community | "This community is invite-only." |
| `INVALID_INVITE` | Expired, unknown or used-up invite code | "This invite link has expired." |
| `EVENT_FULL` / `EVENT_ENDED` / `EVENT_UNAVAILABLE` | RSVP "going" at capacity / after end (end time, or start + 6 h) / cancelled or removed event | "This event is full / over / no longer available." |
| `REQUEST_PENDING` | Requester tries to send a 4th message before acceptance | "Wait for them to say Karibu." |
| `NOT_A_PARTICIPANT` | Recipient tries to reply before accepting a request; non-participant writes to a conversation | "Accept the request to reply." / generic |
| `DM_CLOSED` | Recipient's DM policy is `following_only` and they don't follow the sender | "This person isn't accepting messages from you." |
| `MEMBERS_ONLY` | Commenting on a community post without active membership | "Join the community first." |
| `FORBIDDEN` | Missing rights (membership changes, staff RPCs, community events by non-moderators, appeal self-review) | Generic "You don't have permission to do that." |
| `UNAUTHENTICATED` | RPC without a session | Redirect to sign-in |
| `NOT_FOUND`, `INVALID…` | Missing row or bad input (e.g. message yourself, report your own content) | Generic validation copy |
| PostgREST 401/403, Postgres `42501` ("row-level security") | Insert/update outside RLS, e.g. posting into a community you are not an active member of, following while suspended | Generic "You can't do that here." (the backend does **not** return `MEMBERS_ONLY` for posts) |
| Postgres `23514` (check violation) | Text over limit, bad pattern (username, slug, https URL) | Field-level validation message (validate client-side first) |
| Postgres `23505` (unique violation) | Username or slug taken; duplicate follow, save or appeal | "Already taken" / silently treat as success where idempotent |

Note: `docs/tech/api.md` describes `REQUEST_PENDING` as also covering "not yet accepted" and `DM_CLOSED` as covering a declined request. The actual codes are `NOT_A_PARTICIPANT` and `BLOCKED` respectively (verified locally 2026-12-11). Map both.

### 5.2 Limits enforced by the backend [BE]

**Rate limits** (`enforce_rate_limit`, sliding window, staff exempt, error `RATE_LIMITED`):

| Action | Limit | Action key |
|---|---|---|
| Create post | 10 per 10 min | `post` |
| Comment (post comments **and** event comments share the key) | 30 per 5 min | `comment` |
| React (new reactions only) | 120 per 10 min | `reaction` |
| Send message | 60 per min | `message` |
| Cold DM / message request | 20 per day | `message_request` |
| Create community | 3 per day | `create_community` |
| Create event | 10 per day | `create_event` |
| Submit business | 5 per day | `submit_business` |
| Report | 20 per hour | `report` |
| Follow | 100 per hour | `follow` |
| RSVP (new RSVPs only) | 60 per hour | `rsvp` |
| Join community (incl. via invite) | 30 per hour | `join_community` |
| Create group chat | 10 per day | `create_group` |
| Appeal | 5 per day | `appeal` |
| Feedback | 10 per day | `feedback` |

**Text and media limits** (`CHECK` constraints and bucket settings):

| Field | Limit |
|---|---|
| Username | `^[a-z0-9_.]{3,30}$`, unique, stored lowercase |
| Display name | 1–60 chars |
| Bio | ≤ 500 |
| Post body | ≤ 5,000 |
| Comment / event comment | 1–2,000 |
| Message | ≤ 4,000 |
| Image alt text | ≤ 300 |
| Community name / tagline / description / rules | 3–80 / ≤ 140 / ≤ 4,000 / ≤ 4,000; slug `^[a-z0-9-]{3,60}$` |
| Event title / description / venue / address / price info | 3–120 / ≤ 6,000 / ≤ 160 / ≤ 300 / ≤ 120; `online_url` and `ticket_url` must start with `https://` |
| Business name / description / address / phone / Instagram | 2–120 / ≤ 3,000 / ≤ 300 / ≤ 40 / ≤ 60; website `http(s)://`; slug `^[a-z0-9-]{3,80}$` |
| Group chat title | 1–80 |
| Heritage tags | ≤ 10 |
| Report details / appeal body / feedback | ≤ 2,000 / 10–3,000 / 3–3,000 |
| Avatars / covers / post media / chat media | 5 MB / 8 MB / 10 MB / 10 MB; JPEG, PNG, WebP (+ GIF for post and chat media) |

The client SHOULD downscale images to ≤ 2,048 px and convert to WebP before upload (`docs/tech/api.md` §12). Re-encoding also drops EXIF/GPS metadata; the backend does **not** strip EXIF (security review F-14).

### 5.3 Account standing [BE]

`account_status_of()` returns `active`, `restricted`, `suspended` or `banned`. A `restricted` or `suspended` status with a past `until` date counts as `active`.

| Action | active | restricted | suspended / banned |
|---|---|---|---|
| Read content | yes | yes | yes |
| Post, comment, event comment, send message, follow | yes | yes | **no** (`ACCOUNT_RESTRICTED` or RLS error for follow) |
| Create community, event, business, group chat, cold DM | yes | **no** | **no** |
| React, RSVP, join community, save post | yes | yes | **yes today** [DEFECT F-07]; requirement: no |
| Report, appeal, block, export data, delete account | yes | yes | yes (MUST stay possible) |

A ban does not end the user's sign-in session (no Auth-level ban today). Requirement [PLANNED]: a ban also sets an Auth ban so the account cannot sign in, while export, deletion and appeal remain possible through a support route.

### 5.4 Blocking [BE]

When A blocks B (`blocks` insert):

- Follows between A and B are removed in both directions; B's pending message requests to A are declined.
- Neither can see the other's profile, posts, comments, event comments, heritage tags or event attendance (RLS uses `is_blocked_between` in both directions). Events organised by the other are hidden.
- Neither can follow, comment on the other's posts, react to them, start a DM or send messages in a direct conversation (`BLOCKED`).
- No notifications are created between them; blocked direct conversations disappear from the inbox; blocked users don't appear in people search.
- Unblocking (delete own block row) does not restore follows or declined requests.
- In **group and community chats**, messages from a blocked user are still delivered by the backend; the client MUST collapse them ("Message from a blocked account") [CL].

### 5.5 Lists, loading and states [CL]

Every list MUST have loading (skeleton), empty (helpful call to action), error (retry) and success states. Lists use keyset pagination on `created_at` (or `starts_at` for events), 20 items per page; `get_feed` caps `p_limit` at 50. Every visible control MUST work or be marked "Coming soon".

### 5.6 Demo data [BE] + [CL]

Before launch the database contains fictional demo content (`is_demo = true`): 8 "(demo)" personas on `@demo.invalid` without passwords, 7 communities, 6 events, 12 posts, 6 "Sample:" businesses. The client MUST label demo items visibly. Demo data MUST be removed with `select public.purge_demo_data();` (server-only) before real users are invited to the closed beta.

---

## 6. Feature requirements

### 6.1 Auth and onboarding

**User stories**

- US-AUTH-1: As a newcomer, I can create an account with email and password without giving a phone number.
- US-AUTH-2: As a user, I can optionally sign in with Google.
- US-AUTH-3: As a new member, I confirm I am 18+ and accept the Terms and the Privacy Policy before I can post.
- US-AUTH-4: As a new member, I pick my city, languages and interests and see communities and events near me.
- US-AUTH-5: As a member, I can add heritage tags only after I explicitly consent, and I can withdraw that consent at any time.
- US-AUTH-6: As a member, I can reset my password by email.

**Functional requirements**

- FR-AUTH-1 [BE] Sign-up takes email, password, `username`, `display_name` (user metadata). A trigger (`handle_new_user`) creates `profiles`, `user_settings`, `account_restrictions` (active) and the base `user` role.
- FR-AUTH-2 [BE] Username normalisation: lowercase; characters outside `[a-z0-9_.]` removed; if shorter than 3 chars it becomes `member` + 6 characters of the user id; truncated to 24; a 4-digit suffix is added on collision. The client MUST show the final username after sign-up.
- FR-AUTH-3 [CL] No screen in sign-up, onboarding or settings asks for a phone number, ethnicity, nationality, residence status or religion.
- FR-AUTH-4 [CL] After the session exists (email confirmed), the client inserts `consent_records` rows `terms`, `privacy`, `age_18_plus` (with current versions, `source` `web` or `android`) and sets `profiles.age_confirmed_at`. Until this is done the client MUST block all content creation (Play UGC policy). Backend enforcement is [PLANNED] (F-10).
- FR-AUTH-5 [CL] The 18+ step is a self-declaration with plain copy: "Hodi is for adults (18+)". It is not age assurance (`compliance-assessment.md` §3.3).
- FR-AUTH-6 [CL] Google Sign-In script loads only when the user taps "Continue with Google" (§ 25 TDDDG). Email sign-up is always offered.
- FR-AUTH-7 [CL] Onboarding: (1) city from the 72-city list with launch cities first (`cities.is_launch_city`: Berlin, Frankfurt am Main, Hamburg, Cologne, Düsseldorf, Munich, Stuttgart); (2) languages; (3) interests; (4) suggested communities and upcoming events in the city; (5) a one-screen explanation of "Send a Hodi" / "Karibu" and the default DM policy; (6) optional heritage tags behind a consent sheet. Sets `onboarding_completed = true`.
- FR-AUTH-8 [CL] While `uk_availability` is off, UK cities (`country_code = 'GB'`) MUST NOT be offered and UK-targeted copy MUST NOT appear. (This is not geo-blocking and does not by itself take the service out of UK OSA scope.)
- FR-AUTH-9 [CL] Notification permission is **not** requested during onboarding (asked in context, §6.9).
- FR-AUTH-10 [PLANNED, release blocker] Email confirmation on, CAPTCHA on sign-up and password reset, leaked-password protection, custom SMTP sender (security review §7).

**Acceptance criteria**

- AC-AUTH-1 [BE] Signing up with username `Alice_T` produces username `alice_t` (test T00).
- AC-AUTH-2 [BE] Signing up with `is_demo` in user metadata does not mark the profile as demo (only server-controlled app metadata can).
- AC-AUTH-3 [CL] With email confirmation on, an unconfirmed user sees "Check your inbox" and has no session.
- AC-AUTH-4 [CL] A user who skipped the consent step cannot open the post, comment or message composer.
- AC-AUTH-5 [BE] Inserting heritage tags without a granted `heritage_affiliations` consent returns `CONSENT_REQUIRED`; with consent the row is saved with visibility `private` by default (T16).
- AC-AUTH-6 [BE] Inserting a `heritage_affiliations` consent with `granted = false` deletes the user's heritage row immediately (T16c).
- AC-AUTH-7 [CL] The heritage consent sheet is separate from Terms, unticked by default, names the category ("may reveal your ethnic or national origin"), purpose, visibility and how to withdraw.

**Edge cases:** Google account without a name (username falls back to `member…`); display name longer than 60 chars from Google (truncated at sign-up, but later edits must be validated client-side); user abandons onboarding (resume at the next sign-in until `onboarding_completed`); user changes email (Auth flow; confirm new address).

### 6.2 Profiles

**User stories**

- US-PROF-1: As a member, I can set my display name, bio, avatar, cover, city, languages and interests.
- US-PROF-2: As a member, I choose whether my profile is visible to signed-out visitors (`public`) or only to signed-in members (`members`, default).
- US-PROF-3: As a member, I see who I follow and who follows me, and I can follow others.
- US-PROF-4: As a member, I see a verification badge on accounts verified by Hodi staff.

**Functional requirements**

- FR-PROF-1 [BE] Visibility: `members` profiles are readable by any signed-in user who is not blocked either way; `public` profiles are also readable by signed-out visitors (all profile columns, including city, languages and interests).
- FR-PROF-2 [BE] Clients cannot change `is_verified`, `is_demo`, `id`, `created_at` or an existing `referred_by` (silently reverted). Only admins verify (`admin_set_verified`).
- FR-PROF-3 [BE] Username can be changed (pattern and uniqueness apply). Requirement [PLANNED]: a cooldown (e.g. 30 days) and keeping the old handle reserved for a period, to limit impersonation.
- FR-PROF-4 [BE] Avatars go to `avatars/<uid>/…` (public bucket, 5 MB), covers to `covers/<uid>/…` (public, 8 MB). Users can write only into their own folder (T26). Files are served by public URL, but nobody can list other users' folders (T29).
- FR-PROF-5 [BE] The follow graph is readable by all signed-in members. The privacy notice and the profile screen MUST say so [CL].
- FR-PROF-6 [BE] Heritage tags (≤ 10) have visibility `private` (default), `members` or `public`. **Today `public` behaves like `members`** (no signed-out read policy). The client SHOULD offer "Only me" and "Members" only, until a decision is made.
- FR-PROF-7 [CL] The profile shows the user's communities only where the membership is visible to the viewer (hidden memberships are excluded by RLS).

**Acceptance criteria**

- AC-PROF-1 [BE] Updating own `is_verified` to true has no effect (T01).
- AC-PROF-2 [BE] A signed-out visitor cannot read a `members` profile (T24d) and can read a `public` one.
- AC-PROF-3 [BE] A blocked user cannot read the blocker's profile (T14b).
- AC-PROF-4 [BE] A bio over 500 characters is rejected (check violation); the client prevents it first.

**Edge cases:** viewing a profile of a deleted account (404 → "This account no longer exists"); viewing your own profile while suspended (show status banner); impersonation through similar display names (report reason `impersonation`; verified badge for organizers).

### 6.3 Feed and posts

**User stories**

- US-FEED-1: As a member, I can switch between Following, Local (my city), Discover, a Community feed and a Profile feed.
- US-FEED-2: As a member, I can post text with images and choose who can see it (public, followers, a community).
- US-FEED-3: As a member, I can comment in threads, react with one of six reactions, save and share posts.
- US-FEED-4: As a community moderator, I can pin posts in my community.

**Functional requirements**

- FR-FEED-1 [BE] `get_feed(p_tab, p_before, p_limit, p_city, p_community, p_author)` returns posts newest first (community tab: pinned first), never removed posts, filtered by RLS:
  - `following`: own posts, posts of people I follow, posts in communities where I am an active member.
  - `local`: posts whose city is `p_city` or my profile city, and that are public or in a public community.
  - `discover`: all public posts and posts in public communities.
  - `community`: posts of one community (RLS decides whether I may see them).
  - `profile`: one author's posts; community posts only if I can see that community.
- FR-FEED-2 [BE] Ranking is reverse-chronological only. The client MUST provide a "How your feed works" page (DSA Art. 27 good practice): no personalisation, no use of heritage or community categories.
- FR-FEED-3 [BE] Post visibility: `public` (all signed-in members; **never** signed-out visitors), `followers`, `community` (requires `community_id` and active membership to post). City is set from the community or the author's profile.
- FR-FEED-4 [BE] Author, counters, demo flag and removal fields are set server-side. Edits to the body set `edited_at`; only the author can edit body or visibility.
- FR-FEED-5 [BE] Images: `post-media/<uid>/<uuid>.webp` (10 MB), then a `post_media` row with width, height, `alt_text` (≤ 300) and position. The composer MUST prompt for alt text [CL].
- FR-FEED-6 [BE] Comments are threaded through `parent_id`. Commenting on a community post requires active membership. Reactions: `love`, `fire`, `laugh`, `clap`, `pray`, `wow`; one per user per post (changing type is an update). Saved posts are private.
- FR-FEED-7 [BE] Sharing creates a post with `shared_post_id`; the original remains subject to its own visibility.
- FR-FEED-8 [BE] Deleting: authors, community moderators (community posts) and staff can hard-delete posts; comment deletion is allowed for the comment author, the post author, community moderators and staff. Deleting a comment keeps its replies: their `parent_id` becomes null, so the client MUST render orphaned replies under a "Deleted comment" placeholder.
- FR-FEED-9 [BE] Posts removed by Hodi moderators disappear for everyone except the author and staff. The client MUST show the author a banner "Removed by Hodi moderators" with a link to the statement of reasons and the appeal option.
- FR-FEED-10 [BE] Notifications: `comment` to the post author, `reply` to the parent comment's author (if different), `reaction` to the post author once per reacting user per post.

**Acceptance criteria**

- AC-FEED-1 [BE] An 11th post within 10 minutes returns `RATE_LIMITED` (T15).
- AC-FEED-2 [BE] A non-follower cannot read a followers-only post; after following, they can (T08).
- AC-FEED-3 [BE] A pending member or outsider cannot read posts of a private community (T06, T10); signed-out visitors cannot read any post (T24).
- AC-FEED-4 [BE] A post or new comment containing a link to a blocked domain (e.g. `grabify.link`) returns `BLOCKED_LINK`.
- AC-FEED-5 [BE] Clients cannot change `reaction_count` or `comment_count`; counters update when comments and reactions are added (T25).
- AC-FEED-6 [BE] Commenting on a community post without active membership returns `MEMBERS_ONLY`; commenting on a post by someone who blocked you returns `BLOCKED`.
- AC-FEED-7 [DEFECT F-04] Editing a comment to include a blocked link is currently **accepted**. Requirement: return `BLOCKED_LINK`.

**Edge cases:** shared post whose original was removed or is no longer visible (show "This post is unavailable"); post from a user you later block (disappears on refresh); image upload succeeds but the post insert fails (client deletes the orphaned file or retries); long words and RTL text in bodies (wrap and `dir="auto"`).

### 6.4 Communities

**User stories**

- US-COMM-1: As a member, I can create a community (public, private or hidden) with a category, city, description and rules.
- US-COMM-2: As a member, I can join a public community instantly, request to join a private one, and join a hidden one only with an invite.
- US-COMM-3: As an organizer, I can approve or reject requests, remove or ban members, promote moderators and admins, transfer ownership and create invite links.
- US-COMM-4: As a member of a faith or heritage community, I can hide my membership from member lists.
- US-COMM-5: As a member, I chat with the whole community in the community chat.

**Functional requirements**

- FR-COMM-1 [BE] Creating requires an `active` account (3 per day). The creator becomes `owner`; a community chat is created automatically. Categories: `city`, `country`, `culture`, `university`, `professional`, `creative`, `sports`, `food`, `music`, `newcomers`, `family`, `business`, `language`, `faith`, `other`.
- FR-COMM-2 [BE] Joining (30 per hour): public → `active` (unless `requires_approval` → `pending`); private → `pending` and a `join_request` notification to owner, admins and moderators; hidden → `INVITE_ONLY`. The role is always forced to `member`.
- FR-COMM-3 [BE] `manage_community_member(p_community, p_user, p_action)`:
  - `approve`, `reject`, `remove`, `ban`, `unban`: owner, admin or moderator; moderators cannot act on admins or moderators; admins can act on moderators only; the owner on everyone.
  - `make_member`, `make_moderator`: owner or admin. `make_admin`, `transfer_ownership`: owner only. Staff can do all.
  - The owner cannot be changed by non-staff; nobody can change their own membership this way. Every action writes an audit log entry.
- FR-COMM-4 [BE] Invites: community moderators and above create codes (optional `max_uses`, `expires_at`). `join_community_with_invite(p_code)` makes the user an `active` member (also for private communities), unless banned (`FORBIDDEN`). Note: `docs/tech/api.md` says "admins+"; the RLS policy allows moderators+.
- FR-COMM-5 [BE] Visibility of content: public community content is visible to every signed-in member; private and hidden community content only to active members and staff. Signed-out visitors see public communities only. Hidden communities never appear in search or on the map for non-members.
- FR-COMM-6 [BE] `set_membership_hidden(p_community, true)` hides the membership from member lists for other members. **Owners, admins, moderators of that community and Hodi staff still see it.** The client MUST say so in the toggle copy. (Known leak via helper functions: F-03.)
- FR-COMM-7 [BE] Member count counts `active` members only. Leaving (members can delete their own row unless owner or banned) sets the community chat participant to `left`.
- FR-COMM-8 [BE] Pinned posts: only community moderators and above can pin. Community moderators can hard-delete posts and comments in their community.
- FR-COMM-9 [BE] Owners and admins can edit community details; `is_verified` and removal are staff-only. Owners and Hodi admins can delete a community (cascades posts, events and chat).
- FR-COMM-10 [CL] When joining a community in the `faith`, `country`, `culture` or `language` categories, show a short notice: "Joining may reveal your heritage or faith to other members. You can hide your membership." (`compliance-assessment.md` §3.2 rule 4).
- FR-COMM-11 [BE] + [CL] When an owner deletes their account, `delete_my_account` hands each owned community to the longest-standing active admin, else moderator, else member, and sends them a `community_ownership` notification; a community with no other active member is deleted. The deletion flow MUST still let the owner choose the new owner first (`transfer_ownership`), because the automatic choice may not be the right person.

**Acceptance criteria**

- AC-COMM-1 [BE] Creator is owner and has an active community chat participation (T04).
- AC-COMM-2 [BE] Joining a public community gives `active`; joining a private one gives `member/pending` even if the client sends `owner/active` (T05).
- AC-COMM-3 [BE] A member cannot promote themselves or remove the owner (T07).
- AC-COMM-4 [BE] Approval grants access to private posts and sends `join_approved` (T09).
- AC-COMM-5 [BE] An outsider cannot read a private community's member list (T10b); a moderator can see hidden members (T22).
- AC-COMM-6 [BE] A 4th community within 24 hours returns `RATE_LIMITED`; a restricted account gets `ACCOUNT_RESTRICTED`.
- AC-COMM-7 [DEFECT F-04] A community description or rules text containing a blocked link is currently accepted. Requirement: `BLOCKED_LINK`.

**Edge cases:** owner deletes account without transferring (automatic hand-over per FR-COMM-11; staff can correct it with `manage_community_member(…, 'transfer_ownership')`); banned user tries to rejoin (blocked by the existing banned row); invite used after the member was banned (`FORBIDDEN`); private community with `requires_approval` on (both settings lead to `pending`).

### 6.5 Messaging (including message requests)

**User stories**

- US-MSG-1: As a member, I can "Send a Hodi" (a message request) to someone I don't know, without exchanging phone numbers.
- US-MSG-2: As a recipient, I see requests in a separate Requests tab, can preview them, and can accept ("Karibu"), decline, block or report.
- US-MSG-3: As a member, I control who can message me (`everyone`, `requests` (default), `following_only`).
- US-MSG-4: As a member, I can send images, unsend my messages, mute and leave conversations, and turn off read receipts and typing indicators.
- US-MSG-5: As a member, I can create a group chat with people I know (≤ 100).

**Functional requirements**

- FR-MSG-1 [BE] `start_direct_conversation(p_other)`: errors `INVALID` (yourself), `NOT_FOUND`, `BLOCKED`, `ACCOUNT_RESTRICTED` (suspended/banned). Reuses an existing direct conversation (and re-activates it if I had left).
- FR-MSG-2 [BE] Recipient status by DM policy: `everyone`, or the recipient follows me → `active` (straight to inbox); `requests` → `request`; `following_only` and the recipient does not follow me → `DM_CLOSED`. Creating a request needs an `active` account and counts against 20 cold DMs per day; the recipient gets a `message_request` notification.
- FR-MSG-3 [BE] While the recipient's status is `request`, the requester can send at most **3 messages** (`REQUEST_PENDING` on the 4th). The recipient can read the messages but cannot reply before accepting (`NOT_A_PARTICIPANT`). `respond_message_request(p_conversation, true)` accepts ("Karibu"); `false` declines, after which the requester gets `BLOCKED` when sending.
- FR-MSG-4 [CL] Images inside message requests MUST be blurred until the recipient accepts or taps "Show image" (protection against unsolicited explicit images).
- FR-MSG-5 [BE] Messages ≤ 4,000 chars, 60 per minute, link blocklist on send and edit. Edit sets `edited_at`. Unsend sets the body to null and `deleted_at` (sender only, irreversible).
- FR-MSG-6 [BE] Attachments: upload to `chat-media/<conversation_id>/<uuid>.<ext>` (active participants only, 10 MB, images), insert `message_attachments`, display with signed URLs valid 3,600 s. Participants in `request` status can view attachments.
- FR-MSG-7 [BE] Read receipts are reciprocal: `get_read_receipts` returns others' read times only if both the viewer and the other user have `show_read_receipts` on. Typing indicators: the client MUST check `typing_allowed(user)` before showing or sending typing events (broadcast channel `typing:<conversation_id>`; not server-authorised today, F-11).
- FR-MSG-8 [BE] Mute: update own `muted_until`. Other participants cannot read `last_read_at` or `muted_until` (column privileges, test T27); the client reads its own values from `get_inbox`. `conversation_participants` is not in the Realtime publication: refetch `get_inbox` when a new message arrives. Leave: `leave_conversation` for direct and group chats; community chats can only be left by leaving the community (`INVALID`).
- FR-MSG-9 [BE] Inbox: `get_inbox()` returns conversations where I am `active` or `request`, with `my_status`, unread count (excluding my own, deleted and blocked senders' messages), last message and the other user for direct chats; blocked direct chats are excluded.
- FR-MSG-10 [DEFECT F-01] `create_group_conversation(p_title, p_members)` (title 1–80, ≤ 100 invitees, 10 per day, `active` account) and `add_group_members` **currently fail with a type error whenever another member is added**. Requirement: group creation and adding members work; invitees who don't follow the creator join as `request`.
- FR-MSG-11 [PLANNED, F-02] Group invitations MUST respect the invitee's DM policy (`following_only` → not addable by non-followed users), count against the cold-DM limit, and request-state invitees MUST NOT receive unlimited messages before accepting. `add_group_members` MUST enforce the 100-person cap.
- FR-MSG-12 [BE] Staff cannot read conversations, participants or messages (no RLS path; T13). The UI MUST NOT claim end-to-end encryption; it MAY say "Messages are encrypted in transit and at rest by our hosting provider. They are not end-to-end encrypted."
- FR-MSG-13 [BE] Reporting a message is possible only for participants; the report stores a snapshot of that message's text and the storage paths of its images, and staff can then open those images (storage policy `hodi_chat_media_reported`). Nothing else from the conversation is shared. The report sheet MUST say exactly what is shared ("This message and its images will be sent to Hodi moderators. The rest of the conversation stays private.").

**Acceptance criteria**

- AC-MSG-1 [BE] A cold DM to a user with the default policy lands as a request; the recipient can preview it; replying before accepting fails; after accepting, replying works (T11).
- AC-MSG-2 [BE] A non-participant (including an admin) cannot read or insert messages in a conversation (T12, T13).
- AC-MSG-3 [BE] The 4th message before acceptance returns `REQUEST_PENDING`.
- AC-MSG-4 [BE] DM to a `following_only` user who doesn't follow you returns `DM_CLOSED`.
- AC-MSG-5 [BE] After a block, the blocked user cannot send messages or start a DM (T14, T14c).
- AC-MSG-6 [BE] The 21st cold DM within 24 hours returns `RATE_LIMITED`.
- AC-MSG-7 [BE] A non-participant cannot upload to or read from the conversation's chat-media folder (T26).
- AC-MSG-8 [DEFECT F-01] Creating a group with ≥ 1 member succeeds (fails today).

**Edge cases:** requester blocks recipient after sending (conversation hidden for both); recipient deletes account (messages they sent are erased; conversation shows "Deleted account"); unsend of a reported message (the report snapshot keeps the text); realtime disconnect (refetch on reconnect; dedupe by id); sending while offline (queue with clear "Not sent, tap to retry" state, no silent loss).

### 6.6 Events and calendar

**User stories**

- US-EV-1: As an organizer, I can create in-person, online or hybrid events with category, time, venue, capacity, price info and a ticket link.
- US-EV-2: As a member, I can RSVP "going" or "interested", see the calendar of my city, and export an event to my calendar (`.ics`).
- US-EV-3: As an organizer, I can control who sees the attendee list and cancel an event.
- US-EV-4: As an attendee, I can hide my attendance from others.
- US-EV-5: As a community moderator, I can create community events visible only to members.

**Functional requirements**

- FR-EV-1 [BE] Creating requires an `active` account (10 per day); community events require community moderator or above (`FORBIDDEN`). Link blocklist on the description at creation. Organizer, counters, featured, demo and removal fields are server-set.
- FR-EV-2 [BE] Categories: `meetup`, `party`, `festival`, `food`, `culture`, `professional`, `business`, `sports`, `students`, `language`, `faith`, `family`, `online`, `other`. Modes: `in_person`, `online`, `hybrid`. `online_url` and `ticket_url` must be `https://`. Default timezone `Europe/Berlin`.
- FR-EV-3 [BE] If an in-person or hybrid event has a city but no coordinates, it is placed at the city centroid.
- FR-EV-4 [BE] Event visibility: `public` (all signed-in members; signed-out visitors too), `community` (active members), `private` (invited users, attendees, community moderators). Invites are created by event managers and cannot target blocked users.
- FR-EV-5 [BE] RSVP: `going`, `interested`, `not_going` (60 new RSVPs per hour). Errors: `EVENT_FULL` when `going` and capacity reached; `EVENT_ENDED` after the end (or start + 6 h); `EVENT_UNAVAILABLE` when cancelled or removed. The organizer gets an `rsvp` notification for each new "going". Counters are server-maintained.
- FR-EV-6 [BE] Attendee list visibility (`can_view_attendee`):

  | Viewer | Sees attendee X if… |
  |---|---|
  | X themself | always |
  | Organizer, community moderators (community events), staff | always |
  | Blocked with X | never |
  | Anyone else | X's setting is not `only_me`, **and** event `attendee_visibility` is not `organizer_only`, **and** either (event is `public` and X's setting is `everyone`) or the viewer is themselves "going" |

  Defaults: event `attendee_visibility = attendees`; user `event_attendance_visibility = attendees`. (`compliance-assessment.md` §3.1 recommended organizer-only by default; decision needed.)
- FR-EV-7 [BE] Cancelling: event managers set `status = cancelled`. **Attendees are not notified automatically** today [PLANNED: cancellation notification]. The client MUST prompt the organizer to post an update.
- FR-EV-8 [BE] Event comments: 1–2,000 chars, link blocklist, shared `comment` rate limit; deletable by the author and event managers.
- FR-EV-9 [CL] `.ics` export is generated client-side (UID = event id, `DTSTART`/`DTEND` with `TZID` from `events.timezone`, URL to the event page; no attendee data).
- FR-EV-10 [CL] Calendar view: month and agenda views for the selected city, built from the events query (`starts_at >= now`, ordered, 20 per page).
- FR-EV-11 [CL] The address field is visible to everyone who can see the event. For in-person events the form MUST warn: "Everyone who can see this event can see the address. For private homes, share the exact address with attendees in a message." [PLANNED] attendee-only address field.
- FR-EV-12 [BE] Featured events are set by admins only and MUST be labelled "Sponsored" (DE "Anzeige") if paid. (The code comment says "Promoted"; use one label everywhere.)

**Acceptance criteria**

- AC-EV-1 [BE] With capacity 1 and one "going", a second "going" returns `EVENT_FULL` (T17).
- AC-EV-2 [BE] A non-attendee cannot see the attendee list of an `attendees` event; the organizer can (T17b, T17c); `going_count` is maintained (T17d).
- AC-EV-3 [BE] An 11th event in 24 hours returns `RATE_LIMITED`; a non-moderator creating a community event gets `FORBIDDEN`.
- AC-EV-4 [BE] A `ticket_url` starting with `http://` is rejected.
- AC-EV-5 [DEFECT F-04] Editing the description to add a blocked link, or setting `ticket_url`/`online_url` to a blocked domain, is currently accepted. Requirement: `BLOCKED_LINK`.

**Edge cases:** DST changes between creation and the event (store UTC, display in event timezone); event spanning midnight; RSVP race at the last seat (two "going" can succeed concurrently, F-13); organizer deletes account (`delete_my_account` deletes every event they organised, including community events, without notifying attendees; the deletion flow MUST warn the organiser, and a notification to attendees is [PLANNED]); event moved to another city after RSVPs (show "changed" badge [PLANNED]).

### 6.7 Map

**User stories**

- US-MAP-1: As a visitor or member, I can explore cities, communities, events and businesses on a map.
- US-MAP-2: As a member, I am confident that the map never shows where I or other people live.

**Functional requirements**

- FR-MAP-1 [BE] `get_map_items(p_kinds)` (signed-out and signed-in; `null` means all kinds) returns:
  - communities that are public or private (never hidden), not removed, with a city, placed at the city centroid plus a deterministic offset (about ±0.025° latitude, ±0.04° longitude, i.e. roughly ±2.8 km);
  - scheduled, not-ended events with coordinates (venue pin or city centroid), filtered by event RLS;
  - approved businesses with coordinates (address pin or city centroid).
  Signed-out visitors see only public communities and public events (RLS).
- FR-MAP-2 [BE] The map **never** returns users or user locations. The app requests **no** location permission; the user picks a city.
- FR-MAP-3 [BE] `get_city_activity()` (landing page globe) returns per city: public communities, upcoming public events and members, with member counts below 10 shown as 0 (k-anonymity, k = 10).
- FR-MAP-4 [CL] maplibre-gl with OpenFreeMap tiles; attribution "© OpenStreetMap contributors" and OpenFreeMap visible. Not `tile.openstreetmap.org`.
- FR-MAP-5 [CL] `map_3d` flag: WebGL 3D only on capable devices (`navigator.hardwareConcurrency >= 4`, no reduced motion); otherwise 2D.
- FR-MAP-6 [CL] A list view with the same items and filters MUST be available (the map alone is not accessible).
- FR-MAP-7 [CL] Featured items show the "Sponsored" label on the pin card.

**Acceptance criteria**

- AC-MAP-1 [BE] `get_map_items(null)` returns all kinds (fixed bug, verified 2026-12-11).
- AC-MAP-2 [BE] Hidden communities never appear; private communities appear only for signed-in users.
- AC-MAP-3 [BE] A city with fewer than 10 members shows 0 members in `get_city_activity`.

**Edge cases:** items without a city and without coordinates are not on the map; many pins at one centroid (cluster); tiles unreachable (show list view and a retry).

### 6.8 Business directory

**User stories**

- US-BIZ-1: As a business owner, I can submit my business with category, city, address, website, Instagram, opening hours, logo and cover.
- US-BIZ-2: As a member or visitor, I can browse approved businesses by city and category and see them on the map.
- US-BIZ-3: As staff, I review submissions before they are published.

**Functional requirements**

- FR-BIZ-1 [BE] Submitting needs an `active` account (5 per day). Status is forced to `pending`; submitter becomes owner; verified and featured are forced to false.
- FR-BIZ-2 [BE] Categories: `restaurant`, `grocery`, `hair_beauty`, `barber`, `fashion`, `events`, `photography`, `music`, `professional_services`, `community_org`, `church_faith`, `health`, `other`.
- FR-BIZ-3 [BE] Visibility: approved listings are visible to everyone including signed-out visitors; pending, rejected or suspended listings only to the owner, submitter and staff.
- FR-BIZ-4 [BE] `admin_review_business(p_business, p_status, p_note)` (staff) sets `approved`, `rejected` or `suspended` and notifies the owner (`business_review`).
- FR-BIZ-5 [BE] Verified and featured are admin-only. Featured listings MUST be labelled "Sponsored" / "Anzeige" [CL].
- FR-BIZ-6 [CL] The phone field is for a public business number; the form MUST say "Don't enter a private number." (Users are never asked for phone numbers.)
- FR-BIZ-7 [BE] Material edits by the owner to an approved listing (name, category, description, website, Instagram, address, phone) send it back to `pending`, so it disappears from the directory until staff approve it again. The client MUST warn before saving ("Changes to these fields need a new review"). [DEFECT F-04] Business fields are not checked against the link blocklist; staff must check links during review.

**Acceptance criteria**

- AC-BIZ-1 [BE] A user inserting a business with `status = approved`, `is_verified = true`, `is_featured = true` gets `pending/false/false`; other users cannot see it (T21).
- AC-BIZ-2 [BE] The 6th submission in 24 hours returns `RATE_LIMITED`.
- AC-BIZ-3 [BE] After staff approval the listing appears in search, the directory and the map; the owner receives `business_review`.
- AC-BIZ-4 [BE] When the owner changes the website of an approved listing, its status becomes `pending` (verified locally 2026-12-11).

**Edge cases:** duplicate submissions of the same business by different users (staff merges; slug uniqueness); owner deletes account (`delete_my_account` deletes listings the user owns or submitted); listing for a business that closed (report reason `other` or `scam`).

### 6.9 Notifications

**User stories**

- US-NOTIF-1: As a member, I see in-app notifications in real time and can mark them read or delete them.
- US-NOTIF-2: As an Android user, I receive push notifications for the categories I choose.
- US-NOTIF-3: As a member, I am told about moderation decisions that affect me and the outcome of my reports.

**Functional requirements**

- FR-NOTIF-1 [BE] Types written by the backend: `follow`, `comment`, `reply`, `reaction`, `message_request`, `group_invite`, `join_request`, `join_approved`, `rsvp`, `business_review`, `report_update`, `moderation`, `appeal_decision`, `community_ownership` (community handed to you after the owner deleted their account). No notification is created for yourself or across a block.
- FR-NOTIF-2 [BE] Notifications are owner-only; users can mark read and delete; content fields cannot be altered by clients.
- FR-NOTIF-3 [CL] Notification text is composed client-side from `type` and `data` (localisable). Moderation notifications show action, policy ground, reason, expiry and an "Appeal" button (`data.appealable`).
- FR-NOTIF-4 [BE] New messages in active conversations do not create notification rows; the inbox unread counts (`get_inbox`) and realtime cover them in-app.
- FR-NOTIF-5 [PLANNED, blocked] Push via FCM HTTP v1 from an Edge Function (needs the owner's Firebase project). Tokens are stored in `push_tokens` (`android`/`web`). Push payloads MUST NOT contain message text or other content beyond a generic title ("New message") and an id. Per-category preferences come from `user_settings.notify_push` (defaults: messages, follows, comments, events, communities on; reactions off).
- FR-NOTIF-6 [BE] Withdrawing the `push_notifications` consent deletes all the user's push tokens.
- FR-NOTIF-7 [CL] Android 13+ `POST_NOTIFICATIONS` is requested in context (after the first message request sent, or the first RSVP), never at launch; denial is respected.
- FR-NOTIF-8 [PLANNED] Email notifications for safety-relevant events (moderation decisions, appeal outcomes) according to `notify_email.safety` (default on); product emails off by default and only with consent.
- FR-NOTIF-9 [PLANNED] Event reminder and cancellation notifications.

**Acceptance criteria**

- AC-NOTIF-1 [BE] Approving a join request creates `join_approved` for the member (T09b); resolving a report creates `report_update` for the reporter (T18e).
- AC-NOTIF-2 [BE] A user blocked by the post author does not trigger a `comment` or `reaction` notification (they cannot comment or react at all).
- AC-NOTIF-3 [BE] Reacting twice to the same post (or changing reaction type) produces one `reaction` notification.

### 6.10 Search

**Functional requirements**

- FR-SEARCH-1 [BE] `search_all(p_query)` is for signed-in users only; queries shorter than 2 characters return empty lists; `%` and `_` are escaped.
- FR-SEARCH-2 [BE] Results (max 8 each): profiles matching username or display name that are `discoverable` (or yourself) and not blocked, verified first; communities that are public or private (hidden only if you are a member or pending), by member count; public scheduled events not ended more than 6 hours ago, by start time; approved businesses, verified first.
- FR-SEARCH-3 [CL] Signed-out visitors see a sign-in prompt instead of search. Input is debounced (~300 ms). Recent searches are stored on the device only.
- FR-SEARCH-4 [CL] Copy for `discoverable = false`: "Hide me from people search. Members who have a link to your profile can still see it."

**Acceptance criteria**

- AC-SEARCH-1 [BE] A non-discoverable user does not appear in people search; a blocked user doesn't either.
- AC-SEARCH-2 [BE] A hidden community appears only for its members.

### 6.11 Settings and privacy

**Functional requirements**

| Setting | Values (default) | Where |
|---|---|---|
| Profile visibility | `public`, `members` (**members**) | `profiles.profile_visibility` |
| Who can message me | `everyone`, `requests`, `following_only` (**requests**) | `user_settings.dm_policy` |
| Read receipts | on/off (**on**; reciprocal) | `show_read_receipts` |
| Typing indicators | on/off (**on**) | `show_typing` |
| Appear in people search | on/off (**on**) | `discoverable` |
| Who sees my event attendance | `everyone`, `attendees`, `only_me` (**attendees**) | `event_attendance_visibility` |
| Push categories | messages, follows, comments, reactions, events, communities (reactions **off**, others on) | `notify_push` |
| Email | product (**off**), safety (**on**) | `notify_email` |
| Language | `en` (**en**), `de` | `locale` |
| Theme | `system`, `light`, `dark` (**system**) | `theme` |
| Reduced motion | on/off (**off**; OS setting also respected) | `reduced_motion` |
| Heritage tags | private / members (**private**) + consent | `profile_heritage`, `consent_records` |
| Hidden memberships | per community | `community_members.is_hidden` |

- FR-SET-1 [BE] Settings rows are owner-only (T03).
- FR-SET-2 [BE] **Data export** (`export_my_data`): JSON with profile, settings, heritage, roles, consents, following, followers, blocked, community memberships, posts, comments, reactions, saved posts, messages sent (conversation id, body, time), events organised, RSVPs, businesses, reports filed (type, reason, status, time), moderation decisions about me, appeals, last 500 notifications, push devices (platform, time), post images and sent chat images (as storage paths), event comments, conversations (role, status, last read, muted), community invites created, feedback. [PLANNED] a media ZIP so users get the image files, not only their paths.
- FR-SET-3 [BE] **Account deletion** (`delete_my_account`): irreversible; the client first deletes the user's files in `avatars/<uid>/`, `covers/<uid>/`, `post-media/<uid>/`, then calls the RPC. Result: events the user organised and businesses they own or submitted are deleted; owned communities are handed over (FR-COMM-11); message bodies the user sent are erased (sender set to null) and their attachment rows deleted; rate-limit events are deleted and the user's id is removed from audit logs; then the Auth user and all personal rows are deleted by cascade (profile, settings, heritage, follows, memberships, posts, comments, reactions, RSVPs, notifications, push tokens, consent records). Replies by other people to the user's comments remain. Reports and moderation actions remain with the user reference set to null; the audit entry `account.deleted` stores no identifier. Chat image **files** in storage are not deleted (only their rows) [PLANNED orphan cleanup].
- FR-SET-4 [CL] The deletion flow MUST: explain what is deleted and what is kept (reports, moderation records, other people's copies of shared content), ask for re-authentication, prompt community owners to choose a new owner, warn organisers that their events (including community events) will be deleted, warn business owners that their listings will be deleted, and offer data export first. A web deletion page (`https://[PRODUCTION_DOMAIN]/delete-account`) is required for Google Play [PLANNED].
- FR-SET-5 [CL] Account status page: current `account_restrictions` row (status, until, reason), my moderation decisions (`moderation_actions` where I am the target) with statements of reasons, my appeals and their status, and "My reports".
- FR-SET-6 [CL] Blocked accounts list with unblock.
- FR-SET-7 [CL] Consent history (from `consent_records`) with withdraw buttons for heritage, push and analytics consents.

**Acceptance criteria**

- AC-SET-1 [BE] Export contains at least the user's posts (T23); deletion removes the profile, erases sent message bodies, removes rate-limit rows, hands communities to a remaining member and deletes organised events (T23b–T23f).
- AC-SET-2 [BE] Another user cannot read my settings (T03).

### 6.12 Safety: reporting and blocking

**User stories**

- US-SAFE-1: As a member, I can report any user, post, comment, message, community, event, event comment or business, and optionally mark it as an illegal-content notice.
- US-SAFE-2: As a reporter, I see the status of my reports and am told the outcome.
- US-SAFE-3: As a member, I can block anyone from their profile, a message, a comment or a request.
- US-SAFE-4: As an affected user, I receive a statement of reasons and can appeal.
- US-SAFE-5: As a reporter, I can ask for a second review when I disagree with the decision on my report (DSA Art. 20 complaint).

**Functional requirements**

- FR-SAFE-1 [BE] Report reasons: `harassment`, `hate`, `spam`, `scam`, `impersonation`, `violence`, `sexual_content`, `child_safety`, `self_harm`, `illegal`, `privacy`, `misinformation`, `other`. Details ≤ 2,000 chars. 20 reports per hour.
- FR-SAFE-2 [BE] The backend forces the reporter, status `open`, and stores the target owner and an immutable snapshot (post/comment/event comment/message body, plus image paths for messages; user name, bio and avatar URL; community/event/business name and description). You cannot report your own content (`INVALID`). Message reports are accepted only from participants (`NOT_FOUND` otherwise).
- FR-SAFE-3 [CL] Illegal-content notice (DSA Art. 16): a checkbox "I believe this is illegal" reveals fields for the legal reason (free text in details) and a good-faith statement the user must confirm. The reporter's account identifies the notifier. [PLANNED] separate fields for legal ground and statement confirmation; a **web notice form for people without an account** (release blocker for public launch).
- FR-SAFE-4 [BE] Reporters see their own reports ("My reports") and get `report_update` with outcome `action_taken` or `no_violation_found`. Reporter identity is never shown to the reported user.
- FR-SAFE-5 [CL] Report and block are reachable within two taps from every profile, post, comment, message, request, community, event, event comment and business. After reporting, offer "Block this account" and link to the safety centre.
- FR-SAFE-6 [CL] Safety centre page: Community Guidelines, how reporting works, what moderators can and cannot see (no private messages unless reported), emergency numbers (110 police, 112 emergency), and support contacts `[HELPLINE_LIST_DE]` (to be compiled and verified).
- FR-SAFE-7 [BE] Statements of reasons: every moderation action stores a policy ground and a reason (≥ 5 chars) and notifies the affected user (except `dismiss_report`). Appeals (internal complaints): one per decision per person, 10–3,000 chars, 5 per day; open to the affected user **and** to the reporter whose report led to the decision (including a dismissal); decided by a different moderator unless super admin. Reporters can read the moderation decision on their own report (`moderation_actions` RLS), including its `reason` text, so reasons MUST be written to be safe for the reporter to read (playbook §8).
- FR-SAFE-8 [CL] "My reports" shows each report's status and, once decided, a "Request review" button that files an appeal on the linked decision. (`docs/legal/drafts/content-reporting-policy.md` §9 still marks this route as [CONFIRM]; the backend supports it.)

**Acceptance criteria**

- AC-SAFE-1 [BE] A report stores a snapshot; other users cannot read it; non-staff cannot resolve it (T18, T18b, T18c).
- AC-SAFE-2 [BE] After removal the post disappears for others; the reporter is informed; the author can read the statement of reasons and appeal; the original moderator cannot decide the appeal; a different moderator's reversal restores the post (T18d–T18h).
- AC-SAFE-3 [BE] Blocking prevents messages, profile view, DM start and follow, and a third-party signed-in user cannot probe the block (T14).

### 6.13 Admin Center (`/admin`, "Butterweiche Media Admin Center")

**User stories**

- US-ADM-1: As a moderator, I work a prioritised report queue, see the snapshot and context, and decide with a policy ground and a statement of reasons.
- US-ADM-2: As a moderator, I decide appeals on decisions made by colleagues.
- US-ADM-3: As an admin, I manage roles, verification, business reviews, featured items, feature flags, announcements and the link blocklist, and read the audit log.
- US-ADM-4: As staff, I see aggregate stats.

**Functional requirements**

- FR-ADM-1 [BE] Every admin RPC is `SECURITY DEFINER` and checks the role server-side; hiding the UI is not the protection. Staff = `moderator`, `admin`, `super_admin`.
- FR-ADM-2 [BE] Reports queue: staff read all reports; `mod_set_report_status` (e.g. `in_review`, sets assignee); `mod_resolve_report(p_report, p_action, p_policy, p_reason, p_suspend_days)` applies the action, marks the report `actioned` or `dismissed`, and notifies the reporter.
- FR-ADM-3 [BE] Direct actions without a report: `mod_take_action(p_target_type, p_target_id, …)`. Actions: `warn`, `remove_content`, `restore_content`, `restrict`, `suspend`, `ban`, `lift_restriction`, `dismiss_report` (effects: playbook §7). Staff accounts can only be restricted, suspended or banned by a super admin.
- FR-ADM-4 [BE] Appeals: `mod_resolve_appeal(p_appeal, p_reverse, p_note)`; reversal restores content (`remove_content` → `restore_content`), lifts the restriction (`restrict`/`suspend`/`ban` → `lift_restriction`) or, for a reporter's successful complaint against `dismiss_report`, reopens the report; reversing a `warn` only changes the appeal status. The appellant is notified (`appeal_decision`). Removed message text cannot be restored.
- FR-ADM-5 [BE] Users: `admin_list_users` (search, status, restriction end, roles, last active; up to 200 per page). Roles: admins grant/revoke `moderator`; only super admins grant `admin`/`super_admin`. Verification (`admin_set_verified`: profile, community, business) and featuring (`admin_set_featured`: event, business) are admin-only. Business review is staff.
- FR-ADM-6 [BE] Feature flags, announcements (title ≤ 120, body ≤ 2,000, optional city, start/end), blocked link domains and cities are admin-writable. Feedback is admin-readable with status `new`/`triaged`/`done`. The audit log is admin-readable.
- FR-ADM-7 [BE] `admin_stats()`: total/new/demo users, DAU/WAU/MAU (from `last_active_at`, updated by `touch_last_active` at most every 5 minutes), posts and messages in 7 days (counts only), communities, upcoming events, RSVPs in 7 days, open reports and appeals, pending businesses, sign-ups per day for 30 days.
- FR-ADM-8 [BE] Staff cannot read private messages anywhere in the Admin Center; message content appears only as a report snapshot (text plus the reported message's images) (T13).
- FR-ADM-9 [CL] Queue UI: sort by priority derived from reason (playbook §6), then age; filters by status, reason, target type, city; SLA timer per item; claim/assign; template picker for policy ground and reason; target user's moderation history; blur images and sensitive snapshots by default with "reveal" logged [PLANNED log].
- FR-ADM-10 [CL] The appeal decision button is disabled for the moderator who made the original decision (server returns `FORBIDDEN` anyway).
- FR-ADM-11 [PLANNED, release blocker] Staff accounts require MFA (TOTP) and the server checks the session's assurance level for staff RPCs (security review §7).

**Acceptance criteria**

- AC-ADM-1 [BE] A normal user calling `admin_stats` or `mod_resolve_report` gets `FORBIDDEN`; a signed-out caller gets an error (T19, T24g).
- AC-ADM-2 [BE] A moderator cannot decide an appeal on their own decision unless super admin (T18g).
- AC-ADM-3 [BE] A moderator can suspend a user for 7 days; that user then gets `ACCOUNT_RESTRICTED` when posting (T20).
- AC-ADM-4 [BE] `mod_take_action` without a policy ground or with a reason shorter than 5 characters fails (`INVALID`).

---

## 7. Analytics (privacy-respecting, consent-gated)

**Principles**

1. **Consent first.** Product analytics (events about how individuals use the app) run only after the user grants the `analytics` consent (`consent_records.purpose = 'analytics'`). Default is off; "Reject" is as easy as "Accept"; withdrawal stops collection immediately.
2. **No SDKs, no trackers at launch.** No third-party analytics or advertising SDK in the web app or the Android app (`compliance-assessment.md` §3.1 row 17, §6.1). Analytics, if added, is first-party, EU-hosted and cookieless (server-side event ingestion) [PLANNED; no analytics table exists in the schema today].
3. **No content, no special categories.** Events never include message or post text, search queries, heritage tags, community or event categories `faith`/`country`/`culture`/`language`, community or event names or ids, or any free text.
4. **Operational aggregates** (DAU/WAU/MAU from `last_active_at`, counts in `admin_stats`) come from existing tables and are not individual-level analytics. Their lawful basis (legitimate interest with an LIA) is a legal-review item (L5).
5. **Pseudonymous and short-lived.** A random analytics id (not the user id) rotated at least every 90 days; raw events kept ≤ 13 months, then aggregated [proposal].

**Event taxonomy (proposal)**

| Event | Trigger | Allowed properties | Never include |
|---|---|---|---|
| `signup_completed` | Account created and email confirmed | `method` (email/google), `platform` | email, username |
| `onboarding_completed` | Onboarding finished | `city_is_launch_city` (bool), `steps_skipped` (count) | city id, languages |
| `community_joined` | Join or join request | `visibility` (public/private/hidden), `via_invite` (bool) | community id, name, category |
| `community_created` | New community | `visibility` | name, category |
| `post_created` | Post published | `visibility`, `has_image` (bool), `tab_origin` | body, community |
| `event_viewed` | Event detail opened | `mode`, `is_featured` | event id, title, category |
| `event_rsvp` | RSVP set | `status` (going/interested/not_going) | event id |
| `event_exported_ics` | `.ics` downloaded | — | — |
| `message_request_sent` | "Send a Hodi" | — | recipient |
| `message_request_answered` | Accept/decline | `accepted` (bool) | conversation id |
| `business_viewed` | Business detail | `is_featured` | business id, category |
| `map_opened` | Map screen | `mode` (2d/3d) | viewport, coordinates |
| `search_performed` | Search submitted | `result_counts` (bucketed) | query text |
| `report_submitted` | Report sent | `target_type`, `illegal_notice` (bool) | reason details, target id |
| `block_created` | Block | — | blocked user |
| `notification_permission` | OS prompt answered | `granted` (bool) | token |
| `error_shown` | Mapped error displayed | `code` (prefix only) | message text |

North-star and input metrics (strategy §8) are computed from database aggregates where possible, so they do not depend on analytics consent.

---

## 8. Accessibility requirements (WCAG 2.1 AA)

The target is **WCAG 2.1 Level AA** (also EN 301 549) for web and Android, from day one, even while the BFSG micro-enterprise exemption may apply (`compliance-assessment.md` §6.8).

| # | Requirement | WCAG reference | How we verify |
|---|---|---|---|
| A1 | Text contrast ≥ 4.5:1 (≥ 3:1 for large text and UI components). Primary buttons use Ember-600 `#C2401C` with white text; Ember `#E8552E` only for large or decorative elements. Dark mode uses `#F0643A` with ink text. | 1.4.3, 1.4.11 | `docs/brand/tools/contrast_check.py`; automated audit |
| A2 | All functionality operable by keyboard; visible focus ring; logical focus order; no keyboard traps (dialogs, map, image viewer) | 2.1.1, 2.1.2, 2.4.3, 2.4.7 | Keyboard-only test |
| A3 | Icon buttons have accessible names (`aria-label`); images have alt text (composer prompts for it); decorative patterns are hidden from assistive tech | 1.1.1, 4.1.2 | Screen reader test (TalkBack, NVDA/VoiceOver) |
| A4 | Form fields have labels; errors are described in text, linked to the field and announced (`aria-live`) | 3.3.1, 3.3.2, 4.1.3 | Manual test |
| A5 | No information by colour alone (e.g. reaction state, report status, "Sponsored" label is text) | 1.4.1 | Review |
| A6 | Content reflows at 320 CSS px and text resizes to 200% without loss | 1.4.4, 1.4.10 | Zoom test |
| A7 | Motion: "door opening" reveals, 3D hero and map animation disabled under `prefers-reduced-motion` and the `reduced_motion` setting; nothing flashes more than 3 times per second | 2.3.1, 2.2.2 | Review |
| A8 | Touch targets ≥ 44 × 44 px (brand rule; exceeds 2.1 AA) | 2.5.5 (AAA) | Review |
| A9 | Map has an equivalent list view; pins have text labels | 1.1.1, 1.3.1 | Review |
| A10 | Page language set (`lang="en"`/`"de"`); headings structured; landmarks present | 3.1.1, 1.3.1, 2.4.6 | Automated audit |
| A11 | No time limits on composing; realtime updates do not move focus; new-message announcements are polite | 2.2.1, 4.1.3 | Review |
| A12 | Accessibility statement and feedback route (`feedback.category = 'bug'` or a dedicated contact) | — | Published before public launch |

---

## 9. Performance budgets (targets)

Reference device: a mid-range Android phone (4–8 cores around 2 GHz, 4 GB RAM; roughly Lighthouse "mobile" with 4× CPU slowdown) on a "Slow 4G" profile (about 150 ms RTT, 1.6 Mbps down). Measured at the 75th percentile.

| Metric | Budget |
|---|---|
| Largest Contentful Paint (feed, event page, community page) | **< 2.5 s** |
| Interaction to Next Paint | < 200 ms |
| Cumulative Layout Shift | < 0.1 |
| Android cold start to first content (Capacitor, bundled assets) | < 3 s |
| Initial JavaScript for any core route (app shell + route, gzip) | **≤ 200 KB**; each additional route chunk ≤ 60 KB |
| Excluded from core budgets, lazy-loaded only where used | three.js (landing hero only, SVG fallback), maplibre-gl (map route only) |
| CSS (gzip) | ≤ 50 KB |
| Web fonts | Bricolage Grotesque, Instrument Sans, Instrument Serif: subset WOFF2, ≤ 150 KB total, `font-display: swap` |
| Images | WebP, ≤ 2,048 px uploads; avatars rendered ≤ 256 px; lazy-loaded below the fold; explicit width/height |
| First feed page (RPC + three hydrate queries in parallel) | < 800 ms server round trips on 4G |
| Realtime message delivery (send → other client) | < 1 s p95 |
| Android AAB download size | ≤ 15 MB |

These are targets, not measurements. Lighthouse CI (mobile preset) on core routes is [PLANNED] in the build pipeline.

---

## 10. Internationalisation

- **Languages:** English first (default `locale = 'en'`), German second (`de`). French is the next candidate (strategy §11); community languages (Tigrinya, Somali, Arabic, French) as content tags later. Arabic will need RTL layout.
- **Strings:** all UI strings externalised with ICU plurals and gender-neutral phrasing; no string concatenation. German uses informal "du" consistently with the tagline "Sag Hodi. Finde deine Leute."
- **Server text:** database error messages are English with machine prefixes; the client maps prefixes to localised copy (§5.1). Notifications store `type` + `data`, so the text is rendered client-side in the user's locale.
- **Dates and times:** `Intl.DateTimeFormat`, event timezone from `events.timezone`, 24-hour clock in DE, Monday as first day of week; relative times localised.
- **Reference data:** city names in `cities` are English exonyms ("Cologne", "Munich"); the client MUST display local names in German ("Köln", "München") via a mapping. Category enums are keys, translated in the client.
- **Legal texts:** Terms, Privacy Policy, Impressum, Community Guidelines in DE and EN; which version prevails is a legal decision.
- **Brand words:** "Hodi" and "Karibu" are not translated; a one-line explanation is shown in each language.

---

## 11. Cross-cutting edge cases

| Situation | Expected behaviour |
|---|---|
| Offline or flaky network | Read cached lists; queued sends show "Not sent, tap to retry"; never silently drop |
| Session expired | Refresh token; if it fails, return to sign-in and restore the route afterwards |
| Account suspended mid-session | Next write returns `ACCOUNT_RESTRICTED`; show status banner with statement of reasons and appeal link |
| Content removed while open | Next fetch returns nothing; show "This content is no longer available" |
| User blocked mid-conversation | Next send returns `BLOCKED`; conversation disappears from inbox on refresh |
| Rate limit reached | Show friendly copy; keep the draft |
| Double tap on submit | Disable button while pending; treat `23505` duplicates as success for follow, save, reaction |
| Deleted account in lists | Show "Deleted account" with neutral avatar; no profile link |
| Very long names or text | Truncate with ellipsis in lists; full text on detail with wrapping |
| Demo content present | Always labelled "(demo)" / "Sample:"; purged before real users join |
| Time zones and DST | Store UTC; display in event timezone and the device timezone where relevant |
| Feature flag turned off while in use | Hide entry points on next flag fetch; existing data stays readable where policy allows |

---

## 12. Release plan

| Stage | Who | Entry criteria | What is on | Exit criteria |
|---|---|---|---|---|
| **Alpha (internal)** | Owner and a small number of invited testers (no public sign-up) | Schema applied to the project; all authorization tests in `supabase/test/rls_security_tests.sql` pass (30 on 2026-12-11); core screens built | All MVP features with demo data clearly labelled; push off; `group_chats` on only after F-01 is fixed | All [BE] acceptance criteria in §6 verified on web and Android; F-01 to F-06 fixed or accepted with mitigation; usability round V4 done; performance and accessibility measured against §8–§9 |
| **Closed beta: Berlin + Frankfurt/Rhine-Main** | Invited organizers first, then invite waves of members (organizer pilots, strategy §9 V6) | Demo data purged; Terms, Privacy Policy, Impressum and Community Guidelines published (legal review done for these); DPIA drafted; email confirmation, CAPTCHA, custom SMTP on; staff MFA on; second reviewer available for appeals; Play internal/closed testing track set up (12 testers × 14 days if a personal developer account is used) | MVP features; push only if the Firebase project exists; city picker limited to DE cities | Pilot thresholds met (strategy §9 V6); trust & safety SLAs met for 4 consecutive weeks; no open P0 incident; remaining launch blockers closed |
| **Public launch in Germany** | Open sign-up in DE | All launch blockers in `compliance-assessment.md` §14 and security review §7 closed; DPIA final, DPO appointed; penetration test done and high findings fixed; non-user notice form live; web account-deletion page live; Play production approved | MVP; `uk_availability` off; `stories`, `ticketing`, `ai_triage` off | Post-launch review after 90 days (roadmap) |

---

## 13. Dependencies and open questions

| # | Item | Owner | Status |
|---|---|---|---|
| D1 | Operator legal data (`[OPERATOR_LEGAL_NAME]`, `[OPERATOR_ADDRESS]`, `[REGISTER_COURT_AND_NUMBER]`, `[VAT_ID]`, `[MANAGING_DIRECTOR]`, `[CONTACT_EMAIL]`) | Owner | Open, launch blocker |
| D2 | `[DPO_NAME_AND_CONTACT]`, `[DSA_CONTACT_POINT]`, `[SUPERVISORY_AUTHORITY]` | Owner + counsel | Open, launch blocker |
| D3 | Firebase project and FCM credentials for push | Owner | Open, blocks push |
| D4 | Production domain `[PRODUCTION_DOMAIN]` (naming study proposes hodi.app / sayhodi.com, unverified) | Owner | Open |
| D5 | Butterweiche Media logo file (`/brand/butterweiche-media-logo.svg`) | Owner | Open |
| Q1 | Default attendee visibility: keep `attendees` or switch to `organizer_only` as the compliance assessment recommends? | Product + counsel | Open |
| Q2 | Heritage visibility `public`: remove the option or add signed-out access? | Product + counsel (L1) | Open |
| Q3 | Comments on account deletion: keep hard delete (current) or anonymise as "deleted user" (compliance proposal)? | Product + counsel (L7) | Open |
| Q4 | Consent records on account deletion: keep for proof (life of consent + 3 years, compliance proposal) or delete (current cascade)? | Counsel | Open |
| Q5 | One label for paid placement ("Sponsored" / "Anzeige") on events and businesses | Product | Proposed |

---

## 14. Traceability (backend objects per area)

| Area | Tables | RPCs / triggers |
|---|---|---|
| Auth | `profiles`, `user_settings`, `account_restrictions`, `user_roles`, `consent_records` | `handle_new_user`, `protect_profile`, `force_owner_user_id` |
| Profiles | `profiles`, `profile_heritage`, `follows` | `check_heritage_consent`, `on_consent_record`, `before_follow`, `after_follow` |
| Feed | `posts`, `post_media`, `comments`, `reactions`, `saved_posts` | `get_feed`, `before_post`, `before_comment`, `after_comment`, `before_reaction`, `after_reaction` |
| Communities | `communities`, `community_members`, `community_invites` | `before_community`, `after_community_insert`, `before_member_insert`, `block_member_update`, `after_member_change`, `manage_community_member`, `join_community_with_invite`, `set_membership_hidden` |
| Messaging | `conversations`, `conversation_participants`, `messages`, `message_attachments` | `start_direct_conversation`, `respond_message_request`, `create_group_conversation`, `add_group_members`, `leave_conversation`, `mark_conversation_read`, `get_inbox`, `get_read_receipts`, `typing_allowed`, `before_message`, `after_message`, `protect_participant` |
| Events | `events`, `event_attendees`, `event_invites`, `event_comments` | `before_event`, `before_rsvp`, `after_rsvp`, `before_event_comment`, `can_view_attendee` |
| Map | `cities`, `communities`, `events`, `businesses` | `get_map_items`, `get_city_activity` |
| Businesses | `businesses` | `before_business`, `admin_review_business` |
| Notifications | `notifications`, `push_tokens` | `notify_user`, `protect_notification` |
| Search | — | `search_all` |
| Settings & privacy | `user_settings`, `consent_records`, `blocks` | `export_my_data`, `delete_my_account`, `after_block` |
| Safety | `reports`, `moderation_actions`, `appeals`, `blocked_domains` | `before_report`, `before_appeal`, `contains_blocked_link`, `enforce_rate_limit` |
| Admin | `feature_flags`, `announcements`, `feedback`, `audit_logs` | `admin_*`, `mod_*`, `_apply_moderation`, `bootstrap_super_admin`, `purge_demo_data` |
