> DRAFT — not legal advice. Prepared with AI assistance as a starting point. Must be reviewed and adapted by a qualified lawyer admitted in Germany before publication. Status: [DRAFT v0.1, 2026-12-11]

# Account Deletion Policy — Hodi

**Version:** 0.1 (draft) · **Effective date:** [EFFECTIVE_DATE]
**App:** Hodi · **Developer (as shown on Google Play):** [PLAY_DEVELOPER_NAME]

> **Reviewer notes (remove before publishing)**
> - Implements Art. 17 GDPR and the Google Play User Data policy on account deletion. Play requires in-app deletion **and** a web link where users can request deletion without reinstalling the app. That web page must name the app and the developer exactly as shown on the Play listing, and the link must be declared in the Data safety form. Deactivation or "freezing" is not deletion. Retention for legal or security reasons is allowed if disclosed.
> - This text describes the **actual behaviour** of `delete_my_account()` in `supabase/schema/005_rpc.sql` and the foreign-key rules in `001_core.sql` (December 2026):
>   - the authentication user is deleted, and all rows linked with `on delete cascade` are deleted;
>   - message bodies sent by the user are erased;
>   - rows linked with `on delete set null` stay without the link;
>   - an audit entry with an MD5 hash of the user ID is written;
>   - storage files are deleted by the app before the call.
> - Several points need a **decision** (marked `[DECISION: …]`). They are also listed in `README.md`.

---

## 1. Summary

- You can delete your Hodi account yourself at any time, in the app or on the web. It is free.
- Deletion is **immediate and permanent**. It cannot be undone, and there is no waiting period.
- Your profile, posts, comments, reactions, connections, memberships, RSVPs, heritage tags and settings are deleted. **The text of every message you sent is erased.**
- A small amount of information is kept, without a link to your account, for safety, legal and accountability reasons. It is listed in section 5.
- **Uninstalling the app does not delete your account.**

## 2. Before you delete

- **Download your data:** **Settings → Data & privacy → Download my data**. You get a JSON file with your profile, settings, heritage tags, roles, consents, connections, memberships, posts, comments, reactions, saved posts, messages you sent, events you organised, RSVPs, business listings, reports you filed, decisions about you, appeals, your latest 500 notifications and your registered push devices. Photos and other image files are not yet included in the file. Save any you want to keep separately. [CONFIRM: add media files and event comments to the export]
- **Communities you own:** transfer ownership to another member if you want the community to continue under someone's care (Community settings → Members → Transfer ownership). [CONFIRM: UI path]
- **Events you organise:** cancel upcoming events, so attendees are informed.
- **Business listings:** see section 4.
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
| Profile photo, cover image, post images, images you sent in chats | The files are deleted by the app as part of the deletion. Any remaining files are removed by a clean-up job. [CONFIRM: client-side deletion of storage files and the clean-up job are implemented; state the maximum delay] |
| Heritage tags | Deleted |
| Settings and preferences | Deleted |
| Follows, followers, blocks | Deleted |
| Community memberships and roles | Deleted |
| Posts | Deleted, including comments and reactions others left on them. Reposts of your posts by others no longer show your post. |
| Comments (on any post) | Deleted. **Replies that others wrote directly under your comments are deleted too**, because they belong to your comment thread. [DECISION: confirm this is intended, or change it to "deleted comment" placeholders] |
| Reactions and saved posts | Deleted |
| **Messages you sent** (direct, group and community chats) | **The text is erased.** Other participants may see a "message deleted" placeholder with the time, but not your name. [CONFIRM: database rows for image attachments are removed, not only the files] |
| Messages others sent you | Remain in their conversations, because they also belong to the other participants. You are removed from all conversations. |
| Group chats you created | Continue for the other members, without you |
| RSVPs, event invitations, event comments | Deleted |
| Notifications to you | Deleted. Notifications you triggered for others remain, but no longer show who you were. |
| Push notification tokens | Deleted |
| Consent records | Deleted [DECISION: whether a minimal, pseudonymised proof of consent should be kept; see section 5] |
| Your appeals | Deleted |

### 4.1 Content that stays, without a link to you

These items currently **remain** after deletion, without any link to your account:

| Item | Current behaviour | Decision needed |
|---|---|---|
| **Events you organised** | The event stays listed, without an organiser. | [DECISION: recommended to delete upcoming and past events you organised (or cancel upcoming events and notify attendees), or to let you transfer them before deletion] |
| **Communities you created** | The community continues for its members. If you were the owner and did not transfer ownership, it has no owner. | [DECISION: rule for ownerless communities, e.g. automatic transfer to the longest-serving admin, or archiving] |
| **Business listings you submitted or own** | The listing stays in the directory, without an owner. | [DECISION: recommended to delete the listing, or to unpublish it until someone verifies ownership] |
| **Feedback you sent us** | The feedback text stays, without a link to you. | Proposed: delete after 12 months (see the Data Retention Policy) |

## 5. What we keep, and why

Some information must be kept for a limited time, even after you delete your account. **It is no longer linked to your account.** Some of it can still relate to you (for example, a copy of content you posted that was reported). We therefore treat it as personal data until it is deleted.

| Kept | Why | How long |
|---|---|---|
| **Reports you filed** (your link removed) | To document moderation decisions and handle complaints | [PROPOSED: 12 months after the final decision] |
| **Reports about your content or account**, including the copy of the reported content (e.g. post text, or profile name and bio) | Accountability under the DSA (statements of reasons, complaints, out-of-court disputes); defence of legal claims; preventing repeat abuse | [PROPOSED: 12 months after the final decision] |
| **Moderation decisions about you** (rule applied, reason, dates; your link removed) | As above | [PROPOSED: 12 months after the final decision, or longer while a ban is in effect] [LAWYER] |
| **Audit log entry "account deleted"** with a one-way hash of your former account ID and the time | Proof that the deletion was carried out; security | [PROPOSED: 24 months] |
| **Other audit log entries** that refer to your former account ID (e.g. a moderation action) | Security and accountability of staff actions | [PROPOSED: 12–24 months] |
| **Rate-limit records** (action type, time and your former account ID) | Spam prevention. They have no further purpose after deletion. | [PROPOSED: deleted within 48 hours] [CONFIRM: clean-up job; today these records are not deleted automatically] |
| **Data subject to a legal obligation** (e.g. an authority order, a preservation request, or a report to law enforcement under Art. 18 DSA) | Legal obligation | As required by the order or the law |
| **Backups** | Disaster recovery | Deleted data remains in encrypted backups until they are overwritten after [BACKUP_RETENTION_PERIOD]. If a backup is ever restored, we re-apply deletions. [CONFIRM] |
| **Hosting provider technical logs** (may contain IP addresses) | Security, troubleshooting | [HOSTING_LOG_RETENTION_PERIOD] |

**Pseudonymised, not anonymous:** the hash in the audit log and the former account ID in other logs are **pseudonymous identifiers** within the meaning of the GDPR, not anonymous data. They are protected by access restrictions and deleted on the schedule above. [LAWYER: L7; check whether these retention grounds and periods are justified]

**Banned accounts:** [DECISION: to stop banned users from immediately re-registering, it may be justified to keep a one-way hash of the email address of a banned account for a limited period. This is **not** implemented today. If introduced, disclose it here and in the Privacy Policy.]

## 6. What we cannot delete

- Copies other people made outside Hodi, such as screenshots or downloads.
- Content in other users' data exports that they downloaded before you deleted your account.
- Content that third parties (e.g. search engines) cached from public pages. They usually update after some time.

## 7. Account deletion by us

If we permanently ban an account, or delete it for another reason (e.g. a user under 18), the same deletion rules apply when the account is deleted. Moderation records are kept as described in section 5.

[DECISION: should banned accounts be deleted automatically after a period, or kept (read-only) to stop ban evasion?]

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
