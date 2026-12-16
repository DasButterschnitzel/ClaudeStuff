// Store icon (store/icon.png, 512x512) and per-locale feature graphics (store/<play>/feature.png, 1024x500),
// rendered in headless Chromium from original vector art. Fonts: pinned Noto/Inter files (OFL-1.1), never shipped in the app.
// Usage: node tools/release/store_art.mjs [all|en-US,de-DE]
import { createRequire } from 'node:module';
import { readFileSync, writeFileSync, existsSync, mkdirSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';
const { chromium } = createRequire(import.meta.url)('playwright'); // preinstalled Playwright + Chromium
import { scriptText, fontLinks } from './fonts.mjs';

const HERE = dirname(fileURLToPath(import.meta.url));
const ROOT = join(HERE, '..', '..');
const registry = JSON.parse(readFileSync(join(ROOT, 'tools/l10n/registry.json'), 'utf8')).locales;

const esc = (s) => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
const ICON_SVG = readFileSync(join(ROOT, 'store/src/icon.svg'), 'utf8');

// Original tabletop art: a felt panel, a dashed "where it belongs" ring, tokens on their way back, a done tray.
const TABLE = `
<svg viewBox="0 0 440 420" width="440" height="420" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
  <defs>
    <filter id="s" x="-20%" y="-20%" width="140%" height="160%"><feDropShadow dx="0" dy="5" stdDeviation="5" flood-color="#0b1517" flood-opacity=".35"/></filter>
    <pattern id="felt" width="6" height="6" patternUnits="userSpaceOnUse"><rect width="6" height="6" fill="#1d353b"/><circle cx="1.5" cy="1.5" r=".7" fill="#22404700"/><circle cx="4" cy="4" r=".6" fill="#25434a"/></pattern>
  </defs>
  <rect x="10" y="10" width="420" height="400" rx="34" fill="url(#felt)"/>
  <rect x="10" y="10" width="420" height="400" rx="34" fill="none" stroke="#2c4a51" stroke-width="2"/>
  <!-- where things belong -->
  <circle cx="150" cy="130" r="44" fill="none" stroke="#FBF7EE" stroke-opacity=".9" stroke-width="3.5" stroke-dasharray="9 7"/>
  <circle cx="300" cy="120" r="34" fill="none" stroke="#FBF7EE" stroke-opacity=".55" stroke-width="3" stroke-dasharray="7 6"/>
  <path d="M 214 222 C 196 196 180 182 168 170" fill="none" stroke="#F4C84C" stroke-width="4" stroke-linecap="round" stroke-dasharray="2 10"/>
  <g filter="url(#s)">
    <circle cx="300" cy="120" r="30" fill="#F4C84C"/><text x="300" y="131" text-anchor="middle" font-family="Inter, sans-serif" font-weight="800" font-size="30" fill="#172B30">2</text>
    <circle cx="230" cy="246" r="38" fill="#F4C84C"/><text x="230" y="260" text-anchor="middle" font-family="Inter, sans-serif" font-weight="800" font-size="38" fill="#172B30">1</text>
    <path d="M 312 222 L 362 222 L 374 234 L 374 284 L 312 284 Z" fill="#B5442E"/><text x="343" y="264" text-anchor="middle" font-family="Inter, sans-serif" font-weight="800" font-size="28" fill="#FBF7EE">3</text>
  </g>
  <!-- done tray -->
  <rect x="44" y="318" width="352" height="68" rx="20" fill="#13252a" stroke="#3E7B5A" stroke-width="3"/>
  <g filter="url(#s)">
    <circle cx="94" cy="352" r="24" fill="#3E7B5A"/><path d="M 83 352 l 8 8 l 15 -17" fill="none" stroke="#FBF7EE" stroke-width="5" stroke-linecap="round" stroke-linejoin="round"/>
    <circle cx="154" cy="352" r="24" fill="#3E7B5A"/><path d="M 143 352 l 8 8 l 15 -17" fill="none" stroke="#FBF7EE" stroke-width="5" stroke-linecap="round" stroke-linejoin="round"/>
    <circle cx="214" cy="352" r="24" fill="#3E7B5A"/><path d="M 203 352 l 8 8 l 15 -17" fill="none" stroke="#FBF7EE" stroke-width="5" stroke-linecap="round" stroke-linejoin="round"/>
  </g>
  <circle cx="274" cy="352" r="24" fill="none" stroke="#3E7B5A" stroke-width="3" stroke-dasharray="5 5"/>
  <circle cx="334" cy="352" r="24" fill="none" stroke="#3E7B5A" stroke-width="3" stroke-dasharray="5 5"/>
</svg>`;

function featureHtml(entry, tagline) {
  const { links, stack } = fontLinks(entry.script, entry.play);
  const st = scriptText(entry.script, entry.play);
  const rtl = entry.dir === 'rtl';
  return `<!doctype html><html lang="${entry.bcp47}" dir="${rtl ? 'rtl' : 'ltr'}"><head><meta charset="utf-8">${links}
<style>
  html,body{margin:0;width:1024px;height:500px;overflow:hidden;background:#FBF7EE}
  .wrap{position:absolute;inset:0;display:flex;flex-direction:${rtl ? 'row-reverse' : 'row'};align-items:center;padding:0 34px 0 64px;box-sizing:border-box;gap:30px}
  [dir=rtl] .wrap{padding:0 64px 0 34px}
  .text{flex:1;min-width:0;display:flex;flex-direction:column;justify-content:center;height:420px}
  .brand{display:flex;align-items:center;gap:16px;margin-bottom:28px;direction:ltr;${rtl ? 'justify-content:flex-end' : ''}}
  .brand svg{width:64px;height:64px;border-radius:16px}
  .brand b{font:700 34px/1 Inter, sans-serif;color:#172B30;letter-spacing:-.4px}
  .tag{font-family:${stack};font-weight:700;color:#172B30;font-size:64px;${st.css}overflow:visible}
  .bar{width:84px;height:10px;border-radius:5px;background:#F4C84C;margin-top:30px}
  .art{flex:none;width:440px;height:420px}
</style></head><body><div class="wrap">
  <div class="text"><div class="brand">${ICON_SVG.replace('width="432" height="432"', '')}<b>Placeback</b></div>
  <div class="tag" id="tag">${esc(tagline)}</div><div class="bar"></div></div>
  <div class="art">${TABLE}</div></div>
<script>
  // Shrink the tagline until it fits its box (at most 3 lines); report the result for the build log.
  document.fonts.ready.then(() => {
    const t = document.getElementById('tag');
    let size = 64;
    // Never clipped (overflow visible): the box may hold at most 262 px of line boxes and no line may overflow sideways.
    const over = () => t.offsetHeight > 262 || t.scrollWidth > t.clientWidth + 1;
    while (over() && size > 30) { size -= 2; t.style.fontSize = size + 'px'; }
    document.body.dataset.size = size;
    document.body.dataset.fit = String(!over());
    document.body.dataset.ready = '1';
  });
</script></body></html>`;
}

async function main() {
  const arg = process.argv[2] ?? 'all';
  const wanted = arg === 'all' ? registry.map((l) => l.play) : arg.split(',').map((s) => s.trim());
  const browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1024, height: 500 }, deviceScaleFactor: 1 });
  const log = [];

  // Icon: 512x512 full-bleed square (Play applies its own mask).
  await page.setViewportSize({ width: 512, height: 512 });
  await page.setContent(`<!doctype html><html><body style="margin:0">${ICON_SVG.replace('width="432" height="432"', 'width="512" height="512"')}</body></html>`);
  await page.screenshot({ path: join(ROOT, 'store/icon.png'), clip: { x: 0, y: 0, width: 512, height: 512 }, omitBackground: false });
  log.push({ file: 'store/icon.png', size: '512x512' });

  await page.setViewportSize({ width: 1024, height: 500 });
  for (const play of wanted) {
    const entry = registry.find((l) => l.play === play);
    if (!entry) throw new Error(`unknown locale ${play}`);
    const tagFile = join(ROOT, 'store', play, 'feature-tagline.txt');
    if (!existsSync(tagFile)) { log.push({ play, error: 'missing feature-tagline.txt' }); continue; }
    const tagline = readFileSync(tagFile, 'utf8').trim();
    const tmp = join(HERE, '.feature.html');
    writeFileSync(tmp, featureHtml(entry, tagline));
    await page.goto(pathToFileURL(tmp).href);
    await page.waitForFunction(() => document.body.dataset.ready === '1', null, { timeout: 30000 });
    const info = await page.evaluate(() => ({ size: +document.body.dataset.size, fit: document.body.dataset.fit === 'true' }));
    // Every character must come from the intended Noto face, not from a system fallback that happens to be
    // installed here: check each code point against the unicode-range of the loaded 700-weight faces.
    const covered = await page.evaluate((families) => {
      const faces = [...document.fonts].filter((f) => families.includes(f.family.replace(/"/g, '')) && f.status === 'loaded' && String(f.weight) === '700');
      const ranges = faces.flatMap((f) => f.unicodeRange.split(',').map((r) => {
        const [lo, hi] = r.trim().replace(/^U\+/i, '').split('-');
        return lo.includes('?') ? [parseInt(lo.replace(/\?/g, '0'), 16), parseInt(lo.replace(/\?/g, 'F'), 16)] : [parseInt(lo, 16), parseInt(hi ?? lo, 16)];
      }));
      const missing = [...new Set([...document.getElementById('tag').textContent])].filter((ch) => ch.trim())
        .filter((ch) => { const cp = ch.codePointAt(0); return !ranges.some(([lo, hi]) => cp >= lo && cp <= hi); });
      return missing.length ? missing.join('') : true;
    }, fontLinks(entry.script, play).stack.split(', ').map((f) => f.replace(/"/g, '')));
    const out = join(ROOT, 'store', play, 'feature.png');
    mkdirSync(dirname(out), { recursive: true });
    await page.screenshot({ path: out, clip: { x: 0, y: 0, width: 1024, height: 500 } });
    log.push({ play, tagline, fontSize: info.size, fits: info.fit, fontsCover: covered });
  }
  await browser.close();
  mkdirSync(join(ROOT, 'evidence/store'), { recursive: true });
  // Merge with earlier runs so a partial run (e.g. one locale) keeps the other locales' results.
  const repPath = join(ROOT, 'evidence/store/feature-render.json');
  const prev = existsSync(repPath) ? JSON.parse(readFileSync(repPath, 'utf8')) : [];
  const key = (l) => l.play ?? l.file;
  const merged = [...prev.filter((p) => !log.some((l) => key(l) === key(p))), ...log].sort((a, b) => key(a).localeCompare(key(b)));
  writeFileSync(repPath, JSON.stringify(merged, null, 1) + '\n');
  const bad = log.filter((l) => l.error || l.fits === false || (l.fontsCover !== undefined && l.fontsCover !== true));
  for (const b of bad) console.log('FAIL', JSON.stringify(b));
  console.log(`store art: icon + ${log.length - 1} feature graphic(s), ${bad.length} problem(s)`);
  process.exit(bad.length ? 1 : 0);
}
main().catch((e) => { console.error(e); process.exit(1); });
