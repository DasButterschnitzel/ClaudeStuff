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
| # | Time (UTC) | Commit | What | Result |
|---|---|---|---|---|
| 0 | 2026-12-15 06:40 | (pre-commit) | SDK install, toolchain probe, Artlist read-only connector test (plan "Max Pro", search OK) | PASS (connector reachable) |
| 1 | 2026-12-15 | see git log | Scaffold + debug APK of minimal app built | PASS (assembleDebug) |

## Last good artifact
- `app/build/outputs/apk/debug/app-debug.apk` (scaffold only; superseded).

## Next command
```
cd handback && ./tools/run.sh verify
```
