# Hodi: Executive summary

**Purpose:** a two-page overview for the owner: what Hodi is, what exists today, the main risks and the decisions only the owner can take.

**Status as of 2026-12-12.** Pre-launch. Hodi has **no users, no revenue, no team beyond the owner, no partners and no investors**. Market figures are estimates or cited statistics from `docs/research/market-research.md` (sources accessed 2026-12). Financial figures are model outputs from assumptions, not forecasts. Nothing in this document is legal advice.

---

## 1. What Hodi is

**Hodi** (Swahili for "May I come in?", said at a door; the host answers "Karibu", welcome) is a city-first social network for **African and African-diaspora communities across Europe, open to everyone who wants to connect with them**. Tagline: *"Say Hodi. Find your people."* It is built by **Butterweich.Media** (Germany; legal entity `[OPERATOR_LEGAL_NAME]` not yet verified) as a responsive web app / PWA and an Android app on **one shared backend**. English first, German second; Germany first.

The MVP covers communities (public, private, hidden; roles and invites), a local and community feed, events with RSVP and a calendar, a business directory reviewed by staff, a map that shows **only city-level positions of communities, events and approved businesses, never people**, and messaging built on **message requests instead of phone numbers**: a stranger "sends a Hodi", the recipient answers "Karibu" or declines. Messages are encrypted in transit (TLS) and at rest by the provider; they are **not end-to-end encrypted**. Safety and privacy tools (block, report, appeals to a different moderator, data export, account deletion) are never paywalled. Details: `docs/product/prd.md`, `docs/strategy/product-strategy.md`.

## 2. Who it is for

Segment hypotheses (`product-strategy.md` §3), none tested with users yet: **newcomers** to a German city, **students**, **professionals** including second-generation Afro-Germans, **organisers** (associations, churches and faith groups, student groups, promoters), **small Afro-owned businesses**, and **allies**. The job to be done: *trusted, local, current discovery of people, places and events* (`market-research.md` §7).

## 3. Why this, why now (evidence and its limits)

- **A large and growing population in Germany.** About **1.14 million** people in Germany have an African immigration history (2024; BAMF Migrationsbericht 2024, Kap. 7). African nationals rose from **570,115 (2018) to 822,085 (31.12.2025)**, +44% (Destatis, Ausländerzentralregister) (`market-research.md` §0, §1.1).
- **Newcomers without networks.** About **49,000** African students are in Germany (Wissenschaft weltoffen kompakt 2025; the year is not confirmed) (`market-research.md` §4).
- **Community life is scattered.** The real competitor is "WhatsApp + Facebook groups + Instagram + word of mouth" (`competitor-analysis.md` §1). Research on Kenyan diaspora WhatsApp groups in the UK describes them as "civic infrastructures" that also suffer from misinformation and power dynamics (Anabwani, Cardiff University, 2026; `market-research.md` §5.2).
- **Market size, all ESTIMATES** (`market-research.md` §8): core TAM about **6.0 million adults** in the 14 countries covered; SAM in DE + NL + BE + FR about **1.78 million** smartphone users aged 18–45; a realistic five-year SOM of about **80–102k registered users (30–45k MAU)**, based on penetration rates that are hypotheses.
- **Limits.** The revenue pool at that scale is small, about **€0.4–1.0 million a year** (ESTIMATE, `market-research.md` §8.5). Germany is a mid-sized, fast-growing, under-served market, not the largest one (France and the UK are bigger, `market-research.md` §0). Desk research only: no interviews or surveys have been done.

## 4. What exists today

| Area | State | Evidence |
|---|---|---|
| **Backend** (Lovable Cloud = managed Supabase) | **Built and tested.** 37 tables, row-level security on all, 102 policies, server-side rate limits, consent checks, moderation with statements of reasons and appeals, GDPR export and deletion. Authorization suite: **44/44** locally and **on the live cloud database** (full run 2026-12-12); CI runs it on every schema change. | `supabase/`, `docs/tech/database-schema.md`, `docs/qa/rls-cloud-run.md` |
| **Web app / PWA** (Lovable) | **Built and browser-tested.** All MVP areas wired to the backend (feed, communities, events, map, messages, notifications, Admin Center, account deletion); 12 end-to-end journeys passed with test accounts against the live backend. **Not published.** | `docs/qa/testing-report.md`, `docs/tech/deployment.md` |
| **Android** | **Test build made, not run on a phone.** Debug APK, unsigned release APK and AAB built from the finished web app and checked statically. No device test yet; release signing and Google Play need the owner. Nothing on Google Play. | `app/`, `docs/tech/android-build.md` §7.2 |
| **Security and trust & safety** | Internal design and code review with fixes (not a penetration test); trust and safety playbook (draft). | `docs/trust-safety/` |
| **Legal** | Compliance assessment and 12 legal drafts. **Drafts only: not legal advice, not reviewed by a lawyer.** | `docs/legal/` |
| **Brand** | Name "Hodi" (preliminary screening only, **not trademark clearance**), "Doorway" visual identity, logo mark and app assets. | `docs/brand/` |
| **Business** | Financial model (1k–1M users), monetisation, funding landscape, growth and EU expansion plans, roadmap, pitch deck text. | `docs/business/`, `docs/growth/`, `docs/launch/roadmap.md` |
| **People, money, traction** | **None:** no users, no revenue, no team beyond the owner, no partners, no investors. | — |

## 5. Key risks

| Risk | Why it matters | Mitigation in place or planned |
|---|---|---|
| **Cold start against WhatsApp and Facebook** | They already hold the community graph; organisers may not maintain events in a second place | City-by-city launch led by organisers and events, interoperating with WhatsApp rather than replacing it (`product-strategy.md` §1, `growth-strategy.md`) |
| **Small revenue pool** | On realistic assumptions Germany-only Hodi is not a venture-scale business (`financial-model.md` §11) | Run lean as a media-company asset; validate in a Berlin pilot; no data sales, no ethnicity-based ads |
| **Legal and regulatory** | Operator identity unverified; Art. 9 GDPR exposure (heritage, faith); DSA duties; possible NI-ICS classification of messaging; DPIA and DPO required | Privacy-by-design backend; drafts and an assessment ready for a lawyer (`compliance-assessment.md` §14) |
| **One-person operation** | Build, moderation, legal and partnerships rest on the owner | Second reviewer before beta; external help costed in the financial model (`roadmap.md` §6) |
| **Name and cultural fit** | Trademark ("HoDi HoDi", France) and appropriation perception unchecked | Attorney search and community test gate V1 before any announcement; fallback names (`naming-study.md` §10) |
| **Security not externally tested** | Only an internal review; no penetration test yet | Release blockers B1–B21 (`security-review.md` §7); pen test before public launch |
| **Single provider** | Backend, hosting and web code depend on Lovable / Lovable Cloud | Schema and tests owned in this repository (standard Postgres) |

## 6. Top owner decisions needed

1. **Operator data and name:** supply the legal entity details for all `[PLACEHOLDERS]` (OB-01). The spelling Butterweich.Media (butterweich.media) was confirmed by the owner on 2026-12-13 (OB-02).
2. **Legal budget:** commission a lawyer admitted in Germany (legal drafts, NI-ICS question, Art. 9 consent design), a DPIA and a DPO (OB-12–OB-14).
3. **Name check, then domain:** approve a trademark attorney search and the community name test; then choose and buy the production domain (OB-20, OB-03).
4. **Lovable Cloud settings:** confirm the EU region and DPA, the auth settings, turn off public Realtime access, enable `pg_cron` and sign off retention periods (OB-07, OB-09–OB-11).
5. **Closed-beta go-ahead:** approve publishing the web app for testers, name two staff accounts (super admins) and a second moderator (OB-22, OB-27).
6. **Accounts when needed:** Google Play developer account and signing key, Firebase (push), Google OAuth, mail provider (OB-08, OB-06, OB-04, OB-05).
7. **Repository visibility:** this GitHub repository is public; making it private is recommended (OB-21).
8. **Funding path:** lean, owner-run plan vs a salaried team (`financial-model.md` §11; `funding-landscape.md`).

## 7. Read next

| Document | What it gives you |
|---|---|
| [`ops/blocker-register.md`](ops/blocker-register.md) | Every open blocker with action owner and next step |
| [`launch/launch-checklist.md`](launch/launch-checklist.md) | Step-by-step list to closed beta, public launch and Play release |
| [`ops/decision-log.md`](ops/decision-log.md) | Decisions D01–D18 and which need sign-off |
| [`ops/execution-log.md`](ops/execution-log.md) | What was done, with status and evidence |
| [`ops/capability-matrix.md`](ops/capability-matrix.md) | Tools used and their limits |
| [`launch/roadmap.md`](launch/roadmap.md) | Now / Next / Later with phase gates |
| [`research/market-research.md`](research/market-research.md), [`research/competitor-analysis.md`](research/competitor-analysis.md) | Evidence base and sources |
| [`business/financial-model.md`](business/financial-model.md), [`business/pitch-deck.md`](business/pitch-deck.md) | Economics and the pitch text |
| [`legal/compliance-assessment.md`](legal/compliance-assessment.md), [`trust-safety/security-review.md`](trust-safety/security-review.md) | Legal and security position |
| [`../README.md`](../README.md) | Repository layout, how to run the tests |
