// Shared test harness: headless Chromium (real WebGL2 via SwiftShader), the dist files served from
// the exact origin the app uses, and a fake HandbackBridge injected before page scripts run.
import { createHash } from 'node:crypto';
import { readFileSync, readdirSync } from 'node:fs';
import { createRequire } from 'node:module';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const require = createRequire(import.meta.url);
const { chromium } = require('playwright');

export const ROOT = join(dirname(fileURLToPath(import.meta.url)), '..');
export const DIST = join(ROOT, 'dist');
export const EVIDENCE = join(ROOT, '..', 'evidence', 'web3d');
export const ORIGIN = 'https://appassets.androidplatform.net';
export const BASE = `${ORIGIN}/web3d/`;
export const PAGE_URL = `${BASE}index.html`;
export const GL_ARGS = ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'];
const TYPES = { 'index.html': 'text/html; charset=utf-8', 'overview.js': 'text/javascript', 'overview.css': 'text/css' };

export function distFiles() {
  const out = {};
  for (const f of readdirSync(DIST).sort()) {
    const body = readFileSync(join(DIST, f));
    out[f] = { body, bytes: body.length, sha256: createHash('sha256').update(body).digest('hex') };
  }
  return out;
}

export async function launch() {
  return chromium.launch({ args: GL_ARGS });
}

/** Runs in the page before any page script: a stand-in for androidx addWebMessageListener's object. */
function initScript(opts) {
  const out = [];
  class FakeBridge extends EventTarget {
    constructor() {
      super();
      this.onmessage = null;
    }
    postMessage(s) {
      out.push({ t: performance.now(), s: String(s) });
    }
  }
  const bridge = new FakeBridge();
  Object.defineProperty(window, 'HandbackBridge', { value: bridge, writable: false, configurable: false });
  Object.defineProperty(window, '__hbOut', { value: out });
  Object.defineProperty(window, '__hbDeliver', {
    value: (data) => {
      window.__hbDeliveredAt = performance.now();
      const ev = new MessageEvent('message', { data });
      if (typeof bridge.onmessage === 'function') bridge.onmessage(ev);
      bridge.dispatchEvent(ev);
    },
  });
  if (opts.test) window.__HB_TEST__ = true;
}

/**
 * Opens a page at the app origin. Every request is recorded; anything other than the three dist
 * files is answered 404 / aborted and recorded as a violation.
 */
export async function openPage(browser, { width, height, bridge = true, test = true, files, touch = false }) {
  const context = await browser.newContext({ viewport: { width, height }, deviceScaleFactor: 1, serviceWorkers: 'block', hasTouch: touch, isMobile: false });
  const log = { requests: [], violations: [], pageErrors: [], consoleErrors: [], console: [] };
  context.on('request', (r) => log.requests.push(r.url()));
  await context.route('**/*', async (route) => {
    const url = route.request().url();
    if (url.startsWith(BASE)) {
      const name = url.slice(BASE.length).split(/[?#]/)[0];
      if (Object.prototype.hasOwnProperty.call(files, name) && TYPES[name]) {
        return route.fulfill({ status: 200, contentType: TYPES[name], body: files[name].body });
      }
      log.violations.push(`404 ${url}`);
      return route.fulfill({ status: 404, contentType: 'text/plain', body: '' });
    }
    log.violations.push(`blocked ${url}`);
    return route.abort('blockedbyclient');
  });
  const page = await context.newPage();
  page.on('pageerror', (e) => log.pageErrors.push(String(e)));
  page.on('console', (m) => {
    log.console.push(`${m.type()}: ${m.text()}`);
    if (m.type() === 'error') log.consoleErrors.push(m.text());
  });
  if (bridge) await page.addInitScript(initScript, { test });
  return { context, page, log };
}

export async function outbound(page) {
  return page.evaluate(() => window.__hbOut.map((m) => ({ t: m.t, s: m.s })));
}

export async function deliver(page, data) {
  await page.evaluate((d) => window.__hbDeliver(d), data);
}

/** Waits for an outbound message matching type (and rev, if given) beyond index `from`. */
export async function waitMsg(page, type, { rev, from = 0, timeout = 15000, extra } = {}) {
  const handle = await page.waitForFunction(
    ({ type, rev, from, extra }) => {
      const list = window.__hbOut;
      for (let i = from; i < list.length; i++) {
        let o;
        try {
          o = JSON.parse(list[i].s);
        } catch {
          continue;
        }
        if (o.type !== type) continue;
        if (rev !== undefined && o.rev !== rev) continue;
        if (extra && Object.keys(extra).some((k) => o[k] !== extra[k])) continue;
        return { index: i, t: list[i].t, raw: list[i].s, msg: o };
      }
      return null;
    },
    { type, rev, from, extra },
    { timeout, polling: 25 },
  );
  return handle.jsonValue();
}

export const uuid = (n) => `${n.toString(16).padStart(8, '0')}-7d4e-4b8a-9c21-${(0x5e6f7a8b9c00 + n).toString(16)}`;
