// Renders the brand PNGs from their HTML/SVG sources with Playwright (Chromium).
// Usage (from any directory):  node docs/brand/tools/render.js
// Outputs (all in docs/brand/):
//   design-directions.png (1440 px wide, full page)
//   direction-a-doorway.png, direction-b-night-market.png, direction-c-textile-grid.png
//   assets/icon-512.png, assets/icon-192.png, assets/icon-48.png         (from assets/hodi-mark.svg, transparent corners)
//   assets/icon-512-fullbleed.png                                        (square, no rounding: Play Store listing icon / PWA maskable)
//   assets/play-feature-graphic.png                                      (1024x500, from tools/play-feature-graphic.html)
// Google Fonts are loaded over the network; the script waits for document.fonts.ready.
const path = require('path');
const fs = require('fs');
const { chromium } = require('playwright');

const BRAND = path.resolve(__dirname, '..');
const ASSETS = path.join(BRAND, 'assets');
const url = (p) => 'file://' + p;

async function settle(page) {
  await page.waitForLoadState('networkidle');
  await page.evaluate(() => document.fonts.ready);
  await page.waitForTimeout(400);
}

(async () => {
  const browser = await chromium.launch();

  // 1) Design directions: full page + one PNG per direction section
  {
    const page = await browser.newPage({ viewport: { width: 1440, height: 1000 }, deviceScaleFactor: 1 });
    await page.goto(url(path.join(BRAND, 'design-directions.html')));
    await settle(page);
    await page.screenshot({ path: path.join(BRAND, 'design-directions.png'), fullPage: true });
    const sections = [
      ['#direction-a', 'direction-a-doorway.png'],
      ['#direction-b', 'direction-b-night-market.png'],
      ['#direction-c', 'direction-c-textile-grid.png'],
    ];
    for (const [sel, file] of sections) {
      // Clip to whole pixels inside the section so neighbouring sections do not bleed in.
      const box = await page.locator(sel).boundingBox();
      const y = Math.ceil(box.y);
      const h = Math.floor(box.y + box.height) - y;
      await page.screenshot({ path: path.join(BRAND, file), fullPage: true,
        clip: { x: Math.round(box.x), y, width: Math.round(box.width), height: h } });
    }
    await page.close();
  }

  // 2) App icons from hodi-mark.svg (rounded tile, transparent corners)
  const svg = fs.readFileSync(path.join(ASSETS, 'hodi-mark.svg'), 'utf8');
  for (const size of [512, 192, 48]) {
    const page = await browser.newPage({ viewport: { width: size, height: size }, deviceScaleFactor: 1 });
    await page.setContent(
      `<html><body style="margin:0;background:transparent">` +
      svg.replace('<svg ', `<svg width="${size}" height="${size}" style="display:block" `) +
      `</body></html>`);
    await page.screenshot({ path: path.join(ASSETS, `icon-${size}.png`), omitBackground: true });
    await page.close();
  }

  // 3) Full-bleed square variant (Google Play applies its own corner mask; also usable as PWA "maskable")
  {
    const size = 512;
    const square = svg.replace('rx="116"', 'rx="0"');
    const page = await browser.newPage({ viewport: { width: size, height: size }, deviceScaleFactor: 1 });
    await page.setContent(`<html><body style="margin:0">` +
      square.replace('<svg ', `<svg width="${size}" height="${size}" style="display:block" `) + `</body></html>`);
    await page.screenshot({ path: path.join(ASSETS, 'icon-512-fullbleed.png') });
    await page.close();
  }

  // 4) Google Play feature graphic 1024x500
  {
    const page = await browser.newPage({ viewport: { width: 1024, height: 500 }, deviceScaleFactor: 1 });
    await page.goto(url(path.join(__dirname, 'play-feature-graphic.html')));
    await settle(page);
    await page.screenshot({ path: path.join(ASSETS, 'play-feature-graphic.png') });
    await page.close();
  }

  await browser.close();
  console.log('done');
})();
