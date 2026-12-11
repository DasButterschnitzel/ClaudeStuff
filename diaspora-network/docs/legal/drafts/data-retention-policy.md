> DRAFT — not legal advice. Prepared with AI assistance as a starting point. Must be reviewed and adapted by a qualified lawyer admitted in Germany before publication. Status: [DRAFT v0.1, 2026-12-11]

# Data Retention Policy — Hodi

**Version:** 0.1 (draft) · **Effective date:** [EFFECTIVE_DATE]
**Owner of this policy:** [OPERATOR_LEGAL_NAME]; reviewed by the Data Protection Officer ([DPO_NAME_AND_CONTACT])

> **Reviewer notes (remove before publishing)**
> - This document has two layers:
>   - **"Current behaviour"** describes what the backend actually does today (`supabase/schema/001_core.sql` to `006_storage_realtime.sql`, December 2026).
>   - **"Proposed retention"** gives periods that are **proposals only**. They need confirmation by the owner and the DPO, and legal review (items L7 and L5 in `docs/legal/compliance-assessment.md`).
> - **Important:** the schema has **no automated retention or clean-up jobs** today (no scheduled deletion of old reports, logs, notifications, rate-limit records, removed content, etc.). Apart from the user-triggered deletions listed below, data is currently kept **indefinitely**. Every proposed period needs a scheduled job (e.g. pg_cron or a scheduled server function) before launch. [CONFIRM: implementation]
> - The public version could be shortened to the summary table in the Privacy Policy. This internal version also serves as part of the records of processing (Art. 30 GDPR) and the DPIA.

---

## 1. Purpose and principles

1. **Storage limitation (Art. 5(1)(e) GDPR):** we keep personal data only as long as necessary for the purpose for which it was collected.
2. **Deletion means deletion:** when a retention period ends, data is deleted or irreversibly anonymised, including files in storage. Backups roll off on their own cycle (section 4).
3. **User-triggered deletion comes first:** when a user deletes content or their account, or withdraws consent, we act immediately, except where section 3 lists a reason to keep something.
4. **Legal holds** (authority orders, preservation requests, pending legal claims, reports under Art. 18 DSA) suspend deletion for the data concerned, only as long as necessary.
5. **Review:** this policy is reviewed at least once a year and whenever a new feature processes personal data.

## 2. Legend

- **Immediate:** done in the same database transaction as the user's action.
- **Unlinked:** the row remains, but the reference to the user account is set to empty (`null`).
- **PROPOSED:** a suggested period that is **not yet decided or implemented**.

## 3. Retention schedule

### 3.1 Account and profile

| Data category | Where | Current behaviour | Proposed retention | Rationale |
|---|---|---|---|---|
| Sign-in account (email, password hash, Google identity link) | Authentication system (`auth.users`) | Until the user deletes the account. Deletion is immediate. | Same | Contract (Art. 6(1)(b)) |
| Sessions and refresh tokens | Authentication system | Managed by the hosting provider | Until sign-out or expiry [CONFIRM: settings] | Contract, security |
| Authentication logs (may include IP address and user agent) | Hosting provider | Provider default [CONFIRM] | [PROPOSED: max. 30 days] or the provider's minimum | Security (Art. 6(1)(f)) |
| Profile (username, display name, bio, avatar and cover references, city, languages, interests, visibility, referral) | `profiles` | Until account deletion (immediate). Edits overwrite old values. | Same | Contract |
| 18+ confirmation (timestamp only; no date of birth) | `profiles.age_confirmed_at` | Until account deletion | Same | Contract; protecting minors |
| Heritage tags (Art. 9 data) | `profile_heritage` | **Erased immediately** when consent is withdrawn or the account is deleted | Same | Art. 7(3), Art. 17 |
| Settings and preferences | `user_settings` | Until account deletion | Same | Contract |
| Last-active timestamp (single value, overwritten) | `user_settings.last_active_at` | Overwritten on activity; deleted with the account | Same | Aggregate statistics; Art. 24(3) DSA |
| Platform roles (user, moderator, admin) | `user_roles` | Until revoked or account deletion | Same | Security |
| Account standing (active, restricted, suspended, banned) | `account_restrictions` | Until account deletion. Expired suspensions automatically count as active. | Same | Enforcement |

### 3.2 Social graph and communities

| Data category | Where | Current behaviour | Proposed retention | Rationale |
|---|---|---|---|---|
| Follows and blocks | `follows`, `blocks` | Until unfollow or unblock, or account deletion | Same | Contract; safety |
| Community memberships, roles, hidden flag | `community_members` | Until the user leaves, is removed, or deletes the account. Rejected join requests are deleted. | Same | Contract |
| Community bans (membership with status "banned") | `community_members` | Until unbanned, the community is deleted, or the account is deleted | Same | Community safety |
| Community invites | `community_invites` | Kept indefinitely, including after expiry. The creator is unlinked on account deletion. | [PROPOSED: delete 30 days after expiry or after the maximum number of uses] | Minimisation |
| Communities (name, description, rules) | `communities` | Until deleted. Removed communities are hidden (`removed_at`) but kept. The creator is unlinked on account deletion. | Removed: [PROPOSED: delete 12 months after the final moderation decision]. Ownerless: [DECISION] | Accountability (DSA) |

### 3.3 Content

| Data category | Where | Current behaviour | Proposed retention | Rationale |
|---|---|---|---|---|
| Posts, image metadata, image files | `posts`, `post_media`, `post-media` storage | Until deleted by the author or account deletion (rows cascade; files are deleted by the app [CONFIRM]) | Same | Contract |
| Posts removed by moderation | `posts.removed_at` | Hidden but kept indefinitely | [PROPOSED: delete 12 months after the final decision (appeal and out-of-court windows), unless under legal hold] | DSA Arts 17, 20, 21; legal claims |
| Comments and event comments | `comments`, `event_comments` | Until deleted by the author, the parent post or event is deleted, or the account is deleted. Replies under a deleted comment are deleted too. Moderated comments are hidden but kept. | Moderated: [PROPOSED: as for removed posts] | Contract; DSA |
| Reactions, saved posts | `reactions`, `saved_posts` | Until removed or account deletion | Same | Contract |
| Reposts | `posts.shared_post_id` | Unlinked if the original is deleted | Same | Contract |

### 3.4 Messaging

| Data category | Where | Current behaviour | Proposed retention | Rationale |
|---|---|---|---|---|
| Message text | `messages.body` | Until the sender unsends it (**text erased immediately**), a moderator removes it (text erased), or the sender deletes their account (**all their message texts erased**). Otherwise no automatic expiry. | [DECISION (L7): keep "until deleted" (current), or introduce optional auto-expiry] | Contract; § 3 TDDDG |
| Message metadata (conversation, time, reply link, deleted marker) | `messages` | The row remains after unsend or account deletion, without text, with the sender unlinked | [PROPOSED: delete metadata rows when the conversation has no remaining participants for 30 days] | Minimisation |
| Image attachments | `message_attachments`, `chat-media` storage | Files: deleted by the app on account deletion [CONFIRM]. Rows remain. On unsend: [CONFIRM: whether files and rows are deleted] | [PROPOSED: delete the file and row together with the message text in all cases] | Minimisation |
| Conversations and participants | `conversations`, `conversation_participants` | Participants are deleted on account deletion. Leaving keeps the row (status "left"). Empty conversations remain. | [PROPOSED: delete conversations with no active participants after 30 days] | Minimisation |
| Read state, mute | `conversation_participants` | Overwritten; deleted with the participant | Same | Contract |

### 3.5 Events, businesses, notifications

| Data category | Where | Current behaviour | Proposed retention | Rationale |
|---|---|---|---|---|
| Events (incl. venue address and coordinates) | `events` | Until deleted by the organiser. Past events are kept indefinitely. **The organiser is unlinked, not deleted, on account deletion.** | Past events: [PROPOSED: delete or anonymise 24 months after the end date]. On organiser deletion: [DECISION] | Contract; minimisation |
| RSVPs and event invitations | `event_attendees`, `event_invites` | Until withdrawn, the event is deleted, or account deletion | [PROPOSED: delete 90 days after the event ends; keep only aggregate counts] | Minimisation (compliance assessment 3.6) |
| Business listings | `businesses` | Until deleted. Rejected and suspended listings are kept. The owner and submitter are unlinked on account deletion. | Rejected: [PROPOSED: 90 days]. Suspended: [PROPOSED: 12 months]. On owner deletion: [DECISION] | Contract; P2B; DSA |
| In-app notifications | `notifications` | Kept indefinitely until account deletion. Actors are unlinked on their account deletion. | [PROPOSED: delete 180 days after creation] | Minimisation |
| Push tokens | `push_tokens` | Deleted immediately when push consent is withdrawn or the account is deleted | Also delete stale tokens: [PROPOSED: not seen for 90 days, or reported invalid by the push service] | Necessity |
| Announcements | `announcements` | Kept; no personal data except the staff creator | [PROPOSED: delete 12 months after the end date] | Housekeeping |

### 3.6 Trust and safety

| Data category | Where | Current behaviour | Proposed retention | Rationale |
|---|---|---|---|---|
| Reports, including the content snapshot | `reports` | Kept indefinitely. The reporter and target user are unlinked on account deletion, but the snapshot remains. | [PROPOSED: 12 months after the final decision (incl. appeal and out-of-court proceedings), then delete, or anonymise by removing the snapshot and details] | DSA Arts 16–21; legal claims (compliance assessment 3.6) |
| Moderation decisions (statement of reasons) | `moderation_actions` | Kept indefinitely. The target user is unlinked on account deletion. | [PROPOSED: 12 months after the measure ends or the final decision, whichever is later. For permanent bans: while the ban is in effect + 12 months.] | DSA Art. 17; Art. 23 repeat-offender assessment |
| Appeals | `appeals` | Kept indefinitely. **Deleted on the appellant's account deletion.** | [PROPOSED: 12 months after resolution] [LAWYER: should appeals survive account deletion like decisions do?] | DSA Art. 20 |
| Content preserved for authorities | Separate legal hold [CONFIRM: process] | Not implemented | As specified in the order; otherwise [PROPOSED: max. 6 months] | DSA Arts 9, 10, 18 |
| Rate-limit records (user ID, action, time) | `rate_limit_events` | **Kept indefinitely. Not deleted on account deletion** (no foreign key). | [PROPOSED: delete after 48 hours] (the longest rate-limit window is 24 hours) | Minimisation |
| Blocked link domains | `blocked_domains` | Not personal data | n/a | — |
| Audit log | `audit_logs` | **Kept indefinitely.** The actor ID is not unlinked on account deletion (no foreign key). Account deletion writes a hashed ID. | [PROPOSED: 24 months for security and administrative entries; 12 months for moderation entries, aligned with the decision records] | Accountability; Art. 32 GDPR |

### 3.7 Consent, support and legal

| Data category | Where | Current behaviour | Proposed retention | Rationale |
|---|---|---|---|---|
| Consent records (purpose, version, granted or withdrawn, time, app type) | `consent_records` | Full history kept during the account's life. **Deleted on account deletion.** | During the account's life. After deletion: [LAWYER: keep a minimal, pseudonymised proof for 3 years (limitation period, § 195 BGB), or delete as now] | Art. 7(1) GDPR burden of proof |
| Feedback | `feedback` | Kept indefinitely. Unlinked on account deletion; the text remains. | [PROPOSED: 12 months after status "done"] | Product improvement (Art. 6(1)(f)) |
| Support and contact-point emails | Mailbox [CONFIRM: tool] | Not defined | [PROPOSED: 12 months after the case is closed] | Legal claims |
| Data subject requests and responses | Mailbox or log [CONFIRM] | Not defined | [PROPOSED: 3 years after completion] | Proof of compliance (Art. 5(2)) |
| Data export files | Generated on request and returned directly to the user | **Not stored on our servers** | Same | — |
| Billing and accounting records (once paid features exist) | Accounting system | n/a | Statutory periods under § 147 AO and § 257 HGB (generally 10 years for books and annual accounts, 8 years for accounting vouchers, 6 years for business letters) [VERIFY current periods] | Legal obligation (Art. 6(1)(c)) |
| Advertiser records | n/a (not yet built) | n/a | See the Advertising Policy, section 9 | DSA; tax |

### 3.8 Infrastructure

| Data category | Where | Current behaviour | Proposed retention | Rationale |
|---|---|---|---|---|
| API, database and storage logs (IP addresses, user agents, request times) | Hosting provider (Supabase via Lovable Cloud) | Provider default: [HOSTING_LOG_RETENTION_PERIOD] | [PROPOSED: 7–14 days, unless tied to a security incident] | Security (Art. 6(1)(f)) |
| Database backups and point-in-time recovery | Hosting provider | Plan-dependent: [BACKUP_RETENTION_PERIOD] | [PROPOSED: max. 30 days] | Availability (Art. 32) |
| Demo data (fictional personas, communities, events, posts, businesses) | All tables (`is_demo = true`) | Present in the development database | Purged before launch with `purge_demo_data()` | Not personal data |

## 4. Backups

Deleted data can remain in backups until the backup cycle overwrites it ([BACKUP_RETENTION_PERIOD]). Backups are encrypted, access is restricted, and they are used only for disaster recovery. If a backup is restored, all deletions carried out since the backup was made must be re-applied before the system goes back into service. [CONFIRM: technical procedure]

## 5. Responsibilities and implementation

| Task | Responsible | Status |
|---|---|---|
| Implement scheduled deletion jobs for every PROPOSED period | [OPERATOR_LEGAL_NAME] (technical lead) | **Open: launch blocker** |
| Confirm the hosting log and backup retention settings | Technical lead | Open |
| Legal-hold procedure (authority orders, Art. 18 DSA reports) | Operator + lawyer | Open |
| Annual review of this policy | DPO | Open |
| Keep the Privacy Policy summary (section 10 there) consistent | DPO | Open |

## 6. Contact

[PRIVACY_EMAIL] · Data Protection Officer: [DPO_NAME_AND_CONTACT]
