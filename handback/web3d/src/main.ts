// Entry point. Does nothing but leave a static background when the app's bridge is absent
// (the app then shows its native fallback).

import { App, type BridgeLike } from './app';
import { msgFault } from './protocol';

declare global {
  interface Window {
    HandbackBridge?: BridgeLike;
    __HB_TEST__?: unknown;
    __HB_TEST_HOOK__?: unknown;
  }
}

function main(): void {
  const bridge = window.HandbackBridge;
  if (bridge === undefined || bridge === null || typeof bridge.postMessage !== 'function') return;
  const canvas = document.getElementById('hb');
  if (!(canvas instanceof HTMLCanvasElement)) return;

  let app: App | null = null;
  let reported = false;
  const onError = (): void => {
    if (reported) return;
    reported = true;
    if (app !== null) {
      app.fault('script_error');
      return;
    }
    try {
      bridge.postMessage(msgFault(0, 'script_error'));
    } catch {
      // nothing else to do
    }
  };
  window.addEventListener('error', onError);
  window.addEventListener('unhandledrejection', onError);

  app = new App(canvas, bridge);
  if (!app.start()) return;
  // Test-only, read-only hook; installed only when the test harness sets window.__HB_TEST__.
  if (window.__HB_TEST__ === true) {
    Object.defineProperty(window, '__HB_TEST_HOOK__', { value: app.testHook(), writable: false, configurable: false, enumerable: false });
  }
}

main();
