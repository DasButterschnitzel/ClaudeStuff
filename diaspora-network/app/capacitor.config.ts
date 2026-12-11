import type { CapacitorConfig } from '@capacitor/cli';

// Hodi — Android shell around the shared web app (TanStack Start + React 19,
// built from the Lovable project with `bun run build:mobile`).
// The static SPA bundle (dist-mobile/) is shipped inside the APK (no remote URL),
// so the app shell starts offline and only talks to the shared Supabase backend.
const config: CapacitorConfig = {
  appId: 'media.butterweiche.hodi',
  appName: 'Hodi',
  webDir: 'dist-mobile',
  android: {
    // Only allow https and the app's own origin; no cleartext traffic.
    allowMixedContent: false,
    captureInput: true,
    webContentsDebuggingEnabled: false,
  },
  server: {
    androidScheme: 'https',
    // Deep links: custom scheme media.butterweiche.hodi:// (auth callback, events).
    // Verified https App Links need a domain the owner controls (not decided yet).
  },
  plugins: {
    SplashScreen: {
      launchShowDuration: 1200,
      launchAutoHide: true,
      backgroundColor: '#2D2A86',
      androidSplashResourceName: 'splash',
      showSpinner: false,
    },
    StatusBar: {
      overlaysWebView: false,
      style: 'DARK',
      backgroundColor: '#2D2A86',
    },
    Keyboard: {
      resize: 'body',
      resizeOnFullScreen: true,
    },
    PushNotifications: {
      presentationOptions: ['badge', 'sound', 'alert'],
    },
  },
};

export default config;
