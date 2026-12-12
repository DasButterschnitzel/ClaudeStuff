# Market Research: Social Network for African & African-Diaspora Communities in Europe

Launch market: Germany. Architecture: pan-European. Operator: a small German media company.
Compiled: 2026-12-11. All web sources were accessed 2026-12.

---

## How to read this document

| Label | Meaning |
|---|---|
| **VERIFIED** (source) | The figure appears in the cited source. The text of the source was read in search-engine extracts. |
| **ESTIMATE** | Derived from verified figures. The method is shown. |
| **HYPOTHESIS** | An assumption or judgement that still needs validation, for example through user interviews, a pilot, or a data purchase. |
| **UNVERIFIED** | A figure or name seen only in a secondary source, or with an unclear year or definition. Do not quote it externally until it has been checked. |

**Research constraints in this session (important):**
1. Direct page fetching was blocked for most hosts, including `destatis.de` and `mediendienst-integration.de` (DNS failure in the sandbox). All figures come from search-engine extracts of the cited pages. Where an extract was ambiguous (missing column headers, unclear year), the figure is flagged.
2. `reddit.com` was not accessible to the search tool. Section 7 therefore uses other public forums (expat.com, Nairaland, the DAAD "Study in Germany" community blog). The Reddit search needs to be done manually (see Section 10).
3. The shared web-search budget (200 calls per turn) ran out before every national statistics office could be checked. Switzerland, Austria, Denmark and parts of the Nordics are therefore incomplete. They are listed in the verification backlog.

---

## 0. Key takeaways

- **Germany has about 1.14 million people with an African "Einwanderungsgeschichte"** (2024). That is 5.4% of everyone in Germany with an immigration history. **VERIFIED** (BAMF Migrationsbericht 2024, Kap. 7).
- **The number of African nationals in Germany rose 44% in seven years**, from 570,115 (2018) to 822,085 (31.12.2025). That is about 5.4% growth per year. **VERIFIED** (Destatis/AZR) and **ESTIMATE** (growth rate).
- **Europe's largest pools are elsewhere.** France has about 7.4 million people who are African-born or second generation (about 2.7 million of them Sub-Saharan). England & Wales has 1.74 million Black African and Mixed White/Black African people. Germany is a mid-sized, fast-growing, *under-served* market, not the largest one.
- **The core addressable audience is about 6.0 million adults across the 14 countries** (Sub-Saharan heritage plus adjacent Afro-Caribbean). The SAM in DE+NL+BE+FR is about 1.8 million smartphone-using adults aged 18–45. A realistic 5-year SOM is roughly 80–100k registered users and 30–45k MAU. **ESTIMATE** (Section 8).
- **The ad-revenue pool for a niche network is small**, roughly €0.4–1.0 million a year at SOM scale. Viability depends on synergies with the media company (content, events, B2B sponsorship), not on Meta-style advertising.
- **Recommended launch city order:** Berlin → Rhine-Main/Frankfurt → Hamburg → NRW (Cologne/Düsseldorf/Ruhr/Aachen) → Munich. Expansion order: Benelux → France → UK → Iberia/Italy/Nordics.

---

## 1. Population estimates

### 1.1 Germany: three ways of counting

| Measure | Value | Year | Label / source |
|---|---|---|---|
| People with *Einwanderungsgeschichte* from Africa (Mikrozensus: immigrated themselves, or both parents immigrated) | **1,136,000** (5.4% of the 21.2 million people with an immigration history). The same row splits into 813k (71.6%) and 323k (28.4%). The column headers were not visible in the extract; most likely "immigrated" vs "descendants". | 2024 | VERIFIED: [BAMF Migrationsbericht 2024, Kap. 7, Tab. 7-2](https://www.bamf.de/SharedDocs/Anlagen/DE/Forschung/Migrationsberichte/MB-2024/migrationsbericht-2024-kap7.pdf?__blob=publicationFile&v=3); total also in the [Kurzfassung](https://www.bamf.de/SharedDocs/Anlagen/DE/Forschung/Migrationsberichte/migrationsbericht-2024-kurzfassung.pdf?__blob=publicationFile&v=9). The split labels are UNVERIFIED. |
| People with an African *Migrationshintergrund* (broader concept: includes people with **one** immigrant parent, which matters for many Afro-Germans) | **~1.27 million** | Mikrozensus; year not confirmed (likely 2023) | VERIFIED value, year UNVERIFIED: [Mediendienst Integration](https://mediendienst-integration.de/news/schwarze-menschen-in-deutschland/) |
| African **nationals** (Ausländerzentralregister) | **822,085** (5.8% of foreign nationals; 463,355 men, 358,730 women) | 31.12.2025 | VERIFIED: [Destatis, ausländische Bevölkerung nach Staatsangehörigkeiten](https://www.destatis.de/DE/Themen/Gesellschaft-Umwelt/Bevoelkerung/Migration-Integration/Tabellen/auslaendische-bevoelkerung-staatsangehoerigkeit-jahre.html); [Destatis by sex](https://www.destatis.de/DE/Themen/Gesellschaft-Umwelt/Bevoelkerung/Migration-Integration/Tabellen/auslaendische-bevoelkerung-geschlecht.html) |
| African nationals time series | 570,115 (2018), 600,925 (2019), 615,830 (2020), 650,665 (2021), 710,165 (2022), 755,170 (2023), 791,430 (2024), 822,085 (2025) | 2018–2025 | VERIFIED: Destatis (same table) |
| Growth 2018→2025 | +251,970 (+44.2%); CAGR ≈ **5.4%** | – | ESTIMATE: (822,085/570,115)^(1/7) − 1 |
| Context: all foreign nationals | ~14.07 million | 31.12.2025 | VERIFIED: [Destatis Ausländerstatistik 31.12.2025](https://www.destatis.de/DE/Themen/Gesellschaft-Umwelt/Bevoelkerung/Migration-Integration/auslaenderstatistik-stichtag.html) |
| Context: everyone with an immigration history | 21.8 million | 2025 (first results) | VERIFIED: [Destatis PM April 2026](https://www.destatis.de/DE/Presse/Pressemitteilungen/2026/04/PD26%5F128%5F125.html) |
| Self-identified Black people | **Not recorded**. Germany collects no ethnicity data. | – | VERIFIED statement: Mediendienst Integration (above) |

**Sub-Saharan vs North African split in Germany.**
- Mikrozensus 2022: about **257,000** people with a Moroccan migration background, and about **242,000** with a background in Egypt, Algeria, Libya or Tunisia. **VERIFIED** ([Bundestag Drucksache 20/6673](https://dserver.bundestag.de/btd/20/066/2006673.pdf)). North African total ≈ **0.50 million**.
- Sub-Saharan heritage is therefore ≈ 1.14–1.27m − 0.50m ≈ **0.64–0.77 million**. **ESTIMATE**. The two inputs come from different years and concepts, so this is order-of-magnitude only.
- Cross-check: a secondary source gives "at least 711,000" people of Sub-Saharan origin. **UNVERIFIED** ([Wikipedia: Afro-Germans](https://en.wikipedia.org/wiki/Afro-Germans); a mirror shows 756,000, so the figures conflict).
- Working value used in this document: **~0.7 million Sub-Saharan, ~0.5 million North African**.

### 1.2 Other countries

| Country | (a) Born in Africa / African nationals | (b) Heritage incl. 2nd generation | (c) SSA vs North Africa | Year | Source / label |
|---|---|---|---|---|---|
| **France** | **3.7 million** immigrants born in Africa (48% of 7.7 million immigrants). 29% of all immigrants are from the Maghreb. | **3.742 million** descendants of African-origin immigrants, of which 2.546 million are Maghreb | SSA immigrants ≈ 7.7m × (48% − 29%) ≈ **1.46m**. SSA descendants ≈ 3.742 − 2.546 = **1.20m**. SSA total ≈ **2.67m**. | 2024 (descendants table: 2024/25 vintage) | VERIFIED: [INSEE Immigrés et descendants](https://www.insee.fr/fr/statistiques/8612512), [INSEE descendants by origin](https://www.insee.fr/fr/statistiques/4186761). SSA split is an ESTIMATE. France does **not** collect ethnicity, so Black French people with no recent migration (e.g. from the Antilles) are invisible in these figures. |
| | Algeria 12.6%, Morocco 11.7%, Tunisia 4.9% of immigrants | – | – | 2025 | VERIFIED: [INSEE France, portrait social 2025](https://www.insee.fr/fr/statistiques/3633212?sommaire=8612596) |
| **UK (England & Wales)** | – | Black African **1,488,387** (2.5%; up from 990,000 / 1.8% in 2011). Mixed White & Black African **249,593**. Adjacent groups: Black Caribbean **623,115**, Mixed White & Black Caribbean **513,040**. | All categories are Black/Sub-Saharan. There is no North African category in the census; many North Africans fall under "Arab". | Census 2021 | VERIFIED: [ONS ethnic group bulletin](https://www.ons.gov.uk/peoplepopulationandcommunity/culturalidentity/ethnicity/bulletins/ethnicgroupenglandandwales/census2021); [Ethnicity facts & figures](https://www.ethnicity-facts-figures.service.gov.uk/uk-population-by-ethnicity/national-and-regional-populations/population-of-england-and-wales/latest/). Scotland and NI not included. |
| **Spain** | **1,524,788** born in Africa, of which 1,092,892 (72%) born in Morocco | Not available (Spanish-born descendants are not counted) | SSA plus other North Africa ≤ **0.43m** | 1 Jan 2024 | VERIFIED: [Real Instituto Elcano, using INE ECP](https://www.realinstitutoelcano.org/analisis/inmigracion-y-mercado-de-trabajo-en-espana-iii-la-inmigracion-africana/). Census 2025: Morocco-born >1 million = 12.3% of foreign-born ([INE](https://ine.es/dyngs/Prensa/es/CensoVariables2025.html)). |
| **Italy** | Foreign citizens: Morocco 412,457; Egypt 174,141; Nigeria 132,129; Tunisia 123,828; Senegal 119,067. The 25 listed African nationalities sum to ≈1.04m. | Not available (citizenship basis; naturalised people excluded) | SSA ≈ 1.04m − 0.71m (MA+EG+TN) ≈ **≤0.33m** | 1 Jan 2025 | VERIFIED: [tuttitalia.it, using ISTAT](https://www.tuttitalia.it/statistiche/cittadini-stranieri-2025/). The sum is an ESTIMATE. |
| **Portugal** | Foreign citizens: Angola 92,348; Cabo Verde 65,507; Guinea-Bissau 47,252; São Tomé 40,112. Sum **245,219**. | Not available (many Afro-Portuguese people hold Portuguese citizenship) | ~All SSA | 31 Dec 2024 | VERIFIED: [AIMA RMA 2024](https://aima.gov.pt/media/pages/documents/fec4d6a712-1760603125/relatorio-migracoes-e-asilo-2024.pdf), via the [Pordata/FFMS release](https://ffms.pt/sites/default/files/2025-12/18.12.2025%20PR%20Pordata%20Migra%C3%A7%C3%B5es.pdf). This is a lower bound. |
| **Netherlands** | Born in Morocco: 177,329 (1 Jan 2025) | All African *herkomst*: **853,222** (442,027 born abroad, 411,195 born in NL). Morocco *herkomst* **437,328**. Somalia 49,453; Eritrea 34,898; Ghana 31,326; Nigeria 22,463. | Non-Moroccan Africa ≈ 416k. SSA ≈ **0.35–0.42m**. | 2026 (herkomst); 2025 (born abroad) | VERIFIED: [CBS 85371NED](https://www.cbs.nl/nl-nl/cijfers/detail/85371NED), [CBS 85378NED](https://www.cbs.nl/nl-nl/cijfers/detail/85378NED), [allecijfers.nl (CBS-based)](https://allecijfers.nl/migratie/nederland/). Column headers on allecijfers were not visible, so country splits are UNVERIFIED. |
| **Belgium** | Foreign-born = 19.9% of population. Morocco = 10% of the foreign-born, which gives ≈ **234k Morocco-born**. | 22.1% of residents (2.62m) are Belgians of foreign origin; Africa not split out in the extract | SSA heritage ~410,000 (2019, secondary source) | 2024 / 1 Jan 2025 | VERIFIED: [OECD IMO 2025 Belgium](https://www.oecd.org/fr/publications/perspectives-des-migrations-internationales-2025_695789d1-fr/full-report/belgium_647dcb4d.html); [La Libre on Statbel](https://www.lalibre.be/belgique/societe/2026/06/11/un-tiers-de-la-population-belge-est-dorigine-etrangere-C5ISDFWWMRHQFE7KWVOVOJGSLI/). Morocco-born figure is an ESTIMATE (0.10 × 0.199 × 11.76m). The 410k is UNVERIFIED ([Wikipedia](https://en.wikipedia.org/wiki/Black_African_diaspora_in_Europe)). Statbel notes that Wallonia has proportionally more people of North and Sub-Saharan African origin than Flanders ([Statbel](https://statbel.fgov.be/en/news/diversity-according-origin-belgium-0)). |
| **Sweden** | **253,259** born in Africa; of these, Somalia 27% and Eritrea 19.6% | n/a | Mostly SSA | Year unclear | UNVERIFIED: [Järvaveckan report](https://jarvaveckan.se/wp-content/uploads/2024/09/Den-ojamlika-halsan_Delrapport-Svenskar-med-bakgrund-i-Afrika.pdf). SCB table not reached. |
| **Norway** | Somalia: 27,769 immigrants | + 16,975 Norwegian-born to Somali parents, giving **44,744** | Somalia and Eritrea are the largest African groups | 1 Jan 2026 | VERIFIED: [SSB](https://www.ssb.no/befolkning/innvandrere/statistikk/innvandrere-og-norskfodte-med-innvandrerforeldre). The all-Africa total was not reached. |
| **Finland** | – | 25,654 people with a Somali background (largest African group) | SSA | 2023 | UNVERIFIED (secondary, citing Statistics Finland): [Wikipedia: Somalis in Finland](https://www.wikipedia.org/wiki/Somalis_in_Finland) |
| **Denmark** | Not verified | 978,180 immigrants and descendants in total (16.3%) | Not verified | 1 Jan 2025 | VERIFIED total only: [lex.dk citing DST](https://lex.dk/indvandrere). Africa split is in the [DST "Indvandrere i Danmark 2025"](https://www.dst.dk/da/Statistik/udgivelser/VisPub?cid=54707) report and was not reached. |
| **Switzerland** | Not verified. Total third-country nationals: 789,735. | – | – | end 2024 | Africa/Eritrea split not reached. Source to pull: [BFS on opendata.swiss](https://opendata.swiss/en/dataset/standige-wohnbevolkerung-nach-staatsangehorigkeitskategorie-und-geschlecht-nach-kanto-1999-2024), [SEM](https://www.sem.admin.ch/de/auslaenderstatistik-dezember-2024) |
| **Austria** | Vienna: 33,223 residents born in Africa (date unclear). National figure not reached. | – | – | – | UNVERIFIED: [wien.gv.at](https://wien.gv.at/spezial/migration-integration-jugendliche/daten-zur-wiener-bevolkerung/herkunft-und-staatsangehorigkeiten/). National source: [Statistik Austria](https://www.statistik.at/statistiken/bevoelkerung-und-soziales/bevoelkerung/bevoelkerungsstand/bevoelkerung-nach-staatsangehoerigkeit/-geburtsland) |

**EU-wide cross-check.** About **9 million** people born in Africa live in the EU, about 2% of its population. The largest African-born populations are in France (4.4m), Spain (1.4m) and Italy (1.3m). **VERIFIED** ([Martens Centre, "African Migrants in Europe", Sept 2025](https://www.martenscentre.eu/wp-content/uploads/2025/09/African-Migrants-in-Europe.pdf)). The Martens figure for France is higher than INSEE's 3.7m, probably because it counts everyone born in Africa, including people with French nationality at birth. Treat INSEE as authoritative for France. The same report puts the inflow of African nationals to Germany at **570,000** over 2014–2023, fourth after France, Italy and Spain.

**Eurostat note.** `migr_pop3ctb` (population by country of birth) and `migr_pop1ctz` (population by citizenship) were not reachable in this session. They should be pulled to harmonise all 14 countries on a single definition (born in Africa, 1 Jan 2025).

---

## 2. Geographic concentration

### Germany

| Area | Evidence | Label |
|---|---|---|
| **Hamburg** | Hamburg's city marketing: "The largest Ghanaian community in the EU lives in Germany and predominantly in Hamburg", with "associations, churches and cultural events". 7,550 Ghanaian citizens in Hamburg and 3,170 in Bremen (2021). | VERIFIED: [marketing.hamburg.de](https://marketing.hamburg.de/en/cross-sectoral-marketing/hamburgambassadors/ghana). The 2021 counts are UNVERIFIED ([Wikipedia](https://en.wikipedia.org/wiki/Ghanaians_in_Germany)). |
| **Hesse / Rhine-Main (Frankfurt, Offenbach, Wiesbaden, Darmstadt)** | Hessen, 31.12.2025: Eritrea **18,975**, Morocco **22,220**, Nigeria 3,375 foreign nationals. Frankfurt alone has 255,145 foreign residents (18.9% of Hessen's total). A Nigerian Consulate General is in Frankfurt. | VERIFIED: [Hessisches Statistisches Landesamt A I 7 j25](https://statistik.hessen.de/sites/statistik.hessen.de/files/2026-05/ai7_j25.pdf) and [j24](https://statistik.hessen.de/sites/statistik.hessen.de/files/2025-05/ai7_j24.pdf). Consulate: [Wikipedia](https://en.wikipedia.org/wiki/Consulate_General_of_Nigeria,_Frankfurt) |
| **Berlin** | The Afro-German self-organisation hub (Each One Teach One, ISD, ADEFRA). An African community in Neukölln, and the "African Quarter" in Wedding with Afro-owned businesses. Claimed ">100 African churches". | Organisations VERIFIED (Section 6). Neukölln: [The Berliner](https://www.the-berliner.com/berlin/africans-in-berlin-part-two/). The church count is UNVERIFIED ([studyineurope.eu](https://www.studyineurope.eu/study-in-germany/for-nigerian-students/student-life/)). No AfS African-origin count was reached. |
| **NRW, Munich, Stuttgart, Aachen** | Africa shops reported in Berlin, Hamburg, Frankfurt, Cologne, Munich and Aachen. Afro hair and Africa shops found in Munich (Maxvorstadt) and Stuttgart. | UNVERIFIED secondary ([studyineurope.eu](https://www.studyineurope.eu/study-in-germany/for-nigerian-students/student-life/)); directory listings ([in-muenchen.de](https://www.in-muenchen.de/?p=707259), [11880.com](https://www.11880.com/suche/afro-shop/muenchen)) |
| **Schleswig-Holstein** | 17,465 African nationals (31.12.2024) | VERIFIED: [Statistikamt Nord](https://www.statistik-nord.de/fileadmin/Dokumente/A_I_4_j_24_SH.pdf) |

Gap: city-level African counts for Berlin, Hamburg, Cologne, Düsseldorf and Munich were not reached. **Action:** buy or request AZR extracts by Kreis/kreisfreie Stadt from Destatis GENESIS (table family 12521). This is cheap and decisive for launch sequencing.

### Other countries (HYPOTHESIS: commonly reported, not verified in this session)
- UK: London, then Birmingham and Manchester.
- France: Île-de-France (Seine-Saint-Denis, Paris 18e/Château Rouge).
- Belgium: Brussels (Matongé/Ixelles) and Wallonia (Statbel, verified qualitatively).
- Netherlands: Randstad (Amsterdam Zuidoost, Rotterdam, The Hague).
- Portugal: Lisbon metro (Amadora, Sintra).
- Spain: Madrid, Barcelona, Almería/Murcia (Moroccan agricultural belt).
- Italy: Rome, Milan, Turin, Brescia/Bergamo.

---

## 3. Largest origin communities in Germany by nationality

| Nationality | Count | Reference date | Label / source |
|---|---|---|---|
| Eritrea | ~85,000 ("knapp 85.000") | end of May 2025 | VERIFIED: [Bundestag hib 303/2025, Drs. 21/835](https://www.bundestag.de/presse/hib/kurzmeldungen-1101740) |
| Nigeria | ~84,000 ("gut 84.000") | end of May 2025 | VERIFIED: same |
| Somalia | ~67,000 ("fast 67.000") | end of May 2025 | VERIFIED: same |
| Tunisia | 58,260 (53,565 in 2023) | 31.12.2024 | VERIFIED via Statista (AZR): [Statista](https://de.statista.com/statistik/daten/studie/560540/umfrage/in-deutschland-lebende-tunesier) |
| Cameroon | 36,565 | 31.12.2024 | VERIFIED via Statista (AZR) and the Auswärtiges Amt (">36,000"): [Statista](https://de.statista.com/statistik/daten/studie/547197/umfrage/auslaender-aus-kamerun-in-deutschland), [AA](https://www.auswaertiges-amt.de/de/service/laender/kamerun-node/bilateral-208880) |
| Morocco | Nationals: not verified. Migration background: ~257,000 (2022). | 2022 | VERIFIED (migration background): [Drs. 20/6673](https://dserver.bundestag.de/btd/20/066/2006673.pdf) |
| Ghana | 42,080 citizens (2021). Migration background: ~81,000 (Mikrozensus 2022, garbled table). | 2021/2022 | UNVERIFIED |
| Egypt, Kenya, Algeria, Ethiopia, Guinea, Gambia, Togo | Not reached | – | Pull from the Destatis table above |

A Destatis table on *Migrationshintergrund im weiteren Sinn* by birth country lists Morocco 284k, Nigeria 112k and Eritrea 100k. The reference year was not visible and the rows looked internally inconsistent, so these are **UNVERIFIED**.

**Reading:** the three largest Sub-Saharan nationalities (Eritrea, Nigeria, Somalia) are each 65–85k. They have very different profiles: Eritrea and Somalia are mainly protection-based migration, with strong church and mosque life, and Tigrinya and Somali languages. Nigeria, Ghana and Cameroon are more student, work and family migration, Anglophone or Francophone, and church-centred. Morocco and Tunisia form a large and distinct North African segment. **HYPOTHESIS:** a single "pan-African" feed will not fit all of these groups. The product needs origin and language sub-communities inside a shared city layer.

---

## 4. International students from Africa (early-adopter segment)

| Metric | Value | Label / source |
|---|---|---|
| International students in Germany, WS 2024/25 | ~402,000 (+6% YoY) | VERIFIED: [DAAD press release](https://www.daad.de/de/pressemitteilungen/2025/erneut-hohe-zahl-internationaler-studierender-in-deutschland/) |
| from Sub-Saharan Africa | ~20,000 (two tables in the same edition give 20,416 / 5.4% and 19,972 / 5.6%) | VERIFIED: [Wissenschaft weltoffen 2025](https://www.wissenschaft-weltoffen.de/content/uploads/2025/11/7004002xw-1.pdf) |
| from North Africa & Middle East (combined) | 71,430 (20.1%) | VERIFIED: same |
| from Africa overall | ~49,000 (~13% of international students); reported as "49,328 African students" | VERIFIED: [WiWe kompakt 2025 (EN)](https://www.pedocs.de/volltexte/2025/33603/pdf/Kercher_et_al_2025_Wissenschaft_weltoffen_kompakt_english.pdf); [Africa Briefing](https://africabriefing.com/germany-draws-49328-african-students/). The year (2023/24 or 2024/25) is not confirmed. |
| Cameroon | 6,837; 4th among African origin countries (the top 3 are presumably Morocco, Egypt and Tunisia, not verified) | VERIFIED: [SWP MTA Spotlight 75](https://www.swp-berlin.org/en/publication/mta-spotlight-75-the-untapped-potential-of-labour-and-education-migration-from-africa-to-germany) |
| Ghana | 1,814 (2020/21) → 3,208 (2024/25); Nigeria 3,735 | UNVERIFIED (Africa Briefing, not checked against DAAD) |
| Vocational training / further education visas | 1,318 (2019) → 7,531 (2025) | VERIFIED as reported: [Welthungerhilfe](https://www.welthungerhilfe.org/global-food-journal/rubrics/development-policy-agenda-2030/how-attractive-is-germany-to-african-migrant-workers). Whether this covers African nationals only should be confirmed. |
| France: international students 2024/25 | ~443,500. Morocco is the #1 origin with 42,015 (~10%). Top 5: Morocco, Algeria, China, Italy, Senegal. Sub-Saharan students +34% (over five years). | VERIFIED: [Campus France Chiffres clés 2025](https://www.campusfrance.org/system/files/medias/documents/2025-05/CP_Chiffres_cles_2025_FR_vdef.pdf); [le360](https://afrique.le360.ma/culture/universites-francaises-plus-de-30-des-etudiants-etrangers-viennent-de-6-pays-africains_KUCEBSIKINHPVI4UUH4EIJ7J6E/) |
| UK: Nigeria's share of new international students 2023/24 | 8% (after India 25% and China 23%); 732,285 international students in total | VERIFIED: [Migration Observatory](https://migrationobservatory.ox.ac.uk/resources/briefings/student-migration-to-the-uk) |

**Why students matter (HYPOTHESIS, supported by the forum evidence in Section 7).** African students arrive without networks. They face a "bureaucracy shock" and actively look for community, food, churches and housing. They also cluster around university towns, which provide natural seeding nodes. Student-run African communities exist but are fragile. One DAAD-blog author's group at HNE Eberswalde "remained inactive" before it was revived, at a school with fewer than 25 African students ([study-in-germany.de](https://study-in-germany.de/en/community/building-the-african-community-bond-in-my-university)). HS Fulda runs an "African Community" student initiative ([HS Fulda](https://www.hs-fulda.de/en/about-fulda/study-in-fulda/student-initiatives/african-community)).

---

## 5. Community life and digital behaviour

### 5.1 Afrozensus 2020 (Germany)
- Run by Each One Teach One (EOTO) e.V. and Citizens For Europe. Online survey, July–September 2020, with "almost 6,000" Black, African and Afro-diasporic respondents aged 16+, plus qualitative interviews and focus groups. **VERIFIED** ([Afrozensus report](https://afrozensus.de/reports/2020/Afrozensus-2020.pdf); [FRA promising practice](https://fra.europa.eu/en/node/43813)).
- 74.9% self-position as "Black" (n = 3,834). Respondents were born in 144 countries. About 85% hold German citizenship. The most common non-German birth countries were the USA (2.8%), Nigeria (2%) and Ghana (1.9%). **VERIFIED** ([Mediendienst Integration](https://mediendienst-integration.de/bevoelkerung/schwarze-menschen-in-deutschland/welchen-migrationshintergrund-haben-schwarze-menschen-in-deutschland/)).
- The sample skews toward women and people with university degrees compared with the Mikrozensus. It was distributed through Black self-organisations. The report calls for empowerment infrastructure, including community centres. **VERIFIED** (report).
- **Implication (HYPOTHESIS):** the most digitally reachable and organised segment is German-citizen, German-speaking, educated Afro-Germans. This is a different persona from newly arrived students and refugees, who are more English-, French-, Tigrinya- or Somali-speaking. Onboarding and language must serve both.

### 5.2 Research on diaspora messaging and group use
- **Kenyan diaspora WhatsApp groups (UK)** act as "civic infrastructures" for advocacy, philanthropy and accountability, but suffer from "misinformation, power dynamics, group norms" and emotional pressure. **VERIFIED** ([Anabwani, Cardiff University, 2026](https://orca.cardiff.ac.uk/id/eprint/187214/)).
- **WhatsApp is central to mutual-aid structures**, for example virtual burial societies among African migrants in Cape Town. **VERIFIED** ([Chekero 2026](https://doi.org/10.1177/00219096251400559)). This is a non-European analogue.
- **Facebook, WhatsApp and Viber** are core information channels along migration routes to Europe. **VERIFIED** ([Mixed Migration Centre](https://mixedmigration.org/wp-content/uploads/2018/05/015_getting-to-europe.pdf)).
- A Facebook group "Nigerians in Germany" is described as active with practical advice. **UNVERIFIED** (secondary: studyineurope.eu).
- No pan-European quantitative study of African-diaspora platform use was found. **Gap:** commission a short survey, for example n = 400 in Germany through community partners.

### 5.3 Germany-wide digital baseline
| Metric | Value | Label / source |
|---|---|---|
| Smartphone users, age 16+ | 86% (Feb 2026); 82% ≈ 56 million in 2025 | VERIFIED: [Bitkom](https://www.bitkom.org/Presse/Presseinformation/mehr-als-40-Mrd.-Euro-Umsatz-Smartphones) |
| Social media user identities | 64.7 million (Oct 2025); 68.8 million = 82.3% of population (Oct 2026). Internet users 79.9 million (95.5%). | VERIFIED: [DataReportal Digital 2026 Germany](https://datareportal.com/reports/digital-2026-germany); [Digital 2027 Germany](https://datareportal.com/reports/digital-2027-germany) via [Meltwater](https://www.meltwater.com/en/blog/internet-social-media-statistics-germany). These count identities, not unique people. |
| Weekly social network use | 63% of people aged 14+; **91% of people aged 14–29** (plateauing). Instagram has 40% weekly reach and is losing ground among younger users. | VERIFIED: [ARD/ZDF-Medienstudie 2025 via onlinemarketing.de](https://onlinemarketing.de/cases/ard-zdf-medienstudie-2025) |
| WhatsApp Channels use | 14% (awareness 56%), 2024 | VERIFIED: ARD/ZDF-Medienstudie 2024 (same source family) |

---

## 6. Community structures

| Type | Examples (verified where linked) | Role for the platform |
|---|---|---|
| Political / empowerment organisations | **ISD** (Initiative Schwarze Menschen in Deutschland), **ADEFRA** (Black women in Germany), **Each One Teach One** (Berlin), Black Diaspora and Germany research network. VERIFIED in a secondary source ([Wikipedia: Katharina Oguntoye](https://en.wikipedia.org/wiki/Katharina_Oguntoye); [University of Minnesota OER](https://open.lib.umn.edu/europeanstudieslibrarians/chapter/14-germany-black-germans-turkish-germans-and-queer-germans/)). | Credibility and trust partners, but sensitive to commercialisation |
| Umbrella body | "Zentralrat der afrikanischen Gemeinde in Deutschland": **name and status NOT verified in this session** | Verify before any outreach |
| Country/hometown associations | Associations by country of origin are common (forum evidence, Section 7). Ghanaian associations in Hamburg are VERIFIED (Hamburg marketing). | Organiser accounts and event supply |
| Churches and mosques | African churches "in virtually every major German city" (UNVERIFIED secondary). Ghanaian churches in Hamburg VERIFIED (Hamburg marketing). | Largest weekly offline gatherings. Events and announcements use case. |
| Student associations | HS Fulda African Community (VERIFIED). Nigerian/African student associations "at most universities" (UNVERIFIED secondary). | Seeding channel |
| Businesses | Africa shops and Afro hair salons in Munich and Stuttgart (directory listings above). African Quarter in Berlin-Wedding. | Local listings and ad revenue |
| Event promoters | Afrobeats/Amapiano party scene. **No verified data**; HYPOTHESIS. | Ticketing and discovery. Validate by mapping Instagram promoters per city. |

---

## 7. Real public community discussions

Reddit could not be accessed (the domain is blocked for the search tool). The following are real public threads found on other forums. Direct quotes are marked as quotes; everything else is paraphrase.

| Forum / thread | What people ask or say | Link |
|---|---|---|
| expat.com: "Life in the Germany especially as an African" | The poster, finishing a BSc in Northern Cyprus, asks about jobs, how locals treat newcomers, and cost of living as an African. A reply: *"In the last decades there are a lot more kids of African descent that have grown up in Germany who speak the language fluently."* Another reply: *"Of course you'll have to learn German (preferably before coming here) to find a job and have a fulfilling life."* | [Thread 707416](https://www.expat.com/en/forum/europe/germany/707416-life-in-the-germanyespecially-as-an-african.html) |
| expat.com: "Nigerian Food Market" | A newcomer near Wolfsburg/Braunschweig asks whether there are African markets nearby and whether any online shop delivers in Germany. A member replies that there are only a few African stores and few Nigerian communities big enough to sustain one. Another offers an online shop: *"After a quick Google search, I found this site. I don't know how good it is."* | [Thread 788218](https://www.expat.com/en/forum/europe/germany/788218-nigerian-food-market.html) |
| expat.com: "I want to make new friends" | A Nigerian member writes that she wants to meet new people and make more friends in Germany (paraphrase). | [Thread 496128](https://www.expat.com/en/forum/europe/germany/496128-i-want-to-make-new-friends.html) |
| expat.com: "are there any fellow West Indians close by in NRW" | The title itself is the request. No replies were visible: an empty-room signal. | [Thread 1014126](https://www.expat.com/en/forum/europe/germany/1014126-are-there-any-fellow-west-indians-close-by-in-nrw.html) |
| Nairaland: "Nigerian Students In Germany..how Do You Survive??" | A long-running thread, reported at 500k+ views and 100+ pages. A 2019 reply from Hamburg points to Berlin, Hamburg and Frankfurt as the cities with the most opportunities (paraphrase). | [Nairaland](https://www.nairaland.com/post/78374815) |
| DAAD "Study in Germany" community blog | An African student community at HNE Eberswalde *"remained inactive due to the challenges faced by African students in adjusting to the German bureaucratic system"* until it was revived. | [study-in-germany.de](https://study-in-germany.de/en/community/building-the-african-community-bond-in-my-university) |
| Tales Mag post report (Frankfurt) | *"there is an unspoken disdain shown toward anyone that might resemble a refugee, and even worse if you are African."* | [talesmag.com](https://talesmag.com/real-post-report-city-question-answers/24/101) |

**Pattern (HYPOTHESIS, consistent across threads):**
1. Newcomers search for food, hair, church and friends city by city, through generic forums.
2. Answers are sparse, outdated or "Google it".
3. Communities outside the big cities feel thin.
4. Racism and safety are part of the context.
5. Organising energy exists but is fragile.

This is the job-to-be-done: **trusted, local, current discovery of people, places and events.**

---

## 8. TAM / SAM / SOM

### 8.1 Assumptions
| # | Assumption | Value | Label |
|---|---|---|---|
| A1 | Share of the heritage population aged 18+ | 70% | HYPOTHESIS (young diaspora age structure; verify with Eurostat age-by-birth-country data) |
| A2 | Share aged 18–45 (of total heritage population) | 45% | HYPOTHESIS |
| A3 | Smartphone use among 18–45s | 95% | HYPOTHESIS. Bitkom gives 86% for all 16+; younger cohorts are higher. |
| A4 | Adjacent Afro-Caribbean pool | UK Black Caribbean + Mixed W/BC = 1.14m; NL Suriname-born 0.18m (only part of whom are Afro-Surinamese). Total ≈ 1.3m. | ESTIMATE from VERIFIED inputs |
| A5 | Countries not quantified (CH, AT, DK) | Excluded, which makes the totals conservative | – |

### 8.2 TAM (people of African heritage in the 14 countries)

Heritage totals by country, in millions. The figures mix definitions; several are lower bounds.

| Country | Broad (all Africa) | Core (Sub-Saharan) |
|---|---|---|
| DE | 1.14 | 0.70 |
| UK (E&W) | 1.74 | 1.74 |
| FR | 7.44 | 2.67 |
| BE | 0.64 | 0.41 |
| NL | 0.85 | 0.38 |
| PT | 0.25 | 0.25 |
| ES | 1.52 | 0.43 |
| IT | 1.04 | 0.33 |
| SE | 0.25 | 0.20 (HYPOTHESIS: 80% SSA) |
| NO | 0.045 | 0.045 |
| FI | 0.026 | 0.026 |
| **Total** | **≈14.9m** | **≈7.2m** |

- **TAM broad (adults):** (14.9 + 1.3 adjacent) × 70% ≈ **11.3 million adults**. ESTIMATE.
- **TAM core (adults):** (7.2 + 1.3) × 70% ≈ **6.0 million adults**. ESTIMATE. This is the recommended planning TAM, because North African communities often identify as Maghrebi, Arab or Amazigh rather than "African diaspora" (HYPOTHESIS; test in research).

### 8.3 SAM (launch plus the next three markets: DE, NL, BE, FR; smartphone users aged 18–45)
- Core heritage population: DE 0.70 + NL 0.38 + BE 0.41 + FR 2.67 = **4.16m**.
- SAM = 4.16m × 45% (A2) × 95% (A3) ≈ **1.78 million**. ESTIMATE.
- Germany only: core 0.70m × 0.4275 ≈ **0.30m**. Broad, including North African heritage: 1.14m × 0.4275 ≈ **0.49m**.
- Sensitivity: swapping France for the UK (DE+NL+BE+UK) gives 3.23m × 0.4275 ≈ **1.38m**.

### 8.4 SOM (realistic capture after 3–5 years)
| Market | Entry | Penetration of SAM by year 5 (registered) | Registered users |
|---|---|---|---|
| Germany | Year 0 | 10% of 0.30–0.49m | 30k–49k |
| NL + BE | Year 2–3 | 5% of 0.338m | ~17k |
| France | Year 3–4 | 2% of 1.14m | ~23k |
| Allies / partners / Afro-culture fans | – | +15% | +10–13k |
| **Total** | | | **≈80k–102k registered; ≈30–45k MAU** (at 35–45% monthly activity) |

The penetration rates are HYPOTHESES. They are deliberately modest because WhatsApp and Facebook already hold the community graph (Section 5.2). Validate them in a 90-day Berlin pilot: the target is more than 15% of reached users becoming weekly actives.

### 8.5 Revenue-pool view
| Benchmark | Value | Label / source |
|---|---|---|
| Meta Europe advertising revenue, Q3 2026 | $14.234bn (+18% YoY); Europe ad impressions +8%, price per ad +10% | VERIFIED: Meta Q3 2026 earnings slides, as reported by [PPC Land](https://ppc.land/meta-takes-9-89bn-teen-settlement-charge-as-ad-revenue-gains-26/) and [afaqs](https://www.afaqs.com/news/digital/metas-ad-revenue-rises-26-yoy-to-6306-bn-in-q3-2026-12705907) |
| Meta global ARPP, Q3 2026 | ~$17.72 per quarter | VERIFIED (same reports) |
| Facebook ARPU Europe (last reported) | $23.14 in Q4 2023. Meta stopped reporting regional ARPU from Q1 2024. | VERIFIED: [Meta Q4 2023 supplemental](https://s21.q4cdn.com/399680738/files/doc_financials/2023/q4/Supplemental-Earnings-Slide-Q4-2023.pdf); value via [Statista](https://de.statista.com/statistik/daten/studie/224878/umfrage/werbeumsaetze-von-facebook-pro-nutzer-nach-region) |
| Nextdoor (local social network) | FY2025 revenue $257.6m. Q4 2025 platform WAU 21.0m (−5% YoY). Platform ARPU **$3.31 per quarter**. | VERIFIED: [Nextdoor 10-K FY2025](https://www.sec.gov/Archives/edgar/data/1846069/000184606926000023/kind-20251231.htm); [press release](https://www.businesswire.com/news/home/20260218233855/en/nextdoor-reports-fourth-quarter-and-full-year-2025-results/) |
| Bumble (paid social / dating) | Q3 2026 Bumble App ARPPU **$28.02**; paying users −15.1% to 2.0m; revenue −16% to $207.1m; acquisition by Ithaca Holdings at $6.05/share pending | VERIFIED: [Bumble 10-Q Q3 2026](https://www.sec.gov/Archives/edgar/data/0001830043/000183004326000123/bmbl-20260930.htm); [Global Dating Insights](https://www.globaldatinginsights.com/featured/bumble-q3-2026-results/) |
| Local SME ad spend in Germany (Afro shops, salons, restaurants) | **Not verified**. No source found. | Gap |

**Calculations (ESTIMATE):**
- **Theoretical ceiling at Meta-like monetisation:** Facebook Europe ARPU of $23.14 per quarter, annualised ×3.5 because Q4 is the seasonal peak, gives ≈ $81/yr. × SAM 1.78m ≈ **$144m/yr**. This is not achievable for a niche network; it only marks an upper bound.
- **Local-network benchmark:** Nextdoor $3.31 × 4 ≈ $13/yr. × SAM ≈ **$23m/yr** pool.
- **SOM revenue in year 5 (HYPOTHESIS mix):**
  - Ads and local business listings: 30–45k MAU × €6–10 = €0.18–0.45m.
  - Premium: 3% of MAU × €4.99/month ≈ €0.05–0.08m.
  - Event ticket fees: 200 events × 300 tickets × €20 × 6% ≈ €0.07m.
  - B2B sponsorship and content partnerships (employers recruiting African talent, universities, fintech/remittance, airlines): 5–15 partners × €15–30k = €0.08–0.45m.
  - **Total ≈ €0.4–1.0m/yr.**
- **Conclusion:** a standalone, ad-funded diaspora social network in DACH/Benelux is a **small revenue business**. The economics work best as a **media-company asset**: an audience and community layer that feeds editorial, events and branded content. Profitability needs multi-country scale (France and the UK) and a low cost base.

---

## 9. Launch recommendation

**Launch market: Germany.** Confirmed as sensible for this operator. The reasons:
- Home-market advantage: German regulation, media relationships and sales.
- 0.82m African nationals growing about 5.4% a year (VERIFIED).
- About 49k African students arriving without networks (VERIFIED).
- Little visible diaspora-specific digital infrastructure (Section 7; competitor analysis).

The trade-off: France and the UK have 2–4× the Sub-Saharan pool, so Germany is a proving ground and not the end state.

### City ranking (HYPOTHESIS scoring; evidence in Sections 2, 4, 6, 7)
| Rank | City / cluster | Density evidence | Students | Scene / partners | Why |
|---|---|---|---|---|---|
| 1 | **Berlin** | Neukölln and Wedding communities; HQ of EOTO, ISD and ADEFRA | Very high | Strongest Afro-German activism, culture and nightlife; English-friendly | Highest concentration of organisers and early adopters. Credibility partners. |
| 2 | **Rhine-Main (Frankfurt, Offenbach, Wiesbaden, Darmstadt, Mainz)** | Hessen: 18,975 Eritreans and 22,220 Moroccans (VERIFIED); Nigerian Consulate | High (Goethe-Uni, TU Darmstadt, Mainz) | Churches, hub airport, many corporates and media | Dense, multi-origin; natural second node |
| 3 | **Hamburg** | Largest Ghanaian community in the EU (VERIFIED) | Medium | Strong Ghanaian churches and associations | A single-community beachhead with deep roots |
| 4 | **NRW cluster (Cologne, Düsseldorf, Bonn, Ruhr, Aachen)** | Africa shops in Cologne and Aachen (UNVERIFIED); most populous state | Very high (many universities; Cameroonian presence: HYPOTHESIS) | Polycentric, so needs a hub-and-spoke rollout | Big total, lower per-city density |
| 5 | **Munich** | Afro shops and salons present; smaller community (forum signal) | High (TUM, LMU) | High purchasing power for premium and B2B | Monetisation, less density |
| 6 | Stuttgart, then Bremen/Hanover | Limited evidence | Medium | – | Satellites |

**Cold-start playbook (HYPOTHESIS):**
- Seed with 20–30 organisers per city: student associations, churches, promoters, hair and food businesses.
- Lead with **events and local business discovery**, not a feed.
- Support German, English and French at launch; add Tigrinya, Somali and Arabic content tags later. *(Superseded on 2026-12-11 by the product decision "English first, German second, French later", `docs/strategy/product-strategy.md` decision log.)*

### European expansion sequence (HYPOTHESIS)
1. **Germany** (months 0–18): Berlin → Rhine-Main → Hamburg → NRW → Munich.
2. **Netherlands + Belgium** (months 18–30): close to NRW, English-friendly, the same EU DSA/GDPR regime, ~0.8m core heritage population.
3. **France** (months 30–48): the largest Sub-Saharan pool in the EU (~2.67m ESTIMATE). Needs French localisation and local partners.
4. **UK** (from month 36): 1.74m Black African and Mixed W/BA, plus 1.14m Afro-Caribbean. English-language, but a separate regime (UK GDPR, Online Safety Act) and the most competitive market.
5. **Portugal (Lisbon), Spain, Italy, Nordics, Austria/Switzerland:** opportunistic, partner-led.

**Regulatory note (HYPOTHESIS; confirm with counsel):** a platform built around African *heritage* will process data revealing racial or ethnic origin, which is a GDPR Art. 9 special category. Explicit consent, data minimisation (for example, interests and communities rather than ethnicity fields) and EU hosting are design requirements from day one.

---

## 10. Verification backlog (do next)
1. Destatis GENESIS 12521: AZR by nationality × Kreis for all African countries, 31.12.2025. This yields city counts and the Morocco, Ghana and Egypt figures.
2. Mikrozensus 2025 final results: Einwanderungsgeschichte by region, with a North Africa vs Sub-Saharan split.
3. Eurostat `migr_pop3ctb` for all 14 countries, 1 Jan 2025, for a harmonised TAM.
4. CH (BFS/SEM), AT (Statistik Austria STATcube), DK (DST), SE (SCB), FI: Africa-born and descendants.
5. Reddit (manual): r/germany, r/berlin, r/Frankfurt, r/Munich, r/hamburg, r/cologne, r/Nigeria, r/ghana, r/AskAGerman, r/expats, r/IWantOut, r/Netherlands, r/brussels. Search terms: "African community", "Black community", "Afro shop", "African church", "make friends Black".
6. Verify "Zentralrat der afrikanischen Gemeinde in Deutschland" and map 50 organisations per launch city.
7. Local SME ad-spend benchmark (for example, a survey of 30 Afro businesses in Berlin and Frankfurt).

---

## Sources (all accessed 2026-12)
All sources are linked inline above. Key primary sources:
- BAMF Migrationsbericht 2024 (Kap. 7, Kurzfassung)
- Destatis AZR tables
- Bundestag hib 303/2025 and Drs. 20/6673
- Hessisches Statistisches Landesamt; Statistikamt Nord
- ONS Census 2021; INSEE; INE / Real Instituto Elcano; ISTAT via tuttitalia; AIMA RMA 2024; CBS; Statbel / OECD IMO 2025; SSB
- Martens Centre 2025
- DAAD / Wissenschaft weltoffen 2025; SWP Spotlight 75; Campus France 2025; Migration Observatory
- Afrozensus 2020; Mediendienst Integration
- Bitkom 2025/2026; DataReportal 2026/2027; ARD/ZDF-Medienstudie 2025
- Meta Q3 2026 and Q4 2023 materials; Nextdoor 10-K FY2025; Bumble 10-Q Q3 2026
