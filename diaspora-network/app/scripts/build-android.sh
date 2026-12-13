#!/usr/bin/env bash
# Build the Hodi Android app from a checkout of the Lovable web project.
#
#   app/scripts/build-android.sh <path-to-web-project> [debug|release|all]
#
# Needs: bun (or npm), Node >= 24 for the Capacitor 9 CLI, JDK 21, Android SDK
# (compileSdk 37) with ANDROID_HOME/ANDROID_SDK_ROOT set.
# Environment (never commit these values; the publishable key is public by
# design but still comes from the build environment, not the repo):
#   VITE_SUPABASE_URL, VITE_SUPABASE_PUBLISHABLE_KEY, VITE_SUPABASE_PROJECT_ID
# Release signing (optional; without it the release AAB/APK is unsigned):
#   HODI_UPLOAD_STORE_FILE, HODI_UPLOAD_STORE_PASSWORD, HODI_UPLOAD_KEY_ALIAS,
#   HODI_UPLOAD_KEY_PASSWORD  (see docs/tech/android-build.md)
# Versioning (optional): HODI_VERSION_CODE (integer), HODI_VERSION_NAME
set -euo pipefail

WEB_DIR="${1:?usage: build-android.sh <path-to-web-project> [debug|release|all]}"
MODE="${2:-debug}"
APP_DIR="$(cd "$(dirname "$0")/.." && pwd)"

for v in VITE_SUPABASE_URL VITE_SUPABASE_PUBLISHABLE_KEY; do
  [ -n "${!v:-}" ] || { echo "missing env $v" >&2; exit 1; }
done

echo "== web bundle (build:mobile) from $WEB_DIR"
( cd "$WEB_DIR"
  if command -v bun >/dev/null 2>&1; then bun install --frozen-lockfile || bun install; bun run build:mobile
  else npm install && npm run build:mobile; fi )
[ -f "$WEB_DIR/dist-mobile/index.html" ] || { echo "dist-mobile/index.html not produced" >&2; exit 1; }

echo "== copy bundle into the Capacitor project"
rm -rf "$APP_DIR/dist-mobile"
cp -R "$WEB_DIR/dist-mobile" "$APP_DIR/dist-mobile"
# The bundle must not reference a localhost dev server or ship source maps.
if grep -rqs "localhost:" "$APP_DIR/dist-mobile"/*.html; then echo "bundle references localhost" >&2; exit 1; fi
find "$APP_DIR/dist-mobile" -name '*.map' -delete

echo "== cap sync"
( cd "$APP_DIR" && npm install --no-audit --no-fund && npx cap sync android )

GRADLE_ARGS=()
[ -n "${HODI_VERSION_CODE:-}" ] && GRADLE_ARGS+=("-PhodiVersionCode=$HODI_VERSION_CODE")
[ -n "${HODI_VERSION_NAME:-}" ] && GRADLE_ARGS+=("-PhodiVersionName=$HODI_VERSION_NAME")

cd "$APP_DIR/android"
case "$MODE" in
  debug)   ./gradlew --no-daemon "${GRADLE_ARGS[@]}" assembleDebug ;;
  release) ./gradlew --no-daemon "${GRADLE_ARGS[@]}" bundleRelease assembleRelease ;;
  all)     ./gradlew --no-daemon "${GRADLE_ARGS[@]}" assembleDebug bundleRelease assembleRelease ;;
  *) echo "unknown mode $MODE" >&2; exit 1 ;;
esac

echo "== outputs"
find app/build/outputs -name '*.apk' -o -name '*.aab' | sort
