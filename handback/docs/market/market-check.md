# Market check: "Handback" (working title)

Observed on 2026-12-15 (UTC 06:42 to 06:56). Google Play storefronts checked: **DE** (`hl=de&gl=DE`), **US** (`hl=en&gl=US`) and **FR** (`hl=fr&gl=FR`).
Raw evidence is in `handback/evidence/market/`. It contains every URL, its HTTP status and timestamp (`fetch-log.tsv`), the parsed search cards, listing extracts and HTML header snippets.

**How to read this**
- Pages were fetched logged out with curl and a desktop user agent. Play results can differ by device, account, language and time.
- All 33 search pages and all 61 detail pages returned HTTP 200: 60 candidate listings plus 1 page fetched only to check price markup. None failed.
- "Downloads" is the install band Play shows. It measures **reach, not sales**. Nothing here says or implies how many paid sales any app has.
- Ratings are copied exactly as Play showed them in each storefront. The same app can show a different average in DE, US and FR with the same review count. For example, Photo Notes Plus shows 3,1 / 4.4 / 4,0 from 464 reviews.
- Feature statements come from the listings themselves. They are the developers' claims. I did not install or test any app, and I did not read or invent any reviews.

## 1. Searches run

| Market | Queries (localized) |
|---|---|
| DE | Vorher Nachher Foto · Raum Inventar · Inventar Fotos · Inventar Checkliste Foto · Umzug Inventar · Foto beschriften Checkliste · Event Aufbau Checkliste · Übergabeprotokoll · Raumübergabe Checkliste · Möbel zurückstellen · property inspection · room inventory · before after photo |
| US | before after photo · room inventory · inventory checklist photo · move inventory · photo annotation checklist · event setup checklist · property inspection · venue walkthrough checklist · furniture placement photo · put things back where they were |
| FR | photo avant après · inventaire pièce · inventaire photo · inventaire déménagement · annotation photo checklist · checklist installation événement · état des lieux · property inspection · remise en place mobilier · plan de salle photo |

**What the top results were**
- **Before/after queries** return photo editors and side-by-side comparison makers aimed at fitness, beauty or renovation.
- **Inventory queries** return home-inventory, stock and moving-box apps.
- **"Property inspection", "Übergabeprotokoll" and "état des lieux"** return tenancy and handover protocol apps aimed at evidence or deposit disputes.
- **Event-setup queries in all three markets** return party and wedding planners and to-do apps. None of them is about restoring a room.
- **"Venue", "furniture placement" and "remise en place" queries** return wedding planners and AI interior-design apps.

**No listing in the result pages I reviewed targets restoring a temporary or borrowed space to its setup state.** I reviewed the top 12 cards per query, and the full card list for the key queries. This is an absence-in-sample finding, not proof that no such app exists.

## 2. Free workaround

| Field | Google Keep, used with the phone's own camera/gallery |
|---|---|
| Package | `com.google.android.keep` |
| URL | https://play.google.com/store/apps/details?id=com.google.android.keep&hl=de&gl=DE (also checked with `hl=en&gl=US` and `hl=fr&gl=FR`) |
| Storefronts | DE "Google Keep – Notizen & Listen"; US "Google Keep - Notes and lists"; FR "Google Keep – Notes et listes" |
| Price model shown | Free. The listing shows no "Contains ads" or "In-app purchases" flag. |
| Downloads shown | DE 1 Mrd.+; US 1B+; FR 1 Md+ |
| Rating shown | DE 4,5 (2,7 Mio. Rezensionen); US 4.7 (2.7M reviews); FR 4,6 (2,7 M avis) |
| Updated | 14.12.2026 / Dec 14, 2026 |
| Listing claims | "Notizen, Listen und Fotos hinzufügen" (add notes, lists and photos); "sharing your Keep notes with others and collaborating"; "Everything syncs across all of your devices" |
| Why it matters | It ranked #5 for the US query "put things back where they were". It is the default way people already do this: take photos, then write a checklist note and share it. |

## 3. Direct alternatives (records)

All five were checked in DE, US and FR. Price and IAP details come from the listing. Where a description states actual prices, the table quotes them.

| App (package) | URL (DE storefront; US/FR = same id, other hl/gl) | Price model as shown | Downloads | Rating as shown | Updated |
|---|---|---|---|---|---|
| **SnagID – Snagging & Inspection** (`com.appculus.android.apps.snag.snaglist.snagid`) | https://play.google.com/store/apps/details?id=com.appculus.android.apps.snag.snaglist.snagid&hl=de&gl=DE | **Paid upfront**: DE 5,49 € ("Für 5,49 € kaufen"), US $4.99, FR 5,99 €. No ads or IAP flag. The description says "No Subscriptions: One-time download". | 10.000+ / 10K+ / 10 k+ | DE 3,8 (175); US 3.7 (175); FR none shown | 27.09.2025 |
| Sibling app: **SnagBricks** (`com.snagbricks`) | https://play.google.com/store/apps/details?id=com.snagbricks&hl=de&gl=DE | Paid upfront: 5,49 € / $4.99 / 5,99 € | 10.000+ | DE 4,1 (1140); US 4.4 (1.14K); FR 4,6 (1,14 k) | 03.02.2026 |
| **Übergabe-App: WohnungsCheck** (`de.wohnungscheck.app`) | https://play.google.com/store/apps/details?id=de.wohnungscheck.app&hl=de&gl=DE | Free + "In-App-Käufe" in DE and FR. The US page shows no flag. The description offers "3 vollständige Protokolle" free and Premium "EINMALIG, KEIN ABO" (one-time, no subscription). | 100+ | DE 4,3 (6 Rezensionen); US/FR none shown | 25.11.2026 |
| **Property Inspection: Condition** (`com.boluga.condition`) | https://play.google.com/store/apps/details?id=com.boluga.condition&hl=de&gl=DE | Free + IAP. The description says Pro costs "£5.99 a month or £39.99 a year" and that free reports are "watermarked preview". | 5+ | none shown | 17.11.2026 |
| **UMZUGSKARTONS / MOVINGBOXES & Home Inventory** (`de.scalan.movingbox`) | https://play.google.com/store/apps/details?id=de.scalan.movingbox&hl=de&gl=DE | Free + "Enthält Werbung" (ads) + IAP | 10.000+ / 10K+ / 10 k+ | DE 4,4 (204); US 4.2 (204); FR none shown | 11.11.2026 |
| **Photo Checklist – Visual To Do** (`com.ototo.watasiha.photodo`) | https://play.google.com/store/apps/details?id=com.ototo.watasiha.photodo&hl=de&gl=DE | Free + ads. No IAP flag. | 1.000+ / 1K+ / 1 k+ | none shown | 14.11.2026 |

Also seen, and recorded in `play-listings-extract.json`:
- **Photo Notes Plus** (`com.lensoft.photonotes`): IAP, 100K+, PDF export claimed.
- **Room by Room: Home Inventory** (`com.vibesoftllc.roombyroom`): IAP, 1+. Claims "no server, no account and no subscription" and that one purchase unlocks unlimited items.
- **Property360** (`com.embedded_factory.property_360`): IAP, 5K+.
- **nockee – État des lieux** (`com.nockee.app`, FR): IAP, 4,9 (213), 10 k+. Says "5,99€" per report.
- **Then & Now Before After Camera** (`hu.rsc.photo.before.after`): ads, 1K+. Shows the old photo as a translucent "ghost" overlay to reshoot the same angle.
- **Photo Progress: Before – After** (`com.tuanfadbg.trackprogress.beforeafterimage`): ads + IAP, 100K+.

## 4. Feature gaps compared with Handback (based on listing claims only)

Legend: **claimed** = the listing says it · **partial** = something similar is claimed · **–** = not claimed on the listing (which is not proof the app lacks it).

| | Partial counts across several photos of one object | Destination per item | Blocked/missing tracking | Hand-off to a helper without the app | Offline | No account |
|---|---|---|---|---|---|---|
| Google Keep + camera | – | partial: free text only | – (checkboxes only) | partial: share/collaborate, recipient side not stated | – | – (sync across devices claimed) |
| SnagID / SnagBricks | – | partial: "locations like floors" record where an issue is, not where an item goes | partial: a status per snag | **claimed**: PDF/XLS reports | – | – (Data safety: "No data collected") |
| WohnungsCheck | – | – | partial: OK/Mangel per checkpoint; Einzug/Auszug "Mängel-Report" | **claimed**: PDF via E-Mail/WhatsApp | **claimed**: "offline nutzbar" | **claimed**: "ohne Account, ohne Cloud" |
| Condition (Boluga) | – | – | **claimed**: grades include "missing"; "then-and-now photograph pairs" | claimed for Pro only: free reports are watermarked | – (not explicit) | **claimed**: "Works without an account" |
| MOVINGBOXES | – (box "quantity" only) | **claimed**: "Helpers immediately know where everything belongs" (colour codes and labels per box/room) | – | **claimed**: PDF export, printed labels | – | – (Data safety: may share personal info with third parties) |
| Photo Checklist | – | – | – (checked/unchecked) | – | partial: "stored locally"; ads may need internet | – |

**Takeaways**
1. No listing claims **one object split across several photos with partial counts**. That is Handback's most distinctive feature, but it is also the hardest one to show in a screenshot.
2. The individual parts already exist, but in separate apps:
   - destination for helpers: moving-box apps
   - missing items and before/after: tenancy-inspection apps
   - photo markup and PDF hand-off: snagging apps
3. **Price anchors:**
   - Snagging apps sell as one-time paid apps at 5,49 € in DE.
   - WohnungsCheck and Room by Room use free plus a one-time unlock.
   - Condition is a subscription.
   - nockee charges per report.
   - Handback's €2.99 one-time price sits below the paid snagging apps. This is not evidence about willingness to pay.
4. **Framing risk:** the inspection listings sell evidence and dispute protection, for example "Streit um die Kaution?" and "every photograph carries its capture time". Handback explicitly is not that. Its store copy has to avoid that vocabulary or it will be compared with these apps.

## 5. The most important unresolved buyer objection

> **"Why pay €2.99 when my camera roll plus a Keep/notes checklist already does this, for free?"**

This is the default behaviour. Keep surfaced for "put things back where they were" and has 1B+ downloads. It already covers photos, a list and sharing.

**(a) Acceptance test AT-OBJ-1: a helper restores the room from the hand-off alone**
- **Setup:** a test room. The organiser sets up the plan in Handback with the phone in flight mode:
  - 3 overview photos and 6 numbered pins.
  - "Stühle ×12 → unter Fenster", with 8 chairs visible in photo 1 and 4 in photo 2, linked as one object.
  - 1 item marked *blocked* ("Beamer → Schrank – Schrank verschlossen").
  - 1 item marked *missing*.
- **Action:** the organiser exports the PDF and text summary. A helper who was not at setup gets only the printed PDF (A4, black and white). The helper has no app and no account.
- **Pass if all of these hold:**
  1. The whole flow completes with no network access and no sign-in prompt.
  2. The PDF lists each item **once**. Each entry shows the number, the total quantity, the per-photo split (8 + 4 = 12, not 20), the destination and the state.
  3. Blocked and missing items appear in their own section, with a reason.
  4. The pin numbers are readable on the printed photo crops.
  5. When the restored room is compared with the setup photos, there are 0 destination errors and 0 count errors, and the helper asks the organiser no more than 1 clarifying question.
- **Control (this is what answers the objection):** the same organiser prepares a "gallery + Keep checklist" hand-off with the same time budget, and an equivalent helper restores the same room from it. Record errors, questions and time for both. Claim an advantage in the store only if Handback beats the control.

**(b) An honest store screenshot concept**
- **Layout:** a split frame. On the left, "Galerie + Notiz": a real gallery photo of chairs plus a note that reads "Stühle zurück unters Fenster". On the right, the same photo in Handback with hand-placed numbered pins:
  - ① "Stühle 8 von 12 → unter Fenster · 4 auf Foto 2"
  - ② "Beamer → Schrank · blockiert: Schrank zu"
  - Bottom bar: "PDF für Helfer".
- **Caption:** "Fotos zeigen, wie es aussah. Handback sagt, was wohin gehört – und was noch fehlt." ("Photos show how it looked. Handback says what goes where, and what's still missing.")
- **Sub-line:** "Offline · ohne Konto · Helfer braucht nur das PDF" ("Offline · no account · the helper only needs the PDF").
- **Rules:**
  - Use real app captures only.
  - Don't use words like proof, Beweis, damage or "automatisch". Pins are placed by hand, so show a finger tap.
  - No rating or download badges.
  - No speed or "fewer mistakes" claim until AT-OBJ-1's control comparison has been run.

## 6. Query-intent map seed (real wording seen in listings; no search volumes)

| Market | Phrase seen | Where | Source |
|---|---|---|---|
| DE | "Vorher Nachher Foto" | title | https://play.google.com/store/apps/details?id=hu.rsc.photo.before.after&hl=de&gl=DE |
| DE | "Fotofortschritt:Vorher-Nachher" | title | https://play.google.com/store/apps/details?id=com.tuanfadbg.trackprogress.beforeafterimage&hl=de&gl=DE |
| DE | "Übergabeprotokoll" (several titles) | search cards | https://play.google.com/store/search?q=%C3%9Cbergabeprotokoll&c=apps&hl=de&gl=DE |
| DE | "RAUMWEISE CHECKLISTEN"; "VORHER-NACHHER-VERGLEICH"; "offline nutzbar" | description | https://play.google.com/store/apps/details?id=de.wohnungscheck.app&hl=de&gl=DE |
| DE | "Helfer erkennen sofort, wohin alles gehört" | description | https://play.google.com/store/apps/details?id=de.scalan.movingbox&hl=de&gl=DE |
| DE | "Hausinventar"; "SmartPacks: Inventar & Umzug"; "Umzugs-Checkliste & Planer" | search cards | https://play.google.com/store/search?q=Umzug%20Inventar&c=apps&hl=de&gl=DE |
| DE | "Fotonotizen Plus" | title | https://play.google.com/store/apps/details?id=com.lensoft.photonotes&hl=de&gl=DE |
| US | "Before & After: Photo Compare" | search card | https://play.google.com/store/search?q=before%20after%20photo&c=apps&hl=en&gl=US |
| US | "Room by Room: Home Inventory"; "organised by room" | title/description | https://play.google.com/store/apps/details?id=com.vibesoftllc.roombyroom&hl=en&gl=US |
| US | "visual checklist app"; "attach a photo to each item" | description | https://play.google.com/store/apps/details?id=com.ototo.watasiha.photodo&hl=en&gl=US |
| US | "Punch Lists, Snag Lists and Site Inspections" | description | https://play.google.com/store/apps/details?id=com.appculus.android.apps.snag.snaglist.snagid&hl=en&gl=US |
| US | "check-in and check-out reports"; "Then-and-now photograph pairs" | description | https://play.google.com/store/apps/details?id=com.boluga.condition&hl=en&gl=US |
| US | "Helpers immediately know where everything belongs" | description | https://play.google.com/store/apps/details?id=de.scalan.movingbox&hl=en&gl=US |
| US | "MoveManifest: Move Inventory"; "Rental Property Inspection" | search cards | https://play.google.com/store/search?q=move%20inventory&c=apps&hl=en&gl=US and https://play.google.com/store/search?q=property%20inspection&c=apps&hl=en&gl=US |
| FR | "Avant / Après - Photos"; "Photo Avant Après" | search cards | https://play.google.com/store/search?q=photo%20avant%20apr%C3%A8s&c=apps&hl=fr&gl=FR |
| FR | "État des lieux"; "pièce par pièce" | title/description | https://play.google.com/store/apps/details?id=com.nockee.app&hl=fr&gl=FR |
| FR | "Property360, État des lieux" | title | https://play.google.com/store/apps/details?id=com.embedded_factory.property_360&hl=fr&gl=FR |
| FR | "MOVINGBOXES & Inventaire"; "Inventaire de la maison" | search cards | https://play.google.com/store/search?q=inventaire%20d%C3%A9m%C3%A9nagement&c=apps&hl=fr&gl=FR |
| FR | "Audit de site"; "liste de pointage" | title/description | https://play.google.com/store/apps/details?id=com.appculus.android.apps.snag.snaglist.snagid&hl=fr&gl=FR |
| FR | "Photo Skitch : Annoter Photos" | search card | https://play.google.com/store/search?q=annotation%20photo%20checklist&c=apps&hl=fr&gl=FR |
| FR | "application de listes visuelles" | description | https://play.google.com/store/apps/details?id=com.ototo.watasiha.photodo&hl=fr&gl=FR |

**Gap in observed wording:** no listing I reviewed used phrases like "Raum zurückbauen", "Saal wiederherstellen", "restore venue" or "remise en état de la salle". Event wording ("Event Aufbau", "event setup", "installation événement") only appeared alongside planner and to-do apps.

## 7. Not done or limits
- No Apple App Store check, and no Spanish storefront.
- No install or hands-on testing of any app, and no review mining.
- Logged-out HTML only. Play may show other prices, flags or availability to signed-in users or on devices.
- The Data safety lines quoted are developer self-declarations.
