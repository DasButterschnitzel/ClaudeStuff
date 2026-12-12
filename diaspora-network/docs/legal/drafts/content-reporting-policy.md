> DRAFT — not legal advice. Prepared with AI assistance as a starting point. Must be reviewed and adapted by a qualified lawyer admitted in Germany before publication. Status: [DRAFT v0.1, 2026-12-11]

# Content Reporting Policy — Hodi

**Version:** 0.1 (draft) · **Effective date:** [EFFECTIVE_DATE]

> **Reviewer notes (remove before publishing)**
> - Implements Art. 16 DSA (notice and action), Art. 22 (trusted flaggers) and Art. 23(2) (abusive notices), and supports Art. 18 (threats to life or safety). It also covers the Google Play UGC policy requirement for in-app reporting.
> - Implementation basis: `reports` table and `before_report` trigger in `supabase/schema/001_core.sql` and `003_triggers.sql`; `mod_resolve_report` in `005_rpc.sql`. Reports can target users, posts, comments, messages, communities, events, event comments and business listings. A copy ("snapshot") of the reported item is stored at report time. Reporters are notified of the outcome.
> - **Gaps to close before launch:**
>   - a web form for people without an account;
>   - a confirmation of receipt that states what happens next.
>   [CONFIRM]
> - Closed on 2026-12-11 (backend): reporters can appeal the decision on their report in the app (`before_appeal`, T28); a message report now records the storage paths of the message's images, and staff can open exactly those images (`hodi_chat_media_reported`). Reporting works for every account status, including suspended and banned accounts (T34).
> - Reporters can read the decision record on their report, including the moderator's free-text reason (security review F-21). Moderators must write reasons that reveal nothing the reporter does not already know. [COUNSEL: whether showing the measure taken against the reported person (e.g. "suspended") to the reporter is permissible, or whether a reporter-facing summary is needed]
> - Response targets are **targets, not guarantees**. They must match real staffing. Today the operator has no moderation team beyond the owner. [OWNER: set realistic targets]

---

## 1. Why reporting matters

Hodi is a hosting service: people share content here that we do not check before it is published. Reports from our community are one of the most important ways we find content that is illegal or breaks our Community Guidelines. Every report is read by a person.

## 2. Who can report

- **Members** can report from inside the app.
- **Anyone else**, including people without an account, rights holders and organisations, can report illegal content by email to [DSA_CONTACT_POINT] [CONFIRM: or via a web form at `https://[HODI_DOMAIN]/report`].
- **Authorities** sending orders under Art. 9 or Art. 10 DSA use [DSA_AUTHORITY_CONTACT].

## 3. What you can report

You can report profiles, posts, comments, private and group messages, communities, events, event comments and business listings. You can also report ads and paid placements (use **Report** on the item).

## 4. How to report in the app

1. Tap **⋯** (more) on the item, then **Report**.
2. Choose a reason: harassment; hate; spam; scam or fraud; impersonation; violence or threats; sexual content; child safety; self-harm; illegal content; privacy violation (e.g. doxxing or outing); harmful misinformation; other.
3. Add details (up to 2,000 characters). The more specific you are, the faster we can act.
4. If you believe the content is **illegal**, tick **"This is a notice of illegal content (Digital Services Act)"** and explain why (section 5).
5. Submit. You'll see the report and its status in **Settings → My reports** [CONFIRM: location of report status in the UI].

You cannot report your own content. You can submit up to 20 reports per hour. You can report even if your account is restricted, suspended or banned.

### 4.1 Reporting private messages

Only a participant in a conversation can report a message in it. When you report a message, **a copy of that message's text, the time it was sent, and references to any images attached to it** are shared with our moderators. Moderators can open exactly those images, and nothing else from your conversation. Our staff cannot otherwise read private conversations. Messages are not end-to-end encrypted, but our staff tools do not give access to them.

### 4.2 What a report contains

When you submit a report, our system saves:
- a copy of the reported item as it was at that moment (for example the text of a post, comment or message, references to a message's images, an event's title and description, or the username, display name, bio and profile photo link of a reported profile);
- the reason and details you gave;
- whether you marked it as a notice of illegal content; and
- your account, so we can update you.

We do this so we can review the content even if it is edited or deleted afterwards.

## 5. Notices of illegal content (Art. 16 DSA)

To be treated as a notice of illegal content, a report should include:

| Element (Art. 16(2) DSA) | How to provide it |
|---|---|
| (a) A **sufficiently substantiated explanation** of why you consider the content illegal | Details field. Where possible, name the law (e.g. "insult under § 185 StGB" or "copyright infringement of my photo"). |
| (b) The **exact location** of the content, such as the URL | Captured automatically in the app. By email, include the link(s). |
| (c) Your **name and email address** | Captured from your account in the app. By email, include them. **Not required** for reports of child sexual abuse material or related offences. |
| (d) A statement that you believe in **good faith** that the information and allegations are accurate and complete | Given by ticking the notice box. By email, include the sentence: "I confirm in good faith that the information in this notice is accurate and complete." |

A notice that contains these elements can give us actual knowledge of the illegal content (Art. 16(3) DSA). We confirm receipt of every notice without undue delay. [CONFIRM: automatic receipt confirmation for in-app and email notices]

**Copyright and trademark notices:** also identify the work or mark, show that you are the rights holder or authorised to act for them, and explain why the use is not permitted.

## 6. Confidentiality of reporters

- The person you report is **not told who reported them**.
- We do not disclose your identity to the reported person unless the law requires it. Example: a rights holder in an intellectual-property claim, where identification is necessary. In that case we tell you first, where permitted. [LAWYER: confirm exceptions]
- You can report anonymously by email only for child sexual abuse material. For other reports, we need your contact details to handle the notice.

## 7. What happens after you report

1. **Triage.** Reports are prioritised by risk:
   - (1) child safety, credible threats to life or safety, self-harm;
   - (2) notices of illegal content and trusted-flagger notices;
   - (3) other rule violations.
2. **Review.** A trained person reviews the reported item, the context and, where relevant, the account's history. Our decisions are **not automated**.
3. **Decision.** Possible outcomes:
   - **No violation found:** the content stays up.
   - **Content removed**, or a community, event or listing removed.
   - **Account measure:** warning, restriction, suspension or ban (see the Moderation and Appeals Policy).
   - **Referral to authorities:** if we suspect a criminal offence involving a threat to someone's life or safety, we inform the competent law enforcement authorities without delay (Art. 18 DSA).
4. **Notification of the affected user.** If we act against content or an account, the affected user receives a statement of reasons and can appeal.
5. **Notification of the reporter.** We tell you the outcome ("action taken" or "no violation found") in the app, without disclosing private details about the other person. You can see the decision on your report (the measure and the rule applied), so that you can challenge it (section 9).

## 8. Response targets

These are **targets, not guarantees**. We work through reports as quickly as our team allows, and urgent cases always come first.

| Type of report | Target for first review |
|---|---|
| Immediate danger to someone's life | **Call 112 or the police (110 in Germany) first.** Then report to us. |
| Child safety, credible threats, self-harm | [PROPOSED: within 24 hours] |
| Notices of illegal content | [PROPOSED: within 72 hours] |
| Other rule violations | [PROPOSED: within 7 days] |

## 9. If you disagree with the outcome

- **As a reporter:** you can appeal the decision on your report in the app within six months: open the report in **My reports** and tap **Appeal** [CONFIRM: UI path]. You can also contact [DSA_CONTACT_POINT] with the report reference. A different moderator will look at it (see the staffing note in the Moderation and Appeals Policy). If your appeal succeeds against a "no violation found" decision, your report goes back to the review queue.
- **As the affected user:** use **Appeal** in the decision notice. See the Moderation and Appeals Policy.
- Both can also use a certified out-of-court dispute settlement body ([ODS_BODY_LIST_URL]), complain to the Digital Services Coordinator (in Germany: the Bundesnetzagentur), or go to court.

## 10. Trusted flaggers

Digital Services Coordinators can award "trusted flagger" status to organisations with particular expertise (Art. 22 DSA). We process notices from trusted flaggers **with priority**. They can reach us at [DSA_CONTACT_POINT] (subject line: "Trusted flagger notice"). We also welcome contact from established organisations working against racism, online hate, fraud and child exploitation. [OWNER: dedicated channel once relevant]

## 11. Misuse of reporting

Reporting is for genuine concerns. If someone frequently submits reports that are **manifestly unfounded**, we may, after a warning, **stop processing their reports** for a reasonable period (Art. 23(2) DSA). In deciding, we consider:
- the number of unfounded reports, in absolute terms and relative to all their reports;
- how serious the misuse is; and
- whether it appears intentional.

Knowingly false reports made to harm someone may also be unlawful.

## 12. Other ways to protect yourself

- **Block** someone so you can't see each other and they can't message you or add you to group chats. Follows between you are removed and pending message requests from them are declined.
- **Mute** a conversation to stop its notifications.
- Change who can message you and add you to group chats in **Settings** (everyone, requests only, or only people you follow).
- Hide your membership of a community from member lists.
- Switch off typing indicators and read receipts in **Settings**.

## 13. Privacy

We process reports as described in our Privacy Policy, and keep them as set out in our Data Retention Policy. The copy of the reported content is [PROPOSED: cleared 12 months after the report is closed]; this deletion job is not yet scheduled, and the report records themselves have no deletion period yet. If you delete your account, your reports are kept without a link to your account, so that past decisions remain documented; your own appeals are deleted.

## 14. Contact

- User contact point (Art. 12 DSA): [DSA_CONTACT_POINT]
- Authorities (Art. 11 DSA): [DSA_AUTHORITY_CONTACT]
- Child safety concerns: [CHILD_SAFETY_CONTACT]

---

**Changelog:** 2026-12-11: aligned with backend (reported-message images visible to moderators; snapshot contents per item type; in-app appeals for reporters and reopening of reports; reporting available for every account status; reporter access to decision records flagged; block and settings effects; snapshot retention status).
