# Hodi: Product Strategy

| | |
|---|---|
| Status | Draft v0.1, pre-launch. Nothing in this document has been validated with real users yet. |
| Date | 2026-12-11 |
| Operator | Butterweiche Media, Germany (legal entity details: `[OPERATOR_LEGAL_NAME]`, `[OPERATOR_ADDRESS]`, not yet confirmed) |
| Companion documents | `docs/research/market-research.md`, `docs/research/competitor-analysis.md`, `docs/legal/compliance-assessment.md`, `docs/brand/naming-study.md`, `docs/product/prd.md`, `docs/trust-safety/trust-safety-playbook.md`, `docs/launch/roadmap.md` |

> **Read this first.** No user interviews, surveys, usability tests or pilots have been run for Hodi. There are no users, no partners, no revenue and no team beyond the owner. Every statement about user needs is a **hypothesis** built from desk research (sources accessed 2026-12, see the research documents). Evidence labels follow the research documents: **VERIFIED** (source), **ESTIMATE** (method shown), **HYPOTHESIS** (needs validation), **UNVERIFIED** (secondary or background knowledge; re-check before external use).

---

## 1. Summary

Hodi ("May I come in?" in Swahili; the host answers "Karibu", welcome) is a city-first community app for African and African-diaspora communities across Europe, open to everyone who wants to connect with them. It launches in Germany, in English first and German second, as a web app/PWA and an Android app on one shared backend.

The strategic bet, stated as a hypothesis: **the giants already own the existing social graph (WhatsApp, Facebook), but nobody serves the stranger-to-community journey well.** A newcomer in Frankfurt cannot find the WhatsApp group, church, hair salon or Afrobeats night that already exists, and joining most of those spaces means handing out a phone number. Hodi wins if it becomes the trusted, current, local *discovery* layer (communities, events, businesses) with privacy and safety by default, and if it interoperates with WhatsApp instead of trying to replace it.

---

## 2. Problem (hypotheses grounded in desk research)

The research documents describe a "patchwork" of tools (`competitor-analysis.md` §1). We turn that into five problem hypotheses. None has been tested with users.

| # | Problem hypothesis | Evidence that supports it (desk research) | Confidence | How we will test it (§9) |
|---|---|---|---|---|
| **H1** | **Fragmentation.** Community life is scattered across WhatsApp groups and Communities, Facebook Groups, Instagram promoter accounts and ticketing tools (Eventbrite, DICE, Shotgun and others). Nothing is searchable across them, so information about events, shops and practical help gets lost. | WhatsApp groups act as "civic infrastructures" in an African diaspora, but suffer from "misinformation, power dynamics, group norms" (VERIFIED: Anabwani 2026, Cardiff, `market-research.md` §5.2). Facebook, WhatsApp and Viber are core information channels on migration routes (VERIFIED: Mixed Migration Centre). Landscape table of tools per job (`competitor-analysis.md` §1, mostly UNVERIFIED background). | Medium | Interviews (20 per launch city), group census, promoter mapping |
| **H2** | **Phone-number exposure.** Joining a WhatsApp group or messaging an organiser usually means sharing your phone number with strangers. For women, LGBTQ+ people and people with insecure residence status this is a real barrier and a safety risk. | Background knowledge that WhatsApp group membership has historically exposed members' numbers (UNVERIFIED; WhatsApp's privacy features change, re-check before external use). Racism and targeting are documented context (Afrozensus 2020, VERIFIED via Mediendienst Integration; Tales Mag Frankfurt post report, `market-research.md` §7). | Medium (the barrier itself), Low (how much it matters to adoption) | Interviews; concept test of "Send a Hodi" vs "share your number" |
| **H3** | **Events and businesses are hard to find.** Newcomers ask the same "where do I find…" questions city by city (food, hair, church, events) and get sparse, outdated or "Google it" answers. | expat.com "Nigerian Food Market" and "fellow West Indians in NRW" (no visible replies) threads (VERIFIED as observed, `market-research.md` §7). Meetup "Expat Caribbean" topic pages with 0 members (VERIFIED, `competitor-analysis.md` §3.5). Instagram discovery is by hashtag or algorithm, not "what's on near me" (HYPOTHESIS, §3.3). | Medium | Promoter and business mapping per city; interviews; organizer pilot data |
| **H4** | **Newcomer isolation.** Students and other newcomers arrive without networks; student-run African communities exist but are fragile. | About 49k African students in Germany (VERIFIED, DAAD / Wissenschaft weltoffen, `market-research.md` §4). HNE Eberswalde African student community "remained inactive" before being revived (VERIFIED, DAAD community blog). expat.com "I want to make new friends" (VERIFIED as observed). Nairaland "Nigerian Students in Germany… how do you survive" thread with 500k+ views (VERIFIED as reported). | Medium | Interviews with students and newcomers; onboarding funnel in closed beta |
| **H5** | **Safety and dignity are not designed in elsewhere.** Generic platforms do not offer moderation that understands the community; racist raids, scams and harassment are part of the context. | Racism as documented context (Afrozensus; Frankfurt post report). Scams and spam in open groups (HYPOTHESIS, `competitor-analysis.md` §3.2). | Low to medium | Interviews; trust & safety co-design sessions with community organisations |

**Job to be done (from `market-research.md` §7):** *trusted, local, current discovery of people, places and events.*

**What we do not know yet** (and must not claim): how many people feel these problems strongly enough to install another app; whether organisers will maintain events in a second place; whether North African communities see themselves in an "African diaspora" product (`market-research.md` §8.2 hypothesis); whether the name works across language communities (`naming-study.md` §10).

---

## 3. Target segments and jobs-to-be-done

All segments are **assumptions** to be validated. Sizes come from `market-research.md` and are order-of-magnitude only.

| Segment | Who (assumption) | Main job-to-be-done ("When…, I want to…, so I can…") | What Hodi offers in the MVP | Evidence pointer |
|---|---|---|---|---|
| **Newcomers** | People who moved to a German city in the last ~2 years: skilled workers, families, people seeking protection, trainees. English, French, Tigrinya, Somali, Arabic or German speakers. | When I arrive in a new city, I want to find people from my background, a church or mosque, food and a hair salon, so I can feel at home without depending on luck. | City onboarding, local feed, communities by city and category (`newcomers`, `country`, `faith`, `language`…), events calendar, business directory, map. No phone number needed. | `market-research.md` §3, §7; African nationals in DE 822,085 (VERIFIED, Destatis 31.12.2025) |
| **Students** | International and second-generation students at universities in launch cities. | When I start at a university, I want to find the African student association and parties and meet people, so I can build a network quickly. | `university` and `students` categories, community chats, events with RSVP, message requests. | ~49k African students in DE (VERIFIED); HS Fulda African Community (VERIFIED) |
| **Professionals** | Working adults, including second-generation Afro-Germans (85% of Afrozensus respondents hold German citizenship, VERIFIED). | When I want a professional network or a social life beyond my workplace, I want to meet Afro-European professionals in my city, so I can find mentors, friends and opportunities. | `professional` communities, events, profiles with languages and interests, follows. | `market-research.md` §5.1 |
| **Organizers** | Associations (hometown, country, student), churches and faith groups, cultural organisations, party promoters. | When I run a community or event, I want to reach new people beyond my existing WhatsApp group and manage members and RSVPs, so I can grow without extra admin. | Communities with roles (owner/admin/moderator/member), approval and invites, hidden communities, pinned posts, community chat, events with capacity, RSVP and attendee privacy, `.ics` export. | `market-research.md` §6 (organisation types); cold-start playbook §9 (HYPOTHESIS) |
| **Small business owners** | Afro shops, salons and barbers, restaurants, photographers, DJs, professional services. | When I run a small business, I want people in my community to find me, so I can get customers without paying for generic ads. | Business directory with staff review before publication, map pins, search. Paid "Sponsored" placement is a later idea, not in the MVP. | `market-research.md` §6; UK directory ecosystem (UNVERIFIED, `competitor-analysis.md` §3.15) |
| **Allies** | Friends, partners, colleagues and people interested in African and Afro-diasporic culture. | When I want to take part in Afro-European culture respectfully, I want to find public events and communities that welcome me, so I can join in without intruding. | Open sign-up; no ethnicity gate; public communities and events. Community rules set by organisers. | `compliance-assessment.md` §3.2 rule 5 (neutral positioning); SOM includes ~15% allies (HYPOTHESIS, `market-research.md` §8.4) |

**Cross-cutting needs (hypotheses):** multiple origins and languages inside one city (Eritrean and Somali communities differ from Nigerian, Ghanaian and Cameroonian ones, `market-research.md` §3); second-generation Afro-Europeans who are not "expats" (`competitor-analysis.md` §5.6); and people who need privacy (faith groups, LGBTQ+ people, people with insecure residence status).

---

## 4. Positioning

**Positioning statement (draft, to be tested):**

> For **people of African heritage and their friends in European cities**, especially those who are new to a city, who **cannot find their people, events and businesses because community life is scattered across private WhatsApp groups, Facebook groups and Instagram accounts**, **Hodi** is a **city-first community app** that **makes local communities, events and Afro-owned businesses easy to discover and join without sharing your phone number**. Unlike **WhatsApp and Facebook groups**, Hodi is built for being found by newcomers and keeps you safe by default. Unlike **Meetup or InterNations**, it is made for African and Afro-diasporic cultures and lets community groups organise without an expat framing.

**Tagline:** "Say Hodi. Find your people." (DE: "Sag Hodi. Finde deine Leute.")

**Product vocabulary:** a cold message request is "Send a Hodi"; accepting it is "Karibu" (`naming-study.md` §9.1). The ritual is the privacy feature: you knock, the other person decides whether to let you in.

---

## 5. Differentiation by competitor category

Competitor facts are from `competitor-analysis.md` (most are UNVERIFIED background and need the store sweep in §8 of that document). Our differentiation claims are hypotheses.

| Category | Examples | What they do well | Where they fall short for this job (hypothesis) | How Hodi differs |
|---|---|---|---|---|
| Messaging (the de-facto incumbent) | WhatsApp groups and Communities, Telegram | Ubiquity, trust, end-to-end encryption, no new download | No discovery beyond existing contacts; information overload; nothing persists or is searchable across groups; phone-number exposure (H2) | A discovery layer (city, community, event, business) for people not yet in the group. **Interoperate, don't replace:** one-tap share of events and communities to WhatsApp. Hodi does **not** claim end-to-end encryption. |
| Generic social networks | Facebook Groups, Instagram, TikTok | Reach, existing diaspora groups, creator content | Algorithmic feeds bury local events; scams in open groups; no city or community structure on Instagram/TikTok | Curation by city and origin; chronological local feed; verified organisers and communities (admin-set badge); GDPR Art. 9-aware handling of heritage data |
| Interest-group events and ticketing | Meetup; Eventbrite, DICE, Shotgun, Fatsoma, Skiddle | Strong RSVP mechanics, ticketing, SEO | Generic identity; organiser fees (Meetup prices not verified); no cultural context; diaspora events scattered across tools | One trusted calendar per city across organisers; free core organizer tools; links out to existing ticket pages (`ticket_url`). Native ticketing is **not** in the MVP. |
| Expat networks and forums | InterNations, expat.com, Nairaland | Practical Q&A, DACH events (InterNations) | "Expat" framing does not fit citizens and second-generation; single-nationality (Nairaland); empty rooms for small communities (expat.com) | Identity and culture rather than "expat"; multi-origin with origin sub-communities; local density by launching city by city |
| Friend-finding | Bumble BFF, Timeleft | Low-pressure meeting of strangers | Random or swipe matching ignores cultural affinity; paid-social pressure (Bumble paying users −15.1% in Q3 2026, VERIFIED) | Community- and event-first friendship, no swiping, no dating features |
| Local networks | Nextdoor | Verified neighbourhoods, local ads | Postcode, not identity; fragile engagement (WAU −5% YoY Q4 2025, VERIFIED) | Community defined by culture and city; events as the reason to return |
| Diaspora-specific players | Xpat Inc., Little Africa (Paris), UK Black-business directories, diaspora dating apps | Closest stated propositions; proof that culture-led curation works | Global and English-centric (Xpat Inc., HYPOTHESIS); single city (Little Africa); UK-only (directories); dating focus | Local European cities, multilingual, community + events + businesses in one app, no dating. Little Africa is a potential partner, not a target (`competitor-analysis.md` §3.12). |

**What is not a moat:** identity alone (early ethnic networks lost relevance once general networks matched features, `competitor-analysis.md` §7). The defensible part, if any, is **local density of organisers and events** plus **trust**.

---

## 6. Product principles

Each principle names what the backend already enforces (file references are to `supabase/schema/`) and what is still a requirement for the frontend or a later phase.

| # | Principle | What it means | Enforced today (backend) | Still to do |
|---|---|---|---|---|
| P1 | **Privacy by default** | Collect the minimum; private defaults; nothing sensitive is ever required. | Profiles default to `members` visibility; heritage tags live in a separate table, need an explicit consent record and default to `private` (`003_triggers.sql` `check_heritage_consent`, `001_core.sql` `profile_heritage`). Withdrawal deletes them. `last_active_at` is owner-only. Users never appear on the map (`005_rpc.sql` `get_map_items`). City member counts under 10 are shown as 0 (`get_city_activity`). | Server-side EXIF stripping; event address visible to attendees only (planned); retention jobs (`compliance-assessment.md` §3.6). |
| P2 | **No phone numbers** | Users never need to give a phone number, to us or to each other. | There is no phone column for users. Cold DMs are message requests ("Send a Hodi") that the recipient accepts ("Karibu"), with at most 3 messages before acceptance (`003_triggers.sql` `before_message`). | Business listings have an optional public business phone field; guidance must tell sole traders not to list a private number. |
| P3 | **Community-led** | Organisers run their communities; Hodi provides tools and a safety net. | Community roles owner > admin > moderator > member with an enforced hierarchy (`005_rpc.sql` `manage_community_member`); approval, invites, bans, pinned posts, community events by community moderators. | Organizer guidelines (trust & safety playbook §14); soft-removal with reasons for community moderators (moderation tooling v2). |
| P4 | **Safety first** | Safety features are never paywalled; humans make consequential moderation decisions. | Block and report on every content type; rate limits; link blocklist; account restrictions with statements of reasons; appeals reviewed by a different moderator; no automated moderation decisions (`moderation_actions.automated` is always `false`; `ai_triage` flag off). | Fix the open findings in `docs/trust-safety/security-review.md` §6 before public launch. |
| P5 | **Inclusive of all African regions and Afro-Caribbean / Afro-European identities** | One home for many origins, languages and generations; no flag, safari or "tribal" clichés. | Community categories include `country`, `culture`, `language`, `faith`, `newcomers`; heritage tags are free-text and optional. | Origin and language sub-communities seeded per city; FR and community-language content tags later. |
| P6 | **Not ethnicity-gated** | Anyone can join; nobody is asked to prove or declare origin. | Sign-up asks only email, password, username and display name; no ethnicity, nationality, residence-status or religion field is required anywhere. | Copy and onboarding must keep the "open to everyone" framing (`compliance-assessment.md` §3.2 rule 5). |
| P7 | **Honest product** | No fake users, counts, testimonials or claims. | Demo content is flagged `is_demo`, fictional, labelled "(demo)" / "Sample:", and removed with `purge_demo_data()` before launch. | UI never shows demo data as real; never claim end-to-end encryption. |

---

## 7. MVP scope and explicit non-goals

### 7.1 In scope for the MVP

Backend status reflects `supabase/schema/` as of 2026-12-11. Frontend screens are being built in Lovable.

| Area | MVP capability (summary; details in `docs/product/prd.md`) | Backend status |
|---|---|---|
| Auth and onboarding | Email/password, optional Google; 18+ self-declaration; Terms and Privacy consent recorded with versions; city and interests | Implemented (18+ and Terms are recorded by the client; see PRD §6.1) |
| Profiles | Username, display name, bio, avatar/cover, city (72 European cities), languages, interests, public/members visibility; optional consent-gated heritage tags | Implemented |
| Feed and posts | Following / local / discover / community / profile tabs; images, threaded comments, 6 reactions, save, share; reverse-chronological | Implemented |
| Communities | Public, private (approval), hidden (invite-only); roles; invites; pinned posts; rules; auto community chat; hide-my-membership | Implemented |
| Messaging | 1:1 DMs with message requests, community chats, image attachments, read receipts and typing (opt-out), unsend, mute, leave | Implemented, including group chats (the type error found in security review F-01 and the invitation-safety gap F-02 were fixed on 2026-12-11, tests T31). |
| Events | In-person/online/hybrid, categories, capacity, RSVP going/interested, attendee-list visibility, cancellation, comments, `.ics`, calendar view | Implemented (calendar and `.ics` are client-side) |
| Map | Cities, communities (city centroid + offset), events, approved businesses; never users | Implemented |
| Business directory | Submit → staff review → approved; verified/featured set by staff | Implemented |
| Notifications | In-app realtime; push via FCM | In-app implemented; **push blocked** until the owner's Firebase project exists |
| Search | People (discoverable only), communities, events, businesses | Implemented (signed-in only) |
| Settings and privacy | DM policy, receipts, typing, discoverability, event attendance visibility, notification preferences, data export, account deletion | Implemented |
| Safety | Block, report (8 target types), rate limits, link blocklist, restrictions, statements of reasons, appeals | Implemented, with open findings |
| Admin Center | Reports, appeals, users, roles, communities, events, businesses, announcements, feature flags, feedback, audit log, stats | Backend RPCs implemented; UI in Lovable |

### 7.2 Explicit non-goals for the MVP

| Non-goal | Why | Where it is enforced or tracked |
|---|---|---|
| **No stories** | Moderation load and ephemeral-content risk; not core to discovery | Feature flag `stories` = off |
| **No ticketing or payments** | Needs a payment provider, legal review (consumer law, Play Billing) and fraud controls | Flag `ticketing` = off; events link to external `ticket_url` (https only) |
| **No dating features** | Romance-scam risk, moderation cost, reputational fit (`competitor-analysis.md` §3.16) | Product decision; no matching or swiping features |
| **No iOS app at MVP** | Small team; web/PWA covers iPhone users | Roadmap "Later" |
| **No UK availability at launch** | UK Online Safety Act requires highly effective age assurance or children's codes (`compliance-assessment.md` §7.2) | Flag `uk_availability` = off |
| No end-to-end encryption | Conflicts with report-based moderation design; must never be claimed | `compliance-assessment.md` §6.4 |
| No location tracking, "people near me" or user pins | Art. 9 + location is high risk; DSK DPIA location item | `get_map_items` never returns users; no Android location permission |
| No personalised / algorithmic feed ranking | Lawful-basis question (L5) and DSA Art. 27 transparency; chronological is simpler and honest | `get_feed` orders by time only |
| No automated moderation decisions, no AI triage at launch | GDPR Art. 22, AI Act, DPIA | `ai_triage` = off; `automated` always false |
| No scanning of private messages | Possible NI-ICS classification and § 3 TDDDG (`compliance-assessment.md` §6.4) | Staff have no read path to messages |
| No ads, no political ads, no paid placements sold at MVP | DSA Art. 26 duties, Art. 9 targeting ban | Featured flag exists but any paid use must be labelled "Sponsored" / "Anzeige" |
| No video or audio uploads | Moderation and storage cost | Buckets accept images (JPEG, PNG, WebP, GIF) only |
| No web report form for non-users at MVP alpha | Needed for DSA Art. 16 before **public** launch | Release blocker in roadmap "Next" |

---

## 8. North-star metric and input metrics (proposals)

These are **proposals**. No baseline exists. Measurement must follow the privacy rules in PRD §7 (consent-gated product analytics; operational aggregates only from existing tables; no special-category data in any metric).

**North-star metric (proposal): Weekly Connected Members (WCM).** The number of distinct members who, in a 7-day window, made at least one *reciprocal or real-world* connection:

- RSVP'd "going" to an upcoming event, **or**
- sent a Hodi that was accepted, or accepted one (Karibu), **or**
- posted or commented inside a community they belong to.

Why: it rewards discovery that turns into belonging (the job-to-be-done), not scrolling time. It can be computed as an aggregate from existing tables (`event_attendees`, `conversation_participants`, `posts`, `comments`) without tracking content.

**Input metrics (proposals):**

| Driver | Metric | Note |
|---|---|---|
| Supply | Upcoming public events per launch city per week; communities with ≥1 post per week per city; approved businesses per city | Organizer pilots drive this |
| Activation | Share of new sign-ups who, within 7 days, set a city **and** join ≥1 community **and** follow, RSVP or send a Hodi | Onboarding quality |
| Connection | Hodi acceptance rate (accepted / sent requests); RSVP rate per event view | Ritual health; very low acceptance can indicate spam |
| Retention | Week-1 and week-4 retention of activated members; WCM / MAU | Market research pilot target: more than 15% of reached users become weekly actives (HYPOTHESIS, `market-research.md` §8.4) |
| Organizer health | Organizers with ≥1 event or post in the last 14 days | Cold-start risk indicator |

**Guardrail metrics (must not get worse while growing):** reports per 1,000 weekly actives; share of reports resolved within target time; blocks per 1,000 accepted Hodis; appeal reversal rate; share of message requests declined or blocked; account deletions per week with reason (optional survey).

**Never optimise for:** time spent, number of notifications sent, or any metric derived from heritage tags, faith or country community membership.

---

## 9. Validation plan (all future activities)

Nothing below has been done. Each item has a gate; the product does not go to public launch while a gate is red.

| # | Activity | Method (planned) | Gate / pass criterion (proposal) | Timing (indicative) |
|---|---|---|---|---|
| V1 | **Name and community testing gate** | Native-speaker checks (Swahili, Italian, Spanish, Portuguese; West African languages; Lingala, Amharic, Somali, Tigrinya, Arabic) and concept tests with 5–8 target users per country (DE, FR, BE, NL) comparing Hodi, Lisanga and Teranga (`naming-study.md` §10 step 3); attorney trademark search incl. "HoDi HoDi" (France) | No offensive or mocking reading found in target communities; no blocking trademark conflict; perceived cultural appropriation risk acceptable to an advisory group | Before any public announcement |
| V2 | **Problem interviews** | 20 interviews per launch city (Berlin, Frankfurt): newcomers, students, second-generation Afro-Germans, organizers, business owners (`competitor-analysis.md` §8.7) | At least H1, H3 and H4 confirmed by a majority of interviewees in ≥2 segments; H2 importance understood | Before closed beta |
| V3 | **Desk validation backlog** | Store sweep (DE/UK/FR/NL), promoter and ticketing map (top 30 promoters per city), Facebook/WhatsApp group census, Reddit sweep, Destatis AZR city extracts (`market-research.md` §10, `competitor-analysis.md` §8) | Competitor facts re-labelled VERIFIED or dropped | Before closed beta |
| V4 | **Usability tests of core flows** | 5–8 participants per round: onboarding, "Send a Hodi" / "Karibu", RSVP, report and block, privacy settings, heritage consent | Task success ≥80% without help on each flow; no participant misunderstands what is public | Alpha |
| V5 | **Accessibility testing** | Screen reader (TalkBack, NVDA/VoiceOver on web), keyboard-only, 200% zoom, colour-contrast audit | WCAG 2.1 AA checklist in PRD §8 passes | Alpha → beta |
| V6 | **Organizer pilots in 2 cities** | Closed beta in **Berlin** and **Frankfurt/Rhine-Main**; recruit organizers (cold-start playbook suggests 20–30 per city, HYPOTHESIS); invite waves | Per city: ≥10 active organizers, ≥8 upcoming public events per week, and >15% of reached users weekly active after 90 days (`market-research.md` §8.4) | Closed beta |
| V7 | **Safety co-design** | Sessions with community organisations on harm scenarios (scams, doxxing of immigration status, racist brigading) | Playbook updated; no unmitigated P0 harm scenario | Before closed beta |
| V8 | **Willingness to pay (later)** | Organizer tools and featured listings concept tests | Not a launch gate | After public launch |

Research ethics: informed consent, no recording without consent, data minimisation, no questions about residence status, incentives paid fairly, and participants' data handled under the privacy notice.

---

## 10. Risks and mitigations

| Risk | Likelihood / impact (assessment) | Mitigation |
|---|---|---|
| **Cold start / empty rooms** (expat.com evidence) | High / High | Launch city by city (Berlin, then Frankfurt); recruit organizers before opening; lead with events and businesses rather than the feed; seed editorial and event content from the media company; never fake activity |
| **WhatsApp/Facebook network effects** | Very high / High | Do not compete on chat; win the stranger-to-community journey; one-tap sharing to WhatsApp |
| **Trust & safety incident** (racist raid, scam wave, doxxing) | Medium / Very high | Rate limits, message requests, blocks, link blocklist, verified organizers, invite waves, human moderation with SLAs, incident runbooks (trust & safety playbook) |
| **Moderation capacity** (only the owner today) | High / High | A second trained reviewer before public launch (appeal independence, holiday cover); staffing model by DAU; volunteer community moderators for their own communities only |
| **Regulatory** (GDPR Art. 9, DSA, possible NI-ICS classification, Play policies, UK OSA) | Medium / High | Launch blockers in `compliance-assessment.md` §14; DPIA and DPO before launch; legal review L1–L20 |
| **Security findings** (see `docs/trust-safety/security-review.md` §6) | Known / Medium–High | Fix release-blocking findings before closed beta; penetration test before public launch |
| **Name and cultural fit** (appropriation perception, Italian "odi", trademark "HoDi HoDi") | Medium / High | Validation gate V1; advisory board; fallback names ready |
| **Small revenue pool** (€0.4–1.0m/yr at SOM, ESTIMATE) | High / Medium | Treat Hodi as a media-company asset; low cost base; diversified, non-intrusive monetisation; never sell personal data or target ads by special-category data |
| **Fragmentation** (language, origin, religion, generation) | Medium / Medium | Origin and language communities inside the city layer; EN + DE at launch, FR next |
| **Gatekeeper sensitivity** (empowerment organisations wary of commercial platforms) | Medium / Medium | Partnership charter, free tier for non-profits, transparent data use, community advisory board |
| **Platform dependencies** (Lovable Cloud/Supabase, Firebase, OpenFreeMap) | Medium / Medium | EU region and DPAs confirmed; schema kept in this repo as source of truth; tile provider fallback |
| **Operator identity unknown** (`[OPERATOR_LEGAL_NAME]`, Impressum fields) | Certain until supplied / Launch-blocking | Owner supplies register data; tracked as launch blocker |

---

## 11. Decisions log (strategy level)

| Date | Decision | Rationale |
|---|---|---|
| 2026-12-11 | Germany first (Berlin → Rhine-Main → Hamburg → NRW → Munich), architecture pan-European | `market-research.md` §9 |
| 2026-12-11 | English first, German second | Mixed-origin audience; many newcomers are not yet German-speaking (HYPOTHESIS, `market-research.md` §5.1). The market-research cold-start playbook and the competitor analysis had suggested DE/EN/FR at launch; both now point to this decision. FR is deferred to the next phase. |
| 2026-12-11 | No dating, no stories, no ticketing, no UK at launch | §7.2 |
| 2026-12-11 | Brand "Doorway" direction, name "Hodi" (pending validation gate V1) | `naming-study.md` §10 |
