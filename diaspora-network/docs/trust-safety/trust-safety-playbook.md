> **OPERATIONAL DRAFT — not legal advice.** This playbook describes how Hodi intends to run trust and safety. Every legal reference in it (DSA, GDPR, StGB, StPO, TDDDG, TKG) is a pointer for counsel, not a conclusion, and must be reviewed by a qualified lawyer admitted in Germany before the playbook is used in production. Status: DRAFT v0.1, 2026-12-11.

# Hodi Trust & Safety Playbook

| | |
|---|---|
| Operator | Butterweiche Media (`[OPERATOR_LEGAL_NAME]`, `[OPERATOR_ADDRESS]`) |
| Status | Pre-launch. No users, no moderation team beyond the owner, no incidents to date. |
| Owner of this document | `[TS_LEAD]` (today: the owner, who is also the only `super_admin`) |
| Public policies this playbook implements | `docs/legal/drafts/community-guidelines.md`, `acceptable-use-policy.md`, `content-reporting-policy.md`, `moderation-and-appeals-policy.md`, `data-retention-policy.md` (all drafts) |
| Related | `docs/product/prd.md` §6.12–§6.13, `docs/trust-safety/security-review.md`, `docs/legal/compliance-assessment.md` §4, §6.4, §6.6 |
| Review cycle | Before closed beta, before public launch, then every 6 months or after any SEV1 incident |

**Legend.** **[BE]** enforced by the backend today. **[CL]** must be built in the client or Admin Center UI. **[PLANNED]** not built. **[ASSUMPTION]** a planning number with no evidence behind it. **[COUNSEL]** legal point to confirm with a lawyer. Placeholders are in `[SQUARE_BRACKETS_CAPS]`.

---

## 1. Purpose, scope and principles

This playbook tells Hodi staff how to prevent, detect and respond to harm on Hodi: what the product already enforces, how to prioritise reports, which action to take, what to tell the people involved, and what to do in an emergency.

**In scope:** profiles, posts, comments, reactions, direct, group and community chats, communities, events and event comments, business listings, the map, and off-platform harm that starts on Hodi (for example, a scam arranged in a DM, or an assault at an event advertised on Hodi).

**Principles**

1. **People decide.** Every consequential decision (removal, restriction, suspension, ban) is made by a trained person. `moderation_actions.automated` is always `false` [BE]; the `ai_triage` flag is off.
2. **We do not read private messages.** Staff have no tool to read conversations [BE, test T13]. Message content reaches staff only when a participant reports it, and then only the reported message's text (TDDDG § 3 secrecy of communications, `compliance-assessment.md` §6.4 [COUNSEL]).
3. **Least harm, proportionate response.** Choose the mildest action that stops the harm; escalate for repeat or severe violations.
4. **Protect the vulnerable first.** Children, people at risk of violence, people whose residence status, sexuality, religion or health could be exposed.
5. **Explain every decision.** Every action carries a policy ground and a reason that the affected user receives as a statement of reasons (DSA Art. 17) [BE].
6. **Second pair of eyes.** Appeals are decided by a different moderator [BE, with a super-admin exception that must be removed or covered by process, §9].
7. **Never ask about residence status.** Staff never ask users about their residence or immigration status and never share it with anyone, including authorities, unless a valid legal order requires disclosure of data we actually hold (we do not collect residence status).

### 1.1 Roles

| Role | Who (today) | Can do (system) |
|---|---|---|
| `super_admin` | The owner | Everything below, plus grant `admin`/`super_admin`, act on staff accounts, decide appeals on own decisions (exception to remove), server-only functions via the service role |
| `admin` | — | Grant/revoke `moderator`; verify profiles, communities, businesses; feature events and businesses; feature flags, announcements, blocked domains, cities; read audit log and feedback |
| `moderator` | — | Report queue, moderation actions, appeals (not own decisions), business reviews, user list, stats |
| Community owner / admin / moderator | Volunteer members | Manage members, approvals, invites, bans, pinned posts and deletions **inside their community only** (§14) |
| Incident lead, legal contact, comms | `[INCIDENT_LEAD]`, `[LEGAL_COUNSEL_CONTACT]`, `[COMMS_CONTACT]` | Roles in §15 |

**Staffing reality (launch-relevant).** Today one person holds every role. That makes "a different moderator decides the appeal" impossible in practice and leaves no cover for holidays or distressing work. A second trained reviewer (employee, contractor or a vetted external moderation service under a data processing agreement) is a **closed-beta entry criterion** (PRD §12).

---

## 2. Policy summary

The public rules are the Community Guidelines (plain language) and the Acceptable Use Policy (legal detail). Summary for staff, with the `report_reason` value users pick and the policy-ground code staff record (§8.1):

| Guideline section (`community-guidelines.md`) | Short rule | `report_reason` | Policy code |
|---|---|---|---|
| 1. Respect people: no hate | No attacks on protected characteristics incl. migration status; no anti-Black racism | `hate` | `CG-01` |
| 2. No harassment or bullying | No targeted abuse, pile-ons, unwanted contact after a "no" | `harassment` | `CG-02` |
| 3. No scams or fraud | No fake jobs, visas, housing, investment, romance or remittance schemes | `scam` | `CG-03` |
| 4. Be who you say you are | No impersonation of people, leaders, organisations, embassies, Hodi | `impersonation` | `CG-04` |
| 5. No sexual content | No pornography, sexual solicitation, non-consensual intimate images | `sexual_content` | `CG-05` |
| 6. Protect children: zero tolerance | 18+ only; no sexualisation of minors, no grooming | `child_safety` | `CG-06` |
| 7. No violence or dangerous activities | No threats, incitement, glorification, terrorism; self-harm handled with care | `violence`, `self_harm` | `CG-07` |
| 8. No dangerous misinformation | Health, election and immigration-law misinformation that can cause harm | `misinformation` | `CG-08` |
| 9. No spam or manipulation | No mass messaging, fake engagement, ban evasion | `spam` | `CG-09` |
| 10. Respect privacy: no doxxing, no outing | No sharing addresses, documents, residence status, sexuality, health, religion of others | `privacy` | `CG-10` |
| 11. Respect across cultures | No incitement around conflicts in countries of origin; disagreement is fine | `hate`, `harassment` | `CG-11` |
| 12. Events: keep each other safe | Honest event info, safe venues, no exploitation | `other`, `scam`, `violence` | `CG-12` |
| 13. Communities: hosts have responsibilities | Hosts enforce the guidelines in their community | `other` | `CG-13` |
| 14. Respect others' creative work | No copyright infringement | `illegal`, `other` | `CG-14` |
| 15. Nothing illegal | Content illegal under EU or German law | `illegal` (+ `illegal_content_notice`) | `LAW-DE-…` |

---

## 3. Harm taxonomy

Severity: **S1** risk to life, liberty or a child, or irreversible harm; **S2** serious harm to a person or group, financial loss, illegal content; **S3** harmful but recoverable; **S4** nuisance. Severity drives priority (§6). Candidate German offences are listed only to help staff recognise when to involve counsel or authorities; they are **not** legal assessments [COUNSEL].

### 3.1 Diaspora-specific risks

These are risks we expect because of who Hodi is for. They are **hypotheses** from desk research and general platform experience, not observations on Hodi (there are no users yet).

| Harm | How it may look on Hodi | Signals for staff | `report_reason` | Severity | Default response | Candidate offences [COUNSEL] |
|---|---|---|---|---|---|---|
| **Job and work-visa scams** | "Guaranteed job in Germany + visa, pay a processing fee"; fake recruiters in newcomer and student communities; "Ausbildung placement" for a fee | Upfront fees, urgency, payment by gift card, crypto or money-transfer service, off-platform contact requests, new account, many cold DMs | `scam` | S2 | Remove content, ban for organised fraud; warn the community | § 263 StGB (fraud) |
| **Housing scams** | Fake flats or rooms ("Anmeldung guaranteed"), deposits requested before viewing, landlord "abroad" | Deposit before viewing, too-good price, copied photos, refuses video call | `scam` | S2 | Remove, ban; post a safety tip in the city community | § 263 StGB |
| **Romance scams and sextortion** | Fast intimacy in DMs, move to other apps, requests for money or intimate images, then threats | Cold DMs to many users (rate-limit hits), story changes, money requests, threats to share images | `scam`, `sexual_content`, `harassment` | S1 (sextortion) / S2 | Ban; for sextortion follow §15.6 (preserve, support, police) | § 263, § 253 (extortion), § 201a StGB |
| **Remittance and investment fraud** | Fake "cheaper transfer home" services, crypto "investment clubs", Ponzi schemes disguised as rotating savings groups (susu, esusu, tontine, ekub) | Guaranteed returns, recruitment pressure, unlicensed money transfer, pressure in group chats | `scam` | S2 | Remove, ban organisers; warn members of affected communities | § 263 StGB; unlicensed payment services (ZAG) [COUNSEL] |
| **Impersonation of community leaders, pastors, imams, organisers, embassies and consulates** | Copy of a known organiser's profile asking members for donations; fake "embassy" account offering passport services | Similar username and avatar, new account, donation requests, links to payment pages | `impersonation` | S2 | Remove impersonating account (ban), verify the real one (`admin_set_verified`), warn members | § 263, § 269 StGB (data forgery) [COUNSEL] |
| **Outing immigration status, doxxing** | Posting someone's address, workplace, ID or residence documents; threatening to "report them to the Ausländerbehörde"; exposing someone's asylum case | Personal data in posts or comments, screenshots of documents, threats tied to status | `privacy`, `harassment`, `violence` | S1 when address, location or status is exposed with a threat; otherwise S2 | Remove immediately, restrict or ban; support the victim (§15.5) | § 126a StGB (dangerous dissemination of personal data), § 238 (stalking), § 241 (threat), § 240 (coercion) |
| **Anti-Black racism and xenophobic brigading** | Coordinated waves of racist comments from new accounts on public posts, events or business listings; slurs, monkey imagery | Many new accounts, same phrasing, burst of reports, sudden activity on one target | `hate`, `harassment` | S2 (S1 with threats) | Remove, ban participating accounts, protect target (§15.3 for mass attacks) | § 130 (incitement to hatred), § 185–187 (insult, defamation), § 241 StGB |
| **Religious and ethnic conflict spillover** | Conflicts in countries of origin (elections, civil wars, religious tensions) carried into city communities: incitement against an ethnic or religious group, glorification of armed groups, threats to diaspora opponents | Dehumanising language about an origin group, calls for exclusion or violence, mobilisation for confrontations | `hate`, `violence` | S1 (incitement to violence) / S2 | Remove, ban for incitement; neutral, consistent enforcement across all sides; consult native-speaker reviewers | § 130, § 111 (public incitement), § 129a/§ 89a context [COUNSEL] |
| **Exploitation at events** | Fake events to lure people; unsafe venues; "model castings" or "jobs abroad" used for trafficking recruitment; drink spiking; harassment at parties; extortionate "entry fees" | Vague venue, private address for a large party, requests for ID or passport copies, payment off-platform, reports after the event | `scam`, `violence`, `other` | S1 (trafficking, assault) / S2 | Remove event, ban organiser where malicious; contact attendees through the event if needed; police for crimes | § 232–233a StGB (trafficking, exploitation), § 177 (sexual assault) |
| **Minors on Hodi** | Under-18 users in student or family communities; adults contacting minors | Self-declared age in bio, school references, reports by parents or members | `child_safety` | S1 | Restrict and verify; remove the account if under 18 (Terms); grooming → §15.6 | § 176–176b, § 184b StGB |
| **Exploitative fundraising and religious fraud** | Fake funerals, medical emergencies or "church building" appeals; "deliverance" for a fee | Emotional pressure, unverifiable stories, many communities targeted at once | `scam` | S2 | Remove, ban when fraudulent; never judge a faith practice itself | § 263 StGB |
| **Unqualified legal and immigration advice** | Paid "asylum consultants" or "visa agents" giving wrong advice | Fees for "guaranteed" outcomes, impersonating lawyers | `scam`, `misinformation` | S2 | Remove commercial offers that are fraudulent; point to free counselling `[MIGRATION_COUNSELLING_LIST_DE]` | RDG (legal services act) [COUNSEL] |

### 3.2 General harms

| Harm | Examples | `report_reason` | Severity | Default response |
|---|---|---|---|---|
| Child sexual abuse material (CSAM), grooming | Any sexualised depiction of a minor; adult soliciting a minor | `child_safety` | S1 | §15.6 immediately; ban; never download, forward or screenshot |
| Non-consensual intimate images (NCII) | Sharing intimate images without consent, threats to do so | `sexual_content`, `privacy` | S1 | Remove immediately, ban, support victim |
| Credible threats of violence | "I know where you live", threats to attack an event | `violence` | S1 | Remove, ban, Art. 18 DSA assessment (§10.3) |
| Suicide and self-harm | Statements of intent, encouragement of self-harm | `self_harm` | S1 (imminent) / S3 | Imminent: §10.3 emergency; otherwise send support resources, remove only harmful encouragement |
| Terrorist and extremist content | Propaganda, recruitment, glorification of attacks | `violence`, `illegal` | S1 | Remove, ban; authority referral [COUNSEL] |
| Hate speech | Attacks on protected characteristics | `hate` | S2 | Remove; warn → suspend → ban by ladder |
| Harassment and bullying | Targeted insults, unwanted repeated contact, pile-ons | `harassment` | S2–S3 | Remove, warn, restrict; advise block |
| Adult sexual content | Pornography, sexual solicitation | `sexual_content` | S3 | Remove; warn; ban for commercial sexual solicitation |
| Spam and platform manipulation | Mass cold DMs, repetitive promotion, fake accounts, ban evasion | `spam` | S4 (S2 at scale) | Remove, restrict (cold DMs stop), ban for bots or evasion; §15.3 at scale |
| Misinformation | Health, election, immigration-law falsehoods likely to cause harm | `misinformation` | S3 | Remove only harmful falsehoods; otherwise no action; never "fact-check" opinions |
| Copyright | Uploaded photos, flyers or music without rights | `illegal`, `other` | S4 | Remove on a substantiated notice (UrhDaG, `compliance-assessment.md` §6.9 [COUNSEL]) |
| Malicious links | IP loggers, phishing, malware | `spam`, `scam` | S2 | Remove, add the domain to `blocked_domains`, ban if deliberate |

---

## 4. Prevention by design (what the product already enforces)

These controls exist in the schema today (file references are to `supabase/schema/`). Gaps are tracked in `docs/trust-safety/security-review.md` §6 (findings F-xx).

| Control | What it does | Where | Gaps |
|---|---|---|---|
| **No phone numbers** | Users never give a phone number; there is no phone field on profiles. Contact happens through in-app messages. | `001_core.sql` `profiles` | Business listings have an optional business phone; form copy must warn against private numbers. |
| **Message requests ("Send a Hodi" / "Karibu")** | DMs from strangers land as requests; the requester can send **at most 3 messages** until the recipient accepts (`REQUEST_PENDING`); the recipient can preview but not reply until accepting; declining blocks further messages (`BLOCKED`) | `005_rpc.sql` `start_direct_conversation`, `respond_message_request`; `003_triggers.sql` `before_message` | Group invitations bypass DM policy and the 3-message cap once group chats work (F-01, F-02). |
| **DM policy** | `requests` by default; `everyone`; `following_only` returns `DM_CLOSED` to strangers | `user_settings.dm_policy` | — |
| **Cold-DM limit** | 20 new message requests per day per user; restricted accounts cannot send cold DMs | `start_direct_conversation`, `enforce_rate_limit` | — |
| **Blocks** | Two-way invisibility of profiles, posts, comments, attendance; no follows, comments, reactions, DMs or notifications across a block; pending requests from the blocked user declined | `004_rls.sql` (`is_blocked_between`), `003_triggers.sql` `after_block` | Messages in group and community chats are still delivered (client must collapse them). Anonymous callers can probe whether two accounts block each other via a helper function (F-03). |
| **Rate limits** | Posts 10/10 min, comments 30/5 min, reactions 120/10 min, messages 60/min, cold DMs 20/day, communities 3/day, events 10/day, businesses 5/day, reports 20/h, follows 100/h, RSVPs 60/h, joins 30/h, groups 10/day, appeals 5/day, feedback 10/day (staff exempt) | `002_helpers.sql` `enforce_rate_limit`, triggers in `003_triggers.sql` | Limits are hard-coded; changing them needs a migration. |
| **Link blocklist** | Links to domains in `blocked_domains` are rejected (`BLOCKED_LINK`) in new posts and post edits, new comments, new events, new event comments, messages and message edits. Seeded with known IP-logger domains. | `002_helpers.sql` `contains_blocked_link`; `blocked_domains` (admin-writable) | Not checked in comment edits, profile bios, event edits and URLs, community texts, business fields, group titles (F-04). |
| **Account standing** | `restricted` accounts cannot create communities, events, businesses, groups or cold DMs; `suspended`/`banned` cannot post, comment, message or follow | `002_helpers.sql` `can_post`, `can_create` | Suspended and banned users can still react, RSVP, join communities and save posts; bans do not end sign-in sessions (F-07). |
| **Consent-gated heritage tags** | Heritage tags need a granted `heritage_affiliations` consent (`CONSENT_REQUIRED`), default to `private`, and are deleted on withdrawal | `003_triggers.sql` `check_heritage_consent`, `on_consent_record` | — |
| **Hidden membership** | Members can hide a membership from other members' member lists (community leaders and staff still see it); hidden communities are invite-only and invisible in search and on the map | `005_rpc.sql` `set_membership_hidden`; `004_rls.sql` | Helper functions callable by anyone reveal hidden memberships (F-03). |
| **Attendee-list visibility** | Organisers choose `everyone` / `attendees` / `organizer_only`; each user chooses `everyone` / `attendees` / `only_me` | `002_helpers.sql` `can_view_attendee` | Default is `attendees`, not `organizer_only` (decision open, PRD Q1). The event address is visible to everyone who can see the event. Helper reveals RSVPs (F-03). |
| **Map never shows users** | Only communities (city centroid + offset), events and approved businesses; no location permission; city member counts below 10 shown as 0 | `005_rpc.sql` `get_map_items`, `get_city_activity` | — |
| **Profile visibility** | `members` by default; signed-out visitors see only `public` profiles | `004_rls.sql` | Follow graph is visible to all members. |
| **Business review** | New listings are `pending` until staff approve | `003_triggers.sql` `before_business`, `005_rpc.sql` `admin_review_business` | Material edits to an approved listing send it back to `pending` (fixed 2026-12-11, F-05). Business fields are not checked against the link blocklist (F-04): check links during review. |
| **18+ policy** | Self-declaration recorded at onboarding | Client (`consent_records`, `profiles.age_confirmed_at`) | Not enforced server-side (F-10); not age assurance. |
| **Staff cannot read messages** | No RLS path for staff to conversations, participants, messages or chat media | `004_rls.sql`, `006_storage_realtime.sql`; test T13 | — |
| **Report snapshots** | Reports store an immutable copy of the reported content's text at report time (for messages also the image paths), so evidence survives deletion; staff can open images of reported messages and nothing else from the conversation | `003_triggers.sql` `before_report`; `006_storage_realtime.sql` `hodi_chat_media_reported` | Snapshots are cleared 12 months after the report is closed once `run_retention()` is scheduled. |
| **Verification** | Admin-only verified badge for profiles, communities and businesses | `005_rpc.sql` `admin_set_verified` | No documented verification criteria yet (§13). |

---

## 5. Detection

### 5.1 Sources

| Source | Status | Notes |
|---|---|---|
| **User reports** (8 target types, 13 reasons, optional DSA Art. 16 notice flag) | [BE] | Primary source. Reports require a signed-in account. |
| **Web notice form for people without an account** (DSA Art. 16) | [PLANNED] — public-launch blocker | Until then: `[DSA_CONTACT_POINT]` email, logged manually as a report by staff. |
| **Authority orders** (DSA Arts 9, 10) | Process §10 | Intake via `[DSA_AUTHORITY_CONTACT]`. |
| **Trusted flaggers** (DSA Art. 22) | Process only | Exempt while micro/small, but notices are processed with P1 priority (subject "Trusted flagger notice"). |
| **Proactive review of public content** (DSA Art. 7) | Manual | Staff may review public posts, public communities, events and business listings, e.g. after a brigading alert. Never private messages. |
| **Rate-limit telemetry** | Data exists; no UI | `rate_limit_events` (no client access) shows bursts by user and action; staff query via SQL with the service role. A "top rate-limited accounts (24 h)" panel is [PLANNED]. |
| **Keyword lists** | [PLANNED], staff review only | See §5.2. |
| **Hash matching of public images** (known CSAM) | Not planned for MVP | Requires counsel, a vendor agreement and a DPIA update (`compliance-assessment.md` §6.4). Never applied to private messages without a legal basis. |
| **AI triage** (`ai_triage` flag) | Off | §5.3. |

### 5.2 Keyword lists (staff review only)

Keyword lists help staff **find** public content to review. They never trigger an automatic action.

- **Scope:** public posts, comments, event descriptions and comments, community descriptions, business listings, profile bios. **Never** private, group or community chat messages (TDDDG § 3 [COUNSEL]).
- **Output:** a review list in the Admin Center ("keyword hits", [PLANNED]). A hit is not a report and creates no record against the user. A moderator decides with the same ladder as for reports, and the statement of reasons says "own initiative".
- **Contents:** slurs and dehumanising terms (EN, DE, FR, and community languages such as Pidgin, Amharic, Tigrinya, Somali, Arabic, Lingala, Twi, Yoruba, Hausa, Swahili as reviewers become available); scam patterns ("processing fee", "visa guaranteed", "Anmeldung garantiert", "Western Union only", "investment returns daily"); doxxing patterns ("Ausländerbehörde melden", "abschieben lassen", address formats). Lists are compiled and checked by native-speaker reviewers `[KEYWORD_REVIEWERS]` and reviewed every quarter to remove terms that mostly hit reclaimed or in-group use.
- **Storage:** lists are kept in a private operational store `[TS_PRIVATE_STORE]`, **not** in the public GitHub repository, because publishing them teaches evasion.
- **Bias check:** quarterly sample of hits by author group and language; terms that disproportionately flag Black users' in-group speech (e.g. reclaimed words, AAVE, Pidgin) are removed or down-weighted.

### 5.3 Automation stance

- **No automated consequential decisions.** No classifier, keyword list or rate limit removes content or sanctions an account (GDPR Art. 22, DSA Art. 17(3)(c) disclosure, `compliance-assessment.md` §9).
- `ai_triage` stays **off**. Before it can be switched on: DPIA update, EU AI Act classification check, Terms and Moderation Policy update (DSA Art. 14), bias evaluation on Hodi-like content in the relevant languages, and the rule that it may only **sort** the queue, never decide or hide.
- Rate limits and the link blocklist prevent actions but are not moderation decisions; nothing is recorded against the user (`moderation-and-appeals-policy.md` §4).

---

## 6. Queue prioritisation and target times

### 6.1 Priority rules

The Admin Center sorts open reports by priority, then by age (oldest first). Priority comes from the reason, the notice flag, the target type and simple signals. Moderators can raise (never silently lower) a priority; lowering needs a note.

| Priority | Default triggers | Examples |
|---|---|---|
| **P0 — urgent** | `child_safety`; `self_harm`; `violence` with a specific target, time or place; `privacy` where an address, location, documents or residence status are exposed; any report mentioning an event happening within 24 h with a safety concern | Grooming DM; "I will be at your church on Sunday"; posted home address; suicide note |
| **P1 — high** | `illegal_content_notice = true`; trusted-flagger or authority notices; `scam`; `impersonation`; `sexual_content` involving a real person without consent; ≥ 3 distinct reporters on one target within 1 h (brigading signal); reports against verified accounts or community owners | Fake visa recruiter; fake pastor asking for donations; racist pile-on on a business |
| **P2 — normal** | `hate`, `harassment`, `sexual_content` (other), `violence` (general), `privacy` (other) | Insults in comments; adult content in a post |
| **P3 — low** | `spam`, `misinformation`, `other`; business listings with wrong information | Repeated promotion; outdated opening hours |

### 6.2 Target times (internal targets, not promises)

Times run from report creation. "Staffed hours" are `[STAFFED_HOURS]` (to be set; initially working days only). The public targets in `content-reporting-policy.md` §8 are deliberately looser than the internal ones; if staffing cannot meet the public targets, the public text must be changed before launch, not ignored.

| Priority | First look (triage) | Decision | Public target (draft) |
|---|---|---|---|
| P0 | ≤ 1 h in staffed hours; on-call outside staffed hours once DAU > `[ONCALL_DAU_THRESHOLD]` | ≤ 4 h in staffed hours | 24 h |
| P1 | ≤ 8 h | ≤ 24 h | 72 h (illegal-content notices) |
| P2 | ≤ 24 h | ≤ 48 h | 7 days |
| P3 | ≤ 72 h | ≤ 7 days | 7 days |
| Appeals | ≤ 72 h | ≤ 7 days | 14 days (`moderation-and-appeals-policy.md` §8) |
| Business submissions | — | ≤ 3 working days | — |
| Authority orders (Art. 9/10 DSA) | Same day | As the order requires | — |

SLA attainment is a guardrail metric (`docs/strategy/product-strategy.md` §8). Breaches are reviewed weekly.

### 6.3 Triage steps (every report)

1. `mod_set_report_status(report, 'in_review')` to claim it (sets the assignee).
2. Read the **snapshot** first (what was reported), then the live target if it still exists, then context: the target user's previous `moderation_actions`, other open reports on the same target or user, and (for communities and events) the organiser.
3. Check for **S1 indicators**. If present: switch to the emergency path (§10.3) before anything else.
4. Decide using the ladder (§7) and record policy code + reason (§8).
5. Resolve with `mod_resolve_report` (it notifies the reporter automatically). For several reports on the same target, act once with `mod_resolve_report` on the first and resolve the duplicates with the same action or `dismiss_report` with reason "Duplicate of a report we already acted on".

---

## 7. Enforcement ladder

### 7.1 Actions and what they actually do

All actions go through `_apply_moderation` (`005_rpc.sql`): they require a policy ground and a reason of at least 5 characters, write a `moderation_actions` row (`automated = false`), write an audit log entry `moderation.<action>`, and (except `dismiss_report`) send the affected user a `moderation` notification containing the statement of reasons.

| `moderation_action_type` | Effect in the system [BE] | Use when | Reversible? |
|---|---|---|---|
| `warn` | Records the warning and notifies the user. No functional limit. | First minor violation; borderline content left up | Appeal reversal changes only the appeal status |
| `remove_content` | **Post:** `removed_at` + `removed_reason` (hidden from everyone except author and staff). **Comment, event comment, community, event:** `removed_at` (hidden). **Message:** text erased (`body = null`, `deleted_at`) — **irreversible**. **Business:** status `suspended`. **User:** no effect (use an account action instead). | Content breaks the rules or is illegal | Yes via `restore_content`, **except messages** |
| `restore_content` | Clears `removed_at` (post, comment, event comment, community, event); business back to `approved`; no effect on messages | Reversal on appeal or own correction | — |
| `restrict` | `account_restrictions.status = restricted` for N days (`p_suspend_days`) or indefinitely; user can read, post, comment, message existing contacts; **cannot** create communities, events, businesses, groups or cold DMs | Spam, misuse of messaging, repeated minor violations | Yes, `lift_restriction`; expires automatically |
| `suspend` | `suspended` for N days or indefinitely; no posting, commenting, messaging or following | Serious or repeated violations | Yes; expires automatically |
| `ban` | `banned`, indefinite; same limits as suspension | Immediate-ban list (§7.2), persistent violations | Yes, `lift_restriction` |
| `lift_restriction` | Status back to `active` | Reversal, early lift | — |
| `dismiss_report` | Records "no violation"; no notification to the reported user; reporter gets `no_violation_found` (when resolved via `mod_resolve_report`) | No violation, duplicate, or not actionable | Reporter may appeal; reversal reopens the report |

**Staff accounts** can only be restricted, suspended or banned by a `super_admin` [BE].

**Known limitations to work around until fixed** (security review §6):

- Suspended and banned users can still react, RSVP, join communities and save posts, and a ban does not end their session (F-07). For bans in S1 cases, also ban the user at the authentication level (Supabase Auth admin API `ban_duration`, run server-side by a super admin) so they cannot sign in, and record that in the case note.
- Removing a message erases it permanently; the report snapshot keeps the text for evidence. Decide carefully.
- Removing a post does not delete its image files in storage. Removing a message deletes its attachment rows but not the files; staff can still open the files of reported messages through the report snapshot (see §10.4 for when files must be deleted).
- Community and event removal hides them but does not notify members or attendees. Post an announcement or message the organiser if attendees need to know (e.g. a fraudulent event).
- `remove_content` on a `user` target does nothing. To remove a profile's content (bio, avatar), restrict the account and ask the user to change it, or remove specific content items. A staff tool to clear a profile field is [PLANNED].

### 7.2 Escalation levels

Aligned with `moderation-and-appeals-policy.md` §6. Strikes (any action other than `dismiss_report`, `restore_content`, `lift_restriction`, or reversed on appeal) count for **12 months** [PROPOSED]. Staff count strikes manually from the user's `moderation_actions` history; an automatic counter is [PLANNED].

| Level | Typical trigger | Action(s) |
|---|---|---|
| 1 | First minor violation | `remove_content` (with a note) or `warn` |
| 2 | Repeat minor or first moderate violation | `remove_content` + `warn` |
| 3 | Continued violations, spam patterns, messaging misuse | `restrict` 7 days, then 30 days |
| 4 | Serious or repeated violations (harassment campaign, hate speech, scam attempt) | `suspend` 1, 7 or 30 days (+ `remove_content`) |
| 5 | Persistent violations after suspension | `ban` |
| **Immediate ban** | CSAM or grooming; credible threats of violence; terrorist content; sextortion or NCII; organised fraud; doxxing or outing that endangers someone; ban evasion; impersonation of Hodi staff or authorities | `remove_content` on every item + `ban` (+ Auth ban + §10 where required) |

Rules of thumb: act on the content first, then the account; prefer `restrict` for spam (it stops cold DMs and creation without silencing a person in existing conversations); never use a suspension to "win" a disagreement between community factions.

### 7.3 Repeat notifiers and appellants (DSA Art. 23)

After a written warning, staff may stop processing reports or appeals from a person who frequently submits manifestly unfounded ones, for a set period (`content-reporting-policy.md` §11). There is no system switch for this yet [PLANNED]; until then, record the decision in the case note and dismiss with the template in §8.3.

---

## 8. Statements of reasons

### 8.1 What the system sends [BE]

The `moderation` notification payload already contains: `action`, `policy_ground`, `reason`, `target_type`, `target_id`, `expires_at`, `territorial_scope` ("all regions where Hodi is available"), `triggered_by` (`user_notice` or `own_initiative`), `automated_detection: false`, `automated_decision: false`, `appealable: true`, and `redress` text (appeal within 6 months, out-of-court dispute settlement under DSA Art. 21, courts). The client renders it in the user's language (PRD §6.9). Email delivery is [PLANNED].

`docs/legal/drafts/moderation-and-appeals-policy.md` §7 says the payload does not yet include the trigger and redress text; it does (see `005_rpc.sql` `_apply_moderation`). The draft note should be updated.

**Policy-ground field:** use a code plus label, e.g. `CG-03 Scams and fraud` or `LAW-DE § 130 StGB (Volksverhetzung) [counsel-reviewed]`. Only use a `LAW-DE` ground when the illegality assessment has been checked against a counsel-approved guide; otherwise use the Community Guidelines ground.

**Reason field (shown to the affected user and, for report-based decisions, readable by the reporter):** state the facts briefly, never include the reporter's identity or other people's personal data, never include slurs verbatim (describe them), and write in plain English (German version once DE is live).

### 8.2 Templates for the affected user

Placeholders in `{curly}` are filled by the moderator.

| Situation | `policy_ground` | `reason` template |
|---|---|---|
| Post/comment removed (rules) | `CG-0x {label}` | "Your {post/comment} from {date} was removed because it {short description, e.g. 'insulted another member because of their origin'}. This breaks our Community Guidelines, section {x}." |
| Content removed (illegal) | `LAW-DE {§} [counsel-reviewed]` | "Your {item} from {date} was removed because we consider it illegal in Germany ({short legal description}). It also breaks our Community Guidelines, section {x}." |
| Message removed | `CG-0x {label}` | "A message you sent on {date} was removed after a participant in the conversation reported it. It {short description}. Removed messages cannot be restored." |
| Warning | `CG-0x {label}` | "This is a formal warning about {short description} on {date}. Further violations within 12 months can lead to restrictions on your account." |
| Restriction | `CG-0x {label}` | "Your account is restricted until {date} because {short description}. You can still read, post, comment and message people you are already talking to. You cannot create communities, events, group chats or business listings, or send new message requests." |
| Suspension | `CG-0x {label}` | "Your account is suspended until {date / 'further notice'} because {short description}. During this time you can read Hodi, download your data, appeal, or delete your account, but you cannot post, comment, message or follow." |
| Ban | `CG-0x {label}` | "Your account has been permanently banned because {short description}. You can download your data, appeal this decision or delete your account." |
| Community removed | `CG-13 Communities` + specific | "The community '{name}' was removed because {short description}. Members can no longer see it." |
| Event removed | `CG-12 Events` + specific | "Your event '{title}' on {date} was removed because {short description}." |
| Business listing suspended | `CG-03` / `CG-04` / other | "Your listing '{name}' was suspended because {short description}. It is not visible to others. You can appeal or contact us to correct it." |
| Reversal (restore / lift) | Same ground as the original | "After review, we reversed our decision of {date}: {short explanation}. We're sorry for the trouble." |

### 8.3 Templates for reporters and appellants

| Situation | Where | Template |
|---|---|---|
| Report received | Client confirmation [CL] | "Thanks. We received your report (reference {short id}). A person will review it. If someone is in immediate danger, call 110 or 112." |
| Action taken | `report_update` (`action_taken`) [BE] | "We reviewed your report and took action. We don't share details about other people's accounts. If you disagree, you can ask for a review in My reports." |
| No violation found | `report_update` (`no_violation_found`) [BE] | "We reviewed your report and found that the content does not break our rules or the law as far as we can tell. You can ask for a second review in My reports, block the account, or contact {[DSA_CONTACT_POINT]}." `dismiss_report` reason: "No violation of the Community Guidelines or applicable law found after review." |
| Duplicate | `dismiss_report` reason | "Duplicate of a report we already acted on." |
| Unfounded-notice warning (Art. 23) | Email/manual | "Several of your recent reports were clearly unfounded. If this continues, we may stop processing your reports for {period}." |
| Appeal upheld | `appeal_decision` (`upheld`) + note | "A different moderator reviewed your appeal and confirmed the decision because {short reason}. You can still turn to a certified out-of-court dispute settlement body or the courts." |
| Appeal reversed | `appeal_decision` (`reversed`) + note | "A different moderator reviewed your appeal and reversed the decision: {short reason}." |

---

## 9. Appeals (internal complaint handling)

**Who can appeal [BE]:** the affected user, and the reporter whose report led to the decision (including dismissals). One appeal per person per decision, 10–3,000 characters, 5 per day. Appeals are filed from Settings → Account status (affected user) or My reports (reporter) [CL]. Deadline: at least 6 months after the decision (policy; not enforced in the database).

**Process**

1. Appeal arrives as `open` in the Admin Center appeal queue.
2. A **different** moderator (not the one in `moderation_actions.moderator_id`) reviews the original evidence (snapshot, live content, history) and the appeal text. The database refuses a self-review unless the reviewer is `super_admin` [BE].
3. Decide with `mod_resolve_appeal(appeal, reverse, note)`:
   - **Reverse:** `remove_content` → content restored (not possible for messages); `restrict`/`suspend`/`ban` → `lift_restriction`; `dismiss_report` → report reopened and re-queued at its original priority; `warn` → only the appeal status changes.
   - **Uphold:** decision stands.
   The appellant receives `appeal_decision` with the note (templates §8.3).
4. If new facts justify a **different** action (e.g. suspension shortened to a restriction), reverse and then apply the new action with its own statement of reasons.

**Independence rule (process, until enforced in code):** the `super_admin` exception exists so a sole operator can work at all. It must **not** be used for appeals on the super admin's own decisions once a second reviewer exists. Before public launch, either remove the exception in `mod_resolve_appeal` or log every use in the case notes and include the count in the annual summary (§11).

**External redress (to show in the statement of reasons):** certified out-of-court dispute settlement bodies (DSA Art. 21; list at `[ODS_BODY_LIST_URL]`), complaint to the Digital Services Coordinator (Bundesnetzagentur), courts.

**Quality loop:** monthly, review all reversed appeals and a 10% sample of upheld ones; update templates and guidance where decisions were inconsistent. Appeal reversal rate is a guardrail metric.

---

## 10. Authorities, law-enforcement requests and emergencies

All contact points are placeholders until the operator has appointed them: `[LAW_ENFORCEMENT_CONTACT_EMAIL]`, `[DSA_AUTHORITY_CONTACT]` (DSA Art. 11 single point of contact for authorities, languages DE/EN), `[DSA_CONTACT_POINT]` (Art. 12, for users), `[LEGAL_COUNSEL_CONTACT]`, `[EMERGENCY_ONCALL_NUMBER]`.

### 10.1 What data Hodi holds (for answering requests accurately)

- Account data: email, username, display name, profile fields, settings, consent records, roles, account restrictions.
- Content: posts, comments, events, communities, businesses; messages (text and images) stored on the hosting provider and **not accessible through any staff tool**.
- Moderation records: reports with snapshots, moderation actions, appeals, audit logs.
- Activity metadata: `last_active_at`, rate-limit events, timestamps on content.
- IP addresses and device data: **not stored in app tables**. The hosting provider's authentication and API logs may contain IP addresses for a limited period `[HOSTING_LOG_RETENTION]` [COUNSEL: whether and how these can be disclosed].
- Not held: phone numbers, residence or immigration status, ID documents, precise user locations.

### 10.2 Requests from authorities (non-emergency)

1. **Intake.** Requests only via the published authority contact or formal post. Log each request in the legal register `[LEGAL_REQUEST_REGISTER]` (date, authority, legal basis cited, scope, deadline).
2. **Verify** the requester (call back via an official number, never one given in the request) and the legal basis. Candidate bases for counsel to check: DSA Art. 9 (orders to act) and Art. 10 (orders to provide information); TDDDG §§ 21–24 (disclosure of subscriber and usage data); StPO § 100j (subscriber data), § 95 (production orders), §§ 94–98 (seizure) [COUNSEL — all references to be confirmed].
3. **Scope minimisation.** Disclose only what the order covers. Message content is disclosed only on an order that counsel has confirmed covers private communications (TDDDG § 3; potential criminal liability under § 206 StGB for unlawful disclosure [COUNSEL]). Extraction of message content needs two people (four-eyes), runs through the hosting provider's database with the service role, and is logged in the legal register.
4. **Respond** to the authority with what was done (DSA Arts 9(1), 10(1)).
5. **Inform the affected user** (DSA Arts 9(5), 10(5)) unless the authority lawfully asks us not to, with the reasons and redress.
6. **Preservation requests:** when asked to preserve data pending an order, export the relevant rows to an encrypted, access-controlled location `[EVIDENCE_STORE]` and suspend deletion for that account (account deletion by the user would otherwise cascade) [COUNSEL: how to handle a user's erasure request during a preservation hold].
7. **Never** volunteer data about a person's residence status (we do not hold it) and never contact immigration authorities about users on our own initiative.

### 10.3 Emergencies (threat to life or safety, DSA Art. 18)

Triggers: credible threat to kill or injure, imminent suicide risk, a child in danger, trafficking or kidnapping indications, a violent incident at an event.

1. **Act on the platform first:** remove the threatening content (snapshot keeps evidence), restrict or ban the account, Auth-ban if needed.
2. **Assess within minutes:** is there an identifiable person at risk and a credible, specific threat? If yes:
3. **Inform the police.** Immediate danger in Germany: **110** (police) / **112** (emergency services). For DSA Art. 18 notifications, the receiving authority in Germany is reportedly the **BKA** [VERIFY: channel and format `[BKA_ART18_CONTACT]`]; if the Member State concerned is unclear, Germany or Europol (Art. 18(2)). Provide what we hold: the content (snapshot), account data, timestamps, and why we believe there is a threat.
4. **Support the person at risk** where we can reach them in-app: safety message with emergency numbers and support services `[HELPLINE_LIST_DE]` (e.g. TelefonSeelsorge, listed in the Community Guidelines as [VERIFY]).
5. **Document** in the case note and legal register: times, who decided, what was sent to whom.
6. Self-harm without imminent risk: do not involve police; send resources, keep supportive content up, remove only encouragement of self-harm.

### 10.4 CSAM and child safety

- **Do not** open, download, screenshot, forward or store suspected CSAM beyond what the report snapshot already contains. Possession and distribution are criminal offences (§ 184b StGB) [COUNSEL: the exact handling procedure for a provider, including evidence preservation].
- Remove the content immediately (`remove_content`), ban the account, Auth-ban it.
- `remove_content` hides the post or erases the message text but **does not delete image files**. Post images stay in the `post-media` bucket (readable by any signed-in user who knows the path, F-08) and chat images in `chat-media` (staff can view them only through the report snapshot). Have a super admin delete the storage objects server-side after counsel has confirmed the evidence-preservation step. A staff tool for this is [PLANNED].
- Report to the police/BKA `[BKA_CSAM_CONTACT]` and, as counsel advises, to a German hotline that is an INHOPE member `[CSAM_HOTLINE_DE]` [VERIFY]. Preserve the record for the period counsel sets.
- Limit access to the case to the two most senior staff; offer the reviewer a debrief (§12.1).
- Google Play Child Safety Standards require a published child-safety contact and CSAM handling standard (`compliance-assessment.md` §10) — `[CHILD_SAFETY_CONTACT]`.

---

## 11. DSA transparency reporting and records

- **Status:** while Hodi is a micro or small enterprise, the Art. 15 annual transparency report, Art. 24(1)–(2) publications and submission of statements of reasons to the EU Transparency Database (Art. 24(5)) do not apply (Art. 15(2), Art. 19) (`compliance-assessment.md` §4). Keep a size assessment on file.
- **Applies now:** Art. 24(3) — give the average monthly active recipients (AMAR) to the Digital Services Coordinator (Bundesnetzagentur) or the Commission **on request**. Method: monthly count of distinct signed-in users with `last_active_at` in the month, plus a documented estimate for signed-out visitors once web analytics exist (none at launch); average over the last 6 months. Keep the calculation and its results `[AMAR_RECORD]`.
- **Voluntary annual summary** (`moderation-and-appeals-policy.md` §14, owner to decide): reports received by reason and target type, actions by type, share own-initiative vs notice, median time to decision by priority, appeals received/reversed, authority orders received, use of the super-admin appeal exception. All figures come from `reports`, `moderation_actions`, `appeals` and the legal register; no personal data is published.
- **Record design:** keep `moderation_actions` fields compatible with the Transparency Database schema (decision type, ground, facts, automation, territorial scope) so submission can start when the exemption ends.
- **Retention:** reports, snapshots, actions and appeals are kept per `data-retention-policy.md` [PROPOSED]. The server-only function `run_retention()` (`005_rpc.sql`) clears report snapshots 12 months after a report is closed, purges removed posts and comments 6 months after removal (posts only if no appeal is open), audit logs after 3 years and rate-limit events after 2 days. It is **not scheduled yet** (pg_cron, security review F-15). Periods are proposals pending owner/DPO sign-off. Before a preservation hold (§10.2), make sure the retention job will not purge the evidence.

---

## 12. Moderator wellbeing and staffing

### 12.1 Wellbeing

- **Exposure limits:** no more than `[MAX_SENSITIVE_HOURS]` hours per day on P0/P1 queues; breaks every 50 minutes; nobody reviews CSAM or graphic violence alone or at the end of a shift without a debrief.
- **Tool design:** images in reports and media blurred by default with a "reveal" click; greyscale option; audio muted [CL/PLANNED].
- **Rotation:** alternate sensitive queues with business reviews, feedback or community support.
- **Support:** access to confidential counselling `[EAP_PROVIDER]` for everyone who moderates, including the owner and any volunteers who escalate cases; debrief after every S1 case.
- **Identity protection:** moderators act under the "Hodi Trust & Safety" name in all user-facing messages; staff personal names are never shown to users.
- **Community moderators** are volunteers: they get the organiser guidelines (§14), a direct escalation route, and are told they can hand any distressing case to Hodi.

### 12.2 Staffing model [ASSUMPTION]

No public benchmark for a platform like Hodi was found. The model below is a planning assumption to be recalibrated with closed-beta data.

- Reports per day ≈ DAU × **0.5–2 %** [ASSUMPTION]
- Average handling time ≈ **6 minutes** per report including documentation (P0 cases take much longer) [ASSUMPTION]; appeals ≈ 5 % of actions at ~15 minutes; business reviews ~10 minutes each.
- Productive moderation time ≈ **5 hours** per FTE per day; **7-day coverage** factor 1.4.
- Floor: at least **2 trained people with the `moderator` role** at any stage after the closed beta starts (independence of appeals, holidays, wellbeing).

| DAU | Reports per day | Moderation hours per day | FTE (incl. 7-day coverage) | Practical staffing |
|---|---|---|---|---|
| 1,000 | 5–20 | 0.5–2 | 0.15–0.6 | Owner + 1 trained part-time reviewer |
| 5,000 | 25–100 | 2.5–10 | 0.7–2.8 | 2–3 part-time; P0 on-call during staffed hours |
| 20,000 | 100–400 | 10–40 | 2.8–11 | Dedicated T&S lead + team or vetted vendor; evening/weekend cover |
| 50,000 | 250–1,000 | 25–100 | 7–28 | 24/7 P0 on-call; tooling v2 required |
| 100,000 | 500–2,000 | 50–200 | 14–56 | Full T&S function; language specialists |

Beta measurement: reports per 1,000 DAU, handling time per priority, appeal rate. Update this table after 8 weeks of beta.

---

## 13. Admin Center tooling

### 13.1 Available now (backend) [BE]

| Need | Function |
|---|---|
| Report queue, claim | `reports` (staff read), `mod_set_report_status` |
| Decide a report | `mod_resolve_report(report, action, policy, reason, days)` |
| Act without a report | `mod_take_action(target_type, target_id, action, policy, reason, days)` |
| Appeals | `appeals` (staff read), `mod_resolve_appeal` |
| User lookup | `admin_list_users(search, …)` (status, restriction end, roles, last active) |
| Roles | `admin_set_role` (admins: moderator; super admins: admin, super_admin) |
| Verification, featuring | `admin_set_verified`, `admin_set_featured` |
| Business review | `admin_review_business` |
| Link blocklist | `blocked_domains` (staff read, admin write) |
| Feature flags, announcements | `feature_flags`, `announcements` (admin write) |
| Audit | `audit_logs` (admin read) |
| Stats | `admin_stats` |

### 13.2 UI requirements before closed beta [CL]

Priority sort and SLA timers (§6); filters by priority, reason, target type, city, status; snapshot view with blur-by-default; one-click context (target user's moderation history, other reports on the same target); template picker for policy ground and reason (§8); duplicate resolution; appeal queue that hides the decide button from the original moderator; business review queue with diff of submitted fields; verification checklist (§13.4).

### 13.3 Moderation tooling v2 [PLANNED] (roadmap "Later")

Case management (group reports into cases with notes), strike counter, keyword review queue (§5.2), rate-limit telemetry panel, bulk actions for spam waves, profile-field clearing, reporter-suspension switch (Art. 23), SoR email delivery, AMAR and annual-summary export, evidence export for authorities with access logging, reveal-logging for sensitive media, soft removal with reasons and audit for community moderators, a non-user web notice form feeding the same queue.

### 13.4 Verification criteria (proposal)

Verify only when there is a real impersonation risk: community leaders, registered associations (e.V.), faith communities, businesses with a public presence, and public figures. Evidence: an email from the organisation's official domain, a link from the organisation's website or social account to the Hodi profile, or a register extract. Never ask for personal ID documents or residence documents. Record evidence location in the case note, not in the database.

---

## 14. Community organiser moderation guidelines

Community owners, admins and moderators are volunteers who run their own spaces. Hodi gives them tools and backs them up. These guidelines will be published in the organiser help centre.

### 14.1 Your tools

| You can | Who | How |
|---|---|---|
| Approve or reject join requests (private communities) | Owner, admin, moderator | Members tab |
| Remove, ban or unban members | Owner, admin, moderator (moderators cannot act on admins or other moderators) | Members tab |
| Promote to moderator / demote | Owner, admin | Members tab |
| Make admin, transfer ownership | Owner | Members tab |
| Create invite links (with expiry and max uses) | Owner, admin, moderator | Invite |
| Pin posts | Owner, admin, moderator | Post menu |
| Delete posts and comments in your community | Owner, admin, moderator | Post/comment menu |
| Create community events | Owner, admin, moderator | Events |
| Edit name, description, rules, visibility | Owner, admin | Settings |

**Important:** deleting a post or comment as a community moderator **permanently deletes it** (replies to a deleted comment stay, under a "deleted comment" placeholder). It is not recorded in Hodi's moderation log and the author does not get a statement of reasons. So:

- If something may be **illegal** or dangerous (threats, doxxing, scams, child safety, hate speech), **report it to Hodi first** and let Hodi act. Do not delete it yourself; deleting destroys the evidence.
- Use deletion for clear breaches of your community rules (off-topic promotion, repeated spam).
- Community moderators cannot remove messages in the community chat; report them to Hodi.

### 14.2 Your responsibilities

1. **Publish clear rules** in the community's Rules field, in line with the Hodi Community Guidelines. Your rules can be stricter, never looser.
2. **Be fair and consistent.** Apply the same rules to friends, elders, sponsors and newcomers.
3. **Never collect phone numbers, ID copies, residence documents or money** as a condition for joining. Never ask about anyone's residence status.
4. **Protect privacy.** Remind members that hidden memberships are still visible to community leaders and Hodi staff, and never reveal who is in a hidden or sensitive community.
5. **No outing.** Never reveal or hint at a member's sexuality, religion, health, residence status or address.
6. **Separate disagreements from violations.** Arguments about politics in countries of origin are allowed; calls for violence, dehumanisation of groups and threats are not.
7. **Hand over when you leave.** Transfer ownership before you leave or delete your account. If you delete your account without doing so, Hodi automatically hands the community to the longest-standing admin (then moderator, then member), or deletes it if nobody else is left. Events you organised, including community events, are deleted with your account.
8. **Conflicts of interest.** If you are personally involved in a dispute, let another moderator or Hodi decide.

### 14.3 Sensitive communities

For faith, LGBTQ+, survivors', health, newcomer-support or political communities: consider **private** (approval) or **hidden** (invite-only) visibility; use invite links with an expiry; screen join requests (a short profile check, never documents); remind members that screenshots can leave Hodi.

### 14.4 Events safety checklist

- Give an accurate title, time, venue and price. Paid entry must be stated in "Price info".
- For events in private homes, **don't put the exact address in the event**: everyone who can see the event can see the address. Share it by message with confirmed attendees.
- Set a realistic **capacity** and attendee-list visibility (`organizer_only` for sensitive events).
- Name an on-site contact; for parties, an awareness person or team (drink-spiking awareness, safe way home, a quiet space).
- Respect venue capacity and German event rules (noise, youth protection: no under-18s at 18+ parties, no alcohol to minors).
- If something happens at your event: call **110/112** in an emergency, then report the event or accounts involved to Hodi.
- Cancel through the event (status "cancelled") and post an update; attendees are not notified automatically yet.

### 14.5 Escalate to Hodi when

Threats, doxxing, outing, child safety, scams or fake fundraisers, impersonation of you or another leader, coordinated attacks (many new accounts), or anything you are not comfortable deciding. Use **Report** on the item (choose the closest reason; tick "I believe this is illegal" if so) or contact `[ORGANIZER_SUPPORT_CONTACT]`.

### 14.6 Hodi's commitments to organisers

A named escalation route; priority handling of reports from verified organisers (P1, §6.1); verification for established leaders and organisations (§13.4); no paywall on safety tools; a quarterly organiser safety update.

---

## 15. Incident response runbooks

### 15.1 Common framework

| Severity | Definition | Response |
|---|---|---|
| **SEV1** | Risk to life or safety; confirmed personal-data breach; staff account compromise; platform-wide abuse wave | Incident lead named within 30 min (staffed hours) or as soon as reachable; all other work paused |
| **SEV2** | Contained abuse wave in one city or community; single user account takeover with harm; suspected breach under investigation | Lead named same day |
| **SEV3** | Isolated issue with low impact | Normal queue |

Roles: **incident lead** `[INCIDENT_LEAD]` (decides), **scribe** (timeline in `[INCIDENT_LOG]`), **comms** `[COMMS_CONTACT]` (user and partner communication), **legal** `[LEGAL_COUNSEL_CONTACT]`. With one person today, the owner holds all roles; a named backup `[INCIDENT_BACKUP]` is a beta entry criterion.

Every SEV1/SEV2 ends with a written post-incident review within 10 working days: timeline, root cause, what worked, actions with owners. Blameless format.

### 15.2 Account takeover

**Member account**
1. Confirm via the user's support request (from the account's email) or clear signals (bio changed to scam links, mass cold DMs).
2. Contain: `mod_take_action('user', id, 'restrict', 'CG-09 Account security', 'Temporarily restricted to protect your account after suspicious activity.', 3)`; sign out all of the user's sessions and send a password reset through the Supabase Auth admin tools (server-side, super admin).
3. Clean up: remove content posted by the attacker (`remove_content`, reason "Posted by someone who accessed your account without permission"), check new follows and messages sent.
4. Restore: `lift_restriction` once the user has reset the password; recommend a unique password. (MFA for members is [PLANNED].)
5. If the attacker sent scam messages: warn recipients via a staff announcement or direct notice [PLANNED tooling]; consider adding phishing domains to `blocked_domains`.

**Staff account (SEV1)**
1. A `super_admin` revokes the staff roles (`admin_set_role`), ends sessions and resets credentials in the Supabase dashboard; rotate any keys the person could reach (service role key, Lovable/hosting access, `[SECRETS_LIST]`).
2. Review `audit_logs` since the suspected compromise: role changes, moderation actions, verification and featuring changes, blocked-domain edits, feature-flag changes, `purge_demo_data` or `bootstrap_super_admin` use. Reverse malicious actions (`restore_content`, `lift_restriction`).
3. If personal data may have been accessed (e.g. via `admin_list_users`, reports), start §15.4.
4. **Super-admin compromise** (the owner's account): there is only one super admin today. A documented break-glass procedure `[BREAK_GLASS_PROCEDURE]` (second super admin held offline, hosting-provider owner access with hardware-key MFA) is a pre-launch requirement (security review §7).

### 15.3 Mass spam or brigading attack

1. **Detect:** burst of reports on one target or many new accounts with similar names, links or text; rate-limit hits; sign-up spike in `admin_stats.signups_by_day`.
2. **Contain (minutes):**
   - Add malicious domains to `blocked_domains` (admin; takes effect immediately for new posts, comments, events and messages).
   - Turn on CAPTCHA (if not yet on) and, if needed, temporarily disable new sign-ups in the Auth settings.
   - Hide affected features via feature flags where the client honours them (e.g. `group_chats`); note that flags are client-side only.
   - For a targeted user or business: advise them to set profile visibility to `members`, `discoverable` off, DM policy `following_only`; for an event, set community/private visibility temporarily.
3. **Clean up (hours):** restrict or ban the participating accounts (`ban` for bots and coordinated hate; one call per account today — bulk tool [PLANNED]); remove their content; resolve duplicate reports.
4. **Recover:** lift emergency settings; post an update to affected communities; review whether rate limits need a migration.
5. **Report:** if the attack includes incitement or threats, assess §10.3 and criminal complaints with counsel.

### 15.4 Personal-data breach (GDPR Arts 33–34)

1. **Become aware → start the clock.** Record the time of awareness. A breach is any breach of security leading to accidental or unlawful destruction, loss, alteration, unauthorised disclosure of, or access to personal data (Art. 4(12) GDPR).
2. **Contain:** revoke leaked keys (service role, API keys), close the hole (RLS policy, function grant, storage policy), preserve logs. Inform the processor(s) (Lovable Cloud / Supabase) and request their logs.
3. **Assess risk** within 24 h: categories of data (special categories? heritage tags, faith communities, messages, hidden memberships), number of people, likely consequences (e.g. outing of residence status, religion, sexuality).
4. **Notify the supervisory authority within 72 hours** of becoming aware, unless the breach is unlikely to result in a risk (Art. 33(1)). Authority: `[SUPERVISORY_AUTHORITY]`. Use its online form; give what is known and follow up in phases (Art. 33(4)). Contact person: `[DPO_NAME_AND_CONTACT]`.
5. **Notify affected users without undue delay** if the risk is high (Art. 34), in clear language (DE/EN), with what happened, likely consequences, what we did, and what they can do (change password, review privacy settings).
6. **Other notifications [COUNSEL]:** if the messaging service is an NI-ICS, check whether TKG/TDDDG incident or breach notification duties to the Bundesnetzagentur and/or BfDI apply (`compliance-assessment.md` §6.2, L2). Google Play user-data policy may require notice to Google.
7. **Document every breach**, including ones not notified, with facts, effects and remedial action (Art. 33(5)) in `[BREACH_REGISTER]`.
8. Post-incident review; add a regression test to `supabase/test/rls_security_tests.sql` for any authorization flaw.

### 15.5 Doxxing or outing incident

1. **Remove immediately** every item with the personal data: post (`remove_content`), comments, event comments, reshares (search for posts with `shared_post_id` pointing at it), messages reported by participants. Report snapshots keep the evidence.
2. **Stop the actor:** ban for doxxing that endangers someone (immediate-ban list), otherwise suspend; Auth-ban if there are threats.
3. **Threat assessment:** an address or location combined with a threat → §10.3 (police). Residence status outing → never involve immigration authorities; advise the victim of independent counselling `[MIGRATION_COUNSELLING_LIST_DE]` and legal aid `[LEGAL_AID_LIST_DE]`.
4. **Protect the victim** (with their consent): help them set `profile_visibility = members`, `discoverable` off, DM policy `following_only`, hide community memberships, change username, review attendee visibility on events, block the actor and associated accounts.
5. **Check spread:** other communities and group chats (participants can report), copies by other accounts (brigading pattern → §15.3).
6. **Follow up** with the victim after 48 h and 7 days.

### 15.6 Sextortion, NCII and child-safety incidents

1. Remove content, ban, Auth-ban (§7.2 immediate ban).
2. Victim support: tell them not to pay, not to send more images, to keep evidence (screenshots for police), and to report to the police; point to `[HELPLINE_LIST_DE]`. For intimate-image abuse, point to `[NCII_SUPPORT_SERVICE]` [VERIFY].
3. Minors or CSAM involved → §10.4. Credible threats → §10.3.
4. Look for other victims: check whether the actor sent many message requests (rate-limit telemetry) and warn recipients where appropriate [PLANNED tooling].

### 15.7 Safety incident at an event advertised on Hodi

1. Emergency services first (by those present). Hodi's role is after the fact.
2. Remove the event if it was fraudulent or dangerous; suspend or ban the organiser if responsible; preserve the event record.
3. Cooperate with police requests (§10.2); offer affected attendees resources.
4. Review: was the event flagged before? Did the organiser follow §14.4? Update guidelines.

---

## 16. Open items and launch blockers (trust & safety)

| # | Item | Blocks |
|---|---|---|
| T1 | Second trained reviewer; remove or govern the super-admin appeal exception (§9) | Closed beta |
| T2 | Admin Center queue UI with priorities, SLA timers, templates, blur (§13.2) | Closed beta |
| T3 | Contact points: `[DSA_CONTACT_POINT]`, `[DSA_AUTHORITY_CONTACT]`, `[LAW_ENFORCEMENT_CONTACT_EMAIL]`, `[CHILD_SAFETY_CONTACT]` published | Closed beta |
| T4 | Counsel review of §3 offence list, §10 procedures, CSAM handling, preservation vs erasure | Public launch |
| T5 | Web notice form for non-users (DSA Art. 16) | Public launch |
| T6 | Fix F-01, F-02, F-03, F-04, F-07 (security review §6) — **done 2026-12-11** (tests T31–T34); the findings still open are listed in security review §6 | Closed beta (F-01, F-02) / public launch (rest) |
| T7 | Break-glass procedure and second super admin | Public launch |
| T8 | Helpline and support-service lists verified (`[HELPLINE_LIST_DE]`, `[MIGRATION_COUNSELLING_LIST_DE]`, `[NCII_SUPPORT_SERVICE]`) | Closed beta |
| T9 | Keyword lists compiled and bias-checked by native speakers (§5.2) | Public launch |
| T10 | Schedule `run_retention()` daily and sign off its periods (`data-retention-policy.md`) | Public launch |
| T11 | Statement-of-reasons email delivery; client rendering of all SoR fields | Public launch |
| T12 | Organiser help centre with §14 published | Closed beta |

---

## 17. Sources

- Regulation (EU) 2022/2065 (Digital Services Act), Arts 6–28 — as summarised in `docs/legal/compliance-assessment.md` §4 (sources accessed 2026-12).
- Regulation (EU) 2016/679 (GDPR), Arts 4(12), 9, 22, 33, 34, 35 — `compliance-assessment.md` §3 (accessed 2026-12).
- TDDDG § 3 and NI-ICS classification — `compliance-assessment.md` §6.2, §6.4 (accessed 2026-12).
- JuSchG § 24a, JMStV — `compliance-assessment.md` §6.6 (accessed 2026-12).
- Google Play User Generated Content and Child Safety Standards policies — `compliance-assessment.md` §10 (accessed 2026-12).
- Diaspora context (WhatsApp groups as civic infrastructure with misinformation and power dynamics): Anabwani, Cardiff University, 2026, https://orca.cardiff.ac.uk/id/eprint/187214/ — cited in `docs/research/market-research.md` §5.2 (accessed 2026-12).
- Experiences of racism and exclusion of Black people in Germany: Afrozensus 2020, https://afrozensus.de/reports/2020/Afrozensus-2020.pdf — cited in `market-research.md` §5.1 (accessed 2026-12).
- Implemented behaviour: `supabase/schema/001_core.sql`–`006_storage_realtime.sql`, `supabase/test/rls_security_tests.sql` (repository, 2026-12-11).

German criminal-law references (StGB, StPO) and German statutes named in §3 and §10 are candidate pointers for counsel and were not verified for this document.
