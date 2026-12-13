# Hodi: Launch checklist

**Purpose:** the step-by-step list to get from today's build to a closed beta, a public launch in Germany and a Google Play release, grouped by area.

**Status as of 2026-12-12.** Items are ticked `[x]` **only** where the project facts record them as done. Everything else is open. Nothing has been published.

Tags: **(CB)** needed before the closed beta · **(PL)** before the public launch · **(PR)** before a Google Play release · **(OWNER)** needs the owner's approval, account or payment (decision D18). IDs point to [`../ops/blocker-register.md`](../ops/blocker-register.md) (OB-xx, B-xx) and `docs/trust-safety/security-review.md` (F-xx).

---

## 1. Legal and operator

- [ ] Operator legal data supplied and filled in everywhere: `[OPERATOR_LEGAL_NAME]` (incl. legal form), `[OPERATOR_ADDRESS]`, `[REGISTER_COURT_AND_NUMBER]`, `[VAT_ID]`, `[MANAGING_DIRECTOR]`, `[CONTACT_EMAIL]` (CB, PL, PR; OWNER; OB-01)
- [x] Operator name spelling confirmed: Butterweich.Media, domain butterweich.media (confirmed by the owner on 2026-12-13; OB-02)
- [x] Regulatory compliance assessment drafted (`docs/legal/compliance-assessment.md`; research draft, not legal advice)
- [x] 12 legal drafts and README written (`docs/legal/drafts/`; DRAFT, not legal advice, not reviewed)
- [ ] Lawyer admitted in Germany has reviewed and signed off Terms, Privacy Policy, Impressum and Community Guidelines (CB) and all other drafts (PL) (OWNER; OB-12)
- [ ] Open legal questions answered: L1–L20 in `compliance-assessment.md` §12, incl. NI-ICS classification and TDDDG § 3 (L2), Art. 9 consent design (L1), micro/small status (L4), JMStV § 7 (L12) (PL; OB-12)
- [ ] DPIA completed (`compliance-assessment.md` §13; §14 says before processing real users' data) (CB/PL; OB-13)
- [ ] DPO appointed `[DPO_NAME_AND_CONTACT]`, contact published, Land data-protection authority notified (PL; OB-14)
- [ ] Competent supervisory authority identified `[SUPERVISORY_AUTHORITY]` (PL)
- [ ] Records of processing, TOMs and processor DPAs on file: Lovable / Supabase, mail provider, map-tile host, Google FCM if push ships (`compliance-assessment.md` §3.9–§3.10) (CB/PL)
- [ ] Retention periods signed off by owner and DPO (`docs/legal/drafts/data-retention-policy.md`), incl. how long consent records are kept after account deletion (F-09) (PL; OWNER)
- [ ] Trademark search for "Hodi" by a trademark attorney; so far only a **preliminary screening, not clearance** (PL; before domain purchase, store listing or announcement; OB-20)
- [ ] Name and community test gate V1 passed, or a rename decided (`docs/strategy/product-strategy.md` §9) (CB per `roadmap.md` §2.3)
- [ ] Legal pages published only in their reviewed form, with the DRAFT banner removed by the lawyer's sign-off (CB/PL)

## 2. Accounts and domains (all OWNER)

- [ ] Production domain `[PRODUCTION_DOMAIN]` chosen after the trademark check and bought (CB, PL, PR; OB-03)
- [ ] Mail provider (EU, with DPA) and custom SMTP with SPF, DKIM, DMARC (CB; OB-05, B5)
- [ ] Lovable Cloud production plan; EU hosting region confirmed `[HOSTING_REGION_TO_VERIFY]`; DPA signed (CB; OB-09, B9)
- [ ] Backups / point-in-time recovery enabled and a restore tested (PL; B17)
- [ ] Google Play developer account (organisation account recommended; a personal account needs a closed test with at least 12 testers for 14 days, `compliance-assessment.md` §10) (PR; OB-08)
- [ ] Release upload key created, stored outside the repository with a backup; Play App Signing enabled (PR; OB-08)
- [ ] Firebase project, only if push ships in this release (PL; OB-06)
- [ ] Google OAuth client restricted to the production origins, only if Google sign-in ships (OB-04)
- [ ] Contact mailboxes exist for `[CONTACT_EMAIL]`, `[DSA_CONTACT_POINT]`, `[DSA_AUTHORITY_CONTACT]`, `[LAW_ENFORCEMENT_CONTACT_EMAIL]`, `[CHILD_SAFETY_CONTACT]` (CB; playbook T3)
- [ ] Visibility of this GitHub repository decided (recommendation: private); secret scanning on (CB; OB-21, B8)

## 3. Backend (Lovable Cloud)

- [x] Schema `supabase/schema/001`–`008` applied to Lovable Cloud via SQL; Lovable's agent writes no DDL (D04)
- [x] RLS on all 37 tables with 102 policies (schema 001–008; catalog checked on the cloud, `docs/qa/rls-cloud-run.md`)
- [x] Helper predicates moved to the non-exposed `private` schema (F-03)
- [x] Re-run all tests on the live database: 44/44 on 2026-12-12 (`docs/qa/rls-cloud-run.md`; OB-25 closed). Repeat after every schema change and before launch.
- [ ] Realtime publication still limited to `messages`, `notifications`, `comments`, `event_attendees` (as recorded in `docs/qa/rls-cloud-run.md`; re-confirm on production) (PL)
- [ ] Auth: email confirmation on [VERIFY] (CB; OB-10, B2)
- [ ] Auth: leaked-password protection on; minimum password length ≥ 10; CAPTCHA on sign-up and password reset (CB; B2)
- [ ] Auth: exact redirect allow-list (published origin + `/auth/callback`, preview origin + `/auth/callback`, `media.butterweich.hodi://auth/callback`), no wildcards; PKCE (CB; B6)
- [ ] Auth: phone sign-in stays **off** (no phone numbers, D09)
- [ ] Auth: custom SMTP configured (CB; B5)
- [ ] Realtime: "Allow public access" **off** if the setting is exposed (PL; OB-11, B19)
- [ ] RLS behaviour verified through Realtime in the live project (PL)
- [ ] Storage: bucket size limits and MIME allow-lists verified in the live project (PL)
- [ ] Terms acceptance required server-side (F-10), server-side EXIF stripping (F-14), storage orphan cleanup (B14) (PL; OB-15–OB-17)
- [ ] Staff MFA enforced; `aal2` check in staff RPCs (CB; OB-18, B3)
- [ ] First super admin: `select public.bootstrap_super_admin('<email>');` run once in the SQL editor; second super admin created; bootstrap then revoked (CB; OB-27, B4, B7)
- [ ] `pg_cron` enabled and retention scheduled after sign-off: `select cron.schedule('hodi-retention', '17 3 * * *', 'select public.run_retention()');` (PL; OB-07, B16)
- [ ] Monitoring and alerting: failed sign-in spikes, rate-limit spikes, error rates (PL; B17)
- [ ] Service-role key only in server-side environments; any key ever pasted into chats, tickets or the repository rotated (CB; B8)
- [ ] Feature flags confirmed on production: `stories` off, `ticketing` off, `ai_triage` off, `uk_availability` off; `business_directory`, `map_3d`, `group_chats` as decided (PL)
- [ ] **Demo data purged:** `select public.purge_demo_data();` then `select count(*) from public.profiles where is_demo;` → 0 and the demo count in `admin_stats` is 0 (CB before real testers join; PL at the latest; B7)
- [ ] Test suite re-run on the production database after the purge (PL; `docs/tech/deployment.md` §4)

## 4. Web app (Lovable)

- [x] Phase 1: all pages and routes built as a designed UI shell in the Doorway design system (no backend wiring)
- [ ] Step 2A wired and reviewed: auth, guards, onboarding, profiles, settings, legal pages, self-hosted fonts (in progress; CB; OB-23)
- [ ] Step 2B wired: feed, communities, events, calendar, map, businesses, search (CB)
- [ ] Step 2C wired: messaging (typing channels joined with `private: true`), notifications, Admin Center, native integration, PWA (CB)
- [ ] **No requests to Google font servers** (`fonts.googleapis.com`, `fonts.gstatic.com`): check the browser network panel (CB; D14)
- [ ] No trackers or analytics SDKs; Google Sign-In loads only on click (§ 25 TDDDG) (CB)
- [ ] Map: OpenFreeMap tiles with OpenStreetMap attribution, never `tile.openstreetmap.org`; tile host's location and terms checked against `compliance-assessment.md` §3.9 [VERIFY] (PL; D10)
- [ ] Map shows no people; the app asks for no device location (CB; D10)
- [ ] Rows with `is_demo` show a "Demo" badge until the purge; no invented people, counts or testimonials (CB; D15)
- [ ] No end-to-end-encryption claim in any UI, store or marketing text (CB; D08)
- [ ] Reviewed legal pages reachable from every page; in-app account deletion and data export work (CB/PL)
- [ ] Web account-deletion page at a public URL on `[PRODUCTION_DOMAIN]` that names the app and the developer as on Google Play (`compliance-assessment.md` §10) (PL, PR)
- [ ] **Security headers** on the production domain: CSP (Supabase, OpenFreeMap, Google Sign-In only), HSTS, `X-Content-Type-Options`, `Referrer-Policy`, `frame-ancestors 'none'`; if Lovable hosting cannot set them, a CDN in front (PL; B18)
- [ ] Published origin added to the auth redirect URLs (CB)
- [ ] Lovable code connected to a repository; dependency audit clean or triaged; automated dependency alerts on (PL; B13)
- [ ] German UI and legal texts (English first, German second) (PL; `roadmap.md` §3.1)
- [ ] **Publish** to a production URL: needs the owner's explicit approval; not done (CB/PL; OWNER; OB-22)

## 5. Android

- [x] Capacitor 9.2 project, app id `media.butterweich.hodi`, minSdk 26, target/compileSdk 37
- [x] Icons and splash screens generated
- [x] Hardening: backups off, data-extraction rules, cleartext off, FileProvider narrowed, WebView debugging off
- [ ] Web bundle from Lovable (`bun run build:mobile` → `dist-mobile/`) and the first Hodi debug APK built with `app/scripts/build-android.sh`; build record in `docs/tech/android-build.md` §7 filled in (CB; OB-24)
- [ ] Merged release manifest checked: no location and no `READ_MEDIA_*` permissions; photos via the system photo picker (PR)
- [ ] Tested on a physical Android 12+ device, incl. the device-to-device transfer check (F-19) (CB; OB-26)
- [ ] Release signing with the upload key; no keystore or `google-services.json` committed (PR; OB-08)
- [ ] Release **AAB** built with a new `versionCode` (PR)
- [ ] Verified App Links once the domain exists (F-12, B20); until then PKCE for the custom-scheme redirect (PL, PR)
- [ ] Push only if the Firebase project exists: notification permission asked in context, content-free payloads (PL; OB-06)
- [ ] **Play Data safety form** matches the real data flows (no analytics SDKs; FCM and Google Sign-In declared if used; deletion in-app and via the web link) (PR)
- [ ] Play content-rating questionnaire; target audience 18+; Child Safety Standards page published and CSAM contact named in Play Console (PR)
- [ ] Store listing with the confirmed developer name, privacy-policy URL and feature graphic (`docs/brand/assets/play-feature-graphic.png`) (PR)
- [ ] **Closed testing track** run (at least 12 testers for 14 days if a personal developer account is used) (PR)
- [ ] **Publishing to production** on Google Play: needs the owner's explicit approval (PR; OWNER)

## 6. Trust and safety

- [x] Trust and safety playbook drafted (`docs/trust-safety/trust-safety-playbook.md`)
- [x] Report, block, statement of reasons and appeals decided by a different moderator implemented in the backend and tested (T14, T18, T28); `ai_triage` off (D16)
- [ ] Admin Center queue UI with priorities, SLA timers, templates and blur (CB; playbook T2)
- [ ] **Staff MFA** for every staff account (CB; B3)
- [ ] **Two super admins** and a written, tested break-glass procedure (CB; B4); then remove the exception that lets a super admin decide an appeal against their own decision (F-24)
- [ ] Second trained reviewer; **moderator training** on the playbook, policies, escalation and wellbeing (playbook §9, §12) (CB; T1)
- [ ] **DSA contact points** published: `[DSA_CONTACT_POINT]` for users, `[DSA_AUTHORITY_CONTACT]` for authorities; `[CHILD_SAFETY_CONTACT]` and `[LAW_ENFORCEMENT_CONTACT_EMAIL]` set up (CB; T3)
- [ ] Web notice form for non-users (DSA Art. 16) (PL; T5)
- [ ] Helpline and support-service lists verified (CB; T8)
- [ ] Keyword lists compiled and bias-checked by native speakers (PL; T9)
- [ ] Statement-of-reasons emails delivered; all SoR fields rendered in the client (PL; T11)
- [ ] Organiser help centre with the community-moderator guidelines (CB; T12)
- [ ] **Transparency reporting:** size assessment on file (micro/small status decides the Art. 15 and Art. 24(1)–(2) exemptions; counsel to confirm, L4); method for average monthly active recipients documented for Art. 24(3) requests; moderation records kept compatible with the DSA Transparency Database (playbook §11) (PL)
- [ ] Incident-response and breach runbooks rehearsed in a tabletop exercise (PL; B21, playbook §15)
- [ ] CSAM handling and authority procedures reviewed by counsel (PL; T4)

## 7. QA

- [x] Authorization suite passes locally on PostgreSQL 16 on a clean build and after re-applying the schema (`supabase/test/run_tests.sh`): 38/38 at the end of 2026-12-11; 44/44 after the 2026-12-12 fixes
- [x] CI workflow runs the suite on schema changes (`.github/workflows/hodi-db-security-tests.yml`)
- [x] 36/36 on Lovable Cloud for the suite before T36/T37 (2026-12-11)
- [x] Full run of the current suite on Lovable Cloud: 44/44 on 2026-12-12 (`docs/qa/rls-cloud-run.md`)
- [ ] Browser QA of every PRD acceptance criterion with screenshots in `docs/qa/screenshots/` and a `docs/qa/testing-report.md` (CB; OB-26). **Partly done 2026-12-12:** 12 core journeys passed on the web build, see `docs/qa/testing-report.md`; still open: every remaining PRD criterion, a real Android device, Google sign-in, push.
- [ ] Android QA of the APK on a real device against the shared backend (CB; OB-26)
- [ ] Email flows (confirmation, password reset) tested end to end with the custom SMTP sender (CB)
- [ ] WCAG 2.1 AA audit and performance budgets on a mid-range Android phone (`docs/product/prd.md` §8–§9) (CB/PL)
- [ ] Independent penetration test done; high findings fixed; report stored privately (PL; OWNER; B11)
- [ ] Final suite run on the production database after the demo purge (PL)

## 8. Go / no-go

A phase is **NO-GO** while any item marked **YES** for that phase in the blocker register is open.

| Gate | Criteria | Decision | Signed off by / date |
|---|---|---|---|
| **Closed beta** (Berlin, Rhine-Main; invite-only) | `roadmap.md` §2.3 exit criteria; B1–B9 closed; playbook T1, T2, T3, T8, T12 closed; sections 1–7 items tagged (CB) done; owner approved publishing (OB-22) | [GO / NO-GO] | `[OWNER_SIGNOFF]`, `[DATE]` |
| **Public launch, Germany** | `roadmap.md` §3.3 and §3.4; all `compliance-assessment.md` §14 items closed; B10–B21 closed incl. the penetration test; DPIA final, DPO appointed, DPAs on file; contact points published; at least two trained moderators and an on-call rule for P0 reports; all (PL) items done | [GO / NO-GO] | `[OWNER_SIGNOFF]`, `[LAWYER_SIGNOFF]`, `[DATE]` |
| **Google Play production** | Developer account and signing in place; closed testing completed; Data safety form, content rating, Child Safety Standards and account-deletion link done; all (PR) items done; owner's explicit approval to publish | [GO / NO-GO] | `[OWNER_SIGNOFF]`, `[DATE]` |
