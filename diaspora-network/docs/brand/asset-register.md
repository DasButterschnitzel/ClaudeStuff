# Hodi Brand and Visual Asset Register

**Date:** 2026-12-11, updated 2026-12-12 (QA screenshots, QA test images, pitch deck, app fonts) · **Scope:** every brand and visual asset in `docs/brand/`, the business and QA documents that contain images, plus the third-party fonts, icons, map data and UI libraries that shape what users see.
**Rule:** nothing ships unless it is listed here with a known origin and licence. Licences of third-party items were checked against their licence files on 2026-12-11 (sources in §5). This register is a working record, **not legal advice**; have counsel confirm before launch.

**Legend**

- **Creator "Generated in this project (AI-assisted)"** means it was made in this repository with AI assistance from project instructions. No third-party artwork, stock or templates were used.
- **"Operator-owned"** means the intended owner is the operator, Butterweiche Media (`[OPERATOR_LEGAL_NAME]`). Make sure ownership is properly documented, e.g. in the contract with whoever produced the work.

---

## 1. Brand assets created in this project

| File | Creator / source | Licence | Commercial use OK? | Notes |
|---|---|---|---|---|
| `assets/hodi-mark.svg` | Generated in this project (AI-assisted) | Operator-owned, all rights reserved | Yes | Primary logo mark (Indigo tile, Ember-400 arch, Saffron dot). Simple geometric, AI-assisted marks may get little or no copyright protection, so protect the mark as a **trademark** (logo filing after the word mark, `naming-study.md` §10). Not cleared yet. |
| `assets/hodi-mark-mono.svg` | Generated in this project (AI-assisted) | Operator-owned | Yes | One-colour mark (`currentColor`). |
| `assets/hodi-mark-foreground.svg` | Generated in this project (AI-assisted) | Operator-owned | Yes | Android adaptive-icon foreground (108 dp canvas). Touches the 66 dp safe circle (+0.17 dp) and is offset 0.5 dp; see `brand-guidelines.md` §6.5. |
| `assets/icon-512.png`, `assets/icon-192.png`, `assets/icon-48.png` | Generated in this project (AI-assisted); rendered from `hodi-mark.svg` by `tools/render.js` | Operator-owned | Yes | Rounded tile with transparent corners: PWA "any" icons, favicon. |
| `assets/icon-512-fullbleed.png` | Generated in this project (AI-assisted); rendered from `hodi-mark.svg` with square corners | Operator-owned | Yes | Google Play store icon (Play applies its own mask) and PWA maskable icon. |
| `assets/play-feature-graphic.png` | Generated in this project (AI-assisted); rendered from `tools/play-feature-graphic.html` | Operator-owned; contains glyphs of OFL fonts (Bricolage Grotesque, Instrument Sans, Instrument Serif) | Yes | 1024 × 500, 24-bit PNG without alpha. No people, statistics or claims. OFL permits fonts in images. |
| Wordmark "hodi" (live text, not yet a file) | Generated in this project; set in Bricolage Grotesque 800 | Wordmark: operator-owned; font: SIL OFL 1.1 | Yes | Using an OFL font for a logo is allowed. Open item: outline it into `hodi-wordmark.svg`. |
| Doorway illustration and pattern (CSS in `design-directions.html`, `tools/play-feature-graphic.html`, `brand-guidelines.md` §12) | Generated in this project (AI-assisted) | Operator-owned | Yes | Adire-*inspired* abstract dots and lines; no reproduced textile motifs. Subject to community review (gate G5). |
| `design-directions.html` | Generated in this project (AI-assisted) | Operator-owned; loads Google Fonts (OFL); icon paths from lucide (ISC) | Yes, internal or investor use | Shows rejected directions B and C, which **must not** be used as brand assets. All names and content are fictional demo data. |
| `design-directions.png`, `direction-a-doorway.png`, `direction-b-night-market.png`, `direction-c-textile-grid.png` | Generated in this project (AI-assisted); screenshots of `design-directions.html` | As above | Yes, internal or investor use | 1440 px wide renders. |
| `brand-guidelines.md`, `asset-register.md` | Generated in this project (AI-assisted) | Operator-owned | Yes | |
| `naming-study.md` | Generated in this project (AI-assisted) | Operator-owned | Yes | Contains third-party sources (cited, not copied). |
| `tools/contrast_check.py`, `tools/render.js`, `tools/play-feature-graphic.html` | Generated in this project (AI-assisted) | Operator-owned | Yes | Reproducible build of colour tables and PNGs. `render.js` needs Playwright (Apache-2.0) at build time only. |

## 2. Placeholders: owner must supply

| Asset | Status | Licence | Commercial use OK? | Notes |
|---|---|---|---|---|
| **Butterweiche Media logo** → `/brand/butterweiche-media-logo.svg` (in the Lovable web project, not copied into this public repo) | **SUPPLIED BY THE OWNER** on 2026-12-11: the owner pointed the Lovable agent to the SVG in another of their own Lovable projects, and it was copied byte-for-byte (`butterweich-media.svg`, viewBox 1773×1773, single colour #3b3a3a). Wordmark reads "BUTTERWEICH.MEDIA". | Owner's own mark | Yes (owner-supplied) | Use unmodified, square proportions, via `BuiltByButterweiche`. Not redrawn or traced by us. **Open question for the owner:** the wordmark spells "Butterweich.Media" while the brief says "Butterweiche Media" / butterweiche.media: confirm the legal name and domain before legal texts are finalised (neither domain resolved from our environment). Dark-mode legibility of the #3b3a3a mark must be handled by the component (light backing plate), never by recolouring without the owner's consent. |
| Operator legal details for Impressum and store listing | Unknown | n/a | n/a | `[OPERATOR_LEGAL_NAME]`, `[OPERATOR_ADDRESS]`, `[REGISTER_COURT_AND_NUMBER]`, `[VAT_ID]`, `[MANAGING_DIRECTOR]`, `[CONTACT_EMAIL]`. |
| Community photography | None exists | Must be operator-owned or licensed, with model releases | Only with written releases and GDPR consent | See `brand-guidelines.md` §13. No stock photos of people posing as users; no AI-generated people. |

## 3. Third-party fonts

All are from Google Fonts / the `google/fonts` repository. The SIL Open Font License 1.1 allows commercial use, embedding in apps and websites, and use in logos and images. The font files may not be sold on their own, and the licence must ship with redistributed font files. The `OFL.txt` files checked declare **no Reserved Font Name**.

| Font | Copyright / source | Licence | Commercial use OK? | Where used | Notes |
|---|---|---|---|---|---|
| **Bricolage Grotesque** | © 2022 The Bricolage Grotesque Project Authors (github.com/ateliertriay/bricolage) | SIL OFL 1.1 | Yes | Brand display font, wordmark | Lacks several African Latin letters (ɛ ɔ ɓ ɗ ƙ ṣ …); see guidelines §9.4. |
| **Instrument Sans** | © 2022 The Instrument Sans Project Authors (github.com/Instrument/instrument-sans) | SIL OFL 1.1 | Yes | UI and body | Lacks ẹ ọ ṣ ɛ ɔ ɓ ɗ ƙ ị ụ …; Noto Sans fallback required. |
| **Instrument Serif** (Italic) | © 2022 The Instrument Serif Project Authors (github.com/Instrument/instrument-serif) | SIL OFL 1.1 | Yes | Accent word | Same coverage gap; used only for brand-controlled words. |
| **Noto Sans** (+ Noto Sans Ethiopic / Arabic / Tifinagh as needed) | © 2022 The Noto Project Authors (github.com/notofonts) | SIL OFL 1.1 | Yes | Fallback for user-generated text | Verified: covers all African Latin letters tested. |
| Anton | © 2020 The Anton Project Authors | SIL OFL 1.1 | Yes | Only in `design-directions.html` (rejected Direction B) | Not part of the brand. |
| DM Sans | © 2014 The DM Sans Project Authors | SIL OFL 1.1 | Yes | Only in `design-directions.html` (Direction B) | Not part of the brand. |
| Space Grotesk | © 2020 The Space Grotesk Project Authors | SIL OFL 1.1 | Yes | Only in `design-directions.html` (rejected Direction C) | Not part of the brand. |
| Space Mono | © 2016 The Space Mono Project Authors | SIL OFL 1.1 | Yes | Only in `design-directions.html` (Direction C labels, swatch codes) | Not part of the brand. |

**Delivery note (GDPR):** loading fonts from Google's servers sends visitors' IP addresses to Google. A German court (LG München I, judgment of 20 January 2022, 3 O 17493/20) found this unlawful without consent. **Self-host the font files in the production web app and the Android app** (the OFL allows it). **Status 2026-12-12:** the Lovable web app and the Android bundle self-host the fonts through `@fontsource` npm packages (OFL font files plus their licence files); a search of the 2C source, the `dist-mobile` build and the Android app's web assets on 2026-12-12 found no reference to fonts.googleapis.com or fonts.gstatic.com (network requests were not logged during QA). The internal `design-directions.html` links Google Fonts for convenience; self-host before publishing it anywhere public.

## 4. Third-party icons, map data and libraries

| Asset | Copyright / source | Licence | Commercial use OK? | Notes and attribution duties |
|---|---|---|---|---|
| **lucide icons** | © Lucide Icons and Contributors (lucide.dev); some icons derived from Feather, © 2013-present Cole Bemis | **ISC** (Feather-derived icons: MIT) | Yes | Keep the ISC and MIT notices in the app's open-source licences screen and the web app's third-party notices. Icon paths are embedded inline in `design-directions.html`. |
| **OpenFreeMap** tiles and styles | OpenFreeMap (openfreemap.org; project MIT). Styles derived from OpenMapTiles / OSM Bright / OSM Liberty / Positron (code BSD-3-Clause, design CC BY 4.0) | MIT (project); CC BY 4.0 / BSD-3 (styles) | Yes | **Attribution required** on every map: "OpenFreeMap © OpenMapTiles Data from OpenStreetMap" (MapLibre shows it automatically from the style; do not hide or cover it). Add it manually in print, video or static map images. The tiles are **not** openstreetmap.org tiles. |
| **OpenStreetMap data** (inside OpenFreeMap tiles) | © OpenStreetMap contributors | **ODbL 1.0** | Yes, with attribution | Visible attribution "**© OpenStreetMap contributors**" linking to https://www.openstreetmap.org/copyright, on the map and in the legal notices. If OSM data is extracted and combined into a new database (e.g. geocoding the city list), ODbL share-alike may apply; check with counsel. |
| Natural Earth data (low-zoom layers in OpenFreeMap) | Natural Earth | Public domain | Yes | No attribution needed (courtesy credit welcome). |
| Map glyphs and icons in OpenFreeMap styles | Noto Sans (OFL 1.1); Maki POI icons (CC0 1.0) | OFL 1.1 / CC0 | Yes | Covered by the OpenFreeMap attribution. |
| **maplibre-gl** (maplibre-gl-js) | © 2023 MapLibre contributors; contains code from mapbox-gl-js ≤ v1.13, © 2020 Mapbox | **BSD-3-Clause** | Yes | Reproduce the copyright notice and licence in the app's licences screen. Do not use the MapLibre or Mapbox names to endorse Hodi. |
| **three.js** | © 2010-2026 three.js authors | **MIT** | Yes | Used for the web hero. Keep the MIT notice in third-party notices. The hero must respect reduced motion. |
| **Capacitor** | © 2017-present Drifty Co. (Ionic) | **MIT** | Yes | Android wrapper (app id `media.butterweiche.hodi`). Keep the MIT notice. |
| shadcn/ui, Tailwind CSS, Framer Motion (UI code) | Their respective authors | MIT | Yes | Code libraries that shape the UI, not brand assets. Confirm versions and licences in the frontend's `package.json` and generate a complete third-party notice file at build time. |

## 5. Demo content

| Asset | Creator / source | Licence | Commercial use OK? | Notes |
|---|---|---|---|---|
| Demo personas, communities, events, posts, comments and businesses (`supabase/schema/008_demo_seed.sql`) | Generated in this project (AI-assisted); **fictional** | Operator-owned | Yes, for previews and screenshots, clearly labelled | 8 "(demo)" personas on `@demo.invalid` with no passwords, 7 communities, 6 events, 12 posts and 6 "Sample:" businesses, all `is_demo = true`. Venues are named "Demo …". Any resemblance to real people or businesses is unintended. **Purge before launch:** `select public.purge_demo_data();`. Store screenshots that show demo content must not suggest real users or traction. |
| Mockup content in `design-directions.html` and the feature graphic | Generated in this project; taken from the demo seed | Operator-owned | Yes | Shown with "Demo" badges. Dates (19/20 Dec) are illustrative. |
| QA screenshots `docs/qa/screenshots/*.png` (60 files: 47 from the first browser run, 13 `fix-*` files from the fix-pass retest) | Captured in this project on 2026-12-12 with Playwright (Pixel 7 emulation) from the Hodi web build against the live Lovable Cloud backend | Operator-owned | Internal and investor use only; **not** for store listings or marketing | They show the 8 fictional demo personas and 3 temporary QA accounts ("QA Amara" etc., bio "QA test account. Not a real person."). The QA accounts were deleted through the app's own account deletion after the run. A screenshot that showed a QA sign-in email was left out. Map tiles in `55-map.png` need the OpenFreeMap / OpenStreetMap attribution if the image is ever reused outside the QA report. |
| QA test images (`qa-avatar.png`, `qa-photo.png`, 480 × 480, kept in the session scratchpad, not in the repo) | Generated in this project with a script: flat brand-colour square, white frame, text "QA TEST" | Operator-owned | Yes (test data only) | No people, no faces. Uploaded during QA as avatar and post image; removed with the QA accounts. |
| Pitch deck `docs/business/hodi-pitch-deck.pptx` / `.pdf` | Generated in this project (AI-assisted), built by a script from `pitch-deck.md` | Operator-owned | Yes, for investor conversations, after the owner reviews every claim | Uses the Hodi mark (§1), lucide icons rendered to PNG (ISC, see §4) and system fonts. No photos, no people, no partner logos, no invented traction. |
| Financial model `docs/business/hodi-financial-model.xlsx` | Generated in this project (AI-assisted) | Operator-owned | Yes, as a planning model | Every number is an assumption and is marked as one; no actual revenue or users. |

## 6. Sources checked (2026-12-11)

- Google Fonts licence files: `https://github.com/google/fonts/tree/main/ofl/` → `bricolagegrotesque`, `instrumentsans`, `instrumentserif`, `notosans`, `anton`, `dmsans`, `spacegrotesk`, `spacemono` (`OFL.txt`)
- lucide: https://github.com/lucide-icons/lucide/blob/main/LICENSE
- OpenFreeMap: https://github.com/hyperknot/openfreemap (README "Attribution" section and `LICENSE.md`); https://openfreemap.org could not be reached from the project environment.
- OpenStreetMap copyright and licence: https://www.openstreetmap.org/copyright
- maplibre-gl-js: https://github.com/maplibre/maplibre-gl-js/blob/main/LICENSE.txt
- three.js: https://github.com/mrdoob/three.js/blob/dev/LICENSE
- Capacitor: https://github.com/ionic-team/capacitor/blob/main/LICENSE
- LG München I, 20.01.2022, 3 O 17493/20 (Google Fonts and GDPR): cited from general legal knowledge and not re-verified in this session. Confirm with counsel.
