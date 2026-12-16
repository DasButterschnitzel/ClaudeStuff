# Name check: "Handback" (preliminary)

> **This is a preliminary search, not legal clearance.** It is a quick look for obvious conflicts in public sources on 2026-12-15 (UTC). It does not cover similarity across classes, unregistered rights, company names, other app stores or legal assessment. Before using any name commercially, a trademark professional should run a full clearance search.

Raw evidence is in `handback/evidence/market/`:
- `fetch-log.tsv` (every URL, status and timestamp)
- `play-name-search-top8.txt`
- `play-listings-extract.json`
- `play-html-header-snippets.txt`
- `tmview_handback_contains.json`
- `tmview_handback_fuzzy_top12.json`
- `euipo_esearch_results.json`
- `rdap_handback.*.json`

## Summary

| Area | Finding | Risk signal |
|---|---|---|
| Google Play | **Two apps are already titled exactly "Handback"**: one by Rad Soft (US, package returns between neighbours) and one by Caldera Notch Consortium (GB, an *offline register of physical items lent or borrowed and "handed back"*). The second is conceptually close to our product. | **High**: same name, same store, adjacent concept |
| Trademarks (US) | 3 pending US word-mark applications for **HANDBACK**, filed 2026, in classes **9**, **9+42** and **45**. All three were filed by the same individual applicant. Their status is "Filed". | **High** for US/software (classes 9/42) |
| Trademarks (FR) | 1 registered **figurative** HANDBACK mark (FR 4805097, KINESPORT SARL) in classes 41 and 44. | Low–medium (not software classes, but the same word) |
| Trademarks (EU/DE/UK/WIPO) | No HANDBACK mark found in EUIPO eSearch (0 hits). No EM/DE/GB/WO HANDBACK record appeared in TMview. **However, direct DPMA, UKIPO and WIPO Brand DB searches could not be completed.** | Not established |
| Domains | handback.com, handback.app and handback.de are all **registered** (RDAP 200). The Rad Soft app uses **handback.co** as its website and support domain. | Affiliation confusion with the Rad Soft service |

**Overall:** "Handback" carries a real confusion and affiliation risk on Google Play and in the US. I would keep it only as an internal working title and pick a store name from Section 6 or elsewhere, after a proper clearance search.

## 1. Google Play name searches

| URL | HTTP | Date (UTC) | Exact-name hits (rank) |
|---|---|---|---|
| https://play.google.com/store/search?q=Handback&c=apps&hl=de&gl=DE | 200 | 2026-12-15T06:45:18Z | none in 30 cards |
| https://play.google.com/store/search?q=Handback&c=apps&hl=en&gl=US | 200 | 2026-12-15T06:45:19Z | #1 `com.radsoftinc.handback` "Handback" (Rad Soft) |
| https://play.google.com/store/search?q=Handback&c=apps&hl=en_GB&gl=GB | 200 | 2026-12-15T06:45:20Z | #1 `com.khcrbxqkyyof.handbackhqiqkr` "Handback" (Caldera Notch Consortium) |
| https://play.google.com/store/search?q=Handback&c=apps&hl=fr&gl=FR | 200 | 2026-12-15T06:45:21Z | none in 29 cards |
| https://play.google.com/store/search?q=Hand%20back&c=apps&hl=de&gl=DE | 200 | 2026-12-15T06:45:22Z | none |
| https://play.google.com/store/search?q=Hand%20back&c=apps&hl=en&gl=US | 200 | 2026-12-15T06:45:24Z | #2 Rad Soft "Handback" |
| https://play.google.com/store/search?q=Hand%20back&c=apps&hl=en_GB&gl=GB | 200 | 2026-12-15T06:45:25Z | none |
| https://play.google.com/store/search?q=Hand%20back&c=apps&hl=fr&gl=FR | 200 | 2026-12-15T06:45:26Z | none |
| https://play.google.com/store/search?q=HandBack%20app&c=apps&hl=de&gl=DE | 200 | 2026-12-15T06:45:27Z | none |
| https://play.google.com/store/search?q=HandBack%20app&c=apps&hl=en&gl=US | 200 | 2026-12-15T06:45:28Z | #1 Rad Soft "Handback" |
| https://play.google.com/store/search?q=HandBack%20app&c=apps&hl=en_GB&gl=GB | 200 | 2026-12-15T06:45:29Z | #2 Caldera Notch "Handback" |
| https://play.google.com/store/search?q=HandBack%20app&c=apps&hl=fr&gl=FR | 200 | 2026-12-15T06:45:30Z | none |

Neither app appeared in the DE or FR result lists. However, both detail pages returned HTTP 200 for the DE, US, GB and FR parameters. **I could not verify, without signing in, whether either app can actually be installed in DE or FR.**

## 2. Existing "Handback" apps (listing data as shown)

| | `com.radsoftinc.handback` | `com.khcrbxqkyyof.handbackhqiqkr` |
|---|---|---|
| URL | https://play.google.com/store/apps/details?id=com.radsoftinc.handback&hl=en&gl=US | https://play.google.com/store/apps/details?id=com.khcrbxqkyyof.handbackhqiqkr&hl=en_GB&gl=GB |
| Developer shown | Rad Soft | Caldera Notch Consortium |
| Flags | In-app purchases | none shown |
| Downloads | 10+ | 0+ |
| Updated | Dec 14, 2026 | 9 Sept 2026 ("What's new: Open Beta!") |
| What it is (listing claim) | "Handback helps neighbors return those packages privately". Requires an account for recipients. Offers an optional one-time tip. | "Handback is a private offline register for physical things that move between people … mark it handed back" |
| Web | https://handback.co/ · support@handback.co | not shown |
| Detail fetch DE / US / GB / FR | 200 / 200 / 200 / 200 (2026-12-15T06:45:40–43Z) | 200 / 200 / 200 / 200 (2026-12-15T06:45:44–47Z) |

**Confusion and affiliation risk:**
- The Caldera Notch app covers the same idea (offline, physical items, returning them) under the same name.
- The Rad Soft app runs a branded web service (handback.co). It may be connected to the pending US HANDBACK applications, which include class 45. **That link is not verified**: the listing does not show the applicant's name.

## 3. Trademark registers

| Register | URL / method | HTTP | Date (UTC) | Result |
|---|---|---|---|---|
| **TMview** (covers EUIPO, DPMA, UKIPO, WIPO Madrid and many national offices) | POST `https://www.tmdn.org/tmview/api/search/results?translate=true`, body `{"criteria":"C","basicSearch":"handback"}` | 200 | 06:48:52Z | **4 records.** HANDBACK US 50092311, Filed 2026-09-05, class 45. HANDBACK US 50092321, Filed 2026-09-05, class 9. HANDBACK US 50161387, Filed 2026-10-14, classes 9, 42. HANDBACK FR 4805097, Registered 2022-01-21, classes 41, 44, figurative, KINESPORT SARL. |
| TMview | same, `"criteria":"F"` (fuzzy) | 200 | 06:48:55Z | 71 records. The same 4 HANDBACK records, then HANDPACK, HARDBACK, HANDBANK, HANBACK, ANDBACK, LANDBACK and similar. Nothing else spelled HANDBACK. |
| TMview | same, `"basicSearch":"hand back"` | 200 | 06:48:53Z | 278 records; only page 1 (100) was reviewed. Mostly BACKHAND variants. Two show the separated words: "HAND BACK" CN, classes 10/44. Expired: "HAND BACKUP" FR class 9, "hand it back please" GB. |
| TMview detail | GET `https://www.tmdn.org/tmview/api/trademark/detail/{ST13}` | **403** | ~06:49Z | **Failed.** The goods/services wording of the 4 HANDBACK records was not retrieved. |
| **EUIPO eSearch** | POST `https://euipo.europa.eu/copla/ctmsearch/json` (`MarkVerbalElementText` CONTAINS "handback") | 200 | 06:50:50Z | **0 EUTMs.** A control query for "hardback" returned 1, so the query works. "hand back" returned 0. |
| **WIPO Brand DB** | GET https://branddb.wipo.int/en/quicksearch | 200 | ~06:51Z | **Not completed.** The site served an ALTCHA captcha, which I did not bypass. The API host `api.branddb.wipo.int` was blocked by this session's network proxy. Madrid records are only partly covered through TMview. |
| **DPMA** DPMAregister | GET https://register.dpma.de/DPMAregister/marke/basis, then a read-only search POST to `…/marke/basis.kopf.form` with `marke=handback` and DE+EM+IR ticked | 200 | 06:51:33Z | **Not completed.** The POST redirected to `/DPMAregister/uebersicht` without a result list; the site probably needs a JS or session state. DE national records are only covered through TMview. |
| **UKIPO** | GET https://trademarks.ipo.gov.uk/ipo-tmtext | **403** | ~06:46Z | **Not completed.** UK records are only covered through TMview. |
| USPTO (TSDR) | not attempted | – | – | The US records above come from the TMview feed. Specifications were not read. |

What this means, in plain terms:
- The US filings in **class 9** (software) and **class 42** (SaaS/IT services) are the main obstacle to using "Handback" for an app in the US. They are still pending, and their specifications were not read.
- The French mark covers classes 41 (education/sport) and 44 (medical/health). It is figurative.

## 4. Domain RDAP (raw status only; 404 means "likely unregistered", 200 means registered)

| Domain | URL | HTTP | Date (UTC) | Raw fields |
|---|---|---|---|---|
| handback.com | https://rdap.verisign.com/com/v1/domain/handback.com | 200 | 06:46:10Z | registered 2025-04-30, expires 2027-04-30. Registrar GoDaddy.com, LLC. NS ns1/ns2.afternic.com. Afternic is a domain marketplace, so the domain is possibly for sale; not verified. |
| handback.app | https://pubapi.registry.google/rdap/domain/handback.app | 200 | 06:46:10Z | registered 2026-02-26, expires 2031-02-26. Registrar CloudFlare, Inc. |
| handback.de | https://rdap.denic.de/domain/handback.de | 200 | 06:46:11Z | status "active", last changed 2015-07-26 |
| handback.co | https://rdap.org/domain/handback.co | 404 | 06:55:28Z | **Inconclusive.** rdap.org answered 404, but the Rad Soft listing links https://handback.co/, so it is in use. |

## 5. What could not be checked
- WIPO Brand DB (captcha, and the API host was blocked).
- DPMAregister search (the form did not return results).
- UKIPO text search (403).
- TMview record details and goods/services wording (403).
- USPTO TSDR.
- The Apple App Store.
- Company registers.
- Common-law or unregistered use other than the Play listings above.
- Whether the two "Handback" apps can be installed in DE or FR.

## 6. Alternative working titles (options only; the same quick check was run)

Play checks were run on 2026-12-15 between 06:51:46 and 06:52:42 UTC. Each title was searched with `https://play.google.com/store/search?q=<title>&c=apps&hl=<de|en|en_GB|fr>&gl=<DE|US|GB|FR>` and all requests returned HTTP 200. Trademark checks used a TMview "contains" search; the domain checks used RDAP.

| Option | Play: exact-title app in DE/US/GB/FR? | TMview (contains) | RDAP .com / .app / .de |
|---|---|---|---|
| **Placeback** | none seen in DE/US/GB/FR | 0 records | 200 / **404** / **404** |
| **Roomback** | none seen; top results were "The Room" and "Backrooms" games | 0 records | 200 / 200 / **404** |
| **AsItWas** ("As It Was") | none seen; results were music apps | ASITWAS, US, class 16, Registered. "AS IT WAS", US, classes 9/41, Ended. The phrase search returned 10,424 hits and only page 1 was reviewed. | not checked |

Titles that were checked and **dropped** because an app with the same or a near-identical name already exists:
- **RoomReset**: 3 apps titled "Room Reset" in all 4 storefronts.
- **AsFound**: an existing app called "AsFound" by iQoora, `com.iqoora.asfound`, which is a condition-record app in the same space.
- **Restage**: two apps, "reSTAGE" and "ReStage".
- **Put back**: "Put It Back" (`app.putitback.repairlog`, paid) and "Put Back: Lazy Reminder". The query "PutBack" without a space was apparently auto-corrected by Play to "Outback".

These options are only quick-screened, the same way as "Handback". They need the same full clearance before use.

## 7. Second round and decision (2026-12-16)

**Decision: the store and app name is now "Placeback"** (applicationId `dev.tmp.placeback`, still temporary; the Kotlin code namespace stays `dev.tmp.handback`). This is a working decision to get away from the known "Handback" conflicts, **not legal clearance**.

Play searches (`hl=de&gl=DE`, `hl=en&gl=US`, all HTTP 200) and RDAP lookups, run with `evidence/market/names-2026-12-16/screen.py`:

| Candidate | Play: app with that title (DE/US) | RDAP .com / .app / .de | Verdict |
|---|---|---|---|
| **Placeback** | none | 200 / **404** / **404** | **chosen**: says what the app does (put things back in place), works as a coined word in every locale |
| Roomback | none | 200 / 200 / 404 | possible; less clear meaning |
| Putright | none | 200 / 404 / 404 | possible; "put right" is an English idiom, weaker outside English |
| Roomundo | none | 200 / 404 / 404 | possible; reads like "undo" |
| Sameplace, Backplace | none | 200 / 200 / 200 (Sameplace), 200 / 200 / 404 | generic |
| Lendback, Leftasfound | none | mostly free | describe lending / condition, not restoring |
| Reroom | "ReRoom AI - Interior Design" | all registered | dropped |
| Setright | "Set Right Automotives" | 200 / 200 / 404 | dropped (weak) |
| Tidyback | "Tidyback: Photo Cleaner" | — | dropped |
| Spotback | "Spotback: GPS Location Saver" | — | dropped |

Trademark registers on 2026-12-16: the TMview search API answered "Request Rejected" and the EUIPO eSearch endpoint returned an HTML page instead of JSON, so **no register was re-queried today**. The only register evidence for Placeback is the TMview "contains" search of 2026-12-15 (0 records, Section 6). DPMA, UKIPO, WIPO and USPTO were not searched. placeback.com is registered by someone else.

Before release: a professional clearance search for "Placeback" (EU, DE, US; classes 9 and 42), and a decision whether to register placeback.app / placeback.de.
