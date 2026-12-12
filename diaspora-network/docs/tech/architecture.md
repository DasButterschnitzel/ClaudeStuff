# Hodi — Technical architecture

Status: 2026-12-11 · MVP architecture · owner: Butterweiche Media

## 1. Overview

```mermaid
flowchart LR
  subgraph Clients
    A[Android app<br/>Capacitor 9 WebView<br/>media.butterweiche.hodi]
    W[Web app / PWA<br/>Lovable · TanStack Start · React · TS]
  end
  subgraph Backend["Shared backend — Lovable Cloud (managed Supabase)"]
    AU[Auth<br/>email+password, Google]
    DB[(Postgres<br/>37 tables · RLS on all<br/>triggers · RPCs)]
    RT[Realtime<br/>postgres_changes + broadcast]
    ST[Storage<br/>avatars · covers · post-media · chat-media]
    EF[Edge Functions<br/>push fan-out, cleanup jobs — planned]
  end
  ADM[Butterweiche Media Admin Center<br/>/admin in the same web app<br/>moderation · analytics · ads · management]
  FCM[Firebase Cloud Messaging<br/>owner project required]
  MAP[OpenFreeMap vector tiles<br/>© OpenStreetMap contributors]

  A -- supabase-js over HTTPS/WSS --> AU & DB & RT & ST
  W -- supabase-js over HTTPS/WSS --> AU & DB & RT & ST
  ADM -- staff RPCs, RLS-checked --> DB
  EF -. service role .-> DB
  EF -. HTTP v1 API .-> FCM -. push .-> A
  A & W -- tiles --> MAP
```

This mirrors the target picture: Android app + Lovable web app → one shared backend (authentication, realtime chat, file storage, database, events & maps, API & security) ↔ Butterweiche Media Admin Center.

## 2. Components and choices

| Layer | Choice | Why | Alternatives considered |
|---|---|---|---|
| Web app | **Lovable** project (TanStack Start, React, TypeScript, Tailwind, shadcn/ui, TanStack Query, framer-motion) | Required by the brief; fastest iteration; Lovable's current default stack for new projects | Plain Vite SPA (not offered by the Lovable scaffold today) |
| 3D | three.js via @react-three/fiber, landing hero only, lazy-loaded, SVG fallback | Signature visual without taxing the app shell; respects reduced motion / weak devices | Pre-rendered video (heavier, not interactive) |
| Android | **Capacitor 9.2** wrapping a client-only SPA build (`build:mobile` → `dist-mobile/`) | One codebase, native plugins (push, status bar, splash, share, haptics, back button), Play-compliant AAB | React Native/Expo (second codebase), TWA (no native push/plugins without extra work) |
| Backend | **Lovable Cloud = managed Supabase** (Postgres 15+, GoTrue auth, Storage, Realtime) | Required shared backend; RLS gives server-side authorization for both clients | Firebase (weaker relational modelling, no SQL RLS) |
| Authorization | Postgres **RLS + SECURITY DEFINER predicates + triggers + RPCs** | Works identically for web, Android and admin; frontend is never trusted | API gateway layer (more infra, more cost) |
| Maps | **maplibre-gl** + **OpenFreeMap** tiles | No API key, no per-load fees, ODbL-compliant attribution; public OSM tile servers forbid app usage | Mapbox / MapTiler (paid, keys) |
| Push | Capacitor Push Notifications + FCM HTTP v1 via Edge Function | Standard on Android | OneSignal (extra processor) |
| Email | Supabase Auth emails (default sender) → custom SMTP before launch | Deliverability + own domain | Resend/Postmark (needs owner account) |

## 3. Data flow examples

**Sending a first message to a stranger ("Send a Hodi")**
1. Client calls `rpc('start_direct_conversation', { p_other })`.
2. Function checks auth, blocks, recipient `dm_policy`, rate limit (20 cold DMs/day), creates the conversation; recipient participant gets `status = 'request'`; notification `message_request`.
3. Client inserts up to 3 messages; trigger `before_message` enforces the cap until the recipient accepts.
4. Recipient sees it in the Requests tab (`get_inbox()` → `my_status = 'request'`), previews it, and calls `respond_message_request(p_accept => true)` ("Karibu") or declines/blocks/reports.
5. Realtime pushes new rows to both clients; RLS guarantees no third party (including staff) can subscribe to them.

**Reporting content (DSA notice & action)**
1. Any user inserts into `reports` (target type + id, reason, optional illegal-content notice). Trigger stores a snapshot and the target's owner; message reports are only accepted from participants.
2. Moderators work the queue in `/admin` → `mod_resolve_report()` writes `moderation_actions` with policy ground + statement of reasons, applies it (remove/restrict/suspend/ban), notifies the affected user and the reporter.
3. Affected user can appeal → `appeals`; a different moderator decides via `mod_resolve_appeal()`; reversal restores content/lifts restriction.

## 4. Security model (summary)

- Clients hold only the publishable key; every request runs as `anon` or `authenticated` with the user's JWT.
- The database schema is maintained in this repository (`supabase/schema/*.sql`), not by Lovable's agent or its drizzle migrations (the Lovable repo's `drizzle/` is empty). Schema changes = edit the SQL, run the local test suite, apply to Lovable Cloud, rerun the suite there.
- RLS on all 37 tables; least-privilege `EXECUTE` grants on functions. RLS helper predicates and internal writers (`is_staff`, `is_blocked_between`, `notify_user`, `write_audit`, `enforce_rate_limit`, `_apply_moderation`, …) live in a `private` schema that the Data API does not expose; server-only RPCs (`bootstrap_super_admin`, `purge_demo_data`, `run_retention`) are not executable by any client role. `anon` can execute exactly two RPCs: `get_city_activity` and `get_map_items`.
- Protected columns and counters are enforced by triggers; trusted writes use a transaction-local `app.internal` flag that only server code can set; anonymous callers are never treated as trusted.
- Blocking, rate limits, link blocklist, account restrictions and consent checks are enforced in the database.
- Private buckets use signed URLs; chat media is readable only by conversation participants.
- Android: HTTPS only (`androidScheme: https`, cleartext disabled, mixed content off), WebView debugging off in release, no location permission, minimal permissions (INTERNET and POST_NOTIFICATIONS, plus VIBRATE, ACCESS_NETWORK_STATE, WAKE_LOCK and the FCM receive permission added by the Capacitor plugins; no location, contacts, camera or storage).
- 40 automated adversarial authorization tests, T00–T39 (`supabase/test/rls_security_tests.sql`). All 40 pass on a local PostgreSQL and in CI (GitHub Actions). The last full run on the live Lovable Cloud database passed 36/36 on the earlier suite (`docs/qa/rls-cloud-run.md`); objects added since were applied there and checked one by one, and a full 40-test cloud run is pending.
- Suspension/ban revokes the user's sessions (refresh tokens); the 18+ self-declaration is required server-side before any participation.

Details: `docs/trust-safety/security-review.md`, `docs/tech/database-schema.md`.

## 5. Environments

| Env | Web | Backend | Android |
|---|---|---|---|
| Local | `npm run dev` | Lovable Cloud dev DB (shared) | debug APK pointing at the same backend |
| Preview | `https://id-preview--<project>.lovable.app` | Lovable Cloud | debug APK |
| Production | custom domain (owner decision; not purchased) | Lovable Cloud (production plan, EU region to confirm) | release AAB signed with owner's upload key |

Demo content (`is_demo`) is allowed only before launch and is removed with `purge_demo_data()`.

## 6. Scalability notes

- Feed is keyset-paginated, indexed by `(created_at)`, `(author_id, created_at)`, `(community_id, created_at)`, `(city_id, created_at)`. At > ~1M posts move "following" to fan-out-on-write tables or materialised timelines.
- Counters are maintained incrementally by triggers (O(1) per write) except RSVP counts (recount per event, bounded by capacity).
- Trigram indexes power search; move to a dedicated search service (Typesense/Meilisearch, EU-hosted) beyond ~100k users.
- Realtime: one channel per open conversation + one for notifications per client.
- Images: client-side resize/WebP before upload; Supabase image transformations or a CDN later.

## 7. Known gaps (tracked in the blocker register)

- Push fan-out Edge Function and FCM credentials (owner Firebase project) — not implemented/blocked.
- Custom SMTP sender domain — needs owner domain.
- Orphaned storage cleanup job after account deletion — planned Edge Function.
- iOS app — out of MVP scope.
- Hosting region confirmation / DPA with Lovable & Supabase — owner action.
