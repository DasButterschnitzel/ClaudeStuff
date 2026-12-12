> DRAFT — not legal advice. Prepared with AI assistance as a starting point. Must be reviewed and adapted by a qualified lawyer admitted in Germany before publication. Status: [DRAFT v0.1, 2026-12-11]

# Cookie & Device Storage Policy — Hodi

**Version:** 0.1 (draft) · **Effective date:** [EFFECTIVE_DATE]

> **Reviewer notes (remove before publishing)**
> - Legal framework: § 25 TDDDG (Telekommunikation-Digitale-Dienste-Datenschutz-Gesetz, formerly TTDSG). It applies to **any** storage of or access to information on the user's device: cookies, localStorage, sessionStorage, IndexedDB, Cache Storage/service workers, Android app storage (SharedPreferences, Capacitor Preferences) and SDK identifiers. Subsequent processing of the data is governed by the GDPR.
> - Design decision (`docs/tech/lovable-project-knowledge.md`): **no third-party trackers or analytics**, and the Google Sign-In script loads only when the user clicks it. If that holds, **no consent banner is needed** at launch.
> - The frontend is being built in Lovable and was not available in the repository. Every storage key below must be checked against the production build (browser DevTools → Application; Android: inspect WebView storage and SharedPreferences). Items marked `[CONFIRM: …]` are expected but not verified.
> - The TDDDG was reportedly amended on 10 March 2026. [VERIFY: whether § 25 changed]

---

## 1. Summary

**Hodi does not use cookies or similar technologies for analytics, advertising or tracking.**

We store only what is **strictly necessary** to provide the Service you asked for: keeping you signed in, and remembering choices you made, such as dark mode. Under § 25(2) No. 2 TDDDG this does not require consent. We will **ask for your consent before** we ever store or read anything that is not strictly necessary.

## 2. What "device storage" means

When you use Hodi in a browser, as an installed web app (PWA) or in the Android app, small pieces of information can be stored on your device. Examples are cookies, browser storage ("localStorage"), caches, and app storage on Android. The law treats all of these the same way as cookies.

## 3. What we store on your device

| # | Name or key | Type | Set by | Purpose | How long | Legal basis | Status |
|---|---|---|---|---|---|---|---|
| 1 | `sb-[SUPABASE_PROJECT_REF]-auth-token` | localStorage (web/PWA); WebView storage (Android) | Hodi (authentication library of our hosting provider, first party) | Keeps you signed in. Contains a short-lived access token, a refresh token and basic account information (user ID, email). | Until you sign out. The access token renews automatically while you use Hodi. [CONFIRM: access-token lifetime and refresh-token expiry settings] | § 25(2) No. 2 TDDDG; Art. 6(1)(b) GDPR | [CONFIRM: key name in production build] |
| 2 | `sb-[SUPABASE_PROJECT_REF]-auth-token-code-verifier` | localStorage | Hodi (authentication library) | Protects the Google sign-in process (PKCE). Only used if you sign in with Google. | Deleted after sign-in completes | § 25(2) No. 2 TDDDG | [CONFIRM: present only if Google Sign-In uses the PKCE flow] |
| 3 | [CONFIRM: THEME_STORAGE_KEY] | localStorage | Hodi | Remembers light, dark or system theme so the app doesn't flash the wrong colours before your account settings load | Until you change it or clear storage | § 25(2) No. 2 TDDDG (stores a choice you made) [LAWYER: confirm classification of preference storage] | [CONFIRM] |
| 4 | [CONFIRM: preference keys, e.g. reduced motion and language] | localStorage or Capacitor Preferences (Android) | Hodi | Remembers accessibility and language choices on this device | Until changed or cleared | § 25(2) No. 2 TDDDG | [CONFIRM: whether stored locally or only in your account settings] |
| 5 | [CONFIRM: Capacitor Preferences keys] | Android app storage (SharedPreferences) | Hodi Android app | App settings needed for the app to work, e.g. [CONFIRM] | Until you uninstall the app or clear its storage | § 25(2) No. 2 TDDDG | [CONFIRM: the app includes the `@capacitor/preferences` plugin; list what it stores] |
| 6 | Service worker and Cache Storage | Browser cache | Hodi (PWA only) | Stores the app's own files (code, icons, fonts) so the web app loads quickly and works offline | Until the app updates or you clear storage | § 25(2) No. 2 TDDDG | [CONFIRM: whether the PWA registers a service worker; what it caches. It must not cache private API responses.] |
| 7 | Map tile cache | Browser cache | Map library (maplibre-gl) | May cache map images you have already loaded | Browser-controlled | § 25(2) No. 2 TDDDG | [CONFIRM: whether maplibre-gl uses Cache Storage in the production build] |
| 8 | Push token and Firebase installation ID (Android); Web Push subscription (browser) | App storage / browser push subscription | Hodi with Google Firebase Cloud Messaging | Delivers push notifications to your device | Only created **after you switch on push notifications**, and only once our push service is configured. Deleted from our server when you switch push off or delete your account. | § 25(2) No. 2 TDDDG after your opt-in; we also record your opt-in [LAWYER: consent under § 25(1) instead?] | Not active yet (push service not configured) |
| 9 | Google sign-in cookies | Cookies on Google's domains | Google | Lets you sign in with your Google account | Set by Google under its own policy | You start this yourself by tapping "Continue with Google". The Google script is **not loaded** before you tap it. | [CONFIRM: lazy loading in production] |

**Session-only storage:** the app may keep temporary interface state (for example an unsent draft or the current tab) in sessionStorage or memory, and it is removed when you close the tab. [CONFIRM: sessionStorage use and contents]

## 4. What we do not use

- No analytics or statistics tools (e.g. no Google Analytics, no Firebase Analytics).
- No advertising cookies, tracking pixels or social media plug-ins that track you.
- No device fingerprinting.
- No access to your Android advertising ID. [CONFIRM: no AD_ID permission in the merged Android manifest]
- No access to your device's location, contacts or files. You choose photos through the system photo picker.

## 5. Connections to third-party servers (not device storage)

Some features load content from other servers. This is not device storage, but your IP address is transmitted:
- **Map tiles:** when you open the map, your device loads map tiles from **OpenFreeMap** (`tiles.openfreemap.org`); the map data comes from OpenStreetMap (© OpenStreetMap contributors). The tile server receives your IP address and the map area you view. The map does not use your device's location. [OPENFREEMAP_OPERATOR_DETAILS]
- **Fonts:** our fonts are self-hosted: they are delivered from our own servers (or bundled in the Android app), so no font provider such as Google Fonts receives your data. [CONFIRM: the switch to self-hosted fonts is complete in the production web app and Android build]
- **Google Sign-In:** only when you choose it (see row 9).
- **Links** to external websites (e.g. ticket shops, online event links) connect you to those sites only when you open them.

See the Privacy Policy for details.

## 6. If we ever add optional technologies

If we ever want to use optional technologies, such as privacy-friendly usage statistics, we will first:
1. update this policy;
2. ask for your consent with a clear choice: **"Accept" and "Reject" will be equally easy**, and nothing optional is pre-selected;
3. record your choice (our system has a consent record type reserved for analytics); and
4. let you change your mind at any time in **Settings → Data & privacy**, as easily as you gave consent.

Until then, nothing optional is stored, and no banner is shown.

## 7. How to control device storage

- **Signing out** removes your session from the device.
- **Browser:** you can delete site data for Hodi in your browser settings. Doing so signs you out and resets your device preferences.
- **Android:** Settings → Apps → Hodi → Storage → Clear storage. Uninstalling the app removes all its local data. **Uninstalling does not delete your Hodi account.** See our Account Deletion Policy.
- **Push notifications:** turn them off in Hodi's settings or in your device's notification settings.

## 8. Contact

Questions: [PRIVACY_EMAIL]. Controller: [OPERATOR_LEGAL_NAME], [OPERATOR_ADDRESS].

---

### Verification checklist for the developer (remove before publishing)

- [ ] Open the production web app in a fresh browser profile, sign up, use every feature and sign out. Export the list of all cookies, localStorage, sessionStorage, IndexedDB and Cache Storage entries. Update the table.
- [ ] Confirm no request goes to `fonts.googleapis.com`, `fonts.gstatic.com`, `www.google-analytics.com`, `googletagmanager.com` or any other third-party domain except the hosting backend, OpenFreeMap tiles and (only after the click) Google sign-in.
- [ ] Android: inspect the merged manifest for `com.google.android.gms.permission.AD_ID`. Confirm Firebase Analytics is not included and data collection is disabled.
- [ ] Confirm the Google Sign-In script loads only after the user taps the button.
- [ ] If any optional item exists, implement a consent tool before launch.

---

**Changelog:** 2026-12-11: aligned with backend and frontend contract (self-hosted fonts, no Google Fonts requests, pending confirmation in the production build; OpenFreeMap tile host with OpenStreetMap data; map uses no device location).
