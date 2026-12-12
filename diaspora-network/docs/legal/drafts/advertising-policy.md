> DRAFT — not legal advice. Prepared with AI assistance as a starting point. Must be reviewed and adapted by a qualified lawyer admitted in Germany before publication. Status: [DRAFT v0.1, 2026-12-11]

# Advertising Policy — Hodi

**Version:** 0.1 (draft) · **Effective date:** [EFFECTIVE_DATE]

> **Reviewer notes (remove before publishing)**
> - Status at launch: **no third-party display advertising.** The only paid formats planned are featured ("Sponsored") business listings and promoted events. In the schema, the flag `is_featured` can be set by admins only. Contextual local ads and sponsored community programmes are later options. Payments, advertiser contracts and the ad-information UI ("About this ad") are **not yet built**. [CONFIRM before offering any paid placement]
> - Legal framework:
>   - Art. 26 DSA: ad transparency, user declaration of commercial content, no profiling with special categories. Micro and small platforms are exempt under Art. 19, but the policy complies voluntarily, and Art. 9 GDPR prohibits such targeting anyway.
>   - Art. 28(2) DSA (not relevant while the service is 18+ only).
>   - § 6 DDG and § 5a(4) UWG: labelling.
>   - Regulation (EU) 2024/900 on political advertising.
>   - AGG: non-discrimination in job and housing ads.
>   - Sector rules: TabakerzG, HWG, GlüStV 2021, ZAG/KWG, PAngV.
> - [LAWYER: German courts generally regard "Anzeige" or "Werbung" as the clearest labels. Check whether "Sponsored" or "Promoted" alone is sufficient for German-language users, or whether a German label should always be shown.]

---

## 1. Our principles

1. **Ads are always recognisable.** Every paid placement is clearly labelled.
2. **Your identity is not for sale.** We never target ads using sensitive characteristics, such as ethnicity, origin, religion, health, sexual orientation or immigration status, whether stated by you or inferred.
3. **Contextual, not personal.** Ads are matched to what is on the screen (e.g. events in Berlin), not to a profile of you.
4. **No surveillance advertising.** No tracking pixels, no retargeting, no uploaded customer lists, no lookalike audiences, no data sharing with advertisers.
5. **Safety first.** Our communities are frequently targeted by scams. We review every paid placement by hand and we refuse risky categories.

## 2. Paid formats

| Format | Where it appears | Label | Status |
|---|---|---|---|
| Featured business listing | Business directory, search results, map | **Sponsored** / *Gesponsert* (German UI) | Planned. Set by Hodi administrators only. In the backend, featured status does not change the search order. |
| Promoted event | Event lists, calendar, map | **Promoted** / *Beworben* (German UI) [LAWYER: "Anzeige"?] | Planned. Set by Hodi administrators only. |
| Contextual local ad | Feed or event pages, by city and topic | **Ad** / *Anzeige* | Later |
| Sponsored community programme | A community or event series funded by a sponsor | **Sponsored by** *sponsor name* / *Gesponsert von* *sponsor name* | Later |
| User posts with a commercial purpose | Any post | **Ad** or **Paid partnership** (set by the user) | [CONFIRM: "Paid partnership" label tool not yet built] |

Labels must be:
- clearly visible, close to the content and readable in light and dark mode;
- shown in the user's interface language; and
- never hidden behind a tap or hover.

## 3. Ad transparency ("About this ad")

For every paid placement we show, directly from the ad, this information (Art. 26(1) DSA):
1. that it is an advertisement;
2. the person or organisation **on whose behalf** it is shown;
3. **who paid** for it, if different; and
4. the **main parameters** used to decide where it appears, and how you can change them. Example: "Shown because you are viewing events in Frankfurt. Ads on Hodi are never based on your profile." [CONFIRM: "About this ad" UI to be built before any paid placement goes live]

Users who post commercial content must declare it with the commercial-content label, so other users can see it (Art. 26(2) DSA).

## 4. Targeting rules

### 4.1 Allowed (contextual only)

- The **city or area of the page** being viewed (not your home city from your profile, and never your device location).
- The **topic or category of the page** being viewed (e.g. food events, music, professional networking), subject to 4.3.
- The **interface language** (English or German).
- Time of day and date.

### 4.2 Never allowed

We do not use, and advertisers may not request, targeting or exclusion based on any of the following, whether stated, observed or inferred:
- racial or ethnic origin, national origin, skin colour, **heritage tags**, **languages spoken** (as a proxy for origin), or country/heritage community memberships;
- religion or belief, or faith community memberships;
- health, disability, pregnancy;
- sexual orientation, sex life, gender identity;
- **immigration, residence or asylum status**, or "newcomer" status;
- political opinions, trade union membership;
- financial hardship or debt;
- any other special category of personal data under Art. 9 GDPR, or anything derived from it.

Also prohibited:
- profiling-based targeting of any kind at launch;
- custom audiences (uploaded email lists);
- lookalike audiences;
- retargeting;
- third-party tracking pixels or SDKs;
- frequency capping that stores identifiers on your device without consent; and
- any ads directed at minors (Hodi is 18+).

### 4.3 Sensitive spaces

At launch, **no ads or paid placements appear inside communities in the categories faith, country, culture, language or newcomers**, or in their community chats, because the context itself can reveal sensitive information. [LAWYER: confirm. OWNER: confirm the category list (schema categories: city, country, culture, university, professional, creative, sports, food, music, newcomers, family, business, language, faith, other)]

Ads never appear inside private messages or group chats.

## 5. Political and issue advertising

**Hodi does not accept political advertising at launch.** This covers ads:
- by or for political parties, candidates, office holders, campaigns or governments;
- about elections, referendums, legislation or regulatory processes; and
- any other ad that counts as political advertising under Regulation (EU) 2024/900.

Organic posts by users about politics remain subject to the Community Guidelines. [LAWYER: decide on public-authority information campaigns, e.g. health or civic information]

## 6. Prohibited and restricted categories

### 6.1 Prohibited

We do not accept paid placements for:
1. **Money transfer, remittance or currency exchange services** without a valid licence from BaFin or another EEA supervisory authority. Even licensed providers are accepted only after manual verification. [OWNER: decide whether to accept this category at all at launch]
2. **Immigration, visa or residence services** offered by anyone who is not a lawyer or another person authorised to give such legal advice. This includes "guaranteed" visas, appointment-slot selling, invitation letters, "sponsorship" offers and job offers tied to visa fees.
3. **Job offers** that charge candidates fees, offer "work visas" for a fee, or are not compliant with anti-discrimination law (AGG).
4. **Housing offers** that require payment before viewing, or that sell registration documents.
5. **Loans and credit**, debt relief, payday loans or credit repair. [OWNER: possible later exception for licensed banks]
6. **Investment schemes**: crypto-asset promotions, forex or trading signals, "guaranteed returns", multi-level marketing and pyramid or "blessing loom" schemes.
7. **Gambling and betting.**
8. **Tobacco, e-cigarettes and related products** (online advertising is prohibited in Germany).
9. **Alcohol** at launch. [OWNER: decide whether to allow it later, e.g. for event venues]
10. **Prescription medicines, medical treatments and health claims**, including "miracle cures", traditional or spiritual remedies promising cures, weight-loss products, and **skin-lightening or bleaching products**.
11. **Services promising supernatural results** (e.g. guaranteed love, wealth, healing or immigration success).
12. **Adult content, dating, escort or "sugar" services.**
13. **Weapons, ammunition, explosives, drugs** and drug paraphernalia.
14. **Counterfeit goods**, forged or "novelty" identity documents, fake diplomas.
15. **Surveillance tools**, spyware, or services to track people.
16. **Political content** (section 5).
17. Anything illegal, or anything that breaks our Community Guidelines.

### 6.2 Restricted (allowed only after extra checks)

- **Charities and fundraising:** only registered non-profit organisations, with registration proof. [OWNER]
- **Education and training:** only providers whose offer can be verified, with no "guaranteed job or visa" claims.
- **Events:** only real events with a verifiable organiser and venue.
- **Legal and financial professionals:** only with proof of admission or licence.

## 7. Content standards for ads

Ads must:
- be truthful, and must not mislead about price, quality, availability or conditions;
- show prices including VAT and all unavoidable costs for consumers (PAngV);
- clearly identify the advertiser and link to a working landing page with a legal notice (links to domains on our blocklist, such as IP loggers or known scam sites, are rejected automatically in events and business listings);
- not use fake urgency, fake system messages, fake reviews or fake endorsements;
- not use stereotypes, "exotic" imagery or degrading depictions of African or Black people;
- not imply that Hodi endorses the advertiser; and
- comply with intellectual property rights.

Job and housing ads must not discriminate on grounds protected by the AGG (e.g. ethnic origin, religion, sex, disability, age, sexual identity).

## 8. Who can advertise and how we review

1. Advertisers must be identifiable businesses or organisations. We verify their identity, contact details and, where relevant, registration and licences before the first placement.
2. **Every paid placement is reviewed by a person before it goes live.** We may also review it again while it is running.
3. We may reject, pause or remove any placement that breaks this policy or the law. We will tell the advertiser why (statement of reasons), and the advertiser may ask for a review.
4. Users can report any ad with **Report**. Reported ads are handled under the Content Reporting Policy.
5. Commercial terms (prices, invoicing, cancellation) are set out in separate advertiser terms: [ADVERTISER_TERMS_URL]. Paid business listings are also covered by the Business Listing Terms.

## 9. Records

We keep records of every paid placement for [PROPOSED: 12 months after the end of the placement]: advertiser, payer, content, placement period, contextual parameters, and review decision. Records needed for tax or accounting purposes are kept as long as the law requires. [LAWYER: Hodi is not obliged to keep a public ad repository (Art. 39 DSA applies only to very large platforms). Decide whether to publish one voluntarily.]

## 10. Contact

Advertising enquiries: [CONTACT_EMAIL]. Reports about ads: use **Report** in the app or [DSA_CONTACT_POINT].

---

**Changelog:** 2026-12-11: aligned with backend (featured and promoted status can be set by administrators only; featured status does not affect search order; blocked-link check on event and listing links).
