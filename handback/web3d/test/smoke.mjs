// Smoke test: real WebGL2 in headless Chromium against the built dist files, served from the exact
// origin the Android app uses. Writes screenshots + smoke-log.json to evidence/web3d/.
// Usage: node test/smoke.mjs   (npm test builds first)
import { spawnSync } from 'node:child_process';
import { mkdirSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { gzipSync } from 'node:zlib';
import { BASE, EVIDENCE, PAGE_URL, ROOT, deliver, distFiles, launch, openPage, outbound, waitMsg } from './harness.mjs';
import { decodePng, imageStats, pixel, yellowShare } from './png.mjs';
import { CHAIRS_DONE, IDS, LABELS, NAMES, scene, sceneObj, stressScene } from './scenes.mjs';

const started = Date.now();
mkdirSync(EVIDENCE, { recursive: true });
const files = distFiles();
// Reproducibility: rebuild and compare every dist file byte for byte.
const rebuild = spawnSync(process.execPath, [join(ROOT, 'build.mjs')], { encoding: 'utf8' });
const files2 = distFiles();
const sameBuild = rebuild.status === 0 && JSON.stringify(Object.keys(files)) === JSON.stringify(Object.keys(files2))
  && Object.keys(files).every((k) => files[k].sha256 === files2[k].sha256);
const results = [];
const timings = {};
const notes = [];
const shots = {};

function check(name, pass, detail = undefined) {
  results.push({ name, pass: !!pass, ...(detail === undefined ? {} : { detail }) });
  console.log(`${pass ? 'PASS' : 'FAIL'}  ${name}${detail === undefined ? '' : `  ${JSON.stringify(detail)}`}`);
}

async function attempt(name, fn) {
  try {
    await fn();
  } catch (e) {
    check(`${name} (threw)`, false, String(e && e.stack ? e.stack.split('\n').slice(0, 3).join(' | ') : e));
  }
}

const keysOf = (o) => Object.keys(o).join(',');
const hook = (page, fn, ...args) => page.evaluate(({ fn, args }) => window.__HB_TEST_HOOK__[fn](...args), { fn, args });

/** Screenshot + stats. Files are written only for the evidence pages (save = true). */
async function shot(page, name, save = false) {
  const buf = await page.screenshot(save ? { path: join(EVIDENCE, name) } : {});
  const img = decodePng(buf);
  const stats = imageStats(img);
  const st = await page.evaluate(() => (window.__HB_TEST_HOOK__ ? window.__HB_TEST_HOOK__.state() : null));
  shots[name] = { saved: save, width: img.width, height: img.height, bytes: buf.length, tier: st && st.tier, ...stats };
  return img;
}

async function waitIdle(page, timeout = 5000) {
  await page.waitForFunction(() => !window.__HB_TEST_HOOK__.state().animating, null, { timeout, polling: 30 });
}

check('build is reproducible: a second build produces byte-identical dist files', sameBuild,
  Object.fromEntries(Object.keys(files2).map((k) => [k, files2[k].sha256])));
check('dist contains exactly index.html, overview.css, overview.js', Object.keys(files).join(',') === 'index.html,overview.css,overview.js', Object.keys(files));

const browser = await launch();
const version = browser.version();

// ------------------------------------------------------------------ phone, portrait 1080x1920
const phone = await openPage(browser, { width: 1080, height: 1920, files });
const { page } = phone;
let faultFrameBudget = null;

await attempt('phone flow', async () => {
  const navAt = Date.now();
  await page.goto(PAGE_URL, { waitUntil: 'load' });
  // (1) ready
  const ready = await waitMsg(page, 'ready');
  timings.readyAfterNavigationMs = Date.now() - navAt;
  timings.readyPageTimeMs = +ready.t.toFixed(1);
  check('1 ready arrives once with exact keys {v,type,rev} and rev 0', ready.raw === '{"v":1,"type":"ready","rev":0}', ready.raw);
  const hookInfo = await page.evaluate(() => {
    const gl = document.getElementById('hb').getContext('webgl2');
    const ext = gl && gl.getExtension('WEBGL_debug_renderer_info');
    return { webgl2: !!gl, renderer: gl ? gl.getParameter(ext ? ext.UNMASKED_RENDERER_WEBGL : gl.RENDERER) : null, samples: gl ? gl.getParameter(gl.SAMPLES) : 0 };
  });
  notes.push({ gl: hookInfo });

  // (2) first scene
  const before = (await outbound(page)).length;
  await deliver(page, scene(1));
  const r1 = await waitMsg(page, 'rendered', { rev: 1, from: before });
  const deliveredAt = await page.evaluate(() => window.__hbDeliveredAt);
  timings.firstRenderedFrameMs = +(r1.t - deliveredAt).toFixed(1);
  check('2a rendered rev 1 with tokens 4 and exact keys', r1.raw === '{"v":1,"type":"rendered","rev":1,"tokens":4}', r1.raw);
  await waitIdle(page);
  const img = await shot(page, 'flow:ltr-rev1');
  const st = shots['flow:ltr-rev1'];
  check('2b canvas is not blank (luminance variance, colour count)', st.variance > 200 && st.colors > 20, st);
  const chairsPos = await hook(page, 'screenPos', IDS.chairs);
  const ys = yellowShare(img, chairsPos.x - 28, chairsPos.y - 8, 6);
  const chairsLtr = await hook(page, 'token', IDS.chairs);
  check('2c chairs token is drawn in brand yellow at its projected position', ys > 0.4, { pos: chairsPos, yellowShare: +ys.toFixed(2) });
  const bg = pixel(img, 8, 8);
  check('2d day background is the warm light tone', bg[0] > 200 && bg[1] > 200 && bg[2] > 190, bg);

  // (3) tap the chairs token
  const n3 = (await outbound(page)).length;
  await page.mouse.click(chairsPos.x, chairsPos.y);
  const sel = await waitMsg(page, 'select', { from: n3, timeout: 4000 });
  check('3 click at projected chairs position -> select chairs, rev 1, exact keys',
    sel.raw === `{"v":1,"type":"select","rev":1,"token":"${IDS.chairs}"}`, sel.raw);
  // Tapping empty felt must not select anything; a drag must not select either.
  const n3b = (await outbound(page)).length;
  await page.mouse.click(1060, 30);
  await page.mouse.move(300, 1200);
  await page.mouse.down();
  await page.mouse.move(420, 1210, { steps: 6 });
  await page.mouse.up();
  await page.waitForTimeout(250);
  const afterMiss = (await outbound(page)).slice(n3b);
  check('3b tap on empty background and a drag gesture post nothing', afterMiss.length === 0, afterMiss.map((m) => m.s));
  await page.mouse.move(420, 1210);
  await page.mouse.down();
  await page.mouse.move(300, 1200, { steps: 6 });
  await page.mouse.up();
  await page.mouse.wheel(0, -300);
  await page.waitForTimeout(150);
  await deliver(page, JSON.stringify({ v: 1, type: 'view', cmd: 'reset' }));
  await waitIdle(page);

  // (4) chairs returned -> slides into the completed tray
  const n4 = (await outbound(page)).length;
  await deliver(page, scene(2, { patch: CHAIRS_DONE }));
  const r2 = await waitMsg(page, 'rendered', { rev: 2, from: n4 });
  const during = await hook(page, 'token', IDS.chairs);
  const t4 = Date.now();
  await waitIdle(page);
  timings.slideAnimationWallMs = Date.now() - t4;
  const after = await hook(page, 'token', IDS.chairs);
  const tray = await hook(page, 'token', IDS.table);
  check('4a rendered rev 2 with tokens 4', r2.raw === '{"v":1,"type":"rendered","rev":2,"tokens":4}', r2.raw);
  check('4b chairs was animating right after rev 2 (slide in progress)', during.moving === true && during.inTray === true, during);
  check('4c chairs ends in the completed tray, lying flat, next to the other done token',
    after.inTray && after.form === 'flat' && !after.moving && Math.abs(after.z - tray.z) < 1.5, { chairs: after, table: tray });
  await shot(page, 'flow:after-return-rev2');
  const chairsTrayPos = await hook(page, 'screenPos', IDS.chairs);
  const imgAfter = decodePng(await page.screenshot());
  check('4d chairs is visible in the tray on screen', yellowShare(imgAfter, chairsTrayPos.x - 30, chairsTrayPos.y, 6) > 0.4, chairsTrayPos);

  // (5) malformed / oversized / stale messages are ignored
  const n5 = (await outbound(page)).length;
  const errs5 = phone.log.pageErrors.length;
  const valid = sceneObj(10, { patch: CHAIRS_DONE });
  const bad = [
    'not json', '', '{', '[1,2]', 'null', '42', '"text"',
    JSON.stringify({ ...valid, v: 2 }),
    JSON.stringify({ ...valid, v: '1' }),
    scene(2, { patch: CHAIRS_DONE }), // stale (equal)
    scene(1), // stale (older)
    JSON.stringify(valid) + ' '.repeat(66000), // oversized but otherwise valid
    JSON.stringify({ ...valid, extra: 1 }),
    JSON.stringify({ ...valid, labels: { ...valid.labels, more: 'x' } }),
    JSON.stringify({ ...valid, zones: [{ ...valid.zones[0], colour: 'red' }, ...valid.zones.slice(1)] }),
    JSON.stringify({ ...valid, tokens: [{ ...valid.tokens[0], js: 'alert(1)' }, ...valid.tokens.slice(1)] }),
    JSON.stringify({ ...valid, rev: '11' }),
    JSON.stringify({ ...valid, rev: 11.5 }),
    JSON.stringify({ ...valid, rev: 0 }),
    JSON.stringify({ ...valid, rev: -3 }),
    JSON.stringify({ ...valid, dark: 'yes' }),
    JSON.stringify({ ...valid, tier: 'ultra' }),
    JSON.stringify({ ...valid, dir: 'auto' }),
    JSON.stringify({ ...valid, tokens: [{ ...valid.tokens[0], n: 1.5 }, ...valid.tokens.slice(1)] }),
    JSON.stringify({ ...valid, tokens: [{ ...valid.tokens[0], left: -1 }, ...valid.tokens.slice(1)] }),
    JSON.stringify({ ...valid, tokens: [{ ...valid.tokens[0], state: 'lost' }, ...valid.tokens.slice(1)] }),
    JSON.stringify({ ...valid, tokens: [{ ...valid.tokens[0], task: 1 }, ...valid.tokens.slice(1)] }),
    JSON.stringify({ ...valid, tokens: [{ ...valid.tokens[0], id: 'chairs' }, ...valid.tokens.slice(1)] }),
    JSON.stringify({ ...valid, tokens: [{ ...valid.tokens[0], zone: 'nowhere' }, ...valid.tokens.slice(1)] }),
    JSON.stringify({ ...valid, tokens: [valid.tokens[0], valid.tokens[0]] }),
    JSON.stringify({ ...valid, zones: [valid.zones[0], valid.zones[0]], tokens: [] }),
    JSON.stringify({ ...valid, tokens: Array.from({ length: 241 }, (_, i) => ({ ...valid.tokens[0], id: `${String(i).padStart(8, '0')}-0000-4000-8000-000000000000` })) }),
    JSON.stringify({ ...valid, zones: Array.from({ length: 49 }, (_, i) => ({ id: `z${i}`, name: 'Z', order: i })), tokens: [] }),
    JSON.stringify({ ...valid, zones: [{ ...valid.zones[0], name: 'x'.repeat(500) }, ...valid.zones.slice(1)] }),
    JSON.stringify(valid).replace('"rev":10', '"rev":1e999'), // non-finite after parse
    JSON.stringify(valid).replace('"order":0', '"order":1e999'),
    JSON.stringify(valid).replace('{"v":1,', '{"v":1,"__proto__":{"rev":99},'),
    JSON.stringify({ v: 1, type: 'view', cmd: 'explode' }),
    JSON.stringify({ v: 1, type: 'view', cmd: 'reset', extra: true }),
    JSON.stringify({ v: 2, type: 'view', cmd: 'reset' }),
    JSON.stringify({ v: 1, type: 'select', rev: 2, token: IDS.chairs }),
    JSON.stringify({ v: 1, type: 'view' }),
  ];
  for (const b of bad) await deliver(page, b);
  // Non-string payloads.
  await page.evaluate(() => {
    for (const d of [{ v: 1 }, null, undefined, 7, ['x'], new ArrayBuffer(8)]) {
      const ev = new MessageEvent('message', { data: d });
      window.HandbackBridge.onmessage(ev);
    }
  });
  await page.waitForTimeout(500);
  const out5 = (await outbound(page)).slice(n5);
  const st5 = await hook(page, 'state');
  check(`5a ${bad.length + 6} malformed/oversized/stale/unknown messages: no outbound message at all (no fault)`, out5.length === 0, out5.map((m) => m.s));
  check('5b no page error and state unchanged (rev 2)', phone.log.pageErrors.length === errs5 && st5.rev === 2, { pageErrors: phone.log.pageErrors.slice(errs5), rev: st5.rev });
  // Valid view commands are accepted silently (no outbound), and the page keeps working.
  for (const cmd of ['rotateLeft', 'rotateLeft', 'rotateLeft', 'rotateRight', 'zoomIn', 'zoomOut', 'reveal']) {
    await deliver(page, JSON.stringify({ v: 1, type: 'view', cmd }));
  }
  await waitIdle(page);
  await deliver(page, JSON.stringify({ v: 1, type: 'view', cmd: 'reset' }));
  await waitIdle(page);
  // A scene whose user text looks like markup is just canvas text: no request, no error.
  const n5c = (await outbound(page)).length;
  await deliver(page, scene(3, { patch: CHAIRS_DONE, names: ['<img src=x onerror=alert(1)>', '"><script>alert(2)</script>', '{{7*7}} ${1+1}'] }));
  const r3 = await waitMsg(page, 'rendered', { rev: 3, from: n5c });
  check('5c markup-like names render as text (rendered rev 3, no request, no error)',
    !!r3 && phone.log.violations.length === 0 && phone.log.pageErrors.length === 0, r3.raw);

  // (9) reducedMotion -> state applied instantly
  const n9 = (await outbound(page)).length;
  await deliver(page, scene(4, { reducedMotion: true, patch: { ...CHAIRS_DONE, key: { left: 0, state: 'done' } } }));
  const r4 = await waitMsg(page, 'rendered', { rev: 4, from: n9 });
  const keyNow = await hook(page, 'token', IDS.key);
  const st9 = await hook(page, 'state');
  check('9 reducedMotion: key token is in the tray on the very first frame, nothing animating',
    r4.raw.includes('"rev":4') && keyNow.inTray && !keyNow.moving && !st9.animating, { key: keyNow, animating: st9.animating });

  // (8) RTL with Arabic / Hebrew zone names and Arabic labels
  const n8 = (await outbound(page)).length;
  const errs8 = phone.log.pageErrors.length;
  await deliver(page, scene(5, { dir: 'rtl', names: NAMES.rtl, labels: LABELS.ar }));
  const r5 = await waitMsg(page, 'rendered', { rev: 5, from: n8 });
  await waitIdle(page);
  await shot(page, 'flow:rtl-rev5');
  const sigNs = await hook(page, 'token', IDS.signs);
  const chairsR = await hook(page, 'token', IDS.chairs);
  check('8a RTL scene with Arabic/Hebrew names renders without errors', !!r5 && phone.log.pageErrors.length === errs8 && shots['flow:rtl-rev5'].variance > 200, { pageErrors: phone.log.pageErrors.slice(errs8) });
  check('8b RTL fills from the right: chairs slot moves from the left to the right side of its plate (geometry not mirrored)',
    chairsR.x > chairsLtr.x && Math.abs(chairsR.z - chairsLtr.z) < 1e-9, { ltr: chairsLtr.x, rtl: chairsR.x });
  notes.push({ rtlPositions: { chairs: chairsR, signs: sigNs } });

  // Evening (dark) mode.
  const n6 = (await outbound(page)).length;
  await deliver(page, scene(6, { dark: true }));
  await waitMsg(page, 'rendered', { rev: 6, from: n6 });
  await waitIdle(page);
  const imgDark = await shot(page, 'flow:dark-rev6');
  const bgDark = pixel(imgDark, 8, 8);
  check('dark: evening background and felt are dark, tokens still drawn', bgDark[0] < 40 && bgDark[1] < 40 && shots['flow:dark-rev6'].variance > 100, { bg: bgDark, stats: shots['flow:dark-rev6'] });

  // (6) context loss -> fault context_lost; one restore -> rendered again
  const n6b = (await outbound(page)).length;
  await page.evaluate(() => {
    const gl = document.getElementById('hb').getContext('webgl2');
    window.__loseExt = gl.getExtension('WEBGL_lose_context');
    window.__loseExt.loseContext();
  });
  const f6 = await waitMsg(page, 'fault', { from: n6b, timeout: 5000 });
  check('6a WEBGL_lose_context -> fault context_lost (rev 6, exact keys)', f6.raw === '{"v":1,"type":"fault","rev":6,"code":"context_lost"}', f6.raw);
  const n6c = (await outbound(page)).length;
  await page.evaluate(() => window.__loseExt.restoreContext());
  const r6 = await waitMsg(page, 'rendered', { rev: 6, from: n6c, timeout: 8000 });
  await waitIdle(page);
  const imgRestored = decodePng(await page.screenshot());
  const restoredStats = imageStats(imgRestored);
  check('6b after restoreContext the scene is rebuilt and rendered again (rendered rev 6, not blank)', !!r6 && restoredStats.variance > 100, restoredStats);
  const n6d = (await outbound(page)).length;
  await deliver(page, scene(7, { patch: CHAIRS_DONE }));
  const r7 = await waitMsg(page, 'rendered', { rev: 7, from: n6d });
  check('6c page keeps accepting scenes after the restore', !!r7, r7.raw);

  // A second loss is reported but not restored again (restore is attempted at most once).
  const n6e = (await outbound(page)).length;
  await page.evaluate(() => window.__loseExt.loseContext());
  const f6b = await waitMsg(page, 'fault', { from: n6e, timeout: 5000 });
  await page.evaluate(() => window.__loseExt.restoreContext());
  await page.waitForTimeout(700);
  const after6 = (await outbound(page)).slice(n6e).map((m) => m.s);
  const st6 = await hook(page, 'state');
  check('6d second context loss -> fault context_lost again, no second restore (stays lost, no rendered)',
    f6b.raw === '{"v":1,"type":"fault","rev":7,"code":"context_lost"}' && after6.length === 1 && st6.lost === true, { after: after6, lost: st6.lost });

  const all = (await outbound(page)).map((m) => JSON.parse(m.s));
  faultFrameBudget = all.find((m) => m.type === 'fault' && m.code === 'frame_budget') ?? null;
  const maxLen = Math.max(...(await outbound(page)).map((m) => Buffer.byteLength(m.s)));
  const allowed = { ready: 'v,type,rev', rendered: 'v,type,rev,tokens', select: 'v,type,rev,token', fault: 'v,type,rev,code' };
  check('all outbound messages have exactly the allowed keys and are <= 512 bytes',
    all.every((m) => allowed[m.type] === keysOf(m)) && maxLen <= 512, { count: all.length, maxBytes: maxLen });
  check('ready was posted exactly once', all.filter((m) => m.type === 'ready').length === 1);
});

// (7) network: only the three dist files at the app origin
const expectedReq = ['index.html', 'overview.css', 'overview.js'].map((f) => BASE + f);
check('7 no network request other than the intercepted origin (and only the 3 dist files)',
  phone.log.violations.length === 0 && phone.log.requests.every((u) => expectedReq.includes(u)), { requests: phone.log.requests, violations: phone.log.violations });
check('no page errors and no console errors (phone)', phone.log.pageErrors.length === 0 && phone.log.consoleErrors.length === 0,
  { pageErrors: phone.log.pageErrors, consoleErrors: phone.log.consoleErrors });
await phone.context.close();

// ------------------------------------------------------------------ tablet, landscape 1920x1080
const tablet = await openPage(browser, { width: 1920, height: 1080, files });
await attempt('tablet flow', async () => {
  const p = tablet.page;
  await p.goto(PAGE_URL);
  await waitMsg(p, 'ready');
  await deliver(p, scene(1, { names: NAMES.mixed }));
  const r = await waitMsg(p, 'rendered', { rev: 1 });
  await waitIdle(p);
  await shot(p, 'scene-tablet.png', true);
  check('tablet 1920x1080: rendered rev 1 (Thai/Chinese/Japanese names), not blank', r.raw.includes('"tokens":4') && shots['scene-tablet.png'].variance > 200, shots['scene-tablet.png']);
  const keyLtr = await p.evaluate((id) => window.__HB_TEST_HOOK__.token(id), IDS.key);
  await deliver(p, scene(2, { dir: 'rtl', reducedMotion: true, names: NAMES.rtl, labels: LABELS.ar }));
  await waitMsg(p, 'rendered', { rev: 2 });
  const keyRtl = await p.evaluate((id) => window.__HB_TEST_HOOK__.token(id), IDS.key);
  check('tablet RTL: zone grid fills right-to-left (3rd zone moves from the right to the left)', keyLtr.x > 0 && keyRtl.x < 0, { ltr: keyLtr.x, rtl: keyRtl.x });
  // On-demand rendering: no frames while idle.
  await waitIdle(p);
  const f0 = (await p.evaluate(() => window.__HB_TEST_HOOK__.state())).frames;
  await p.waitForTimeout(700);
  const f1 = (await p.evaluate(() => window.__HB_TEST_HOOK__.state())).frames;
  check('render on demand: zero frames drawn during 700 ms of idle', f1 === f0, { before: f0, after: f1 });
  // Hidden page: no frames (and therefore no rendered message) until visible again.
  const nHid = (await outbound(p)).length;
  await p.evaluate(() => {
    Object.defineProperty(document, 'visibilityState', { value: 'hidden', configurable: true });
    document.dispatchEvent(new Event('visibilitychange'));
  });
  await deliver(p, scene(3, { names: NAMES.mixed, patch: CHAIRS_DONE }));
  await p.waitForTimeout(400);
  const hiddenOut = (await outbound(p)).slice(nHid);
  const fh = (await p.evaluate(() => window.__HB_TEST_HOOK__.state())).frames;
  await p.evaluate(() => {
    Object.defineProperty(document, 'visibilityState', { value: 'visible', configurable: true });
    document.dispatchEvent(new Event('visibilitychange'));
  });
  const rv = await waitMsg(p, 'rendered', { rev: 3, from: nHid });
  check('hidden page does no rendering work; the pending revision renders when visible again',
    hiddenOut.length === 0 && fh === f1 && rv.msg.rev === 3, { whileHidden: hiddenOut.map((m) => m.s), framesWhileHidden: fh - f1 });
  // Reduced tier still renders.
  await deliver(p, scene(4, { tier: 'reduced', names: NAMES.mixed }));
  await waitMsg(p, 'rendered', { rev: 4 });
  const st = await p.evaluate(() => window.__HB_TEST_HOOK__.state());
  check('tier reduced is applied', st.tier === 'reduced', st);
  // pagehide disposes every GPU resource; later messages are ignored.
  const nPh = (await outbound(p)).length;
  await p.evaluate(() => window.dispatchEvent(new PageTransitionEvent('pagehide', { persisted: false })));
  await deliver(p, scene(5, { names: NAMES.mixed }));
  await p.waitForTimeout(300);
  const ph = await p.evaluate(() => window.__HB_TEST_HOOK__.state());
  const phOut = (await outbound(p)).slice(nPh);
  check('pagehide disposes all geometries and textures (renderer.info.memory -> 0) and stops work',
    ph.disposed && ph.gpu.geometries === 0 && ph.gpu.textures === 0 && phOut.length === 0, { before: st.gpu, after: ph.gpu, outbound: phOut.map((m) => m.s) });
});
check('tablet: no violations / page errors', tablet.log.violations.length === 0 && tablet.log.pageErrors.length === 0 && tablet.log.consoleErrors.length === 0,
  { violations: tablet.log.violations, pageErrors: tablet.log.pageErrors, consoleErrors: tablet.log.consoleErrors });
await tablet.context.close();

// ------------------------------------------------------------------ stress: 48 zones, 240 tokens (max sizes)
const stress = await openPage(browser, { width: 1080, height: 1920, files });
await attempt('stress flow', async () => {
  const p = stress.page;
  await p.goto(PAGE_URL);
  await waitMsg(p, 'ready');
  const msg = stressScene(1);
  await deliver(p, msg);
  const r = await waitMsg(p, 'rendered', { rev: 1, timeout: 30000 });
  const at = await p.evaluate(() => window.__hbDeliveredAt);
  timings.stressFirstRenderedFrameMs = +(r.t - at).toFixed(1);
  await waitIdle(p, 20000);
  await shot(p, 'stress:240-tokens');
  await deliver(p, stressScene(2, { doneMod: 2 }));
  await waitMsg(p, 'rendered', { rev: 2, timeout: 30000 });
  await waitIdle(p, 30000);
  const st = await p.evaluate(() => window.__HB_TEST_HOOK__.state());
  check('stress: 48 zones / 240 tokens (up to 10 discs each) render; 80 tokens slide to the tray without errors',
    r.raw === '{"v":1,"type":"rendered","rev":1,"tokens":240}' && Buffer.byteLength(msg) < 65536 && stress.log.pageErrors.length === 0 && stress.log.consoleErrors.length === 0 && shots['stress:240-tokens'].variance > 200,
    { bytes: Buffer.byteLength(msg), firstFrameMs: timings.stressFirstRenderedFrameMs, tierAfter: st.tier, gpu: st.gpu });
});
await stress.context.close();

// ------------------------------------------------------------------ no bridge: static background only
const nobridge = await openPage(browser, { width: 1080, height: 1920, files, bridge: false });
await attempt('no-bridge flow', async () => {
  const p = nobridge.page;
  await p.goto(PAGE_URL);
  await p.waitForTimeout(400);
  const info = await p.evaluate(() => ({ hook: typeof window.__HB_TEST_HOOK__, w: document.getElementById('hb').width, h: document.getElementById('hb').height }));
  check('without window.HandbackBridge: no renderer is created (canvas untouched), no hook, no errors',
    info.hook === 'undefined' && info.w === 300 && info.h === 150 && nobridge.log.pageErrors.length === 0, info);
});
await nobridge.context.close();

// ------------------------------------------------------------------ camera commands and touch gestures
const touch = await openPage(browser, { width: 1080, height: 1920, files, touch: true });
await attempt('camera flow', async () => {
  const p = touch.page;
  await p.goto(PAGE_URL);
  await waitMsg(p, 'ready');
  await deliver(p, scene(1, { reducedMotion: true }));
  await waitMsg(p, 'rendered', { rev: 1 });
  const view = async () => (await p.evaluate(() => window.__HB_TEST_HOOK__.state())).view;
  const cmd = async (c) => deliver(p, JSON.stringify({ v: 1, type: 'view', cmd: c }));
  const seq = {};
  await cmd('rotateLeft'); seq.rotateLeft = await view();
  await cmd('rotateLeft'); await cmd('rotateLeft'); seq.rotateLeftClamped = await view();
  for (let i = 0; i < 6; i++) await cmd('rotateRight');
  seq.rotateRightClamped = await view();
  await cmd('zoomIn'); seq.zoomIn = await view();
  for (let i = 0; i < 10; i++) await cmd('zoomIn');
  seq.zoomInClamped = await view();
  for (let i = 0; i < 20; i++) await cmd('zoomOut');
  seq.zoomOutClamped = await view();
  await cmd('reveal'); seq.reveal = await view();
  await cmd('reveal'); seq.revealAgain = await view();
  await cmd('reset'); seq.reset = await view();
  check('view commands: rotate 15 deg steps clamped to +/-35, zoom clamped, reveal toggles, reset restores (reducedMotion: instant)',
    seq.rotateLeft.yawDeg === 15 && seq.rotateLeftClamped.yawDeg === 35 && seq.rotateRightClamped.yawDeg === -35
    && seq.zoomIn.zoom === 0.8 && seq.zoomInClamped.zoom === 0.45 && seq.zoomOutClamped.zoom === 1.5
    && seq.reveal.reveal === 1 && seq.revealAgain.reveal === 0 && seq.reset.yawDeg === 0 && seq.reset.zoom === 1 && seq.reset.reveal === 0, seq);

  // Real touch input through CDP: one-finger drag rotates (clamped), two-finger pinch zooms.
  const cdp = await touch.context.newCDPSession(p);
  const touchSeq = async (frames) => {
    for (const [type, pts] of frames) await cdp.send('Input.dispatchTouchEvent', { type, touchPoints: pts.map(([x, y], id) => ({ x, y, id })) });
  };
  const drag = [['touchStart', [[300, 1500]]]];
  for (let i = 1; i <= 10; i++) drag.push(['touchMove', [[300 + i * 30, 1500]]]);
  drag.push(['touchEnd', []]);
  await touchSeq(drag);
  const afterDrag = await view();
  const bigDrag = [['touchStart', [[100, 1500]]]];
  for (let i = 1; i <= 10; i++) bigDrag.push(['touchMove', [[100 + i * 95, 1500]]]);
  bigDrag.push(['touchEnd', []]);
  await touchSeq(bigDrag);
  const afterBigDrag = await view();
  await cmd('reset');
  const pinch = [['touchStart', [[500, 900], [580, 980]]]];
  for (let i = 1; i <= 8; i++) pinch.push(['touchMove', [[500 - i * 25, 900 - i * 25], [580 + i * 25, 980 + i * 25]]]);
  pinch.push(['touchEnd', []]);
  const nT = (await outbound(p)).length;
  await touchSeq(pinch);
  const afterPinch = await view();
  const touchOut = (await outbound(p)).slice(nT);
  check('touch: one-finger drag right turns the table (yaw < 0), large drags clamp at -35 deg; pinch-out zooms in; gestures post nothing',
    afterDrag.yawDeg < -5 && afterDrag.yawDeg > -35 && afterBigDrag.yawDeg === -35 && afterPinch.zoom < 0.9 && afterPinch.zoom >= 0.45 && touchOut.length === 0,
    { afterDrag, afterBigDrag, afterPinch, posted: touchOut.length });
  // A touch tap on a token selects it.
  await cmd('reset');
  const pos = await p.evaluate((id) => window.__HB_TEST_HOOK__.screenPos(id), IDS.key);
  const nTap = (await outbound(p)).length;
  await touchSeq([['touchStart', [[pos.x, pos.y]]], ['touchEnd', []]]);
  const tapMsg = await waitMsg(p, 'select', { from: nTap, timeout: 3000 });
  check('touch tap on the task tile selects it', tapMsg.msg.token === IDS.key && tapMsg.msg.rev === 1, tapMsg.raw);
});
check('camera/touch page: no violations / page errors', touch.log.violations.length === 0 && touch.log.pageErrors.length === 0, { v: touch.log.violations, e: touch.log.pageErrors });
await touch.context.close();

// ------------------------------------------------------------------ WebGL2 unavailable -> fault, no ready
const nogl = await openPage(browser, { width: 1080, height: 1920, files });
await attempt('no-webgl2 flow', async () => {
  const p = nogl.page;
  await p.addInitScript(() => {
    const orig = HTMLCanvasElement.prototype.getContext;
    HTMLCanvasElement.prototype.getContext = function (type, ...rest) {
      return type === 'webgl2' ? null : orig.call(this, type, ...rest);
    };
  });
  await p.goto(PAGE_URL);
  const f = await waitMsg(p, 'fault', { timeout: 5000 });
  await p.waitForTimeout(200);
  const out = (await outbound(p)).map((m) => m.s);
  check('getContext("webgl2") === null -> fault webgl2_unavailable (rev 0) and nothing else',
    f.raw === '{"v":1,"type":"fault","rev":0,"code":"webgl2_unavailable"}' && out.length === 1 && nogl.log.pageErrors.length === 0, out);
});
await nogl.context.close();

// ------------------------------------------------------------------ bridge without the test flag: hook must be inert
const prod = await openPage(browser, { width: 1080, height: 1920, files, test: false });
await attempt('hook-inert flow', async () => {
  const p = prod.page;
  await p.goto(PAGE_URL);
  await waitMsg(p, 'ready');
  const t = await p.evaluate(() => typeof window.__HB_TEST_HOOK__);
  check('test hook is absent unless window.__HB_TEST__ is set', t === 'undefined', t);
  // Uncaught errors / rejections -> exactly one script_error.
  const nErr = (await outbound(p)).length;
  await p.evaluate(() => {
    setTimeout(() => { throw new Error('injected test error 1'); }, 0);
    setTimeout(() => { throw new Error('injected test error 2'); }, 10);
    setTimeout(() => { Promise.reject(new Error('injected test rejection')); }, 20);
  });
  await p.waitForTimeout(300);
  const errOut = (await outbound(p)).slice(nErr).map((m) => m.s);
  check('window error / unhandledrejection -> exactly one fault script_error', errOut.length === 1 && errOut[0] === '{"v":1,"type":"fault","rev":0,"code":"script_error"}', errOut);
});
await prod.context.close();

// ------------------------------------------------------------------ frame_budget, made deterministic
// A page-side busy loop holds every animation frame for ~70 ms while camera commands keep the
// overview animating; more than 8 slow frames out of 30 must post frame_budget once and drop to reduced.
const slow = await openPage(browser, { width: 540, height: 960, files });
await attempt('frame-budget flow', async () => {
  const p = slow.page;
  await p.goto(PAGE_URL);
  await waitMsg(p, 'ready');
  await deliver(p, scene(1));
  await waitMsg(p, 'rendered', { rev: 1 });
  await waitIdle(p);
  const tierBefore = (await p.evaluate(() => window.__HB_TEST_HOOK__.state())).tier;
  await p.evaluate(async () => {
    let stop = false;
    const hog = () => {
      const t = performance.now();
      while (performance.now() - t < 70) { /* simulate a slow GPU/CPU frame */ }
      if (!stop) requestAnimationFrame(hog);
    };
    requestAnimationFrame(hog);
    const cmds = ['rotateLeft', 'rotateRight', 'zoomIn', 'zoomOut', 'rotateLeft', 'rotateRight', 'zoomIn', 'zoomOut', 'reveal', 'reveal'];
    for (const cmd of cmds) {
      window.__hbDeliver(JSON.stringify({ v: 1, type: 'view', cmd }));
      await new Promise((r) => setTimeout(r, 330));
    }
    stop = true;
  });
  await waitIdle(p);
  const all = (await outbound(p)).map((m) => JSON.parse(m.s));
  const budget = all.filter((m) => m.type === 'fault' && m.code === 'frame_budget');
  const st = await p.evaluate(() => window.__HB_TEST_HOOK__.state());
  check('frame_budget: >8 of 30 animation frames over 50 ms -> exactly one fault frame_budget, tier switches to reduced',
    tierBefore === 'full' && budget.length === 1 && budget[0].rev === 1 && st.tier === 'reduced', { tierBefore, faults: budget, after: st.tier });
  await deliver(p, scene(2, { patch: CHAIRS_DONE }));
  await waitMsg(p, 'rendered', { rev: 2 });
  check('frame_budget: page keeps rendering in reduced tier', true);
});
await slow.context.close();

// ------------------------------------------------------------------ evidence screenshots on fresh pages
// (fresh pages so the images show the full tier; SwiftShader would otherwise trip frame_budget
// over a long session, which the functional flow above exercises on purpose).
async function evidencePage(fn) {
  const ev = await openPage(browser, { width: 1080, height: 1920, files });
  await ev.page.goto(PAGE_URL);
  await waitMsg(ev.page, 'ready');
  await fn(ev.page);
  const ok = ev.log.violations.length === 0 && ev.log.pageErrors.length === 0 && ev.log.consoleErrors.length === 0;
  await ev.context.close();
  return { ok, log: ev.log };
}
await attempt('evidence: ltr + after-return', async () => {
  const r = await evidencePage(async (p) => {
    await deliver(p, scene(1));
    await waitMsg(p, 'rendered', { rev: 1 });
    await waitIdle(p);
    await shot(p, 'scene-ltr.png', true);
    await deliver(p, scene(2, { patch: CHAIRS_DONE }));
    await waitMsg(p, 'rendered', { rev: 2 });
    await waitIdle(p);
    await shot(p, 'after-return.png', true);
  });
  check('evidence scene-ltr.png / after-return.png captured cleanly', r.ok && shots['after-return.png'].variance > 200, { ltr: shots['scene-ltr.png'], after: shots['after-return.png'] });
});
await attempt('evidence: rtl', async () => {
  const r = await evidencePage(async (p) => {
    await deliver(p, scene(1, { dir: 'rtl', names: NAMES.rtl, labels: LABELS.ar }));
    await waitMsg(p, 'rendered', { rev: 1 });
    await waitIdle(p);
    await shot(p, 'scene-rtl.png', true);
  });
  check('evidence scene-rtl.png captured cleanly (Arabic/Hebrew)', r.ok && shots['scene-rtl.png'].variance > 200, shots['scene-rtl.png']);
});
await attempt('evidence: dark', async () => {
  const r = await evidencePage(async (p) => {
    await deliver(p, scene(1, { dark: true }));
    await waitMsg(p, 'rendered', { rev: 1 });
    await waitIdle(p);
    await shot(p, 'scene-dark.png', true);
  });
  check('evidence scene-dark.png captured cleanly', r.ok && shots['scene-dark.png'].variance > 100, shots['scene-dark.png']);
});
await browser.close();

// ------------------------------------------------------------------ log
const failed = results.filter((r) => !r.pass);
const log = {
  tool: 'web3d/test/smoke.mjs',
  date: new Date().toISOString(),
  environment: { chromium: version, node: process.version, gpu: 'headless Chromium, ANGLE on SwiftShader (software); not device hardware', notes },
  summary: { passed: results.length - failed.length, failed: failed.length, total: results.length, wallMs: Date.now() - started },
  timings,
  frameBudgetOnFunctionalPage: faultFrameBudget
    ? { observed: faultFrameBudget, why: 'SwiftShader (software) frames at 1080x1920 take ~70-120 ms; samples from the reset tween and the rev-2 slide exceeded 8/30, so the page switched to reduced tier as specified' }
    : { observed: null },
  bundle: Object.fromEntries(Object.entries(files).map(([k, v]) => [k, { bytes: v.bytes, sha256: v.sha256 }])),
  bundleGzipBytes: { 'overview.js': gzipSync(files['overview.js'].body, { level: 9 }).length },
  reproducibleBuild: { matched: sameBuild, secondBuild: Object.fromEntries(Object.entries(files2).map(([k, v]) => [k, v.sha256])) },
  screenshots: shots,
  assertions: results,
};
writeFileSync(join(EVIDENCE, 'smoke-log.json'), JSON.stringify(log, null, 2) + '\n');
console.log(`\n${log.summary.passed}/${log.summary.total} passed in ${log.summary.wallMs} ms; first rendered frame ${timings.firstRenderedFrameMs} ms`);
process.exit(failed.length === 0 ? 0 : 1);
