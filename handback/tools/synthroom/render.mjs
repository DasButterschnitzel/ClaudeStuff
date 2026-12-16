#!/usr/bin/env node
// Regenerates every synthetic example photo of the Handback demo hall plus ground truth.
//   node tools/synthroom/render.mjs            full quality -> app/src/main/assets/example/
//   node tools/synthroom/render.mjs --quick    low-res preview -> tools/synthroom/debug/preview/
//   options: --only=hall-stage,hall-entrance  --passes=N
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';
import path from 'node:path';
import fs from 'node:fs';
import * as esbuild from 'esbuild';

const require = createRequire(import.meta.url);
const { chromium } = require('playwright');

const HERE = path.dirname(fileURLToPath(import.meta.url));
const REPO = path.resolve(HERE, '..', '..');
const ASSETS = path.join(REPO, 'app', 'src', 'main', 'assets', 'example');
const DEBUG = path.join(HERE, 'debug');

const args = Object.fromEntries(process.argv.slice(2).map(a => { const [k, v] = a.replace(/^--/, '').split('='); return [k, v ?? true]; }));
const QUICK = !!args.quick;

// Chromium flags: force ANGLE on the SwiftShader (CPU Vulkan) backend so output does not depend on a GPU.
const CHROME_ARGS = ['--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'];

// 24 mm-equivalent phone main camera on a 4:3 sensor: 71.6 deg horizontal x 56.8 deg vertical (landscape).
const FOV_LANDSCAPE = 56.8, FOV_PORTRAIT = 71.6;
const STAGE_CAM = { pos: [-0.3, 2.1, -7.55], yawDeg: -7.0, pitchDeg: -10.0, rollDeg: 0.4, vfovDeg: FOV_LANDSCAPE };

export const SHOTS = [
  {
    name: 'hall-stage', label: 'From the stage', view: 'Phone held at 1.5 m by a person standing on the stage (eye 2.1 m above the hall floor), looking toward the entrance.',
    width: 1600, height: 1200, variant: 'base', lighting: 'day', seed: 101, camera: STAGE_CAM,
  },
  {
    name: 'hall-entrance', label: null, view: 'Phone held at 1.5 m just inside the entrance doors, looking toward the stage (portrait).',
    width: 1200, height: 1600, variant: 'base', lighting: 'day', seed: 202,
    camera: { pos: [-0.6, 1.5, 7.2], yawDeg: 180 + 7.5, pitchDeg: -3.5, rollDeg: -0.5, vfovDeg: FOV_PORTRAIT },
  },
  {
    name: 'hall-stage-after', label: 'From the stage', view: 'After photo of the "From the stage" angle, taken mid-restoration from a slightly different spot (0.25 m to the right, 3 deg yaw to the left, 5% wider FOV, slightly lower and tilted).',
    width: 1600, height: 1200, variant: 'after', lighting: 'day', seed: 303,
    camera: { pos: [STAGE_CAM.pos[0] - 0.25, STAGE_CAM.pos[1] - 0.04, STAGE_CAM.pos[2] + 0.03], yawDeg: STAGE_CAM.yawDeg + 3.0, pitchDeg: STAGE_CAM.pitchDeg + 0.8, rollDeg: -0.6, vfovDeg: +(FOV_LANDSCAPE * 1.05).toFixed(2) },
  },
  {
    name: 'hall-stage-dusk', label: 'From the stage', view: 'Same angle as hall-stage.jpg in warm evening light with the pendant lamps dominant.',
    width: 1600, height: 1200, variant: 'base', lighting: 'dusk', seed: 404, camera: STAGE_CAM,
  },
];

function stripJpeg(buf) {
  // Keep SOI, APP0/JFIF and all image segments; drop APP1..APP15 (EXIF/XMP/ICC) and COM.
  if (buf[0] !== 0xFF || buf[1] !== 0xD8) throw new Error('not a jpeg');
  const out = [buf.subarray(0, 2)];
  let i = 2, w = 0, h = 0;
  while (i < buf.length) {
    if (buf[i] !== 0xFF) throw new Error('bad marker at ' + i);
    const m = buf[i + 1];
    if (m === 0xDA) { out.push(buf.subarray(i)); break; }
    const len = buf.readUInt16BE(i + 2);
    const seg = buf.subarray(i, i + 2 + len);
    if (m >= 0xC0 && m <= 0xC3) { h = buf.readUInt16BE(i + 5); w = buf.readUInt16BE(i + 7); }
    const drop = (m >= 0xE1 && m <= 0xEF) || m === 0xFE;
    if (!drop) out.push(seg);
    i += 2 + len;
  }
  return { data: Buffer.concat(out), width: w, height: h };
}

async function main() {
  const t0 = Date.now();
  const bundle = await esbuild.build({
    entryPoints: [path.join(HERE, 'src', 'main.js')], bundle: true, format: 'iife', write: false,
    target: 'es2020', logLevel: 'warning', legalComments: 'none', absWorkingDir: HERE,
  });
  const code = bundle.outputFiles[0].text;

  const browser = await chromium.launch({ args: CHROME_ARGS });
  const page = await browser.newPage({ viewport: { width: 800, height: 600 }, deviceScaleFactor: 1 });
  const errors = [];
  page.on('console', m => { if (m.type() === 'error' || m.type() === 'warning') { const t = m.text(); if (!/GPU stall|swiftshader|GroupMarkerNotSet/i.test(t)) errors.push(t); } });
  page.on('pageerror', e => errors.push(String(e)));
  await page.setContent('<!doctype html><html><head><meta charset="utf-8"></head><body style="margin:0;background:#000"></body></html>');
  await page.addScriptTag({ content: code });

  const only = args.only ? String(args.only).split(',') : null;
  const shots = SHOTS.filter(s => !only || only.includes(s.name));
  const outDir = QUICK ? path.join(DEBUG, 'preview') : ASSETS;
  fs.mkdirSync(outDir, { recursive: true });
  fs.mkdirSync(DEBUG, { recursive: true });

  const objPath = path.join(ASSETS, 'objects.json');
  const prev = (!QUICK && fs.existsSync(objPath)) ? JSON.parse(fs.readFileSync(objPath, 'utf8')) : null;
  const images = prev ? Object.fromEntries(prev.images.map(im => [im.file.replace(/\.jpg$/, ''), im])) : {};
  let glInfo = null;

  for (const s of shots) {
    const scale = args.scale ? +args.scale : (QUICK ? 0.5 : 1);
    const cfg = {
      ...s, width: Math.round(s.width * scale), height: Math.round(s.height * scale),
      passes: +(args.passes || (QUICK ? 24 : 128)), quality: 0.86, isolate: args.isolate || null, exposureMul: +(args.exp || 1),
    };
    process.stdout.write(`rendering ${s.name} ${cfg.width}x${cfg.height}, ${cfg.passes} passes ... `);
    const res = await page.evaluate(c => window.renderShot(c), cfg);
    glInfo = res.gl;
    const jpg = stripJpeg(Buffer.from(res.jpeg.split(',')[1], 'base64'));
    fs.writeFileSync(path.join(outDir, `${s.name}.jpg`), jpg.data);
    fs.writeFileSync(path.join(QUICK ? outDir : DEBUG, `${s.name}${QUICK ? '-debug' : '-overlay'}.jpg`), Buffer.from(res.debug.split(',')[1], 'base64'));
    console.log(`${(res.ms / 1000).toFixed(1)} s, ${(jpg.data.length / 1024).toFixed(0)} KB, ${jpg.width}x${jpg.height}`);
    for (const it of [...res.items, ...res.landmarks]) {
      if (!it.inFrame || !it.visible) console.log(`   ${it.id}: inFrame=${it.inFrame} visible=${it.visible} occludedBy=${it.occludedBy} raw=(${it._raw.map(v => v.toFixed(3)).join(', ')})`);
    }
    const clean = (o) => { const { _raw, ...rest } = o; return rest; };
    images[s.name] = {
      file: `${s.name}.jpg`, width: jpg.width, height: jpg.height,
      ...(s.label ? { label: s.label } : {}), view: s.view, variant: s.variant, lighting: s.lighting,
      camera: res.camera,
      objects: res.items.map(clean),
      landmarks: res.landmarks.map(clean),
    };
  }
  await browser.close();
  if (errors.length) { console.log('browser console:'); for (const e of [...new Set(errors)].slice(0, 30)) console.log('  ' + e.slice(0, 400)); }
  if (errors.some(e => /Shader Error|INVALID_OPERATION|pageerror|Error:/.test(e))) { console.error('aborting: WebGL/shader errors (outputs not trustworthy)'); process.exit(2); }

  if (QUICK) fs.writeFileSync(path.join(outDir, 'objects-preview.json'), JSON.stringify(Object.values(images), null, 1));
  if (!QUICK) {
    const order = SHOTS.map(s => s.name).filter(n => images[n]);
    const doc = {
      schema: 'handback.example.objects/1',
      generator: 'tools/synthroom/render.mjs (three.js 0.187.0, procedural geometry and textures only)',
      coordinates: 'Normalized image coordinates in [0,1]^2: x to the right, y downwards, origin at the top-left corner of the upright image. Points were obtained by projecting the 3D points with the exact render camera (THREE.Vector3.project).',
      fields: {
        x_y: 'Projected point; null when the point is outside the frame or the object is absent from this photo.',
        present: 'false when the object is not in the room in this photo (e.g. the entrance sign in the after photo).',
        inFrame: 'Point projects inside the image.',
        visible: 'inFrame and the object itself is what is seen at (x, y): the first surface hit along the camera ray belongs to the object (or nothing occludes the point). False when another object or the room hides it.',
        pointOccluded: 'The exact 3D point is hidden by any surface, possibly the object\'s own parts (e.g. a seat centre seen behind its own backrest).',
        stackLevel: 'For stacked chairs: 0 = bottom of the stack.',
        world: '3D point in hall coordinates (metres, Y up; x in [-6,6], z in [-8,8], stage at z < -5, entrance at z = 8).',
      },
      points: {
        chair: 'centre of the seat top', sign: 'centre of the sign panel', table: 'centre of the table top',
      },
      images: order.map(n => images[n]),
    };
    fs.writeFileSync(objPath, JSON.stringify(doc, null, 2) + '\n');
  }
  console.log(`WebGL: ${glInfo?.version} | ${glInfo?.renderer}`);
  console.log(`done in ${((Date.now() - t0) / 1000).toFixed(1)} s`);
}

main().catch(e => { console.error(e); process.exit(1); });
