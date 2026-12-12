# Hodi

**Purpose:** project README for Hodi: what it is, how this repository is organised, how to run the backend tests, how it relates to the Lovable project, and where every document lives.

**Status as of 2026-12-12.** Pre-launch. The backend is built and tested (44/44 authorization tests on the live database); the web app is wired to it in Lovable and passed 12 browser journeys; an Android debug APK is built but not yet run on a device. Nothing is published. Start with the handover: [`docs/ops/handover.md`](docs/ops/handover.md). There are no users, no revenue, no team beyond the owner, no partners and no investors.

---

## Overview

**Hodi** (Swahili: "May I come in?", said at a door; the host answers "Karibu", welcome) is a pan-European, city-first social network for African and African-diaspora communities, open to everyone who wants to connect with them. *"Say Hodi. Find your people."* Built by **Butterweiche Media** (Germany; operator details are placeholders until the owner confirms them).

- **Clients:** responsive web app / PWA built in Lovable (TanStack Start, React 19, TypeScript, Tailwind v4, shadcn/ui, three.js hero) and an Android app (Capacitor 9.2, app id `media.butterweiche.hodi`, minSdk 26, target/compileSdk 37) that ships the web app's static build.
- **Backend:** one shared backend for both clients: **Lovable Cloud** (managed Supabase: Postgres, Auth, Storage, Realtime, Edge Functions). Authorization lives in the database (row-level security on every table), and the schema is owned by **this repository**.
- **Admin:** "Butterweiche Media Admin Center" at `/admin` (reports, appeals, users, communities, events, businesses, announcements, feature flags, feedback, audit log, stats).
- **Privacy stance:** no phone numbers; message requests ("Send a Hodi" → "Karibu"); the map never shows people; heritage tags are optional and consent-gated; messages are TLS-encrypted in transit and encrypted at rest by the provider, **not end-to-end encrypted**.

Start with [`docs/ops/handover.md`](docs/ops/handover.md), then [`docs/executive-summary.md`](docs/executive-summary.md).

## Repository layout

This folder lives inside a larger repository; the CI workflow sits at the repository root.

```
diaspora-network/
├── README.md                  this file
├── app/                       Android app: Capacitor 9.2 shell around the web app's static build
│   ├── android/               native Android project (Gradle; manifest hardening, icons, splash)
│   ├── assets/                icon and splash source images
│   ├── capacitor.config.ts    app id, webDir `dist-mobile`, plugin settings
│   ├── scripts/               build-android.sh (web bundle → Capacitor sync → Gradle)
│   └── package.json           Capacitor dependencies
├── supabase/
│   ├── schema/                001_core.sql … 008_demo_seed.sql (apply in order; idempotent)
│   └── test/                  000_supabase_stub.sql, rls_security_tests.sql (T00–T43), run_tests.sh
└── docs/
    ├── executive-summary.md
    ├── brand/  business/  growth/  launch/  legal/  ops/
    └── product/  qa/  research/  strategy/  tech/  trust-safety/

../.github/workflows/hodi-db-security-tests.yml   CI: schema build + authorization suite
```

The **web app source is not in this repository**: it lives in the Lovable project (see below).

## Backend tests

`supabase/test/rls_security_tests.sql` is an adversarial authorization suite (44 tests, T00–T43, as of 2026-12-12). It impersonates users the way PostgREST does and tries to break the rules: self-verification, reading other people's DMs, seeing private communities, bypassing blocks, reading heritage data without consent, staff browsing messages, and more. It runs as one `DO` block that always ends with `RAISE EXCEPTION 'TEST RESULT: n passed'`, so all test data is rolled back; a failing check raises `FAIL Txx`.

**Run locally** (PostgreSQL 15 or later with `psql`, `createdb`, `dropdb` and the `pg_trgm` extension; developed on PostgreSQL 16):

```bash
cd diaspora-network
PGUSER=postgres supabase/test/run_tests.sh [db]     # default database name: hodi_ci
```

- The script **drops and recreates** the database named `[db]`; use a throwaway name.
- It loads `supabase/test/000_supabase_stub.sql` (stands in for Supabase's `auth`, `storage` and `realtime` internals), applies `supabase/schema/0*.sql`, runs the suite, re-applies every schema file and runs the suite again (idempotency check).
- Expected output: `TEST RESULT: 44 passed`, twice, and no `FAIL` line (verified 2026-12-12).
- With peer authentication on a local socket, run it as the `postgres` OS user (for example `sudo -u postgres` with the script's absolute path), or set `PGHOST=localhost` and a password for a local throwaway server.

**CI:** `.github/workflows/hodi-db-security-tests.yml` runs the same script on a PostgreSQL 16 service container for every push or pull request that touches `diaspora-network/supabase/**` (and on manual dispatch).

**Against the live database:** apply changed schema files to Lovable Cloud and run the suite there as described in [`docs/tech/deployment.md`](docs/tech/deployment.md) §2. Last cloud run: **44/44** on 2026-12-12, the full current suite ([`docs/qa/rls-cloud-run.md`](docs/qa/rls-cloud-run.md)).

## How the Lovable project relates

| | |
|---|---|
| Project | "Hodi: Find Your People", in the owner's Lovable workspace |
| Editor | https://lovable.dev/projects/7678654f-5f6f-4da9-b5b0-c5a23956bb97 (owner login required) |
| Preview | https://id-preview--7678654f-5f6f-4da9-b5b0-c5a23956bb97.lovable.app is the **owner's private preview**, not a public launch; it can be unavailable or stale |
| Published app | **None.** Publishing needs the owner's explicit approval |

- **Frontend** code is written by Lovable's agent from instructions; the standing rules it follows are in [`docs/tech/lovable-project-knowledge.md`](docs/tech/lovable-project-knowledge.md).
- **Backend** schema is **not** managed by Lovable: Lovable's agent never writes DDL or migrations, and the Lovable project's `drizzle/` folder stays empty. Change the SQL here, run the tests, apply it to Lovable Cloud, re-run the tests there, then ask Lovable to regenerate its Supabase types if signatures changed ([`docs/tech/deployment.md`](docs/tech/deployment.md) §2).
- **Secrets:** the web bundle contains only the Supabase URL and the publishable key (access is controlled by RLS). Never commit a service-role key, `.env` files, keystores or `google-services.json`; this repository is **public**.

## Android build

Guide: [`docs/tech/android-build.md`](docs/tech/android-build.md) (prerequisites, build, release signing, Play preparation, verification). Its **build record is to be filled in after the first build**: no Hodi APK has been built yet, because the app needs the finished web bundle from Lovable.

The script `app/scripts/build-android.sh <path-to-web-project> [debug|release|all]` runs `build:mobile` in a checkout of the Lovable project, copies `dist-mobile/` into `app/` (the `webDir` in `app/capacitor.config.ts`), runs `npx cap sync android` and Gradle. The Supabase URL and publishable key come from the build environment, never from the repository. Release builds need the owner's Google Play account and upload key; publishing needs the owner's approval.

## Status

| Component | Status | Evidence |
|---|---|---|
| Backend schema (37 tables, RLS on all, 102 policies, RPCs, triggers, storage and Realtime policies) | Done; applied to Lovable Cloud | `supabase/schema/`, `docs/tech/database-schema.md` |
| Authorization tests | 44/44 locally and on the live Lovable Cloud database (2026-12-12); CI runs on every schema change | `supabase/test/`, `docs/qa/rls-cloud-run.md` |
| CI | Workflow added | `.github/workflows/hodi-db-security-tests.yml` |
| Web app / PWA | Built in Lovable on the shared backend (steps 2A–2C); 12 browser journeys passed against the live backend (2026-12-12); **not published** | `docs/qa/testing-report.md` |
| Android | Debug APK, unsigned release APK and AAB built from the finished web app (2026-12-12; build artefacts, not in git); **not run on a device yet**; nothing on Google Play | `app/`, `docs/tech/android-build.md` §7.2 |
| Push notifications | Blocked: needs the owner's Firebase project | `docs/ops/blocker-register.md` OB-06 |
| Browser and device QA | Browser: done (12 journeys, 47 screenshots, HTTP checks 51/51); device: not started (no device available) | `docs/qa/testing-report.md` |
| Security review | Internal review (findings F-01–F-31) done, fixes applied except the open ones listed there; **no penetration test yet** | `docs/trust-safety/security-review.md` |
| Legal | Compliance assessment and 12 drafts; **not legal advice, not reviewed by a lawyer** | `docs/legal/` |
| Name | "Hodi": preliminary screening only, **not trademark clearance** | `docs/brand/naming-study.md` |
| Launch | Blocked on owner actions (operator data, lawyer, domain, accounts) | `docs/ops/blocker-register.md` |

## Document index

| Area | Document | Contents |
|---|---|---|
| Handover | [`docs/ops/handover.md`](docs/ops/handover.md) | Final handover in the brief's output format, field by field with status |
| Overview | [`docs/executive-summary.md`](docs/executive-summary.md) | What Hodi is, what exists, risks, owner decisions |
| Project management | [`docs/ops/execution-log.md`](docs/ops/execution-log.md) | Phases 1–15 with status and evidence |
| | [`docs/ops/decision-log.md`](docs/ops/decision-log.md) | Decisions D01–D18 |
| | [`docs/ops/blocker-register.md`](docs/ops/blocker-register.md) | Blockers, owner actions, release blockers B1–B21 |
| | [`docs/ops/capability-matrix.md`](docs/ops/capability-matrix.md) | Tools and integrations, what they were used for, limits |
| Launch | [`docs/launch/roadmap.md`](docs/launch/roadmap.md) | Now / Next / Later with phase gates |
| | [`docs/launch/launch-checklist.md`](docs/launch/launch-checklist.md) | Checklist to closed beta, public launch, Play release |
| Research | [`docs/research/market-research.md`](docs/research/market-research.md) | Population data, TAM / SAM / SOM, launch cities, sources |
| | [`docs/research/competitor-analysis.md`](docs/research/competitor-analysis.md) | Competitor landscape |
| Strategy and product | [`docs/strategy/product-strategy.md`](docs/strategy/product-strategy.md) | Problem hypotheses, segments, positioning, validation plan |
| | [`docs/product/prd.md`](docs/product/prd.md) | MVP requirements and acceptance criteria |
| Brand | [`docs/brand/naming-study.md`](docs/brand/naming-study.md) | Why "Hodi"; preliminary screening; risks |
| | [`docs/brand/brand-guidelines.md`](docs/brand/brand-guidelines.md) | "Doorway" identity, colours, type, voice |
| | [`docs/brand/asset-register.md`](docs/brand/asset-register.md), `docs/brand/assets/`, `docs/brand/tools/` | Logo mark, icons, Play feature graphic, render tools |
| | [`docs/brand/design-directions.html`](docs/brand/design-directions.html) | The three design directions (A chosen) |
| Technical | [`docs/tech/architecture.md`](docs/tech/architecture.md) | Components, choices, security model, environments |
| | [`docs/tech/database-schema.md`](docs/tech/database-schema.md) | Tables, policies, functions |
| | [`docs/tech/api.md`](docs/tech/api.md) | RPCs and client contract |
| | [`docs/tech/deployment.md`](docs/tech/deployment.md) | Applying the schema, settings, publishing, secrets, rollback |
| | [`docs/tech/lovable-project-knowledge.md`](docs/tech/lovable-project-knowledge.md) | Standing instructions for Lovable's agent |
| | [`docs/tech/android-build.md`](docs/tech/android-build.md) | Android build, signing, Play preparation; build record after the first build |
| QA | [`docs/qa/rls-cloud-run.md`](docs/qa/rls-cloud-run.md) | Test run on the live Lovable Cloud database |
| Trust and safety | [`docs/trust-safety/security-review.md`](docs/trust-safety/security-review.md) | Findings F-01–F-25, release blockers, checklist |
| | [`docs/trust-safety/trust-safety-playbook.md`](docs/trust-safety/trust-safety-playbook.md) | Moderation operations, appeals, incident runbooks |
| Legal | [`docs/legal/compliance-assessment.md`](docs/legal/compliance-assessment.md) | GDPR, DSA, DDG, TDDDG, NI-ICS, UK OSA, Google Play (not legal advice) |
| | [`docs/legal/drafts/`](docs/legal/drafts/README.md) | 12 policy drafts (DRAFT, not legal advice; lawyer review required) |
| Business | [`docs/business/financial-model.md`](docs/business/financial-model.md), `docs/business/hodi-financial-model.xlsx` | Cost and revenue model, 1k–1M users (model outputs) |
| | [`docs/business/monetization-strategy.md`](docs/business/monetization-strategy.md) | Revenue ideas within privacy rules |
| | [`docs/business/funding-landscape.md`](docs/business/funding-landscape.md) | Grants, programmes, investors (none engaged) |
| | [`docs/business/pitch-deck.md`](docs/business/pitch-deck.md), `docs/business/hodi-pitch-deck.pptx`, `.pdf` | Pitch deck (pre-launch draft): source text, speaker notes, slides |
| Growth | [`docs/growth/growth-strategy.md`](docs/growth/growth-strategy.md), [`docs/growth/eu-expansion.md`](docs/growth/eu-expansion.md) | Cold start, city launches, expansion sequence |

## Ground rules for contributors

- This repository is **public**: no secrets, passwords, private emails or personal data.
- No invented users, numbers, partners, quotes or testimonials in docs, UI or marketing.
- Unknown operator facts stay as `[SQUARE_BRACKET]` placeholders.
- Legal texts are drafts until a lawyer admitted in Germany signs them off.
- Never claim end-to-end encryption, legal compliance or trademark clearance.
- Publishing, domains, store accounts, paid services and outreach need the owner's approval.
