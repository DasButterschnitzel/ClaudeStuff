import type { CapacitorConfig } from '@capacitor/cli';

// Hodi — Android shell around the shared React/Vite web app.
// The web bundle (dist/) is shipped inside the APK (no remote URL), so the
// app starts offline-capable and only talks to the shared Supabase backend.
const config: CapacitorConfig = {
  appId: 'media.butterweiche.hodi',
  appName: 'Hodi',
  webDir: 'dist',
  android: {
    // Only allow https and the app's own origin; no cleartext traffic.
    allowMixedContent: false,
    captureInput: true,
    webContentsDebuggingEnabled: false,
  },
  server: {
    androidScheme: 'https',
    // Deep links (https://joinhodi.com/...) are handled via App Links in AndroidManifest.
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
