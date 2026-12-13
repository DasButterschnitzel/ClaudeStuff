# Hodi: Blocker register

**Purpose:** every open blocker and owner action that stands between today's state and a closed beta, a public launch in Germany, or a Google Play release, with who has to act and what happens next.

**Status as of 2026-12-12.**

**Legend**

| Column | Values |
|---|---|
| Blocks | **CB** = closed beta · **PL** = public launch (Germany) · **PR** = Google Play release (any track) |
| Action owner | **Owner** = the owner of Butterweich.Media (accounts, money, approvals, legal data) · **Lawyer** = a qualified lawyer admitted in Germany (or a trademark attorney / DPO where stated) · **Engineering** = build work in this repository or in the Lovable project |
| Launch-blocking | **YES** = must be closed before the phase it blocks · No = needed for a feature or recommended, not a gate |

Related: decisions in [`decision-log.md`](decision-log.md); the step-by-step list in [`../launch/launch-checklist.md`](../launch/launch-checklist.md).

---

## 1. Owner actions and project blockers

| ID | Description | Blocks | Action owner | Status | Launch-blocking | Next step |
|---|---|---|---|---|---|---|
| OB-01 | **Operator legal data unknown**: `[OPERATOR_LEGAL_NAME]` (incl. legal form), `[OPERATOR_ADDRESS]`, `[REGISTER_COURT_AND_NUMBER]`, `[VAT_ID]`, `[MANAGING_DIRECTOR]`, `[CONTACT_EMAIL]`, `[DPO_NAME_AND_CONTACT]`, `[DSA_CONTACT_POINT]`, `[SUPERVISORY_AUTHORITY]`. The operator website could not be reached. | CB, PL, PR | Owner | Open; placeholders used in all documents | **YES** | Supply the commercial-register extract and Impressum data; fill the placeholders in `docs/legal/drafts/`, the app's legal pages and the Play listing (`compliance-assessment.md` §1, §14 item 1). |
| OB-02 | **Operator name spelling and website**: **spelling confirmed by the owner on 2026-12-13**: Butterweich.Media, domain butterweich.media, as in the logo wordmark. butterweich.media was reached on 2026-12-12: a drone photography / videography / photogrammetry site from Dreieich titled "Butterweich.Media", whose "Impressum" and "Datenschutz" links lead nowhere and whose `/impressum` returns 404 (that site's own Impressum duty is the owner's matter, but it gives us no verified operator data). | CB, PL, PR | Owner | Spelling resolved 2026-12-13; legal name open (OB-01) | No (spelling); the legal name stays a blocker under OB-01 | Documents, app text and the Android app ID were aligned on 2026-12-13 (app ID `media.butterweich.hodi` from 0.4.3). |
| OB-03 | **Production domain** `[PRODUCTION_DOMAIN]` not chosen or bought. Blocks custom SMTP (B5), security headers (B18), verified App Links (B20, F-12), OAuth production origins and the web account-deletion page required by Google Play. | CB, PL, PR | Owner | Open | **YES** | Choose after the name and trademark checks (OB-20); purchase needs owner approval (D18); then DNS, SMTP, headers, `assetlinks.json`. |
| OB-04 | **Google OAuth client** for the optional Google sign-in. | Google sign-in only | Owner | Blocked (owner credentials) | No (email/password works without it) | Create the OAuth client in the owner's Google Cloud project, restricted to production origins; add it in the Lovable Cloud auth settings. |
| OB-05 | **Custom SMTP** with SPF, DKIM and DMARC for auth and safety emails (= B5). | CB | Owner | Blocked by OB-03 and the choice of a mail provider | **YES** | Choose an EU mail provider with a DPA; configure it in the Lovable Cloud auth settings. |
| OB-06 | **Firebase project for push (FCM)** (= B15). | Push notifications; PL only if push is in the launch scope (`roadmap.md` §6: the beta can ship without push) | Owner, then Engineering | Blocked (owner account) | No for CB; **YES** for PL if push ships | Owner creates the Firebase project and accepts the Firebase data-processing terms; the service-account key goes only into Edge Function secrets; Engineering builds the push Edge Function with content-free payloads. |
| OB-07 | **Retention job unscheduled**: `run_retention()` exists, `pg_cron` is not installed, periods not signed off (= B16, F-15, D17). | PL | Owner (enable `pg_cron`, sign off periods with the DPO), Engineering (schedule, verify) | Blocked | **YES** | Enable `pg_cron`; sign off `docs/legal/drafts/data-retention-policy.md`; schedule as in `docs/tech/deployment.md` §3. Alternative without `pg_cron`: a cron-triggered server route in the Lovable app (Lovable supports these with a shared secret) that calls `run_retention()` with the service role — only after the periods are signed off. |
| OB-08 | **Google Play developer account and release signing (upload) key** not created. | PR (incl. the closed testing track) | Owner | APPROVAL_REQUIRED (payment, identity verification) | **YES** for PR | Decide organisation vs personal account (personal accounts need a closed test with at least 12 testers for 14 days, `compliance-assessment.md` §10); create the upload key and keep it outside the repository with a backup. |
| OB-09 | **Lovable Cloud region and contracts**: EU hosting region `[HOSTING_REGION_TO_VERIFY]`, DPA and sub-processor chain (Lovable / Supabase) not confirmed (= B9, legal item L9). | CB | Owner (+ Lawyer for the contract chain) | Open, [VERIFY] | **YES** | Read the region in the Lovable Cloud settings; sign the DPA(s); record sub-processors and the transfer impact assessment. |
| OB-10 | **Lovable Cloud auth settings**: email confirmation on, leaked-password protection on, CAPTCHA on sign-up and reset, password policy, exact redirect allow-list incl. `media.butterweich.hodi://auth/callback` and `media.butterweich.hodi://auth/reset-password` (Lovable's step-2A report: Users → Auth settings → Advanced → Redirect URLs; Lovable could not set these itself), PKCE (= B2, B6). Leaked-password protection was switched on by Lovable in step 2A. | CB | Owner (settings); Engineering (requested in Lovable step 2A) | Partly done; redirect URLs are an owner action; [VERIFY] | **YES** | Verify each setting in Lovable Cloud and record the result in the launch checklist. |
| OB-11 | **Realtime public channel access off**, so only the private, policy-checked channels work (part of B19, F-11). | PL | Owner | [VERIFY] | **YES** | Turn off "Allow public access" in the Realtime settings if the project exposes it; the client joins with `private: true` (Lovable step 2C). |
| OB-12 | **Lawyer review** of all 12 legal drafts (`docs/legal/drafts/`) and the open legal questions L1–L20 (`compliance-assessment.md` §12), incl. the NI-ICS classification of messaging and TDDDG § 3. | CB (Terms, Privacy Policy, Impressum, Community Guidelines: `roadmap.md` §2.3) and PL (all documents) | Lawyer, commissioned by the Owner | Not started | **YES** | Owner commissions a lawyer admitted in Germany; get a quote (`financial-model.md` §12). |
| OB-13 | **DPIA** (the screening in `compliance-assessment.md` §13 concludes it is mandatory) (= B12). | CB with real users (Art. 35 GDPR: before processing; `roadmap.md` §3.1 aligned on 2026-12-12), updated before PL | Owner with the DPO (+ Lawyer) | Not started | **YES** | Draft from `compliance-assessment.md` §13 and `security-review.md`; finalise before real users' data is processed. |
| OB-14 | **DPO appointment** `[DPO_NAME_AND_CONTACT]` (§ 38(1) BDSG, because a DPIA is required) (= B12). | PL (`compliance-assessment.md` §3.8: before launch) | Owner | Not started | **YES** | Appoint (an external DPO is possible), publish the contact, notify the competent Land data-protection authority. |
| OB-15 | **Terms acceptance not enforced server-side** (F-10 remainder, part of B10). Google Play's UGC policy expects terms acceptance before users create content. | PL, PR | Engineering | Open | **YES** | Require current `terms` and `age_18_plus` consents (with versions) in `can_post`; add a test. |
| OB-16 | **EXIF/GPS stripping only client-side** (F-14, part of B10). | PL | Engineering | Open | **YES** | Server-side re-encode or metadata strip on upload, at least for the public buckets. |
| OB-17 | **Orphaned storage files** after post, message or account deletion (B14; F-09 remainder). | PL | Engineering | Open | **YES** | Edge Function or scheduled job that deletes the files. |
| OB-18 | **Staff MFA** (TOTP) and an `aal2` check in staff RPCs (= B3). | CB | Engineering (code), Owner (settings, enrolment) | Open | **YES** | Implement and test the `aal2` check; enable MFA; enrol every staff account. |
| OB-19 | **Penetration test** of the live project and the Android app by an independent tester (= B11). | PL | Owner (commission and pay) | Not started | **YES** | Get quotes; scope from `security-review.md` §6; fix high findings before launch. |
| OB-20 | **Trademark and name**: "Hodi" was only preliminarily screened, **not cleared**; domain (RDAP), handle and trademark-register checks were not possible; the name and community test gate V1 has not run. | PL (before any public announcement, domain purchase or store listing) | Lawyer (trademark attorney); Owner (gate V1) | Open | **YES** | Attorney search incl. "HoDi HoDi" (France) (`naming-study.md` §10); run gate V1 (`product-strategy.md` §9); fallback names are in `naming-study.md`. |
| OB-21 | **This GitHub repository is public.** | Not a launch gate; risk (security design is readable; B8 asks for secret scanning) | Owner | Open; recommendation: make it private | No | Owner decides the visibility; enable secret scanning either way. |
| OB-22 | **Publishing the web app** to a production URL. The preview URL is the owner's private preview. | CB (testers need a reachable URL), PL | Owner | APPROVAL_REQUIRED; not published | **YES** | Owner approves publishing (D18); then add the published origin to the auth redirect URLs (`deployment.md` §5). |
| OB-23 | **Web app wiring in Lovable**: steps 2A, 2B and 2C done (edit `70da29dc`, 2026-12-12) and reviewed; 12 browser journeys passed. | CB | Engineering (through Lovable; uses the owner's credits) | **Done** for the MVP scope; QA follow-ups F-30, F-31, Q1, Q2, Q4–Q7 fixed in Lovable commit `ed5c51d` and retested (`docs/qa/testing-report.md` §4.2); Q3 (React #418 on deep links, harmless) open | No | Re-run the browser journeys after every larger Lovable change. |
| OB-24 | **First Hodi APK** from the finished web bundle. | CB on Android, PR | Engineering | **Done** 2026-12-12: debug APK, unsigned release APK and AAB built from the step-2C web app and checked (`docs/tech/android-build.md` §7.2), rebuilt after the QA fix pass (versionCode 3, §7.3); not run on a device (OB-26); release signing needs the owner's upload key (OB-08) | No (closed) | Rebuild after every web release; sign release builds with the upload key. |
| OB-25 | **Full re-run of the authorization suite on Lovable Cloud.** | CB | Engineering | **Closed 2026-12-12**: 43/43 passed on the live database; re-run after the F-29 fix: 44/44 (`docs/qa/rls-cloud-run.md`) | No (closed) | Re-run after every schema change and before launch. |
| OB-26 | **Browser QA with screenshots and Android device QA** (incl. the F-19 device-to-device check). | CB | Engineering (browser); Owner or a tester (physical device) | Browser part **done** 2026-12-12 (`docs/qa/testing-report.md`, 47 screenshots); **device QA not started** (no emulator or device in this environment) | **YES** | Install `app-debug.apk` on a real Android 8+ phone and run the journeys of the testing report plus the native checks (back button, keyboard, offline banner, share, deep links, F-19). |
| OB-27 | **Staff accounts**: first super admin not bootstrapped; second super admin and break-glass procedure (B4, B7); second trained reviewer (playbook T1); while there is only one staff member a super admin can decide an appeal against their own decision (F-24, accepted for now). | CB | Owner (decides who), Engineering | Not started | **YES** | Owner names two staff people; run `bootstrap_super_admin` once in the SQL editor (`deployment.md` §3), then revoke it (B7). |
| OB-28 | **Field-level encryption of sensitive profile data**: `compliance-assessment.md` §2 (Art. 9 security level) lists field-level encryption for sensitive profile fields; the schema does not do this. Heritage tags and community memberships are protected by RLS, column grants, private defaults, hide-membership and the provider's encryption at rest. | PL | Lawyer / DPO (decide whether it is required), Engineering (implement if so) | Open — decision needed | **YES** until decided | Decide in the DPIA (OB-13). If required: encrypt the `profile_heritage` labels with a server-held key (e.g. Supabase Vault) and keep matching/filtering server-side. |
| OB-29 | **The Lovable project is not connected to GitHub.** Local builds use a copy of the web source made through the Lovable read API (type-checked and tested, but not byte-compared with Lovable's git). | PR (release builds should come from a git commit) | Owner (connect GitHub in the Lovable project settings, ideally to a private repository) | Open | No (recommended before release builds) | Connect, then build the APK/AAB from a git checkout of that repository. |

---

## 2. Security release blockers B1–B21

Full text: `docs/trust-safety/security-review.md` §7.1 (B1–B9, before closed beta) and §7.2 (B10–B21, before public launch). Only status and routing are kept here.

| ID | Short reference | Blocks | Action owner | Status | Next step / register row |
|---|---|---|---|---|---|
| B1 | Fix F-01, F-02 (group chats) | CB | Engineering | **Done** (T31, local and cloud) | — |
| B2 | Auth settings | CB | Owner / Engineering | Requested; [VERIFY] | OB-10 |
| B3 | Staff MFA, `aal2` | CB | Engineering + Owner | Open | OB-18 |
| B4 | Second super admin, break-glass | CB | Owner | Open | OB-27 |
| B5 | Custom SMTP | CB | Owner | Blocked (domain) | OB-05, OB-03 |
| B6 | Redirect allow-list, PKCE | CB | Owner / Engineering | Requested; [VERIFY] | OB-10 |
| B7 | Demo purge; `bootstrap_super_admin` once, then revoked | CB | Owner | Open (demo data stays on the cloud until the purge, by design) | OB-27; launch checklist "Backend" |
| B8 | Secrets handling; secret scanning on the public repository | CB | Owner | Open | OB-21 |
| B9 | DPA and EU region | CB | Owner / Lawyer | Open | OB-09 |
| B10 | Remaining findings: F-03, F-04, F-07, F-08 and 18+ of F-10 **done**; Terms server-side (F-10) and EXIF (F-14) open | PL | Engineering | Partly done | OB-15, OB-16 |
| B11 | Penetration test | PL | Owner | Not started | OB-19 |
| B12 | DPIA and DPO | PL | Owner / DPO / Lawyer | Not started | OB-13, OB-14 |
| B13 | Dependency audit | PL | Engineering (+ Owner: connect the Lovable project to a repository so it can be scanned) | Open | Connect the Lovable code to a repository; enable automated dependency alerts |
| B14 | Storage orphan cleanup | PL | Engineering | Open | OB-17 |
| B15 | Push credentials | PL (if push ships) | Owner, then Engineering | Blocked | OB-06 |
| B16 | Schedule `run_retention()` | PL | Owner + Engineering | Blocked | OB-07 |
| B17 | Monitoring, alerting, backups / point-in-time recovery, restore test | PL | Owner (plan) + Engineering | Open; backup plan [VERIFY] | Check the Lovable Cloud plan for backups and PITR; define alerts; test a restore |
| B18 | Web security headers | PL | Engineering (+ Owner: hosting or CDN decision) | Open; needs the domain; what Lovable hosting allows is [VERIFY] | OB-03 |
| B19 | Realtime private channels for typing | PL | Engineering + Owner | Partly done (database policies, T36) | OB-11; client change in Lovable step 2C (OB-23) |
| B20 | Verified App Links | PL, PR | Engineering | Blocked (domain) | OB-03 |
| B21 | Incident-response and breach runbook rehearsed | PL | Owner | Not started | Tabletop exercise (`trust-safety-playbook.md` §15) |

---

## 3. Other registers that feed this one

These lists are kept in their own documents; this register does not repeat them.

| Source | Items and where they land here |
|---|---|
| `docs/legal/compliance-assessment.md` §14 (top launch-blocking items 1–11) | 1 operator identity → OB-01, OB-02 · 2 DPIA, DPO → OB-13, OB-14 · 3 Art. 9 design → implemented in the schema (T16, T22), lawyer review in OB-12 · 4 privacy notice, records of processing, DPAs, EU region → OB-09, OB-12 · 5 DSA core duties → OB-12; contact points in OB-01 · 6 NI-ICS legal opinion → OB-12 · 7 deletion and export → backend done (T23); the web deletion page needs OB-03 · 8 § 25 TDDDG device storage → launch checklist "Web app" · 9 production map tiles → OpenFreeMap chosen (D10); whether it meets the EU-hosting / DPA expectation of §3.9 is [VERIFY] (launch checklist "Web app") · 10 Google Play gate → OB-08, OB-15, launch checklist "Android" · 11 UK → deferred (D13) |
| `docs/trust-safety/trust-safety-playbook.md` §16 (T1–T12) | T1 second reviewer → OB-27 · T2 Admin Center queue UI → OB-23 (step 2C) · T3 contact points → OB-01 · T4 counsel review → OB-12 · T6 → B1, B10 (mostly done since the playbook table was written) · T7 → OB-27 · T10 → OB-07 · T5, T8, T9, T11, T12 → launch checklist "Trust & safety" |
| `docs/launch/roadmap.md` §2.3, §3.3, §3.4 (phase gates) | Exit criteria alpha → closed beta, and the public-launch gate: used as the definitions of CB and PL above |

---

## 4. Where the owner can unblock the most

Ordered by how many other items each one unblocks; none of these can be done by Engineering alone.

1. **OB-01 / OB-02** operator data and name: unblocks every legal text, the contact points and the Play account.
2. **OB-20 → OB-03** name/trademark check, then the domain: unblocks SMTP, headers, App Links, OAuth origins, the deletion page.
3. **OB-12 / OB-13 / OB-14** lawyer, DPIA, DPO: the legal gate for closed beta and launch.
4. **OB-09 / OB-10 / OB-11 / OB-07** Lovable Cloud settings (region, DPA, auth, Realtime, `pg_cron`): mostly checks in the project settings.
5. **OB-22 / OB-27** approve publishing for testers and name the staff accounts.
6. **OB-08 / OB-06** Google Play and Firebase accounts, when the Android release and push are wanted.
