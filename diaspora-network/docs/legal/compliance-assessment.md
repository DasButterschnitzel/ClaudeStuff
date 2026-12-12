# Regulatory Compliance Assessment: Diaspora Social Network (EU, UK, CH, NO)

**Status:** Research draft for founders and counsel. This is not legal advice. Every item marked "Legal review" needs a qualified German or EU lawyer (and UK/CH counsel where noted) to sign it off before launch.
**Prepared:** 2026-12-11
**Intended operator:** "Butterweiche Media" (Germany). Identity, legal form and address are **not verified**, see section 1.
**Product scope assessed:** user profiles; feed with posts, images and comments; public and private communities; real-time 1:1 and group messaging; events with RSVP; an interactive map of communities, events and businesses at approximate city level; later a business directory and contextual ads. Delivered as a web app/PWA plus an Android app (Google Play later, APK for testing). Backend is Supabase (Postgres) via Lovable Cloud. Push uses Firebase Cloud Messaging (FCM). Google Sign-In is optional. Map tiles are OpenStreetMap-based. **Adults only (18+) at launch.**

---

## 0. Method, verification limits and legend

**How this was researched.** In this session, direct page fetching (WebFetch/curl) was **blocked by the session's network policy** for every official domain tried (butterweiche.media, eur-lex.europa.eu, support.google.com). Verification therefore relied on web-search results. Most results reproduced or summarised pages on official domains (gesetze-im-internet.de, bundesnetzagentur.de, ofcom.org.uk, legislation.gov.uk, developer.android.com, support.google.com, edpb.europa.eu, kfw.de, bafa.de). The web-search budget for the session ran out before every item could be checked. Anything left unchecked is marked [K] below.

**To finish verification, allow these hosts in the session network settings:** butterweiche.media, eur-lex.europa.eu, gesetze-im-internet.de, support.google.com, developer.android.com, ofcom.org.uk, legislation.gov.uk, bundesnetzagentur.de, datenschutzkonferenz-online.de, bfdi.bund.de, edoeb.admin.ch.

| Tag | Meaning |
|---|---|
| **[V]** | Verified in this session from a search result on the **official source domain** (gov, regulator, or Google/Android official page). The page itself could not be opened, so wording should be re-checked on the live page. Accessed 2026-12. |
| **[S]** | Verified in this session only via **secondary sources** (law firms, IHK, commentary, aggregators). Re-check against the official text. Accessed 2026-12. |
| **[K]** | **Not re-verified in this session.** Based on prior knowledge of the legal text. Re-verify before relying on it. |

All URLs below were "accessed 2026-12" through search results. The full source list is in section 15.

---

## 1. Verified operator information

| Field | Published value | Source / status |
|---|---|---|
| Company name | **Not found** | https://butterweiche.media (spelling of the brief) could not be reached on 2026-12-11 (DNS / connection failure). On 2026-12-12 https://butterweich.media (without the final "e"; the spelling of the logo) was reached: a website titled "Butterweich.Media" offering drone photography, videography and photogrammetry from Dreieich, Germany. Its "Impressum" and "Datenschutz" links lead nowhere (`#`), `/impressum` returns 404, and it shows no legal form, address, register entry or VAT ID. Whether this site belongs to the operator of Hodi must be confirmed by the owner (OB-02). |
| Legal form (GmbH, UG, sole trader, ...) | **Not found** | Placeholder. **Launch blocker** (§ 5 DDG). |
| Address (ladungsfähige Anschrift) | **Not found** | Placeholder. **Launch blocker.** |
| Authorised representative / responsible person | **Not found** | Placeholder. **Launch blocker.** |
| Email / phone | **Not found** | Placeholder. **Launch blocker** (§ 5 DDG, Art. 11/12 DSA). |
| Register court / register number | **Not found** | Placeholder. **Launch blocker** if registered. |
| VAT ID (USt-IdNr.) | **Not found** | Placeholder. Required if one exists. |
| Existing privacy policy (Datenschutzerklärung) | **Unknown** | No page could be retrieved, so we cannot say whether one exists or align with it. |

**Search cross-check (accessed 2026-12-11).** Web searches for `"Butterweiche Media"` and `butterweiche.media Impressum` returned no page from the domain and no register entry. One similarly named but different business, "Butterweich.Audio" (a mixing/mastering service listed on soundbetter.com), came up. Nothing links it to the intended operator, so it was **not used**. Do not copy its details.

**Action:** The founders must supply the exact Handelsregister extract and Impressum data. Alternatively, allow the host and re-run this step. Until then every operator field in the Terms, privacy policy, Impressum, DSA contact points and Play Console listing is a **placeholder and a launch blocker**.

---

## 2. How the service is classified legally

| Regime | Classification of this product | Confidence |
|---|---|---|
| GDPR | Butterweiche Media is the **controller**. Supabase, Lovable, Google (FCM) and the tile host are **processors**. Google is an independent controller for Google-account data in Sign-In. | High [K] |
| DSA (Reg. (EU) 2022/2065) | **Hosting service** and **online platform**, because public posts, public communities and events are disseminated to the public. Private 1:1 and group messaging is interpersonal communication, outside the "online platform" definition (Recital 14). Large "private" communities that anyone can join may still count as dissemination to the public. **Legal review.** | High / medium [K] |
| DSA size tier | Very likely a **micro or small enterprise** under Recommendation 2003/361/EC. Micro means fewer than 10 staff and turnover or balance sheet of at most EUR 2m. Small means fewer than 50 staff and at most EUR 10m. **Partner and linked enterprises (investors) count.** [S] | Depends on cap table: **legal review** |
| TKG / EECC | In-app 1:1 and group chat is a core feature, not a "minor ancillary feature". That creates a **material risk that it is a number-independent interpersonal communications service (NI-ICS)**. [V/S] | **Legal review** |
| UK Online Safety Act 2023 | **User-to-user service** with "links with the UK", because UK users are a target market. [V] | High |
| AI Act | AI-assisted moderation would be a **non-high-risk** AI system that the operator deploys. Article 50 is relevant only for chatbots or generated content. [S/K] | Medium |
| Google Play | **Social app with UGC.** In scope of the UGC policy and the **Child Safety Standards policy** (Social/Dating category). [V] | High |

---

## 3. GDPR (Reg. (EU) 2016/679) and BDSG

### 3.1 Lawful basis per processing activity

| # | Processing activity | Personal data | Art. 6 basis | Art. 9 condition (if any) | Device storage/access rule (§ 25 TDDDG) | Product implementation |
|---|---|---|---|---|---|---|
| 1 | Account registration and login (email/password) | email, password hash, auth tokens | 6(1)(b) contract | none needed if no sensitive fields | Session token is strictly necessary for the service the user asked for (§ 25(2) Nr. 2) [K] | Minimal sign-up: email, display name, DOB/18+ check. No phone number unless needed. |
| 2 | Google Sign-In (optional) | Google ID token (name, email, picture) | 6(1)(b), user's choice | none | Load the Google Identity Services script **only when the user clicks** "Sign in with Google" [K] | Always offer the email alternative. Privacy notice says Google learns the user logs into this app. |
| 3 | Public profile, feed, posts, images, comments | content, metadata, image EXIF | 6(1)(b) | possibly 9(2)(a) where content reveals sensitive data (see 3.2) | none | **Strip EXIF/GPS from uploads server-side.** Per-post audience (public / community / followers). |
| 4 | Feed ranking: chronological | interactions | 6(1)(b) | none | none | Default option. |
| 5 | Feed ranking: personalised (interest-based) | interaction history, inferred interests | 6(1)(f) with an objection opt-out, or 6(1)(a). Do **not** rely on 6(1)(b) for profiling beyond what is necessary. **Legal review.** [K] | **Never use Art. 9-derived signals** (ethnicity, religion) for ranking | none | Toggle "Personalised feed on/off". Explain main parameters (Art. 27 DSA good practice). |
| 6 | Communities (public and private), membership | membership lists, roles | 6(1)(b) | **9(2)(a) explicit consent** where a community reveals ethnic origin or religion (country/diaspora, faith groups) | none | Explicit join consent in the dialog. Members can choose **"hide my membership"**. Member lists of faith or ethnic communities are not public by default. |
| 7 | 1:1 and group messaging | message content, attachments, metadata | 6(1)(b) | content may contain anything; no Art. 9 inference by the operator | none | Confidentiality by design (see 6.4). Push payloads carry **no message content**. |
| 8 | Events and RSVP | event data, RSVP lists, venue | 6(1)(b) | possible 9(2)(a) for faith events | none | RSVP list visible only to the organiser by default. Exact address shown only to RSVPed users (organiser's choice). |
| 9 | Map (communities, events, businesses) | city-level location of entities; user-chosen home city | 6(1)(b) | none (but location plus ethnicity together raises risk) | Device geolocation needs a runtime permission. Do not store it. | **No GPS needed.** User picks a city. If "near me" is offered, compute **on device** and round to city or grid (k-anonymity), and never place individual users on the map. |
| 10 | Push notifications (FCM / Web Push) | FCM registration token, Firebase installation ID | 6(1)(b) once the user opts in | none | § 25(2) Nr. 2 once the user opts in [K]. **Exclude Firebase Analytics.** | Ask in context (Android 13+ `POST_NOTIFICATIONS`). Per-category notification settings. |
| 11 | Notice and action, moderation, trust and safety | reports, content, decisions, statements of reasons | 6(1)(c) (DSA Arts 16, 17, 18, 23) plus 6(1)(f) for proactive moderation | Special-category content inside reports: needs a basis. **Legal review** (EDPB Guidelines 3/2025 on DSA-GDPR interplay) [V] | none | Moderation console with least-privilege access, audit log and retention limits (3.6). |
| 12 | AI-assisted moderation (if used) | content, account signals | 6(1)(f) or (c). Art. 22 safeguards. | **No biometric categorisation by race or religion** (AI Act Art. 5(1)(g)) [K] | none | Human review before any account-level sanction. Disclose in T&C (Art. 14 DSA). |
| 13 | Age gate (18+) | DOB or age-assurance result | 6(1)(b)/(f). 6(1)(c) where a legal obligation applies (e.g. UK OSA). | none | none | Store only an "18+ verified: yes, method, date" flag. Delete raw documents and images immediately. |
| 14 | Security and abuse prevention (rate limits, IP logs, device signals) | IP, user agent, timestamps | 6(1)(f) (Recital 49), 6(1)(c) (Art. 32) | none | Fingerprinting or device identifiers in the app would need § 25 analysis | Short IP-log retention (3.6). |
| 15 | Transactional email | email | 6(1)(b) | none | none | Separate from marketing. |
| 16 | Marketing email or push | email, token | 6(1)(a) consent. § 7(2) UWG for email ads [K]. | none | none | Double opt-in. Unsubscribe in every message. |
| 17 | Product analytics | usage events | 6(1)(a), or 6(1)(f) for strictly anonymous server-side aggregates | none | **Consent required** for analytics storage or SDKs (§ 25(1)) [K] | Prefer cookieless EU-hosted server-side aggregates. No analytics SDK in the Android app at launch. |
| 18 | Business directory (later) | business contact data (incl. sole traders) | 6(1)(b) | none | none | Verify listings. Businesses own and correct their data. |
| 19 | Contextual ads (later) | page/community context only, no user profile | 6(1)(f), or no personal data if purely contextual | **Never** target on Art. 9 categories | Any ad SDK, ID or frequency cap on device needs **consent** | Ad labels plus "why am I seeing this" (Art. 26 DSA). Server-side contextual targeting only. |
| 20 | Data-subject requests, legal claims, authority orders | request data | 6(1)(c). 6(1)(f) for legal claims. | 9(2)(f) for legal claims | none | DSAR tooling (3.5). |

### 3.2 Article 9 special categories (ethnic origin, religion): analysis and design rules

**Legal position**

* **Art. 9(1)** prohibits processing personal data "revealing racial or ethnic origin" or "religious or philosophical beliefs" unless an Art. 9(2) condition applies.
* The CJEU held in **C-252/21 *Meta v Bundeskartellamt* (4 July 2023)** [S] that the Art. 9(1) prohibition applies whenever processing **allows** sensitive information to be revealed, "irrespective of whether that information is correct". Visiting or using sites or apps tied to an Art. 9 category is **not** "manifestly making public" (Art. 9(2)(e)). That exemption needs an **explicit, fully informed choice**, for example through privacy settings.
* In **C-184/20 *OT* (1 Aug 2022)** [K], the CJEU held that data which **indirectly** reveal sensitive information through inference are special-category data.
* **Consequence for this product:** membership of an "Afro-diaspora" network, country-of-origin affiliations ("Nigerian community Hamburg"), and faith-group membership can each **reveal ethnic origin or religion**. Treat them as **Art. 9 data**. Arguably the bare fact of having an account could too, depending on how the service is positioned. **Legal review (item L1).**

**Design rules (implement before launch)**

1. **No mandatory sensitive fields.** Ethnicity, "heritage country", religion and languages are **optional**, off by default, and never inferred by the operator.
2. **Explicit consent (Art. 9(2)(a) and Art. 7) at the moment of entry.** A separate, unticked, field-specific consent with plain text names the category, purpose, visibility and withdrawal route. No bundling with the T&C. Withdrawing consent deletes the field.
3. **Granular visibility per field:** Only me / My communities / Members / Public. **Default is "Only me" or "Members"**, never Public (Art. 25(2)).
4. **Community joins.** Ethnic, national-diaspora and faith communities show a short explicit-consent notice on joining ("Joining may reveal your [heritage/faith] to other members"). They also offer **"hide my membership from my profile"**.
5. **Neutral platform positioning.** Present the network as open to everyone interested in African and diaspora cultures (members, allies, businesses). This reduces the inference that "account = ethnic origin". Never label users by ethnicity.
6. **No secondary use.** No ad targeting, no recommendation or ranking signals, no lookalike audiences, and no exports to processors from Art. 9 fields. This also anticipates **Art. 26(3) DSA**.
7. **Security level for Art. 9.** Treat the whole user database as sensitive:
   * Postgres **Row-Level Security** on every table.
   * Field-level encryption for sensitive profile fields. *(Not implemented as of 2026-12-12: the heritage tags and memberships are protected by RLS, column grants, private defaults and the provider's encryption at rest. Whether field-level encryption is still needed is open — `docs/ops/blocker-register.md` OB-28.)*
   * Least-privilege admin access, with access logged.
   * EU region only.
   * Breach playbook (Arts 33/34).
8. **Map guardrail.** Never combine "individual user" with "location" on the map. Communities, events and businesses appear only at city level. **No "members near you" features at launch.**
9. **Do not rely on Art. 9(2)(e)** ("manifestly made public") except where a user has actively set a field to Public after an explicit warning.

### 3.3 Art. 8 GDPR and age

* **Art. 8** sets the age of digital consent. **Germany has not lowered it, so it is 16** [K]. Other Member States vary (13–16).
* Launching **18+** removes Art. 8 consent issues for target users. It does **not** remove duties toward minors who get in anyway (see the DSA Art. 28 / JuSchG § 24a and UK OSA sections).
* **Implementation:**
  * DOB or age declaration at sign-up, with the T&C stating 18+.
  * Store only "is_adult" plus a timestamp.
  * Report flow "this user may be under 18", followed by verification or suspension.
* **Caveat:** self-declaration is **not** considered robust age assurance by the European Commission (Art. 28 DSA Guidelines, 14 July 2025) [S] or by **Ofcom**. Ofcom says self-declaration "is not considered to be a form of age assurance" [V].

### 3.4 Art. 25 privacy by design and by default (checklist)

* Private-by-default sensitive fields. Public posts only by deliberate choice.
* EXIF stripping. City-level location only.
* No third-party trackers in the PWA or Android app at launch.
* Push payloads without content.
* Deletion that actually deletes (including storage objects and search indexes).
* Short log retention.
* Pseudonymous display names allowed.
* Block, mute and report in every surface.
* Messages readable only by participants at the database level (RLS). Encrypted at rest. End-to-end encryption evaluated for a later phase (it conflicts with moderation and reporting design, see 6.4).

### 3.5 Data-subject rights (Arts 12–22)

| Right | Implementation | Deadline |
|---|---|---|
| Access (Art. 15) | Self-service **"Download my data"** (JSON plus media ZIP). Manual route via the privacy email. | 1 month (Art. 12(3)) [K] |
| Portability (Art. 20) | Same export, structured and machine-readable. Covers data the user provided (6(1)(a)/(b)). | 1 month |
| Rectification (Art. 16) | Profile edit. Support route for locked fields. | 1 month |
| Erasure (Art. 17) | **In-app "Delete account"** plus a **web deletion page** (also a Google Play requirement, see 10). The cascade deletes profile, posts, media, memberships, RSVPs, FCM tokens and Art. 9 fields. Comments left in others' threads are anonymised ("deleted user"). Backups roll off within the stated window. | Without undue delay, max. 1 month |
| Restriction / objection (Arts 18, 21) | Objection toggle for personalised feed and any 6(1)(f) processing. | 1 month |
| Withdraw consent (Art. 7(3)) | Per-field toggles, as easy as giving consent. | Immediate |
| Automated decisions (Art. 22) | No solely automated account bans. Human review and an appeal route. | n/a |

### 3.6 Retention schedule (proposal, needs legal review)

| Data | Retention | Rationale |
|---|---|---|
| Account and profile | Life of account. Deleted within ≤30 days of a deletion request (including storage). | Art. 5(1)(e). Play account-deletion policy [V]. |
| Art. 9 profile fields | Until consent is withdrawn or the account is deleted (immediate). | Art. 7(3), 17 |
| Posts, comments, media | Until deleted by user or account. Comments in others' threads anonymised. | Contract |
| Private messages | Until deleted by the user. On account deletion, the user's messages are removed or anonymised. (Product decision: **legal review L7**.) | Contract / TDDDG |
| Moderation records (notices, decisions, statements of reasons, appeals) | **12 months after final decision**, then delete or anonymise. Aggregate statistics kept. | DSA Art. 20 six-month complaint window plus ODS [K] |
| Content preserved for law enforcement / orders | As specified in the order, otherwise ≤ 6 months | DSA Arts 9, 10, 18 [K] |
| Security logs (IP) | **7–14 days** unless tied to an incident | 6(1)(f), minimisation [K] |
| FCM / Web Push tokens | Until logout, uninstall, invalid token or opt-out | Necessity |
| Age-assurance artefacts | Result flag only. No raw ID or face data retained. | Minimisation |
| Event RSVP lists | Event end + 90 days, then aggregate | Minimisation |
| Support tickets | 12 months after closure | Legal claims |
| Consent records | Life of consent + 3 years | Art. 7(1) burden of proof; § 195 BGB limitation period [K] |
| Billing (future subscriptions) | Statutory commercial and tax retention (§ 147 AO / § 257 HGB, reportedly shortened to 8 years for accounting vouchers) | **Verify** [K] |
| Backups | Supabase point-in-time / backup window (plan-dependent); document it | **Verify plan** [K] |

### 3.7 DPIA (Art. 35): see section 13 for the screening conclusion

### 3.8 Data Protection Officer (Art. 37 GDPR and § 38 BDSG)

* **§ 38(1) sentence 1 BDSG:** a DPO is required if, as a rule, at least **20 persons** are constantly engaged in automated processing [S]. This is still in force as of Sept 2026 [S].
* **§ 38(1) sentence 2 BDSG:** a DPO is required **regardless of headcount** if the controller carries out processing **subject to a DPIA under Art. 35** [K].
* **Art. 37(1)(c) GDPR:** a DPO is required if core activities involve **large-scale processing of special categories** [K].
* **Political context:** the federal and state governments agreed on **4 Dec 2025** (Föderale Modernisierungsagenda) to abolish § 38(1). The coalition committee confirmed this on 2 July 2026. **No law was in force** as of the latest sources [S]. Art. 37 GDPR applies regardless.
* **Conclusion:** because a DPIA is mandatory (section 13), **appoint a DPO (an external DPO is fine) before launch.** Publish the contact details and notify the competent Land DPA (Art. 37(7)). **Launch-blocking.**

### 3.9 Processors and international transfers

**EU-US Data Privacy Framework (DPF), status December 2026**

* The Commission adequacy decision of July 2023 (Implementing Decision (EU) 2023/1795 [K]) **remains in force**.
* The **General Court dismissed *Latombe* (T-553/23) on 3 Sept 2025** [S].
* An **appeal is pending before the Court of Justice as C-703/25 P**, lodged 31 Oct 2025 [S]. Microsoft was admitted as intervener on 4 June 2026. **No hearing or AG opinion had been made public as of mid-November 2026** [S]. Commentators expect a ruling in 2027–2028 [S].
* **Practical rule:** use DPF where the US recipient is certified, **and** keep SCCs (Decision 2021/914) plus a transfer impact assessment as a fallback. Prefer EU-region hosting.

**UK:** the EU renewed both UK adequacy decisions on **19 Dec 2025, valid until 27 Dec 2031** [S, consistent across Commission press release ip_25_3059 and several firms].

| Vendor | Role | Data | Transfer mechanism (verified status) | Actions |
|---|---|---|---|---|
| **Supabase** (via Lovable Cloud) | Processor (or sub-processor of Lovable) | everything in Postgres, Auth, Storage, Realtime | Supabase Pte. Ltd. (Singapore) is the primary processor. Supabase, Inc. (US) provides support. **SCCs (2021/914)** for transfers to Singapore and the US. Supabase publishes a **TIA**. Sub-processors include AWS, Google, Fly.io. **No DPF certification found.** The FAQ says Supabase **does not guarantee data never leaves the selected region** [V, supabase.com]. | Choose an **EU region**. Supabase notes its "Europe" grouping also includes London and Zurich, so pick e.g. Frankfurt eu-central-1 if available [V/K]. Sign the DPA. File the TIA. Record sub-processors. |
| **Lovable** (Lovable Cloud, AI editor) | Processor for EU personal data per its DPA [V, lovable.dev] | app code, possibly production data and logs | Sub-processor list at trust.lovable.dev (**not accessible this session**). "EU inference" covers only AI model requests, **not** app data storage [V, docs.lovable.dev]. | Clarify the contract chain (Lovable then Supabase, or direct with Supabase). Get the sub-processor list, project region, DPA and TIA. **Legal review L9.** |
| **Google Firebase Cloud Messaging** | Processor (Firebase Data Processing and Security Terms) | FCM registration token, Firebase installation ID, notification payload | Google LLC is **DPF-certified (EU-US, Swiss-US, UK Extension)**. Firebase SCCs (Modules 2 and 3) also published [V, firebase.google.com]. | Accept the Firebase DPA terms. **No message content in payloads.** Disable Analytics/auto-collection. |
| **Google Sign-In** | Google is an **independent controller** for its account data; we receive the ID token | name, email, picture | DPF [V via the Firebase privacy page statement on Google LLC; K for the Identity product] | Disclose in the privacy notice. Optional feature. |
| **OpenStreetMap tiles** | Depends on host | user IP plus viewport (approximate location) | Under the OSMF tile usage policy, `tile.openstreetmap.org` must be used per policy. Reportedly, heavy use by distributed apps is **forbidden without permission**, and a valid User-Agent and attribution are required [S, operations.osmfoundation.org / OSM wiki]. OSMF is UK-based, and the UK is adequate until 2031 [S]. | **Do not use tile.openstreetmap.org in production.** Self-host vector tiles (e.g. Protomaps / OpenMapTiles on EU infrastructure) or use an EU tile provider with a DPA. Keep "© OpenStreetMap contributors" attribution (ODbL) [K]. |
| Email delivery, error monitoring, analytics, age-assurance vendor (TBD) | Processors | as configured | TBD | Choose EU-hosted vendors. DPA plus record of processing for each. |

### 3.10 Other GDPR deliverables

* Records of processing (Art. 30), mapped from the table in 3.1.
* Privacy notice (Arts 13/14) in German and English, also linked in-app and from the Play listing.
* Processor contracts (Art. 28).
* TOMs (Art. 32).
* Breach procedure with a 72-hour clock (Art. 33). The competent DPA is the Land authority where the company has its seat [K].
* Consent log.
* Legitimate-interest assessments for 6(1)(f) processing.
* **Digital Omnibus (GDPR amendments):** still a proposal. The Council agreed its position on 21 Oct 2026. Parliament had not adopted one and trilogues had not begun as of Nov 2026 [S]. **Plan on current GDPR.**

---

## 4. Digital Services Act (Regulation (EU) 2022/2065)

**Tier:** hosting service plus online platform. **Micro or small enterprise exemption likely applies (Art. 19).** Not a VLOP: the threshold is 45m average monthly active recipients [K].

* **Art. 19(1)** exempts micro and small online platforms from **Section 3 (Arts 20–28) except Art. 24(3)** [S].
* **Art. 19(2):** the exemption continues for **12 months after losing** micro/small status [S].
* **Art. 15(2):** micro and small enterprises are exempt from **Art. 15 transparency reports** unless they are VLOPs [S/V].
* **Germany:** the Digital Services Coordinator is the **Bundesnetzagentur** ("Koordinierungsstelle für digitale Dienste", Bonn) under the DDG [V].
  * BzKJ is responsible for Art. 28 matters [S].
  * BfDI is reportedly responsible for Art. 26(3) and Art. 28(2) [K].
* **Fines:** up to **6 % of worldwide annual turnover** (Art. 52) [S]. Domestic fine provisions are in § 33 DDG [V/S].

| Article | Obligation | Applies to us (micro/small)? | Product implementation |
|---|---|---|---|
| Art. 6 | Hosting safe harbour: no liability if, on actual knowledge, we act expeditiously | Yes (condition for liability shield) | Notice handling SLAs (e.g. 24 h for clearly illegal content, 7 days otherwise, as an internal target). |
| Art. 7 | Voluntary own-initiative moderation does not forfeit the safe harbour | Yes | Lets us proactively hash-match public uploads. |
| Art. 8 | No general monitoring obligation | Yes | n/a |
| Arts 9, 10 | Orders to act against illegal content or provide information: inform the authority and the user | **Yes** | Legal-request intake via a dedicated email. Templates to inform users. |
| **Art. 11** | Single electronic point of contact for authorities (MS, Commission, Board); publish it and its languages | **Yes** | Publish e.g. `dsa-authorities@<domain>` and languages **German + English** in the Impressum or Legal page. |
| **Art. 12** | Single point of contact for users: direct, rapid, electronic, user-friendly, **not solely automated** | **Yes** | `support@` plus an in-app contact form. A human responds. Published in the T&C and app. |
| Art. 13 | Legal representative | No (EU-established) | n/a |
| **Art. 14** | T&C must state restrictions, moderation policies, procedures, measures and tools incl. **algorithmic decision-making and human review**, and complaint handling. Clear, plain, machine-readable. Notify significant changes. Apply diligently, objectively and proportionately with regard to fundamental rights. | **Yes** | Community Guidelines plus a Moderation Policy page (incl. AI use). Changelog. In-app notification of material changes. |
| Art. 15 | Annual transparency report (templates in Implementing Reg. 2024/2835; reporting period 1 Jan–31 Dec; publish by end of February) [V/S] | **No** while micro/small (Art. 15(2)) | Still log the data the templates need from day 1, for growth and for Art. 24(3). |
| **Art. 16** | Notice-and-action: easy, electronic notices with reasons, exact URL, notifier name and email (except child-sexual-abuse offences), good-faith statement. Confirm receipt. Timely, diligent, objective decision. Inform notifier incl. use of automated means. | **Yes** | "Report" on every post, comment, profile, community, event, map pin **and message**. Web report form for non-users. Ticket ID plus status emails. |
| **Art. 17** | **Statement of reasons** to the affected user for removal, disabling, demotion, account suspension or termination, and monetisation restrictions. Content: what, scope, duration; facts; whether based on a notice; automated means; legal or T&C ground; redress. | **Yes** | Template-driven SoR generated on every action, delivered in-app and by email. Lists redress (internal appeal, ODS body, court). |
| **Art. 18** | Notify law enforcement of suspected criminal offences threatening life or safety | **Yes** | Escalation runbook. In Germany, reportedly the **BKA** receives these [K]. 24/7 on-call after launch. |
| Art. 19 | Micro/small exemption from Section 3 except Art. 24(3) | Determines tier | Keep a size assessment on file (headcount, turnover, linked enterprises). |
| Art. 20 | Internal complaint-handling for 6 months after decision; free; electronic; not solely automated | Exempt, **but implement anyway** (UK OSA s.21 and the Play UGC policy require complaint routes [K/V]) | "Appeal" button in each statement of reasons. Second human reviewer. |
| Art. 21 | Out-of-court dispute settlement: inform users; engage in good faith | Exempt | Mention certified ODS bodies in the SoR template anyway (low cost). |
| Art. 22 | Trusted flaggers: priority processing | Exempt | Priority queue flag ready. |
| Art. 23 | Measures against misuse: suspend repeat posters of manifestly illegal content and repeat abusive notifiers, after warning; policy in the T&C | Exempt, **implement anyway** (Play UGC "timely action") | Strike system with warnings. |
| Art. 24(1)–(2) | Extra reporting; **publish average monthly active recipients (AMAR) every 6 months** | **Exempt** (micro/small) [S] | Compute AMAR monthly internally. |
| **Art. 24(3)** | Provide AMAR to the DSC or Commission **on request** | **Yes** [S] | Keep the AMAR calculation method documented. |
| Art. 24(5) | Submit statements of reasons to the DSA Transparency Database | Exempt | Design SoR records to match the database schema for later. |
| Art. 25 | No dark patterns | Exempt under DSA, **but** GDPR Arts 5(1)(a) and 25, UCPD and EDPB deceptive-design guidance apply | Symmetric consent buttons. No confirm-shaming. Easy deletion and unsubscribe. |
| Art. 26(1)–(2) | Ad transparency per ad (it is an ad; on whose behalf; who paid; main parameters and how to change them); a function for users to declare commercial communications | Exempt, **implement at ads launch** | "Sponsored" label, advertiser and payer fields, "Why this ad". "Paid partnership" toggle on posts (also § 6 DDG / § 5a UWG). |
| **Art. 26(3)** | **No ads based on profiling using special categories** (Art. 9 GDPR) | Exempt under DSA, but GDPR Art. 9 effectively prohibits it anyway, so **comply** | Contextual ads only. Art. 9 fields never reach the ad system. |
| Art. 27 | Recommender transparency: main parameters in T&C; options to modify | Exempt, **recommended** | "How your feed works" page plus chronological option. |
| Art. 28 | Minors: high level of privacy, safety and security; no profiling ads to minors | Exempt (micro/small). **JuSchG § 24a mirrors Art. 28(1) and applies once beyond micro/small** [S] | 18+ policy plus age assurance roadmap (see 6.6, 8). |
| Arts 29–32 | Marketplaces enabling B2C distance contracts (trader traceability) | Exempt (micro/small, Art. 29). Probably N/A for a directory without transactions. | Re-assess when the business directory launches. |

---

## 5. Germany: DDG and Impressum

**§ 5 DDG** replaced § 5 TMG on 14 May 2024 [V/S]. Mandatory Impressum (**Anbieterkennzeichnung**) for commercial digital services [K for the field list]:

* name and **ladungsfähige Anschrift** (a P.O. box is not enough)
* legal form and **authorised representative(s)**
* quick electronic contact: **email**, plus a second quick channel (phone or contact form)
* register court and register number
* **USt-IdNr.** (or Wirtschafts-IdNr.) if any
* share capital if stated
* supervisory authority, if a licensed activity applies

The Impressum must be **easily recognisable, directly reachable and permanently available**: on the web, in the PWA, **in the Android app**, and linked from the Play listing. § 18(2) MStV adds a named responsible person if journalistic-editorial content (blog/magazine) is published [S].

**Commercial communications:** under **§ 6 DDG** these must be clearly identifiable and the sender identifiable [S].

**DSA enforcement under the DDG:**
* BNetzA's Koordinierungsstelle für digitale Dienste is the DSC [V].
* BzKJ handles Art. 28 [S].
* Fine provisions are in **§ 33 DDG** [V].
* The DDG was reportedly amended again on 12 May 2026 [S]. **Re-check the current text.**

---

## 6. Germany: telecoms, privacy, youth protection, consumer law, accessibility, copyright, advertising

### 6.1 TDDDG § 25: device storage and access (web, PWA, Android)

**§ 25(1) TDDDG:** storing or accessing information on the user's terminal equipment requires **consent**, except:
* (2) Nr. 1: solely to transmit a message.
* (2) Nr. 2: **strictly necessary** to provide a digital service the user **explicitly requested** [V for structure via gesetze-im-internet.de; K for exact wording].

The rule covers cookies, localStorage, IndexedDB, Service-Worker caches, **Android app storage, reading device identifiers (Advertising ID), and SDKs**. The TDDDG was last amended by Art. 3 of a law of **10 March 2026** [S]. **Check what changed.**

| Item | Classification | Action |
|---|---|---|
| Auth session token, CSRF, language preference | Necessary (Nr. 2) | No banner needed |
| PWA service worker / offline cache | Necessary if it serves app functionality the user uses | Document it |
| FCM token / Firebase Installation ID; Web Push subscription | Necessary **after** the user opts into notifications [K] | Ask permission in context |
| Google Sign-In scripts/cookies | Necessary only **after the user clicks** Google Sign-In | Lazy-load |
| Analytics, crash reporting with IDs, A/B tools, Advertising ID, ad SDKs | **Consent** | Avoid at launch, or use a consent management tool with an equal "Reject" option |

### 6.2 TKG: is in-app messaging a NI-ICS? Notification duty?

* **Definition and exception.** Since 1 Dec 2021, online communication services such as messengers and email count as **number-independent interpersonal telecommunications services (NI-ICS)**. They are **excluded only if interpersonal communication is "a minor ancillary feature intrinsically linked to another service"** (§ 3 Nr. 24 TKG). The **Bundesnetzagentur published a classification guidance paper (Hinweispapier NI-ICS) in June 2025**, with an English version in July 2025 [V].
* **Applied to this product.** A 2022 study for BNetzA notes that social-network DMs (e.g. Instagram) **cannot always be classified on technical criteria alone** [S]. Here real-time 1:1 and group chat is marketed as a core feature, so we assess a **material risk of NI-ICS classification**. **Legal review L2.**
* **Notification duty: not required.** **§ 5 TKG exempts NI-ICS from the BNetzA notification duty (Meldepflicht)**. BNetzA states messengers and email services "are expressly exempted ... and therefore not subject to notification from 1 Dec 2021" [V, bundesnetzagentur.de]. **No notification is needed.**
* **Other obligations can still apply to NI-ICS.** BNetzA itself says "certain obligations under the TKG (e.g. Part 10 TKG) and the TTDSG (e.g. § 3)" may apply [V]. Part 10 covers public safety: technical protective measures, a security concept and incident reporting (§§ 165–168 TKG) [S]. Customer-data and lawful-access obligations are also possible [K]. **Legal review L2.**

### 6.3 NIS2 / BSIG (flag)

* **NIS2 Art. 2(2)(a)** applies **"regardless of size"** to providers of publicly available electronic communications services [S]. Whether an NI-ICS is such a service per the EECC definition is our reading [K].
* The **German NIS2 implementation (new BSIG) applies from 6 Dec 2025** [S]. Telecom-service providers with **fewer than 50 staff** become **"wichtige Einrichtungen"** (§ 28(2) BSIG) [S]. That brings BSI registration and TKG §§ 165–168 security duties [S].
* **If** the chat is an NI-ICS, these could apply even to a micro start-up. **Legal review L3. Potentially launch-blocking.**

### 6.4 TDDDG § 3 (secrecy of communications) and moderating private messages

* **Scope.** § 3 TDDDG binds providers of commercially offered telecom services and those who participate in providing them [S]. If the chat is an NI-ICS, the **content and circumstances of private messages are protected**.
* **What it forbids.** Providers may **not obtain knowledge beyond what is necessary** for the service, including protection of technical systems (§ 3(3)) [S/K]. Breach is a criminal offence risk (§ 206 StGB) [K].
* **Consequences for moderation design:**
  * **No automated scanning or AI classification of private message content at launch.**
  * Moderate DMs **only on user report**. The reporting participant forwards the specific messages, and the report UI states what is shared.
  * Spam controls on **metadata and rate limits** only (e.g. new account mass-messaging).
  * Public content (posts, public communities, profiles) is not protected by telecom secrecy. It may be scanned (DSA Art. 7, GDPR 6(1)(f)), e.g. with hash matching against known CSAM.
* **CSAM interim derogation.** Regulation (EU) 2021/1232 permits voluntary CSAM detection by NI-ICS providers. According to secondary sources it **lapsed on 3 Apr 2026 and was reinstated in narrowed form from end of July 2026, valid to 3 Apr 2028** [S]. Verify on EUR-Lex before using it. It is **not** recommended at launch without counsel.
* **End-to-end encryption.** Defer it, and decide it consciously. It improves confidentiality but makes report-based moderation depend on client-side forwarding.

### 6.5 NetzDG after the DSA

The NetzDG was **largely repealed by the DDG** (Art. 29 of the law of 6 May 2024). §§ 2, 3, 3a–3f and others are marked "aufgehoben". A residual duty remains to name a **domestic authorised recipient (Zustellungsbevollmächtigter)** for social-network providers whose country of establishment under § 2 DDG is not another Member State [S, gesetze-im-internet.de and consolidations]. **For a German-established operator, the company's own address serves.** Confirm (L13). **NetzDG complaint-handling and reporting duties no longer apply. The DSA replaces them.**

### 6.6 Youth protection: JuSchG § 24a and JMStV

* **JuSchG § 24a (precautionary measures).**
  * Amended by the DDG (in force 15 May 2024) to implement **Art. 28(1) DSA**. It now targets **online platforms accessible to minors** [S, BzKJ / Bundestag].
  * Per **BzKJ**, the former **1 million-user threshold no longer applies** under the DSA framework. Obligations reach platforms **outside the Art. 19 micro/small carve-out** [S].
  * Measures include notice-and-action, **age verification**, safe default settings and help/advice references [S].
  * Enforced by **BzKJ / KidD** (advice first, then orders and fines; § 24b) [S].
  * **Applies to us once we exceed small-enterprise size.** Until then it does not, but the 18+ policy needs real age assurance to be credible.
* **JMStV.**
  * § 4: absolutely prohibited content, which the Community Guidelines must ban [K].
  * § 5: development-impairing content.
  * § 7: youth-protection officer (Jugendschutzbeauftragter) for commercial providers of generally accessible telemedia **containing development-impairing or youth-endangering content**. Providers with <50 employees or <10m monthly accesses can instead join a self-regulation body such as the FSM [K].
  * The **6th Media Amendment Treaty** (6. MÄStV) was **scheduled to enter into force on 1 Dec 2025** [S]. It adds **OS-level youth-protection devices** (obligations on OS providers, not on us) and extends the JMStV to **"interaction risks"** (cyber-bullying, grooming) [S].
  * **Action:** ban adult/pornographic and other § 4 content in the Guidelines; get counsel's view on § 7 (L12).
* **Age of digital consent in Germany:** 16 [K].

### 6.7 Consumer law (free service now, subscriptions later)

* **Free service paid with data.** A free service is still a consumer contract on digital products where the consumer provides personal data beyond what is needed for performance (**§§ 327 ff. BGB**, conformity and **update obligations**) [K]. Draft T&Cs accordingly. **Legal review L10.**
* **Subscriptions (later):**
  * **§ 312j(3) BGB "button solution":** the order button must read **"zahlungspflichtig bestellen"** or an unambiguous equivalent, otherwise no contract forms [V].
  * **§ 312k BGB cancellation button:** a **"Verträge hier kündigen"** button leads to a confirmation page with a **"jetzt kündigen"** button, and the cancellation must be confirmed in text form. If missing, the consumer may terminate at any time without notice [V].
  * **New withdrawal button, § 356a BGB:** implements Directive (EU) 2023/2673. **Mandatory since 19 June 2026** for online B2C contracts with a statutory withdrawal right ("**Vertrag widerrufen**"). More information duties reportedly apply from 27 Sept 2026 [S, IHK/EVZ].
  * **Android:** in-app digital subscriptions fall under Google Play's Payments policy and Play Billing [K]. Design the cancel and withdraw flows on both web and Play.

### 6.8 Accessibility: BFSG / European Accessibility Act

* The **BFSG** has applied since **28 June 2025** [S/V].
* **Micro-enterprises providing services are exempt.** That means fewer than 10 employees **and** turnover or balance sheet of at most EUR 2m [S].
* **Scope beyond micro size is uncertain.** It turns on whether the service is an "e-commerce service" and whether the chat is an "electronic communications service" in scope [K]. **Legal review L11.**
* **Action anyway:** build to **WCAG 2.1 AA / EN 301 549** from day 1 (cheaper than retrofitting; Play and UK users benefit) and publish an accessibility statement when the exemption ends.

### 6.9 UrhDaG (German implementation of DSM Art. 17)

* **Scope test (§ 2(1)):** does the service's main purpose include storing and publicly sharing a large amount of user-uploaded copyrighted content that it organises and promotes for profit? For a community network this is **borderline. Legal review L14.**
* **Start-up provider (§ 2(2)):** EU turnover up to **EUR 10m** and available in the EU for **less than 3 years**. Exempt from the § 7(1) pre-emptive blocking ("upload filter") duty while **average monthly unique visitors do not exceed 5 million** (§ 7(4)) [V via gesetze-im-internet.de].
* **Small provider (§ 2(3)):** EU turnover up to **EUR 1m**. Rebuttably presumed exempt from § 7(1) (§ 7(5)) [V].
* **Other duties remain** if in scope: best-efforts licensing, notice and takedown, user complaints, statutorily permitted uses [S].
* **Action:** copyright notice form (can reuse the DSA Art. 16 flow), repeat-infringer policy, music/video upload limits at launch.

### 6.10 Advertising and labelling (UWG, DDG)

* **§ 5a(4) UWG:** the commercial purpose must be disclosed. It is presumed where consideration was received [S]. **§ 6 DDG** also applies [S]. OLG Bamberg (24 Oct 2025) held that § 6 DDG does not displace § 5a UWG [S].
* **Action:**
  * "Paid partnership / Ad" label tool for creators.
  * Platform ads labelled "Anzeige / Sponsored".
  * No disguised ads in the business directory.
  * Email and push marketing only with consent (§ 7 UWG) [K].
  * Prohibit **political ads** at launch to avoid Reg. (EU) 2024/900 duties [K].

---

## 7. United Kingdom

### 7.1 UK GDPR / DPA 2018

* **Territorial scope.** An EU controller offering services to UK users is subject to UK GDPR (Art. 3(2)) [K].
* **UK representative (Art. 27 UK GDPR).** Likely required. The exemption for occasional processing without large-scale special categories probably does not fit [K]. **Legal review L15.**
* **Data flows.** UK to EU transfers are covered by UK adequacy regulations [K]. EU to UK transfers are covered by **EU adequacy until 27 Dec 2031** [S].
* **Data (Use and Access) Act 2025** amendments: check commencement status [K].
* **ICO Age Appropriate Design Code** applies if children are likely to access the service [K].

### 7.2 Online Safety Act 2023 (status late 2026)

* **In scope.** A user-to-user service has "links with the UK" if it has a **significant number of UK users** or the **UK is a target market** [V, legislation.gov.uk / Ofcom]. Targeting the UK diaspora makes the UK a target market. Weak geo-blocking does not take a service out of scope [V].
* **Duties in force.** Illegal-harms duties have been in force since March 2025, and child-protection duties since mid-2025. A 2026 Ofcom bulletin describes them as in force for "just over a year" and "around nine months" respectively [V].
* **What we must do:**
  * **Illegal content risk assessment** (record kept, reviewed at least annually) and illegal-content safety duties: proportionate systems, swift takedown, user reporting, complaints procedures, and regard to freedom of expression and privacy [V/K].
  * **Children's access assessment.**
    * A service can conclude children **cannot normally access** it **only** if it uses **"highly effective age assurance"** with effective access controls [V].
    * **Self-declaration, tick boxes and "18+ in our T&C" are explicitly insufficient** [V].
    * Highly effective age assurance must be **technically accurate, robust, reliable and fair** [V].
    * Without it, we must run a **children's risk assessment** and comply with the **Protection of Children Codes** [V/K].
    * The outcome must be recorded and **repeated at least annually** [V].
  * **Ofcom monitoring.** Ofcom formally notified certain services on 1 Apr 2026 to submit risk-assessment records [V]. In June 2026 it asked services to update assessments for new **priority offences** [V]. Ofcom's roadmap runs to May 2027 [V].
  * **Fees.** The fee regime is live for 2026/27 (tariff 0.02232 %). The **£250m qualifying worldwide revenue threshold** means **no fee for us** [V].
* **Decision needed before UK availability:**
  * **(a)** Deploy highly effective age assurance for UK users (e.g. facial age estimation or ID by a certified vendor). This avoids children's duties but illegal-content duties remain.
  * **(b)** Accept "children can access" and implement the children's codes.
  * **(c)** **Delay UK launch.**
  * **Launch-blocking for the UK.**

---

## 8. Switzerland and Norway

**Switzerland (revFADP, in force since 1 Sept 2023 [K])**

* Applies to processing with effects in Switzerland [K].
* "Sensitive data" includes **racial or ethnic origin and religious views** [K].
* DPIA where high risk (Art. 22) and breach notification to the FDPIC (Art. 24) [K].
* Criminal fines of **up to CHF 250,000 on responsible individuals** [K].
* **Art. 14 Swiss representative.** Required for foreign private controllers only if **all** conditions are met: offering services to or monitoring persons in CH, **extensive**, **regular**, and **high risk** [S, FDPIC/edoeb.admin.ch]. High risk is assessed on gross risk before mitigation [S]. With Art. 9-type data this **may be met. Legal review L16.**
* Switzerland recognises the EU/EEA as adequate [K]. A Swiss-US DPF exists (reportedly effective 15 Sept 2024) [K].
* Monitor the Swiss draft law on communication platforms (a DSA-like regime) [K].

**Norway (EEA)**

* GDPR applies through the EEA Agreement (Personopplysningsloven). The regulator is Datatilsynet [K].
* EEA incorporation status of the **DSA** is **unverified**. **Legal review L17.**
* Treat Norway like an EU Member State for GDPR.

---

## 9. EU AI Act (Reg. (EU) 2024/1689) and GDPR Art. 22

* **AI Act amendments (Digital Omnibus on AI).** Adopted as **Reg. (EU) 2026/1744**, in force **27 July 2026** [S, consistent across several sources].
  * Annex III high-risk obligations postponed to **2 Dec 2027**. Annex I to 2 Aug 2028.
  * **Article 50 transparency obligations apply since 2 Aug 2026.**
  * Grace period for Art. 50(2) machine-readable marking for generative systems already on the market ended **2 Dec 2026** [S].
* **Risk class of AI-assisted moderation.** Classifiers for spam, toxicity and nudity are **not prohibited and not Annex III high-risk**, so minimal or limited risk [K].
* **Prohibited practice to design out.** **Biometric categorisation** that infers race or religion from user photos is **prohibited** (Art. 5(1)(g)) [K]. Never use vision models that tag ethnicity.
* **Article 50, applied to us:**
  * (1) If we deploy an **AI chatbot or support assistant**, users must be told they are interacting with AI.
  * (2)/(4) If we let users **generate images or text with AI**, outputs need machine-readable marking (provider duty, usually the model vendor). Deepfakes and AI text published on matters of public interest need disclosure (deployer duty).
  * Pure moderation classifiers trigger no Art. 50 duty [S/K].
* **Other AI Act and Play points:**
  * **AI literacy (Art. 4)** for staff using AI tools [K]. Check whether 2026/1744 amended it.
  * **Google Play** now applies its **User Data requirements to third-party AI integrations** (July 2026 policy clarification) [V/S].
* **GDPR Art. 22.** Account suspensions or bans that are **solely automated** and significantly affect users are restricted.
  * Keep **human review** before account-level sanctions.
  * Disclose automated means in the DSA Art. 17 statement of reasons and Art. 14 T&C.
  * Offer an appeal.
  * Content-level auto-removal of clearly illegal material (e.g. known-CSAM hash matches) is acceptable with logging and appeal [K].
* **DPIA:** AI moderation of user content is a DSK "Muss-Liste" item (see section 13).

---

## 10. Google Play and Android

| Requirement | Verified current rule | Product / process implementation |
|---|---|---|
| **Target API level** | **Since 31 Aug 2026, new apps and app updates must target Android 16 (API level 36) or higher.** Existing apps must target ≥ API 35 to stay available to new users on newer Android versions. The optional extension ran to **1 Nov 2026 and has lapsed**. Wear OS / Automotive need API 35; TV / XR need API 34 [V, support.google.com 11926878 and developer.android.com target-sdk]. | `targetSdk ≥ 36`, `compileSdk ≥ 36` (the app targets and compiles against 37, `app/android/variables.gradle`). Test Android 16 behaviour changes. **16 KB memory page-size support** is required for apps targeting Android 15+ with native code [V]. Plan for the next annual bump (expected around Aug 2027; not yet announced on official pages [S]). |
| **Closed testing (personal accounts)** | Personal developer accounts **created after 13 Nov 2023** must run a closed test with **at least 12 testers opted in continuously for at least 14 days** before applying for production [V, support.google.com 14151465]. The minimum was lowered from 20 [S]. Reportedly not applicable to organization accounts [S, unverified on the official page]. | **Register an Organization account for the company** (needs the company's verified legal details; D-U-N-S number [K]). If a personal account is used, recruit 15+ testers to buffer drop-outs. |
| **Android developer verification (sideloading)** | **Sept 30, 2026:** enforcement live for participating stores in **Brazil, Indonesia, Singapore, Thailand**, on certified devices running **Android 8 (API 26)+** [V, android-developers.googleblog.com / developer.android.com]. **2027:** global expansion. Google's distributor page says roll-out **starts January 2027 with 7 participating stores** (Google Play, Galaxy Store, Honor, OPPO, Xiaomi, Transsion, vivo) and that protections will be **in effect for other stores by March 2027** [V/S]. Other Google pages only say "2027 and beyond", so watch for changes. **ADB installs are exempt** [V]. An **"advanced flow"** lets users install unverified apps [V/S]. A **limited-distribution account** (students/hobbyists, **up to 20 devices**, no ID, no fee) exists [V/S]. A full-distribution Android Developer Console account costs **USD 25** [S]. Play apps had to be registered by **30 Sept 2026** [S]. | **Test-APK impact:** no enforcement in DE/EU in Dec 2026. Expect certified devices to require the **package name to be registered to a verified developer** from **2027** (sideload or other stores). **Action:** verify the developer identity now, **register the package name and signing key**, and distribute tests via **Play internal/closed testing** rather than raw APKs. Use ADB for dev devices. |
| **UGC policy** | Users must **accept terms or a user policy before creating or uploading UGC** (no skipping). **Robust, effective, ongoing moderation.** **In-app reporting of users and content.** **In-app blocking of users.** One-to-one features (DMs) must support blocking. Timely action on reports. Incidental sexual content must be hidden behind filters needing ≥2 user actions [V, support.google.com 9876937 / 12923286]. | Terms gate at first post. Report and block on every surface. Moderation SLAs and logs. Ban sexual content outright at launch (simpler). |
| **Child Safety Standards policy** | Applies to **Social and Dating category apps**, whether or not children use them. Requires: **published standards prohibiting CSAE**, an **in-app feedback/reporting mechanism**, **addressing CSAM**, **compliance with child-safety laws**, and a **designated CSAM point of contact in Play Console**. Non-compliance means removal [V, support.google.com 14747720]. | Publish "Child Safety Standards" page. Name the contact in Play Console. CSAM escalation (NCMEC/BKA/IWF route) runbook. Hash-matching on public uploads. |
| **July 2026 policy update** | Minor-protection requirements for **anonymous/random chat** apps (effective **26 Aug 2026**). User Data policy covers **third-party AI integrations**. Unrated apps not allowed [V/S, support.google.com 17134731]. | We are not an anonymous/random chat app. Complete the content-rating questionnaire. Declare AI vendors in Data safety. |
| **Account deletion** | Apps with account creation must let users **delete the account in-app and via a web link**, declared in the **Data safety form**. Associated data must be deleted. **Freezing/deactivation is not deletion.** Retention for legal/security reasons is allowed if disclosed [V, support.google.com 13327111]. | "Delete account" in Settings plus `https://<domain>/delete-account` (names the app and developer as on Play). |
| **Data safety section** | Declare all collection and sharing, including SDKs (FCM, Google Sign-In), encryption in transit, and deletion [V]. | Fill from the 3.1 table. Keep it in sync with the privacy policy. |
| **Photo & Video permissions** | Apps targeting Android 13+ may request **READ_MEDIA_IMAGES / READ_MEDIA_VIDEO only for core, persistent/frequent need, with a Play Console declaration**. Others must use the **Android Photo Picker** (or system picker) [V]. | Use the **Photo Picker** only. Remove READ_MEDIA_* from the manifest. |
| **Location permissions** | Background location only for core functionality, with a declaration, prominent disclosure and a video [V]. Preview: Android 17 **location button** for one-time requests (reportedly effective 27 Jan 2027) and a **precise-location declaration** [S, "Preview" pages, verify]. | **No location permission at launch** (manual city choice). If "near me" is added: foreground **COARSE** only, one-time, rounded on device. |
| **POST_NOTIFICATIONS** | Android 13 (API 33)+ requires a **runtime permission** for notifications [K, developer.android.com, not re-verified this session]. | Ask in context (e.g. after first DM or RSVP). Respect denial. |
| **Families policy** | Not applicable if the target audience is **18+ only** [K]. | Set the target age group to 18+. Do not market to children. |
| **Payments (future)** | Digital subscriptions sold in-app on Android fall under Google Play Billing / Payments policy, with EEA alternatives [K]. | Decide web-only vs Play Billing before monetising. |

---

## 11. Master table

**Launch-blocking key:**
* **Yes:** before any public EU launch.
* **Yes-UK:** before UK availability.
* **Yes-Play:** before Play production release.
* **No:** can follow launch.
* **Cond.:** depends on a legal-review outcome.

| # | Requirement | Source | Applies? | Product implementation | Launch-blocking? |
|---|---|---|---|---|---|
| 1 | Verified operator identity and Impressum | § 5 DDG [V/K] | Yes | Impressum on web, PWA and Android app. Data from the commercial register. | **Yes** |
| 2 | Privacy notice (DE/EN), RoPA, LIAs | Arts 13, 30, 6(1)(f) GDPR | Yes | Generated from 3.1. Linked everywhere. | **Yes** |
| 3 | Lawful-basis design per activity | Art. 6 GDPR | Yes | Table 3.1 implemented (consents, toggles). | **Yes** |
| 4 | Art. 9 explicit-consent design (ethnicity/heritage/religion/community membership) | Art. 9(1), 9(2)(a); C-252/21 [S]; C-184/20 [K] | Yes | Optional fields, separate consent, private defaults, hide-membership, no secondary use. | **Yes** |
| 5 | DPIA completed before processing | Art. 35 GDPR; DSK Muss-Liste [S] | Yes (mandatory) | See section 13. | **Yes** |
| 6 | DPO appointed and notified | § 38(1) S.2 BDSG [K]; Art. 37 [K] | Yes | External DPO. Contact published. | **Yes** |
| 7 | Processor DPAs and transfer documentation (Supabase, Lovable, Google, tiles, email) | Arts 28, 44–46 GDPR; DPF [S]; SCCs | Yes | EU region. Signed DPAs. TIAs. Sub-processor register. | **Yes** |
| 8 | Map tiles not from tile.openstreetmap.org at scale | OSMF tile policy [S] | Yes | Self-hosted or EU tile provider. Attribution. | **Yes** (policy/blocking risk) |
| 9 | Device storage consent regime | § 25 TDDDG [V/K] | Yes | No trackers at launch. Lazy-load Google Sign-In. Consent tool only if analytics added. | **Yes** |
| 10 | Data-subject-rights tooling (export, delete, withdraw) | Arts 15–21 GDPR | Yes | Self-service export and deletion. DSAR inbox. | **Yes** |
| 11 | Retention schedule and deletion jobs | Art. 5(1)(e) GDPR | Yes | Cron jobs per 3.6. | **Yes** (documented); No (fine-tuning) |
| 12 | Security (RLS, encryption, access logs, breach plan) | Arts 32–34 GDPR | Yes | Supabase RLS audit. Pen-test before launch. | **Yes** |
| 13 | DSA points of contact (authorities and users) | Arts 11, 12 DSA | Yes | Publish emails and languages (DE/EN). Human-answered. | **Yes** |
| 14 | DSA-compliant T&C and Community Guidelines (incl. AI/automated moderation disclosure) | Art. 14 DSA | Yes | Plain-language T&C. Moderation policy page. Change notices. | **Yes** |
| 15 | Notice-and-action on every surface (incl. non-user web form) | Art. 16 DSA | Yes | Report buttons. Ticketing. Confirmations and decisions. | **Yes** |
| 16 | Statements of reasons | Art. 17 DSA | Yes | Auto-generated SoR with redress info. | **Yes** |
| 17 | Criminal-offence (threat to life/safety) escalation | Art. 18 DSA | Yes | Runbook. Authority contact (BKA [K]). | **Yes** |
| 18 | Orders from authorities | Arts 9, 10 DSA | Yes | Legal-request intake and user notification. | **Yes** (process) |
| 19 | Internal appeals, misuse/strike policy | Arts 20, 23 DSA (exempt if micro/small); Play UGC [V]; OSA [V/K] | Practically yes | Appeal button. Second-reviewer workflow. Strike system. | **Yes** (via Play/OSA) |
| 20 | Size (micro/small) assessment on file | Art. 19 DSA; Rec. 2003/361 [S] | Yes | Annual check incl. linked/partner enterprises. | **Yes** |
| 21 | AMAR available on request | Art. 24(3) DSA [S] | Yes | Monthly computation stored. | No |
| 22 | Transparency report | Art. 15 DSA; Impl. Reg. 2024/2835 [V/S] | No while micro/small | Log template fields from day 1. | No |
| 23 | Ads transparency and no special-category profiling | Art. 26(1)–(3) DSA; Art. 9 GDPR | At ads launch | Labels, "why this ad", contextual only. | No (Yes at ads launch) |
| 24 | Recommender transparency / non-profiled option | Art. 27 DSA (exempt) | Recommended | "How your feed works". Chronological toggle. | No |
| 25 | Minors protection (18+ enforcement) | Art. 28 DSA / § 24a JuSchG (when > small) [S] | Later / partially | Age gate now. Age-assurance vendor roadmap. | No (EU micro); **Yes-UK** |
| 26 | Messaging classification (NI-ICS) and downstream duties | § 3 Nr. 24 TKG; BNetzA Hinweispapier [V] | Cond. | Legal opinion. If NI-ICS: § 3 TDDDG secrecy, TKG Part 10. | **Cond.** |
| 27 | TKG notification | § 5 TKG [V] | **No** (NI-ICS exempt) | None | No |
| 28 | NIS2 / BSIG registration and security duties (if NI-ICS) | NIS2 Art. 2(2)(a) [S]; § 28(2) BSIG [S] | Cond. | Legal opinion. Possible BSI registration and TKG §§ 165–168 security concept. | **Cond.** |
| 29 | No scanning of private messages; report-based DM moderation | § 3 TDDDG [S/K]; Reg. 2021/1232 [S] | Yes (precautionary) | DM report flow shares selected messages only. Metadata-based spam limits. | **Yes** |
| 30 | NetzDG | NetzDG (largely repealed) [S] | Residual only | Domestic service address (own seat). | No |
| 31 | JMStV prohibited content banned; § 7 youth-protection officer assessment | JMStV §§ 4, 5, 7 [K]; 6. MÄStV [S] | Yes / Cond. | Guidelines ban porn and § 4 content. Counsel view on § 7 / FSM membership. | **Yes** (guidelines); Cond. (§ 7) |
| 32 | Subscriptions: order button, cancellation button, withdrawal button | §§ 312j, 312k BGB [V]; § 356a BGB [S] | Later | Exact button labels. Confirmation pages. | No (Yes at monetisation) |
| 33 | Digital-product contract rules for "free" service paid with data | §§ 327 ff. BGB [K] | Likely | T&C conformity and update clauses. | **Yes** (T&C) |
| 34 | Accessibility | BFSG / EAA [S] | Exempt while micro (services) | WCAG 2.1 AA build target. Statement later. | No |
| 35 | Copyright (UrhDaG) | UrhDaG §§ 2, 7 [V] | Cond. (scope); start-up exemption from filters | Copyright notice flow. Repeat-infringer policy. | No (process at launch recommended) |
| 36 | Advertising labelling, email/push marketing consent | § 6 DDG, § 5a(4) UWG [S]; § 7 UWG [K] | Yes | "Paid partnership" tool. Ad labels. Double opt-in. | No (Yes for creator tools) |
| 37 | AI moderation: no biometric race/religion inference; human review for bans; Art. 50 notices if chatbot or gen-AI | AI Act Arts 5, 50 [K/S]; Reg. 2026/1744 [S]; Art. 22 GDPR | If AI used | Human-in-the-loop. Disclosure. Vendor DPAs (EU inference). | **Yes** (if AI used at launch) |
| 38 | UK GDPR representative; UK privacy notice | Art. 27 UK GDPR [K] | Likely | Appoint UK rep before UK launch. | **Yes-UK** |
| 39 | OSA illegal-content risk assessment and safety duties, reporting and complaints | OSA 2023 [V] | Yes if UK users targeted | Risk assessment record. UK-compliant reporting/complaints. | **Yes-UK** |
| 40 | OSA children's access assessment / highly effective age assurance (or children's risk assessment + codes) | OSA 2023; Ofcom guidance [V] | Yes | Choose option (a), (b) or (c) in 7.2. | **Yes-UK** |
| 41 | Swiss revFADP compliance; Art. 14 representative check | revFADP [K]; FDPIC [S] | Yes if CH launched | Swiss privacy addendum. Rep if conditions met. | **Cond.** (CH) |
| 42 | Norway: GDPR via EEA; DSA incorporation status | EEA [K] | Yes | Treat as EU. Verify DSA status. | No |
| 43 | Play: target API 36 | Play target API policy [V] | Yes | targetSdk ≥ 36 (app: 37); 16 KB pages. | **Yes-Play** |
| 44 | Play: 12 testers × 14 days (personal accounts) | Play Console Help [V] | If personal account | Prefer an organization account. | **Yes-Play** (if personal) |
| 45 | Play: UGC policy (terms gate, report, block, moderation) | Play DPP UGC [V] | Yes | As above. | **Yes-Play** |
| 46 | Play: Child Safety Standards (published standards, CSAM contact) | Play policy [V] | Yes (Social) | Standards page plus Play Console contact. | **Yes-Play** |
| 47 | Play: account deletion in-app plus web link; Data safety form | Play User Data policy [V] | Yes | Deletion page. Data safety answers. | **Yes-Play** |
| 48 | Play: Photo Picker instead of READ_MEDIA_* | Play photo/video policy [V] | Yes | Photo Picker. | **Yes-Play** |
| 49 | Play: location / notification permissions | Play location policy [V]; Android 13 notifications [K] | Yes | No location permission. Contextual notification prompt. | **Yes-Play** |
| 50 | Developer verification / package registration for sideloaded test APKs | Android developer verification [V/S] | From 2027 (globally) | Verify identity. Register package and key. Use Play testing tracks. | No (now); Yes for 2027 APK distribution |

---

## 12. Items requiring qualified legal review

| ID | Question | Why it matters |
|---|---|---|
| **L1** | Does membership of the network itself (and of diaspora or country communities) reveal ethnic origin under Art. 9 (C-252/21, C-184/20)? Can explicit consent at sign-up be "freely given" (Art. 7(4)) where the processing is inherent to the requested service? Would another Art. 9(2) ground be better? | Determines the consent architecture and the DPIA risk level. |
| **L2** | Is the 1:1 and group chat an **NI-ICS** (§ 3 Nr. 24 TKG, BNetzA Hinweispapier 2025) or a minor ancillary feature? If NI-ICS: which TKG Part 10 duties, customer-data and lawful-access duties, and **§ 3 TDDDG** limits apply? | Messaging architecture and moderation of DMs. |
| **L3** | If NI-ICS: are we a **"wichtige Einrichtung"** under § 28(2) BSIG / NIS2 regardless of size? Is BSI registration needed? What security concept is required? | Potential launch blocker. |
| **L4** | Micro/small status under Rec. 2003/361 including **linked and partner enterprises** (founders' other companies, investors). | Decides the DSA Section 3, Art. 15, BFSG and JuSchG § 24a exemptions. |
| **L5** | Lawful basis for **personalised feed ranking** (6(1)(b) vs (f) vs (a)) and for moderation processing of special-category content found in reports. | GDPR compliance. |
| **L6** | DPIA review and DPO appointment; whether to consult the DPA (Art. 36) on any residual high risk. | GDPR. |
| **L7** | Retention and deletion semantics for **messages and comments** when one participant deletes their account (third-party rights vs erasure). | Art. 17 and the Play deletion policy. |
| **L8** | Whether to use **Reg. 2021/1232** (CSAM derogation) for any detection in messages. Its July 2026 reinstatement details (narrowed scope) are only secondary-sourced. | Telecom secrecy and criminal-law exposure. |
| **L9** | Contract chain and data location for **Lovable Cloud / Supabase** (who is processor or sub-processor; region; TIA adequacy for Singapore and US transfers). | Transfers. |
| **L10** | T&C under **§§ 327 ff. BGB** (digital products paid with data), German AGB control (§§ 305 ff. BGB), and DSA Art. 14 alignment. | Contract validity. |
| **L11** | **BFSG** scope beyond the micro exemption (e-commerce or ECS service?). | Accessibility duties as we grow. |
| **L12** | **JMStV § 7** (youth-protection officer or FSM membership) for an 18+ UGC platform that bans adult content. | Youth-protection compliance. |
| **L13** | Residual **NetzDG** (§ 5 domestic authorised recipient) and the current **DDG** text (amendment of 12 May 2026). | Confirm nothing beyond the DSA. |
| **L14** | **UrhDaG** scope (§ 2(1)) for a community network. | Copyright liability model. |
| **L15** | **UK:** Art. 27 representative; ICO fee position; OSA option (a), (b) or (c); age-assurance vendor; Age Appropriate Design Code exposure. | UK launch. |
| **L16** | **Switzerland:** Art. 14 representative (high-risk test); Swiss-US DPF reliance. | CH launch. |
| **L17** | **Norway:** DSA EEA incorporation status. | NO launch. |
| **L18** | **AI moderation** vendor terms (EU inference, no training on user content), Art. 22 safeguards, AI Act Art. 4/50 after Reg. 2026/1744. | If AI is used. |
| **L19** | **Map**: whether city-level community/event/business pins combined with ethnicity-related communities create profiling or safety risks (targeting of minorities). | DPIA and safety. |
| **L20** | **Impressum / operator**: verified company data; whether "Butterweiche Media" is the registered legal name or a brand of another entity. | Launch blocker. |

---

## 13. DPIA screening conclusion

**EDPB/WP29 DPIA criteria (WP248 rev.01; two or more criteria usually means a DPIA is required) [K for the criteria list; the "two criteria" rule is confirmed via S]:**

| WP248 criterion | Met? | Reason |
|---|---|---|
| 1. Evaluation or scoring (incl. profiling) | Partly | Personalised feed and spam/abuse scoring. |
| 2. Automated decision-making with legal or similarly significant effect | Partly | Automated moderation / account restrictions (mitigated by human review). |
| 3. Systematic monitoring | Partly | Proactive moderation of public content. Location of communities/events. |
| **4. Sensitive data or data of a highly personal nature** | **Yes** | Ethnic origin and religion revealed through profile fields and community membership (Art. 9). **Private messages.** |
| **5. Large scale** | **Yes (planned)** | Pan-European (EU + UK + CH + NO) consumer social network. Assess for the intended scale, not only day-1 numbers. |
| 6. Matching or combining datasets | Later | Ads and business directory. |
| **7. Vulnerable data subjects** | **Likely** | Ethnic minorities and migrants, including people with insecure residence status, face discrimination and targeting risks. **Legal review L1/L19.** |
| **8. Innovative use / new technology** | **Yes if AI moderation is used** | AI classification of user content. |
| 9. Prevents exercising a right or using a service | Partly | Account bans block access to the service. |

**German DSK "Muss-Liste" (non-public sector, v1.1 of 17 Oct 2018, 17 items) [S]:**

* **Item 11 (AI):** "Einsatz von künstlicher Intelligenz zur Verarbeitung personenbezogener Daten zur Steuerung der Interaktion mit den Betroffenen oder zur Bewertung persönlicher Aspekte der betroffenen Person". This is **met if AI-assisted moderation or ranking is deployed** [S].
* **Location item:** "umfangreiche Verarbeitung von personenbezogenen Daten über den Aufenthalt von natürlichen Personen". This is **not met at launch** because there is no individual location tracking, only city-level entities. It would be met if "people near you" or GPS features are added [S].
* The list is **non-exhaustive**. Activities not listed can still require a DPIA [S].

**Conclusion:**

* **A DPIA is mandatory (Art. 35(1) GDPR).** At least **three WP248 criteria** are met: sensitive/highly personal data, large scale (as planned), and vulnerable subjects. Innovative technology is added if AI moderation is used, which also triggers **DSK Muss-Liste item 11**.
* **Art. 35(3)(b)** (large-scale special-category processing) is likely to apply as the service scales.
* **Consequences:**
  1. Complete the DPIA **before launch** and update it before ads, the business directory, AI moderation or any location feature.
  2. **Appoint a DPO** (§ 38(1) S.2 BDSG) [K].
  3. Prepare a Swiss DPIA equivalent (revFADP Art. 22) and a UK DPIA.
  4. Consult the DPA (Art. 36) only if a high residual risk remains after mitigation.

---

## 14. Top launch-blocking items (summary)

1. **Verified operator identity and § 5 DDG Impressum.** Currently **not available** (butterweiche.media unreachable; butterweich.media has no Impressum, checked 2026-12-12). All fields are placeholders.
2. **DPIA** completed before processing, and **DPO appointed** (§ 38(1) S.2 BDSG / Art. 37).
3. **Art. 9 design:** optional sensitive fields, separate explicit consent, private defaults, hide-membership, no secondary use (incl. ads).
4. **Privacy notice, RoPA, signed processor DPAs and transfer documentation**: Supabase (SCCs; Singapore/US), Lovable, Google FCM (DPF), tile host. **EU hosting region**.
5. **DSA core for every hosting provider:** Art. 11/12 contact points, **Art. 14 T&C**, **Art. 16 notice-and-action**, **Art. 17 statements of reasons**, **Art. 18 escalation**, plus appeals and strike policy (needed for Play/OSA anyway).
6. **Messaging regime decision:** NI-ICS legal opinion (TKG / TDDDG § 3 / NIS2-BSIG). **No scanning of private messages; report-based DM moderation.**
7. **Deletion and export tooling:** in-app and web account deletion (GDPR Art. 17 and Play), data export (Arts 15/20).
8. **§ 25 TDDDG-compliant storage:** no trackers or analytics SDKs without consent; lazy-load Google Sign-In.
9. **Production-grade map tiles:** not tile.openstreetmap.org; EU-hosted or self-hosted, with attribution.
10. **Google Play gate:** targetSdk ≥ 36 (the app targets 37), organization account (or 12 testers × 14 days), UGC terms gate, report and block, Child Safety Standards page and CSAM contact, Data safety form, Photo Picker, no location permission.
11. **For the UK only:** OSA illegal-content risk assessment plus children's access assessment with **highly effective age assurance** (or the children's codes), and a UK GDPR representative.

---

## 15. Sources (all accessed 2026-12 via web search; direct fetch blocked)

**EU law and regulators**
- DSA Regulation (EU) 2022/2065. Primary text on eur-lex.europa.eu. Art. 19 / 24(3) reading confirmed via https://lawbster.eu/workspace/dsa/article/19 and https://limenia.eu/en/guides/dsa-small-business-exemptions/ [S]
- Implementing Regulation (EU) 2024/2835 (transparency templates): https://eur-lex.europa.eu/eli/reg_impl/2024/2835/oj ; https://digital-strategy.ec.europa.eu/en/news/harmonised-transparency-reporting-rules-under-digital-services-act-now-effect
- Commission Guidelines on Art. 28 DSA (14 July 2025): https://digital-strategy.ec.europa.eu/en/library/commission-publishes-guidelines-protection-minors
- EDPB Guidelines 3/2025 on the DSA-GDPR interplay: https://www.edpb.europa.eu/news/news/2025/interplay-between-dsa-and-gdpr-edpb-adopts-guidelines_en ; consultation report https://www.edpb.europa.eu/system/files/2026-09/edpb_report_edpb_guidelines_202503_interplay-dsa-gdpr_v2_en.pdf
- CJEU C-252/21 Meta v Bundeskartellamt: https://fra.europa.eu/en/node/44533 ; https://iapp.org/news/a/is-this-the-end-of-consent-less-tracking-by-online-platforms-in-the-eu [S]
- DPF / Latombe appeal C-703/25 P: https://www.wilmerhale.com/en/insights/blogs/wilmerhale-privacy-and-cybersecurity-law/20251201-european-court-of-justice-to-review-challenge-to-eu-us-data-privacy-framework ; https://www.dataguidance.com/news/eu-cjeu-admits-microsoft-intervener-appeal-concerning [S]
- UK adequacy renewal to 27 Dec 2031: https://europa.eu/newsroom/ecpc-failover/pdf/ip-25-3059_en.pdf ; https://hunton.com/privacy-and-information-security-law/european-commission-renews-uk-data-adequacy-decisions
- AI Act Digital Omnibus Reg. (EU) 2026/1744: https://www.gibsondunn.com/eu-ai-act-omnibus-agreement-postponed-high-risk-deadlines-and-other-key-changes/ ; https://www.joneswalker.com/en/insights/blogs/ai-law-blog/yes-august-2-still-matters-the-eu-approved-a-high-risk-ai-delay-but-most-trans.html [S]
- GDPR Digital Omnibus status: https://eudigitalpolicy.eu/instruments/data-omnibus/ [S]
- CSAM interim derogation (Reg. 2021/1232) extension: https://edri.org/our-work/csa-regulation-document-pool/ ; https://www.iwf.org.uk/policy-work/eu/eu-failure-on-child-safety-why-csam-detection-laws-must-be-restored ; EDPS https://www.edps.europa.eu/system/files/2026-02/2026_03_press_release_extension_of_interim_csam_regulation_en.pdf [S]
- NIS2 Art. 2: https://www.springlex.eu/en/packages/nis2/nis2-directive/article-2/ [S]

**Germany**
- DDG: https://www.gesetze-im-internet.de/ddg/ ; § 33: https://www.gesetze-im-internet.de/ddg/__33.html
- TDDDG (formerly TTDSG) § 3, § 25: https://www.gesetze-im-internet.de/ttdsg/__3.html ; https://www.gesetze-im-internet.de/ttdsg/
- TKG § 5 / NI-ICS: https://www.bundesnetzagentur.de/DE/Fachthemen/Telekommunikation/Unternehmenspflichten/Meldepflicht/start.html ; Hinweispapier: https://www.bundesnetzagentur.de/SharedDocs/Downloads/DE/Sachgebiete/Digitales/OnlineKom/NICS/Hinweispapier_NIICS.pdf ; EN guidance: https://www.bundesnetzagentur.de/EN/Areas/Digitalisation/Onlinekommunikationsdienste/NIICS/start.html ; WIK study 2022: https://www.bundesnetzagentur.de/DE/Fachthemen/Digitales/Onlinekommunikationsdienste/Onlinekomm/study_interoperabilityregulationsdigiservices.pdf
- BSIG (2025) § 28: https://www.gesetze-im-internet.de/bsig_2025/__28.html ; BSI NIS-2 FAQ: https://www.bsi.bund.de/DE/Themen/Regulierte-Wirtschaft/NIS-2-regulierte-Unternehmen/NIS-2-FAQ/NIS-2-FAQ-allgemein/FAQ-zu-NIS-2.html
- NetzDG: https://www.gesetze-im-internet.de/netzdg/BJNR335210017.html
- JuSchG § 24a: https://www.gesetze-im-internet.de/juschg/__24a.html ; BzKJ DSA effects: https://www.bzkj.de/resource/blob/236652/391378483407530522cf1b5388d0e249/20241-der-dsa-und-seine-auswirkungen-auf-die-anbietervorsorge-data.pdf
- 6. MÄStV (JMStV): https://www.revosax.sachsen.de/vorschrift/21375-Sechster-Medienaenderungsstaatsvertrag [S]
- BGB § 312j / § 312k: https://www.gesetze-im-internet.de/bgb/__312j.html ; https://www.gesetze-im-internet.de/bgb/__312k.html
- Withdrawal button § 356a BGB: https://www.evz.de/themen/einkaufen-digitales/online-handel/widerrufsbutton/ ; https://www.ihk.de/braunschweig/beratung-und-service/rechtsthemen/wirtschaftsrecht-von-a-bis-z/internet-und-recht2/widerrufs-button-verpflichtend-seit-juni-2026-7103310 [S]
- BFSG: https://www.ihk.de/cottbus/innovation-und-nachhaltigkeit/innovation-und-digitalisierung/bfsg-6492896 [S]
- UrhDaG § 2: https://www.gesetze-im-internet.de/urhdag/__2.html ; https://www.gesetze-im-internet.de/urhdag/BJNR121500021.html
- § 38 BDSG reform status: https://www.dr-datenschutz.de/faellt-die-pflicht-zum-datenschutzbeauftragten-bis-ende-2026/ [S]
- DSK DSFA Muss-Liste (v1.1): https://datenschutz-hamburg.de/fileadmin/user_upload/HmbBfDI/Datenschutz/Informationen/DSFA_Muss-Liste_fuer_den_nicht-oeffentlicher_Bereich_-_Stand_17.10.2018.pdf ; BfDI overview: https://www.bfdi.bund.de/DE/Fachthemen/Inhalte/Technik/Datenschutz-Folgenabschaetzungen.html
- UWG / § 6 DDG labelling: OLG Bamberg 3 U 35/25 e: https://www.gesetze-bayern.de/Content/Document/Y-300-Z-BECKRS-B-2025-N-44014 [S]

**UK**
- Online Safety Act 2023: https://www.legislation.gov.uk/ukpga/2023/50
- Ofcom children's access assessments guidance: https://www.ofcom.org.uk/siteassets/resources/documents/consultations/category-1-10-weeks/statement-age-assurance-and-childrens-access/childrens-access-assessments-guidance.pdf ; HEAA guidance: https://www.ofcom.org.uk/siteassets/resources/documents/consultations/category-1-10-weeks/statement-age-assurance-and-childrens-access/part-3-guidance-on-highly-effective-age-assurance.pdf
- Ofcom roadmap / bulletins / fees: https://www.ofcom.org.uk/online-safety/illegal-and-harmful-content/roadmap-to-regulation ; https://www.ofcom.org.uk/online-safety/protecting-children/online-safety-industry-bulletin-october-2026 ; https://www.ofcom.org.uk/online-safety/illegal-and-harmful-content/online-safety-fees-and-penalties
- Ofcom overview of regulated services: https://www.ofcom.org.uk/siteassets/resources/documents/online-safety/information-for-industry/illegal-harms/overview-of-regulated-services.pdf

**Switzerland**
- FDPIC on Art. 14 representatives: https://www.edoeb.admin.ch/en/representatives-in-accordance-with-article-14-fadp

**Vendors**
- Supabase DPA / transfers FAQ / GDPR doc: https://supabase.com/legal/dpa ; https://supabase.com/legal/privacy-resources/data-residency-and-transfers-faq ; https://supabase.com/docs/guides/security/gdpr-compliance
- Lovable DPA / EU inference: https://lovable.dev/en/data-processing-agreement ; https://docs.lovable.dev/features/eu-inference.md
- Firebase privacy and DPA: https://firebase.google.com/support/privacy ; https://firebase.google.com/terms/firebase-sccs-eu-c2p/20210927
- OSMF tile usage policy: https://operations.osmfoundation.org/policies/tiles/ ; https://wiki.openstreetmap.org/wiki/Tile_usage_policy

**Google Play / Android**
- Target API: https://support.google.com/googleplay/android-developer/answer/11926878 ; https://developer.android.com/google/play/requirements/target-sdk
- Testing requirement: https://support.google.com/googleplay/android-developer/answer/14151465
- Developer verification: https://developer.android.com/developer-verification ; FAQ: https://developer.android.com/developer-verification/guides/faq ; distributors: https://developer.android.com/developer-verification/guides/distributor-resources ; blog: https://android-developers.googleblog.com/2026/03/android-developer-verification-rolling-out-to-all-developers.html ; https://android-developers.googleblog.com/2026/06/android-developer-verification.html
- Policy announcement July 15, 2026: https://support.google.com/googleplay/android-developer/answer/17134731
- UGC: https://support.google.com/googleplay/android-developer/answer/9876937 ; https://support.google.com/googleplay/android-developer/answer/12923286
- Child Safety Standards: https://support.google.com/googleplay/android-developer/answer/14747720
- Account deletion: https://support.google.com/googleplay/android-developer/answer/13327111 ; Data safety: https://support.google.com/googleplay/android-developer/answer/10787469
- Photo/Video permissions: https://support.google.com/googleplay/android-developer/answer/16558241
- Location: https://support.google.com/googleplay/android-developer/answer/9799150 ; https://support.google.com/googleplay/android-developer/answer/17033915
