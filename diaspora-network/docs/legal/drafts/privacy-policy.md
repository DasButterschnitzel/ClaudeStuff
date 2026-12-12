> DRAFT — not legal advice. Prepared with AI assistance as a starting point. Must be reviewed and adapted by a qualified lawyer admitted in Germany before publication. Status: [DRAFT v0.1, 2026-12-11]

# Privacy Policy — Hodi

**Version:** 0.1 (draft) · **Effective date:** [EFFECTIVE_DATE]
**Applies to:** the Hodi website and web app/PWA (`https://[HODI_DOMAIN]`) and the Hodi Android app (`media.butterweiche.hodi`).
**Languages:** English. A German version (Datenschutzerklärung) must be published before launch. [LAWYER: decide which version prevails]

> **Reviewer notes (remove before publishing)**
> - This policy reflects the backend as implemented in `supabase/schema/001_core.sql` to `006_storage_realtime.sql` (December 2026). Items marked `[CONFIRM: …]` depend on the frontend or on vendor settings that were not verifiable from the repository.
> - Legal bases follow `docs/legal/compliance-assessment.md`, section 3.1. Open questions L1 (Art. 9 and community membership), L5 (legal basis for moderation data) and L9 (Lovable/Supabase contract chain) must be resolved first.
> - Art. 21(4) GDPR requires the right to object to be presented clearly and separately. Keep section 11.2 visually distinct.
> - Re-checked on 2026-12-11 against the hardened backend (`002_helpers.sql`, `003_triggers.sql`, `004_rls.sql`, `005_rpc.sql`, `006_storage_realtime.sql`): server-side 18+ gate, account restrictions and session revocation, group-chat invitations, typing indicators and read receipts, post-image access, blocked links, account deletion and the retention job `run_retention()`. Technical gaps that still affect the wording are listed in `README.md` section 6 and marked `[CONFIRM: …]` here.

---

## Privacy at a glance

- **We do not sell your personal data.** We do not share it with data brokers. We do not give advertisers your personal data.
- **No phone number.** You sign up with an email address (or optionally with Google). We never ask for your phone number.
- **The map never shows you.** It shows cities, communities (at city level), events and approved businesses. It never shows users or user locations. We do not access your device's location.
- **Heritage tags are optional.** They need your separate, explicit consent. They are private by default. They are erased as soon as you withdraw consent. We never use them for advertising.
- **Private messages are protected, but not end-to-end encrypted.** They are encrypted in transit (TLS) and encrypted at rest by our hosting provider. Only conversation participants can read them in the app. Our staff tools cannot browse private messages. A moderator sees a message only if a participant reports it.
- **Your feed is sorted by time, not by profiling.** We do not build interest profiles for ranking or advertising.
- **You are in control.** You can download your data and delete your account yourself under **Settings → Data & privacy**.

---

## 1. Who is responsible (controller)

[OPERATOR_LEGAL_NAME]
[OPERATOR_ADDRESS]
Email: [PRIVACY_EMAIL]
Further details are in our Impressum (Legal Notice).

"We", "us" and "Hodi" in this policy mean this controller.

## 2. Data Protection Officer

You can contact our Data Protection Officer at: [DPO_NAME_AND_CONTACT]

## 3. What data we process

### 3.1 Data you give us or create

| Category | Examples | Required? |
|---|---|---|
| Account data | Email address. Password (stored only as a hash by our authentication provider). Username. Display name. | Yes |
| Google Sign-In data (only if you choose it) | Name, email address, profile picture URL and Google account identifier, as provided by Google | No |
| Age confirmation | That you confirmed you are 18 or older, and when. The time is set by our server, and you cannot remove the confirmation yourself once given. **We do not store your date of birth.** Until you confirm, you can read Hodi but cannot post, comment, react, send messages, RSVP, join communities or follow people. | Yes |
| Agreement records | Which version of the Terms and this Privacy Policy you accepted, when, and from which app type (web or Android). The app records this when you sign up. [CONFIRM: the app currently records the version string `2026-12-draft`; it must be replaced by the published version strings] [COUNSEL: acceptance is recorded by the app but not checked by our servers before you can post; decide whether server-side enforcement is needed] | Yes |
| Profile | Bio, profile photo, cover image, city (chosen from a list of European cities), languages, interests, profile visibility (public or members only), who invited you (if you joined through a referral) | No (except username and display name) |
| Heritage tags | Up to 10 voluntary cultural or heritage affiliations, e.g. "Ghanaian" or "Afro-German", and who may see them | No. Explicit consent needed (section 6). |
| Settings | Who may message you or add you to group chats (everyone, requests, or only people you follow), read receipts, typing indicators, whether you appear in people search, who sees your event attendance, notification preferences, language, theme, reduced motion | Defaults apply |
| Social connections | Who you follow, who follows you, who you block | No |
| Communities | Communities you create or join, your role, join requests, invites, whether you hide your membership | No |
| Content | Posts (text, images, image descriptions), comments, reactions, saved posts, reposts | No |
| Messages | Direct and group messages, community chat messages, image attachments, message requests and group invitations, edit and "unsend" status, read status (when you last read a conversation), mute settings | No |
| Events | Events you organise (including venue name and address), your RSVPs, invitations, event comments | No |
| Business listings | Business or organisation details you submit: name, category, description, city, address, phone, website, Instagram handle, opening hours, logo, cover | No |
| Safety and support | Reports you file, appeals, feedback messages, emails to our contact addresses | No |

### 3.2 Data created when you use Hodi

| Category | Examples |
|---|---|
| Notifications | In-app notifications sent to you, e.g. new followers, comments (with a short excerpt of the comment), RSVPs, message requests, group invitations, cancelled events, community ownership handovers, moderation decisions, report outcomes |
| Push notification identifiers (only if you enable push, once push is available) | A push token for your device or browser and its platform (Android or web), when it was registered and last seen |
| Activity timestamp | When you were last active (stored privately, updated at most every five minutes). We use it only to count daily, weekly and monthly active users in aggregate. |
| Rate-limit records | The type of action (for example "post" or "message request") and the time. We use them to enforce limits against spam. |
| Moderation records | Reports about your content or account, including a copy of the reported content at the time of the report (for a reported message: its text, when it was sent and references to images attached to it). Decisions taken, with the rule applied and the reasons. Account status (active, restricted, suspended or banned) and, for a time-limited measure, its end date. When an account is suspended or banned, its active sign-in sessions are ended. |
| Audit log | A record of administrative actions (for example role changes and moderation actions) with the acting staff account and time |
| Technical data | When you use Hodi, your device connects to our hosting provider. Its systems process your IP address, browser or device type and request times in technical logs. [CONFIRM: what the hosting provider's API, authentication and storage logs contain, e.g. IP address in authentication logs, and how long they are kept] |

### 3.3 Data we receive from others (Art. 14 GDPR)

- Other users may mention you in posts or comments, invite you to communities or events, add you to or invite you into group chats (according to your message settings, section 7), report your content, or submit a business listing about a business you run.
- If an organiser cancels or deletes an upcoming event you said you are going to or interested in, or deletes their account, you receive a notification that the event was cancelled (with its title). If another user deletes their account, you may also be told that you are now the owner of a community.
- If you sign in with Google, Google tells us your name, email address and profile picture.
- Moderators record decisions about your content or account.

### 3.4 What we do not collect

We do not collect your phone number, date of birth, precise or approximate device location, contacts or address book, or your Android advertising ID [CONFIRM: no AD_ID permission in the final Android manifest]. We use no analytics or advertising trackers. We do not infer ethnicity, religion or any other sensitive trait from your name, photos, language or activity.

## 4. Purposes and legal bases

| # | Processing activity | Main data | Purpose | Legal basis |
|---|---|---|---|---|
| 1 | Account registration and sign-in | Account data, agreement records | Create and secure your account | Art. 6(1)(b) GDPR (contract) |
| 2 | Google Sign-In (optional) | Google Sign-In data | Let you sign in with your Google account | Art. 6(1)(b). Google acts as a separate controller for its own processing. |
| 3 | 18+ confirmation | Age confirmation | Keep Hodi adults-only | Art. 6(1)(b); Art. 6(1)(f) (protecting minors and the community) |
| 4 | Profile and visibility | Profile data | Show your profile according to your visibility setting | Art. 6(1)(b) |
| 5 | Heritage tags | Heritage tags | Show the affiliations you chose to the audience you chose | Art. 6(1)(a) and **Art. 9(2)(a) GDPR (explicit consent)** |
| 6 | Communities | Memberships, roles, join requests | Run public, private and hidden communities and their chats | Art. 6(1)(b). For communities that may reveal religion or ethnic origin (e.g. faith or country communities): Art. 9(2)(a), with explicit consent when you join. [LAWYER: L1] [CONFIRM: join-consent notice implemented for sensitive community categories] |
| 7 | Feed, posts, comments, reactions | Content | Publish and display content according to its visibility (public, followers or community) | Art. 6(1)(b) |
| 8 | Messaging | Messages, attachments, request status | Deliver direct, group and community messages | Art. 6(1)(b) |
| 9 | Events | Events, RSVPs, invitations, event comments | Organise and attend events; calendar (.ics) export | Art. 6(1)(b) |
| 10 | Map | Map tile requests (your IP address goes to the tile server) | Show the map you open | Art. 6(1)(b); Art. 6(1)(f) for the transfer of your IP address to the tile server |
| 11 | Business directory | Listing data | Review and publish business listings | Art. 6(1)(b) towards the submitter. Art. 6(1)(f) for publishing business contact data that relates to a natural person (e.g. a sole trader). [LAWYER] |
| 12 | In-app notifications | Notifications | Tell you about activity relevant to you | Art. 6(1)(b) |
| 13 | Push notifications (only once enabled by you and only once our push service is configured) | Push token, platform | Send notifications to your device | Art. 6(1)(b). Storage on your device: § 25(2) No. 2 TDDDG after you opt in. We record your opt-in. [LAWYER: consent under Art. 6(1)(a) and § 25(1) TDDDG instead?] |
| 14 | Service and safety emails | Email address | Account confirmation, password reset, safety notices | Art. 6(1)(b); Art. 6(1)(f) for safety notices |
| 15 | Product news by email (only with consent) | Email address | Newsletter and product updates | Art. 6(1)(a). It is off by default. |
| 16 | Notice-and-action, moderation and appeals | Reports, content copies, decisions, appeals | Handle reports of illegal content (DSA Art. 16), give statements of reasons (Art. 17), report threats to life or safety (Art. 18), handle complaints, enforce our Terms | Art. 6(1)(c) GDPR together with the DSA. Art. 6(1)(f) (safe community, enforcing our Terms). Special-category data in reports: [LAWYER: L5, e.g. Art. 9(2)(f) or (g)] |
| 17 | Security and abuse prevention | Rate-limit records, blocked-link checks, technical logs, audit log | Prevent spam, fraud and attacks; secure our systems | Art. 6(1)(f); Art. 6(1)(c) with Art. 32 GDPR |
| 18 | Consent management | Consent records | Prove and honour your choices | Art. 6(1)(c) with Art. 7(1) GDPR |
| 19 | Aggregate statistics | Last-active timestamp, counts | Count active users (also needed on request under Art. 24(3) DSA). Show member counts per city only when at least 10 members live there. | Art. 6(1)(f); Art. 6(1)(c) for DSA requests |
| 20 | Support and feedback | Messages, feedback | Answer questions, fix bugs | Art. 6(1)(b); Art. 6(1)(f) |
| 21 | Legal claims, authority orders, data subject requests | Relevant records | Comply with law, defend legal claims, answer your requests | Art. 6(1)(c); Art. 6(1)(f); Art. 9(2)(f) |
| 22 | Sponsored listings and promoted events (when offered) | Listing or event data; **no profile data about viewers** | Show labelled paid placements | Art. 6(1)(b) towards the advertiser. Placement is contextual and uses no personal data of viewers. |

**Our legitimate interests (Art. 6(1)(f))** are: keeping Hodi safe and free of spam, fraud and abuse; securing our systems; enforcing our Terms; understanding overall usage in aggregate; and defending legal claims. You can object (section 11.2).

## 5. How your feed works

Feeds are sorted by time, newest first. They are not ranked by a personalised profile. The tabs work as follows:
- **Following:** your own posts, posts by people you follow, and posts in your communities.
- **Local:** public posts tagged with your city (or a city you choose), and posts in public communities there.
- **Discover:** public posts, and posts in public communities.
- **Community:** posts in a community. Pinned posts come first.
- **Profile:** a person's posts that you are allowed to see.

If we ever introduce personalised ranking, we will update this policy first and offer a non-personalised option.

## 6. Sensitive data (Art. 9 GDPR)

Some information on Hodi can reveal racial or ethnic origin or religious beliefs. Examples are heritage tags, membership of faith or country communities, and what you write. We treat this carefully:

- **Heritage tags are optional.** We ask for your **separate, explicit consent** before you can save them. The consent is not bundled with the Terms, and the box is not pre-ticked. Our system refuses to save heritage tags without a current consent record.
- **Private by default.** Heritage tags are visible only to you unless you choose "members" or "public".
- **Withdrawal erases them.** You can withdraw consent at any time in Settings. Your heritage tags are then deleted immediately. Withdrawal does not affect the lawfulness of processing before it.
- **Hidden memberships.** You can hide your membership of any community from member lists, for example a faith community. Community owners, admins and moderators can still see you. [CONFIRM: other participants of the community chat can currently still see who takes part in that chat; see README section 6]
- **No secondary use.** We never use heritage tags, community memberships, the languages you speak or similar signals for advertising or ad targeting, recommendations, or lookalike audiences. We never pass them to advertisers.
- **No inference.** We do not analyse photos or names to guess ethnicity or religion.
- **Making something public.** If you set your profile to "public", anyone can see it, including people without an account. Heritage tags and posts set to "public" can be seen by everyone signed in to Hodi. [CONFIRM: the backend currently does not show heritage tags, posts or comments to visitors without an account; if the web app ever does, change this to "anyone, including people without an account"]

## 7. Private messages: confidentiality and its limits

- Messages travel encrypted (TLS) and are stored encrypted at rest by our hosting provider.
- **Hodi does not offer end-to-end encryption.** Our hosting systems process message content so that messages can be delivered and stored.
- Database rules make sure only conversation participants can read a conversation in the app. Our admin tools have **no function to browse or read private messages or group chats.**
- **Reports:** if a participant reports a specific message, the report contains a copy of that message's text, when it was sent, and references to any images attached to it. Moderators can open only those images. They see nothing else from the conversation.
- **Automated checks:** before a message is sent or edited, our system checks links in it against a list of blocked domains (for example "IP logger" sites that can reveal a person's IP address and approximate location, and known spam, scam or malware sites). A message with such a link is not sent. The same check applies to profiles, posts, comments, event comments, communities, events, business listings, group chat names and announcements. We do not otherwise analyse message content automatically. [LAWYER: confirm this check is compatible with § 3 TDDDG]
- **Infrastructure access:** a small number of technical administrators can access the database at infrastructure level for maintenance and security. They do not use this access to read messages. [CONFIRM: access controls and logging for infrastructure-level access]
- We may have to disclose data to authorities if legally required (section 8).
- "Unsend" erases the text of a message you sent and removes its image attachments from the conversation. A note that a message was deleted remains for the other participants. [CONFIRM: the image files themselves are not yet deleted from storage automatically; a clean-up job is a launch blocker, see README section 6]

**Who can message you, and add you to groups.** You choose this in Settings:
- **Everyone:** people can message you and add you to group chats directly.
- **Requests (default):** a first message from someone you don't follow arrives as a **message request**. You can read it and then accept or decline. The sender can send at most three messages until you accept. An invitation to a group chat from someone you don't follow arrives as a **group invitation**. You cannot open the group's messages until you accept. [CONFIRM: the inbox currently also shows invitees the group's latest message and its sender; this must be fixed before launch, see README section 6]
- **Only people I follow:** only people you follow can message you or add you to group chats.

If you follow someone, they can always message you and add you to groups. Only a group's owner or admins can add people. A group chat has at most 100 people. Blocked people can never message you or add you to a group.

**Typing indicators and read receipts.**
- Typing indicators are shown only to people who share an active conversation with you, and only if you have not switched them off in Settings. Only active participants of a conversation can use its live channel. [CONFIRM: the app joins this channel in private mode and checks the other person's setting before showing that they are typing]
- Read receipts are reciprocal. You see when others have read a conversation only if you share your own read receipts, and only from people who share theirs. Other participants cannot read the time you last read a conversation directly.

## 8. Who receives your data

### 8.1 Other users and the public

What other people see depends on your settings and on where you post:
- **Public profiles**, public communities, public events and approved business listings can be seen by anyone, including people without an account. Search engines may index them. [CONFIRM: indexing and robots settings]
- **Public posts and comments** can be seen by everyone signed in to Hodi. Followers-only posts are visible to your followers, and community posts to those who can see the community. [CONFIRM: posts are currently not shown to visitors without an account]
- **Profile photos and cover images** are stored in publicly readable storage. Anyone with the image link can open it, even if your profile is set to members only.
- **Images in posts** can be opened only by you and by people who can see the post they are attached to. They are delivered through signed, time-limited links.
- **Images in messages** can be opened only by participants of the conversation, and by moderators if the message is reported.
- **Members-only** profiles are visible only to signed-in users. People you block cannot see you, and you cannot see them.
- **Event attendance** visibility follows the organiser's and your settings.
- **Business listings** you submit become public once approved, including on the map.
- **The map** shows communities at their city centre (with a small fixed offset), events at their venue or city centre, and approved businesses. It never shows you, other users or anyone's location.

### 8.2 Service providers (processors)

| Recipient | Role | Data | Location and safeguards |
|---|---|---|---|
| Lovable — [LOVABLE_CONTRACTING_ENTITY] | Processor: builder and hosting of the web app, and provider of Lovable Cloud (our backend) | All data stored in Hodi | [CONFIRM: Lovable DPA signed; sub-processor list; data location] [LAWYER: L9] |
| Supabase (managed by Lovable as "Lovable Cloud") | Processor or sub-processor: database, authentication, file storage, real-time delivery (messages, notifications, typing indicators), server functions | All data stored in Hodi | Hosting region: [HOSTING_REGION_TO_VERIFY] (the region of our Lovable Cloud database has **not yet been verified**). Per Supabase's published DPA, Supabase Pte. Ltd. (Singapore) and Supabase, Inc. (USA) may access data for operations and support. Safeguard: EU Standard Contractual Clauses (Decision (EU) 2021/914) and a transfer impact assessment. [VERIFY] [COUNSEL: transfer analysis open until the region and contract chain are confirmed] |
| Google (Firebase Cloud Messaging) — **planned, not active**: only once push is configured and you enable it | Processor | Push token, Firebase installation ID, notification content | Google LLC (USA) is certified under the EU-US Data Privacy Framework; SCCs are also in place. [CONFIRM: contracting entity under the Firebase terms] Notifications are designed to carry no private message text. [CONFIRM: push payloads contain no message content] |
| Email delivery provider — [EMAIL_DELIVERY_PROVIDER] | Processor | Email address, email content | [CONFIRM: provider, location, DPA] |
| OpenFreeMap (map tiles from `tiles.openfreemap.org`; map data © OpenStreetMap contributors) | [LAWYER: processor or independent recipient?] | Your IP address, browser information, and which map area you load (only when you open the map) | [OPENFREEMAP_OPERATOR_DETAILS] [CONFIRM: server location; consider self-hosting tiles in the EU] |
| Fonts | — | Our fonts are delivered from our own servers (self-hosted). No font provider receives your data. We do not load fonts from Google Fonts. [CONFIRM: the switch to self-hosted fonts is complete in the production web app and Android build, with no requests to `fonts.googleapis.com` or `fonts.gstatic.com`] | — |

### 8.3 Independent controllers

- **Google (Sign-In)**, if you choose to sign in with Google. Google processes your data under its own privacy policy. For users in the EEA, Google's controller is generally Google Ireland Limited. [VERIFY]
- **External websites** that events or listings link to, such as ticket shops or online meeting links. When you open them, those sites' own policies apply.

### 8.4 Authorities and others

- **Law enforcement and authorities**, where we are legally obliged, for example under an order under Arts 9 or 10 DSA or a court order. Where we suspect a criminal offence involving a threat to someone's life or safety, we must inform the competent authorities (Art. 18 DSA).
- **Professional advisers** (lawyers, tax advisers, auditors) bound by confidentiality, where needed.
- **A buyer or successor**, if our business or part of it is transferred, within the limits of data protection law. [LAWYER]

We do **not** sell personal data. We do **not** share personal data with advertisers or data brokers.

## 9. International transfers

We aim to store data in the EU. The hosting region of our backend database is [HOSTING_REGION_TO_VERIFY]; it has not yet been verified. Some providers may access data from outside the EU/EEA (see 8.2). In that case we rely on an adequacy decision (e.g. the EU-US Data Privacy Framework for certified US companies) or on EU Standard Contractual Clauses with additional safeguards. You can request a copy of the safeguards at [PRIVACY_EMAIL].

> [COUNSEL: the international-transfer analysis is **open**. It depends on the verified database region, the Lovable/Supabase contract chain (L9) and the sub-processor lists. Do not publish this section until it is complete.]

## 10. How long we keep data

We keep data only as long as needed for the purposes above. The main rules are below. Full details are in our Data Retention Policy.

| Data | Retention |
|---|---|
| Account, profile, settings, connections | Until you delete your account |
| Heritage tags | Until you withdraw consent or delete your account. Erased immediately in both cases. |
| Posts, comments, reactions | Until you delete them or your account |
| Posts and comments removed by moderation | [PROPOSED: deleted 6 months after removal; for posts, not while an appeal is open] |
| Messages you sent | Until you unsend them or delete your account. The text and image attachments are then removed from the conversation. |
| Events you organised, business listings you own | Until you delete them or your account (they are deleted with your account) |
| Notifications | [PROPOSED: read notifications 180 days, all notifications at most 365 days] |
| Rate-limit records | [PROPOSED: 2 days]; deleted immediately when you delete your account |
| Push tokens | Until you turn push off, delete your account, or the token expires |
| Reports and moderation decisions | The copy of the reported content: [PROPOSED: cleared 12 months after the report is closed]. The report and decision records themselves: no period decided yet [PROPOSED: 12 months after the final decision]. When you delete your account, your link to them is removed (see the Account Deletion Policy). |
| Your appeals | Until you delete your account [COUNSEL: whether appeals should be kept like decisions] |
| Audit log of staff and system actions | [PROPOSED: 3 years] |
| Feedback you send us | Kept after your account is deleted, without your name; [PROPOSED: deleted 2 years after it is dealt with] |
| Consent records | Deleted with your account [COUNSEL: whether a minimal proof of consent must be kept] |
| Technical logs at our hosting provider | [HOSTING_LOG_RETENTION_PERIOD] |
| Backups | Overwritten after [BACKUP_RETENTION_PERIOD] |

**Status of the automatic deletion periods:** the periods marked [PROPOSED] are built into a deletion job in our backend, but they are proposals that still need sign-off by us and our Data Protection Officer, and **the job does not run automatically yet** (it is not scheduled). Until it is, this data is kept until it is deleted manually or with your account. [CONFIRM: schedule the job daily once periods are approved; remove this paragraph when it runs]

Longer retention applies where the law requires it, for example under an authority order or for tax records once paid features exist.

## 11. Your rights

### 11.1 Overview

You have the right to:
- **Access** your data (Art. 15) and receive a **copy in a machine-readable format** (Art. 20). In the app: **Settings → Data & privacy → Download my data** (JSON file).
- **Rectify** inaccurate data (Art. 16). Most data can be edited in your profile and settings.
- **Erase** your data (Art. 17). In the app: **Settings → Data & privacy → Delete account**, or via the web route described in our Account Deletion Policy. That policy also explains what happens to communities you own (handed over to another member), events you organise (deleted; people who planned to attend upcoming ones are told they are cancelled), messages you sent (text erased) and what we keep without your name.
- These functions remain available even if your account is restricted, suspended or banned.
- **Restrict** processing (Art. 18).
- **Withdraw consent** at any time with effect for the future (Art. 7(3)), for example for heritage tags, push notifications or product emails. It is as easy as giving consent.
- **Lodge a complaint** with a supervisory authority (section 12).

To exercise your rights, use the in-app functions or write to [PRIVACY_EMAIL]. We answer within one month (Art. 12(3) GDPR). We may need to confirm your identity, usually by asking you to write from the email address of your account.

### 11.2 Your right to object (Art. 21 GDPR)

**Where we process your data on the basis of legitimate interests (Art. 6(1)(f)), you have the right to object at any time, on grounds relating to your particular situation. We will then stop, unless we can show compelling legitimate grounds that override your interests, rights and freedoms, or the processing serves legal claims. If we ever process data for direct marketing, you can object at any time without giving reasons.** Write to [PRIVACY_EMAIL].

## 12. Complaints to a supervisory authority

You can complain to any data protection supervisory authority, in particular in the EU Member State where you live, work, or where the alleged infringement took place (Art. 77 GDPR).

The authority responsible for us is: [SUPERVISORY_AUTHORITY]. This is the data protection authority of the German federal state (Bundesland) where [OPERATOR_LEGAL_NAME] has its registered seat.

## 13. Automated decision-making

We do not make decisions based solely on automated processing that have legal or similarly significant effects on you (Art. 22 GDPR). **Every moderation decision about your content or account is taken by a person.** Automated tools only:
- enforce rate limits. For example, you may have to wait before posting again, or before sending more message requests or group invitations;
- block content that contains links to domains on our blocklist;
- check that an action is allowed: for example, posting needs your 18+ confirmation, and an account that a moderator has restricted, suspended or banned cannot do certain things (see the Moderation and Appeals Policy); and
- hide small numbers in public statistics.

These checks do not create a profile of you. We do not use AI to moderate content or to rank feeds. If this changes, we will update this policy first.

## 14. Is providing data required?

To create an account you must provide an email address and a password (or use Google Sign-In), a username and a display name, confirm that you are 18 or older, and accept the Terms. Without these we cannot provide Hodi. Without the 18+ confirmation you can only read. Everything else is optional.

## 15. Adults only

Hodi is only for people aged 18 and over. If we learn that a user is under 18, we will suspend the account and delete it in line with our Account Deletion Policy. You can report a suspected minor with the "Report" function.

## 16. Security

We use technical and organisational measures to protect your data. They include: encryption in transit (TLS) and at rest; database rules that restrict every table to the people allowed to see it; separate roles for staff; logging of administrative actions; rate limits; ending all sign-in sessions of an account when it is suspended or banned; and no third-party trackers. Messages are **not** end-to-end encrypted (section 7). No system is completely secure. If a personal data breach is likely to result in a high risk to you, we will inform you (Art. 34 GDPR). [CONFIRM: the app removes EXIF/GPS metadata by re-encoding photos before upload; there is no server-side stripping yet (security review F-14)]

## 17. Cookies and device storage

We store only what is strictly necessary on your device, such as your sign-in session and your theme preference. We use no analytics or advertising cookies. See our Cookie & Device Storage Policy.

## 18. Changes to this policy

We will update this policy when our processing changes. We will tell you about significant changes in the app or by email before they take effect. Where a change requires your consent, we will ask for it.

## 19. Contact

Privacy questions: [PRIVACY_EMAIL]
Data Protection Officer: [DPO_NAME_AND_CONTACT]
Postal address: [OPERATOR_LEGAL_NAME], [OPERATOR_ADDRESS]

---

**Changelog:** 2026-12-11: aligned with backend (server-side 18+ gate; message requests and group invitations; typing indicators and reciprocal read receipts; post- and chat-image access; reported-message images; blocked links on all text fields; visibility of public posts; account deletion effects; proposed retention periods with the not-yet-scheduled `run_retention()` job; event-cancellation notifications; self-hosted fonts; OpenFreeMap host; hosting region `[HOSTING_REGION_TO_VERIFY]` and open transfer analysis).
