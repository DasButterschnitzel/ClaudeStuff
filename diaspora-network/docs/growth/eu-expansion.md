# Hodi: European Expansion Plan

**Operator:** Butterweiche Media ([OPERATOR_LEGAL_NAME])
**Prepared:** 2026-12-11

> **Status:**
> - Hodi is pre-launch in Germany. It has **no users, partners or local teams** in any country.
> - The sequence below is a plan built on the research docs. The user numbers in it are **goals or model assumptions, not forecasts**.
> - **Legal content:** DRAFT. Not legal advice. Must be reviewed by a qualified lawyer admitted in Germany, plus local counsel in each target country, before any launch.

**Sources used:**

- Diaspora sizes come **only** from [`../research/market-research.md`](../research/market-research.md), which gives the original URLs; all were accessed 2026-12.
- German, UK, Swiss and Norwegian legal points come from [`../legal/compliance-assessment.md`](../legal/compliance-assessment.md).
- Points tagged **[K]** are prior knowledge that **could not be verified in this session**. The web-search budget was exhausted and direct fetching was blocked. They must be checked before use.

---

## 1. Sequence at a glance

| Step | Market | Plan timing | Why this order (evidence) | Gate to enter (all GOALS) |
|---|---|---|---|---|
| 0 | **Germany**: Berlin → Rhine-Main → Hamburg → NRW → Munich → Stuttgart | Months 0–18 (plan Y1–Y2) | Home market for a German operator. 822,085 African nationals (31 Dec 2025), up ~5.4% a year. About 1.14m people with an African immigration history. About 49k African students. Little diaspora-specific digital infrastructure. (market-research §0, §1, §4, §9) | Berlin pilot: more than 15% of reached users weekly active (market-research §8.4) |
| 1 | **Netherlands + Belgium** | Months 18–30 in market-research §9; model entry in plan Y3 (2029) | Close to NRW, English-friendly, same EU GDPR/DSA regime. About 0.8m core (Sub-Saharan) heritage population across both. | Germany: ≥ 15k registered users; ≥ 35% WAU/MAU in at least 3 cities; moderation SLA met; at least one local organiser network willing to co-launch |
| 2 | **France** | Months 30–48 in market-research §9; model entry in plan Y4 (2030) | Largest Sub-Saharan pool in the EU, about 2.67m (ESTIMATE), plus a large North African-heritage population. Needs French localisation and local partners. | NL/BE city at the German density bar; French-speaking moderation capacity in place; French legal review done |
| 3 | **United Kingdom** (optional) | Not before month 36 **and** not before Online Safety Act compliance | 1.74m Black African and Mixed White/Black African people, plus 1.14m Afro-Caribbean (Census 2021, E&W). English-language. But a separate legal regime and the most competitive market. | OSA decision (a), (b) or (c) implemented (section 4.5); UK GDPR representative appointed; feature flag `uk_availability` switched on deliberately |
| 4 | **Portugal (Lisbon), Spain, Italy, Nordics, Austria/Switzerland** | Opportunistic, partner-led | Smaller or less-verified pools; language cost per market | A local partner organisation with its own community, and a local-language moderator |

**What the financial model says about this sequence (`financial-model.md` §8):**

- In the realistic five-year plan, NL+BE (year 3) and France (year 4) add about **40,000 registered users** by year 5.
- That brings the total to 90,000, inside the market-research SOM of 80–102k.
- They add about **€45k of revenue** in year 5, against about **€163k of extra costs**.
- **Expansion increases the loss within five years.** It is still needed, because Germany alone cannot support a salaried team (`financial-model.md` §6, §11). So expansion must be **lean and partner-led**: one city per country first, shared multilingual moderation, and part-time freelance country community managers rather than local offices.

---

## 2. Diaspora sizes (only from the research docs)

Labels as in market-research.md: VERIFIED = in the cited source; ESTIMATE = derived; UNVERIFIED = secondary or unclear.

| Country | Broad (all Africa) | Core (Sub-Saharan) | Notable groups / places | Label (see market-research §1.2, §2, §8.2) |
|---|---|---|---|---|
| **Germany** | ~1.14m people with an African immigration history (2024) | ~0.70m (ESTIMATE) | Eritrea ~85k, Nigeria ~84k, Somalia ~67k nationals (May 2025); Hamburg: largest Ghanaian community in the EU | VERIFIED totals (BAMF, Destatis, Bundestag); split is an ESTIMATE |
| **France** | 3.7m African-born immigrants + 3.742m descendants (2024) | ~2.67m (ESTIMATE: 1.46m immigrants + 1.20m descendants) | Île-de-France (HYPOTHESIS: Seine-Saint-Denis, Paris 18e); France collects no ethnicity data, so Black French people from the Antilles are invisible in these figures | VERIFIED (INSEE); SSA split is an ESTIMATE |
| **UK (England & Wales)** | — | Black African 1,488,387; Mixed White & Black African 249,593; adjacent: Black Caribbean 623,115, Mixed White & Black Caribbean 513,040 | London, Birmingham, Manchester (HYPOTHESIS) | VERIFIED (ONS Census 2021) |
| **Netherlands** | 853,222 African *herkomst* (2026), of which Morocco 437,328 | ~0.35–0.42m | Somalia 49,453; Eritrea 34,898; Ghana 31,326; Nigeria 22,463 (splits UNVERIFIED); Randstad (HYPOTHESIS) | VERIFIED totals (CBS) |
| **Belgium** | Morocco-born ≈ 234k (ESTIMATE) | ~0.41m (2019, UNVERIFIED secondary) | Brussels (Matongé/Ixelles; HYPOTHESIS); Wallonia has proportionally more people of North and Sub-Saharan African origin (Statbel, qualitative) | Mixed; see market-research §1.2 |
| **Spain** | 1,524,788 born in Africa (1 Jan 2024), 72% born in Morocco | ≤ 0.43m (SSA + other North Africa) | Madrid, Barcelona, Almería/Murcia (HYPOTHESIS) | VERIFIED (INE via Elcano) |
| **Italy** | 25 African nationalities ≈ 1.04m foreign citizens (1 Jan 2025) | ≤ 0.33m (citizenship basis) | Nigeria 132,129; Senegal 119,067 | VERIFIED (ISTAT via tuttitalia); sum is an ESTIMATE |
| **Portugal** | — | ≥ 245,219 foreign citizens (Angola, Cabo Verde, Guinea-Bissau, São Tomé; 31 Dec 2024); a lower bound | Lisbon metro (HYPOTHESIS) | VERIFIED (AIMA) |
| **Sweden** | 253,259 born in Africa (year unclear) | mostly SSA (Somalia 27%, Eritrea 19.6%) | — | UNVERIFIED |
| **Norway** | — | Somali background 44,744 (1 Jan 2026) | All-Africa total not reached | VERIFIED (SSB), partial |
| **Finland** | — | Somali background 25,654 (2023) | — | UNVERIFIED |
| **Denmark, Switzerland, Austria** | Not verified (Vienna: 33,223 born in Africa, UNVERIFIED) | — | — | Research gaps (market-research §10) |

**SAM for the first four markets** (DE+NL+BE+FR, smartphone users aged 18–45): about **1.78m** (ESTIMATE, market-research §8.3). Germany alone is 0.30m (core) to 0.49m (broad).

**Year-5 SOM targets used in the model:** Germany 30–49k plus allies; NL+BE ~17k; France ~23k. These are HYPOTHESES (market-research §8.4).

---

## 3. Localisation needs per country

| Country | UI / content language | Legal texts | Moderation languages (beyond EN) | Payments, pricing, labels | Content and community |
|---|---|---|---|---|---|
| Germany | EN first, DE second (current product) | DE + EN | DE, FR (Francophone communities), later Tigrinya/Somali/Arabic via trusted community moderators | EUR; "Anzeige / Sponsored"; § 312j/312k/356a BGB buttons | City guides DE/EN |
| Netherlands | EN works widely at launch; NL UI recommended for reach (HYPOTHESIS) | NL translation recommended; EN acceptable only if counsel agrees [K] | NL, Somali/Tigrinya (communities in NL per CBS figures) | EUR; Dutch ad label (e.g. "Advertentie" / "Gesponsord") | Randstad city guides; Surinamese/Antillean (Afro-Caribbean) communities as an adjacent audience (market-research A4) |
| Belgium | FR and NL (and EN); DE for the small German-speaking community optional | FR + NL | FR, NL, Lingala/Swahili content tags (HYPOTHESIS) | EUR; FR/NL ad labels | Brussels first; reuse French localisation |
| France | **Full French required**: UI, T&C, privacy notice, pricing, support, labels [K: Loi Toubon, section 4.3] | FR | FR (essential), Wolof/Lingala/Bambara content tags (HYPOTHESIS) | EUR; "Publicité" / "Sponsorisé"; French cancellation flows | Paris/Île-de-France first; partner-led (e.g. city-culture platforms such as Little Africa, Paris: **target only**, competitor analysis §3.12) |
| UK | EN | UK-specific T&C addenda, UK privacy notice | EN; Yoruba/Igbo/Twi/Somali content tags (HYPOTHESIS) | GBP; UK VAT on digital services [K] | London first |
| PT / ES / IT | PT / ES / IT | Local language | Local language + FR/EN | EUR | Partner-led, one city each |
| Nordics | EN at first; local languages for legal texts [K] | Local + EN | Somali, Tigrinya | SEK / NOK / DKK / EUR (FI) | Partner-led |

**Cross-cutting localisation work:**

- City list (currently about 72 European cities in the schema).
- Date, number and address formats.
- Support hours across time zones (UK is UTC+0).
- A multilingual Community Guidelines page.
- Moderation runbooks covering each country's illegal-content categories (hate speech law differs by country).
- Translated statements of reasons and appeal templates (DSA Art. 17).
- Localised child-safety contacts.

---

## 4. Legal deltas by country

### 4.1 EU baseline (applies in every EU country Hodi enters)

| Topic | What changes when entering another EU country | Tag |
|---|---|---|
| **GDPR** | Same regulation. With the main establishment in Germany, the lead supervisory authority is the DPA of the German *Land* where the company is seated (one-stop-shop, Art. 56 GDPR). Local DPAs handle local complaints in cooperation. | [K] |
| **Art. 9 special-category data** | Same rules everywhere: explicit consent, private by default, no ad use (compliance-assessment §3.2). Expansion adds no new ground but **more sensitivity in France** (section 4.3). | compliance-assessment |
| **DSA** | Supervision stays with the **Digital Services Coordinator of the country of establishment**. For Hodi that is the **Bundesnetzagentur** (compliance-assessment §4) [V]. DSCs in other countries cooperate through the Board; no new registration is expected per country [K]. Notice-and-action, statements of reasons and the Art. 11/12 contact points must work in the languages offered. While Hodi is a micro or small enterprise, the Art. 19 exemptions continue to apply EU-wide (headcount and turnover are measured at company level, not per country). | [V] / [K] |
| **"NetzDG successors"** | In Germany the NetzDG was **largely repealed by the DDG** (2024). Its complaint-handling and reporting duties are replaced by the DSA, apart from a residual service-address duty that a German-established provider meets with its own address (compliance-assessment §6.5) [S]. Other countries' pre-DSA platform laws are largely displaced by the DSA for intermediary-service duties. National **criminal** law on illegal content (hate speech, defamation, incitement) remains national, so moderation must know each country's offences. | [S] / [K] |
| **ePrivacy / cookies** | National implementations differ (DE § 25 TDDDG; others under their telecom laws). Impact is low because Hodi uses no trackers; keep it that way. | [K] |
| **Consumer law** | Consumers keep the mandatory protections of the country where they live (Rome I Art. 6). Paid features need country-specific information duties and cancellation flows. The EU **withdrawal button** (Directive (EU) 2023/2673) has applied since 19 June 2026 (compliance-assessment §6.7) [S]. | [K] / [S] |
| **VAT** | B2C electronically supplied services (supporter membership, organiser subscriptions sold to consumers) are taxed at the **customer's** member-state rate above the EU-wide €10,000 cross-border threshold, declarable via the EU **One-Stop-Shop (OSS)**. B2B sales (featured listings, sponsorship) normally use reverse charge. | [K] |
| **Accessibility (EAA)** | National transpositions; micro-enterprise exemption for services (compliance-assessment §6.8). | [S] |
| **Political ads** | Reg. (EU) 2024/900 applies EU-wide; Hodi's ban on political ads at launch stays in force. | [K] |

### 4.2 Germany (home market; reference)

All items in compliance-assessment §§3–6 and §10:

- Impressum (§ 5 DDG)
- TDDDG § 25 and § 3
- NI-ICS question
- JuSchG § 24a once beyond small-enterprise size
- JMStV
- BGB subscription buttons
- UrhDaG
- UWG/DDG labelling
- Play policies

DSC: Bundesnetzagentur [V].

### 4.3 France (specifics)

| Topic | Delta for Hodi | Tag |
|---|---|---|
| **DSA coordinator** | ARCOM is France's DSC (designated by the *Loi SREN*, Loi n° 2024-449). It would be the competent authority only for French-established services. For Hodi it acts through cooperation with the Bundesnetzagentur. | [K] |
| **Language: Loi Toubon** (Loi n° 94-665) | French is required for consumer-facing offers, contract terms, product and price information, and employment documents for French staff. Plan full French localisation of UI, T&C, privacy notice, pricing, labels and support. | [K] |
| **Ethnic data and the republican context** | France strictly limits the collection of ethnic-origin statistics, and the topic is politically sensitive. Keep heritage tags optional, off by default and never required. Consider **disabling heritage tags for France** until French counsel and the DPIA confirm the approach. Position Hodi as "open to everyone who wants to connect" (as in the product brief), not as an ethnic registry. | [K] / HYPOTHESIS |
| **Data protection authority: CNIL** | Active enforcement on cookies and consent symmetry. Low impact with no trackers. | [K] |
| **Subscription cancellation** | France requires simple online termination of subscriptions ("résiliation en trois clics", Loi n° 2022-1158; Code de la consommation) on top of the EU withdrawal button. | [K] |
| **Influencer / commercial-influence law** (Loi n° 2023-451) | Paid promotion by creators or ambassadors must be clearly labelled (e.g. "Publicité" / "Collaboration commerciale"). This applies to any French ambassador programme. | [K] |
| **Hate speech and press law** | Racial insult, defamation and provocation to hatred are offences under the *Loi du 29 juillet 1881*, and Holocaust denial under the *Loi Gayssot*. French-speaking moderators need training on these. French authorities run the PHAROS reporting platform. | [K] |
| **Online majority law** (Loi n° 2023-566, parental consent under 15) | Implementation status unclear [K]. Hodi is 18+, but expect higher age-assurance expectations. | [K] |
| **Hosting-provider regime (LCEN)** | Largely superseded by the DSA for intermediary liability. The e-Commerce Directive's country-of-origin principle means German information rules (Impressum) apply, but French consumer information duties still apply to French consumers. | [K] |

### 4.4 Netherlands and Belgium (specifics)

| Topic | Netherlands | Belgium | Tag |
|---|---|---|---|
| DSC | Autoriteit Consument & Markt (ACM) | BIPT/IBPT as coordinator, with the community media regulators | [K] |
| DPA | Autoriteit Persoonsgegevens | Autorité de protection des données / Gegevensbeschermingsautoriteit | [K] |
| Language | Dutch recommended for T&C and consumer information; English UI widely accepted | French and Dutch, depending on region; legal texts in both | [K] |
| Consumer law | Dutch rules on online subscription termination; EU withdrawal button | Belgian Code of Economic Law; EU withdrawal button | [K] |
| Cookies | Telecommunicatiewet (tracking-cookie consent) | Electronic communications law | [K] |

### 4.5 United Kingdom (Online Safety Act): launch-blocking for the UK

From compliance-assessment §7 (tags as given there):

- **In scope:** Hodi is a user-to-user service with "links with the UK", because UK users are a **target market** [V]. Weak geo-blocking does not remove it from scope [V].
- **Duties already in force:**
  - **illegal-harms** duties since March 2025
  - **child-protection** duties since mid-2025 [V]
- **What Hodi needs before UK availability:**
  - An illegal-content risk assessment, kept on record and reviewed at least annually.
  - Illegal-content safety duties, reporting and complaints [V/K].
  - A **children's access assessment.** Self-declaration and "18+ in our T&C" are explicitly **insufficient** [V]. Hodi may conclude children cannot normally access the service **only** with **highly effective age assurance** [V].
- **Decision required:**
  - **(a)** Deploy highly effective age assurance for UK users.
  - **(b)** Accept that children can access the service and comply with the Protection of Children Codes.
  - **(c)** Delay the UK launch (current state: feature flag `uk_availability` off).
- **Fees:** none for Hodi (£250m worldwide revenue threshold) [V].
- **UK GDPR:**
  - An Art. 27 UK representative is likely required (L15) [K].
  - EU→UK data flows are covered by **EU adequacy until 27 Dec 2031** [S].
  - ICO fee position to be checked [K].
- **Other:**
  - GBP pricing.
  - UK VAT registration for digital services sold to UK consumers [K].
  - UK hate-speech and harassment law in the moderation runbooks.
- **Costs** (model, Assumptions §8; **excluded** from all totals):
  - about €15,000 one-off readiness
  - about €0.50 per age check
  - about €3,000 a year for a UK representative

  All are assumptions; vendor quotes are needed.

### 4.6 Switzerland and Norway

- **Switzerland** (compliance-assessment §8):
  - revFADP applies, and treats racial/ethnic origin and religious views as **sensitive data** [K].
  - Check whether an Art. 14 Swiss representative is needed: all of offering services, extensive, regular and high-risk must apply [S]. Legal review L16.
  - Swiss criminal fines of up to CHF 250,000 apply to responsible individuals [K].
  - The DSA does not apply, but watch the Swiss draft platform law [K].
- **Norway:**
  - GDPR applies through the EEA.
  - Whether the DSA has been incorporated into the EEA Agreement is **unverified** (L17).
  - Treat Norway like an EU member state for data protection.

### 4.7 Portugal, Spain, Italy, Nordics, Austria

- These are EU members, so the EU baseline in section 4.1 applies.
- **DSCs** are national. To check: Portugal ANACOM, Spain CNMC, Italy AGCOM, Sweden PTS, Finland Traficom [all K].
- **Austria** had a pre-DSA platform law (KoPl-G). Its current status after the DSA is unverified [K].
- **Main deltas:**
  - language (UI, legal texts, moderation)
  - national criminal law for moderation
  - consumer-law details
  - VAT via OSS
- **Each needs local counsel** before launch.

---

## 5. Operating model for lean expansion

1. **One city per country first:** Amsterdam/Randstad, Brussels, Paris (Île-de-France), and later London, Lisbon. Do not open a second city until the first meets the German density bar: ≥ 10 real events per week, ≥ 30 listings, ≥ 35% WAU/MAU (GOALS; see growth-strategy §10).
2. **Partner-led launches.** Find one or two local organiser networks willing to co-launch before committing budget. **None exist today**; this is a precondition, not a fact.
3. **Shared moderation hub.**
   - One multilingual moderation team (EN/DE/FR/NL), on a freelance FTE basis as in the model.
   - Country-specific illegal-content guidance.
   - The same appeals process (a second human reviewer) and statement-of-reasons templates in each language.
4. **Part-time country community managers.** Model: 0.5 FTE NL+BE from year 3, about 1 FTE France from year 4, freelance.
5. **Localisation by need.** NL can start in English. Belgium reuses French. France needs full French before launch.
6. **Legal review per country** (model: €6k NL+BE, €12k France incl. localisation; assumptions). Budget local counsel for consumer law, language law, criminal-law moderation guidance and VAT.
7. **No UK spend until the OSA decision is made.** Keep the UK out of the base plan (as the model does).

---

## 6. Legal review items added by this plan

These are in addition to L1–L20 in compliance-assessment §12.

| ID | Question |
|---|---|
| E1 | Confirm DSA supervision and cooperation when serving NL/BE/FR users from a German establishment. Any local-language duties for T&C, notices and statements of reasons? |
| E2 | France: scope of Loi Toubon for an app and website offered from Germany; which documents must be in French. |
| E3 | France: should heritage tags (Art. 9) be offered in France at all? CNIL position; DPIA update. |
| E4 | France: subscription termination rules (Code de la consommation) on top of the EU withdrawal button; influencer law applied to ambassadors. |
| E5 | NL/BE: language requirements for consumer T&C; online subscription termination rules. |
| E6 | VAT: OSS registration timing; B2B reverse charge for featured listings and sponsorship; UK VAT if the UK is launched. |
| E7 | Ticketing across countries: marketplace payment provider licensing (no Hodi-held funds), local consumer-law rules for event tickets. |
| E8 | UK: OSA option (a), (b) or (c); age-assurance vendor; UK representative; ICO fee (overlaps L15). |
| E9 | National criminal-law guidance for moderators in each new country (hate speech, defamation, threats). |
| E10 | Verify the DSC and DPA names per country (all tagged [K] above). |
