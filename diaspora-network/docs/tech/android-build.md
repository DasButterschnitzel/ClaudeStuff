# Hodi Android build

Purpose: how the Android app is built, signed and prepared for Google Play, and what has been verified.
Status as of 2026-12-12. See "Build record" at the end for what was actually built.

## 1. What the Android app is

- A Capacitor 9 shell (`app/`) around the same web app that runs in the browser. The web app is built in the Lovable project (TanStack Start + React + TypeScript) with `bun run build:mobile`, which writes a static single-page bundle to `dist-mobile/`. That bundle is copied **into** the APK, so the app starts without a server and only talks to the shared Lovable Cloud (Supabase) backend over HTTPS.
- Application id `media.butterweich.hodi` (debug builds: `media.butterweich.hodi.debug`), minSdk 26 (Android 8.0), compileSdk/targetSdk 37.
- Plugins: app, browser, haptics, keyboard, network, preferences, push-notifications, share, splash-screen, status-bar (all Capacitor 9.x).
- Hardening (security review §5.12): no backups and no device-to-device transfer of app data (`allowBackup=false`, `dataExtractionRules`), no cleartext traffic, no mixed content, WebView debugging off, release builds shrunk with R8, FileProvider limited to `Pictures/` and `cache/share/`, only `INTERNET` and `POST_NOTIFICATIONS` permissions (no location, contacts, phone or SMS).
- Deep links: custom scheme `media.butterweich.hodi://` (auth callback, events). Verified https App Links are prepared in the manifest but commented out until the owner has a production domain (F-12).

## 2. Prerequisites

| Tool | Version used | Notes |
|---|---|---|
| Node.js | 24.x for the Capacitor 9 CLI | `export PATH=/opt/node24/bin:$PATH` in this environment |
| bun | 1.x | builds the Lovable web project (npm also works) |
| JDK | 21 | |
| Android SDK | platform 37, build-tools 37.0.0 | `ANDROID_HOME` / `ANDROID_SDK_ROOT` |
| Gradle | wrapper in `app/android` | |

Environment variables for the web bundle (from the Lovable project's Cloud settings; the publishable key is public by design but is still not committed):
`VITE_SUPABASE_URL`, `VITE_SUPABASE_PUBLISHABLE_KEY`, `VITE_SUPABASE_PROJECT_ID`.

## 3. Build

```bash
# 1. get the web project (Lovable → GitHub sync, or an export of the Lovable project)
# 2. build
export VITE_SUPABASE_URL=... VITE_SUPABASE_PUBLISHABLE_KEY=... VITE_SUPABASE_PROJECT_ID=...
app/scripts/build-android.sh /path/to/web-project debug      # debug APK
app/scripts/build-android.sh /path/to/web-project release    # release AAB + APK (signed if the upload key is configured)
```

The script runs `build:mobile`, copies `dist-mobile/` into `app/`, deletes source maps, runs `npx cap sync android` and Gradle. Outputs:

- `app/android/app/build/outputs/apk/debug/app-debug.apk`
- `app/android/app/build/outputs/bundle/release/app-release.aab`
- `app/android/app/build/outputs/apk/release/app-release(-unsigned).apk`

Version: `-PhodiVersionCode=<int> -PhodiVersionName=<x.y.z>` (or `HODI_VERSION_CODE` / `HODI_VERSION_NAME` with the script). Every Play upload needs a higher `versionCode`.

## 4. Release signing (owner action)

Google Play uses **Play App Signing**: Google holds the app signing key; the owner keeps an **upload key**. Nothing of this exists yet and nothing may be committed.

1. Create the upload key on a trusted machine (not in this repository):
   `keytool -genkeypair -v -keystore hodi-upload.jks -alias hodi-upload -keyalg RSA -keysize 4096 -validity 10000`
2. Store the keystore and both passwords in a password manager with an offline backup. Losing the upload key means a key-reset request to Google.
3. Provide the values to the build either as environment variables (`HODI_UPLOAD_STORE_FILE`, `HODI_UPLOAD_STORE_PASSWORD`, `HODI_UPLOAD_KEY_ALIAS`, `HODI_UPLOAD_KEY_PASSWORD`) or in `app/android/keystore.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`; the file is git-ignored).
4. `app/scripts/build-android.sh <web> release` → upload `app-release.aab` to a **closed testing** track first.

## 5. Google Play preparation (owner approval required; nothing has been submitted)

- Developer account: not created (one-time fee; owner decision). Organisation accounts need a D-U-N-S number and verified operator details (blocked on the operator data, see `docs/ops/blocker-register.md`).
- Store listing: name "Hodi", short and full description, icon 512×512, feature graphic 1024×500, phone screenshots — sources in `docs/brand/` and the QA screenshots; final screenshots must come from the release build.
- Data safety form: account data (email, username, display name), user content (posts, messages, photos), optional heritage tags (sensitive, consent-based), app activity (in-app interactions for the service only), device identifiers only for push once enabled. No data sold, no ads SDKs, no analytics SDKs, data encrypted in transit, deletion available in the app and on the web (`/delete-account`, see `docs/legal/drafts/account-deletion-policy.md`).
- Content rating questionnaire (user-generated content, user interaction, users can share location: **no**), target audience 18+.
- Policies to link: privacy policy URL (needs the production domain), account deletion URL.
- Push (FCM) needs the owner's Firebase project and `google-services.json` (git-ignored); the app works without it (registration fails silently).

## 6. Verification steps

```bash
aapt dump badging app-debug.apk | head          # package, versions, SDK levels, permissions
apksigner verify --print-certs app-debug.apk     # signature (debug key for debug builds)
unzip -l app-debug.apk | grep assets/public/     # bundled web app present
```

No Android emulator is available in the build environment (no hardware virtualisation), so the app has **not been run on a device or emulator** by us. The plan is to exercise the same web bundle in Chromium with a phone viewport (`docs/qa/testing-report.md`, not written yet). A run on real Android devices (from Android 8.0, the minimum SDK 26, to the current release) is a launch checklist item.

## 7. Build record

> **App ID corrected on 2026-12-13.** The builds below were made under the earlier app ID, which misspelled the operator (an extra "e"; listed as "old app ID"). The project now uses `media.butterweich.hodi` (debug: `media.butterweich.hodi.debug`). Android treats this as a different app, so a new build does **not** update an installed older "Hodi Dev". Uninstall the old one first.

### 7.1 Dry run, 2026-12-12 00:25 UTC — pipeline check, **not the finished app**

Purpose: prove that the whole pipeline works end to end. The web app was at Lovable commit `4e1883b` (step 2A: sign-up/sign-in, onboarding, profiles, settings, admin guard, legal shells). Feed, communities, events, messaging, notifications and the Admin Center were **not wired yet** in that commit, so this build is not a testable Hodi release and was not distributed.

| Item | Result |
|---|---|
| Web source | 187 files of the Lovable project at `4e1883b`, copied through the Lovable read API (no git access to the Lovable repository). Checks on the copy: `bun install --frozen-lockfile` OK (lockfile and `package.json` consistent), `tsc --noEmit` 0 errors, Lovable's vitest suite 30/30 passed, ESLint 1 formatting error that is identical in the Lovable original. The copy was **not byte-compared** with Lovable's git; connecting the Lovable project to GitHub (owner action) would remove this gap. |
| `bun run build:mobile` | OK, `dist-mobile/` 3.4 MB, no source maps, no `localhost` reference |
| `npx cap sync android` + Gradle 9.8.2 (`assembleDebug bundleRelease assembleRelease`) | BUILD SUCCESSFUL in 1 min 30 s |
| `app-debug.apk` | 8,638,306 bytes; package old app ID + `.debug`, label "Hodi Dev", versionCode 1, versionName `0.2.0-dryrun-debug`, minSdk 26, targetSdk 37, compileSdk 37; signed with the Android **debug** key (`apksigner verify`: V2 signer CN=Android Debug) |
| `app-release-unsigned.apk` | 3,267,805 bytes; old app ID, label "Hodi"; **unsigned** (`apksigner`: DOES NOT VERIFY — expected without an upload key); merged manifest: `allowBackup=false`, `usesCleartextTraffic=false`, `dataExtractionRules` set, no `debuggable` flag |
| `app-release.aab` | 4,051,720 bytes; **unsigned** (no upload key exists; Play would reject it until signed, see §4) |
| Permissions (merged manifest) | INTERNET, POST_NOTIFICATIONS, VIBRATE, ACCESS_NETWORK_STATE, WAKE_LOCK, `com.google.android.c2dm.permission.RECEIVE`; no location, contacts, camera or storage |
| Bundled web app | 140 files under `assets/public/`, `index.html` title "Hodi — Find your people", 0 source maps |
| Browser boot check (same `dist-mobile/`, Chromium, Pixel 7 profile) | `/`, `/auth/sign-in`, `/legal/privacy` render; `/home` and `/admin` redirect a signed-out visitor to `/auth/sign-in`; 0 console errors, 0 failed requests |
| On a device or emulator | **Not run** (no emulator or device available, see §6) |

The outputs are build artefacts in `app/android/app/build/outputs/` (git-ignored); nothing was uploaded anywhere.

### 7.2 Build of the finished web app, 2026-12-12 09:25 UTC

Web app at Lovable commit `70da29dc` (end of step 2C: feed, communities, events, map, messages, notifications, Admin Center, native bridge, account deletion). This is the first build of the complete app. It was **not distributed** and has **not been run on a device**.

| Item | Result |
|---|---|
| Web source | The step-2B copy plus the 104 files changed in step 2C (one file deleted), copied through the Lovable read API at `70da29dc`; not byte-compared with Lovable's git (same gap as §7.1, closed by connecting Lovable to GitHub, OB-29). |
| Dependencies | `bun install` added 59 packages, all within the 24-hour release-age guard of `bunfig.toml`. **Correction (2026-12-12, later):** an earlier version of this row said Lovable's `bun.lock` at `70da29dc` lacked the packages added in 2C. That was wrong: the comparison used a copy of the lockfile saved before step 2C. Lovable's `bun.lock` at `70da29dc` and at `ed5c51d` (identical) lists all of them (e.g. `@capacitor/browser@9.0.2`, `maplibre-gl@6.22.0`, `qrcode@1.5.4`); the non-frozen install here only moved one transitive package (`@maplibre/vt-pbf` 4.3.3 → 4.3.4). The rebuild after the fix pass used Lovable's lockfile with `--frozen-lockfile` (§7.3). `@capacitor/core` resolves to 9.1.1 in the web app and 9.2.x in the native project (same major version). |
| Checks on the web source | `tsc --noEmit` 0 errors; vitest **62/62** passed (6 files); ESLint 0 errors, 11 warnings (fast-refresh hints in generated UI components) |
| `bun run build:mobile` | OK, `dist-mobile/` 5.6 MB, 223 files, no source maps, no `localhost` reference |
| `build-android.sh … all` (`npx cap sync android` + Gradle, `HODI_VERSION_CODE=2`, `HODI_VERSION_NAME=0.2.0`) | BUILD SUCCESSFUL in 2 min 39 s; no tracked file changed |
| `app-debug.apk` | 9,493,168 bytes; old app ID + `.debug`, "Hodi Dev", versionCode 2, versionName `0.2.0-debug`; signed with the Android **debug** key (APK Signature Scheme v2, CN=Android Debug) |
| `app-release-unsigned.apk` | 3,924,639 bytes; old app ID, "Hodi", versionCode 2, versionName `0.2.0`, minSdk 26, targetSdk 37; **unsigned** (no upload key); `allowBackup=false`, `usesCleartextTraffic=false`, `dataExtractionRules` set, not debuggable |
| `app-release.aab` | 4,762,177 bytes; **unsigned** |
| Permissions | INTERNET, POST_NOTIFICATIONS, VIBRATE, ACCESS_NETWORK_STATE, WAKE_LOCK, `com.google.android.c2dm.permission.RECEIVE` (plus the app's own non-exported receiver permission); no location, contacts, camera, microphone or storage permission |
| Exported components | `MainActivity` (launcher and app links), Firebase's instance-ID receiver (guarded by `c2dm.permission.SEND`) and AndroidX ProfileInstaller (guarded by `DUMP`); everything else `exported=false` |
| Native plugins in the APK | app, browser, filesystem, haptics, keyboard, network, preferences, push-notifications, share, splash-screen, status-bar |
| Bundled web app | 225 files under `assets/public/`, title "Hodi — Find your people", 0 source maps, no `service_role` string |
| The same `dist-mobile/` in a browser | 12 user journeys against the live backend passed in Chromium with the Pixel 7 profile ([`../qa/testing-report.md`](../qa/testing-report.md) §4) |
| On a device or emulator | **Not run**: no emulator or device in this environment (OB-26). Native-only behaviour (back button, status bar, splash, keyboard resize, offline banner, share sheet, haptics, push) is therefore **untested**. Push also needs a Firebase project and `google-services.json` (owner action). |

### 7.3 Build after the QA fix pass, 2026-12-12 10:25 UTC

Web app at Lovable commit `ed5c51d` (the step-2C app plus the QA fix pass for F-30, F-31 and Q1–Q7). **Current build.** It was **not distributed** and has **not been run on a device**.

| Item | Result |
|---|---|
| Web source | The §7.2 copy plus the 19 files changed in the fix pass, copied through the Lovable read API at `ed5c51d` (line counts checked; not byte-compared with Lovable's git, OB-29); `bun.lock` taken unchanged from Lovable |
| Dependencies | `bun install --frozen-lockfile` from Lovable's lockfile: OK (746 packages) |
| Checks on the web source | `tsc --noEmit` 0 errors; vitest **67/67** passed (7 files); ESLint 0 errors, 11 warnings (unchanged) |
| `bun run build:mobile` | OK, `dist-mobile/` 5.6 MB, 224 files. The backend URL and publishable key must be in the environment (`VITE_SUPABASE_URL`, `VITE_SUPABASE_PUBLISHABLE_KEY`); a first build without them produced a bundle that showed only an error page and was discarded |
| `build-android.sh … all` (`HODI_VERSION_CODE=3`, `HODI_VERSION_NAME=0.3.0`) | BUILD SUCCESSFUL in 1 min 44 s; no tracked file changed |
| `app-debug.apk` | 9,496,225 bytes; old app ID + `.debug`, "Hodi Dev", versionCode 3, versionName `0.3.0-debug`; debug key (APK Signature Scheme v2, CN=Android Debug) |
| `app-release-unsigned.apk` | 3,927,664 bytes; old app ID, "Hodi", versionCode 3, versionName `0.3.0`, minSdk 26, targetSdk 37; **unsigned**; `allowBackup=false`, `usesCleartextTraffic=false`, `dataExtractionRules` set, not debuggable |
| `app-release.aab` | 4,765,245 bytes; **unsigned** |
| Permissions, exported components, plugins | Same as §7.2 (checked again: no location permission; exported only `MainActivity`, the Firebase instance-ID receiver and ProfileInstaller; the same 11 plugins) |
| Bundled web app | 226 files under `assets/public/`, title "Hodi — Find your people", 0 source maps, no `service_role` string; contains the fix-pass texts ("This invite link isn't valid or has expired.", "A different moderator must review this appeal.") |
| The same `dist-mobile/` in a browser | The fix-pass journeys passed against the live backend ([`../qa/testing-report.md`](../qa/testing-report.md) §4.2) |
| On a device or emulator | **Not run** (OB-26), as in §7.2 |

The outputs are build artefacts in `app/android/app/build/outputs/` (git-ignored); nothing was uploaded to Google Play or anywhere else.
