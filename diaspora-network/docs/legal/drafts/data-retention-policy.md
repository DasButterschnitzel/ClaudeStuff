> DRAFT — not legal advice. Prepared with AI assistance as a starting point. Must be reviewed and adapted by a qualified lawyer admitted in Germany before publication. Status: [DRAFT v0.1, 2026-12-11]

# Data Retention Policy — Hodi

**Version:** 0.1 (draft) · **Effective date:** [EFFECTIVE_DATE]
**Owner of this policy:** [OPERATOR_LEGAL_NAME]; reviewed by the Data Protection Officer ([DPO_NAME_AND_CONTACT])

> **Reviewer notes (remove before publishing)**
> - This document has two layers:
>   - **"Current behaviour"** describes what the backend actually does today (`supabase/schema/001_core.sql` to `006_storage_realtime.sql`, re-checked on 2026-12-11).
>   - **"Proposed retention"** gives periods that are **proposals only**. They need confirmation by the owner and the DPO, and legal review (items L7 and L5 in `docs/legal/compliance-assessment.md`).
> - **Retention job:** `public.run_retention()` (`005_rpc.sql`) now implements seven of the proposed periods (section 3.9). It is server-only (service role or SQL console) and **is not scheduled**: `pg_cron` is not installed on the Lovable Cloud project as of 2026-12-11 (`docs/qa/rls-cloud-run.md`). Until the job is scheduled and its periods are signed off, all data below is kept **indefinitely** unless a user or staff action deletes it. [CONFIRM: enable `pg_cron` (or an equivalent scheduler) and run the job daily before launch]
> - The job has **no legal-hold exception** (only an open appeal protects a removed post), and several categories have no rule at all (section 5). [COUNSEL: whether the proposed periods are sufficient for DSA complaints and out-of-court proceedings, and how legal holds must be handled]
> - The public version could be shortened to the summary table in the Privacy Policy. This internal version also serves as part of the records of processing (Art. 30 GDPR) and the DPIA.

---

## 1. Purpose and principles

1. **Storage limitation (Art. 5(1)(e) GDPR):** we keep personal data only as long as necessary for the purpose for which it was collected.
2. **Deletion means deletion:** when a retention period ends, data is deleted or irreversibly anonymised, including files in storage. Backups roll off on their own cycle (section 4). [CONFIRM: storage files are not yet deleted automatically, see section 5]
3. **User-triggered deletion comes first:** when a user deletes content or their account, or withdraws consent, we act immediately, except where section 3 lists a reason to keep something.
4. **Legal holds** (authority orders, preservation requests, pending legal claims, reports under Art. 18 DSA) suspend deletion for the data concerned, only as long as necessary. [CONFIRM: no legal-hold mechanism exists in the database or the retention job yet]
5. **Review:** this policy is reviewed at least once a year and whenever a new feature processes personal data.

## 2. Legend

- **Immediate:** done in the same database transaction as the user's action.
- **Unlinked:** the row remains, but the reference to the user account is set to empty (`null`).
- **Retention job:** the period is implemented in `run_retention()`, but it is a proposal and the job **does not run yet** (not scheduled).
- **PROPOSED:** a suggested period that is **not yet decided** (and, unless marked "job", not implemented).

## 3. Retention schedule

### 3.1 Account and profile

| Data category | Where | Current behaviour | Proposed retention | Rationale |
|---|---|---|---|---|
| Sign-in account (email, password hash, Google identity link) | Authentication system (`auth.users`) | Until the user deletes the account. Deletion is immediate. | Same | Contract (Art. 6(1)(b)) |
| Sessions and refresh tokens | Authentication system | Managed by the hosting provider. **All sessions of an account are deleted when a moderator suspends or bans it** (the person can sign in again; the account is then read-only). | Until sign-out or expiry [CONFIRM: settings] | Contract, security |
| Authentication logs (may include IP address and user agent) | Hosting provider | Provider default [CONFIRM] | [PROPOSED: max. 30 days] or the provider's minimum | Security (Art. 6(1)(f)) |
| Profile (username, display name, bio, avatar and cover references, city, languages, interests, visibility, referral) | `profiles` | Until account deletion (immediate). Edits overwrite old values. | Same | Contract |
| 18+ confirmation (timestamp only; no date of birth) | `profiles.age_confirmed_at` | Set once, with server time, at sign-up or by a one-time confirmation; cannot be cleared by the user. Deleted with the account. | Same | Contract; protecting minors |
| Heritage tags (Art. 9 data) | `profile_heritage` | **Erased immediately** when consent is withdrawn or the account is deleted | Same | Art. 7(3), Art. 17 |
| Settings and preferences | `user_settings` | Until account deletion | Same | Contract |
| Last-active timestamp (single value, overwritten) | `user_settings.last_active_at` | Overwritten on activity; deleted with the account | Same | Aggregate statistics; Art. 24(3) DSA |
| Platform roles (user, moderator, admin) | `user_roles` | Until revoked or account deletion | Same | Security |
| Account standing (active, restricted, suspended, banned) | `account_restrictions` | Until account deletion. Time-limited restrictions and suspensions automatically count as active after their end date. Bans have no end date. | Same | Enforcement |

### 3.2 Social graph and communities

| Data category | Where | Current behaviour | Proposed retention | Rationale |
|---|---|---|---|---|
| Follows and blocks | `follows`, `blocks` | Until unfollow or unblock, or account deletion. A block also deletes follows in both directions. | Same | Contract; safety |
| Community memberships, roles, hidden flag | `community_members` | Until the user leaves, is removed, or deletes the account. Rejected join requests are deleted. | Same | Contract |
| Community bans (membership with status "banned") | `community_members` | Until unbanned, the community is deleted, or the account is deleted | Same | Community safety |
| Community invites | `community_invites` | Kept indefinitely, including after expiry. The creator is unlinked on account deletion; the link stays valid. | [PROPOSED: delete 30 days after expiry or after the maximum number of uses] | Minimisation |
| Communities (name, description, rules) | `communities` | Until deleted by the owner or an administrator. Removed communities are hidden (`removed_at`) but kept; no rule in the job. **On the owner's account deletion**, ownership passes to the longest-standing active admin, then moderator, then member (who is notified); a community with no other active member is deleted. | Removed: [PROPOSED: delete 12 months after the final moderation decision] | Accountability (DSA) |

### 3.3 Content

| Data category | Where | Current behaviour | Proposed retention | Rationale |
|---|---|---|---|---|
| Posts, image metadata, image files | `posts`, `post_media`, `post-media` storage | Until deleted by the author, a community moderator, or account deletion (rows cascade). Image files: deleted by the app on account deletion [CONFIRM]; **not** deleted automatically when a single post is deleted or purged (orphaned files, security review B14). | Same; files deleted together with the post | Contract |
| Posts removed by moderation | `posts.removed_at` | Hidden. **Retention job:** deleted 6 months after removal, unless an appeal against the removal is still open. | [PROPOSED: 6 months after removal (job)] [COUNSEL: sufficient given the six-month complaint window (Art. 20 DSA) and possible out-of-court proceedings (Art. 21)? The compliance assessment suggested 12 months after the final decision.] | DSA Arts 17, 20, 21; legal claims |
| Comments | `comments` | Until deleted by the author, the post's author or a community moderator, the parent post is deleted, or the account is deleted. **Replies under a deleted comment stay** (the parent link is removed). Comments removed by moderation are hidden. **Retention job:** removed comments are deleted 6 months after removal, **without** the open-appeal exception that applies to posts. | [PROPOSED: as for removed posts, including the open-appeal exception] [CONFIRM: add the appeal check to the job] | Contract; DSA |
| Event comments | `event_comments` | Until deleted by the author or an event manager, the event is deleted, or the account is deleted. Removed event comments are hidden; no rule in the job. | Removed: [PROPOSED: as for removed comments] | Contract; DSA |
| Reactions, saved posts | `reactions`, `saved_posts` | Until removed or account deletion | Same | Contract |
| Reposts | `posts.shared_post_id` | Unlinked if the original is deleted | Same | Contract |

### 3.4 Messaging

| Data category | Where | Current behaviour | Proposed retention | Rationale |
|---|---|---|---|---|
| Message text | `messages.body` | Until the sender unsends it (**text erased immediately**), a moderator removes it (text erased), or the sender deletes their account (**all their message texts erased**). Otherwise no automatic expiry. | [DECISION (L7): keep "until deleted" (current), or introduce optional auto-expiry] | Contract; § 3 TDDDG |
| Message metadata (conversation, time, reply link, deleted marker) | `messages` | The row remains after unsend or account deletion, without text, with the sender unlinked | [PROPOSED: delete metadata rows when the conversation has no remaining participants for 30 days] | Minimisation |
| Image attachments | `message_attachments`, `chat-media` storage | Attachment rows are deleted **immediately** whenever a message is unsent, removed by a moderator or erased by account deletion, photo-only messages included (security review F-29). Other participants can then no longer open the file. The files in `chat-media` are **not** deleted automatically (orphaned files) [CONFIRM: clean-up job, security review B14]. Staff can open a file only while it is listed in a message-report snapshot. | [PROPOSED: delete the file together with the row; keep a file listed in a report snapshot only until the snapshot is cleared] | Minimisation |
| Conversations and participants | `conversations`, `conversation_participants` | Participants are deleted on account deletion. Leaving keeps the row (status "left"); declined requests and invitations keep the row (status "declined"). Empty conversations remain. | [PROPOSED: delete conversations with no active participants after 30 days] | Minimisation |
| Read state, mute | `conversation_participants` | Overwritten; deleted with the participant. Other participants cannot read these values directly; read receipts are shown only reciprocally. | Same | Contract |
| Typing indicators | Realtime broadcast on the conversation's private channel | Ephemeral signals between active participants; not written to Hodi's tables [CONFIRM: the Realtime service does not persist client broadcast messages] | Same | Contract |

### 3.5 Events, businesses, notifications

| Data category | Where | Current behaviour | Proposed retention | Rationale |
|---|---|---|---|---|
| Events (incl. venue address and coordinates) | `events` | Until deleted by the organiser or an administrator. Past events are kept indefinitely. Removed events are hidden but kept; no rule in the job. **On the organiser's account deletion, all their events (upcoming and past) are deleted**; people going or interested in an upcoming one receive an "event cancelled" notification. | Past events: [PROPOSED: delete or anonymise 24 months after the end date]. Removed: [PROPOSED: 12 months after the final decision] | Contract; minimisation |
| RSVPs and event invitations | `event_attendees`, `event_invites` | Until withdrawn, the event is deleted, or account deletion | [PROPOSED: delete 90 days after the event ends; keep only aggregate counts] | Minimisation (compliance assessment 3.6) |
| Business listings | `businesses` | Until deleted by the owner or an administrator. Rejected and suspended listings are kept. **On the owner's account deletion the listing is deleted** (also a listing the user submitted that has no other owner); a listing owned by someone else stays, with the submitter unlinked. | Rejected: [PROPOSED: 90 days]. Suspended: [PROPOSED: 12 months] | Contract; P2B; DSA |
| In-app notifications | `notifications` | Until the retention job runs, or account deletion. Actors are unlinked on their account deletion, but stored excerpts (e.g. the first 120 characters of a comment) and titles remain. **Retention job:** read notifications deleted after 180 days, all notifications after 365 days. | [PROPOSED: 180 days if read, 365 days at most (job)] [CONFIRM: also delete or redact notifications when the underlying comment is deleted or removed (security review F-20)] | Minimisation |
| Push tokens | `push_tokens` | Deleted immediately when push consent is withdrawn or the account is deleted (push is not active yet) | Also delete stale tokens: [PROPOSED: not seen for 90 days, or reported invalid by the push service] | Necessity |
| Announcements | `announcements` | Kept; no personal data except the staff creator | [PROPOSED: delete 12 months after the end date] | Housekeeping |

### 3.6 Trust and safety

| Data category | Where | Current behaviour | Proposed retention | Rationale |
|---|---|---|---|---|
| Reports, including the content snapshot | `reports` | Report rows are kept indefinitely (no rule in the job). The reporter and target user are unlinked on account deletion; for a report about an account, `target_id` still holds the former account ID. **Retention job:** the snapshot (copy of the reported content) is cleared 12 months after the report was closed (actioned or dismissed). | Snapshot: [PROPOSED: 12 months after closure (job)]. Report row: [PROPOSED: delete or anonymise 12 months after the final decision, including appeal and out-of-court proceedings] [COUNSEL] | DSA Arts 16–21; legal claims (compliance assessment 3.6) |
| Moderation decisions (statement of reasons) | `moderation_actions` | Kept indefinitely (no rule in the job). The target user and the moderator are unlinked on account deletion; for account-level measures `target_id` holds the former account ID. | [PROPOSED: 12 months after the measure ends or the final decision, whichever is later. For permanent bans: while the ban is in effect + 12 months.] | DSA Art. 17; Art. 23 repeat-offender assessment |
| Appeals (by affected users and by reporters) | `appeals` | Kept indefinitely. **Deleted on the appellant's account deletion.** | [PROPOSED: 12 months after resolution] [LAWYER: should appeals survive account deletion like decisions do?] | DSA Art. 20 |
| Content preserved for authorities | Separate legal hold [CONFIRM: process] | Not implemented | As specified in the order; otherwise [PROPOSED: max. 6 months] | DSA Arts 9, 10, 18 |
| Rate-limit records (user ID, action, time) | `rate_limit_events` | **Deleted on account deletion.** **Retention job:** deleted after 2 days. | [PROPOSED: 2 days (job)] (the longest rate-limit window is 24 hours) | Minimisation |
| Blocked link domains | `blocked_domains` | Not personal data | n/a | — |
| Audit log | `audit_logs` | The actor ID is removed on account deletion; account deletion writes an entry with the time only (no ID, no hash). Entries about an account (e.g. a role change or moderation action) can still name its former ID as the affected item. **Retention job:** deleted after 3 years. | [PROPOSED: 3 years (job)] [COUNSEL: the earlier draft proposed 24 months for security entries and 12 months for moderation entries; decide one rule and align it with the decision records] | Accountability; Art. 32 GDPR |

### 3.7 Consent, support and legal

| Data category | Where | Current behaviour | Proposed retention | Rationale |
|---|---|---|---|---|
| Consent records (purpose, version, granted or withdrawn, time, app type) | `consent_records` | Full history kept during the account's life. Terms and Privacy acceptance is written by the app [CONFIRM: version strings, currently `2026-12-draft`]. **Deleted on account deletion.** | During the account's life. After deletion: [COUNSEL: keep a minimal, pseudonymised proof for 3 years (limitation period, § 195 BGB), or delete as now] | Art. 7(1) GDPR burden of proof |
| Feedback | `feedback` | Unlinked on account deletion; the text remains. **Retention job:** feedback with status "done" deleted after 2 years. Feedback with other statuses has no rule. | [PROPOSED: 2 years after status "done" (job)]; [PROPOSED: close or delete untriaged feedback after 12 months] | Product improvement (Art. 6(1)(f)) |
| Support and contact-point emails | Mailbox [CONFIRM: tool] | Not defined | [PROPOSED: 12 months after the case is closed] | Legal claims |
| Data subject requests and responses | Mailbox or log [CONFIRM] | Not defined | [PROPOSED: 3 years after completion] | Proof of compliance (Art. 5(2)) |
| Data export files | Generated on request and returned directly to the user | **Not stored on our servers** | Same | — |
| Billing and accounting records (once paid features exist) | Accounting system | n/a | Statutory periods under § 147 AO and § 257 HGB (generally 10 years for books and annual accounts, 8 years for accounting vouchers, 6 years for business letters) [VERIFY current periods] | Legal obligation (Art. 6(1)(c)) |
| Advertiser records | n/a (not yet built) | n/a | See the Advertising Policy, section 9 | DSA; tax |

### 3.8 Infrastructure

| Data category | Where | Current behaviour | Proposed retention | Rationale |
|---|---|---|---|---|
| API, database and storage logs (IP addresses, user agents, request times) | Hosting provider (Supabase via Lovable Cloud; region [HOSTING_REGION_TO_VERIFY]) | Provider default: [HOSTING_LOG_RETENTION_PERIOD] | [PROPOSED: 7–14 days, unless tied to a security incident] | Security (Art. 6(1)(f)) |
| Database backups and point-in-time recovery | Hosting provider | Plan-dependent: [BACKUP_RETENTION_PERIOD] | [PROPOSED: max. 30 days] | Availability (Art. 32) |
| Demo data (fictional personas, communities, events, posts, businesses) | All tables (`is_demo = true`) | Present in the development database | Purged before launch with `purge_demo_data()` | Not personal data |

### 3.9 The retention job (`run_retention()`)

Implemented in `supabase/schema/005_rpc.sql`; callable only from a trusted server context (service role or SQL console). **Not scheduled** as of 2026-12-11. All periods are **proposals** pending sign-off by the owner and the DPO.

| Rule | Proposed period | Exceptions in the job |
|---|---|---|
| Rate-limit records deleted | 2 days | — |
| In-app notifications deleted | 180 days if read; 365 days in any case | — |
| Report snapshots (copies of reported content) cleared | 12 months after the report was closed (actioned or dismissed) | Open reports are untouched |
| Posts removed by moderation deleted | 6 months after removal | Not while an appeal against the removal is open |
| Comments removed by moderation deleted | 6 months after removal | **None** (no appeal check) [CONFIRM] |
| Audit-log entries deleted | 3 years | — |
| Feedback with status "done" deleted | 2 years | — |

Suggested schedule once `pg_cron` is available: daily at a quiet hour (the schema comment proposes 03:17). [CONFIRM: scheduling and monitoring of the job's output]

## 4. Backups

Deleted data can remain in backups until the backup cycle overwrites it ([BACKUP_RETENTION_PERIOD]). Backups are encrypted, access is restricted, and they are used only for disaster recovery. If a backup is restored, all deletions carried out since the backup was made must be re-applied before the system goes back into service. [CONFIRM: technical procedure]

## 5. Responsibilities and implementation

| Task | Responsible | Status |
|---|---|---|
| Sign off the proposed periods (incl. those already built into `run_retention()`) | Owner + DPO (+ lawyer) | Open |
| Schedule `run_retention()` daily (enable `pg_cron` or an equivalent scheduler on Lovable Cloud) | [OPERATOR_LEGAL_NAME] (technical lead) | **Open: launch blocker** |
| Extend the job: report and decision records, appeals, removed events, communities and event comments, expired community invites, empty conversations, RSVPs of past events, past events, announcements, rejected and suspended listings, untriaged feedback; open-appeal check for removed comments | Technical lead | Open |
| Legal-hold flag that the job respects (authority orders, Art. 18 DSA reports, pending claims) | Operator + lawyer | Open |
| Storage clean-up for orphaned image files (deleted or purged posts, erased messages, deleted accounts) (security review B14) | Technical lead | **Open: launch blocker** |
| Confirm the hosting log and backup retention settings, and the hosting region | Technical lead | Open |
| Annual review of this policy | DPO | Open |
| Keep the Privacy Policy summary (section 10 there) consistent | DPO | Updated 2026-12-11 |

## 6. Contact

[PRIVACY_EMAIL] · Data Protection Officer: [DPO_NAME_AND_CONTACT]

---

**Changelog:** 2026-12-11: aligned with backend (retention job `run_retention()` with its proposed periods, marked as not scheduled; session revocation on suspension/ban; server-set 18+ timestamp; deletion of events, owned listings, rate-limit rows and audit actor IDs on account deletion; community hand-over; replies kept under deleted comments; attachment rows removed on unsend/removal, files still orphaned; missing appeal check for removed comments and missing legal hold flagged; hosting region placeholder).
