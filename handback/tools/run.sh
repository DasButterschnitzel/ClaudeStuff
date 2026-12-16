#!/usr/bin/env bash
# Handback task runner. Every command writes evidence under evidence/ or release/out/ and exits non-zero on failure.
# Commands that need hardware, signing identity or licensed media print BLOCKED with the reason and exit 3.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"
GRADLE=(./gradlew --console=plain -q)
OUT="$ROOT/release/out"
EVID="$ROOT/evidence"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/root/android-sdk}}"
BT="$SDK/build-tools/36.1.0"
MASTERS="${HANDBACK_ARTLIST_MASTERS:-/root/artlist-masters}"

log() { printf '\n== %s\n' "$*"; }
blocked() { printf 'BLOCKED: %s\n' "$*"; exit 3; }

web3d() {
  log "web3d: install pinned packages, type-check, bundle"
  (cd web3d && npm ci --no-audit --no-fund >/dev/null && npm run build)
}

l10n_check() {
  log "l10n: sync generated files and check every locale"
  python3 tools/l10n/l10n.py sync
  python3 tools/l10n/l10n.py check --json "$EVID/l10n/check.json"
}

verify() {
  mkdir -p "$EVID/l10n" "$EVID/verify"
  l10n_check
  log "domain + app JVM tests (Robolectric; not a device)"
  "${GRADLE[@]}" :domain:test :app:testDebugUnitTest
  log "lint (debug + release)"
  "${GRADLE[@]}" :app:lintDebug :app:lintRelease
  log "web3d smoke tests (headless Chromium, SwiftShader; not a device GPU)"
  [ -f web3d/dist/overview.js ] || web3d
  (cd web3d && npm test)
  python3 tools/release/collect_tests.py > "$EVID/verify/tests.json"
  echo "verify: PASS"
}

build() {
  mkdir -p "$OUT"
  web3d
  log "release bundle (minified, UNSIGNED) + QA APK (test-signed with the local debug key) + debug APK"
  "${GRADLE[@]}" -Phandback.requireWeb3d=true :app:bundleRelease :app:assembleQa :app:assembleDebug
  cp app/build/outputs/bundle/release/app-release.aab "$OUT/handback-release-UNSIGNED.aab"
  cp app/build/outputs/apk/qa/app-qa.apk "$OUT/handback-qa-TEST-SIGNED.apk"
  cp app/build/outputs/apk/debug/app-debug.apk "$OUT/handback-debug.apk"
  cp app/build/outputs/mapping/release/mapping.txt "$OUT/mapping-release.txt"
  log "bundletool: validate the bundle and build universal APKs from it"
  "${GRADLE[@]}" :app:bundletool -Pargs="validate --bundle=$OUT/handback-release-UNSIGNED.aab" > "$OUT/bundletool-validate.txt"
  # Device-spec style APK set built from the bundle. bundletool signs it with the local debug key, so it is
  # labeled TEST-SIGNED like the QA APK; the bundle itself stays unsigned.
  rm -f "$OUT/handback-from-bundle-TEST-SIGNED.apks"
  "${GRADLE[@]}" :app:bundletool -Pargs="build-apks --bundle=$OUT/handback-release-UNSIGNED.aab --output=$OUT/handback-from-bundle-TEST-SIGNED.apks --aapt2=$BT/aapt2"
  "${GRADLE[@]}" :app:bundletool -Pargs="get-size total --apks=$OUT/handback-from-bundle-TEST-SIGNED.apks --dimensions=ABI,SCREEN_DENSITY" > "$OUT/bundletool-size.csv"
  (cd "$OUT" && sha256sum handback-* mapping-release.txt > SHA256SUMS)
  cat "$OUT/SHA256SUMS"
}

offline_install_test() {
  mkdir -p "$EVID/release"
  log "static offline checks on the built artifacts"
  python3 tools/release/audit.py offline --out "$EVID/release/offline-static.json"
  if command -v adb >/dev/null 2>&1 && adb get-state >/dev/null 2>&1; then
    log "device found: install QA build, cut network, launch, open the example, close"
    adb install -r "$OUT/handback-qa-TEST-SIGNED.apk"
    adb shell svc wifi disable; adb shell svc data disable
    adb shell am start -W -n "$(sed -n "s/^handback.applicationId=//p" gradle.properties).qa/dev.tmp.handback.MainActivity" | tee "$EVID/release/device-launch.txt"
    adb shell svc wifi enable; adb shell svc data enable
  else
    echo '{"gate":"offline_install_device","status":"BLOCKED","reason":"no adb device and no KVM for an emulator in this environment"}' > "$EVID/release/offline-device.json"
    blocked "no Android device or emulator here (no adb device, no /dev/kvm). Static offline checks ran; see evidence/release/offline-static.json"
  fi
}

capture() {
  local locales="$1"
  log "store captures from the real Compose UI (Robolectric native graphics) for: $locales"
  "${GRADLE[@]}" :app:testDebugUnitTest --tests 'dev.tmp.handback.StoreCaptureTest' -Phandback.captureLocales="$locales" -Phandback.capturePromo=true
  python3 tools/release/shots.py "$locales"
}

capture_one_locale() { capture "${1:?usage: run.sh capture-one-locale <play-code>}"; }
capture_all_locales() { capture all; }

store_art() {
  log "icon, feature graphics (headless Chromium)"
  node tools/release/store_art.mjs "${1:-all}"
}

render_review() {
  log "promo review cut: SILENT, 1080x1920, 30 fps, 24 s (no licensed media)"
  node tools/release/promo.mjs --locale "${1:-en-US}" --out "review-only/promo-review-${1:-en-US}.mp4"
}

render_final_with_existing_rights() {
  local rights="$EVID/artlist/rights.json"
  [ -f "$rights" ] || blocked "ARTLIST_BLOCKED: evidence/artlist/rights.json missing"
  python3 tools/release/check_rights.py "$rights" "$MASTERS" || blocked "ARTLIST_BLOCKED: licensed masters missing or checksum mismatch in $MASTERS"
  log "promo finals with the Artlist music bed + token SFX, mixed to -16 LUFS"
  node tools/release/promo.mjs --locale "${1:-all}" --final --masters "$MASTERS"
}

audit() {
  mkdir -p "$EVID/release"
  python3 tools/release/audit.py all --out "$EVID/release/audit.json"
}

a11y() {
  log "accessibility captures: 6 configs (light, dark, 200 % font en/de, en-XA, ar-XB); automated checks, not TalkBack"
  "${GRADLE[@]}" :app:testDebugUnitTest --tests 'dev.tmp.handback.A11yCaptureTest' -Phandback.captureA11y=true
  python3 tools/release/a11y_sheets.py
}

gates() { python3 tools/release/gates.py; local rc=$?; python3 tools/release/gallery.py; return $rc; }

cmd="${1:-help}"; shift || true
case "$cmd" in
  web3d) web3d ;;
  verify) verify ;;
  build) build ;;
  offline-install-test) offline_install_test ;;
  capture-one-locale) capture_one_locale "$@" ;;
  capture-all-locales) capture_all_locales ;;
  store-art) store_art "$@" ;;
  render-review) render_review "$@" ;;
  render-final-with-existing-rights) render_final_with_existing_rights "$@" ;;
  audit) audit ;;
  a11y) a11y ;;
  gates) gates ;;
  *) sed -n '2,3p' "$0"; echo "commands: web3d verify build offline-install-test capture-one-locale <code> capture-all-locales store-art render-review [code] render-final-with-existing-rights [code|all] audit a11y gates (also writes release/gallery.html)" ;;
esac
