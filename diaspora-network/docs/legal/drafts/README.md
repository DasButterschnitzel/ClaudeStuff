> DRAFT — not legal advice. Prepared with AI assistance as a starting point. Must be reviewed and adapted by a qualified lawyer admitted in Germany before publication. Status: [DRAFT v0.1, 2026-12-11]

# Hodi legal document set: drafts v0.1

**Prepared:** 2026-12-11 · **Operator:** Butterweiche Media (Germany); legal entity **not verified** · **Product:** Hodi (web app/PWA and Android app `media.butterweiche.hodi`)

These are working drafts for the reviewing lawyer and the Data Protection Officer. They are written against the real backend:
- `supabase/schema/001_core.sql` to `006_storage_realtime.sql`;
- the research in `docs/legal/compliance-assessment.md`;
- the project facts (no users, no team beyond the owner, no partners).

**Nothing here may be published until every placeholder is filled in, every marker is resolved, and a lawyer admitted in Germany has signed off.**

## 1. Index

| # | File | Document | Main legal basis | Lines |
|---|---|---|---|---|
| 1 | `impressum.md` | Impressum / Legal Notice (German and English) | § 5 DDG; § 18(2) MStV (conditional); Arts 11, 12 DSA; § 36 VSBG | 168 |
| 2 | `privacy-policy.md` | Privacy Policy | Arts 13, 14, 21, 77 GDPR; Art. 9(2)(a); § 25 TDDDG | 261 |
| 3 | `terms-of-service.md` | Terms of Service | §§ 305 ff., 327 ff. BGB; Art. 14 DSA; Rome I Art. 6 | 224 |
| 4 | `community-guidelines.md` | Community Guidelines (Hodi voice) | Art. 14 DSA; Play UGC and Child Safety policies | 195 |
| 5 | `cookie-policy.md` | Cookie & Device Storage Policy | § 25 TDDDG | 88 |
| 6 | `acceptable-use-policy.md` | Acceptable Use Policy | Art. 14 DSA; StGB; JMStV § 4; UWG; DDG § 6 | 125 |
| 7 | `advertising-policy.md` | Advertising Policy | Art. 26 DSA; Art. 9 GDPR; § 6 DDG; § 5a UWG; Reg. (EU) 2024/900; AGG | 155 |
| 8 | `content-reporting-policy.md` | Content Reporting Policy | Arts 16, 18, 22, 23(2) DSA | 139 |
| 9 | `moderation-and-appeals-policy.md` | Moderation and Appeals Policy | Arts 14, 17, 18, 20, 21, 23 DSA; Art. 22 GDPR | 158 |
| 10 | `account-deletion-policy.md` | Account Deletion Policy | Art. 17 GDPR; Google Play account-deletion policy | 141 |
| 11 | `data-retention-policy.md` | Data Retention Policy | Art. 5(1)(e), 30 GDPR; DSA; AO/HGB | 137 |
| 12 | `business-listing-terms.md` | Business Listing Terms | Terms of Service; P2B Reg. (EU) 2019/1150; DSA | 161 |

Every file starts with the DRAFT banner. Reviewer notes (in blockquotes) and internal checklists must be removed before publication. Only the Impressum has a German version so far. **German versions of all user-facing documents are needed before the German launch.**

## 2. Markers used in the drafts

| Marker | Meaning | Who resolves it |
|---|---|---|
| `[SQUARE_BRACKETS_CAPS]` | Unknown operator or vendor fact. **Never invent these.** | Owner (from the register extract, contracts, vendor consoles) |
| `[CONFIRM: …]` | Technical or product fact that could not be verified from the repository (frontend not in repo, vendor settings) | Owner / developer |
| `[PROPOSED: …]` | Proposed value (period, target, duration). Not decided. | Owner + DPO (+ lawyer) |
| `[DECISION: …]` / `[OWNER: …]` | Product or policy decision | Owner (with lawyer where legal) |
| `[LAWYER: …]` | Legal question that a qualified lawyer must decide | Lawyer |
| `[VERIFY]` | Statement of law or fact not re-verified against the official source in this session | Lawyer / researcher |

## 3. Open placeholders (deduplicated)

| Placeholder | What is needed | Used in |
|---|---|---|
| `[OPERATOR_LEGAL_NAME]` | Registered legal name of the operator, incl. legal form suffix. Clarify whether "Butterweiche Media" is the legal name or a brand (L20). | All |
| `[OPERATOR_LEGAL_FORM]` | Legal form (GmbH, UG (haftungsbeschränkt), sole trader, …) | Impressum |
| `[OPERATOR_ADDRESS]` | Address for service of process (ladungsfähige Anschrift); no P.O. box | Impressum, Privacy, Cookie, ToS |
| `[OPERATOR_SEAT_CITY]` | City of the registered seat (place of jurisdiction for merchants) | ToS, Business Listing Terms |
| `[MANAGING_DIRECTOR]` | Authorised representative(s) | Impressum |
| `[REGISTER_COURT_AND_NUMBER]` | Register court and number (if registered) | Impressum |
| `[VAT_ID]` | USt-IdNr. or Wirtschafts-IdNr. (if any) | Impressum |
| `[SHARE_CAPITAL_IF_STATED]` | Share capital, only if capital information is given | Impressum |
| `[CONTACT_EMAIL]` | General contact email | Impressum, ToS, Advertising, Business Listing Terms |
| `[CONTACT_PHONE]` | Second rapid contact channel for § 5 DDG (phone, or confirm a contact form is enough) | Impressum |
| `[PRIVACY_EMAIL]` | Privacy and data-subject-request mailbox | Privacy, Cookie, Deletion, Retention, ToS, Impressum |
| `[DPO_NAME_AND_CONTACT]` | Data Protection Officer (external DPO is fine); must be appointed and notified before launch | Privacy, Impressum, Deletion, Retention |
| `[SUPERVISORY_AUTHORITY]` | Competent Land data protection authority. Depends on the Bundesland of the registered seat. | Privacy |
| `[DSA_CONTACT_POINT]` | Art. 12 DSA single point of contact for users (human-answered; DE/EN) | Most documents |
| `[DSA_AUTHORITY_CONTACT]` | Art. 11 DSA single point of contact for authorities (DE/EN) | Impressum, ToS, Reporting, Moderation, AUP |
| `[CHILD_SAFETY_CONTACT]` | Child-safety contact (also needed as CSAM point of contact in Play Console) | Reporting |
| `[SECURITY_CONTACT]` | Responsible-disclosure contact | AUP |
| `[MSTV_RESPONSIBLE_PERSON]` | Name and address of the person responsible under § 18(2) MStV (only if editorial content is published) | Impressum |
| `[VSBG_PARTICIPATION_STATEMENT]` | Statement under § 36 VSBG (willing or obliged to take part in consumer arbitration?) | Impressum, ToS |
| `[ODS_BODY_LIST_URL]` | Link to the list of certified out-of-court dispute settlement bodies (Art. 21 DSA) | Impressum, ToS, Reporting, Moderation |
| `[HODI_DOMAIN]` | Production domain (not yet decided; see `docs/brand/naming-study.md`) | Impressum, Privacy, ToS, Reporting, Deletion |
| `[EFFECTIVE_DATE]` | Effective date of each document | All 12 documents |
| `[PLAY_DEVELOPER_NAME]` | Developer name exactly as shown on Google Play (must match the legal entity) | Impressum, Deletion |
| `[HOSTING_REGION]` | Supabase/Lovable Cloud project region (EU region to be confirmed) | Privacy |
| `[LOVABLE_CONTRACTING_ENTITY]` | Lovable legal entity under the DPA | Privacy |
| `[SUPABASE_PROJECT_REF]` | Supabase project reference (forms the localStorage key name) | Cookie |
| `[EMAIL_DELIVERY_PROVIDER]` | Provider sending authentication and notification emails | Privacy |
| `[OPENFREEMAP_OPERATOR_DETAILS]` | Operator, server location and terms of the OpenFreeMap tile service (or self-hosted alternative) | Privacy, Cookie |
| `[HOSTING_LOG_RETENTION_PERIOD]` | Retention of hosting provider logs (IP addresses) | Privacy, Deletion, Retention |
| `[BACKUP_RETENTION_PERIOD]` | Backup / point-in-time-recovery window of the hosting plan | Privacy, Deletion, Retention |
| `[MODERATION_STAFFING]` | Who moderates (currently only the owner) | Moderation |
| `[ADVERTISER_TERMS_URL]` | Separate commercial terms for advertisers (not yet drafted) | Advertising |
| `[FEATURED_LISTING_PRICING]` | Prices and payment terms for featured listings | Business Listing Terms |
| `[VERIFICATION_CRITERIA]` | What staff check before awarding a verified badge to a business | Business Listing Terms |
| `[CONFIRM: self-hosted fonts]` | Are Bricolage Grotesque, Instrument Sans and Instrument Serif self-hosted? If loaded from Google Fonts, the IP address goes to Google (see LG München I, 20 Jan 2022, 3 O 17493/20 [VERIFY]). Self-hosting is strongly recommended. | Privacy, Cookie, Impressum |

Additional technical confirmations (`[CONFIRM: …]`) are listed per document. The most important are:
- localStorage key names (theme, preferences, auth token);
- PWA service worker and cache;
- maplibre tile cache;
- no `AD_ID` permission;
- lazy loading of Google Sign-In;
- push payloads without message content;
- EXIF/GPS stripping of uploads;
- the `/delete-account` web route;
- a web report form for non-members;
- an in-app contact form;
- the statement-of-reasons template content;
- how UK availability is restricted.

## 4. Items a lawyer must decide

**Operator, contract and consumer law**
1. Identity of the legal entity behind "Butterweiche Media" and the complete § 5 DDG data (L20). Whether a contact form can replace a phone number. Whether § 18(2) MStV applies. Trademark statement.
2. § 36 VSBG statement (headcount exemption). Confirm that the EU ODR platform was discontinued (Reg. (EU) 2024/3228), so no ODR link is needed.
3. Classification of the free account as a digital product "paid with data" (§§ 327 ff. BGB, L10). Wording on updates and on changes to the Service (§§ 327f, 327r).
4. Whether a **statutory right of withdrawal and Widerrufsbelehrung** are required for the free account (§ 312(1a) BGB).
5. Operator's ordinary termination right and notice period for an open-ended free contract.
6. Liability clause (§ 309 No. 7, § 307 BGB; any privilege under §§ 521/599 BGB). Indemnity clause.
7. Mechanism for changing the Terms. The drafts use explicit consent rather than deemed consent (BGH XI ZR 26/20).
8. Which policies are incorporated into the contract, and how. Which language version prevails. UK exclusion wording.

**DSA and moderation**
9. Micro/small size assessment, including linked and partner enterprises (L4). Whether the voluntary Art. 20, 21 and 23 commitments become contractual obligations.
10. Statement-of-reasons template (all Art. 17(3) elements). Art. 21(5) fee wording. Exceptions to reporter confidentiality.
11. Competent German receiving authority for Art. 18 DSA notifications (reportedly the BKA).
12. Whether a one-person moderation team can honestly promise "review by a different moderator" (Art. 20). If not, interim solution, e.g. an external reviewer.

**Data protection**
13. Art. 9 analysis of network and community membership (L1). Explicit consent when joining faith, country, culture, language or newcomer communities. Legal basis for special-category data inside reports (L5).
14. Push notifications: consent (Art. 6(1)(a) and § 25(1) TDDDG) or necessity after opt-in (§ 25(2) No. 2).
15. Automated **blocked-link check on private message text**, and its compatibility with § 3 TDDDG. NI-ICS classification of messaging and its consequences (L2, L3).
16. Processor chain and transfers: Lovable/Supabase (L9, SCCs and TIA for Singapore and US access); Firebase contracting entity; **OpenFreeMap's role** (processor or independent recipient; availability of a DPA; self-hosting recommended); Google Fonts if not self-hosted.
17. Legal basis for publishing business contact data of sole traders (Art. 6(1)(b) or (f), or consent).
18. Classification of preference storage (theme, reduced motion, language) under § 25(2) No. 2 TDDDG. Effect of the TDDDG amendment of 10 March 2026.
19. Every `[PROPOSED]` retention period (L7), in particular:
    - 12 months for reports, snapshots and decisions;
    - keeping a pseudonymised proof of consent after account deletion;
    - whether appeals should survive account deletion;
    - audit-log retention;
    - a hash of banned users' emails to prevent ban evasion.
20. Deletion semantics for content that outlives its creator (events, communities, business listings, other users' replies under deleted comments) and for message metadata (L7).
21. DPO appointment, DPIA completion and whether the DPA must be consulted (L6). This is a prerequisite for publishing the Privacy Policy.

**Advertising and directory**
22. Label wording for German users: "Sponsored" / "Promoted" vs "Anzeige" / "Werbung".
23. Excluding ads from sensitive community categories. Treatment of public-authority campaigns. Scope of the political-ads ban under Reg. (EU) 2024/900.
24. Applicability of the P2B Regulation to the directory: 30-day termination notice, 15-day change notice, ranking disclosure. B2B liability terms. Licence scope for business logos.
25. Currency and completeness of the statutory examples in the Acceptable Use Policy. RDG scope for immigration-advice listings and ads.

## 5. Owner decisions (non-legal, but needed before publication)

- **Staffing:**
  - a second qualified reviewer for appeals;
  - realistic response targets ([PROPOSED] 24 h / 72 h / 7 days for reports, 14 days for appeals, 7 days for listing review).
- **Enforcement:**
  - durations of restrictions and suspensions;
  - how long strikes count;
  - whether permanently banned users keep read access.
- **Advertising:** whether to accept these categories: licensed money-transfer providers, alcohol, licensed lenders, charities. The list of sensitive community categories where no ads are shown.
- **Business directory:** verification criteria; whether owner edits trigger re-review; featured-listing pricing.
- **Accounts:**
  - deletion of inactive accounts;
  - handling of ownerless communities;
  - whether to publish a voluntary annual moderation summary.

## 6. Technical findings from the schema review (relevant to the legal texts)

These gaps were found while writing the drafts. The drafts describe the **current** behaviour honestly and mark each point. Fix or decide them before launch:

1. **No retention or clean-up jobs exist.** Notifications, reports (with content snapshots), moderation records, removed content, audit logs, rate-limit records, expired invites, feedback and empty conversations are currently kept indefinitely.
2. **`rate_limit_events.user_id` and `audit_logs.actor_id` have no foreign key.** They keep the raw user ID after account deletion. The "account deleted" audit entry stores `md5(user_id)`, which can be linked to those rows. This is **pseudonymisation, not anonymisation**.
3. **`delete_my_account()` erases message text but leaves the `message_attachments` rows.** File deletion relies on the client. The orphan clean-up job is not in the schema. Unsend erases the text but does not delete attachments.
4. **Deleting a comment cascades to other users' replies** (`comments.parent_id … on delete cascade`). This happens on comment deletion and on account deletion.
5. **Events, communities and business listings survive their creator's account deletion** (`on delete set null`). They become ownerless, while their texts remain public.
6. **`consent_records` and `appeals` are deleted on account deletion**, while `moderation_actions` and `reports` persist. The proof of consent is lost, and the decision records become asymmetric.
7. **Data export (`export_my_data`) is incomplete for Art. 15/20.** It does not include event comments, post or chat media files and their references, conversation memberships, event invites or feedback. Notifications are capped at 500.
8. **Reporters cannot use the in-app appeal.** `before_appeal` only allows the affected user, but Art. 20 DSA also covers notifiers.
9. **`mod_resolve_appeal` lets a super-admin resolve an appeal against their own decision.** This conflicts with the "different moderator" promise. With a one-person team, it is the normal case.
10. **The statement-of-reasons notification payload lacks some Art. 17(3) elements:** notice vs own initiative, the automated-means statement, territorial scope, and redress information.
11. **Moderators cannot see images in reported messages.** The snapshot is text only, and `chat-media` is readable by participants only.
12. **Private message text is checked automatically against `blocked_domains`.** This is disclosed in the Privacy Policy, but needs the § 3 TDDDG assessment.
13. **The read-receipt opt-out can be bypassed.** `conversation_participants.last_read_at` (and `muted_until`) are readable by all participants through the `participants_read` policy. Only the `get_read_receipts` RPC applies the reciprocal opt-out. Restrict column access or move these fields.
14. **Avatars and covers are in a public bucket.** They are reachable by URL even for members-only profiles. This is disclosed in the Privacy Policy. Consider a private bucket with signed URLs.
15. **There is no consent record purpose for joining sensitive communities.** The compliance assessment, design rule 4, recommends one.
16. **Business owners can edit approved listings without re-review.**

## 7. Facts relied on (keep consistent across documents)

- 18+ self-declaration (timestamp only, **no date of birth**). **No phone number** is ever required.
- Messaging is TLS in transit and encrypted at rest by the provider. It is **not end-to-end encrypted**. Staff tools cannot browse private messages; moderators see only reported messages.
- The map shows cities, communities (city centroid with jitter), events and approved businesses. It **never shows users**, and there is no device location.
- Feeds are chronological (no personalised ranking). `ai_triage` is off. **All moderation decisions are made by humans** (`automated = false`).
- Heritage tags require explicit consent, are private by default and are **erased on withdrawal** (trigger `on_consent_record`). Withdrawing push consent deletes push tokens.
- Push via FCM is **not yet configured**. UK availability is off. Business directory is on. Ticketing is off.
- Demo data (`is_demo`) must be purged with `purge_demo_data()` before launch.

## 8. Publication checklist

- [ ] All placeholders filled in. All `[CONFIRM]`, `[PROPOSED]`, `[DECISION]`, `[OWNER]`, `[LAWYER]` and `[VERIFY]` markers resolved and removed.
- [ ] Lawyer sign-off (German law). DPO sign-off on the Privacy, Cookie, Retention and Deletion policies.
- [ ] German versions prepared. The prevailing language decided.
- [ ] Documents reachable without signing in: web footer, app Settings → About/Legal, Google Play listing (Privacy Policy URL and account-deletion URL).
- [ ] Terms and Privacy versions recorded in `consent_records` match the published version strings.
- [ ] Google Play Data safety form consistent with the Privacy Policy and the Account Deletion Policy.
- [ ] Change log started. Users notified of significant changes in advance (Art. 14(2) DSA).
