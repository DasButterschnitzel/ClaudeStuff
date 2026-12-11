# Hodi Brand Guidelines

**Version:** 1.0 (draft) · **Date:** 2026-12-11 · **Status:** working brand book for the pre-launch product. The visual direction is decided (Direction A, "Doorway"); the name and visual identity still have to pass the community-testing gate (§1.5) and trademark clearance (see `naming-study.md` §10) before public launch.
**Operator:** Butterweiche Media (Germany). Legal details: `[OPERATOR_LEGAL_NAME]`, `[OPERATOR_ADDRESS]`.

**Related files**

| File | What it is |
|---|---|
| `naming-study.md` | Why "Hodi": meaning, screening, risks, legal next steps |
| `design-directions.html` / `.png` | The three explored directions (A Doorway, B Night Market, C Textile Grid), scoring and decision |
| `direction-a-doorway.png`, `direction-b-night-market.png`, `direction-c-textile-grid.png` | One board per direction |
| `assets/hodi-mark.svg`, `hodi-mark-mono.svg`, `hodi-mark-foreground.svg` | Logo mark: full colour, one-colour, Android adaptive-icon foreground |
| `assets/icon-512.png`, `icon-192.png`, `icon-48.png`, `icon-512-fullbleed.png` | Rendered app icons |
| `assets/play-feature-graphic.png` | Google Play feature graphic, 1024 × 500 |
| `tools/contrast_check.py` | Colour tokens + WCAG contrast calculator (source of every ratio in this document) |
| `tools/render.js`, `tools/play-feature-graphic.html` | Re-renders all PNGs with Playwright |
| `asset-register.md` | Origin and licence of every brand and visual asset |

---

## 0. Quick reference

| | |
|---|---|
| **Name** | Hodi (always capital H in running text; the wordmark is lowercase "hodi") |
| **Say it** | **HO-dee**, stress on the first syllable (German: "HO-di") |
| **Means** | Swahili: "May I come in?", called at a friend's door. The host answers *Karibu*, "welcome". |
| **Tagline (EN)** | **Say Hodi. Find your people.** |
| **Tagline (DE)** | **Sag Hodi. Finde deine Leute.** |
| **Core colours** | Paper `#FBF6EE` · Ink `#15110E` · Indigo `#2D2A86` · Ember `#E8552E` (large/decorative only) · Ember-600 `#C2401C` (buttons, text) · Saffron `#F5B700` |
| **Type** | Bricolage Grotesque (display) · Instrument Sans (UI/body) · Instrument Serif italic (one accent word) · all SIL OFL 1.1 |
| **Shape** | The arch: `border-radius: 999px 999px 24px 24px` |
| **Icons** | lucide (ISC), 2 px stroke, rounded |
| **Endorsement** | "Built by Butterweiche Media" (logo slot until the original file is supplied) |

---

## 1. Story and meaning

### 1.1 What "Hodi" means

In Swahili, *Hodi!* is what you call out at someone's door instead of knocking: a spoken "may I come in?". The host answers *Karibu!* ("welcome") or *Karibu ndani* ("come on in"). The word is a courtesy. It carries no ethnic, religious or political meaning, and it came into Swahili from Omani Arabic, a reminder that the Swahili coast has always been a meeting place. (Sources and verification status: `naming-study.md` §3a and §14.)

The exchange is the whole brand in two words:

> **Hodi?** Someone new is at the door, asking politely.
> **Karibu.** Someone inside opens it.

### 1.2 How the ritual lives in the product

The words are not decoration; they name real mechanics that already exist in the backend.

| Moment | Product behaviour | Brand language |
|---|---|---|
| Someone you do not know wants to message you | A message request: at most 3 messages before you accept. Default `dm_policy` is "requests". | "Send a Hodi" |
| You accept the request | The conversation opens normally. | "Say Karibu" / "You said Karibu" |
| You decline | No notification is sent to the sender; they simply cannot send further messages (backend: `respond_message_request`). | No special word. Keep it quiet and neutral. |
| Joining a private community | Request to join, approved by moderators | "Knock" (use sparingly) |
| No phone number | Chat works without sharing a phone number; none is collected. | "Your number stays yours." |

**Usage rules for Hodi / Karibu in copy**

- Use them where a door is actually opened or asked for: requests, invites, welcomes, onboarding.
- Use each word **at most once per screen**. Never in errors, safety or moderation messages, legal text or payment flows.
- Capitalise them as names of actions in English UI ("Send a Hodi", "Say Karibu"). In German UI too: "Hodi senden", "Karibu sagen".
- Do not invent more Swahili. No "Jambo", no "Hakuna Matata", no pseudo-Swahili product names. Two real words used with care are worth more than ten used as flavour.

### 1.3 Origin and inclusion: an East African word for everyone

**Hodi is East African in origin.** Swahili is a cross-border language across East and parts of Central Africa. Most of our future members will not speak it: people with roots in Nigeria, Ghana, Senegal, Côte d'Ivoire and Cameroon; Congolese and Angolan families; Ethiopians, Eritreans and Somalis; Zimbabweans and South Africans; Moroccans, Algerians, Tunisians and Egyptians who may or may not identify with "African diaspora" framing; Afro-Caribbean families in the Netherlands, France and the UK; and Black Germans, Afro-French, Afro-Belgians and other Afro-Europeans for whom Europe is home, not diaspora.

We stay inclusive by following these principles:

1. **We borrow a courtesy, not an identity.** We say "Hodi is a Swahili word for asking to come in". We never say the brand "is Swahili" or that it speaks for East Africa.
2. **The visual identity is region-neutral by construction.** No textiles, flags, maps, landmarks or ethnic motifs from any single region (see §11 and §12). The door and the welcome are universal.
3. **Balanced representation in every set of examples.** Demo content, store screenshots, campaign cities and community spotlights rotate across regions and identities. "African" never defaults to one country, one language or one skin tone. Review every campaign batch with this checklist: West / Central / East / Southern / North African, Afro-Caribbean, Afro-European, allies.
4. **Other welcomes, carefully.** Campaigns may celebrate other words of welcome from across the diaspora, but only after native-speaker validation. The naming study verified *Kaabo* (Yoruba, "welcome") and *Teranga* (Wolof, hospitality); everything else must be checked first.
5. **Language of the audience, not of the brand.** The product is English first, German second. We do not force Swahili on users beyond Hodi and Karibu.
6. **Say "African and diaspora communities", not "Africans abroad".** Afro-European and Afro-Caribbean identities are not footnotes. The product is also open to everyone who wants to connect with these communities, and the copy says so.

### 1.4 Cultural-sensitivity notes

| Do | Don't |
|---|---|
| Credit the word's origin in About, onboarding and press material. | Present Hodi as a generic "African" word. |
| Show city life in Europe: kitchens, studios, libraries, offices, parks, dance floors, places of worship (with consent). | Safari, savanna sunsets, acacia silhouettes, "the drums", masks, animal print, huts, "tribal" anything, poverty or charity imagery. |
| Use specific, real words: "Congolese community in Brussels", "Ghanaian students in Cologne". | "Exotic", "vibrant continent", "Mother Africa", "tribe" (for communities or users), "urban" as a euphemism. |
| Treat faith communities as communities: neutral language, no religious symbols in brand surfaces. Remember that members can hide community membership. | Religious symbols or deity names in brand or marketing. |
| Treat heritage as personal and optional. Heritage tags are special-category-adjacent data, private by default, and need separate consent. | Use heritage, ethnicity or origin for ad targeting, segmentation or marketing personalisation. Never. |
| Keep the brand palette away from political triads. | Put red–gold–green or red–black–green together as stripes or flags. These are pan-African and national flag colours with political meaning. In practice: never set Palm, Ember/Error and Saffron as a stripe or triad. |
| Use flags only when users choose them in their own content. | Use flags for language pickers (use language names: "English", "Deutsch", "Français") or as decoration. |
| Mind the Italian reading: "odi" means "you hate". Lead with the story and the visible H in Italy (`naming-study.md` §10). | Run "odi"-heavy wordplay in Romance-language markets. |

### 1.5 Community-testing gate before launch

The naming study (§10, step 3) makes linguistic and community testing a precondition. This brand book adds the visual identity to the same gate. **Status: OPEN. No tests have been run yet.**

| # | Test | Who | Pass criterion |
|---|---|---|---|
| G1 | Swahili connotation and commercial appropriateness of "Hodi" / "Karibu", including their use as UI verbs ("Send a Hodi") | Native Swahili speakers from more than one country (e.g. Kenya, Tanzania) | No negative, sacred or mocking connotation; UI verb usage judged acceptable |
| G2 | "Odi" / "odio" reading | Native Italian, Spanish and Portuguese speakers | No strong negative association when shown with the logo and story |
| G3 | Reading of "Hodi" in other diaspora languages | Speakers of Yoruba, Igbo, Hausa, Twi, Wolof, Lingala, Amharic, Somali, Tigrinya and Arabic | No offensive or awkward meaning |
| G4 | Concept test: name + Doorway identity (logo, colours, pattern, landing page) | 5–8 target users each in Germany, France, Belgium and the Netherlands, deliberately mixed: West / Central / East / Southern / North African, Afro-Caribbean, Afro-European, allies, different ages and faiths | Participants from all groups say it feels like it is "for people like me"; no stereotype or appropriation concern left unresolved |
| G5 | Pattern and illustration review (adire-inspired dots and lines, arch art) | Community reviewers, including at least one person of Yoruba heritage for the adire reference | Pattern judged abstract and respectful, or changed |

Run the tests with informed consent, minimal personal data and documented results, and compensate participants fairly (recommendation). Store findings next to this file. The owner signs off the gate; an unresolved G1 or G4 issue blocks launch and triggers the fallback plan in `naming-study.md` §10.

---

## 2. Positioning

**Positioning statement**

> For **African and diaspora communities across Europe, and everyone who wants to connect with them**, who move to or live in a city where their people, events and trusted places are scattered across private group chats, **Hodi** is the **community network that opens the door**: city and interest communities, events, a map and safe introductions without sharing a phone number. **Unlike WhatsApp and Facebook groups**, which only work once you are already inside, **and generic event platforms**, Hodi is built for discovery by people who are not yet in the right groups, with privacy and safety controls switched on by default.

This matches the differentiation in `docs/research/competitor-analysis.md` §1 and §3.1: be a discovery layer, interoperate with WhatsApp rather than fight it, and win on events and local discovery.

**Brand promise:** *Wherever you land, someone says Karibu.*

**Values**

| Value | What it means in practice |
|---|---|
| **Welcome** | Newcomers are the priority user. Empty states invite, they do not shame. |
| **Consent** | Nobody can be messaged, tagged or exposed without a choice. "Requests" is the default. |
| **Belonging across differences** | Every region, language, faith and generation, plus allies. |
| **Safety you can see** | Block, report and appeal are always one tap away, and decisions are made by humans. |
| **Real life** | Success is people meeting, not time spent scrolling. |

---

## 3. Personality

Hodi is **the friend who already lives in your new city**: the one who sends you the address of the good hair salon, tells you when the Bürgeramt releases appointments, and brings you along to the supper club on Saturday.

| Hodi is | Hodi is not |
|---|---|
| **Warm**: generous, hospitable, glad you came | Gushing, saccharine, emoji-flooded |
| **Direct**: says what happens, in plain words | Corporate, vague, legalistic in the UI |
| **Grown-up**: respects users' time, intelligence and privacy | Teenage, hype-driven, FOMO-baiting |
| **A little playful**: a wink in the right place | Jokey about identity, culture, accents or safety |
| **Proud, not performative**: confident about the community | Exoticising, "celebrating diversity" in the abstract |

---

## 4. Voice and tone

### 4.1 Principles

1. **Lead with the person, not the feature.** "Find people from home in Hamburg", not "Leverage our community discovery module".
2. **Short sentences. Real verbs.** Join, go, ask, meet, accept, block.
3. **Specific over generic.** "Supper club on Saturday in Munich" beats "exciting events near you".
4. **Never overclaim.** No user numbers, "largest", "verified community" or "end-to-end encrypted" (messages are **not** end-to-end encrypted). There are no users yet, so no social proof.
5. **Safety copy is calm and exact.** Say what happened, what the person can do, and what happens next.
6. **Spelling:** British English in user-facing copy (colour, organiser, favourite), matching the project documents. The planned tier is written "Hodi for Organizers" in the product notes; decide one spelling before launch (recommendation: "Hodi for Organisers").
7. **German** uses *du*, matching the tagline. Prefer gender-neutral forms ("Veranstaltende", "alle, die …"); use the gender star (*) only where no neutral form exists. Plan for about 30% longer strings and long compounds.

### 4.2 Tone by context

| Context | Tone | Example (EN) | Example (DE) |
|---|---|---|---|
| Onboarding | Warm, inviting | "Karibu! Tell us your city and we'll open a few doors." | "Karibu! Verrate uns deine Stadt, wir öffnen dir ein paar Türen." |
| Message request (sender) | Light, clear about limits | "Send a Hodi. They'll see up to 3 messages before deciding." | "Sende ein Hodi. Bis zur Antwort sieht die Person höchstens 3 Nachrichten." |
| Message request (recipient) | Neutral, in control | "Kwame sent you a Hodi. Say Karibu to chat, or decline. Declining doesn't notify them." | "Kwame hat dir ein Hodi geschickt. Sag Karibu, um zu chatten, oder lehne ab. Kwame wird darüber nicht benachrichtigt." |
| Events | Energetic, concrete | "Sat 19 Dec · 19:00. Six courses, one long table." | "Sa., 19. Dez. · 19:00. Sechs Gänge, ein langer Tisch." |
| Empty states | Encouraging | "No events here yet. Be the first to host one." | "Hier gibt es noch keine Events. Starte das erste." |
| Errors | Plain, helpful, no blame | "That didn't send. Check your connection and try again." | "Das wurde nicht gesendet. Prüfe deine Verbindung und versuch es nochmal." |
| Rate limit | Calm, factual | "You've sent a lot of Hodis today. You can send more tomorrow." | "Du hast heute viele Hodis gesendet. Morgen kannst du wieder welche senden." |
| Safety and moderation | Serious, exact, respectful | "We removed this post because it broke rule 3 (harassment). You can appeal within 14 days." *(the appeal window is a placeholder; use the value in the Terms)* | "Wir haben diesen Beitrag entfernt, weil er gegen Regel 3 (Belästigung) verstößt. Du kannst innerhalb von 14 Tagen widersprechen." |
| Privacy and legal | Clear, no jokes | "Your messages are encrypted in transit and at rest. They are not end-to-end encrypted." | "Deine Nachrichten werden bei der Übertragung und auf dem Server verschlüsselt. Sie sind nicht Ende-zu-Ende-verschlüsselt." |

### 4.3 Do and don't

| Don't | Do |
|---|---|
| "Join Europe's #1 African community!" | "Find your people in your city." |
| "Connect with your tribe." | "Find your community." |
| "Discover exotic flavours at our vibrant events!" | "Supper club: West African street food, Saturday in Munich." |
| "Your chats are 100% private and end-to-end encrypted." | "Chat without sharing your phone number. You decide who can message you." |
| "Oops! Something went wrong 😅" | "That didn't work. Try again in a moment." |
| "Hodi! Karibu! Asante! Jambo!" (in one screen) | One Hodi or one Karibu, where a door actually opens. |
| "Thousands of members are waiting for you." | (No numbers until they are real and verifiable.) |
| DE: "Verbinde dich mit deinem Stamm." | DE: "Finde deine Community in deiner Stadt." |
| DE: "Sie können Ihre Einstellungen ändern." | DE: "Du kannst deine Einstellungen jederzeit ändern." |

### 4.4 Taglines

| Status | English | German |
|---|---|---|
| **Primary** | **Say Hodi. Find your people.** | **Sag Hodi. Finde deine Leute.** |
| Alternative | Knock once. Feel at home. | Einmal anklopfen. Zuhause ankommen. |
| Brand promise / campaign | Wherever you land, someone says Karibu. | Wo du auch ankommst – jemand sagt Karibu. |
| City campaign | Your city. Your culture. Your people. | Deine Stadt. Deine Kultur. Deine Leute. |
| Privacy proof point | Real community. No number needed. | Echte Community. Ganz ohne Telefonnummer. |

(From `naming-study.md` §11.) In the tagline, *people* may be set in Instrument Serif italic as the one accent word.

---

## 5. Messaging pillars

Every pillar names only features that exist in the backend today (see `docs/tech/` and `supabase/schema/`). Feature-flagged items such as ticketing, stories and UK availability are not to be promoted.

| Pillar | Message | Proof points (real) | Never claim |
|---|---|---|---|
| **1. Find your people** | Communities for your city, your culture, your university and your work. | City feed, public / private / hidden communities, discovery tab, map of communities and events | Member counts, "active in 72 cities" (the city list is not presence) |
| **2. Real life, not just chat** | Events and places you can actually go to. | Events with RSVP, calendar export (.ics), map, business directory (reviewed by staff; featured listings labelled "Sponsored") | "Verified businesses" beyond what staff actually verified |
| **3. Your number stays yours** | Talk without handing out your phone number. | No phone number collected; message requests ("Send a Hodi"); DM policy; read receipts and typing indicators can be switched off | End-to-end encryption, anonymity |
| **4. Safe by design** | You decide who reaches you, and people review what you report. | Block, report everywhere, rate limits, human moderation, appeals reviewed by a different moderator, statement of reasons | "Harassment-free", "100% safe", AI moderation |
| **5. Everyone's welcome at the door** | For African and diaspora communities across Europe, and for everyone who wants to connect with them. | Open sign-up for adults (18+), multilingual roadmap | "Exclusive", "only for Africans" |

---

## 6. Logo

### 6.1 The mark

The mark is a doorway: an **Indigo rounded square** (the frame and the house), an **ember arch** (the open door) and a **saffron dot** (the person who just said "Hodi"). Read together, someone stands at an open door.

**Construction (512 × 512 grid, `assets/hodi-mark.svg`)**

| Element | Geometry | Colour |
|---|---|---|
| Tile | 512 × 512, corner radius 116 (22.7%) | Indigo `#2D2A86` |
| Arch | Stroke centre line: legs at x = 168 and x = 344, from y = 404 up to the spring line y = 246; a semicircle of radius 88 centred on (256, 246), top at y = 158. Stroke width 46 (9% of the tile), round caps. | Ember-400 `#F0643A` |
| Dot | Circle centred on (256, 318), radius 36 (diameter 72 = 14% of the tile) | Saffron `#F5B700` |

The arch uses **Ember-400 `#F0643A`**, the lighter ember, not Ember `#E8552E`, because it separates better from Indigo (computed: 3.68:1 vs 3.22:1). Saffron on Indigo is 6.52:1.

**Wordmark:** "hodi" in lowercase, Bricolage Grotesque 800, tracking −0.03em, Ink `#15110E` on light and Cream `#F6EFE6` on dark. *Open item:* convert the wordmark to outlined SVG paths (`hodi-wordmark.svg`) so that it never depends on font loading.

**Horizontal lockup:** tile height *H*; wordmark font size 0.85 *H*; gap 0.3 *H*; wordmark optically centred on the tile. This is the lockup used in `design-directions.html` and the Play feature graphic.

### 6.2 Clear space and minimum sizes

- **Unit x** = the diameter of the saffron dot = 14% of the tile width.
- **Clear space:** at least **2x** on every side of the tile or lockup. No text, edge, other logo or busy image inside it.

| Size | Use | Notes |
|---|---|---|
| **16 px** | Absolute minimum: favicon and browser tab only | The arch stroke is about 1.4 px. Never use the mark smaller. *Open item:* a small-size master with a heavier stroke (about 56) and a larger dot (r ≈ 44) would read better at 16 px. |
| **24 px** | Minimum for the mark in product UI, and minimum tile height in a lockup | Lockup then about 100 px wide |
| **48 px** | Minimum app-icon rendering (Android mdpi launcher, 48 dp) and the size at which every icon change is checked for legibility | See `assets/icon-48.png` |
| Print | Mark at least 6 mm; lockup at least 25 mm wide | |

### 6.3 Versions

| Version | File | When |
|---|---|---|
| Full colour | `hodi-mark.svg` | Default everywhere |
| One-colour (mono) | `hodi-mark-mono.svg` (arch + dot, `currentColor`, no tile) | Single-colour print, embossing, watermarks, Android 13+ themed icons, small use on photos. Allowed colours: Ink on Paper, Indigo on Paper, Paper or White on Indigo, Cream on Night. |
| Adaptive-icon foreground | `hodi-mark-foreground.svg` (108 dp canvas = 432 units, mark scaled 0.6797) | Android adaptive icon foreground layer over a solid Indigo background layer (§16) |

**On dark backgrounds** the Indigo tile has low contrast against Night `#0F0D14` (1.64:1). Logos are exempt from WCAG contrast requirements, but legibility still matters: add a 1 px hairline in Indigo-tint `#8E8BF0` at 40% opacity around the tile, or use the mono mark in Cream.

### 6.4 Misuse

Don't:

1. Recolour the tile, arch or dot outside the approved versions, or swap the colour order.
2. Stretch, squash, skew, rotate or mirror the mark.
3. Add gradients, glows, bevels, drop shadows or outlines (B-style neon is specifically out).
4. Remove the dot, move it outside the arch, or replace it with a face, a heart or a pin.
5. Put flags, maps, patterns, photos or text inside the tile.
6. Use the arch as a letter (an "n" or an "A") in words.
7. Re-type the wordmark in another font, in capitals, or with different tracking.
8. Place the full-colour mark on busy photos or patterns without a solid backing.
9. Put the tile on an Indigo background without separation.
10. Merge the Hodi mark and the Butterweiche Media logo into one shape, or redraw either.
11. Animate the mark beyond the motion spec in §14 (no bouncing, spinning or flashing).

### 6.5 Android adaptive icon foreground

- **Foreground:** `hodi-mark-foreground.svg`, arch and dot on a transparent 108 × 108 dp canvas (432 units, 4 units = 1 dp). Convert to a VectorDrawable for `mipmap-anydpi-v26/ic_launcher.xml`.
- **Background:** solid Indigo `#2D2A86` as a colour resource (`@color/ic_launcher_background`).
- **Monochrome layer (Android 13+ themed icons):** the mono mark at the same scale. *Open item:* create `hodi-mark-monochrome.svg` / VectorDrawable.
- **Safe zone:** Android shows the inner 72 dp and guarantees a 66 dp circle. Computed with the current file, the outermost point of the arch's leg caps lies **33.17 dp** from the centre, which touches the 33 dp safe radius (+0.17 dp). The artwork is also offset by 2 units (0.5 dp) up and left (`translate(40 40)`; the centred value is `translate(42 42)`). Neither is visible in practice, but for strict compliance the recommended values are `translate(43.2 43.2) scale(0.675)`.

---

## 7. Co-branding: "Built by Butterweiche Media"

Hodi is the master brand. Butterweiche Media appears as the maker, in a quiet endorsement.

| Rule | Detail |
|---|---|
| **Wording** | "Built by Butterweiche Media" (DE: "Entwickelt von Butterweiche Media"). The admin area is "Butterweiche Media Admin Center". |
| **Where** | Web footer, About, Settings → About, store listing developer name, press kit, legal pages (Impressum with `[OPERATOR_LEGAL_NAME]`, `[OPERATOR_ADDRESS]`, `[REGISTER_COURT_AND_NUMBER]`, `[VAT_ID]`, `[MANAGING_DIRECTOR]`, `[CONTACT_EMAIL]`). |
| **Where not** | App icon, splash screen, feature graphic, inside the Hodi tile, inside user-facing campaign headlines. |
| **Logo slot** | `/brand/butterweiche-media-logo.svg`. **The original Butterweiche Media logo was not found** (Google Drive and Dropbox were searched). Until the owner supplies the original file, show the text "Built by Butterweiche Media" in Instrument Sans 500 and leave the slot as a placeholder (dashed outline in design files only, never shipped as a visible box). |
| **Never redraw** | Do not redraw, trace, approximate or "clean up" the Butterweiche Media logo, and do not invent one. Use only the original file from the owner, with its own guidelines. |
| **Size and spacing** | Butterweiche logo height at most 50% of the Hodi tile height in any shared lockup; separated by a 1 px Border `#E6DACA` rule, with 2x clear space on both sides of the rule. Hodi always comes first (left or top). |

---

## 8. Colour system

### 8.1 Palette and roles

Proportions in a typical screen (guidance): Paper and White about 60%, Ink about 20%, Indigo about 10%, Ember / Ember-600 about 5%, Saffron about 3%, status colours as needed.

- **Paper `#FBF6EE`** is the page. White `#FFFFFF` is for raised cards and inputs. **Sand `#F1E7D8`** is for muted surfaces, chips and skeletons.
- **Ink `#15110E`** is for text. **Ink-600 `#655A50`** is for secondary text (new token, AA on Paper, Sand and White).
- **Indigo `#2D2A86`** is the brand colour: logo tile, links, secondary buttons, the outgoing chat bubble and the focus ring.
- **Ember `#E8552E`** is the accent for **large text (≥ 24 px regular or ≥ 18.66 px bold) and decoration only**. It fails AA for normal text (3.38:1 on Paper, 3.63:1 on White) and fails even for large text on Sand (2.97:1).
- **Ember-600 `#C2401C`** is for primary buttons (white label, 5.19:1), ember-coloured links and small ember text.
- **Ember-400 `#F0643A`** is for the logo arch and the dark-mode primary, with **Ink** labels (5.89:1). White on it fails (3.18:1).
- **Saffron `#F5B700`** is for highlights, badges (with Ink text, 10.42:1) and the logo dot. **Never use it as text on light backgrounds** (1.67:1).
- **Status colours:** Palm `#1D7A5A` (success), Error `#B42318`; Clay `#B5532F` is a secondary warm accent for illustration and tags. Status is never shown by colour alone: always add an icon or a word.
- **Control borders** use **Stone `#8C7D6D`** (3.70:1 on Paper; meets SC 1.4.11). Border `#E6DACA` is decorative only (1.28:1), for card outlines and dividers that are not the only way to identify a control.

### 8.2 Tokens with HEX, RGB and HSL

Computed by `tools/contrast_check.py` (HSL rounded to whole numbers).

#### Light-mode tokens

| Token | HEX | RGB | HSL | Use |
|---|---|---|---|---|
| Paper | `#FBF6EE` | 251, 246, 238 | 37°, 62%, 96% | Page background |
| Sand | `#F1E7D8` | 241, 231, 216 | 36°, 47%, 90% | Muted surface, chips, skeletons |
| White | `#FFFFFF` | 255, 255, 255 | 0°, 0%, 100% | Raised cards/inputs on Paper |
| Border | `#E6DACA` | 230, 218, 202 | 34°, 36%, 85% | Decorative dividers, card outlines |
| Stone | `#8C7D6D` | 140, 125, 109 | 31°, 12%, 49% | Control borders (inputs, checkboxes) - meets 3:1 |
| Ink | `#15110E` | 21, 17, 14 | 26°, 20%, 7% | Primary text |
| Ink-600 | `#655A50` | 101, 90, 80 | 29°, 12%, 35% | Secondary/muted text |
| Indigo | `#2D2A86` | 45, 42, 134 | 242°, 52%, 35% | Brand colour, links, focus ring, logo tile |
| Ember | `#E8552E` | 232, 85, 46 | 13°, 80%, 55% | Accent - large text & decoration only |
| Ember-600 | `#C2401C` | 194, 64, 28 | 13°, 75%, 44% | Primary buttons (white text), ember text |
| Ember-400 | `#F0643A` | 240, 100, 58 | 14°, 86%, 58% | Logo arch on Indigo; dark-mode primary |
| Saffron | `#F5B700` | 245, 183, 0 | 45°, 100%, 48% | Highlight, badges (with Ink text), logo dot |
| Palm | `#1D7A5A` | 29, 122, 90 | 159°, 62%, 30% | Success |
| Clay | `#B5532F` | 181, 83, 47 | 16°, 59%, 45% | Secondary warm accent (illustration, tags) |
| Error | `#B42318` | 180, 35, 24 | 4°, 76%, 40% | Errors, destructive actions |

#### Dark-mode tokens

| Token | HEX | RGB | HSL | Use |
|---|---|---|---|---|
| Night | `#0F0D14` | 15, 13, 20 | 257°, 21%, 6% | Dark page background |
| Night-card | `#1A1722` | 26, 23, 34 | 256°, 19%, 11% | Dark cards / surfaces |
| Night-raised | `#242030` | 36, 32, 48 | 255°, 20%, 16% | Dark elevated surfaces, sheets, menus |
| Night-stone | `#756D82` | 117, 109, 130 | 263°, 9%, 47% | Dark control borders - meets 3:1 |
| Cream | `#F6EFE6` | 246, 239, 230 | 34°, 47%, 93% | Dark primary text |
| Cream-muted | `#B9AFA3` | 185, 175, 163 | 33°, 14%, 68% | Dark secondary text |
| Ember-400 | `#F0643A` | 240, 100, 58 | 14°, 86%, 58% | Dark primary (buttons with Ink text, links) |
| Indigo-tint | `#8E8BF0` | 142, 139, 240 | 242°, 77%, 74% | Dark brand tint, links, focus ring |
| Saffron | `#F5B700` | 245, 183, 0 | 45°, 100%, 48% | Dark highlight |
| Palm-dark | `#45B98A` | 69, 185, 138 | 156°, 46%, 50% | Dark success |
| Error-dark | `#F97066` | 249, 112, 102 | 4°, 92%, 69% | Dark errors |
| Ink | `#15110E` | 21, 17, 14 | 26°, 20%, 7% | Text on Ember-400 / Saffron |
| Indigo | `#2D2A86` | 45, 42, 134 | 242°, 52%, 35% | Brand indigo (logo tile only in dark) |
| White | `#FFFFFF` | 255, 255, 255 | 0°, 0%, 100% | Reference only (do not use as dark text) |

### 8.3 Contrast (computed)

Ratios use the WCAG 2.x relative-luminance formula and are **truncated, not rounded**, to two decimals (so 4.499 never shows as a pass). Re-run with `python3 docs/brand/tools/contrast_check.py` after any colour change; `--json` gives machine-readable output.

**Summary**

- **Light mode:** every text pairing the system uses passes AA. Ink on Paper is 17.45:1 (AAA). White on Ember-600 is 5.19:1. Ink-600 on Sand is 5.48:1. Indigo on Paper is 10.92:1.
- **Fails, by design restricted:** Ember on Paper 3.38:1 and on White 3.63:1 (large text only); Ember on Sand 2.97:1 (decorative only); Saffron on Paper 1.67:1 (never text); Border on Paper 1.28:1 (decorative).
- **Dark mode:** Cream on Night is 16.91:1. Cream-muted is at least 7.34:1 on every dark surface. Ember-400 on Night is 6.05:1. Ink on Ember-400 is 5.89:1. Indigo-tint on Night is 6.52:1. Palm-dark is 7.86:1 and Error-dark 6.92:1. Brand Indigo `#2D2A86` must not be used as text or UI on dark (1.64:1).

#### Light mode: contrast pairs

| Foreground | Background | Ratio | AA normal (4.5) | AA large / UI (3.0) | AAA (7.0) | Verdict | Intended use |
|---|---|---|---|---|---|---|---|
| Ink `#15110E` | Paper `#FBF6EE` | **17.45:1** | yes | yes | yes | AAA all text | Body text |
| Ink `#15110E` | Sand `#F1E7D8` | **15.34:1** | yes | yes | yes | AAA all text | Text on muted surface |
| Ink `#15110E` | White `#FFFFFF` | **18.77:1** | yes | yes | yes | AAA all text | Text on raised card |
| Ink-600 `#655A50` | Paper `#FBF6EE` | **6.23:1** | yes | yes | **no** | AA all text | Secondary text |
| Ink-600 `#655A50` | Sand `#F1E7D8` | **5.48:1** | yes | yes | **no** | AA all text | Secondary text on muted surface |
| Ink-600 `#655A50` | White `#FFFFFF` | **6.70:1** | yes | yes | **no** | AA all text | Secondary text on card |
| Indigo `#2D2A86` | Paper `#FBF6EE` | **10.92:1** | yes | yes | yes | AAA all text | Links, brand headings |
| Indigo `#2D2A86` | Sand `#F1E7D8` | **9.60:1** | yes | yes | yes | AAA all text | Links on muted surface |
| White `#FFFFFF` | Indigo `#2D2A86` | **11.75:1** | yes | yes | yes | AAA all text | Text on Indigo panels |
| Paper `#FBF6EE` | Indigo `#2D2A86` | **10.92:1** | yes | yes | yes | AAA all text | Paper text on Indigo |
| Saffron `#F5B700` | Indigo `#2D2A86` | **6.52:1** | yes | yes | **no** | AA all text | Saffron highlight on Indigo |
| Ember `#E8552E` | Paper `#FBF6EE` | **3.38:1** | **no** | yes | **no** | AA large text only (>=24px or >=18.66px bold) | Ember headline word |
| Ember `#E8552E` | White `#FFFFFF` | **3.63:1** | **no** | yes | **no** | AA large text only (>=24px or >=18.66px bold) | Ember on white |
| Ember `#E8552E` | Sand `#F1E7D8` | **2.97:1** | **no** | **no** | **no** | FAIL (decorative only) | Ember on Sand |
| White `#FFFFFF` | Ember `#E8552E` | **3.63:1** | **no** | yes | **no** | AA large text only (>=24px or >=18.66px bold) | White text on Ember fill |
| Ember-600 `#C2401C` | Paper `#FBF6EE` | **4.82:1** | yes | yes | **no** | AA all text | Ember text/links |
| Ember-600 `#C2401C` | White `#FFFFFF` | **5.19:1** | yes | yes | **no** | AA all text | Ember text on card |
| White `#FFFFFF` | Ember-600 `#C2401C` | **5.19:1** | yes | yes | **no** | AA all text | Primary button label |
| Paper `#FBF6EE` | Ember-600 `#C2401C` | **4.82:1** | yes | yes | **no** | AA all text | Primary button label (Paper) |
| Ink `#15110E` | Saffron `#F5B700` | **10.42:1** | yes | yes | yes | AAA all text | Badge: Ink on Saffron |
| Saffron `#F5B700` | Paper `#FBF6EE` | **1.67:1** | **no** | **no** | **no** | FAIL (decorative only) | Saffron text on Paper |
| Saffron `#F5B700` | Ink `#15110E` | **10.42:1** | yes | yes | yes | AAA all text | Saffron on Ink |
| Palm `#1D7A5A` | Paper `#FBF6EE` | **4.89:1** | yes | yes | **no** | AA all text | Success text |
| White `#FFFFFF` | Palm `#1D7A5A` | **5.27:1** | yes | yes | **no** | AA all text | Success badge label |
| Error `#B42318` | Paper `#FBF6EE` | **6.11:1** | yes | yes | **no** | AA all text | Error text |
| Error `#B42318` | White `#FFFFFF` | **6.57:1** | yes | yes | **no** | AA all text | Error text in input |
| White `#FFFFFF` | Error `#B42318` | **6.57:1** | yes | yes | **no** | AA all text | Destructive button label |
| Clay `#B5532F` | Paper `#FBF6EE` | **4.60:1** | yes | yes | **no** | AA all text | Clay tag text |
| Stone `#8C7D6D` | Paper `#FBF6EE` | **3.70:1** | n/a (UI) | yes | n/a (UI) | PASS 3:1 | Input/checkbox border |
| Stone `#8C7D6D` | White `#FFFFFF` | **3.98:1** | n/a (UI) | yes | n/a (UI) | PASS 3:1 | Input border on card |
| Border `#E6DACA` | Paper `#FBF6EE` | **1.28:1** | n/a (UI) | **no** | n/a (UI) | FAIL 3:1 (decorative only) | Decorative card outline |
| Indigo `#2D2A86` | Paper `#FBF6EE` | **10.92:1** | n/a (UI) | yes | n/a (UI) | PASS 3:1 | Focus ring |
| Ember-600 `#C2401C` | Paper `#FBF6EE` | **4.82:1** | n/a (UI) | yes | n/a (UI) | PASS 3:1 | Primary button shape vs page |
| Ember-400 `#F0643A` | Indigo `#2D2A86` | **3.68:1** | n/a (UI) | yes | n/a (UI) | PASS 3:1 | Logo: arch on tile |
| Ember `#E8552E` | Indigo `#2D2A86` | **3.22:1** | n/a (UI) | yes | n/a (UI) | PASS 3:1 | Ember (#E8552E) on Indigo |
| Saffron `#F5B700` | Indigo `#2D2A86` | **6.52:1** | n/a (UI) | yes | n/a (UI) | PASS 3:1 | Logo: dot on tile |
| Indigo `#2D2A86` | Paper `#FBF6EE` | **10.92:1** | n/a (UI) | yes | n/a (UI) | PASS 3:1 | Logo tile vs Paper |

#### Dark mode: contrast pairs

| Foreground | Background | Ratio | AA normal (4.5) | AA large / UI (3.0) | AAA (7.0) | Verdict | Intended use |
|---|---|---|---|---|---|---|---|
| Cream `#F6EFE6` | Night `#0F0D14` | **16.91:1** | yes | yes | yes | AAA all text | Body text |
| Cream `#F6EFE6` | Night-card `#1A1722` | **15.47:1** | yes | yes | yes | AAA all text | Text on card |
| Cream `#F6EFE6` | Night-raised `#242030` | **13.90:1** | yes | yes | yes | AAA all text | Text on sheet/menu |
| Cream-muted `#B9AFA3` | Night `#0F0D14` | **8.93:1** | yes | yes | yes | AAA all text | Secondary text |
| Cream-muted `#B9AFA3` | Night-card `#1A1722` | **8.17:1** | yes | yes | yes | AAA all text | Secondary text on card |
| Cream-muted `#B9AFA3` | Night-raised `#242030` | **7.34:1** | yes | yes | yes | AAA all text | Secondary text on sheet |
| Ember-400 `#F0643A` | Night `#0F0D14` | **6.05:1** | yes | yes | **no** | AA all text | Links / ember accents |
| Ember-400 `#F0643A` | Night-card `#1A1722` | **5.53:1** | yes | yes | **no** | AA all text | Links on card |
| Ink `#15110E` | Ember-400 `#F0643A` | **5.89:1** | yes | yes | **no** | AA all text | Primary button label (Ink) |
| White `#FFFFFF` | Ember-400 `#F0643A` | **3.18:1** | **no** | yes | **no** | AA large text only (>=24px or >=18.66px bold) | White on Ember-400 (avoid) |
| Indigo-tint `#8E8BF0` | Night `#0F0D14` | **6.52:1** | yes | yes | **no** | AA all text | Brand tint text/links |
| Indigo-tint `#8E8BF0` | Night-card `#1A1722` | **5.96:1** | yes | yes | **no** | AA all text | Brand tint on card |
| Saffron `#F5B700` | Night `#0F0D14` | **10.71:1** | yes | yes | yes | AAA all text | Highlight text |
| Ink `#15110E` | Saffron `#F5B700` | **10.42:1** | yes | yes | yes | AAA all text | Badge: Ink on Saffron |
| Palm-dark `#45B98A` | Night `#0F0D14` | **7.86:1** | yes | yes | yes | AAA all text | Success text |
| Palm-dark `#45B98A` | Night-card `#1A1722` | **7.19:1** | yes | yes | yes | AAA all text | Success text on card |
| Error-dark `#F97066` | Night `#0F0D14` | **6.92:1** | yes | yes | **no** | AA all text | Error text |
| Error-dark `#F97066` | Night-card `#1A1722` | **6.33:1** | yes | yes | **no** | AA all text | Error text on card |
| Indigo `#2D2A86` | Night `#0F0D14` | **1.64:1** | **no** | **no** | **no** | FAIL (decorative only) | Brand Indigo as text (avoid) |
| Night-stone `#756D82` | Night-card `#1A1722` | **3.58:1** | n/a (UI) | yes | n/a (UI) | PASS 3:1 | Input border on card |
| Night-stone `#756D82` | Night-raised `#242030` | **3.22:1** | n/a (UI) | yes | n/a (UI) | PASS 3:1 | Input border on sheet |
| Indigo-tint `#8E8BF0` | Night `#0F0D14` | **6.52:1** | n/a (UI) | yes | n/a (UI) | PASS 3:1 | Focus ring |
| Ember-400 `#F0643A` | Night `#0F0D14` | **6.05:1** | n/a (UI) | yes | n/a (UI) | PASS 3:1 | Primary button shape vs page |
| Indigo `#2D2A86` | Night `#0F0D14` | **1.64:1** | n/a (UI) | **no** | n/a (UI) | FAIL 3:1 (decorative only) | Logo tile vs Night bg |

### 8.4 Dark mode mapping

| Role | Light | Dark |
|---|---|---|
| Background | Paper `#FBF6EE` | Night `#0F0D14` |
| Card | White `#FFFFFF` | Night-card `#1A1722` |
| Elevated (sheets, menus) | White + shadow | Night-raised `#242030` |
| Text | Ink `#15110E` | Cream `#F6EFE6` |
| Secondary text | Ink-600 `#655A50` | Cream-muted `#B9AFA3` |
| Primary button | Ember-600 `#C2401C`, white label | Ember-400 `#F0643A`, **Ink label** |
| Brand / links / focus | Indigo `#2D2A86` | Indigo-tint `#8E8BF0` |
| Highlight | Saffron `#F5B700` | Saffron `#F5B700` |
| Success | Palm `#1D7A5A` | Palm-dark `#45B98A` |
| Error | Error `#B42318` | Error-dark `#F97066` |
| Control border | Stone `#8C7D6D` | Night-stone `#756D82` |

### 8.5 Implementation (CSS variables, shadcn/ui-style HSL channels)

```css
:root {
  --background: 37 62% 96%;        /* Paper  #FBF6EE */
  --foreground: 26 20% 7%;         /* Ink    #15110E */
  --card: 0 0% 100%;               /* White */
  --muted: 36 47% 90%;             /* Sand   #F1E7D8 */
  --muted-foreground: 29 12% 35%;  /* Ink-600 #655A50 */
  --primary: 13 75% 44%;           /* Ember-600 #C2401C */
  --primary-foreground: 0 0% 100%;
  --secondary: 242 52% 35%;        /* Indigo #2D2A86 */
  --secondary-foreground: 0 0% 100%;
  --accent: 45 100% 48%;           /* Saffron #F5B700 (backgrounds only) */
  --accent-foreground: 26 20% 7%;
  --destructive: 4 76% 40%;        /* Error #B42318 */
  --border: 34 36% 85%;            /* Border #E6DACA (decorative) */
  --input: 31 12% 49%;             /* Stone #8C7D6D (control borders, 3:1) */
  --ring: 242 52% 35%;             /* Indigo focus ring */
  --ember: 13 80% 55%;             /* #E8552E large/decorative only */
  --success: 159 62% 30%;          /* Palm #1D7A5A */
  --radius: 20px;
}
.dark {
  --background: 257 21% 6%;        /* Night #0F0D14 */
  --foreground: 34 47% 93%;        /* Cream #F6EFE6 */
  --card: 256 19% 11%;             /* #1A1722 */
  --muted: 255 20% 16%;            /* #242030 */
  --muted-foreground: 33 14% 68%;  /* #B9AFA3 */
  --primary: 14 86% 58%;           /* Ember-400 #F0643A */
  --primary-foreground: 26 20% 7%; /* Ink label */
  --secondary: 242 77% 74%;        /* Indigo-tint #8E8BF0 */
  --secondary-foreground: 257 21% 6%;
  --destructive: 4 92% 69%;        /* Error-dark #F97066 */
  --border: 255 20% 16%;
  --input: 263 9% 47%;             /* Night-stone #756D82 */
  --ring: 242 77% 74%;
  --success: 156 46% 50%;          /* Palm-dark #45B98A */
}
```

HSL values are rounded; where exact colour matters (logo, print), use the HEX values.

---

## 9. Typography

### 9.1 Families

| Role | Family | Weights | Licence | Source |
|---|---|---|---|---|
| Display: headlines, wordmark, big numbers | **Bricolage Grotesque** (variable: opsz, wdth, wght) | 700, 800 | SIL OFL 1.1 | Google Fonts; copyright "The Bricolage Grotesque Project Authors" |
| UI and body | **Instrument Sans** (variable: wdth, wght) | 400, 500, 600 | SIL OFL 1.1 | Google Fonts; "The Instrument Sans Project Authors" |
| Editorial accent | **Instrument Serif** Italic | 400 | SIL OFL 1.1 | Google Fonts; "The Instrument Serif Project Authors" |
| Fallback for user content (see §9.4) | **Noto Sans** (+ Noto Sans Ethiopic / Arabic / Tifinagh when needed) | 400, 600 | SIL OFL 1.1 | Google Fonts |

The licences were checked against the `OFL.txt` files in the `google/fonts` repository on 2026-12-11. The OFL allows commercial use, embedding and bundling in the app. Fonts may not be sold on their own, and modified versions may not use the Reserved Font Names (see `asset-register.md`).

### 9.2 Type scale

| Token | Family / weight | Desktop size / line height | Mobile | Tracking | Use |
|---|---|---|---|---|---|
| `display-xl` | Bricolage 800 | 72 / 72 | 48 / 50 | −0.035em | Landing hero only |
| `display-l` | Bricolage 800 | 56 / 58 | 40 / 42 | −0.03em | Section openers, campaign |
| `h1` | Bricolage 800 | 40 / 44 | 32 / 36 | −0.02em | Page titles |
| `h2` | Bricolage 700 | 32 / 36 | 26 / 30 | −0.02em | Section titles |
| `h3` | Bricolage 700 | 24 / 30 | 21 / 26 | −0.01em | Card titles (events, communities) |
| `title` | Instrument Sans 600 | 18 / 26 | 17 / 24 | 0 | List titles, names |
| `body-l` | Instrument Sans 400 | 18 / 28 | 17 / 26 | 0 | Long reading, onboarding |
| `body` | Instrument Sans 400 | 16 / 24 | 16 / 24 | 0 | Default UI and posts |
| `small` | Instrument Sans 400/500 | 14 / 20 | 14 / 20 | 0 | Meta, timestamps, helper text |
| `caption` | Instrument Sans 500 | 12 / 16 | 12 / 16 | +0.01em | Smallest allowed size |
| `overline` | Instrument Sans 600, uppercase | 12 / 16 | 11 / 14 | +0.12em | Labels, section tags (short words only) |
| `accent` | Instrument Serif Italic 400 | 1.05 × surrounding size | same | 0 | **One** emphasised word per headline |

### 9.3 Rules

- **One accent word per headline**, in Instrument Serif italic, optionally in Ember (only at display sizes, where Ember counts as large text). Never set whole sentences or UI labels in the serif.
- Body text never goes below 16 px for posts and chat; the absolute floor is 12 px (`caption`).
- Line length 45–75 characters for reading text.
- Use `font-variant-numeric: tabular-nums` for times, prices and counts where the font supports it.
- German: set `lang="de"` and `hyphens: auto` so long compounds ("Veranstaltungsankündigung") break. Avoid all-caps for German words longer than about 12 letters.
- Android: use `sp` units so the system font scale works. Web: use `rem`. Layouts must survive 200% text size.
- Fallback stacks: `"Bricolage Grotesque", ui-sans-serif, system-ui, "Segoe UI", Roboto, Arial, sans-serif` · `"Instrument Sans", "Noto Sans", ui-sans-serif, system-ui, sans-serif` · `"Instrument Serif", Georgia, serif`.

### 9.4 Language coverage: an important finding

The brand fonts were checked glyph by glyph (fontTools, Google Fonts files, 2026-12-11). They cover English, German, French, Spanish, Portuguese, Italian, Dutch, Polish and Turkish, **but not the African Latin letters our members' names use**:

| Letters (examples) | Used in | Bricolage Grotesque | Instrument Sans / Serif | Noto Sans |
|---|---|---|---|---|
| ẹ ọ (dot below) | Yoruba | yes | **no** | yes |
| ṣ Ṣ | Yoruba | **no** | **no** | yes |
| ɛ ɔ Ɛ Ɔ | Akan/Twi, Ewe, Lingala, Bambara, … | **no** | **no** | yes |
| ŋ Ŋ | Wolof, Ewe, … | yes | yes | yes |
| ɓ ɗ ƙ ƴ | Hausa, Fula | **no** | **no** | yes |
| ị ụ ṅ | Igbo | partly (ṅ missing) | **no** | yes |
| ɖ ʋ ƒ | Ewe | **no** | **no** | yes |
| Ge'ez, Arabic, Tifinagh scripts | Amharic/Tigrinya, Arabic, Tamazight | **no** | **no** | via Noto Sans Ethiopic / Arabic / Tifinagh |

**Rule:** every text style that can show user content (names, posts, chat, community and event titles) must use a fallback stack with **Noto Sans** right after the brand font, plus the Noto script families loaded by `unicode-range`. The browser then fills missing glyphs from Noto. A name like "Ɔdo" or "Adébáyọ̀" must never render as boxes (tofu). Test this before launch (add it to QA).

---

## 10. Shape language

The arch is the signature shape: a doorway.

| Token | Value | Use |
|---|---|---|
| `radius-arch` | `999px 999px 24px 24px` | Hero art, media masks, empty-state art, splash art, event covers without an image |
| `radius-arch-sm` | `999px 999px 10px 10px` | Avatars (people and communities), date badges |
| `radius-card` | `20px` | Cards, dialogs |
| `radius-sheet` | `28px 28px 0 0` | Bottom sheets |
| `radius-input` | `14px` | Text inputs, selects |
| `radius-pill` | `999px` | Buttons, chips, tabs, the composer |

- Buttons stay **pills**, not arches. The arch is for things you look *through* (media, avatars, art), not things you press.
- Don't arch dense list items or text containers.
- Elevation is soft and warm: `0 18px 40px -28px rgba(45, 42, 134, .35)` for cards; no hard black shadows, no neon glow.
- Chat bubbles: incoming Sand with radius 20/20/20/6; outgoing Indigo with radius 20/20/6/20.

---

## 11. Iconography

- **Library:** lucide (ISC licence; some icons derive from Feather, MIT). One set only; don't mix with filled or other libraries.
- **Grid:** 24 × 24, 2 px stroke, round caps and joins. Sizes: 16 (inline meta, stroke 2), 20 (buttons), 24 (navigation). Colour is always `currentColor`.
- **Custom icons** (e.g. a Hodi request icon) are drawn on the lucide grid with the same stroke. Start from lucide `door-open` for the request and accept states.
- **Labels:** icon-only buttons need an accessible name (`aria-label` / `contentDescription`). Bottom navigation shows text labels.
- **Reactions** (`love`, `fire`, `laugh`, `clap`, `pray`, `wow` in the schema): lucide where it exists (heart, flame, laugh); clap, folded hands and wow are drawn in the same style. Each has a text label for screen readers ("Love", "Fire", "Laugh", "Clap", "Thanks / pray", "Wow").
- **No flags** as icons for languages or countries. Use names.

---

## 12. Patterns

**Adire-inspired dot-and-line pattern: abstract and low-contrast.**

Adire is the Yoruba craft of indigo resist-dyed cloth. Our pattern borrows only its *principle*, hand-placed dots and lines in indigo, and not its named motifs. It is built from three CSS layers: a dot grid, faint horizontal lines, and concentric arcs that radiate from the door.

```css
.pattern-indigo {               /* on Indigo surfaces */
  background-color: #2D2A86;
  background-image:
    radial-gradient(circle, rgba(251,246,238,.20) 1.6px, transparent 2.1px),
    linear-gradient(rgba(251,246,238,.07) 1px, transparent 1px);
  background-size: 16px 16px, 100% 32px;
}
.pattern-paper {                /* on Paper surfaces */
  background-image: radial-gradient(circle, rgba(45,42,134,.10) 1.4px, transparent 1.9px);
  background-size: 18px 18px;
}
.pattern-arcs { background-image: repeating-radial-gradient(circle at 50% 115%,
  transparent 0 22px, rgba(251,246,238,.10) 22px 23.5px); }
```

**Rules**

- Low contrast: at most 12% opacity on Paper, at most 20% on Indigo. **Never behind body text.**
- Use it only for empty states, headers, splash and marketing backgrounds, and event covers without an image.
- Never reproduce identifiable named adire motifs or any other specific textile (kente, wax print, bògòlanfini, kitenge, ndop and so on).
- The pattern is part of the community-testing gate (G5).

**Why no flags, maps of Africa, safari or "tribal" motifs**

1. **They erase difference.** A map of the continent says "Africa is one place". The communities we serve trace their roots to 54 African countries, the Caribbean and Europe itself.
2. **They pick sides.** Any flag or national textile favours some members over others, and pan-African colour triads carry political meaning.
3. **They are clichés from outside.** Safari, savanna and "tribal" imagery is how tourism and colonial media pictured Africa; it is not how people living in Hamburg or Lyon picture themselves.
4. **Appropriation risk.** Many textiles and symbols have specific meanings and owners (kente's named patterns, adinkra symbols). A German-operated brand using them as decoration invites justified criticism.
5. **Legibility.** Busy motifs compete with user content and hurt accessibility (see Direction C in `design-directions.html`).

---

## 13. Photography and illustration

**Photography**

- **No stock photos of people posing as users.** No stock models, no "diverse friends laughing at a laptop", and no AI-generated people in any brand or store asset. They mislead (there are no users yet) and they flatten real communities.
- **Real community photography only, with releases.** Every identifiable person needs a written model release plus GDPR-compliant consent covering the specific uses (web, app store, social, paid ads) and how consent can be withdrawn. No minors in marketing.
- **Event photography needs consent.** Announce photography in the event description and at the door; offer a visible no-photo option (e.g. a sticker or lanyard colour); never photograph people who opt out; honour takedown requests promptly; don't photograph worship or faith gatherings without the organiser's and participants' explicit agreement.
- **Diverse because it is real.** Show the range of the community (regions, ages, bodies, abilities, faiths, allies) through real people who agreed, not through casting quotas. No exoticising: no costume shoots, no "traditional dress" unless that is what people actually chose to wear to that event.
- **Style:** natural light, documentary, warm but true skin tones (never lighten or "even out" skin), real European city settings. Crop with the arch mask (`radius-arch`) where an image is a hero.
- **Until releases exist,** use the illustration system and product UI only, as in `design-directions.html` and the Play feature graphic.
- **Alt text** is required for every brand image.

**Illustration**

- Abstract and geometric, built from the brand shapes: the arch, the dot, lines and the dot pattern.
- No human figures at launch. If people are added later, use a style co-created with community illustrators, avoid caricature, and get community review (gate G5).

---

## 14. Motion

**Signature: the door opening.** Content is revealed through an arch, as if a door opens for you.

| Pattern | Spec |
|---|---|
| Door-opening reveal (cards, images, sheets) | `clip-path` from a small arch at the bottom centre to the full shape; 240–320 ms; `cubic-bezier(.2,.8,.2,1)` |
| Karibu accepted | The saffron dot passes through the arch while the request card turns into a chat; 400 ms total, played once |
| Micro-interactions (buttons, toggles, reactions) | Spring, 150–250 ms, low overshoot; reactions scale 1 → 1.15 → 1 |
| Page transitions | Fade + 8 px rise, 200 ms |

**Rules**

- Durations 150–300 ms (400 ms maximum for the Karibu moment). Nothing loops forever except loading indicators.
- **No flashing**: never more than 3 flashes per second (WCAG 2.3.1). No neon pulses.
- **Reduced motion is respected everywhere.** With `prefers-reduced-motion: reduce` (web) or "Remove animations" (Android), replace reveals with ≤ 100 ms opacity fades and turn off parallax, auto-playing video and the hero's three.js animation (show a still frame).

```css
@media (prefers-reduced-motion: reduce) {
  *, *::before, *::after {
    animation-duration: 1ms !important;
    animation-iteration-count: 1 !important;
    transition-duration: 1ms !important;
    scroll-behavior: auto !important;
  }
}
```

---

## 15. Accessibility rules

Target: **WCAG 2.2 Level AA** on web and Android. This includes WCAG 2.1 AA, the build target set in `docs/legal/compliance-assessment.md` §6.8 (BFSG / European Accessibility Act, EN 301 549).

1. **Colour:** use only token pairs that pass in §8.3. Ember `#E8552E` is for large text and decoration only. Saffron is never text on light backgrounds. Status is never shown by colour alone.
2. **Focus:** always visible. 3 px Indigo ring (Indigo-tint in dark mode) with a 3 px offset; never `outline: none` without a replacement. Focused elements must not be hidden behind sticky bars (SC 2.4.11).
3. **Targets:** at least 48 × 48 dp on Android and 44 × 44 px on web for primary controls (WCAG 2.2 minimum: 24 × 24 px).
4. **Text:** minimum 12 px; posts and chat 16 px; supports 200% zoom and Android font scaling without loss of content.
5. **Non-text contrast:** control borders use Stone `#8C7D6D` / Night-stone `#756D82` (≥ 3:1).
6. **Screen readers:** every icon button has a name; reactions, read receipts and typing indicators are announced in words; images need alt text (prompt users for it on upload).
7. **Forms and errors:** label every field; errors are described in text next to the field and announced; never rely on placeholder text as a label.
8. **Motion:** follow §14, including reduced motion.
9. **Language:** set `lang` correctly (`en`, `de`) so screen readers pronounce text properly; mark Swahili words with `lang="sw"` where practical.
10. **Dark mode parity:** every screen is checked in both themes.
11. **No time pressure:** message requests, appeals and consent dialogs have no short timeouts.
12. **Test** with TalkBack, keyboard-only navigation, 200% zoom and a colour-vision simulator before each release.

---

## 16. App icon and splash specifications

### 16.1 Icons

| Asset | Spec | Source / file |
|---|---|---|
| Android adaptive icon | 108 × 108 dp foreground + background layers; 72 dp visible; 66 dp safe circle | Foreground `hodi-mark-foreground.svg` → VectorDrawable; background Indigo `#2D2A86`; monochrome layer: open item (§6.5) |
| Android legacy launcher (pre-API 26 fallback; minSdk is 26, so optional) | mdpi 48, hdpi 72, xhdpi 96, xxhdpi 144, xxxhdpi 192 px | Render from `hodi-mark.svg` |
| Google Play store icon | 512 × 512 px, 32-bit PNG, **full square**: Google Play applies its own rounded mask, so do not pre-round the corners; no drop shadow | `assets/icon-512-fullbleed.png` |
| PWA manifest icons | 192 and 512 px, `"purpose": "any"` | `assets/icon-192.png`, `assets/icon-512.png` (rounded tile, transparent corners) |
| PWA maskable icon | 512 px, full bleed; content within the central 80% circle (the mark's outermost point is at 76% of the radius) | `assets/icon-512-fullbleed.png` |
| Favicon | 48 px PNG plus SVG favicon; 16 px rendering is the absolute minimum (§6.2) | `assets/icon-48.png`, `hodi-mark.svg` |
| iOS (if ever built) | 1024 × 1024 px, opaque, no transparency | Render the full-bleed variant at 1024 px |

### 16.2 Splash

- **Android 12+ SplashScreen API** (Capacitor uses it on Android 12+): window background **Paper `#FBF6EE`** (light) / **Night `#0F0D14`** (dark); icon = the adaptive icon (Indigo tile with arch and dot). With an icon background, the icon is 240 × 240 dp and must fit in a 160 dp circle; without one, 288 dp in a 192 dp circle.
- **No text, tagline or Butterweiche logo on the splash.** Keep it as short as possible (hide as soon as the first screen is ready). If the icon is animated, use the door-opening reveal, at most 1000 ms, and none under reduced motion.
- **Capacitor config (recommendation):** `SplashScreen.backgroundColor = "#FBF6EE"`, `launchAutoHide = true`, no spinner.
- **PWA manifest:** `background_color: "#FBF6EE"`, `theme_color: "#FBF6EE"` (light) or `"#0F0D14"` via a dark-mode meta tag.

### 16.3 Store graphics

- **Feature graphic:** 1024 × 500 px, 24-bit PNG without alpha (`assets/play-feature-graphic.png`, rendered from `tools/play-feature-graphic.html`). It contains the lockup, the tagline and the doorway illustration with a "Hodi!" / "Karibu!" exchange. It has no people, statistics or awards, and keeps a 40 px margin.
- **Screenshots:** real product UI. Demo content must be fictional and clearly marked as demo or sample (as the seed data does). No fake ratings, user counts or press quotes.

---

## 17. Social media templates

Templates are to be built in Figma, Canva or HTML from the specs below (open item). They are not produced yet.

| Format | Size | Safe area |
|---|---|---|
| Feed square | 1080 × 1080 | 64 px margin |
| Feed portrait | 1080 × 1350 | 64 px margin |
| Story / Reel / TikTok | 1080 × 1920 | Keep text out of the top ~14% and the bottom ~20% (platform UI) |
| Link card (X, LinkedIn, Open Graph) | 1200 × 630 | 48 px margin; readable at 50% size |
| Profile picture | Use the mark only | Platforms crop to a circle: the mark sits on full-bleed Indigo |

**Template families**

1. **Event announcement:** arch-masked cover (pattern or a released photo), date badge, title in Bricolage, one line of detail, the city. Include "Sponsored" or "Paid partnership" wherever money or benefits are involved.
2. **City launch:** "Karibu, [City]." with the arch on Paper. Use real launch dates only.
3. **Community spotlight:** only with the community admins' written consent; no member photos without releases; never for hidden or faith communities unless they ask for it.
4. **Safety and privacy tips:** Indigo background, plain language, one tip per post.
5. **Word of welcome:** a welcome word from a diaspora language, with meaning and pronunciation, validated by a native speaker before posting (§1.3).

**Rules:** alt text on every image; captions on every video; no engagement bait, fake countdowns or invented numbers; follow the voice rules in §4; handles: none secured yet (see `naming-study.md` §7 and §12; the planned fallback is `@sayhodi`).

---

## 18. Governance and open items

| # | Open item | Owner |
|---|---|---|
| O1 | Community-testing gate G1–G5 (§1.5) | Owner |
| O2 | Trademark search and filing for HODI (word, then logo) before public announcement (`naming-study.md` §10) | Owner + trademark attorney |
| O3 | Supply the original Butterweiche Media logo file for `/brand/butterweiche-media-logo.svg` | Owner |
| O4 | Outlined wordmark SVG and horizontal lockup files | Design |
| O5 | Small-size (16 px) master of the mark; Android monochrome icon layer | Design |
| O6 | Optional: re-centre the adaptive foreground (`translate(43.2 43.2) scale(0.675)`) | Design |
| O7 | Noto Sans fallback for African Latin and other scripts, plus a QA test with real names | Engineering |
| O8 | Social templates (§17) | Design |
| O9 | Spelling decision: "Organisers" vs "Organizers" | Owner |
| O10 | Release and consent forms for photography (model release + GDPR consent), reviewed by a lawyer | Owner + counsel |

Changes to colours, logo or type go through this document. Update `tools/contrast_check.py` first, re-run it, paste the new tables, re-render with `node docs/brand/tools/render.js`, and record new assets in `asset-register.md`.
