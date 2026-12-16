// Unit tests for the pure modules (protocol validation, deterministic layout), run in Node.
// The TypeScript sources are bundled in memory with the pinned esbuild.
import { build } from 'esbuild';
import { deepStrictEqual, ok, strictEqual } from 'node:assert/strict';
import { join } from 'node:path';
import { ROOT } from './harness.mjs';
import { CHAIRS_DONE, IDS, sceneObj, scene } from './scenes.mjs';

const bundle = await build({
  stdin: {
    contents: "export * from './src/protocol.ts'; export * from './src/layout.ts';",
    resolveDir: ROOT, loader: 'ts', sourcefile: 'unit-entry.ts',
  },
  bundle: true, write: false, format: 'esm', platform: 'neutral', target: 'es2020', logLevel: 'error',
  absWorkingDir: join(ROOT),
});
const mod = await import(`data:text/javascript;base64,${Buffer.from(bundle.outputFiles[0].text).toString('base64')}`);
const { parseInbound, msgReady, msgRendered, msgSelect, msgFault, computeLayout, utf8Length, R } = mod;

let passed = 0;
const failures = [];
function test(name, fn) {
  try {
    fn();
    passed++;
  } catch (e) {
    failures.push(`${name}: ${e.message}`);
  }
}

test('accepts the reference scene and view commands', () => {
  const p = parseInbound(scene(1));
  strictEqual(p.kind, 'scene');
  strictEqual(p.scene.tokens.length, 4);
  for (const cmd of ['reset', 'rotateLeft', 'rotateRight', 'zoomIn', 'zoomOut', 'reveal']) {
    deepStrictEqual(parseInbound(JSON.stringify({ v: 1, type: 'view', cmd })), { kind: 'view', cmd });
  }
});

test('rejects malformed input', () => {
  const v = sceneObj(3);
  const bad = [
    null, 5, {}, 'x', '[]', JSON.stringify({ ...v, v: 2 }), JSON.stringify({ ...v, extra: 0 }), JSON.stringify({ ...v, rev: 0 }),
    JSON.stringify({ ...v, rev: 1.5 }), JSON.stringify({ ...v, tokens: [{ ...v.tokens[0], left: 1.5 }] }),
    JSON.stringify({ ...v, tokens: [{ ...v.tokens[0], id: v.tokens[0].id.toUpperCase() }] }),
    JSON.stringify(v).replace('"rev":3', '"rev":1e400'), JSON.stringify(v) + ' '.repeat(65536),
    JSON.stringify({ v: 1, type: 'view', cmd: 'toString' }), JSON.stringify({ v: 1, type: 'view', cmd: '__proto__' }),
  ];
  for (const b of bad) strictEqual(parseInbound(b), null, String(b).slice(0, 60));
});

test('size limit is measured in UTF-8 bytes', () => {
  strictEqual(utf8Length('\u20ac'), 3);
  strictEqual(utf8Length('\u{1F600}'), 4);
  const s = JSON.stringify(sceneObj(3));
  ok(parseInbound(s + ' '.repeat(65536 - Buffer.byteLength(s))) !== null, 'exactly 64 KiB is accepted');
  strictEqual(parseInbound(s + ' '.repeat(65537 - Buffer.byteLength(s))), null);
});

test('outbound messages are exact', () => {
  strictEqual(msgReady(), '{"v":1,"type":"ready","rev":0}');
  strictEqual(msgRendered(4, 240), '{"v":1,"type":"rendered","rev":4,"tokens":240}');
  strictEqual(msgSelect(2, IDS.chairs), `{"v":1,"type":"select","rev":2,"token":"${IDS.chairs}"}`);
  strictEqual(msgFault(0, 'webgl2_unavailable'), '{"v":1,"type":"fault","rev":0,"code":"webgl2_unavailable"}');
});

const pos = (l) => Object.fromEntries(l.targets.map((t) => [t.id, [t.x, t.y, t.z, t.inTray]]));

test('layout is deterministic and independent of input array order', () => {
  const a = parseInbound(scene(1)).scene;
  const b = { ...a, zones: a.zones.slice().reverse(), tokens: a.tokens.slice().reverse() };
  for (const portrait of [true, false]) {
    deepStrictEqual(pos(computeLayout(a, portrait)), pos(computeLayout(a, portrait)));
    deepStrictEqual(pos(computeLayout(a, portrait)), pos(computeLayout(b, portrait)));
  }
});

test('state changes keep zone slots stable (only the finished token and the tray order move)', () => {
  const a = computeLayout(parseInbound(scene(1)).scene, true);
  const b = computeLayout(parseInbound(scene(2, { patch: CHAIRS_DONE })).scene, true);
  strictEqual(a.structureKey, b.structureKey);
  const pa = pos(a);
  const pb = pos(b);
  deepStrictEqual(pb[IDS.signs], pa[IDS.signs]);
  deepStrictEqual(pb[IDS.key], pa[IDS.key]);
  ok(pb[IDS.chairs][3] && !pa[IDS.chairs][3]);
});

test('48 zones x 5 tokens: no overlaps, everything on the table, tray and RTL mirrored fill', () => {
  const zones = Array.from({ length: 48 }, (_, i) => ({ id: `zone-${i}`, name: `Zone ${i}`, order: i }));
  const tokens = [];
  for (let i = 0; i < 240; i++) {
    const id = `${i.toString(16).padStart(8, '0')}-0000-4000-8000-000000000000`;
    const state = i % 3 === 0 ? 'done' : i % 7 === 0 ? 'blocked' : 'open';
    tokens.push({ id, n: i + 1, zone: `zone-${i % 48}`, left: state === 'open' ? (i % 14) + 1 : 0, blocked: state === 'blocked' ? 1 : 0, total: 20, state, task: i % 5 === 0 });
  }
  const s = { rev: 1, dir: 'ltr', reducedMotion: false, tier: 'full', dark: false, zones, tokens, labels: { done: 'Done', left: 'left', blocked: 'blocked' } };
  ok(parseInbound(JSON.stringify({ v: 1, ...s })), 'max-size scene must be valid');
  for (const portrait of [true, false]) {
    for (const dir of ['ltr', 'rtl']) {
      const l = computeLayout({ ...s, dir }, portrait);
      const ts = l.targets;
      for (let i = 0; i < ts.length; i++) {
        const t = ts[i];
        ok(t.x - R >= l.table.x0 && t.x + R <= l.table.x1 && t.z - R >= l.table.z0 && t.z + R <= l.table.z1, 'inside table');
        for (let j = i + 1; j < ts.length; j++) {
          const u = ts[j];
          if (t.inTray && u.inTray && t.y !== u.y) continue; // stacked layers in the tray
          ok(Math.hypot(t.x - u.x, t.z - u.z) >= 2 * R - 1e-9, `overlap ${t.id} ${u.id}`);
        }
      }
    }
  }
  const ltr = computeLayout(s, false);
  const rtl = computeLayout({ ...s, dir: 'rtl' }, false);
  const first = (l) => l.plates.find((p) => p.zoneId === 'zone-0');
  ok(first(ltr).x0 < 0 && first(rtl).x1 > 0 && Math.abs(first(ltr).x0 + first(rtl).x1) < 1e-9, 'RTL fills the grid from the right');
});

console.log(`unit: ${passed} passed, ${failures.length} failed`);
for (const f of failures) console.log(`FAIL ${f}`);
process.exit(failures.length === 0 ? 0 : 1);
