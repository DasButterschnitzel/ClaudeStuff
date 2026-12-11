> DRAFT — not legal advice. Prepared with AI assistance as a starting point. Must be reviewed and adapted by a qualified lawyer admitted in Germany before publication. Status: [DRAFT v0.1, 2026-12-11]

# Moderation and Appeals Policy — Hodi

**Version:** 0.1 (draft) · **Effective date:** [EFFECTIVE_DATE]

> **Reviewer notes (remove before publishing)**
> - This policy gives the Art. 14 DSA information on moderation and implements Art. 17 (statements of reasons). It voluntarily applies Art. 20 (internal complaints), Art. 21 (out-of-court dispute settlement) and Art. 23 (misuse). Micro and small platforms may be exempt from Arts 20–23 under Art. 19, but Google Play and good practice require complaint routes anyway. [LAWYER: L4 size assessment; whether voluntary commitments create contractual obligations]
> - Implementation basis:
>   - `moderation_actions`, `appeals` and `account_restrictions` tables in `supabase/schema/001_core.sql`;
>   - `_apply_moderation`, `mod_resolve_report`, `mod_take_action` and `mod_resolve_appeal` in `005_rpc.sql`;
>   - `can_post`, `can_create` and `account_status_of` in `002_helpers.sql`.
>   Every action requires a policy ground and a reason, is recorded with `automated = false`, notifies the affected user and is marked appealable. Appeals must be resolved by a different moderator than the one who decided, **except that a super-admin may resolve their own decision**.
> - **Staffing issue (launch-relevant):** today the operator has no moderation team beyond the owner. A "different moderator" review cannot be guaranteed until a second qualified reviewer exists. [OWNER: appoint a second reviewer, for example an external moderator or legal adviser, before launch, or adjust this policy honestly. Consider removing the super-admin exception in `mod_resolve_appeal`.]

---

## 1. Our principles

1. **People decide.** Every decision to remove content or restrict an account is made by a trained person. We do not use AI or other automated systems to make moderation decisions.
2. **Proportionate.** We choose the least severe measure that effectively addresses the problem.
3. **Fair and consistent.** We apply the same rules to everyone, including community moderators, verified accounts, businesses and our own staff.
4. **Rights-aware.** We take into account freedom of expression and information, non-discrimination, privacy, and the rights of children and other vulnerable people (Art. 14(4) DSA).
5. **Context matters.** Language, culture, humour, reclaimed words and counter-speech can change what content means. Where we lack language or cultural knowledge, we seek it before deciding. [OWNER: describe how, e.g. a network of trusted language reviewers bound by confidentiality]
6. **Transparent.** We explain our decisions and offer a way to challenge them.

## 2. Who moderates

- **Hodi trust and safety staff**, employed or contracted by [OPERATOR_LEGAL_NAME], make all platform-wide decisions. [MODERATION_STAFFING]
- Staff access to data is limited to what each task needs. Admin tools have **no function to read private messages**. Moderators see message content only as part of a report (a copy of the reported message).
- Every moderation action is recorded in an audit log.
- Actions against staff accounts can only be taken by a senior administrator.

**Community moderators** are volunteer members who manage their own community. They can approve, remove or ban members from that community. [CONFIRM: which content actions community moderators can take] They are not Hodi staff. Their decisions apply only within their community. If you think a community moderator has acted abusively or unlawfully, report the community or contact [DSA_CONTACT_POINT].

## 3. How we find content to review

- **Reports** from users and non-users (see the Content Reporting Policy).
- **Orders** from authorities (Arts 9 and 10 DSA).
- **Our own initiative**, for example when a moderator notices a violation in public content (Art. 7 DSA). We do **not** monitor private messages.

## 4. Automated tools we use, and what they do not do

| Tool | What it does | Is it a moderation decision? |
|---|---|---|
| Rate limits | Stop actions above set limits (e.g. 10 posts per 10 minutes, 20 new message requests per day). You can try again later. | No. Nothing is recorded against your account. |
| Blocked link domains | Prevent posting or sending links to domains on our blocklist (spam, scams, phishing, malware). | No. The content is not published; no sanction follows. |
| Privacy thresholds | Hide member counts below 10 in public city statistics. | No |

We do **not** currently use AI classifiers, automated content scanning or automated account sanctions. If we introduce any, we will update this policy and the Terms first, and a person will still make every account-level decision.

## 5. Measures we can take

| Measure | What it means | Duration |
|---|---|---|
| **Content removal** | A post, comment, event comment or message is removed. Removed messages have their text erased. | Permanent, unless reversed on appeal |
| **Removal of a community, event or listing** | It is no longer visible. Business listings are set to "suspended". | Permanent, unless reversed |
| **Warning** | A formal warning on your record. No functional limits. | Counts towards repeat-violation decisions for [PROPOSED: 12 months] |
| **Restriction** | You can read, post, comment and reply, and send messages in existing conversations. You **cannot** create communities, events, group chats or business listings, or send new message requests. | Set period (typically [PROPOSED: 7 or 30 days]); ends automatically |
| **Suspension** | Your account is **read-only**: no posting, commenting, messaging or creating. | Set period (typically [PROPOSED: 1, 7 or 30 days]); ends automatically |
| **Permanent ban** | Your account permanently loses the ability to post, comment, message or create. [CONFIRM: whether banned users can still sign in and read; this is the current behaviour] | Indefinite. You may ask for a review after [PROPOSED: 12 months]. |
| **Lifting a restriction / restoring content** | Used when we reverse a decision | — |

You can still **download your data and delete your account** while restricted, suspended or banned.

## 6. Enforcement ladder

We usually escalate step by step. We can skip steps when a violation is serious.

| Level | Typical trigger | Typical measure |
|---|---|---|
| 1 | First minor violation, e.g. off-topic promotion or a borderline insult | Content removal with a note |
| 2 | Repeated minor violations, or a first moderate violation (e.g. a targeted insult) | Content removal and a warning |
| 3 | Continued violations, spam patterns, misuse of messaging | Restriction for 7 days, then 30 days |
| 4 | Serious or repeated violations, e.g. harassment campaigns, hate speech, scams | Suspension for 1, 7 or 30 days |
| 5 | Persistent violations after suspension | Permanent ban |
| **Immediate ban** | Child sexual exploitation or grooming; credible threats of violence; terrorist content; sextortion or non-consensual intimate images; organised fraud or scams; doxxing or outing that endangers someone; ban evasion | Permanent ban, removal of content, and, where required, a report to the authorities |

**Strikes:** warnings and measures count towards escalation for [PROPOSED: 12 months]. After that, older strikes no longer count, unless the violations were severe.

## 7. Statement of reasons (Art. 17 DSA)

When we remove content or restrict, suspend or ban an account, you receive a statement of reasons in the app, as a notification [CONFIRM: also by email]. It contains:

1. **What we did:** the measure (e.g. removal or suspension), which content or account it concerns, its **territorial scope** (normally the whole Service) and **duration**;
2. **The facts and circumstances** we relied on, including whether we acted on a **report** (notice) or on our own initiative. We do not name the reporter unless strictly necessary.
3. Whether **automated means** were used. Our answer is "no" unless this policy changes.
4. If the content is **illegal**: the legal ground and why we consider it illegal.
5. If the content breaks our **rules**: the rule in the Terms, Community Guidelines or Acceptable Use Policy, and why.
6. **Your options:** internal appeal (section 8), out-of-court dispute settlement (section 9), and going to court.

[CONFIRM: the notification template must include all six elements. The current system payload contains the action, policy ground, reason, target type, expiry date and an "appealable" flag. It does not yet say whether a report triggered the decision, and it does not include redress text.]

We may not send a statement of reasons where we have no contact details for the user, or where an authority has lawfully instructed us not to inform the user.

## 8. Internal complaints (appeals)

**Who can appeal:** the person whose content or account was affected. Reporters can ask for a review of the decision on their report (see the Content Reporting Policy).

**How:**
1. Open the decision notice and tap **Appeal** [CONFIRM: UI path].
2. Explain why you think the decision is wrong (10 to 3,000 characters). Add any context we may have missed, such as language, humour, counter-speech or permission.
3. Submit. You can appeal each decision once. You can submit up to 5 appeals per day.

**Deadline:** at least **six months** from the day you were informed of the decision.

**Cost:** free.

**Review:** a **different moderator** from the one who made the original decision reviews your appeal. [OWNER: see the staffing note above] The decision is not automated. The reviewer looks at the original content, the reasons, your explanation and any new information.

**Outcome:** we will either:
- **reverse** the decision: content is restored or the restriction is lifted without undue delay; or
- **uphold** it.

You receive a notification with the outcome and a short explanation.

**Target time:** [PROPOSED: within 14 days]. This is a target, not a guarantee.

## 9. Out-of-court dispute settlement (Art. 21 DSA)

If you disagree with our decision, or with the outcome of your appeal, you can choose a **certified out-of-court dispute settlement body**. These bodies are independent and certified by a Digital Services Coordinator. A list is available at [ODS_BODY_LIST_URL].
- You do not have to appeal internally first.
- We will engage in good faith with the body. Its decisions are not binding on either side.
- Fees: if the body decides in your favour, we bear its fees and reimburse your reasonable expenses. If it decides in our favour, you do not have to reimburse our fees or expenses, unless you acted manifestly in bad faith. The body may charge you only a nominal fee. [LAWYER: confirm wording against Art. 21(5) DSA]

## 10. Other remedies

- **Complain to a Digital Services Coordinator** (Art. 53 DSA): in Germany, the Bundesnetzagentur (Koordinierungsstelle für digitale Dienste), or the coordinator in your Member State.
- **Go to court.** Your right to judicial redress is not affected.
- **Data protection:** complain to a data protection supervisory authority (see the Privacy Policy).

## 11. Measures against misuse (Art. 23 DSA)

- **Repeated illegal content:** after a prior warning, we suspend, for a reasonable period, accounts that frequently provide manifestly illegal content.
- **Repeated unfounded reports or appeals:** after a prior warning, we suspend, for a reasonable period, the processing of reports and complaints from people who frequently submit manifestly unfounded ones.
- **Assessment criteria:**
  - the absolute numbers of violations or unfounded reports in a given period;
  - their proportion relative to all content or reports from that person;
  - the gravity of the misuse and its consequences; and
  - where it can be identified, the intention behind it.

## 12. Reporting crimes (Art. 18 DSA)

If we become aware of information giving rise to a suspicion that a criminal offence involving a threat to the life or safety of a person has taken place, is taking place or is likely to take place, we promptly inform the law enforcement or judicial authorities of the Member State(s) concerned. If the Member State is unclear, we inform the authorities of our Member State of establishment (Germany) or Europol. [VERIFY: competent German receiving authority, reportedly the BKA] We provide the information available to us.

## 13. Orders from authorities

We comply with valid orders to act against illegal content (Art. 9 DSA) or to provide information (Art. 10 DSA). We inform the authority of the effect we gave to the order. We inform the affected user, unless the authority has instructed us not to. Orders reach us at [DSA_AUTHORITY_CONTACT].

## 14. Records and transparency

- We keep records of reports, decisions and appeals as set out in the Data Retention Policy ([PROPOSED: 12 months after the final decision]).
- We can provide the number of average monthly active users to the Digital Services Coordinator or the Commission on request (Art. 24(3) DSA).
- While Hodi qualifies as a micro or small enterprise, it is exempt from the Art. 15 transparency report and from submitting statements of reasons to the EU transparency database. We nevertheless intend to publish a short annual summary of moderation figures. [OWNER: decide]

## 15. Changes to this policy

We will notify users of significant changes in advance, as described in the Terms of Service.
