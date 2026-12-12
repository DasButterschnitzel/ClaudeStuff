> DRAFT — not legal advice. Prepared with AI assistance as a starting point. Must be reviewed and adapted by a qualified lawyer admitted in Germany before publication. Status: [DRAFT v0.1, 2026-12-11]

# Business Listing Terms — Hodi Business Directory

**Version:** 0.1 (draft) · **Effective date:** [EFFECTIVE_DATE]

> **Reviewer notes (remove before publishing)**
> - These terms supplement the Terms of Service for users who submit businesses or organisations to the directory.
> - Implementation basis: `businesses` table and `before_business` trigger in `supabase/schema/001_core.sql` and `003_triggers.sql`; `admin_review_business`, `admin_set_verified`, `admin_set_featured`, `search_all` and `get_map_items` in `005_rpc.sql`. What the code does:
>   - submissions start as "pending"; only accounts in good standing (18+ confirmed, not restricted, suspended or banned) can submit;
>   - the submitter becomes the owner;
>   - staff (moderators and admins) review and set the status; only admins set "verified" and "featured";
>   - since 2026-12-11, **material edits** to an approved listing (name, category, description, website, Instagram, address, phone) set it back to "pending"; other edits (opening hours, logo, cover image, city, map position) are published without review;
>   - links to blocked domains are rejected in the name, description, website, Instagram and address fields;
>   - pending, rejected and suspended listings are visible only to the submitter, the owner and staff;
>   - approved listings with coordinates appear on the public map, which is also visible to visitors without an account;
>   - search ranks verified listings first, then alphabetically (at most 8 results); featured status does not affect search order;
>   - the owner can delete the listing; when the owner deletes their Hodi account, the listing is deleted.
> - **P2B Regulation (EU) 2019/1150** may apply if the directory counts as an "online intermediation service" for business users. If so, it requires: ranking transparency (Art. 5); a statement of reasons for restriction or suspension, and 30 days' notice before termination (Art. 4); 15 days' notice of changes to these terms (Art. 3); and an internal complaint system (Art. 11, from which small enterprises are exempt). These terms are drafted to meet these requirements. [LAWYER: confirm applicability]
> - There are **no customer reviews or ratings** in the product. If they are introduced, § 5b(3) UWG requires information on whether and how reviews are verified.

---

## 1. What the directory is

1.1 The Hodi Business Directory helps people find businesses, organisations and services that serve or welcome African and Afro-diaspora communities in Europe. Examples include restaurants, grocers, hair, beauty and barber shops, fashion, photography, music, events, professional services, community organisations, churches and faith organisations, and health services.

1.2 We do **not** ask for, record or verify the ethnicity or origin of business owners. Everyone is welcome to list a relevant business.

1.3 A basic listing is **free**. Paid featured placement is optional (section 7).

## 2. Who can submit a listing

2.1 You can submit a listing if you:
- have a Hodi account in good standing (18+ confirmed, and not restricted, suspended or banned);
- are the **owner** of the business or organisation, or are **authorised to represent it**; and
- act in a business or professional capacity in respect of the listing.

2.2 Submissions are limited to 5 per day.

2.3 When you submit a listing, you become its **listing owner** on Hodi and are responsible for it.

2.4 By submitting a listing, you accept these terms on behalf of the business. You confirm that you are authorised to do so.

## 3. Listing content

3.1 A listing can contain:
- name;
- category: restaurant, grocery, hair and beauty, barber, fashion, events, photography, music, professional services, community organisation, church or faith, health, or other;
- description;
- city;
- address and map position (if you give no exact position, the listing is shown at the city centre);
- phone number, website, Instagram handle and opening hours;
- logo and cover image.

3.2 Your content must:
- be **accurate, complete and up to date**: real business name, real address, correct opening hours;
- not be misleading, for example about prices, qualifications, licences or affiliations;
- comply with the law, including any information duties that apply to your business (e.g. your own legal notice on your website);
- not infringe third-party rights, for example trademarks, copyright in logos and photos, or personality rights; and
- comply with our Community Guidelines, Acceptable Use Policy and Advertising Policy.

Links to domains on our blocklist (for example IP loggers and known spam, scam or malware sites) cannot be saved in a listing's name, description, website, Instagram or address fields.

3.3 **Home-based businesses:** do not enter your private home address. Enter only your city. Your listing will then appear at the city centre on the map.

3.4 **Personal data:** if your listing contains personal data (e.g. as a sole trader, your name, phone or address), you consent to its publication in the directory and on the map. You confirm that you are entitled to publish the personal data of any other person you include (e.g. a staff contact). Our Privacy Policy explains how we process this data.

## 4. Review and publication

4.1 **Every new listing is reviewed by a person before it is published.** While it is under review, it is visible only to you and our staff. The same applies to rejected and suspended listings.

4.2 We check the listing for plausibility and for compliance with these terms. We may ask for evidence, for example a commercial register extract, a trade licence, or proof of a professional licence for regulated services. [OWNER: define the checks]

4.3 We decide to **approve** or **reject** the listing. We tell you the result in the app. If we reject it, we give a short reason. [CONFIRM: a rejection at review is sent as a notification with a free-text note; it is not recorded as a moderation decision, so the in-app **Appeal** is not available for it. Until that changes, contest it via [CONTACT_EMAIL]. COUNSEL: whether P2B Art. 4/11 requires a structured statement of reasons and complaint route here]

4.4 **Target review time:** [PROPOSED: 7 days]. This is a target, not a guarantee.

4.5 **Edits after approval.** If you change the name, category, description, website, Instagram handle, address or phone number of an approved listing, it goes back to "pending" and is hidden from the public until we have reviewed it again. Other changes (opening hours, logo, cover image, city, map position) are published immediately; we may review them afterwards and act under section 9. [CONFIRM: whether changes to the city or map position should also trigger a new review]

4.6 Approved listings are **public**. People without a Hodi account can see them, including on the map, and search engines may index them. [CONFIRM: indexing]

## 5. Listings that are not allowed

We do not list:
- businesses or services that are illegal or require a licence the business does not hold;
- money transfer, remittance or currency exchange services without a valid licence from BaFin or another EEA supervisory authority;
- immigration, visa or residence services, unless they are provided by lawyers or other persons authorised to give such advice. Even then, they must not promise "guaranteed" outcomes;
- recruitment agencies that charge job seekers fees, or offer visas for a fee;
- the categories listed as prohibited in section 6.1 of the Advertising Policy (e.g. gambling, tobacco, adult services, weapons, pyramid schemes, skin-lightening products, "miracle" cures); and
- listings that mainly redirect to another business or website without offering anything locally.

## 6. Verified badge

6.1 Only Hodi administrators can award the "verified" badge.

6.2 It means that we have checked that the listing belongs to the named business and that the listing owner is authorised to manage it. The checks we apply: [VERIFICATION_CRITERIA].

6.3 The badge is **not an endorsement** of the quality, safety or legality of the business's products or services.

6.4 We may remove the badge if the conditions no longer apply.

## 7. Featured listings ("Sponsored")

7.1 Businesses may be able to pay for **featured placement** in the directory, search and map. Featured placements are always labelled **"Sponsored"** (German: **"Gesponsert"**). [LAWYER: is "Anzeige" required?]

7.2 Only Hodi administrators can set featured status, after a paid order and a review under the Advertising Policy.

7.3 Prices and terms of payment: [FEATURED_LISTING_PRICING]. The order will be concluded separately. [CONFIRM: ordering, invoicing and payment are not yet built]

7.4 Featured placement does not change the review rules. A featured listing that breaks these terms will be removed. Any refund depends on the circumstances and the applicable law. [LAWYER]

7.5 Featured placement is never targeted by sensitive characteristics of viewers (see the Advertising Policy, section 4).

## 8. Ranking (Art. 5 P2B Regulation)

The main parameters that determine the order of listings are:
- **Search:** listings are shown if their name or description matches the search term. Verified listings appear first; within each group, listings are sorted alphabetically by name. At most 8 listings are shown per search. Featured status does not affect the search order.
- **Map:** all approved listings with a location are shown. Nothing is ranked. Featured listings are marked so they can be labelled "Sponsored".
- **Directory browsing:** [CONFIRM: sort order in the directory view, e.g. by city and category]
- **Featured listings:** in the backend, featured status changes no ranking in search or on the map. [CONFIRM: whether the app shows featured listings in a separate or higher position; if it does, describe it here, including that it is paid for.]

We do not use personal data about the viewer to rank listings.

## 9. Restriction, suspension and removal

9.1 **By you:** you can edit your listing at any time (section 4.5). As the listing owner you can delete it yourself [CONFIRM: delete button in the app; the backend allows it], or ask us via [CONTACT_EMAIL]. **If you delete your Hodi account, your listings are deleted with it**, including listings you submitted that have no other owner (see the Account Deletion Policy).

9.2 **By us:** we may reject, suspend or remove a listing, or remove a verified badge or featured status, if:
- it breaks these terms or the law;
- it is inaccurate and not corrected after we ask;
- the business has closed;
- there is a credible dispute about who is authorised to manage it; or
- we receive a substantiated notice of illegal content.

9.3 **Statement of reasons:** if we restrict or suspend a listing, we tell you the specific facts and the reasons, at the latest when the measure takes effect. If we end your use of the directory permanently, we give you at least **30 days' notice** with reasons. This notice is not required where we are legally obliged to act immediately, or in cases of repeated breaches. [LAWYER: P2B Art. 4]

9.4 **Complaints:** you can contest a removal or suspension with **Appeal** in the decision notice, or any decision (including a rejection at review, section 4.3) via [CONTACT_EMAIL]. A different person reviews it. See the Moderation and Appeals Policy, which also explains out-of-court dispute settlement.

## 10. Ownership disputes

If someone else has listed **your** business, or claims to manage it, contact [CONTACT_EMAIL]. Include proof that you are the owner or authorised representative. We may suspend the listing while we check, and transfer it to the authorised person.

## 11. Licence

You grant us a non-exclusive, royalty-free licence to display your listing content, including names, logos and images, in the Hodi directory, search and map, and in Hodi's own promotion of the directory, for as long as the listing exists. [LAWYER: the scope of "Hodi's own promotion" may need separate consent for trademarks and logos]

## 12. Our role and liability

12.1 We provide a directory. We are **not a party** to any transaction between users and listed businesses, and we do not guarantee the quality, safety or legality of products or services.

12.2 Liability is governed by the Terms of Service (section 15). Towards businesses acting in a commercial capacity, the following also applies: [LAWYER: B2B liability limitations, if desired, within § 307 BGB].

12.3 You indemnify us against third-party claims arising from unlawful listing content that you are responsible for. This includes reasonable costs of legal defence. [LAWYER]

## 13. Changes to these terms

We will inform listing owners of changes at least **15 days** in advance (P2B Art. 3). If you do not agree, you may end your listing before the changes take effect.

## 14. Governing law

German law applies. For merchants, the place of jurisdiction is [OPERATOR_SEAT_CITY]. [LAWYER]

## 15. Contact

Directory questions: [CONTACT_EMAIL] · Reports about a listing: **Report** in the app or [DSA_CONTACT_POINT].

---

**Changelog:** 2026-12-11: aligned with backend (material edits send approved listings back to review; blocked links rejected in listing fields; visibility of pending, rejected and suspended listings; 18+ and good standing needed to submit; verified and featured set by administrators only; featured status does not change search order; listings deleted with the owner's account; review rejections have no in-app appeal yet).
