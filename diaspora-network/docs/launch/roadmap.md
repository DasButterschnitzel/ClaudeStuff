# Hodi: Product Roadmap (Now / Next / Later)

| | |
|---|---|
| Status | Draft v0.1, 2026-12-11 |
| Operator | Butterweiche Media (`[OPERATOR_LEGAL_NAME]`) |
| Related | `docs/strategy/product-strategy.md`, `docs/product/prd.md` §12 (release plan), `docs/trust-safety/security-review.md` §7 (release blockers), `docs/trust-safety/trust-safety-playbook.md` §16, `docs/legal/compliance-assessment.md` §14, `docs/business/monetization-strategy.md` §6, `docs/growth/growth-strategy.md`, `docs/growth/eu-expansion.md` |

> **No dates are commitments.** Quarters are indicative targets that start at Q1 2027 and assume the current set-up: one owner, no team, no funding, no partners. Every phase moves on **exit criteria, not on the calendar**. If a gate is not met, the next phase waits. There are no users today, so all user-related numbers below are goals, not forecasts.

---

## 1. Roadmap at a glance

| Phase | Indicative timing | Theme | Gate to leave the phase |
|---|---|---|---|
| **Now** | Q4 2026 – Q1 2027 | Finish the MVP in this repository; internal alpha | Alpha exit criteria (§2.3) |
| **Next** | Q2 2027 – Q3 2027 | Closed beta in Berlin and Frankfurt/Rhine-Main with organiser pilots; legal and security readiness; public launch in Germany at the end of the phase | Beta exit + public-launch gate (§3.3, §3.4) |
| **Later** | Q4 2027 onwards | Scale in Germany; moderation tooling v2; organiser subscriptions; iOS; search service; ticketing; NL/BE; UK only after Online Safety Act compliance | Per item (§4) |

```
            Q4'26  Q1'27  Q2'27  Q3'27  Q4'27  2028        2029        2030+
Now         ██████████                                                         MVP build, alpha
Next                     ████████████                                          closed beta → DE launch gate
Later                                  ████████████████████████████████████    moderation v2 → organisers → iOS
                                                                 NL/BE, ticketing (2029, gated) · UK (gated)
```

---

## 2. Now: MVP build (this repository)

**Indicative:** Q4 2026 – Q1 2027.

### 2.1 Scope

| Workstream | Items | Status on 2026-12-11 |
|---|---|---|
| Backend | Schema, RLS, triggers, RPCs, storage, realtime (`supabase/schema/`) | Implemented; 44 tests pass locally and on Lovable Cloud (full run 2026-12-12, `docs/qa/rls-cloud-run.md`) |
| Backend fixes | F-01 group chats, F-02 group invitation safety, F-03 helper-function leaks, F-04 blocklist coverage, F-07 restrictions, F-10 consent precondition (`security-review.md` §6), each with tests | Done 2026-12-11/12 except the Terms part of F-10 (server-side Terms acceptance) |
| Web app / PWA | All MVP areas in `prd.md` §6 built in Lovable on the shared backend; error mapping (§5.1); demo labels | Built (Lovable steps 2A–2C); 12 browser journeys passed 2026-12-12 (`docs/qa/testing-report.md`); QA follow-ups F-30, F-31, Q1–Q7 fixed and retested the same day (only Q3 open); frontend not in this repository |
| Android | Capacitor shell (`app/`), release build, signing, Play internal testing track | Debug APK, unsigned release APK and AAB built 2026-12-12 (`docs/tech/android-build.md` §7.2–§7.3, current: versionCode 3); not run on a device; signing and Play need the owner; push blocked on the owner's Firebase project |
| Admin Center | Queue UI with priorities, templates, blur, appeal independence (`trust-safety-playbook.md` §13.2) | Built in Lovable step 2C; report → decision → appeal browser-tested; priorities, templates and image blur still to add |
| Trust & safety | Playbook, policy drafts, statement-of-reasons templates | Drafts written (`docs/legal/drafts/`, playbook) |
| Accessibility & performance | WCAG 2.1 AA checklist and budgets (`prd.md` §8–§9) measured on a mid-range Android phone | Not measured |
| Brand | Name "Hodi" and assets | Name testing gate open (strategy §9 V1) |

### 2.2 Explicitly not in Now

Stories, ticketing and payments, dating features, iOS, UK availability, analytics SDKs, AI triage, personalised ranking.

### 2.3 Exit criteria (alpha → closed beta)

1. Every [BE] acceptance criterion in `prd.md` §6 verified on web and Android against the shared backend.
2. ~~F-01 and F-02 fixed~~ (done 2026-12-11, T31); the full suite passes on the live database before beta.
3. Release blockers B1–B9 in `security-review.md` §7.1 closed (auth settings, staff MFA, second super admin, custom SMTP, redirect allow-list, demo data purged, secrets handling, processor DPA).
4. Trust & safety entry items T1, T2, T3, T8, T12 closed (`trust-safety-playbook.md` §16), including a second trained reviewer.
5. Terms, Privacy Policy, Impressum and Community Guidelines reviewed by a lawyer admitted in Germany, with operator data filled in (`[OPERATOR_LEGAL_NAME]`, `[OPERATOR_ADDRESS]`, `[REGISTER_COURT_AND_NUMBER]`, `[VAT_ID]`, `[MANAGING_DIRECTOR]`, `[CONTACT_EMAIL]`, `[DSA_CONTACT_POINT]`).
6. Name testing gate (strategy §9 V1) passed or a renaming decision taken.
7. Performance budgets met on the reference device for feed, event and community pages (`prd.md` §9).

---

## 3. Next: closed beta and German launch readiness

**Indicative:** Q2 2027 – Q3 2027.

### 3.1 Scope

| Workstream | Items |
|---|---|
| **Closed beta: Berlin + Frankfurt/Rhine-Main** | Invite-only; organisers first, then members in waves (`growth-strategy.md` §4–§5); city picker limited to German cities |
| **Organiser pilots** | Pilot organisers in each city (student associations, churches and faith groups, cultural associations, promoters, Afro-owned businesses), recruited during the phase — none are signed today; weekly feedback; verification of established organisers (playbook §13.4) |
| **Push notifications** | FCM HTTP v1 from an Edge Function; content-free payloads; in-context permission prompt; per-category preferences enforced (`prd.md` §6.9); credentials as server secrets only (security review B15) |
| **Custom domain** | Choose and register `[PRODUCTION_DOMAIN]` (naming study candidates are unverified); custom SMTP; verified Android App Links (F-12); security headers (B18) |
| **Legal review** | Lawyer review of all drafts in `docs/legal/drafts/`, the open legal items in `compliance-assessment.md` §12 (incl. NI-ICS classification, TDDDG § 3, DPO duty, JMStV § 7) and the playbook's §10 procedures |
| **DPIA** | Complete the DPIA the screening requires (`compliance-assessment.md` §13) **before the first real (non-staff) user is admitted** — Art. 35 GDPR requires it before processing starts; appoint `[DPO_NAME_AND_CONTACT]`; records of processing; `[SUPERVISORY_AUTHORITY]` identified. Update the DPIA with what the beta shows. |
| **Security** | Fix the remaining open findings (F-10 Terms acceptance server-side, F-13, F-14, F-17, F-20; F-12 needs the domain; F-24 once a second reviewer exists — status in security review §6); dependency audit; orphan cleanup; scheduled retention; penetration test of the live project (security review §7.2) |
| **Trust & safety operations** | SLA measurement; staffing model recalibrated with beta data (playbook §12.2); non-user notice form (DSA Art. 16); SoR emails; keyword lists for staff review |
| **German localisation** | Full DE UI and legal texts (EN first, DE second, `prd.md` §10) |
| **Measurement** | North-star (Weekly Connected Members) and input metrics from database aggregates; consent-gated first-party analytics only if built (`prd.md` §7) |

### 3.2 Not in Next

Monetisation of any kind (`monetization-strategy.md` §6: none during the pilot), ticketing, iOS, other countries.

### 3.3 Closed beta exit criteria

1. Pilot thresholds in strategy §9 V6 met in both cities (goals set there; not yet achieved, there are no users).
2. Trust & safety target times (playbook §6.2) met for 4 consecutive weeks; no open SEV1 incident; post-incident reviews done for any SEV1/SEV2.
3. Guardrail metrics within limits: reports and blocks per 1,000 accepted Hodis, appeal reversal rate (strategy §8).
4. Usability and accessibility issues of severity "blocker" resolved; WCAG 2.1 AA audit passed.
5. Crash-free sessions on Android ≥ 99% (goal) on the Play closed testing track.

### 3.4 Public-launch gate (Germany)

All of the following, in addition to §3.3:

- All launch-blocking items in `compliance-assessment.md` §14 closed; Impressum, Privacy Policy, Terms, Community Guidelines, Moderation and Appeals Policy published after legal review.
- DPIA updated with the beta findings (a first version is required before the beta admits real users), DPO appointed, processor DPAs on file.
- Release blockers B10–B21 in `security-review.md` §7.2 closed, including the penetration test with high findings fixed.
- Web account-deletion page live (Google Play); Play Data safety form accurate; Play production access granted (12 testers × 14 days if a personal developer account is used).
- Contact points published (`[DSA_CONTACT_POINT]`, `[DSA_AUTHORITY_CONTACT]`, `[CHILD_SAFETY_CONTACT]`).
- At least two trained moderators; on-call rule for P0 reports defined.

---

## 4. Later

**Indicative:** Q4 2027 onwards. Order reflects current thinking and the gates; each item can move.

| Item | Indicative timing | Why | Entry gate | Exit criteria |
|---|---|---|---|---|
| **Scale in Germany** (Hamburg → NRW → Munich, `market-research.md` §9) | Q4 2027 – 2028 | Germany is the proving ground; city-by-city cold start | Public launch done; Berlin/Rhine-Main retention goals met | Goals per city in `growth-strategy.md` §10; moderation SLAs held at the new volume |
| **Moderation tooling v2** | Q4 2027 – Q1 2028 | Needed before volume outgrows manual tools (playbook §12.2: dedicated team from ~20k DAU, assumption) | Beta data on report volume and handling time | Case management, strike counter, bulk actions, keyword review queue, reveal logging, community-moderator soft removal with audit and SoR (F-17), Art. 23 switches, AMAR and annual-summary export (playbook §13.3) |
| **Organiser subscriptions ("Hodi for Organizers")** | 2028 (plan year 2) | First revenue stream aligned with organiser value (`monetization-strategy.md` §3.1, €12/month hypothesis) | Pricing validated (20 organiser interviews per city, fake-door test); consumer-law buttons; payment provider with DPA; Play Billing decision | ≥ 5% of active organisers convert in a 3-month paid pilot (goal); safety features stay free |
| **Featured listings and supporter membership** | 2027–2028 (plan year 1–2) | Small, labelled revenue (`monetization-strategy.md` §3.2, §3.5) | "Sponsored"/"Anzeige" label component; advertising policy reviewed | Goals in `monetization-strategy.md` §5 |
| **iOS app** | 2028 | Reach iPhone users; currently web/PWA covers them | Android retention goals met; Apple developer account; App Store UGC requirements (report, block, filter, contact) verified | App Store approval; feature parity for MVP areas; push via APNs |
| **Search service** | When needed (e.g. above ~50k MAU or p95 search latency > 500 ms, assumption) | `search_all` uses simple pattern matching with small result caps | Measured search latency and quality problems | Dedicated search (e.g. Postgres full-text with ranking, or a hosted search engine with a DPA) that respects RLS visibility, blocks and `discoverable` |
| **Ticketing** (`ticketing` flag) | 2029 (plan year 3) | Organiser demand for paid events; revenue (`monetization-strategy.md` §3.3) | Marketplace-payments legal review (ZAG), trader traceability (DSA Arts 29–32), refunds and consumer law, F-13 race fixed, fraud controls | Paid tickets processed with a licensed PSP; no organiser fraud incidents above guardrail |
| **Netherlands + Belgium** | 2029 (plan year 3; months 18–30 after DE launch per `market-research.md` §9) | Close to NRW, English-friendly, same EU regime | `eu-expansion.md` §1: ≥ 15k registered users in Germany, ≥ 35% WAU/MAU in at least 3 cities, moderation SLAs met, a local organiser network willing to co-launch | Localisation (NL/FR for Belgium) and local legal check done; first cities seeded with organisers; moderation capacity in Dutch and French |
| **France** | 2030 (plan year 4) | Largest Sub-Saharan diaspora in the EU | French localisation, French legal review, French-speaking moderation | Per `eu-expansion.md` |
| **United Kingdom** (`uk_availability` flag) | Not before month 36 after DE launch **and** not before Online Safety Act compliance | Large English-speaking market, separate regime | OSA risk assessments, children's access assessment and age-assurance decision (`compliance-assessment.md` §7.2, `eu-expansion.md` §4.5); UK GDPR representative | Flag switched on deliberately after legal sign-off |
| **Community languages** (FR, then Tigrinya, Somali, Arabic content tags; RTL) | 2028+ | Newcomer segments (`market-research.md` §3) | Native-speaker reviewers for moderation in each language | Content tags and UI in the language; keyword lists reviewed |
| **Age assurance** | When JuSchG § 24a applies or risk requires | Self-declaration is not age assurance | Legal assessment; privacy-preserving provider | 18+ policy credibly enforced |

---

## 5. Not on the roadmap

Stories (`stories` flag stays off unless strategy changes), dating or matching features, selling user data, advertising based on heritage, faith or community membership (`monetization-strategy.md` §2), automated moderation decisions, scanning private messages, "people near me" or any feature that shows users' locations, end-to-end encryption claims without an actual E2EE design.

---

## 6. Dependencies and risks to the timeline

| Dependency / risk | Affects | Mitigation |
|---|---|---|
| Operator legal data and contact points not yet available | Next (legal texts, Impressum, DSA contacts) | Owner provides placeholders' values early in Q1 2027 |
| One-person operation (build, moderation, legal, partnerships) | All phases | Second reviewer before beta; external help budgeted in the financial model; scope cuts before date slips |
| Firebase project for push | Next | Ship beta without push if needed; in-app notifications work |
| Lawyer availability and cost | Next | Prioritise launch-blocking items in `compliance-assessment.md` §14 |
| Name testing could force a rename | Now → Next | Run V1 before domain purchase and store listings |
| Lovable Cloud capabilities (Realtime authorization, Edge Functions, cron, MFA settings) | Next | Confirm early; fall back to feature flags (e.g. typing off) |
| No organiser partners yet | Next | Organiser recruitment is part of the beta plan, not assumed |

---

## 7. Review cadence

Review this roadmap at the end of each phase and at least quarterly. Record changes in the decisions log of `docs/strategy/product-strategy.md` §11.
