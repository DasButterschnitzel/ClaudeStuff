# Hodi: Growth Strategy (Germany first)

**Operator:** Butterweiche Media ([OPERATOR_LEGAL_NAME])
**Prepared:** 2026-12-11

> **Status, honestly:**
> - Hodi has **no users, no partners, no ambassadors, no team beyond the owner and no investors**.
> - Every number in this document is either sourced from the research docs or a **GOAL / ASSUMPTION** that is labelled as such.
> - Organisations named in section 7 are **targets to approach**. **No partnership, endorsement or contact exists.**

**Related documents:**

- [`../research/market-research.md`](../research/market-research.md): evidence and launch cities
- [`../research/competitor-analysis.md`](../research/competitor-analysis.md): white space and lessons
- [`../business/financial-model.md`](../business/financial-model.md): the CAC and growth-spend assumptions
- [`eu-expansion.md`](eu-expansion.md): the next markets

---

## 1. Strategy in one paragraph

Hodi grows **city by city** and **organiser first**. The research shows people already gather in churches, mosques, hometown and student associations, Afro shops and salons, and at promoters' events. What newcomers lack is a way to **find** them. The forum evidence shows this repeatedly: "where do I find African food, a church, friends in this city?", with sparse or "Google it" answers (market-research §7).

So Hodi recruits the people who already convene communities and gives them free tools for events and communities. Their existing members then join to follow those events. Newcomers find all of it through the city feed, the map and the directory.

Density per city matters more than national reach. Empty rooms kill community products (competitor analysis §3.14 and §7).

**Why organic matters economically.** In the financial model, a user acquired through paid or field channels costs about **€19.50 per active user**. The realistic lifetime contribution is only about **€2.70** (`financial-model.md` §7; both figures are assumptions). Hodi can only grow sustainably if most sign-ups arrive **through organisers, invite codes and content**, not through bought acquisition.

---

## 2. Rules: what we will never do

These are binding. Breaking them damages trust, may break the law, and makes every metric worthless.

- **No spam.**
  - No unsolicited bulk emails, SMS or DMs.
  - No mass cold messages on WhatsApp, Instagram, Facebook groups or LinkedIn.
  - No posting promotional links into other people's groups without the admin's permission.
  - Email marketing only with double opt-in (§ 7 UWG).
- **No contact scraping.**
  - No address-book upload or "find friends from contacts".
  - No scraping of Facebook/WhatsApp group member lists, Instagram followers, event attendee lists or public directories.
  - No buying of contact lists.
- **No fake accounts or fake activity.**
  - No sock puppets, bots, purchased accounts or staff posing as ordinary members.
  - The 8 fictional "(demo)" personas, their communities, events, posts and "Sample:" businesses exist for development only. **They must be purged before launch** (`select public.purge_demo_data();`).
  - Seed content after launch is real content, published under a clearly identified **Hodi / Butterweiche Media team account** or by real organisers.
- **No fake social proof.**
  - No invented user counts, testimonials, reviews, quotes, partner logos or "as seen in" badges.
  - No inflated download numbers.
  - Public member counts follow the k-anonymity rule (k = 10) and show real numbers only.
- **No paid-per-sign-up incentives.**
  - Ambassadors get a fixed stipend, never a bounty per account.
  - Referrals earn recognition, not cash.
  - This removes the incentive to create fake or low-quality accounts.
- **No targeting by ethnicity or other special-category data** in any paid promotion. Interest and contextual targeting only (DSA Art. 26(3), GDPR Art. 9).
- **No undisclosed promotion.** Ambassadors, creators and partners disclose their relationship with Hodi (§ 5a(4) UWG, § 6 DDG).
- **No dark patterns** in onboarding or invites: no pre-ticked boxes, no confirm-shaming, no forced invites to unlock features.

---

## 3. Pre-launch groundwork (before the first 100)

| Task | Output | Source of the task |
|---|---|---|
| Fix launch blockers: operator identity and Impressum, DPIA, DPO, T&C, DSA processes, Play requirements | Legally launchable product | compliance-assessment §14 |
| Map organisers in Berlin: student associations, churches and mosques, hometown associations, promoters, Afro businesses, Afro-German initiatives | A list of ~50 organisations per launch city, with public contact routes only | market-research §10, item 6 |
| 20 user interviews in Berlin: students, newcomers, second-generation Afro-Germans, organisers, business owners | Validated or rejected white-space hypotheses; pricing signals | competitor analysis §8, item 7 |
| Promoter and ticketing map: top 30 Afro event promoters in Berlin and their ticketing tools | Organiser pipeline; ticketing fit | competitor analysis §8, item 4 |
| Waitlist on the website (email, double opt-in, consent records) | A list of people who asked to be told about the launch | § 7 UWG |
| Purge demo data; publish Community Guidelines, Child Safety Standards and the moderation policy | Trust baseline | project facts; Play policy |

---

## 4. First 100 users: Berlin, hand-built

**Goal (GOAL, not a forecast):** 100 real registered users, of whom **at least 20 are organisers**, by the end of week 6 of the Berlin pilot.

- **Founding organisers (target: 20–30 in Berlin).** Approach organisers one by one, in person or through their public contact channels:
  - Explain the product and its privacy stance.
  - Offer free tools.
  - Onboard them personally ("concierge onboarding"): set up their community, create their next real event, show them the moderation tools.
  - The market-research cold-start playbook also suggests 20–30 organisers per city (§9).
- **Lead with events and places, not a feed.** At launch the city view should show **real upcoming events** created by real organisers and **real businesses** that agreed to be listed. Hodi never copies someone's event or business without permission.
- **Founding-member invite codes.**
  - Each founding organiser gets community invite codes (`community_invites`, with expiry and maximum uses) to bring their own members.
  - New members join that organiser's community directly, which solves the empty-room problem from the first minute.
- **Weekly "what's on in Berlin" post** from the Hodi team account. It aggregates **only** events that organisers published on Hodi or explicitly asked to include.
- **Owner-led safety.** The owner moderates personally at this size. Reports are answered within the internal SLA targets (24 h for clearly illegal content, 7 days otherwise; compliance-assessment §4).
- **Learn.** Talk to every early user. Record why people come back, or don't.

**Pilot health metrics (all are GOALS):**

| Metric | Goal |
|---|---|
| Organisers who publish at least 1 event per month | ≥ 60% of onboarded organisers |
| Members joining via an organiser's invite | ≥ 50% of sign-ups |
| Week-4 retention (weekly active) of sign-ups | ≥ 25% |
| Reports handled within internal SLA | ≥ 95% |

---

## 5. First 1,000 users: Berlin + Rhine-Main

**Goal (GOAL):** 1,000 registered users across Berlin and Rhine-Main (Frankfurt, Offenbach, Wiesbaden, Darmstadt, Mainz). Rhine-Main is the second city in the market-research ranking (§9). It has 18,975 Eritrean and 22,220 Moroccan nationals in Hessen on 31 Dec 2025 (VERIFIED in market-research §2), and several universities.

| Lever | How | Cost basis (model ASSUMPTION) |
|---|---|---|
| **Organiser-first expansion** | Repeat the Berlin playbook in Rhine-Main: 20–30 founding organisers, concierge onboarding | Owner time + city launch budget (€5,000 per city) |
| **Campus** | Partner with African and international **student associations**, if they agree, for semester-start activities: info stands at intro weeks, "new in Frankfurt" meet-ups, a student community per university. About 49,000 African students live in Germany (VERIFIED, market-research §4); they arrive without networks and look for community, food, churches and housing. | €250 per activation; 40 sign-ups (assumption) → €6.25 per sign-up |
| **Events** | Co-host small community events **with** organisers: newcomer brunches, a business-directory launch evening, a creators' meet-up. Event pages live on Hodi; people RSVP there. | €400 per event; 30 sign-ups (assumption) → €13.33 per sign-up |
| **Ambassador programme (pilot)** | 5 ambassadors per city (section 6) | €150 per ambassador per month fixed (assumption) |
| **Business directory seeding** | Visit Afro shops, salons and restaurants. List them **only with the owner's consent**, through the submission flow with staff review. First 3 months of "featured" are free for founding businesses (no fake "Sponsored" labels: during the trial they are simply listed). | Owner/ambassador time |
| **Referral invite codes** | Every member can invite friends with a personal invite link (section 8) | €0 cash |
| **Content** | City guides that answer the forum questions directly (section 9) | Media-company editorial time |

**Metrics (all are GOALS):**

| Metric | Goal |
|---|---|
| Registered users | 1,000 |
| Monthly active | ≥ 40% |
| Weekly active / monthly active | ≥ 35% |
| Real events published per city per week | ≥ 10 |
| Approved business listings per city | ≥ 30 |
| Organic share of sign-ups (organiser invites, referrals, direct) | ≥ 70% |

**Pilot decision gate (from market-research §8.4):** continue only if **more than 15% of reached users become weekly actives** in the 90-day Berlin pilot. If the pilot misses the gate, change the product before expanding. Do not buy growth to cover a retention problem.

---

## 6. Community ambassador programme

- **Who:** respected community members (students, organisers, creators, business owners) who already help people find their way in their city.
- **Selection:** application plus interview. Diversity across origin communities, languages, faiths and generations, so the community is not a single "pan-African" monolith (market-research §3).
- **Role:**
  - Onboard organisers and businesses.
  - Host or co-host events.
  - Collect feedback.
  - Act as first-line community moderators in their city communities (with the moderator role, training and escalation paths).
  - **Ambassadors never take account-level sanctions**; those stay with staff (DSA and appeals design).
- **Compensation:** a **fixed monthly stipend** (model ASSUMPTION €150; range €120–200) plus event expenses. **Never paid per sign-up.**
- **Code of conduct:**
  - No spam.
  - No pressure.
  - Disclose the ambassador role when promoting Hodi (§ 5a(4) UWG).
  - Respect privacy: never add people to communities without consent, never share members' data.
  - Follow the Community Guidelines.
- **Training:** safety basics, reporting flows, GDPR basics (no screenshots of private messages, no member lists), de-escalation, and the Art. 9 sensitivity of heritage and faith data.
- **Contract:** a written agreement (freelance or minijob, depending on the arrangement; **legal and tax review**). Data-processing terms where ambassadors handle any personal data.

---

## 7. Partnerships to approach (targets only: none exist)

> The organisations and categories below are **targets for outreach**. **None of them has been contacted, and no partnership, sponsorship, endorsement or agreement exists.** Do not name any of them publicly as a partner unless a written agreement exists.

| Target type | Examples from the research (existence verified only where noted) | What we could offer | Sensitivity |
|---|---|---|---|
| Afro-German self-organisations and empowerment initiatives | Each One Teach One (Berlin), ISD, ADEFRA (verified in a secondary source, market-research §6) | Free tools, a partnership charter, a community advisory board seat | Wary of commercial platforms (competitor analysis §6). Approach with transparency about data and business model; never instrumentalise. |
| Student associations | HS Fulda "African Community" initiative (VERIFIED, market-research §4); African and Nigerian student associations at universities (UNVERIFIED secondary) | Free communities, event tools, campus events | Student groups change every year; plan hand-overs |
| Hometown and country associations | Ghanaian associations in Hamburg (VERIFIED via Hamburg city marketing, market-research §2) | Free community and event tools | Multilingual needs |
| Churches and mosques | African churches in many German cities (UNVERIFIED secondary) | Free event and announcement tools; hidden or private communities; option to hide membership | Faith data is Art. 9 special-category data; privacy defaults matter |
| Afro businesses | Afro shops and salons in Munich and Stuttgart (directory listings); African Quarter in Berlin-Wedding (market-research §2, §6) | Free listing; founding-business trial of featured placement | Consent before listing |
| Event promoters | Afrobeats/Amapiano scene (HYPOTHESIS, unmapped) | Event tools, later low-fee ticketing | Nightlife safety; age 18+ |
| Universities' international offices, Studierendenwerke | Not contacted | Newcomer guides co-branded only with permission | Neutrality rules of public bodies |
| Media and creators | Butterweiche Media's own editorial (synergy); diaspora creators (unmapped) | Content collaborations, labelled where paid | Paid content must be labelled |
| Future sponsors (see monetization-strategy §3.6) | Employers, licensed remittance/fintech, airlines, cultural institutions: categories only | Labelled sponsored programmes with aggregate reporting | Only after real usage data exists |
| Verification needed first | "Zentralrat der afrikanischen Gemeinde in Deutschland": name and status **not verified** (market-research §6) | — | Verify before any outreach |

---

## 8. Referral with invite codes

**What exists today in the backend:**

- `community_invites`: invite codes per community with optional expiry and maximum uses. Joining goes through `join_community_with_invite`. Invite-only communities can only be joined with a code.
- `profiles.referred_by`: a referrer field that can be set once and cannot be changed later. A trigger prevents self-referral.

**What still needs to be built (product requirement):** personal platform-level invite links that set `referred_by` at sign-up, plus an "Invite friends" screen.

**Design rules:**

- **User-initiated only.** Members share their own link through channels they choose. One-tap share to WhatsApp is fine, because the user chooses the recipient. No automatic messages are sent on a user's behalf. No contact upload.
- **Limits:**
  - Codes are rate-limited (e.g. a set number of active personal invites per member per month, to be decided).
  - Community codes support expiry and maximum uses.
  - Suspicious patterns (many accounts from one code in a short time) are reviewed by staff.
- **Rewards are non-monetary:** a "Founding member" or "Door-opener" badge (which members can hide), early access to non-essential features, and recognition in the community. No cash, credits or discounts per invite. This avoids fake-account farming.
- **Accountability:** the referrer relationship is stored for abuse handling. If a referrer's invitees are banned for coordinated abuse, staff can review the referrer. This is covered in the T&C and the privacy notice.
- **Privacy:** the inviter learns only whether the invite was accepted, not what the invitee does afterwards.

---

## 9. Content strategy

**Job to be done:** "trusted, local, current discovery of people, places and events" (market-research §7).

- **City guides (evergreen, SEO-friendly, EN/DE first, FR later):**
  - "New in Frankfurt: African food shops, churches, hair salons and communities"
  - "Your first month in Berlin as an African student"
  - "Where to find Afro hair care in Munich"
  - Each guide links to live Hodi communities, events and directory listings, and is updated monthly.
- **Weekly city digests** of real upcoming events (opt-in email or push, transactional opt-in rules respected).
- **Practical newcomer series**, in the format of the long Nairaland "how do you survive" threads (market-research §7): visa and Anmeldung basics (with links to official sources, not legal advice), housing, jobs, language. These come from the media company's editorial team, with clear sourcing.
- **Spotlights**: an organiser, a business, an initiative. Only with consent, never invented.
- **Language:** English first, German second (as in the product); French for Francophone communities and before entering France. Community-language **tags** (e.g. Tigrinya, Somali, Arabic, Twi, Yoruba) for content discovery later.
- **Voice:** warm, direct, grown-up. Never "exotic", no safari, tribal or flag clichés (brand guidelines).
- **Distribution:** shareable event links that work well in WhatsApp (link previews); Instagram and TikTok posts from the Hodi team account; the media company's channels. All organic, all disclosed.

---

## 10. First 10,000 users: the German city network

**Goal (GOAL):** about 10,000 registered users across the six German launch areas. This sits within the year-2 plan path (4k at the end of year 1, 15k at the end of year 2; financial model, Assumptions §9).

| Step | Cities (market-research §9 order) | Main levers |
|---|---|---|
| Wave 1 | Berlin, Rhine-Main | Organisers, campus, events, ambassadors (sections 4–6) |
| Wave 2 | Hamburg (largest Ghanaian community in the EU, VERIFIED via Hamburg city marketing), NRW cluster (Cologne, Düsseldorf, Bonn, Ruhr, Aachen; hub-and-spoke) | Hometown and church associations, many universities |
| Wave 3 | Munich, Stuttgart | Businesses (higher purchasing power), campus |

**Expansion rule:** open a new city only when the previous one meets its goals:

- ≥ 10 real events per week
- ≥ 30 listings
- ≥ 35% WAU/MAU
- report-handling SLA met

Opening more cities is never a substitute for density.

**What changes at this stage:**

- **Organiser tools and monetisation start** (monetization-strategy §6, phases 2–3).
- **Paid moderation begins at ~5,000 registered users** (model assumption). Community moderators are trained in each city.
- **The ambassador programme scales** to about 5 ambassadors per city.
- **The partnership pipeline** (section 7) moves from first conversations to written agreements, **only if both sides want it**.
- **PR:** the founder story and the product, using real numbers only.

**Metrics (all are GOALS):**

| Metric | Goal |
|---|---|
| Registered users | ~10,000 |
| MAU % of registered | ≥ 40% (model realistic assumption) |
| DAU/MAU | ≥ 20% (model realistic assumption) |
| Organic share of sign-ups | ≥ 70% |
| Active organisers (≥ 1 event per month) | ≥ 300 across cities |
| Events per week (all cities) | ≥ 60 |
| Day-30 retention of new sign-ups (active in week 4) | ≥ 25% |
| Reports handled within SLA | ≥ 95% |
| Appeals overturned (signals moderation quality) | tracked; aim for a low, stable rate |
| Blended paid/field CAC | ≤ €8 per sign-up (model realistic €7.81) |

---

## 11. Measurement without surveillance

- **First-party, aggregated product metrics only.** No third-party analytics or advertising SDKs (current build rule). Store only what is needed, for as long as it is needed, under the retention schedule (compliance-assessment §3.6).
- **Attribution:** invite codes (community codes and personal referral links) and campaign-specific landing URLs for offline channels (campus, events). No fingerprinting and no cross-site tracking.
- **Report honestly:**
  - Registered users, MAU and DAU are defined in writing.
  - Demo and test accounts are excluded.
  - Numbers given to partners or investors are the same numbers used internally.

---

## 12. Budget link to the financial model

| Assumption (realistic) | Value | Where |
|---|---|---|
| City launch budget | €5,000 per city | Assumptions §9b `CITY_COST` |
| Ambassador stipend; sign-ups per ambassador per month | €150; 25 | Assumptions §6 |
| Event cost; sign-ups per event | €400; 30 | Assumptions §6 |
| Campus activation cost; sign-ups | €250; 40 | Assumptions §6 |
| Paid social cost per sign-up (no ethnicity targeting) | €5 | Assumptions §6 |
| Share of sign-ups that cost money | 30% | Assumptions §6 `NONORG` |
| Resulting blended CAC per paid/field sign-up | €7.81 | Unit Economics sheet |
| Acquisition + launch spend in plan year 1 (Germany) | ~€19k | 5-Year Plan, Case A |

All values are assumptions. Replace them with measured pilot costs as soon as possible.
