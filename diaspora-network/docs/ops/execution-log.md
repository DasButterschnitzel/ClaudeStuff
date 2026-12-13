# Hodi: Execution log

**Purpose:** a chronological record of what was done for Hodi, phase by phase, with an honest status and the files that prove it.

**Status as of 2026-12-12.** All work in this log happened on 2026-12-11 and 2026-12-12 (entries on the second day are marked "2026-12-12"); times are UTC where they are known. Paths are relative to `diaspora-network/` unless they start with `.github/` (repository root).

> Hodi has **no users, no revenue, no team beyond the owner, no partners and no investors**. Nothing has been published: the web app is not published, no domain is connected and nothing is on Google Play. Open items are tracked in [`blocker-register.md`](blocker-register.md); decisions in [`decision-log.md`](decision-log.md).

## Status legend

| Status | Meaning |
|---|---|
| COMPLETE | The deliverable exists and was checked. Follow-ups are tracked in the blocker register. |
| PARTIAL | Some parts exist; others are in progress or open. |
| BLOCKED | Cannot continue without an external input (owner account, credentials, network access). |
| NOT_STARTED | Not begun. |
| APPROVAL_REQUIRED | Ready or nearly ready, but needs the owner's explicit approval (publishing, payment, accounts, outreach; decision D18). |

---

## 1. Phase overview

| # | Phase | Status | Main evidence |
|---|---|---|---|
| 1 | Tool discovery | COMPLETE | [`capability-matrix.md`](capability-matrix.md) |
| 2 | Research (market, funding) | COMPLETE (verification backlog open) | `docs/research/market-research.md`, `docs/business/funding-landscape.md` |
| 3 | Competitor analysis | COMPLETE (no app-store data) | `docs/research/competitor-analysis.md` |
| 4 | Positioning and strategy | COMPLETE (draft, to be tested) | `docs/strategy/product-strategy.md`, `docs/growth/growth-strategy.md`, `docs/growth/eu-expansion.md`, `docs/business/monetization-strategy.md` |
| 5 | MVP definition | COMPLETE | `docs/product/prd.md`, `docs/strategy/product-strategy.md` §7 |
| 6 | Naming and brand | COMPLETE (preliminary screening only, **not** trademark clearance) | `docs/brand/naming-study.md`, `docs/brand/brand-guidelines.md`, `docs/brand/asset-register.md`, `docs/brand/assets/` |
| 7 | Design directions | COMPLETE | `docs/brand/design-directions.html`, `docs/brand/design-directions.png`, `docs/brand/direction-*.png` |
| 8 | Architecture and database | COMPLETE | `supabase/schema/001_core.sql`–`008_demo_seed.sql`, `docs/tech/architecture.md`, `docs/tech/database-schema.md`, `docs/tech/api.md` |
| 9 | Lovable implementation (web app / PWA) | COMPLETE for the MVP scope (steps 2A–2C wired and browser-tested; QA fix pass for F-30, F-31 and Q1–Q7 done and retested, only Q3 open); **not published** (owner approval) | Lovable project `7678654f-5f6f-4da9-b5b0-c5a23956bb97`, `docs/tech/lovable-project-knowledge.md`, `docs/tech/deployment.md`, `docs/qa/testing-report.md` |
| 10 | Android | PARTIAL (debug APK, unsigned release APK and AAB built from the finished web app; not run on a device; signing and Play need the owner) | `app/`, `docs/tech/android-build.md` §7.2 |
| 11 | Security, privacy and moderation | PARTIAL (review and fixes done; release blockers open) | `docs/trust-safety/security-review.md`, `docs/trust-safety/trust-safety-playbook.md`, `docs/legal/compliance-assessment.md`, `docs/legal/drafts/` |
| 12 | QA | PARTIAL (database 44/44, HTTP checks 51/51 and 12 browser journeys done; device QA, accessibility audit and penetration test not done) | `supabase/test/`, `docs/qa/rls-cloud-run.md`, `docs/qa/testing-report.md`, `.github/workflows/hodi-db-security-tests.yml` |
| 13 | Iteration | PARTIAL (backend and frontend iterated once on review and QA findings; design and performance iteration with real users not started) | `docs/trust-safety/security-review.md` §6, §9 |
| 14 | Documentation | COMPLETE for the current state (test report and Android build record written); owner review pending | `docs/` |
| 15 | Handover | PARTIAL (handover and document set written; owner review and owner decisions pending) | [`handover.md`](handover.md), `README.md`, `docs/executive-summary.md`, `docs/ops/`, `docs/launch/launch-checklist.md` |

---

## 2. Phase details

### Phase 1: Tool discovery: COMPLETE

| Step | Status | Notes and evidence |
|---|---|---|
| Inventory of tools and connectors | COMPLETE | Lovable MCP (owner's workspace; instructions consume the owner's credits), GitHub REST API on this public repository (work branch `claude/sweet-cannon-rzlcaz`, draft PR #6), web search and fetch, Google Drive and Dropbox connectors, local container toolchain. Details: [`capability-matrix.md`](capability-matrix.md). |
| Search for the operator logo and operator documents | COMPLETE (nothing found) | Google Drive and Dropbox searched; no logo or operator documents found. |
| Check of the operator website | BLOCKED | the domain in the brief's earlier spelling (with a final "e"): HTTP 502 / DNS failure from the environment; `butterweich.media`: refused by the network proxy (not allowlisted). Operator facts therefore unverified: `docs/legal/compliance-assessment.md` §1. |

### Phase 2: Research: COMPLETE (verification backlog open)

| Step | Status | Notes and evidence |
|---|---|---|
| Market research incl. TAM / SAM / SOM, launch cities | COMPLETE | `docs/research/market-research.md`. Figures come from search-engine extracts because direct fetching was blocked for many hosts; Reddit was not reachable. Open checks: §10 verification backlog. |
| Funding landscape | COMPLETE | `docs/business/funding-landscape.md` |

### Phase 3: Competitor analysis: COMPLETE

| Step | Status | Notes and evidence |
|---|---|---|
| Landscape and competitor categories | COMPLETE | `docs/research/competitor-analysis.md`. No install counts, ratings or review quotes: Google Play and the App Store could not be fetched, and none were invented. |

### Phase 4: Positioning and strategy: COMPLETE (draft)

| Step | Status | Notes and evidence |
|---|---|---|
| Positioning, segments, principles, validation plan | COMPLETE (draft, to be tested) | `docs/strategy/product-strategy.md` (§4 positioning, §9 validation gates, §11 strategy decisions) |
| Growth, EU expansion, monetisation | COMPLETE (draft) | `docs/growth/growth-strategy.md`, `docs/growth/eu-expansion.md`, `docs/business/monetization-strategy.md` |

### Phase 5: MVP definition: COMPLETE

| Step | Status | Notes and evidence |
|---|---|---|
| PRD with acceptance criteria, non-goals, feature flags | COMPLETE | `docs/product/prd.md`; scope and non-goals also in `docs/strategy/product-strategy.md` §7 |

### Phase 6: Naming and brand: COMPLETE (preliminary)

| Step | Status | Notes and evidence |
|---|---|---|
| Naming study (15+ candidates) → "Hodi" | COMPLETE | `docs/brand/naming-study.md`. **Preliminary screening only, not legal clearance.** |
| Domain (RDAP), social-handle and trademark-database checks | BLOCKED | Hosts not reachable from the session (`naming-study.md` §0). Attorney search needed: blocker register OB-20. |
| Brand guidelines, voice, asset register | COMPLETE | `docs/brand/brand-guidelines.md`, `docs/brand/asset-register.md` |
| Logo mark, app icon, Play feature graphic | COMPLETE | `docs/brand/assets/hodi-mark.svg`, `hodi-mark-mono.svg`, `hodi-mark-foreground.svg`, `icon-*.png`, `play-feature-graphic.png`; render tools in `docs/brand/tools/` |
| Butterweich.Media logo | COMPLETE (in Lovable only) | Not found in Drive or Dropbox. The owner pointed Lovable's agent to the owner's other Lovable project; the SVG was copied unchanged to `public/brand/butterweich-media-logo.svg` in the Hodi Lovable project. **Not committed to this public repository.** The wordmark reads "BUTTERWEICH.MEDIA", the brief says "Butterweich.Media": spelling to be confirmed (OB-02). |
| Community name test (strategy gate V1) | NOT_STARTED | `docs/strategy/product-strategy.md` §9 V1 |

### Phase 7: Design directions: COMPLETE

| Step | Status | Notes and evidence |
|---|---|---|
| Three directions: A "Doorway", B "Night Market", C "Textile Grid" | COMPLETE | `docs/brand/design-directions.html`, `docs/brand/design-directions.png`, `docs/brand/direction-a-doorway.png`, `direction-b-night-market.png`, `direction-c-textile-grid.png` |
| Direction chosen: A "Doorway" | COMPLETE | Decision D02. B rejected as too narrow (party-only), C for stereotype and visual-noise risk. |

### Phase 8: Architecture and database: COMPLETE

| Step | Status | Notes and evidence |
|---|---|---|
| Architecture: one shared backend (Lovable Cloud = managed Supabase) for web and Android | COMPLETE | `docs/tech/architecture.md`; decisions D03–D06 |
| SQL schema 001–008 | COMPLETE | `supabase/schema/`. 37 tables, RLS on all, 102 policies, 11 storage policies, 64 public API functions plus 30 helpers in a non-exposed `private` schema, triggers, rate limits, k-anonymity, retention function, demo seed flagged `is_demo`. Reference: `docs/tech/database-schema.md`, `docs/tech/api.md`. |
| Schema applied to Lovable Cloud (PostgreSQL 17) via SQL | COMPLETE | `docs/qa/rls-cloud-run.md` (catalog check: 37 tables, 0 without RLS, 102 policies, 72 cities, demo data only, 0 real profiles) |

### Phase 9: Lovable implementation: COMPLETE for the MVP scope (not published)

| Step | Status | Notes and evidence |
|---|---|---|
| Project "Hodi: Find Your People" created (TanStack Start, React 19, Tailwind v4, shadcn/ui, three.js) | COMPLETE | Editor (owner login): https://lovable.dev/projects/7678654f-5f6f-4da9-b5b0-c5a23956bb97. Frontend source lives in the Lovable project, not in this repository. |
| Project knowledge (stack, backend contract, product rules, brand) | COMPLETE | Source text: `docs/tech/lovable-project-knowledge.md` |
| Phase 1: all pages and routes as a designed UI shell with a temporary dev toggle, no backend wiring (edit 22:23Z "Added Doorway design system") | COMPLETE | Lovable edit history |
| Owner's logo inserted (`BuiltByButterweich` component, edit 23:28Z) | COMPLETE | Lovable edit history |
| Lovable Cloud enabled; external schema applied (Lovable's agent writes no DDL, `drizzle/` untouched) | COMPLETE | `docs/tech/deployment.md` §2; decision D04 |
| Step 2A sent 23:40Z: auth, guards, onboarding, profiles, settings, legal pages, self-hosted fonts | COMPLETE | Lovable edit `4e1883b` (23:58Z); reviewed; Lovable's unit tests 30/30; used as the source of the Android dry run (`android-build.md` §7.1) |
| Step 2B: feed, communities, events, calendar, map, businesses, search | COMPLETE (not yet browser-tested) | Lovable edit `b495f34`; Lovable reports 45 unit tests passing and a successful `build:mobile`. Its review led to backend fixes F-26–F-28 (`security-review.md` §6), applied to the cloud and tested (T40–T42). Not browser-tested by Lovable: image uploads, business submission, pin, block/report from a post, member admin, event comments, dark map, phone layout. |
| Step 2C: messaging, notifications, Admin Center, native integration, PWA, `/delete-account` page | COMPLETE | Lovable edit `70da29dc` (30.8 credits); reviewed; its report led to F-29 (backend, fixed). Source copied and checked: `tsc` 0 errors, vitest 62/62, ESLint 0 errors, `build:mobile` OK; 12 browser journeys passed (`docs/qa/testing-report.md`). Follow-ups F-30, F-31, Q1–Q7 fixed in the fix pass below. |
| QA fix pass: F-30, F-31, Q1, Q2, Q4–Q7 | COMPLETE | Lovable commit `ed5c51d` (7.1 credits; client only, no database change); diff reviewed; source copied, `bun install --frozen-lockfile`, `tsc` 0 errors, vitest 67/67, ESLint 0 errors, `build:mobile` OK; affected journeys retested in the browser with fresh QA accounts, all passed (`docs/qa/testing-report.md` §4.2). Q3 (React #418 on deep links) remains open. |
| Publish the web app (production URL) | APPROVAL_REQUIRED | Not published. The preview URL is the owner's private preview. `docs/tech/deployment.md` §5 |

### Phase 10: Android: PARTIAL

| Step | Status | Notes and evidence |
|---|---|---|
| Capacitor 9.2 project, app id `media.butterweich.hodi`, minSdk 26, target/compileSdk 37 | COMPLETE | `app/capacitor.config.ts`, `app/android/variables.gradle`, `app/package.json` |
| Icons and splash screens | COMPLETE | `app/assets/`, `app/android/app/src/main/res/` |
| Hardening: no backup, data-extraction rules, no cleartext, narrowed FileProvider, WebView debugging off, no location permission | COMPLETE | `app/android/app/src/main/AndroidManifest.xml`, `res/xml/data_extraction_rules.xml`, `res/xml/file_paths.xml`; `security-review.md` §5.12, F-18, F-19 (device check of F-19 still open) |
| Debug APK of Hodi | COMPLETE (built, **not run on a device**) | 2026-12-12: first build from the step-2C web app (versionCode 2, 0.2.0, §7.2); current build after the QA fix pass (Lovable `ed5c51d`, versionCode 3, 0.3.0, §7.3): debug APK (9.5 MB, debug-signed), unsigned release APK and AAB; manifest, permissions, exported components and bundle checked (`docs/tech/android-build.md`). Not distributed. |
| Build guide and build script | COMPLETE | `docs/tech/android-build.md` (build records §7.1 dry run, §7.2 finished app, §7.3 after the QA fix pass), `app/scripts/build-android.sh` |
| Release signing, AAB, Play Console, closed testing | APPROVAL_REQUIRED | Needs the owner's Google Play developer account and signing key (OB-08). |
| Push notifications (FCM) | BLOCKED | Needs the owner's Firebase project (OB-06). |

### Phase 11: Security, privacy and moderation: PARTIAL

| Step | Status | Notes and evidence |
|---|---|---|
| Security and privacy review of the implemented system (findings F-01–F-25, STRIDE) | COMPLETE | `docs/trust-safety/security-review.md` (design and code review, **not a penetration test**) |
| Fixes: F-01–F-08, F-11 (database part), F-18, F-19, 18+ part of F-10; helpers moved to `private` schema; Realtime typing channels authorised (T36); event-cancellation notifications (T37) | COMPLETE | `security-review.md` §6, §9; tests T30–T37 |
| Third pass (2026-12-12): inbox no longer previews group messages to people only invited (F-22, T31c2); hidden community members not listed in community-chat participants or read receipts (F-23, T39); blocked-accounts list for unblocking (F-25, T38); legal drafts synced with the SQL | COMPLETE | `security-review.md` §6; commit `d7317eb` |
| Open or partly fixed findings: F-09 (consent records, orphan files), F-10 (Terms server-side), F-12, F-13, F-14, F-15 (scheduling), F-17, F-20, F-21, F-23 (sender names of hidden members), F-24 (super-admin self-review of appeals); F-16 accepted | PARTIAL | Blocker register OB-15–OB-17, OB-27 and B1–B21 |
| Trust and safety playbook (taxonomy, queues, enforcement ladder, statements of reasons, appeals, authorities) | COMPLETE (draft) | `docs/trust-safety/trust-safety-playbook.md` |
| Regulatory compliance assessment (GDPR, DSA, DDG, TDDDG, NI-ICS, UK OSA, Play) | COMPLETE (research draft, not legal advice) | `docs/legal/compliance-assessment.md` |
| 12 legal drafts + README | COMPLETE (drafts) | `docs/legal/drafts/`. **Not legal advice; not reviewed by a lawyer.** |
| Lawyer review, DPIA, DPO | APPROVAL_REQUIRED | Owner must commission (OB-12–OB-14) |
| Butterweich.Media Admin Center (`/admin`) | COMPLETE (MVP) | Wired in Lovable step 2C: overview, reports, appeals, users, communities, events, businesses, announcements, feature flags, feedback, audit log. Browser-tested 2026-12-12: report → decision with statement of reasons → appeal; moderators cannot review their own decision (server-enforced); members get a 403 page (`docs/qa/testing-report.md` journeys 5, 7) |

### Phase 12: QA: PARTIAL

| Step | Status | Notes and evidence |
|---|---|---|
| Adversarial authorization suite, local PostgreSQL 16 | COMPLETE | `supabase/test/rls_security_tests.sql`: **38 passed** (T00–T37) at the end of 2026-12-11 on a clean build and again after re-applying all schema files (`supabase/test/run_tests.sh`). After the 2026-12-12 fixes the suite has 44 tests (T00–T43); **44 passed** in both runs (clean build and re-apply). |
| Same suite on Lovable Cloud (PostgreSQL 17) | COMPLETE | **44/44 passed** on 2026-12-12 (run 3, after the F-29 chat-image fix), the full current suite including the Realtime test T36 (`docs/qa/rls-cloud-run.md`); earlier runs 43/43 (2026-12-12) and 36/36 (2026-12-11). |
| CI workflow on schema changes | COMPLETE (added) | `.github/workflows/hodi-db-security-tests.yml` (PostgreSQL 16 service; suite run twice for idempotency) |
| Browser QA of the web app with screenshots | COMPLETE (web) | 2026-12-12: 12 journeys on the step-2C build (Pixel 7 emulation in Chromium) against the live backend with three QA accounts, incl. two-account messaging, report → moderation → appeal, unauthorised access and account deletion; all passed; 47 screenshots in `docs/qa/screenshots/`; HTTP checks 37/37 + 14/14; findings F-30, F-31 and Q1–Q7, fixed and retested the same day (§4.2); QA accounts deleted afterwards (`docs/qa/testing-report.md`). Not covered: a real Android device, Google sign-in, push notifications. |
| Android QA on a device | NOT_STARTED | APK built (§7.3 of `android-build.md`), but no emulator or physical device in the environment (OB-26) |
| Accessibility (WCAG 2.1 AA) and performance budgets | NOT_STARTED | `docs/launch/roadmap.md` §2.1 ("Not measured") |
| Penetration test | NOT_STARTED | Release blocker B11; owner to commission |

### Phase 13: Iteration: PARTIAL

| Step | Status | Notes and evidence |
|---|---|---|
| Backend iteration: review → fixes → new tests → re-apply to the cloud | COMPLETE for this round | `security-review.md` §6, §9; tests T30–T39 |
| Frontend iteration based on QA findings | COMPLETE for this round | Fix pass for F-30, F-31 and Q1–Q7 sent 09:49 UTC, Lovable commit `ed5c51d`; retested 10:05–10:20 UTC, all passed (`docs/qa/testing-report.md` §4.2); Q3 open |

### Phase 14: Documentation: COMPLETE for the current state

| Step | Status | Notes and evidence |
|---|---|---|
| Research, strategy, PRD, brand, technical, legal, trust and safety documents | COMPLETE (drafts where stated) | See the document index in `README.md` |
| Business documents: financial model (Markdown + workbook, 1k–1M users), monetisation, funding, growth, EU expansion, roadmap | COMPLETE (model outputs, not forecasts) | `docs/business/financial-model.md`, `docs/business/hodi-financial-model.xlsx`, `docs/business/monetization-strategy.md`, `docs/growth/`, `docs/launch/roadmap.md` |
| Pitch deck | COMPLETE (pre-launch draft) | `docs/business/pitch-deck.md` (source text and speaker notes); `docs/business/hodi-pitch-deck.pptx` and `.pdf` added 2026-12-12 |
| Deployment guide | COMPLETE | `docs/tech/deployment.md` |
| Android build record, browser test report | COMPLETE | `docs/tech/android-build.md` §7.2–§7.3, `docs/qa/testing-report.md` (2026-12-12) |
| Refresh of older documents that still quote earlier test counts | PARTIAL | Roadmap, security review and product strategy aligned on 2026-12-12 (commit `511fdb8`); remaining stale statements reported to the reviewer with this document set |

### Phase 15: Handover: PARTIAL

| Step | Status | Notes and evidence |
|---|---|---|
| Handover in the brief's output format | COMPLETE (owner review pending) | [`handover.md`](handover.md) |
| README, executive summary, execution log, decision log, blocker register, capability matrix, launch checklist | COMPLETE (first drafts committed on 2026-12-12; revisions under review) | `README.md`, `docs/executive-summary.md`, `docs/ops/*.md`, `docs/launch/launch-checklist.md` |
| Work branch and draft pull request | PARTIAL | Branch `claude/sweet-cannon-rzlcaz`, draft PR #6 (not merged) |
| Owner review and owner decisions | APPROVAL_REQUIRED | Top decisions: `docs/executive-summary.md` §6; all open items: `blocker-register.md` |

---

## 3. Timeline (UTC, 2026-12-11 and the first minutes of 2026-12-12)

Earlier steps of the day (tool discovery, research, competitor analysis, naming, design directions, strategy, PRD) have no recorded times.

| Time | Event | Evidence |
|---|---|---|
| 22:22 | Commit `04ebd3f`: shared Supabase schema, RLS tests, Android shell, research and technical docs | git history of the work branch |
| 22:23 | Lovable edit "Added Doorway design system": phase 1 UI shell | Lovable edit history |
| 23:24 | Commit `2064440`: security fixes from the review, `private` helper schema, business, legal and brand docs | git history |
| 23:28 | Lovable edit: owner's logo inserted (`BuiltByButterweich`) | Lovable edit history |
| 23:40 | Lovable step 2A sent | Lovable message history |
| 23:43 | Commit `a8364df`: backend verified on Lovable Cloud (36/36), Realtime typing channels authorised (T36), technical docs refreshed | git history, `docs/qa/rls-cloud-run.md` |
| 23:49 | Commit `34f32ed`: Android FileProvider and data-extraction hardening, test runner and CI workflow, deployment guide | git history, `supabase/test/run_tests.sh`, `.github/workflows/hodi-db-security-tests.yml` |
| 23:55 | Commit `0bc9ac1`: attendees notified when an organiser cancels or deletes an event (T37); suite at 38 tests | git history |
| 00:05 (2026-12-12) | Commit `d7317eb`: inbox and hidden-membership leaks closed (F-22, F-23), blocked-accounts list (F-25), legal drafts synced with the SQL, pitch deck `.pptx` / `.pdf`, first version of the `docs/ops/` documents; suite at 40 tests, fixes applied on Lovable Cloud | git history |
| 00:08 (2026-12-12) | Commit `511fdb8`: test counts and group-chat status aligned across security review, roadmap and strategy | git history |
| 00:11 (2026-12-12) | Commit `252441b`: Android build script and guide; first drafts of README, executive summary and launch checklist | git history |
| 00:15 (2026-12-12) | Commit `316c47d`: cross-document inconsistencies resolved | git history |
| 00:27 (2026-12-12) | Commit `b3c49aa`: Android pipeline dry run on the step-2A web app recorded (`android-build.md` §7.1) | git history |
| 2026-12-12 | Lovable step 2B finished (edit `b495f34`); review found F-26–F-28; fixes applied to Lovable Cloud (user-approved queries) | Lovable edit history, `security-review.md` §6 |
| 07:53 (2026-12-12) | Lovable step 2C sent | Lovable message history |
| 07:57 (2026-12-12) | Commit `f2bc8ed`: hidden meeting links, search fixes, event-invite notifications (T40–T42); `@capacitor/filesystem` added to the Android project | git history |
| 2026-12-12 | Full authorization suite on Lovable Cloud: **43/43 passed** | `docs/qa/rls-cloud-run.md` |
| 2026-12-12 | F-29 (chat images after unsend/removal) fixed in the schema, applied to the cloud; suite there **44/44 passed** | `docs/trust-safety/security-review.md`, `docs/qa/rls-cloud-run.md` |
| 08:47–09:10 (2026-12-12) | Browser QA of the step-2C build: 12 journeys passed with three QA accounts; HTTP checks on the live conversation 14/14; QA accounts deleted through the app, leftovers removed (user-approved query) | `docs/qa/testing-report.md` |
| 09:25 (2026-12-12) | First Android build of the finished app: debug APK, unsigned release APK and AAB (versionCode 2, 0.2.0) | `docs/tech/android-build.md` §7.2 |
| 09:49 (2026-12-12) | QA fix pass sent to Lovable (F-30, F-31, Q1–Q7); Lovable's own browser check used a temporary test user (owner-approved) | Lovable message history |
| 10:05–10:20 (2026-12-12) | Fix pass (commit `ed5c51d`) retested in the browser with fresh QA accounts: all affected journeys passed; accounts deleted, leftovers removed (owner-approved queries) | `docs/qa/testing-report.md` §4.2 |
| 10:25 (2026-12-12) | Android rebuilt from the fixed web app: debug APK, unsigned release APK and AAB (versionCode 3, 0.3.0) | `docs/tech/android-build.md` §7.3 |
