# Hodi: Project handover

**Date:** 2026-12-12 · **Prepared for:** the owner, Butterweiche Media · **Format:** the final output contract of the build brief (§22), one field per section, each with an explicit status.

> **Ground truth.** Hodi has **no users, no revenue, no team beyond the owner, no partners and no investors**. Nothing has been published: the web app is not published, no domain is connected, nothing is on Google Play. Market and financial figures are estimates or model outputs, not forecasts. Legal texts are drafts, not legal advice, and no lawyer has reviewed them. The brand name had a preliminary screening only, **not trademark clearance**.

Status values: **COMPLETE**, **PARTIAL**, **BLOCKED**, **NOT_STARTED**, **APPROVAL_REQUIRED** (see [`execution-log.md`](execution-log.md)).

---

## PROJECT_NAME: COMPLETE (name not cleared)

**Hodi**: "Say Hodi. Find your people." In Swahili, "Hodi" means "May I come in?", said at a door; the host answers "Karibu" (welcome). Built by Butterweiche Media.
Trademark, domain and handle checks could not be run from the build environment, so the name is screened only, not cleared (OB-20, [`../brand/naming-study.md`](../brand/naming-study.md)).

## PRODUCT_DESCRIPTION: COMPLETE

Hodi is a city-first social network for African and African-diaspora communities across Europe, open to everyone. It runs as a web app / PWA and an Android app on **one shared backend**.

- **Features:** communities, a local feed, events with RSVP and a calendar, a staff-reviewed business directory and a map of communities, events and businesses at city level that **never shows people**.
- **Messaging without phone numbers:** a stranger "sends a Hodi" and the recipient answers "Karibu" or declines.
- **Free safety tools:** block, report, appeals to a different moderator, data export and account deletion are never paywalled.

English first, Germany first. Details: [`../product/prd.md`](../product/prd.md), [`../executive-summary.md`](../executive-summary.md).

## SELECTED_BRAND_DIRECTION: COMPLETE

**Direction A "Doorway"** (decision D02):

- **Colours:** warm Paper and Ink, an Indigo brand colour, an Ember primary, and Saffron and Palm accents.
- **Type:** Bricolage Grotesque, Instrument Sans and Instrument Serif, all self-hosted.
- **Shapes and patterns:** an arch motif, and abstract dot-and-line patterns that are inspired by adire but don't reproduce any textile.

The "Built by Butterweiche Media" attribution uses the owner-supplied logo unchanged.

Open question for the owner: the logo reads "BUTTERWEICH.MEDIA" while the brief says "Butterweiche Media" (OB-02).

Evidence: [`../brand/brand-guidelines.md`](../brand/brand-guidelines.md), [`../brand/design-directions.html`](../brand/design-directions.html), [`../brand/asset-register.md`](../brand/asset-register.md).

## MARKET_OPPORTUNITY: COMPLETE (desk research; verification backlog open)

- **Germany:** about 1.14 million people with an African immigration history (BAMF 2024). African nationals rose from 570,115 (2018) to 822,085 (end of 2025), up 44% (Destatis).
- **Market size (ESTIMATES):**
  - TAM: about 6.0 million adults in the 14 countries covered.
  - SAM (DE, NL, BE, FR): about 1.78 million smartphone users aged 18–45.
  - Realistic 5-year SOM: about 80–102k registered users (30–45k MAU).
- **Revenue pool at that scale:** about €0.4–1.0 million a year (ESTIMATE).
- **No primary research:** no interviews or surveys were run.

Source: [`../research/market-research.md`](../research/market-research.md).

## COMPETITIVE_ADVANTAGE: PARTIAL (hypothesis, not yet tested with users)

The real competitor is "WhatsApp + Facebook groups + Instagram + word of mouth". Hodi's planned edge:

- **Trusted local discovery:** one place for communities, events and businesses in a city.
- **Messaging without phone numbers,** using message requests.
- **Privacy by design:** heritage is optional and private, and the map never shows people.
- **Accountable moderation:** statements of reasons and appeals.
- **Organisers first:** the launch is led by organisers and works alongside WhatsApp instead of trying to replace it.

Untested until the Berlin pilot and the validation gates run: [`../research/competitor-analysis.md`](../research/competitor-analysis.md), [`../strategy/product-strategy.md`](../strategy/product-strategy.md) §9.

## IMPLEMENTED_FEATURES: COMPLETE for the MVP scope

All of the following are wired to the live backend and were exercised in the 2026-12-12 browser QA ([`../qa/testing-report.md`](../qa/testing-report.md)):

- **Accounts and settings:** email/password sign-up with an 18+ declaration and consent screen, and 6-step onboarding (city, languages, interests, photo/bio, who can message, optional heritage with explicit consent, communities). No phone number is ever asked for. Privacy settings, notification settings and a blocked-accounts list.
- **Social:**
  - **Feed:** Following / Local / Discover tabs, posts with images and an alt-text nudge, reactions and comments.
  - **Communities:** public, private or hidden, with roles, invite links and join requests.
- **Events:** RSVP and a calendar; online meeting links are revealed only after an RSVP.
- **Discovery:**
  - **Map:** communities, events and businesses at city level only, using OpenFreeMap tiles.
  - **Search** and **Discover**.
  - **Business directory:** listings are reviewed by staff.
- **Messaging:**
  - Message requests ("Hodi" / "Karibu"), direct and group conversations, image attachments, typing indicator, read receipts and unsend.
  - **Not end-to-end encrypted:** messages are protected by TLS in transit and by the provider's encryption at rest.
  - Live notifications.
- **Safety and trust:**
  - Users: block, report (13 reasons), appeals and decision notices with statements of reasons.
  - Data rights: data export (JSON) and account deletion (in the app and on the public `/delete-account` page).
  - **Butterweiche Media Admin Center** (`/admin`): overview, reports, appeals, users, communities, events, businesses, announcements, feature flags, feedback and audit log. A moderator cannot review an appeal against their own decision; this is enforced on the server.
- **Platform:** PWA manifest, self-hosted fonts and a Capacitor Android shell with deep links.

## PARTIALLY_IMPLEMENTED_FEATURES: PARTIAL

- **QA follow-ups:** F-30, F-31, Q1, Q2 and Q4–Q7 were fixed in one Lovable fix pass (commit `ed5c51d`) and retested in the browser ([`../qa/testing-report.md`](../qa/testing-report.md) §4.2). Q3 (a harmless React warning when the app starts on a deep link) is open.
- **Terms acceptance:** enforced in the client only. The 18+ declaration is enforced by the database; server-side terms acceptance is still open (F-10, OB-15).
- **EXIF/GPS stripping:** done on the client only; server-side stripping is open (F-14, OB-16).
- **File clean-up:**
  - Orphaned storage files after deleting a post, message or account still need a server job (OB-17).
  - Unsend now hides chat images from everyone except the uploader (F-29, fixed).
- **Retention:** `run_retention()` exists but is not scheduled, because `pg_cron` is not installed (OB-07).
- **Staff MFA (`aal2`):** not implemented (OB-18).
- **Android:** builds are made, but not run on a device. Release signing and Google Play wait for the owner (OB-08, OB-26).

## DEFERRED_FEATURES: NOT_STARTED (by decision)

- **Push notifications:** need the owner's Firebase project (OB-06). In-app and realtime notifications work.
- **Google sign-in:** needs the owner's OAuth client (OB-04).
- **iOS app.**
- **Ticketing and payments.**
- **Paid tiers:** organiser subscriptions, supporter membership and featured listings. All are designed, none are built.
- **Contextual ads:** designed, not built, and never targeted by ethnicity or other special-category data.
- **German UI:** English only for now.
- **Verified App Links:** need the production domain (OB-03).

See [`../launch/roadmap.md`](../launch/roadmap.md).

## LOVABLE_PROJECT_URL: COMPLETE

https://lovable.dev/projects/7678654f-5f6f-4da9-b5b0-c5a23956bb97 ("Hodi: Find Your People"; the owner's login is required.)

## WEB_PREVIEW_URL: APPROVAL_REQUIRED

- **Preview:** https://id-preview--7678654f-5f6f-4da9-b5b0-c5a23956bb97.lovable.app. This is Lovable's private preview: only the owner can open it, and it could not be reached from the build environment.
- **No public URL:** publishing needs the owner's approval (OB-22).

## GITHUB_REPOSITORY_URL: COMPLETE (repository is public; making it private is recommended)

- **Repository:** https://github.com/DasButterschnitzel/ClaudeStuff, folder `diaspora-network/`.
- **Work branch:** `claude/sweet-cannon-rzlcaz`, draft pull request https://github.com/DasButterschnitzel/ClaudeStuff/pull/6 (not merged).
- **Not in this repository:** the web app source lives in the Lovable project, which is not yet connected to GitHub (OB-29).

## ANDROID_APK_DOWNLOAD: NOT_STARTED (no download link)

No download link exists, and none is given here. The debug APK was built in the build environment at `app/android/app/build/outputs/apk/debug/app-debug.apk`. Build outputs are git-ignored and not distributed.

Rebuild with `app/scripts/build-android.sh` ([`../tech/android-build.md`](../tech/android-build.md)).

## ANDROID_BUILD_STATUS: PARTIAL

The current build (2026-12-12, 10:25 UTC) uses the web app after the QA fix pass (Lovable commit `ed5c51d`), versionCode 3, version 0.3.0. Gradle reported BUILD SUCCESSFUL.

| Output | Size | Signing |
|---|---|---|
| Debug APK (`media.butterweiche.hodi.debug`) | 9.5 MB | Debug key |
| Release APK | 3.9 MB | Unsigned |
| AAB | 4.8 MB | Unsigned |

- **Static checks done:** manifest, permissions (no location), exported components, bundle contents (the fixed web app) and no service keys.
- **Not run on an emulator or device** (OB-26).
- **Release signing and Play Console:** APPROVAL_REQUIRED (OB-08).

Record: [`../tech/android-build.md`](../tech/android-build.md) §7.3 (earlier builds: §7.1, §7.2).

## DATABASE_ARCHITECTURE: COMPLETE

One PostgreSQL database (Lovable Cloud = managed Supabase, PostgreSQL 17), shared by the web and Android apps.

- **Tables and policies:** 37 tables, row-level security on every table, 102 table policies plus storage policies.
- **Functions:** 64 public API functions, and helper predicates in a non-exposed `private` schema.
- **Protections:** server-side rate limits and consent checks; k-anonymity for city statistics.
- **Data lifecycle:** a demo seed flagged `is_demo` with a one-call purge, and a retention function.
- **Storage:** four buckets (avatars and covers public; post and chat media private, served by signed URLs).
- **Realtime:** private, policy-checked channels.
- **Location of the source:** the SQL is kept in this repository and applied from outside Lovable. Lovable's agent writes no DDL.

References: [`../tech/architecture.md`](../tech/architecture.md), [`../tech/database-schema.md`](../tech/database-schema.md), [`../tech/api.md`](../tech/api.md), `../../supabase/schema/`.

## BACKEND_CONFIGURATION: PARTIAL

- **Done:**
  - Schema 001–008 applied to Lovable Cloud.
  - Live checks: 37 tables, none without RLS, demo data only.
  - The project knowledge in Lovable describes the backend contract ([`../tech/lovable-project-knowledge.md`](../tech/lovable-project-knowledge.md)).
- **Owner settings still open in Lovable Cloud** ([`../tech/deployment.md`](../tech/deployment.md) §3):
  - Hosting: EU region and DPA (OB-09).
  - Auth settings (OB-10): email confirmation, leaked-password protection, CAPTCHA, redirect allow-list.
  - Turn public Realtime access off (OB-11).
  - Install `pg_cron` for retention (OB-07).
  - Custom SMTP, which needs a domain (OB-05).

## ADMIN_ACCESS_SETUP: APPROVAL_REQUIRED

The Admin Center is built and tested with a temporary QA moderator, which has since been deleted. No staff account exists. To create the first one:

1. Sign up in the app.
2. Run `select public.bootstrap_super_admin('<email>');` once in the Lovable Cloud SQL editor. Only the server can call this function.
3. Name a second super admin and a second moderator (OB-27).
4. Enable staff MFA once OB-18 is done.

Guide: [`../tech/deployment.md`](../tech/deployment.md) §3.

## TEST_RESULTS: PARTIAL

| Test | Result | Evidence |
|---|---|---|
| Adversarial authorization suite, local PostgreSQL 16 | **44/44 passed** (clean build and re-apply) | `../../supabase/test/` |
| Same suite on the live Lovable Cloud database | **44/44 passed** (run 3, 2026-12-12, includes the Realtime test) | [`../qa/rls-cloud-run.md`](../qa/rls-cloud-run.md) |
| CI on schema changes (GitHub Actions) | Passed, "TEST RESULT: 44 passed" | `.github/workflows/hodi-db-security-tests.yml` |
| HTTP checks against the live API with test accounts | **37/37 + 14/14 passed** | [`../qa/testing-report.md`](../qa/testing-report.md) §3 |
| Browser journeys (Pixel 7 emulation in Chromium) against the live backend | **12/12 passed**; 47 screenshots | [`../qa/testing-report.md`](../qa/testing-report.md) §4, `../qa/screenshots/` |
| Web source checks (2C source, then the fix-pass source `ed5c51d`) | `tsc` 0 errors; vitest 62/62, then 67/67; ESLint 0 errors; `bun install --frozen-lockfile` and `build:mobile` OK | [`../qa/testing-report.md`](../qa/testing-report.md) |
| Fix-pass retest in the browser (F-30, F-31, Q1, Q2, Q4, Q5, Q6) | **All passed**; 13 screenshots | [`../qa/testing-report.md`](../qa/testing-report.md) §4.2 |
| Android on a device | **NOT_STARTED** (no emulator or device available) | OB-26 |
| Accessibility audit (WCAG 2.1 AA), performance budgets | **NOT_STARTED** | [`../launch/roadmap.md`](../launch/roadmap.md) |
| Penetration test | **NOT_STARTED** (owner to commission) | OB-19 |

The browser journeys covered:

- two-account messaging (request, Karibu, typing, live reply, Seen)
- report → moderation with a statement of reasons → appeal → refusal of self-review
- unauthorised-access attempts (a member opening `/admin`, a moderator opening a private conversation)
- data export, blocking and account deletion

## SECURITY_STATUS: PARTIAL (no open critical findings known; release blockers open)

- **Findings:**
  - An internal design and code review produced findings F-01–F-31.
  - The only High finding, F-01 (group chats failed), and the related Medium finding F-02 are fixed and tested (T31).
  - The QA findings F-30 and F-31 (both Low) are fixed in the web app and retested.
- **Not externally tested:** this is not a penetration test; one is required before a public launch (OB-19).
- **Release blockers before the closed beta:**
  - B2–B9: auth settings, staff MFA, a second super admin, SMTP, the redirect allow-list and PKCE, the demo purge and staff bootstrap, secret scanning, and the DPA and EU region.
- **Blockers before the public launch:** B10–B21.

Evidence: [`../trust-safety/security-review.md`](../trust-safety/security-review.md), [`blocker-register.md`](blocker-register.md).

## LEGAL_REVIEW_STATUS: APPROVAL_REQUIRED

- **Drafts and assessment:**
  - 12 legal drafts: terms of service, privacy policy, Impressum, community guidelines, acceptable use, content reporting, moderation and appeals, account deletion, data retention, cookie policy, advertising policy, business listing terms.
  - A compliance assessment covering GDPR, DSA, DDG, TDDDG, NI-ICS, UK OSA and Google Play.
- **Not legal advice:** **no lawyer has reviewed them.**
- **Missing operator data:** every operator detail is a placeholder (OB-01).
- **Required before launch:** a DPIA and a DPO (OB-13, OB-14).

Evidence: [`../legal/`](../legal/).

## ESTIMATED_MONTHLY_OPERATING_COSTS: COMPLETE (model outputs; provider prices UNVERIFIED)

| Registered users | Tech and infrastructure | All costs, owner-run |
|---|---|---|
| 1k | about **€120/month** | about €4.1k/month |
| 10k | about €234/month | about €6.8k/month |
| 100k | about €1,019/month | about €17.3k/month |

- **Owner-run costs** include a €2.5k owner draw, €1k for compliance and admin, and growth spend.
- **Where the money goes:** people, moderation and acquisition cost far more than hosting.
- **Prices:** Supabase, Lovable and Resend prices could not be fetched and are marked UNVERIFIED.

Source: [`../business/financial-model.md`](../business/financial-model.md) §3, §5, and `../business/hodi-financial-model.xlsx`.

## MONETIZATION_STRATEGY: COMPLETE (draft)

Revenue streams:

- sponsored community programmes (B2B)
- featured business listings
- organiser subscriptions
- supporter memberships
- ticketing fees
- contextual (non-personalised) ads

Rules: no sale of personal data, no ads targeted by ethnicity or other special-category data, and safety features are never paywalled.

Source: [`../business/monetization-strategy.md`](../business/monetization-strategy.md).

## FINANCIAL_PROJECTIONS: COMPLETE (model outputs, not forecasts)

**Realistic case:**

- **Revenue per user:** about €0.34 per MAU per month.
- **Five-year plan:**
  - Germany only: 50k registered users by year 5, revenue about €72k in year 5.
  - Germany, NL/BE and France: 90k registered users, about €118k in year 5.
- **Peak funding need:**
  - Germany only: €0.64m lean, €2.03m with a small team.
  - With NL/BE and France: €0.91m lean, €2.29m with a small team.

**Honest conclusion:** on realistic assumptions a Germany-only Hodi is not venture-scale. It works as a lean, owner-run media asset and needs a pilot to validate it.

Source: [`../business/financial-model.md`](../business/financial-model.md) §5, §8, §11. Investor material: [`../business/hodi-pitch-deck.pdf`](../business/hodi-pitch-deck.pdf) (pre-launch draft).

## DOCUMENTATION_ARTIFACTS: COMPLETE (owner review pending)

| Area | Documents |
|---|---|
| Overview | `README.md`, [`../executive-summary.md`](../executive-summary.md), this handover |
| Operations | [`execution-log.md`](execution-log.md), [`decision-log.md`](decision-log.md), [`blocker-register.md`](blocker-register.md), [`capability-matrix.md`](capability-matrix.md) |
| Research and strategy | `../research/market-research.md`, `../research/competitor-analysis.md`, `../strategy/product-strategy.md`, `../product/prd.md`, `../growth/growth-strategy.md`, `../growth/eu-expansion.md` |
| Brand | `../brand/naming-study.md`, `../brand/brand-guidelines.md`, `../brand/asset-register.md`, `../brand/design-directions.html`, `../brand/assets/` |
| Technical | `../tech/architecture.md`, `../tech/database-schema.md`, `../tech/api.md`, `../tech/deployment.md`, `../tech/android-build.md`, `../tech/lovable-project-knowledge.md`, `../../supabase/`, `../../app/` |
| QA | `../qa/testing-report.md`, `../qa/rls-cloud-run.md`, `../qa/screenshots/` |
| Trust, safety and legal | `../trust-safety/security-review.md`, `../trust-safety/trust-safety-playbook.md`, `../legal/compliance-assessment.md`, `../legal/drafts/` |
| Business | `../business/financial-model.md`, `../business/hodi-financial-model.xlsx`, `../business/monetization-strategy.md`, `../business/funding-landscape.md`, `../business/pitch-deck.md`, `../business/hodi-pitch-deck.pptx` / `.pdf`, `../launch/roadmap.md`, `../launch/launch-checklist.md` |

## KNOWN_LIMITATIONS

- **Messaging encryption:** messages are **not end-to-end encrypted** (TLS in transit, provider encryption at rest).
- **Web app source location:**
  - The web app source lives only in Lovable; the local builds used a copy made through Lovable's read API (OB-29).
- **Android:** not tested on a device. Push notifications are not set up.
- **Demo data:** the backend holds only fictional demo data (8 "(demo)" personas, communities, events, posts and businesses, all flagged `is_demo`). Purge it before launch.
- **Research methods:** desk research only. Some sources were read through search extracts because hosts were blocked; no user interviews.
- **Operator website:** the operator's website could not be checked (OB-02).
- **Staffing:** one-person operation; a second moderator and a second super admin are needed before the beta.

## UNRESOLVED_BLOCKERS: BLOCKED / APPROVAL_REQUIRED

| ID | Blocker |
|---|---|
| OB-01 | Operator legal data |
| OB-02 | Name spelling and website |
| OB-03 | Production domain |
| OB-05 | SMTP |
| OB-07 | `pg_cron` and retention |
| OB-08 | Play account and signing key |
| OB-09 | EU region and DPA |
| OB-10 | Auth settings |
| OB-11 | Realtime public access |
| OB-12–OB-14 | Lawyer, DPIA, DPO |
| OB-15–OB-18 | Server-side terms acceptance, EXIF stripping, orphan files, staff MFA |
| OB-19 | Penetration test |
| OB-20 | Trademark |
| OB-21 | Public repository |
| OB-22 | Publishing |
| OB-26 | Device QA |
| OB-27 | Staff accounts |
| OB-29 | Lovable–GitHub connection |

Full list with next steps: [`blocker-register.md`](blocker-register.md).

## REQUIRED_OWNER_ACTIONS: APPROVAL_REQUIRED

1. **Operator details:** supply the operator legal data and confirm "Butterweiche Media" vs "Butterweich.Media" (OB-01, OB-02).
2. **Legal:** commission a lawyer admitted in Germany, a DPIA and a DPO (OB-12–OB-14).
3. **Name and domain:** approve a trademark search and the community name test, then choose and buy the domain (OB-20, OB-03).
4. **Lovable Cloud settings:** EU region and DPA, auth settings, Realtime public access off, `pg_cron` (OB-07, OB-09–OB-11).
5. **Repository:** make it private (OB-21) and connect the Lovable project to GitHub (OB-29).
6. **Accounts:** name staff accounts and run `bootstrap_super_admin` (OB-27).
7. **Device test:** test the debug APK on a phone, or name a tester (OB-26).
8. **When needed:** a Google Play developer account and signing key, Firebase, a Google OAuth client and a mail provider (OB-08, OB-06, OB-04, OB-05).
9. **Closed beta:** approve publishing the web app for testers (OB-22).

## RECOMMENDED_NEXT_STEPS

1. **Server-side work:** enforce terms acceptance (OB-15), strip EXIF on the server (OB-16), add the orphan-file clean-up job (OB-17) and staff MFA with `aal2` (OB-18). Then rerun the 44-test suite locally, in CI and on the cloud.
2. **Closed-beta preparation:** the owner settings above, then the demo purge and staff bootstrap, then publishing for a small Berlin tester group of organisers.
3. **Quality checks:** device QA of the APK, an accessibility audit, then a penetration test before any public launch.
4. **Validation:** run validation gates V1–V6 (name and community test, problem interviews, usability and accessibility tests, organiser pilots in Berlin and Frankfurt) before spending on growth.
