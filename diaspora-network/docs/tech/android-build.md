# Hodi Android build

Purpose: how the Android app is built, signed and prepared for Google Play, and what has been verified.
Status as of 2026-12-12. See "Build record" at the end for what was actually built.

## 1. What the Android app is

- A Capacitor 9 shell (`app/`) around the same web app that runs in the browser. The web app is built in the Lovable project (TanStack Start + React + TypeScript) with `bun run build:mobile`, which writes a static single-page bundle to `dist-mobile/`. That bundle is copied **into** the APK, so the app starts without a server and only talks to the shared Lovable Cloud (Supabase) backend over HTTPS.
- Application id `media.butterweiche.hodi` (debug builds: `media.butterweiche.hodi.debug`), minSdk 26 (Android 8.0), compileSdk/targetSdk 37.
- Plugins: app, browser, haptics, keyboard, network, preferences, push-notifications, share, splash-screen, status-bar (all Capacitor 9.x).
- Hardening (security review §5.12): no backups and no device-to-device transfer of app data (`allowBackup=false`, `dataExtractionRules`), no cleartext traffic, no mixed content, WebView debugging off, release builds shrunk with R8, FileProvider limited to `Pictures/` and `cache/share/`, only `INTERNET` and `POST_NOTIFICATIONS` permissions (no location, contacts, phone or SMS).
- Deep links: custom scheme `media.butterweiche.hodi://` (auth callback, events). Verified https App Links are prepared in the manifest but commented out until the owner has a production domain (F-12).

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

_To be filled in from the actual build (date, Lovable commit, outputs, sizes, aapt output)._
