// Promo video, 1080x1920, 30 fps, 24 s, H.264 + AAC.
//   node tools/release/promo.mjs --locale en-US --out review-only/promo-review-en-US.mp4        (silent review cut)
//   node tools/release/promo.mjs --locale all --final --masters /root/artlist-masters           (store/<play>/promo.mp4)
// Step 1 (here): localized text layers (the store captions.srt cues + end-card tagline) rendered in headless Chromium
// with the script's Noto face. Step 2 (promo_compose.py): frames from the real app captures + audio mix + encode.
import { createRequire } from 'node:module';
import { readFileSync, writeFileSync, existsSync, mkdirSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';
import { spawnSync } from 'node:child_process';
import { fontLinks, scriptText } from './fonts.mjs';
const { chromium } = createRequire(import.meta.url)('playwright');

const HERE = dirname(fileURLToPath(import.meta.url));
const ROOT = join(HERE, '..', '..');
const registry = JSON.parse(readFileSync(join(ROOT, 'tools/l10n/registry.json'), 'utf8')).locales;

const args = Object.fromEntries(process.argv.slice(2).reduce((acc, a, i, all) => {
  if (a.startsWith('--')) acc.push([a.slice(2), all[i + 1] && !all[i + 1].startsWith('--') ? all[i + 1] : 'true']);
  return acc;
}, []));
const final = args.final === 'true';
const wanted = (args.locale ?? 'en-US') === 'all' ? registry.map((l) => l.play) : args.locale.split(',');

function cues(play) {
  const srt = readFileSync(join(ROOT, 'store', play, 'captions.srt'), 'utf8').replace(/\r/g, '').trim().split(/\n\n+/);
  return srt.map((block) => block.split('\n').slice(2).join(' ').trim());
}

const esc = (s) => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');

// Layers are rendered with M px of spare canvas above and below; promo_compose.py centres the measured ink in the box.
const M = 80;

function layerHtml(entry, text, { w, h, size, color }) {
  const { links, stack } = fontLinks(entry.script, entry.play);
  const st = scriptText(entry.script, entry.play);
  return `<!doctype html><html lang="${entry.bcp47}" dir="${entry.dir}"><head><meta charset="utf-8">${links}<style>
  html,body{margin:0;background:transparent}
  #t{width:${w}px;height:${h}px;margin-top:${M}px;padding:0 32px;box-sizing:border-box;display:flex;align-items:center;justify-content:center;text-align:center;
     font-family:${stack};font-weight:700;font-size:${size}px;color:${color};${st.css}hyphens:manual}
  </style></head><body><div id="t"><span id="s">${esc(text)}</span></div><script>
  document.fonts.ready.then(() => { const t = document.getElementById('t'), s = document.getElementById('s'); let z = ${size};
    const extra = () => ${st.lineHeight >= 2 ? 0.6 : 0.15} * z;  // ink above/below the line box (Nastaliq ascenders)
    while ((s.offsetHeight + extra() > ${h} || s.offsetWidth > ${w} - 64) && z > 28) { z -= 2; t.style.fontSize = z + 'px'; }
    document.body.dataset.fit = String(s.offsetHeight + extra() <= ${h} && s.offsetWidth <= ${w} - 64); document.body.dataset.ready = '1'; });
  </script></body></html>`;
}

async function renderLayers(page, play) {
  const entry = registry.find((l) => l.play === play);
  if (!entry) throw new Error(`unknown locale ${play}`);
  const dir = join(ROOT, 'review-only', 'frames', play);
  mkdirSync(dir, { recursive: true });
  const texts = cues(play);
  if (texts.length !== 5) throw new Error(`${play}: captions.srt must have 5 cues, has ${texts.length}`);
  const tagline = readFileSync(join(ROOT, 'store', play, 'feature-tagline.txt'), 'utf8').trim();
  const jobs = [...texts.map((t, i) => [`cue${i + 1}.png`, t, { w: 960, h: 230, size: 62, color: '#172B30' }]),
    ['tagline.png', tagline, { w: 940, h: 260, size: 76, color: '#FBF7EE' }]];
  const fits = {};
  for (const [name, text, spec] of jobs) {
    const tmp = join(HERE, '.promo-layer.html');
    writeFileSync(tmp, layerHtml(entry, text, spec));
    await page.setViewportSize({ width: spec.w, height: spec.h + 2 * M });
    await page.goto(pathToFileURL(tmp).href);
    await page.waitForFunction(() => document.body.dataset.ready === '1', null, { timeout: 30000 });
    fits[name] = await page.evaluate(() => document.body.dataset.fit === 'true');
    await page.screenshot({ path: join(dir, name), omitBackground: true, clip: { x: 0, y: 0, width: spec.w, height: spec.h + 2 * M } });
  }
  return { dir, rtl: entry.dir === 'rtl', fits };
}

async function main() {
  const browser = await chromium.launch();
  const page = await browser.newPage();
  const report = [];
  for (const play of wanted) {
    const raw = join(ROOT, 'evidence', 'raw', play);
    if (![1, 2, 3, 4, 5].every((i) => existsSync(join(raw, `promo-0${i}.png`)))) {
      report.push({ play, status: 'SKIPPED', reason: 'promo captures missing (tools/run.sh capture with -Phandback.capturePromo=true)' });
      continue;
    }
    const layers = await renderLayers(page, play);
    const out = final ? join(ROOT, 'store', play, 'promo.mp4') : join(ROOT, args.out ?? `review-only/promo-review-${play}.mp4`);
    const py = ['tools/release/promo_compose.py', '--raw', raw, '--layers', layers.dir, '--out', out];
    if (layers.rtl) py.push('--rtl');
    if (final) py.push('--masters', args.masters ?? '/root/artlist-masters');
    const r = spawnSync('python3', py, { cwd: ROOT, stdio: ['ignore', 'pipe', 'inherit'], encoding: 'utf8' });
    const res = r.status === 0 ? JSON.parse(r.stdout.trim().split('\n').pop()) : { error: `compose exit ${r.status}` };
    report.push({ play, status: r.status === 0 && Object.values(layers.fits).every(Boolean) && !(res.layers_clipped ?? []).length ? 'PASS' : 'FAIL', textFits: layers.fits, ...res });
    console.log(play, report.at(-1).status, res.lufs ?? '', res.error ?? '');
  }
  await browser.close();
  mkdirSync(join(ROOT, 'evidence', 'store'), { recursive: true });
  const name = final ? 'promo-final.json' : 'promo-review.json';
  const prev = existsSync(join(ROOT, 'evidence/store', name)) ? JSON.parse(readFileSync(join(ROOT, 'evidence/store', name), 'utf8')) : [];
  const merged = [...prev.filter((p) => !wanted.includes(p.play)), ...report].sort((a, b) => a.play.localeCompare(b.play));
  writeFileSync(join(ROOT, 'evidence/store', name), JSON.stringify(merged, null, 1) + '\n');
  process.exit(report.some((r) => r.status === 'FAIL') ? 1 : 0);
}
main().catch((e) => { console.error(e); process.exit(1); });
