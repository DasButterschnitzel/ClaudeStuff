// Deterministic 30 fps PNG sequence for the promo: rev 1 (chairs: 3 left) -> rev 2 (chairs returned,
// slides into the completed tray). Time is driven by Playwright's fake clock, so the sequence is a
// pure function of the build.
// Usage: node test/frames.mjs <output-dir> [--width 1080 --height 1920]
import { mkdirSync, writeFileSync } from 'node:fs';
import { join, resolve } from 'node:path';
import { PAGE_URL, deliver, distFiles, launch, openPage, outbound } from './harness.mjs';
import { CHAIRS_DONE, scene } from './scenes.mjs';

const args = process.argv.slice(2);
const outDir = args.find((a) => !a.startsWith('--'));
if (!outDir) {
  console.error('usage: node test/frames.mjs <output-dir> [--width 1080 --height 1920]');
  process.exit(2);
}
const opt = (name, def) => {
  const i = args.indexOf(`--${name}`);
  return i >= 0 ? Number(args[i + 1]) : def;
};
const width = opt('width', 1080);
const height = opt('height', 1920);
const FPS = 30;
const HOLD_BEFORE = 30; // 1.0 s of rev 1
const TOTAL = 90; // 3.0 s: slide (0.4 s) + hold
const TICK = 16; // the fake clock fires requestAnimationFrame on a 16 ms grid
const T0 = 64 * TICK; // grid-aligned start time

const dir = resolve(outDir);
mkdirSync(dir, { recursive: true });

const browser = await launch();
const { context, page, log } = await openPage(browser, { width, height, files: distFiles() });
await page.clock.install({ time: 0 });
await page.clock.pauseAt(T0);
await page.goto(PAGE_URL);

const msgs = async () => (await outbound(page)).map((m) => JSON.parse(m.s));
if (!(await msgs()).some((m) => m.type === 'ready')) throw new Error('no ready message');

await deliver(page, scene(1));
let now = T0;
const frames = [];
for (let i = 0; i < TOTAL; i++) {
  if (i === HOLD_BEFORE) {
    await deliver(page, scene(2, { patch: CHAIRS_DONE }));
    frames.push({ event: 'rev2 delivered (chairs done)', atMs: now - T0 });
  }
  // Frame i shows the state at the 16 ms tick nearest to i/30 s (+ one tick for the first rAF).
  const target = T0 + TICK + TICK * Math.round((i * 1000) / FPS / TICK);
  if (target > now) {
    await page.clock.runFor(target - now);
    now = target;
  }
  const file = `frame-${String(i).padStart(5, '0')}.png`;
  await page.screenshot({ path: join(dir, file) });
  frames.push({ frame: i, file, sceneTimeMs: now - T0 });
}

const out = await msgs();
const ok = out.some((m) => m.type === 'rendered' && m.rev === 1) && out.some((m) => m.type === 'rendered' && m.rev === 2)
  && !out.some((m) => m.type === 'fault') && log.violations.length === 0 && log.pageErrors.length === 0;
const manifest = {
  tool: 'web3d/test/frames.mjs', fps: FPS, width, height, frames: TOTAL,
  timeline: 'rev1 static 1.0 s -> rev2 chairs done: 400 ms slide into the tray -> hold',
  clock: 'Playwright page.clock (install + pauseAt + runFor); rAF on a 16 ms grid, frame i sampled at the nearest tick',
  outbound: out, violations: log.violations, pageErrors: log.pageErrors, ok, sequence: frames,
};
writeFileSync(join(dir, 'frames.json'), JSON.stringify(manifest, null, 2) + '\n');
await context.close();
await browser.close();
console.log(`${ok ? 'OK' : 'FAILED'}: ${TOTAL} frames (${width}x${height} @ ${FPS} fps) -> ${dir}`);
process.exit(ok ? 0 : 1);
