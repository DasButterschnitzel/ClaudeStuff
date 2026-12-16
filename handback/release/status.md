# Handback — execution ledger

Resumable record for the Handback Android build. Read this first after any restart.
Status words: PASS, FAIL, BLOCKED, UNTESTED. Nothing here claims a test, review, license, approval or upload that did not happen.

## Identity
- Working title: **Handback** (name conflicts found, see `docs/market/name-check.md`; owner decision required before listing).
- applicationId: `dev.tmp.handback` (temporary development namespace, set via `handback.applicationId` in `gradle.properties`). Must be replaced by the verified publisher namespace **before the first Play upload**; the package becomes permanent at first upload.
- Commercial model: one paid download, €2.99 in Germany, no ads/IAP/accounts/tracking/licensing server.

## Toolchain (pinned)
| Item | Version | Note |
|---|---|---|
| JDK | OpenJDK 21.0.13 (bytecode target 17) | preinstalled |
| Gradle | 8.14.3 (wrapper) | Gradle 9.9.4 is current, but `downloads.gradle.org` is blocked by the environment proxy (403). Container-registry mirrors were rate-limited. |
| AGP | 8.13.2 | Latest 8.x. AGP 9.5.3 (current) needs Gradle 9. |
| Kotlin | 2.5.0 | current stable |
| Compose BOM | 2026.06.01 (UI 1.11.4, Material3 1.4.0) | Newer Compose (1.12+) and core 1.19 require AGP ≥ 9.1 and compileSdk 37 (AAR metadata). |
| compileSdk / targetSdk / minSdk | 36 / 36 / 26 | target 36 = stated 2026 floor; minSdk 26 for adaptive icons, java.time, WebView message listener coverage. |
| Android SDK | platforms 36 + 37.0, build-tools 36.1.0 + 37.0.0 | installed into `/root/android-sdk` from dl.google.com |
| Node | 22.23.5 | preinstalled |
| three.js / esbuild / TypeScript | 0.187.0 / 0.28.2 / 7.0.2 (npm latest on 2026-12-15) | pinned in `web3d/package-lock.json` |
| Robolectric | 4.18.1 | JVM UI tests + native-graphics captures |

Upgrade path once `downloads.gradle.org` is reachable: Gradle 9.9.4 → AGP 9.5.3 (built-in Kotlin, new DSL) → Compose BOM 2026.12.00 → compileSdk 37.

## Hardware and environment facts
- No KVM (`/dev/kvm` absent) → Android emulator cannot run. No attached device or user machine (checked `list_computer_folders`: none).
- Consequence: every on-device gate (install, offline device test, WebGL on device, frame rate, TalkBack, 16 KB device test) is **BLOCKED** here. JVM (Robolectric) and headless Chromium evidence is labeled as such and never reported as hardware.

## Decisions
1. Event-sourced job model (immutable events, compensating undo, idempotent by event id) stored in framework SQLite (no Room/KSP: fewer moving parts under the held AGP).
2. Custom PDF writer: each page is rendered with Android text layout into pixels and embedded as one image → redaction is flattened, no hidden layers, no font licensing issues, correct shaping for every script.
3. Archives are snapshots (fresh event list, no history/timestamps), with an explicit shareable vs private-backup choice.
4. Store screenshots come from Robolectric native-graphics rendering of the real Compose UI driven through production logic (labeled; not device captures). The 3D overview screenshot uses the native 2D fallback, which is a real app surface; WebGL renders are browser evidence only.

## Market & name (agent run 2026-12-15)
- `docs/market/market-check.md`, `docs/market/name-check.md`, raw evidence `evidence/market/`.
- Two Play apps already titled "Handback"; 3 pending US HANDBACK filings (classes 9, 9+42, 45). Preliminary search only, **not legal clearance**.

## Checkpoints
| # | Time (UTC, 2026-12-15) | Commit | What | Result |
|---|---|---|---|---|
| 0 | 06:40 | (pre-commit) | SDK install, toolchain probe, Artlist read-only connector test | PASS (connector reachable) |
| 1 | 07:09 | f99eeb0 | Scaffold, pinned toolchain, domain model, market research | PASS (assembleDebug) |
| 2 | 07:28 | 69ef199 | Domain: privacy raster, PDF writer, metadata stripper, hand-off, bridge protocol, acceptance tests | PASS (JVM tests) |
| 3 | 08:11 | f1498eb / 37d3f3c | Compose app, storage, exports, 3D host; web3d bundle + Chromium smoke tests | PASS (JVM + headless Chromium) |
| 4 | 22:05 | 2ddbf7a | Store capture test, task runner, release audit, store art, Artlist evidence | PASS (audit all PASS) |
| 5 | 22:24 | 85af817 | 81 app languages / 86 store locales (LLM), synthetic room, promo pipeline, release drafts | PASS (l10n check 0 errors) |
| 6 | 23:50 | df94c94 | Locale digits, reopen button, per-script text in store art, gates, gallery, accessibility captures | PASS (gates: 0 FAIL) |
| 7 | 2026-12-16 | 2a9551b | Lint clean (LocalContext reads, en overrides), accessibility fixes (badge contrast, switch label, wrapping chips/choices, one-line nav labels, Home at 200 %), word-break check | PASS (lint 0 errors; a11y 0 ERROR outside the reviewed ar-XB exceptions) |
| 8 | 2026-12-16 | fc4ddd2 | Nav labels: one line, or two lines broken between words; NavLabelTest over all app languages; ml tab label shortened | PASS (NavLabelTest, l10n check) |
| 9 | 2026-12-16 | a75ca98 | Angles keep their creation order (was a code-point sort that put "From the door" first in 55 locales) | PASS (domain tests) |
| 10 | 2026-12-16 | ef77500 | Choice rows fall back to chips when a segment label would split a word; text-layout check on every store capture | PASS (de-DE capture, 0 issues) |
| 11 | 2026-12-16 | (see git log) | Item rows move a wide action below the name (ka, el, hy split words beside a 148 dp button); RTL width check downgraded to INFO | PASS (8-locale capture, 0 issues) |
| 12 | 2026-12-16 | (see git log) | Re-captured 86 locales, 86 promo finals, gates, gallery | 13 PASS, 1 FAIL (store_text_layout: ko-KR, ta-IN) |
| 13 | 2026-12-16 | (see git log) | Text check no longer counts Hangul breaks between syllables (Android default, like CSS word-break: normal); ta `status_open` shortened to நடைபெறுகிறது; ko-KR and ta-IN re-captured, ta-IN promo re-rendered | 14 PASS, 0 FAIL, 15 BLOCKED, 5 UNTESTED; l10n check 0 errors |
| 14 | 2026-12-16 | (see git log) | Store/app name changed to Placeback (applicationId dev.tmp.placeback, temporary); name research round 2 in docs/market/name-check.md | PASS (verify, build, audit) |
| 15 | 2026-12-16 | (see git log) | Automatic detection and comparison: on-device EfficientDet-Lite2 via LiteRT, proposals after a reference photo, automatic alignment and count suggestions after an after photo | 15 PASS, 0 FAIL (44 JVM tests, lint, audit incl. 16 KB for LiteRT); web3d 4b flaked once under load, 49/49 on rerun |

## Where things are
| What | Path | In Git? |
|---|---|---|
| Gate verdicts (generated) | `release/gates.json`, `./tools/run.sh gates` | yes |
| Review gallery (generated, open from disk) | `release/gallery.html` | yes (images it shows are local) |
| Unsigned release bundle, test-signed QA APK, bundle-derived APKs, mapping | `release/out/` (`SHA256SUMS`, `bundletool-size.csv`) | checksums only |
| Store copy per locale | `store/<play>/` (title, short, full, release notes, alt text, captions, video title/description, keywords, experiment) | yes |
| Phone/tablet screenshots, feature graphics | `store/<play>/phone|tablet/`, `store/<play>/feature.png` | en-US and de-DE only; the rest regenerate with `capture-all-locales` / `store-art` |
| Promo video (licensed Artlist music) | `store/<play>/promo.mp4` | **no** (licensed audio; local only) |
| Artlist masters | `/root/artlist-masters/` (outside the repo) | **no** |
| Raw captures | `evidence/raw/<play>/` | no (regenerable) |
| Accessibility evidence | `evidence/a11y/<config>.json` + `<config>-sheet.jpg` (contact sheets) | yes; full-size PNGs local only |
| Play Console drafts, privacy page draft | `store/listing/`, `store/privacy/` | yes |
| Worksheets | `release/paid-worksheet.md`, `release/cost-worksheet.md`, `release/closed-testing.md` | yes |

## Known open items (found by review, not yet verifiable here)
- Digits in plurals under Robolectric: in bn the `left_count` / `missing_count` plurals render with Latin digits while other strings use Bengali digits. The JVM formats bn with Bengali digits and the framework uses the same configuration locale for both paths, so this is most likely a Robolectric artifact. Check on a device (bn, mr, ne, my, ar, fa).
- At 200 % font in German the four bottom-navigation labels shrink to the minimum size and still end in "…" (reported as INFO). TalkBack reads the full label. A device test should confirm this is acceptable or the labels need shorter wording.
- Under Robolectric the position of RTL lines comes back in 128 px steps (line bounds and character boxes alike), while the pixels show the text whole. RTL text widths are therefore not checked here (INFO `RtlWidthUnverified`); words broken across lines are still checked for RTL because that uses character offsets. Check Arabic, Hebrew, Persian and Urdu chips on a device.
- web3d smoke test 4b ("chairs still animating right after rev 2") depends on timing: it failed once while screenshot post-processing and promo renders ran in parallel, and passes on an idle machine. Run `verify` without parallel load.
- Korean wraps between Hangul syllables (Android default). Native reviewers may prefer word-level wrapping (`LineBreak.WordBreak.Phrase`, API 33+); not checked on a device.
- Automatic detection was tested on the synthetic example hall only (recorded model output + JVM tests). On real photos: chairs in rows hide each other, so proposals under-count (10 of 12 in the example) and the user must check the number; the after-photo estimate scales by the reference detection rate and rounds down. The change map also flags parallax (lamps, edges) when the camera moved. Detector speed on a phone is unmeasured (7 inferences of a 448 px model per photo).
- The 37 new assist strings in 73 languages were translated by an LLM subagent; like every translation they need native review.
- The owner installed the earlier QA build on a phone on 2026-12-16 and reported that it "works fairly well"; this is an owner report, not a recorded device test.
- The Malayalam tab label `tab_mark` was shortened from the verb to the noun so it fits; like every translation it needs native review.
- The accessibility checks are automated (Compose semantics + pixels under Robolectric); they are not a TalkBack or Switch Access test.
- The store copy (captions, alt text) writes counts with Latin digits in every language; the app uses the locale's digits. Native reviewers should decide per language.

## Owner actions before any release
1. Decide the name (HIGH conflict risk) and the verified publisher namespace; replace `dev.tmp.handback` before the first upload.
2. Provide the upload key through approved secret storage (or enrol in Play App Signing with a new upload key you create); then sign the bundle.
3. Run the device gates on a phone, a tablet and a 16 KB page-size image (`./tools/run.sh offline-install-test` with `adb` attached).
4. Native-speaker review of the 81 app languages / 86 store locales (start with de-DE).
5. Review the Artlist license terms for Play/YouTube use and listen to the final mix.
6. Publisher name, contact e-mail and a hosted privacy URL; then the Play Console listing, content rating and data-safety form.
7. Separately authorize: Play upload, closed testing (12 testers / 14 days), YouTube upload.

## Next command
```
cd handback && ./tools/run.sh verify && ./tools/run.sh build && ./tools/run.sh audit && ./tools/run.sh gates
# store assets after UI changes:
./tools/run.sh capture-all-locales && ./tools/run.sh store-art all && ./tools/run.sh render-final-with-existing-rights all
```
