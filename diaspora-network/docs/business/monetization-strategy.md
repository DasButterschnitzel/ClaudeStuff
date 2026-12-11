# Hodi: Monetization Strategy

**Operator:** Butterweiche Media ([OPERATOR_LEGAL_NAME])
**Prepared:** 2026-12-11
**Status:** Strategy draft. Every price and conversion rate below is a **hypothesis to be validated**. Hodi has **no users, no revenue, no paying customers, no advertisers and no sponsors** today.
**Related:**

- [`financial-model.md`](financial-model.md) and [`hodi-financial-model.xlsx`](hodi-financial-model.xlsx), which hold the numbers
- [`../legal/compliance-assessment.md`](../legal/compliance-assessment.md), which covers the legal constraints

> Legal points below summarise the compliance assessment. They are **not legal advice**. Every revenue stream needs review by a qualified lawyer admitted in Germany before launch.

---

## 1. Principles

1. **People are members, not inventory.** Hodi makes money from **organisers, businesses and sponsors who want to reach a community**, and from **members who choose to support it**. It never makes money from selling or profiling personal data.
2. **Safety and dignity are never paywalled.** Nothing that keeps someone safe, private or in control is ever paid-only (section 2).
3. **Contextual, not behavioural.** Any advertising is targeted only by context: city, the community or event page being viewed, and the category of the listing. It is never targeted by inferred personal traits, and never by ethnicity, origin, religion or any other special-category data.
4. **Everything paid is labelled.** Featured listings, ads and sponsored programmes carry a visible **"Sponsored" / "Anzeige"** label and identify who paid.
5. **Small community organisations stay free.** Churches, mosques, student associations, hometown associations and non-profits get the core community and event tools at no cost. Paid tiers target commercial promoters and businesses. This is in line with the competitor analysis §3.5: organiser fees deter grassroots organisers.
6. **Revenue follows density.** No monetisation during the city pilots. A stream switches on only when there is enough audience that buyers get real value (section 6).

---

## 2. What is never monetised

These stay free for every user, always, and are never degraded to push an upgrade.

| Area | Always free |
|---|---|
| **Safety** | Block (bidirectional), report on every surface (user, post, comment, message, community, event, event comment, business), DSA illegal-content notices, appeals, statement of reasons, reporter notified of outcome, rate limits and abuse protection, message requests ("Send a Hodi" / "Karibu") and DM policy controls |
| **Privacy** | Profile visibility, discoverable toggle, hide community membership, optional heritage tags with separate consent (and their erasure), read-receipt and typing-indicator opt-out, GDPR data export, self-service account deletion |
| **Messaging basics** | 1:1 DMs, group chats, community chats, image attachments, unsend, mute, leave |
| **Community basics** | Joining and creating communities, posting, comments, reactions, events and RSVP, the map, the city feed, the business directory (browsing and submitting a listing) |
| **Accessibility and language** | All accessibility features; all UI languages |

**Also never done:**

- **No sale, rental or "sharing for value" of personal data.** No data brokers, no lookalike audiences, no uploading member lists to ad platforms.
- **No third-party advertising or analytics trackers.** No tracking pixels or SDKs that profile users across sites. This is consistent with the current build rule: no third-party trackers or analytics (`docs/tech/lovable-project-knowledge.md`).
- **No targeting, or audience building, on special-category data.** Heritage tags, faith-community membership and similar data never reach any ad or sponsor system (GDPR Art. 9; DSA Art. 26(3)).
- **No ads inside private messages.** No scanning of message content for any commercial purpose.
- **No pay-to-win visibility for individuals.** No paid boosting of personal posts in other members' feeds. Paid placement exists only in clearly labelled business and event surfaces.
- **No dark patterns.** No confirm-shaming, no hidden cancellation, no fake scarcity, no fake "X people are viewing this".

---

## 3. Revenue streams

The figures are the **realistic-case assumptions** in the workbook (conservative / optimistic in brackets). All are **hypotheses**.

### 3.1 Hodi for Organizers (organiser subscription)

- **Who pays:** commercial event promoters, professional organisers, larger associations that want more than the free tools.
- **Free tier (everyone):** create communities and events, RSVP, attendee list, .ics export, community chat, pinned posts, moderator roles.
- **Paid tier: hypothesis, to be validated.**
  - Advanced event analytics (aggregated and anonymised; never individual-level tracking).
  - Recurring-event templates and co-organiser seats.
  - Branded community page.
  - Priority placement in the city event calendar, labelled "Sponsored".
  - Exports of RSVP lists **only where attendees consented**.
  - Ticketing tools, once enabled.
- **Price hypothesis:** **€12/month** net (€9–15), with an annual option.
- **Model:** 3% of MAU are organisers, 6% of them convert (2–4% and 3–10%). Offered from 5k registered users.
- **How to validate:**
  - Pricing interviews with 20+ organisers per launch city.
  - A fake-door test of the "Upgrade" page: show the page, record interest, sell nothing.
  - Letters of intent from promoters.

### 3.2 Featured business listings (labelled "Sponsored")

- **Who pays:** Afro shops, hair and beauty salons, restaurants, caterers, service providers.
- **Free:** every approved listing (staff review before publication; verification is set by staff only).
- **Paid:** featured placement in the directory and on the city map/list for a category and city. It is **always labelled "Sponsored"**, and "verified" status can never be bought.
- **Price hypothesis:** **€29/month** net (€19–39), possibly tiered by city size.
- **Model:** 8 listings per 1,000 registered users; 10% of them featured (5–12 listings; 5–15% featured). Offered from 1k registered users.
- **How to validate:** survey 30 businesses in Berlin and Frankfurt (market-research §10, item 7). Run a "founding business" pilot that is free for 3 months, then measure willingness to pay.

### 3.3 Event ticketing (feature flag `ticketing` is OFF)

- **What:** native ticket sales for community events, aimed at small events that the big platforms serve poorly (competitor analysis §3.10).
- **Fee hypothesis:**
  - **4%** platform take rate (3–6%), net of payment processing.
  - Processing is passed through transparently to the buyer.
  - Free events stay free to list and RSVP.
- **Model:** 0.05 paid tickets per MAU per month at an average €18 (0.02–0.10; €15–22). Enabled from 10k registered users.
- **Prerequisites before enabling:**
  - Use a **licensed payment provider's marketplace product**, so that Hodi never holds customer funds. Holding funds could trigger payment-services licensing under the ZAG: **legal review**.
  - Organiser KYC through that provider.
  - Refund and cancellation policy.
  - Consumer-law information duties.
  - VAT handling on the fee.
  - An Android decision: tickets for physical events are generally outside Play Billing, but this is **[K] unverified** and needs checking against current Play Payments policy.

### 3.4 Contextual, non-personalised local ads

- **What:**
  - A small number of clearly labelled ad slots in the city feed and event lists. They are targeted only by **city** and by the **page context** (e.g. the "food" category, the events list).
  - Sold mainly **direct to local businesses**, with a contextual-only network as fill.
- **Model:**
  - 4 impressions offered per DAU per day; 50% fill; **€3 net CPM** (3–6; 30–70%; €1.50–6).
  - 20% ad-ops/sales cost.
  - Enabled from 25k registered users. Below that volume, ads cost more trust than they earn.
- **Constraints:** see section 4.

### 3.5 Supporter membership (optional)

- **What:** members who want to support an independent community platform pay a small monthly amount.
- **They get:**
  - A supporter badge (which they can switch off).
  - Early access to new non-essential features.
  - Extra profile themes and cover options.
  - An ad-free experience, once ads exist.
  - A say in a yearly community-priorities vote.
- **They do NOT get:** anything from section 2 (safety, privacy, messaging basics), better reach, or better moderation treatment.
- **Price hypothesis:** **€3.99/month** incl. VAT (€2.99–4.99).
- **Model:** 1% of MAU (0.5–2%). Offered from 1k registered users. Blended payment fee of 10%, a mix of Google Play Billing and web payments.
- **Prerequisites:**
  - § 312j(3) BGB order button ("zahlungspflichtig bestellen").
  - § 312k BGB cancellation button.
  - § 356a BGB withdrawal button.
  - Play Billing for in-app purchases on Android (compliance-assessment §6.7, §10).

### 3.6 Sponsored community programmes (B2B, labelled)

- **What:** a sponsor funds a clearly labelled programme that serves members. Examples:
  - a "New in Germany" newcomer guide series
  - a careers fair for African professionals
  - a scholarship-information week
  - a city-launch event series
- **Potential sponsor categories (targets only; none exist today):**
  - employers recruiting international talent
  - universities
  - licensed remittance and fintech providers
  - airlines and travel
  - cultural institutions
- **Rules:**
  - Sponsors get **aggregate, anonymised reach reports only**, never member data.
  - Content is labelled "Sponsored by …".
  - Editorial independence for the Butterweiche Media editorial team.
  - No sponsor access to communities' private spaces.
- **Model:** 1 active deal per 10k MAU at €1,500/month (0.3–2; €1,000–2,000). Offered from 10k registered users.
- **Note:** this is the **largest and most uncertain lever** in the model, about 45% of realistic revenue at 100k registered users (`financial-model.md` §9). It needs sales capacity.

### 3.7 Not pursued (and why)

| Idea | Decision |
|---|---|
| Selling or licensing user data, "audience insights" by ethnicity or origin | **Never.** Unlawful under GDPR Art. 9 without explicit consent for that purpose, and incompatible with the brand. |
| Behavioural / retargeting ads | **No.** Needs trackers and consent banners (§ 25 TDDDG), undermines trust, and the special-category data risk is high. |
| Political or issue ads | **Not at launch.** Avoids the duties of Reg. (EU) 2024/900 on political advertising (compliance-assessment §6.10). |
| Dating features or premium dating | **No** (competitor analysis §3.16: romance-scam risk and moderation cost). |
| Paid DMs / paying to message strangers | **No.** Message requests stay free and rate-limited. |
| Paid verification badges for individuals | **No.** Verification is a staff decision, not a product. |
| Pay-per-sign-up affiliate or ambassador bounties | **No.** They create incentives for fake accounts and spam (see growth-strategy). |

---

## 4. Advertising and sponsored-content policy (constraints)

These are binding design constraints for any paid placement.

| Constraint | Basis | Implementation |
|---|---|---|
| **No profiling ads based on special categories** (ethnic origin, religion, health, sexual orientation, political opinion) | DSA Art. 26(3); GDPR Art. 9 | The ad system receives no user attributes. Targeting inputs are city and page context only. Heritage and faith data are technically isolated from ad code. |
| **Ad transparency for each ad:** it is marked as an ad; shows on whose behalf and who paid; shows the main targeting parameters ("shown because you are viewing Berlin events") | DSA Art. 26(1)–(2). We are exempt as a micro/small platform, **but we implement it anyway** (compliance-assessment §4). | "Sponsored" label, advertiser and payer fields, a "Why am I seeing this?" panel. |
| **Commercial communications by members must be declarable** | DSA Art. 26(2); § 5a(4) UWG; § 6 DDG | "Paid partnership" toggle on posts. Ambassadors must disclose their role. |
| **Labelled sponsored content and listings** | § 5a(4) UWG; § 6 DDG; OLG Bamberg 24 Oct 2025 (UWG not displaced) [S] | Featured listings and sponsored programmes are always labelled. Verification is never sold. |
| **No sale or sharing of personal data for advertising** | GDPR Arts 5, 6, 9; brand principle | Advertisers receive aggregate reports only, with minimum thresholds (k ≥ 10, matching the k-anonymity used for city counts). |
| **No trackers or pixels** | § 25 TDDDG; GDPR | Ads are served first-party. No third-party ad SDKs in the Android app. |
| **No ads to minors** | DSA Art. 28 (where applicable); 18+ policy | Adults-only service. Age assurance roadmap per the compliance assessment. |
| **No political ads at launch** | Reg. (EU) 2024/900 [K] | Category exclusion. |
| **Excluded ad categories (policy proposal)** | Brand safety and community protection | Gambling; payday or high-cost credit; skin-lightening and bleaching products; unlicensed immigration, visa or job "agents"; unlicensed money transfer; crypto investment schemes; adult content; dating services. Remittance, finance and immigration-related services are allowed only with proof of licensing. |
| **Recommender transparency** | DSA Art. 27 (exempt, but recommended) | "How your feed works" page. A chronological option. Paid items never re-rank organic posts. |
| **Email and push marketing only with consent** | § 7 UWG | Double opt-in. Separate toggles for transactional and promotional messages. |

---

## 5. Pricing hypotheses (to validate)

| Product | Hypothesis | Range to test | Validation method | Decision gate |
|---|---|---|---|---|
| Hodi for Organizers | €12/month net | €9–15 | 20 organiser interviews per city; fake-door test; LOIs | ≥ 5% of active organisers convert in a 3-month paid pilot (goal) |
| Featured listing | €29/month net | €19–39 | 30-business survey; "founding business" free trial, then paid | ≥ 10% of listed businesses pay after the trial (goal) |
| Ticketing fee | 4% of ticket price + processing | 3–6% | Organiser interviews; compare with organisers' current tools | ≥ 10 organisers per city commit to sell through Hodi (goal) |
| Contextual ad CPM | €3 net | €1.50–6 | Direct sales conversations with 20 local businesses per city | Only from 25k registered users |
| Supporter membership | €3.99/month incl. VAT | €2.99–4.99 | In-app survey; waitlist for supporter perks | ≥ 1% of MAU (goal) |
| Sponsored programme | €1,500/month per active deal | €1,000–2,000 (programme-based) | Pitch 10 potential sponsors once real usage data exists; never sell on invented reach | Signed agreements only; no revenue recognised on LOIs |

**Rules for testing:**

- Fake-door tests record interest only. They never take money for something that doesn't exist.
- Reach claims to sponsors or advertisers use only measured, de-duplicated numbers. **No inflated or invented metrics** (compare the IRL case in competitor analysis §7).

---

## 6. Sequencing by phase

| Phase | Timing (plan) | Users (goal) | Monetisation | Prerequisites |
|---|---|---|---|---|
| **0. Pre-launch** | now – pilot start | 0 | **None** | Operator identity, Impressum, DPIA, DPO, T&C, DSA processes (launch blockers in compliance-assessment §14). Purge demo data (`purge_demo_data()`). |
| **1. Berlin pilot** | first 90 days | first 100 → 1,000 | **None.** Measure engagement only. | 18+ policy, moderation runbook, reporting and appeals live. |
| **2. Early German cities** | Year 1 (2027) | up to ~4,000 registered | **Supporter membership** (soft launch); **featured listings** pilot (free "founding business" trial, then paid) | Consumer-law buttons (§§ 312j, 312k, 356a BGB); Play Billing or a web-only decision; Stripe or another PSP with a DPA; "Sponsored" label component |
| **3. German network** | Year 2 (2028) | ~15,000 | **Hodi for Organizers**; **sponsored community programmes** | Organiser analytics (aggregated); sponsor charter; partnerships capacity |
| **4. Scale in Germany, enter NL/BE** | Year 3 (2029) | ~28–32k | **Ticketing** (flag on); **contextual ads** (from ~25k registered) | Marketplace-payments legal review (ZAG); ad transparency UI; category exclusions; ad-ops process |
| **5. France** | Year 4+ (2030) | per eu-expansion | All streams localised (FR pricing, French labels "Sponsorisé", French consumer law) | French legal review; French-speaking moderation |
| **6. UK (optional)** | Not before Online Safety Act compliance | — | As above, in GBP | OSA risk assessments and highly effective age assurance (compliance-assessment §7.2) |

The go-live years match the `5-Year Plan` sheet (Assumptions §9b). If an earlier phase misses its goals, the next monetisation step waits. Monetisation never replaces product-market fit.

---

## 7. Metrics to track (privacy-preserving, aggregated)

- Revenue per MAU, split by stream.
- Paying organisers ÷ active organisers.
- Featured share of approved listings.
- Ticket GMV, refund rate and fee revenue.
- Supporter conversion and churn.
- Sponsor renewal rate.
- **Trust indicators alongside revenue:**
  - reports per 1,000 DAU
  - share of reports on sponsored or ad content
  - opt-outs and complaints about ads
  - member survey on "Hodi respects my privacy"
- **If trust indicators deteriorate, the ad load is reduced.** That rule is written into the ad policy.

All figures are measured internally with first-party, aggregated data. No third-party analytics SDKs.
