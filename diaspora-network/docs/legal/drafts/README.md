> DRAFT — not legal advice. Prepared with AI assistance as a starting point. Must be reviewed and adapted by a qualified lawyer admitted in Germany before publication. Status: [DRAFT v0.1, 2026-12-11]

# Hodi legal document set: drafts v0.1

**Prepared:** 2026-12-11 · **Operator:** Butterweiche Media (Germany) as named in the project brief; spelling and legal entity **not verified** (see section 5, launch blocker) · **Product:** Hodi (web app/PWA and Android app `media.butterweiche.hodi`)

These are working drafts for the reviewing lawyer and the Data Protection Officer. They are written against the real backend:
- `supabase/schema/001_core.sql` to `007_seed_reference.sql` (all 12 drafts re-checked against these files on 2026-12-11; see the Status column below);
- the research in `docs/legal/compliance-assessment.md`;
- the project facts (no users, no team beyond the owner, no partners).

**Nothing here may be published until every placeholder is filled in, every marker is resolved, and a lawyer admitted in Germany has signed off.**

## 1. Index

| # | File | Document | Main legal basis | Status | Lines |
|---|---|---|---|---|---|
| 1 | `impressum.md` | Impressum / Legal Notice (German and English) | § 5 DDG; § 18(2) MStV (conditional); Arts 11, 12 DSA; § 36 VSBG | Aligned with backend 2026-12-11; legal review pending | 173 |
| 2 | `privacy-policy.md` | Privacy Policy | Arts 13, 14, 21, 77 GDPR; Art. 9(2)(a); § 25 TDDDG | Aligned with backend 2026-12-11; legal review pending | 295 |
| 3 | `terms-of-service.md` | Terms of Service | §§ 305 ff., 327 ff. BGB; Art. 14 DSA; Rome I Art. 6 | Aligned with backend 2026-12-11; legal review pending | 238 |
| 4 | `community-guidelines.md` | Community Guidelines (Hodi voice) | Art. 14 DSA; Play UGC and Child Safety policies | Aligned with backend 2026-12-11; legal review pending | 205 |
| 5 | `cookie-policy.md` | Cookie & Device Storage Policy | § 25 TDDDG | Aligned with backend 2026-12-11; legal review pending | 92 |
| 6 | `acceptable-use-policy.md` | Acceptable Use Policy | Art. 14 DSA; StGB; JMStV § 4; UWG; DDG § 6 | Aligned with backend 2026-12-11; legal review pending | 133 |
| 7 | `advertising-policy.md` | Advertising Policy | Art. 26 DSA; Art. 9 GDPR; § 6 DDG; § 5a UWG; Reg. (EU) 2024/900; AGG | Aligned with backend 2026-12-11; legal review pending | 159 |
| 8 | `content-reporting-policy.md` | Content Reporting Policy | Arts 16, 18, 22, 23(2) DSA | Aligned with backend 2026-12-11; legal review pending | 144 |
| 9 | `moderation-and-appeals-policy.md` | Moderation and Appeals Policy | Arts 14, 17, 18, 20, 21, 23 DSA; Art. 22 GDPR | Aligned with backend 2026-12-11; legal review pending | 168 |
| 10 | `account-deletion-policy.md` | Account Deletion Policy | Art. 17 GDPR; Google Play account-deletion policy | Aligned with backend 2026-12-11; legal review pending | 162 |
| 11 | `data-retention-policy.md` | Data Retention Policy | Art. 5(1)(e), 30 GDPR; DSA; AO/HGB | Aligned with backend 2026-12-11; legal review pending | 164 |
| 12 | `business-listing-terms.md` | Business Listing Terms | Terms of Service; P2B Reg. (EU) 2019/1150; DSA | Aligned with backend 2026-12-11; legal review pending | 170 |

"Aligned with backend" means only that the text was checked against the SQL in `supabase/schema/` on that date. It says nothing about legal compliance. Each changed document ends with a Changelog line.

Every file starts with the DRAFT banner. Reviewer notes (in blockquotes) and internal checklists must be removed before publication. Only the Impressum has a German version so far. **German versions of all user-facing documents are needed before the German launch.**

## 2. Markers used in the drafts

| Marker | Meaning | Who resolves it |
|---|---|---|
| `[SQUARE_BRACKETS_CAPS]` | Unknown operator or vendor fact. **Never invent these.** | Owner (from the register extract, contracts, vendor consoles) |
| `[CONFIRM: …]` | Technical or product fact that could not be verified from the repository (frontend not in repo, vendor settings) | Owner / developer |
| `[PROPOSED: …]` | Proposed value (period, target, duration). Not decided. | Owner + DPO (+ lawyer) |
| `[DECISION: …]` / `[OWNER: …]` | Product or policy decision | Owner (with lawyer where legal) |
| `[LAWYER: …]` | Legal question that a qualified lawyer must decide | Lawyer |
| `[COUNSEL: …]` | Same meaning as `[LAWYER]`; used for points added during the 2026-12-11 backend alignment | Lawyer |
| `[VERIFY]` | Statement of law or fact not re-verified against the official source in this session | Lawyer / researcher |

## 3. Open placeholders (deduplicated)

| Placeholder | What is needed | Used in |
|---|---|---|
| `[OPERATOR_LEGAL_NAME]` | Registered legal name of the operator, incl. legal form suffix. Clarify whether "Butterweiche Media" is the legal name or a brand (L20). **Spelling conflict:** the project brief says "Butterweiche Media" (website butterweiche.media), while the maker logo in `docs/brand/asset-register.md` reads "BUTTERWEICH.MEDIA". No spelling has been chosen in the drafts (section 5, launch blocker). | All |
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
| `[HODI_DOMAIN]` | Production domain (not yet decided; see `docs/brand/naming-study.md`). Also confirm the operator's own domain (butterweiche.media vs. another spelling) | Impressum, Privacy, ToS, Reporting, Deletion |
| `[EFFECTIVE_DATE]` | Effective date of each document | All 12 documents |
| `[PLAY_DEVELOPER_NAME]` | Developer name exactly as shown on Google Play (must match the legal entity) | Impressum, Deletion |
| `[HOSTING_REGION_TO_VERIFY]` | Region of the Lovable Cloud (Supabase) database and storage. **Not verified.** The international-transfer analysis (Art. 44 ff. GDPR) stays open until it is confirmed (replaces the earlier `[HOSTING_REGION]`) | Privacy, Retention |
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
| `[CONFIRM: self-hosted fonts]` | `docs/tech/lovable-project-knowledge.md` requires self-hosting via `@fontsource` and never Google Fonts. Confirm that the built app follows this (frontend not in this repository). If any font is loaded from Google Fonts, the IP address goes to Google (see LG München I, 20 Jan 2022, 3 O 17493/20 [VERIFY]). | Privacy, Cookie, Impressum |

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
- how UK availability is restricted;
- the consent version string (`2026-12-draft`) the client writes to `consent_records` (not in this repository);
- that the client joins typing/presence channels as private channels and checks `typing_allowed()` before showing typing indicators;
- that the client deletes avatars, covers and post images before calling `delete_my_account()`;
- whether staff have any tool to delete another user's account (none in the schema).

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

**Added during the 2026-12-11 backend alignment (`[COUNSEL]`)**

26. International transfers: the hosting region is unverified (`[HOSTING_REGION_TO_VERIFY]`). Transfer mechanism and TIA for Lovable, Supabase and their sub-processors; future FCM push (Google).
27. Proof of agreement: only the 18+ confirmation is enforced by the server. Acceptance of the Terms and Privacy Policy is recorded by the client but not enforced. Is that enough for incorporation (§ 305(2) BGB) and for proof?
28. Retention without a running job: the `[PROPOSED]` periods are written into `run_retention()`, but nothing runs it yet. There is no legal-hold flag (Art. 18 DSA, preservation requests, pending proceedings). Removed comments are purged without checking for an open appeal.
29. Account deletion now deletes **all** events the user organised (past ones too) and their business listings, and hands owned communities to another member. Is handing a community and its admin rights to another user acceptable, and what must the policy say?
30. Restriction as implemented only blocks creating spaces, listings and group chats, message requests and group invites that need acceptance. The user can still post, comment and message. Is this proportionate and correctly described as a "restriction" in the statement of reasons?
31. Banned users keep read-only access after signing in again. Suspensions without an end date are possible. Are indefinite suspensions acceptable, and what must the notice say?
32. Business listing review rejections create no moderation record, no structured statement of reasons and no in-app appeal (P2B Art. 4 and 11; Arts 17 and 20 DSA if listings are user content).
33. Community moderators can hard-delete posts and comments in their community without a record or statement of reasons (security review F-17). Are their actions attributable to the provider under the DSA?
34. Group invites: someone who follows the inviter, or allows messages from everyone, is added to a group without being asked. Their profile becomes visible to the group. Is this compatible with data minimisation and user expectations?
35. Typing indicators and read receipts: legal basis and defaults (Art. 6(1)(b) or (f); § 25 TDDDG for the device side).
36. After account deletion, the former account UUID remains in user-type reports and moderation actions. Is this pseudonymous data with a valid retention basis?

## 5. Owner decisions (non-legal, but needed before publication)

- **LAUNCH BLOCKER: confirm the exact legal name and domain of the operator.** The repository spells the operator as "Butterweiche Media" (project brief, website butterweiche.media, Android app ID `media.butterweiche.hodi`) and as "BUTTERWEICH.MEDIA" (maker logo). The drafts do not choose either one; every operator field remains `[OPERATOR_LEGAL_NAME]`. Please provide the exact registered name (with legal form), the domain to be used in the Impressum and the Google Play developer name, which must match.
- **LAUNCH BLOCKER: schedule `run_retention()`** (pg_cron is not installed on Lovable Cloud; an external scheduler or Edge Function is needed). Add a storage clean-up for orphaned chat images and purged post images.
- **LAUNCH BLOCKER: fix the group-invite inbox preview** (finding 17 below) or change the policy text.
- **Staffing:**
  - a second qualified reviewer for appeals;
  - realistic response targets ([PROPOSED] 24 h / 72 h / 7 days for reports, 14 days for appeals, 7 days for listing review).
- **Enforcement:**
  - durations of restrictions and suspensions;
  - how long strikes count;
  - whether permanently banned users keep read access.
- **Advertising:** whether to accept these categories: licensed money-transfer providers, alcohol, licensed lenders, charities. The list of sensitive community categories where no ads are shown.
- **Business directory:** verification criteria; whether city, map position, opening hours, logo and cover changes should also trigger re-review (material edits already do); featured-listing pricing; an appeal route for review rejections.
- **Accounts:**
  - deletion of inactive accounts;
  - whether events should really be deleted with the organiser's account (past events too), or handed over;
  - who becomes admin of a group chat whose only owner deletes their account (currently nobody);
  - whether community invite links created by a deleted user should stop working;
  - whether a super administrator may decide appeals against their own decisions (currently allowed);
  - whether to publish a voluntary annual moderation summary.

## 6. Technical findings from the schema review (relevant to the legal texts)

Found while writing the drafts and re-checked against the SQL on 2026-12-11. The drafts describe the **current** behaviour and mark each open point. Fix or decide them before launch.

| # | Finding | Status 2026-12-11 |
|---|---|---|
| 1 | No retention or clean-up jobs. | **Partly fixed.** `run_retention()` exists with the `[PROPOSED]` periods (rate-limit 2 days; notifications 180/365 days; report snapshots cleared 12 months after closing; removed posts and comments purged after 6 months; audit logs 3 years; feedback marked done 2 years). It is **not scheduled**. It has no legal hold. Removed comments are purged without checking for an open appeal (posts are checked). Report rows, moderation actions, appeals, removed events, communities and event comments, and feedback not marked done have no rule. |
| 2 | Raw user IDs kept after deletion; `md5(user_id)` in the audit entry. | **Mostly fixed.** Deletion removes `rate_limit_events`, sets `audit_logs.actor_id` to null and writes `account.deleted` with no ID or hash. `target_id` in user-type reports and moderation actions (and audit `entity_id`) still hold the former UUID: pseudonymisation, not anonymisation. |
| 3 | Message attachments left behind on deletion and unsend. | **Partly fixed.** Attachment rows are deleted on account deletion, on unsend and on moderator removal, photo-only messages included (F-29, 2026-12-12); other participants can no longer open those files. The files in `chat-media` (and post images purged by retention) stay in storage as orphans; there is no storage clean-up job. |
| 4 | Deleting a comment deleted other users' replies. | **Fixed.** `comments.parent_id` is now set to null; replies stay. |
| 5 | Events, communities and listings became ownerless. | **Changed.** Deletion now deletes **all** events the user organised (attendees of upcoming events are notified), deletes their business listings, and hands each owned community to the next active member (admin, then moderator, then member; the heir is notified); a community with no heir is deleted. Groups whose only owner leaves have no admin. Community invite links of the deleted user stay valid. |
| 6 | `consent_records` and `appeals` deleted on account deletion. | **Open** (`[COUNSEL]`, item 19). |
| 7 | Data export incomplete. | **Mostly fixed.** Now includes event comments, image paths, conversation memberships, sent messages, feedback, events, RSVPs, listings, reports filed, decisions and appeals. Event invitations are missing; notifications are capped at 500; images are listed by path, not included as files. |
| 8 | Reporters could not appeal. | **Fixed.** Affected users and reporters can appeal in the app (5 per day; one per decision). |
| 9 | Super-admin can resolve an appeal against their own decision. | **Open.** Still allowed; with a one-person team this is the normal case (`[OWNER]`, `[LAWYER]` item 12). |
| 10 | Statement-of-reasons payload incomplete. | **Partly fixed.** It now carries territorial scope, notice vs. own initiative, the automated flag, appealability and a redress text. Community-moderator deletions and listing review rejections produce no statement. |
| 11 | Moderators could not see images in reported messages. | **Fixed.** Report snapshots list the images, and staff can open them while the report's snapshot exists. |
| 12 | Blocked-link check on private message text. | **Open legal question; scope widened.** The check now covers posts, comments, event comments and messages (on send and edit) and many profile, community, event, listing, group-title and announcement fields. In free text, only addresses with `http(s)://` or `www.` are caught. § 3 TDDDG assessment still needed. |
| 13 | Read-receipt opt-out could be bypassed. | **Fixed.** Column privileges hide `last_read_at` and `muted_until`; `get_read_receipts` is reciprocal. |
| 14 | Avatars and covers in a public bucket. | **Open.** Still public; disclosed in the Privacy Policy. |
| 15 | No consent purpose for joining sensitive communities. | **Open.** The allowed `consent_records` purposes are unchanged. |
| 16 | Approved listings could be edited without re-review. | **Mostly fixed.** Material edits (name, category, description, website, Instagram, address, phone) send the listing back to review. City, map position, opening hours, logo and cover do not. |
| 17 | **New:** `get_inbox()` shows a group invitee (status `request`) the latest message text, its sender and the unread count. | **Open, launch blocker.** Contradicts the design rule that invitees cannot read a group before accepting. The drafts mark it `[CONFIRM]`. |
| 18 | **New:** members of a community chat can see all its participants. | **Open.** A member who hid their community membership is still visible to fellow chat participants. Marked `[CONFIRM]`. |
| 19 | **New:** restricted accounts keep most rights. | **By design (documented).** Restriction blocks only creating communities, events, listings and group chats, message requests and group invites that need acceptance. Posting, commenting, reacting, RSVPs, joining, following and messaging where no request is needed remain. Only suspended and banned accounts are read-only. If a stricter restriction was intended, the code must change. |
| 20 | **New:** session handling on suspension and ban. | **Documented.** Suspension and ban delete the user's sessions (refresh tokens); an access token stays valid until it expires (`[CONFIRM]` lifetime). Restrictions and suspensions without an end date are indefinite; dated ones end automatically. |
| 21 | **New:** 18+ confirmation. | **Documented.** Server-timestamped and write-once for users; admins can change it. Without it, the account can only read. Terms/Privacy acceptance is not enforced by the server (`[COUNSEL]` item 27). |
| 22 | **New:** typing indicators. | **Documented.** The server only allows typing/presence on private conversation channels for active participants; respecting the "show typing" setting depends on the client calling `typing_allowed()` (`[CONFIRM]`). |

## 7. Facts relied on (keep consistent across documents)

- 18+ self-declaration (server timestamp only, **no date of birth**), enforced by the server: without it, an account can read but cannot post, comment, react, RSVP, join, follow or message. **No phone number** is ever required.
- Account standing: **restricted** accounts can still post, comment, react, RSVP, join, follow and message people who do not require a request, but cannot create communities, events, listings or group chats, send message requests or invite people who must accept. **Suspended** and **banned** accounts can only read; suspension and ban end all sessions (refresh tokens deleted). Reporting, blocking, appeals, export and deletion stay available in every status.
- Messaging is TLS in transit and encrypted at rest by the provider. It is **not end-to-end encrypted**. Staff tools cannot browse private messages; moderators see only reported messages and the images attached to them.
- Who can message whom: per the recipient's setting (everyone / people they follow / nobody new), with message requests limited to 20 per day. Group invites: added directly if the invitee follows the inviter or accepts messages from everyone; otherwise an invitation that must be accepted (counts towards the 20 per day); never if the invitee allows messages only from people they follow. Only group owners and admins can add people; groups are capped at 100. Blocked users are never added.
- Typing indicators are shown only between people who share an active conversation and only if the typing user allows it. Read receipts are reciprocal: you see others' only if you share yours.
- Post images are visible to people who can see the post; chat images only to conversation participants (and to staff while a report about that message exists).
- Links to domains on the blocklist (IP loggers, known scam sites) are rejected automatically when content is created or edited. This is the only automated content check (besides rate limits); it is a submission check, not a moderation decision.
- Account deletion: immediate in the database; message text erased; all organised events deleted (attendees of upcoming events notified); business listings deleted; owned communities handed to the next member or deleted; replies by others stay. Some records are kept in pseudonymous form (see `account-deletion-policy.md`).
- Retention periods are `[PROPOSED]`. The job that applies them exists but **does not run automatically yet**.
- The map shows cities, communities (city centroid with jitter), events and approved businesses. It **never shows users**, and there is no device location. Map tiles come from OpenFreeMap (`tiles.openfreemap.org`) with OpenStreetMap data.
- Fonts are meant to be self-hosted (`@fontsource`); `[CONFIRM]` for the built app. No analytics or advertising trackers in the backend.
- Hosting on Lovable Cloud (Supabase); region `[HOSTING_REGION_TO_VERIFY]`; transfer analysis open.
- Feeds are chronological (no personalised ranking). `ai_triage` is off. **All moderation decisions are made by humans** (`automated = false`).
- Heritage tags require explicit consent, are private by default and are **erased on withdrawal** (trigger `on_consent_record`). Withdrawing push consent deletes push tokens.
- Posts, comments and heritage tags are visible to signed-in users only, even when marked public. Signed-out visitors can see public profiles, public communities, public events and approved businesses.
- Push via FCM is **planned, not yet configured**. UK availability is off. Business directory is on. Ticketing is off.
- Demo data (`is_demo`) must be purged with `purge_demo_data()` before launch.

## 8. Publication checklist

- [ ] All placeholders filled in. All `[CONFIRM]`, `[PROPOSED]`, `[DECISION]`, `[OWNER]`, `[LAWYER]` and `[VERIFY]` markers resolved and removed.
- [ ] Lawyer sign-off (German law). DPO sign-off on the Privacy, Cookie, Retention and Deletion policies.
- [ ] German versions prepared. The prevailing language decided.
- [ ] Documents reachable without signing in: web footer, app Settings → About/Legal, Google Play listing (Privacy Policy URL and account-deletion URL).
- [ ] Terms and Privacy versions recorded in `consent_records` match the published version strings.
- [ ] Google Play Data safety form consistent with the Privacy Policy and the Account Deletion Policy.
- [ ] Change log started. Users notified of significant changes in advance (Art. 14(2) DSA).

---

**Changelog:** 2026-12-11: all 12 drafts aligned with backend (`supabase/schema/001`–`007`); status column, `[COUNSEL]` marker, `[HOSTING_REGION_TO_VERIFY]`, counsel items 26–36, owner launch blockers (operator legal name and domain, retention scheduling, group-invite preview) and updated technical findings added.
