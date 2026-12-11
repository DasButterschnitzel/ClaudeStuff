> DRAFT — not legal advice. Prepared with AI assistance as a starting point. Must be reviewed and adapted by a qualified lawyer admitted in Germany before publication. Status: [DRAFT v0.1, 2026-12-11]

# Account Deletion Policy — Hodi

**Version:** 0.1 (draft) · **Effective date:** [EFFECTIVE_DATE]
**App:** Hodi · **Developer (as shown on Google Play):** [PLAY_DEVELOPER_NAME]

> **Reviewer notes (remove before publishing)**
> - Implements Art. 17 GDPR and the Google Play User Data policy on account deletion. Play requires in-app deletion **and** a web link where users can request deletion without reinstalling the app. That web page must name the app and the developer exactly as shown on the Play listing, and the link must be declared in the Data safety form. Deactivation or "freezing" is not deletion. Retention for legal or security reasons is allowed if disclosed.
> - This text describes the **actual behaviour** of `delete_my_account()` in `supabase/schema/005_rpc.sql` and the foreign-key rules in `001_core.sql`, re-checked on 2026-12-11 (tests T23–T23g):
>   - attachment rows of messages the user sent are deleted, and the text of every message they sent is erased (the row stays, marked deleted; the sender link is removed);
>   - people with an RSVP "going" or "interested" for an **upcoming** event the user organises receive an `event_cancelled` notification; then **all** events the user organised, upcoming and past, are deleted (with their RSVPs, invitations and comments);
>   - business listings the user owns, or submitted without another owner, are deleted;
>   - each community the user owns is handed to the longest-standing active admin, else moderator, else member, who receives a `community_ownership` notification; a community with no other active member is deleted (with its posts, chat and events);
>   - the user's rate-limit rows are deleted, the user's ID is removed from the actor field of audit-log entries, and an "account deleted" audit entry is written with the time only (no ID, no hash);
>   - the authentication user is deleted; rows linked with `on delete cascade` are deleted (incl. `consent_records` and `appeals`); rows linked with `on delete set null` stay without the link (incl. `reports`, `moderation_actions`, `feedback`);
>   - storage files: the app is expected to delete the user's avatars, covers and post images before the call (`docs/tech/api.md`); chat images are **not** deleted (orphaned files; clean-up job not built, security review B14).
> - Several points need a **decision** (marked `[DECISION: …]`) or legal review (`[COUNSEL: …]`). They are also listed in `README.md`.

---

## 1. Summary

- You can delete your Hodi account yourself at any time, in the app or on the web. It is free.
- Deletion is **immediate and permanent**. It cannot be undone, and there is no waiting period.
- Your profile, posts, comments, reactions, connections, memberships, RSVPs, heritage tags, settings and consent records are deleted. **The text of every message you sent is erased** for everyone in the conversation.
- **Events you organised** (upcoming and past) and **business listings you own** are deleted. People who planned to attend one of your upcoming events are told it is cancelled.
- **Communities you own** are handed over to another member, who is told. A community with no other active member is deleted.
- A small amount of information is kept, without a link to your account, for safety, legal and accountability reasons. It is listed in section 5.
- You can delete your account even if it is restricted, suspended or banned.
- **Uninstalling the app does not delete your account.**

## 2. Before you delete

- **Download your data:** **Settings → Data & privacy → Download my data**. You get a JSON file with your profile, settings, heritage tags, roles, consents, connections, memberships, posts, comments, event comments, reactions, saved posts, messages you sent, the conversations you take part in, events you organised, RSVPs, business listings, community invite links you created, feedback, reports you filed, decisions about you, appeals, your latest 500 notifications and your registered push devices. Images are listed only by their storage location; the image files themselves are not in the file. Save any you want to keep separately. [CONFIRM: add image files or download links, and event invitations, to the export]
- **Communities you own:** you can choose who takes over by transferring ownership to another member (Community settings → Members → Transfer ownership) [CONFIRM: UI path]. If you don't, Hodi hands the community to the longest-standing admin, then moderator, then member, and tells them. If no other active member exists, the community is deleted together with its posts, chat and events.
- **Events you organise:** all of them are deleted with your account, including past events. People who said they are going or interested in an **upcoming** event receive a notification that it is cancelled. There is currently no way to hand an event over to someone else. [DECISION: offer an event hand-over, at least for community events]
- **Business listings:** listings you own are deleted (section 4).
- **Google Sign-In:** after deleting, you can also remove Hodi's access in your Google account settings.

## 3. How to delete your account

### 3.1 In the app (Android and web)

1. Open **Settings → Data & privacy**.
2. Tap **Delete account**.
3. Confirm. [CONFIRM: confirmation step, e.g. typing "DELETE" or re-entering the password]

Your account is deleted immediately, and you are signed out.

### 3.2 On the web, without the app

If you have uninstalled the app, go to:

**`https://[HODI_DOMAIN]/delete-account`** [CONFIRM: route exists and is publicly reachable without the app]

This page is for the app **Hodi** by **[PLAY_DEVELOPER_NAME]**. There you can:
- **sign in** and delete your account directly (same process as 3.1); or
- **request deletion if you cannot sign in:** send an email to [PRIVACY_EMAIL] **from the email address registered to your Hodi account**, with the subject "Delete my Hodi account". We will send a confirmation link to that address to make sure the request comes from you. After you confirm, we delete the account **within [PROPOSED: 7 days], and no later than one month** (Art. 12(3) GDPR). [CONFIRM: process and tooling for staff-initiated deletion]

### 3.3 If you cannot access your email

Contact [PRIVACY_EMAIL]. We will ask for information that only the account holder can know, and only as much as we need to verify you. We will never ask for ID documents unless there is no other reasonable way to verify you.

## 4. What is deleted immediately

| Data | What happens |
|---|---|
| Sign-in account (email, password hash, Google link) | Deleted |
| Profile (username, display name, bio, city, languages, interests, visibility, referral link) | Deleted. Your username becomes available again. |
| Profile photo, cover image, post images | The app deletes these files from storage before your account is deleted. [CONFIRM: client-side deletion is implemented in the production app] |
| Images you sent in chats | They are removed from the conversations immediately (their references are deleted), so nobody can open them in Hodi any more. **The files themselves are not yet deleted from storage automatically.** [CONFIRM: build the storage clean-up job (security review B14) and state the maximum delay before publishing] |
| Heritage tags | Deleted |
| Settings and preferences | Deleted |
| Follows, followers, blocks | Deleted |
| Community memberships and roles | Deleted |
| **Communities you own** | **Handed over** to the longest-standing active admin, then moderator, then member of that community, who receives a notification. If there is no other active member, the community is **deleted**, with its posts, chat and events. |
| Posts | Deleted, including comments and reactions others left on them. Reposts of your posts by others no longer show your post. |
| Comments (on any post) | Deleted. Replies that others wrote under your comments **stay**; they are no longer shown as replies to your comment. |
| Reactions and saved posts | Deleted |
| **Messages you sent** (direct, group and community chats) | **The text is erased** and image attachments are removed. Other participants may see a "message deleted" placeholder with the time, but not your name. |
| Messages others sent you | Remain in their conversations, because they also belong to the other participants. You are removed from all conversations. |
| Group chats you created | Continue for the other members, without you. [DECISION: if you were the group's only owner or admin, nobody can add new people to it afterwards; consider handing the role over automatically] |
| **Events you organised** (upcoming and past) | **Deleted**, with their RSVPs, invitations and comments. Everyone who said they were going or interested in an upcoming event receives an "event cancelled" notification (with the event title). |
| **Business listings you own** | **Deleted**, including listings you submitted that have no other owner |
| Your RSVPs, event invitations to you, your event comments | Deleted |
| Notifications to you | Deleted |
| Notifications you triggered for others | Remain without your name. They can still contain a short excerpt of a comment you wrote, until they expire under the Data Retention Policy ([PROPOSED: read notifications after 180 days, all after 365 days]; not yet running automatically). |
| Push notification tokens | Deleted |
| Rate-limit records | Deleted |
| Account standing record (restriction, suspension, ban) | Deleted with the account. Decision records are kept (section 5). |
| Consent records | Deleted [COUNSEL: whether a minimal, pseudonymised proof of consent must be kept (Art. 7(1) GDPR); see section 5] |
| Your appeals | Deleted [COUNSEL: whether appeals should be kept like decisions] |

### 4.1 Content that stays, without a link to you

These items currently **remain** after deletion, without any link to your account:

| Item | Current behaviour | Decision needed |
|---|---|---|
| **Communities you created but no longer own** | The community continues under its current owner. | — |
| **Business listings you submitted that someone else owns** | The listing stays in the directory under its owner. | — |
| **Community invite links you created** | They stay valid until they expire or are used up. | [DECISION: invalidate invite links of deleted accounts?] |
| **Event invitations you sent** | They stay, without showing who sent them. | — |
| **Feedback you sent us** | The feedback text stays, without a link to you. | [PROPOSED: deleted 2 years after we have dealt with it] (see the Data Retention Policy; not yet running automatically). Feedback not marked as dealt with has no deletion period yet. |

## 5. What we keep, and why

Some information must be kept for a limited time, even after you delete your account. **It is no longer linked to your account.** Some of it can still relate to you (for example, a copy of content you posted that was reported). We therefore treat it as personal data until it is deleted.

| Kept | Why | How long |
|---|---|---|
| **Reports you filed** (your link removed) | To document moderation decisions and handle complaints | Copy of the reported content: [PROPOSED: cleared 12 months after the report is closed]. The report record itself: no period decided yet [PROPOSED: 12 months after the final decision]. |
| **Reports about your content or account** (your link removed), including the copy of the reported content (e.g. post or message text, or profile username, display name, bio and photo link) | Accountability under the DSA (statements of reasons, complaints, out-of-court disputes); defence of legal claims; preventing repeat abuse | As above |
| **Moderation decisions about you** (measure, rule applied, reason, dates; your link and the moderator's link removed) | As above | No period implemented yet. [PROPOSED: 12 months after the final decision, or longer while a ban is in effect] [LAWYER] |
| **Audit log entry "account deleted"** with the time only (no account ID, no hash) | Proof that the deletion was carried out; security | [PROPOSED: 3 years] |
| **Other audit log entries** about actions concerning your account (e.g. a moderation action or role change). Your ID is removed wherever you were the acting person, but an entry may still name your former account ID as the affected item. | Security and accountability of staff actions | [PROPOSED: 3 years] |
| **Data subject to a legal obligation** (e.g. an authority order, a preservation request, or a report to law enforcement under Art. 18 DSA) | Legal obligation | As required by the order or the law |
| **Backups** | Disaster recovery | Deleted data remains in encrypted backups until they are overwritten after [BACKUP_RETENTION_PERIOD]. If a backup is ever restored, we re-apply deletions. [CONFIRM] |
| **Hosting provider technical logs** (may contain IP addresses) | Security, troubleshooting | [HOSTING_LOG_RETENTION_PERIOD] |

**Status of these periods:** the periods for report copies (12 months) and audit-log entries (3 years) are built into a deletion job (`run_retention()`), but they are **proposals** awaiting sign-off by the operator and the Data Protection Officer, and **the job is not scheduled yet**. Until it runs, these records are kept without a time limit. [CONFIRM: schedule the job before launch]

**Pseudonymised, not anonymous:** where a report, decision or audit entry still contains your former account ID (for example a report about your profile), that ID no longer points to an account in our database, but it is a **pseudonymous identifier** within the meaning of the GDPR, not anonymous data, because it could be matched with backups or logs. Copies of reported content can also still relate to you. We protect these records by access restrictions and delete them on the schedule above. [LAWYER: L7; check whether these retention grounds and periods are justified]

**Banned accounts:** [DECISION: to stop banned users from immediately re-registering, it may be justified to keep a one-way hash of the email address of a banned account for a limited period. This is **not** implemented today. If introduced, disclose it here and in the Privacy Policy.]

## 6. What we cannot delete

- Copies other people made outside Hodi, such as screenshots or downloads.
- Content in other users' data exports that they downloaded before you deleted your account.
- Content that third parties (e.g. search engines) cached from public pages. They usually update after some time.

## 7. Account deletion by us

If we permanently ban an account, or delete it for another reason (e.g. a user under 18), the same deletion rules apply when the account is deleted. Moderation records are kept as described in section 5.

A ban does **not** delete the account: a banned account stays read-only, its sign-in sessions are ended, and the person can sign in again to read the statement of reasons, appeal, download their data or delete the account themselves.

[DECISION: should banned accounts be deleted automatically after a period, or kept (read-only) to stop ban evasion?]
[CONFIRM: the admin tools have no function to delete another user's account. Define the procedure (and who may run it) for deleting accounts of users under 18 and for email deletion requests under section 3.2]

## 8. Inactive accounts

We do not currently delete inactive accounts automatically. [DECISION: consider deleting accounts after a long period of inactivity, e.g. 24 months, with email warnings beforehand]

## 9. Questions

Write to [PRIVACY_EMAIL] or our Data Protection Officer ([DPO_NAME_AND_CONTACT]). You can also complain to a data protection supervisory authority (see the Privacy Policy).

---

### Google Play Data safety alignment (internal; remove before publishing)

- "Users can request that data be deleted": **Yes**. Deletion is in-app and via the web link above.
- Declare the retained data and reasons from section 5 in the Data safety form ("Some data may be retained for legal, security or fraud-prevention reasons").
- Declare "data encrypted in transit": **Yes**.
- The web deletion URL must be entered in Play Console. It must work without installing the app, and it must name **Hodi** and **[PLAY_DEVELOPER_NAME]**.

---

**Changelog:** 2026-12-11: aligned with backend (`delete_my_account()`: events deleted with attendee notification, owned listings deleted, community hand-over with notification, replies to deleted comments kept, attachment rows removed, chat image files still orphaned, rate-limit rows and audit actor IDs removed, deletion audit entry without hash; consent records and appeals deleted (open legal question); report and decision records kept without user link; proposed periods of the not-yet-scheduled retention job; updated export contents; banned accounts stay read-only).
