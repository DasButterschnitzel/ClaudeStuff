# Hodi — Deployment guide

Status 2026-12-11. This guide separates **what exists and was verified** from **what still needs the owner** (accounts, money, legal sign-off or externally visible actions). Nothing has been published: the web app is not published, no custom domain is connected and nothing is on Google Play.

## 1. Moving parts

| Part | Where it lives | Who changes it |
|---|---|---|
| Web app / PWA (TanStack Start + React 19) | Lovable project "Hodi: Find Your People" (`7678654f-5f6f-4da9-b5b0-c5a23956bb97`), workspace of the owner | Lovable agent via chat (`send_message`) or the Lovable editor |
| Backend (Postgres, Auth, Storage, Realtime) | Lovable Cloud = managed Supabase attached to that project | **This repository** (`supabase/schema/*.sql`), applied with SQL — never through Lovable's agent or its `drizzle/` folder |
| Android app | `app/` in this repository (Capacitor 9.2, `media.butterweiche.hodi`) wrapping the web app's static mobile build | This repository; see `android-build.md` |
| Docs, tests, CI | This repository | — |

URLs that exist today:

- Lovable editor: https://lovable.dev/projects/7678654f-5f6f-4da9-b5b0-c5a23956bb97 (owner login required)
- Preview (not public launch; preview builds can be unavailable or stale): https://id-preview--7678654f-5f6f-4da9-b5b0-c5a23956bb97.lovable.app

## 2. Backend: apply or change the schema

The schema files are idempotent and must be applied in order:

```
supabase/schema/001_core.sql            tables, enums, indexes
supabase/schema/002_helpers.sql         private schema + RLS helpers
supabase/schema/003_triggers.sql        business rules
supabase/schema/004_rls.sql             RLS policies
supabase/schema/005_rpc.sql             client RPCs + least-privilege grants
supabase/schema/006_storage_realtime.sql buckets, storage policies, realtime publication + channel policies
supabase/schema/007_seed_reference.sql  cities, feature flags, blocked domains
supabase/schema/008_demo_seed.sql       DEMO content (is_demo = true) — never in production
```

**Change procedure**

1. Edit the SQL in this repository.
2. Run the suite locally: `PGUSER=postgres supabase/test/run_tests.sh` (fresh database, clean build + re-apply, must end with `TEST RESULT: N passed`). CI runs the same on every push touching `supabase/` (`.github/workflows/hodi-db-security-tests.yml`).
3. Apply the changed files to Lovable Cloud. Options: the SQL editor of Lovable Cloud (Cloud → Database), or the Lovable MCP `query_database` tool. Large files may need to be split at top-level statements; that is how the 2026-12-11 apply was done (comments stripped, ≤ 14 KB per call).
4. Run `supabase/test/rls_security_tests.sql` against Lovable Cloud. It is one `DO` block that always ends with `RAISE EXCEPTION 'TEST RESULT …'`, so all test data is rolled back; a failing check raises `FAIL Txx`.
5. Ask Lovable's agent to regenerate `src/integrations/supabase/types.ts` if tables or RPC signatures changed.

Verified on 2026-12-11: full schema applied to Lovable Cloud (PostgreSQL 17), 36/36 tests passed there. Applied afterwards: the Realtime channel policies (T36), event-cancellation notifications (T37), `get_my_blocked_accounts()` (T38), hidden-membership filtering in community chats and the masked inbox preview for group invitations (T39, T31c2), and on 2026-12-12 the hidden meeting links with `get_event_online_url()` (T40), the search fixes (T41), event-invite notifications (T42) and the chat-image fix F-29 (T43). Full run of the current suite on the cloud on 2026-12-12: **44/44 passed** (`docs/qa/rls-cloud-run.md`).

**Do not** let Lovable's agent create migrations for this project (`drizzle/` is intentionally empty); a migration it generates would not know the external schema. The project knowledge in Lovable states this rule.

## 3. Backend configuration that is NOT code (owner, in Lovable Cloud settings)

| Setting | Required value | Status |
|---|---|---|
| Auth → email confirmation | On | [VERIFY] in Cloud → Users/Auth settings |
| Auth → redirect URLs | Published origin + `/auth/callback`, preview origin + `/auth/callback`, `media.butterweiche.hodi://auth/callback` (exact URLs, no wildcards) | Requested from Lovable in step 2A; [VERIFY] |
| Auth → leaked-password protection | On if available | Requested in step 2A; [VERIFY] |
| Auth → phone sign-in | **Off** (no phone numbers) | Must stay off |
| Auth → Google provider | Optional; needs the owner's Google Cloud OAuth client | **BLOCKED** (owner account) |
| Auth → custom SMTP (sender domain with SPF/DKIM/DMARC) | Needed before launch (default mailer is rate-limited and unbranded) | **BLOCKED** (owner domain + mail provider) |
| Realtime → "Allow public access" | Off, if the setting is exposed (channels then require the `realtime.messages` policies) | [VERIFY] |
| Database → `pg_cron` | Enable, then `select cron.schedule('hodi-retention', '17 3 * * *', 'select public.run_retention()');` | **Not installed** on 2026-12-11; retention periods also await owner/DPO sign-off |
| Staff accounts | First super admin: sign up normally, then run `select public.bootstrap_super_admin('<email>');` in the SQL editor (server-only: no app user can call it; it grants super_admin + admin + moderator and writes an audit entry) | Not done — owner decides who |
| Staff MFA | Require MFA for staff before launch | Open (security review checklist) |
| Hosting region of the database | Must be known for the privacy policy and transfer analysis | **Unknown** → `[HOSTING_REGION_TO_VERIFY]` |

## 4. Before any public launch (data)

1. Remove demo content: `select public.purge_demo_data();` (deletes every `is_demo` row including the 8 `@demo.invalid` auth users). Verify: `select count(*) from public.profiles where is_demo;` → 0.
2. Re-run the test suite on the production database.
3. Confirm `feature_flags` (stories off, ticketing off, ai_triage off, uk_availability off).

## 5. Web app: publish (owner action)

Publishing makes the app publicly reachable and is an **externally visible launch action that needs the owner's explicit approval** — it has not been done.

1. In Lovable: Publish → choose the `*.lovable.app` subdomain, or connect a custom domain (purchase/DNS = owner).
2. Add the published origin to the Auth redirect URLs (§3).
3. Security headers (CSP, HSTS, Referrer-Policy, X-Content-Type-Options, frame-ancestors): [VERIFY] what Lovable hosting allows; if headers cannot be set there, put the site behind a CDN that can.
4. Legal pages (Impressum, privacy policy, terms) must be final and lawyer-reviewed before a public launch in Germany; the drafts in `docs/legal/drafts/` are **not** legal advice.

## 6. Android

See `android-build.md` (debug APK build, release AAB, signing, Play Console). Publishing to Google Play needs the owner's developer account and explicit approval.

## 7. Secrets and keys

- The web bundle contains only the Supabase URL and the **publishable** key (public by design; access is controlled by RLS). Never ship or commit the service-role key.
- `.env` of the Lovable project is not copied into this repository. Android/CI builds take `VITE_SUPABASE_URL` and `VITE_SUPABASE_PUBLISHABLE_KEY` from the build environment.
- Android signing keystores and passwords never go into the repository (see `android-build.md`).
- Firebase (push) credentials, when created by the owner, belong in Lovable Cloud secrets / Edge Function secrets only.

## 8. Rollback

- Schema: the files are additive and idempotent; to roll back a change, revert the SQL in git, re-apply the affected file(s) and re-run the suite. Data-destructive changes need a backup first (Lovable Cloud backups: [VERIFY] plan and retention).
- Web: Lovable keeps a version history; restore a previous version in the editor.
- Android: ship a new versionCode; Play staged rollouts can be halted.
