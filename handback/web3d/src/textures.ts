// All text is drawn with the 2D canvas (system fonts only, no font files) and uploaded as
// CanvasTextures capped at 512 px. Received strings are only ever used as canvas text.

import { CanvasTexture, LinearFilter, LinearMipmapLinearFilter, SRGBColorSpace } from 'three';
import type { Dir } from './protocol';

const FONT_STACK = 'system-ui, sans-serif';
export const MAX_TEX = 512;

interface Ctx2D { c: HTMLCanvasElement; g: CanvasRenderingContext2D }

function newCanvas(w: number, h: number): Ctx2D {
  const c = document.createElement('canvas');
  c.width = Math.min(MAX_TEX, Math.max(1, Math.round(w)));
  c.height = Math.min(MAX_TEX, Math.max(1, Math.round(h)));
  const g = c.getContext('2d');
  if (g === null) throw new Error('2d canvas unavailable');
  return { c, g };
}

function toTexture(c: HTMLCanvasElement, srgb: boolean, anisotropy: number): CanvasTexture {
  const t = new CanvasTexture(c);
  if (srgb) t.colorSpace = SRGBColorSpace;
  t.generateMipmaps = true;
  t.minFilter = LinearMipmapLinearFilter;
  t.magFilter = LinearFilter;
  t.anisotropy = anisotropy;
  t.needsUpdate = true;
  return t;
}

/** Removes control characters (incl. bidi-breaking line/paragraph separators); never interprets markup. */
export function cleanText(s: string): string {
  return s.replace(/[\u0000-\u001f\u007f-\u009f\u2028\u2029]/g, ' ').replace(/\s+/g, ' ').trim();
}

interface SegmenterLike { segment(s: string): Iterable<{ segment: string }> }
type SegmenterCtor = new (locale?: string, opts?: { granularity: string }) => SegmenterLike;

function graphemes(s: string): string[] {
  const Seg = (Intl as unknown as { Segmenter?: SegmenterCtor }).Segmenter;
  if (typeof Seg === 'function') {
    const out: string[] = [];
    for (const part of new Seg(undefined, { granularity: 'grapheme' }).segment(s)) out.push(part.segment);
    return out;
  }
  return Array.from(s);
}

/** Shrinks the font down to minPx, then ellipsizes by grapheme cluster. Returns the text to draw. */
function fitText(g: CanvasRenderingContext2D, text: string, maxW: number, weight: string, maxPx: number, minPx: number): { s: string; px: number } {
  let px = maxPx;
  for (;;) {
    g.font = `${weight} ${px}px ${FONT_STACK}`;
    if (g.measureText(text).width <= maxW || px <= minPx) break;
    px = Math.max(minPx, px - 2);
  }
  if (g.measureText(text).width <= maxW) return { s: text, px };
  const parts = graphemes(text);
  let lo = 0;
  let hi = parts.length;
  while (lo < hi) {
    const mid = (lo + hi + 1) >> 1;
    if (g.measureText(parts.slice(0, mid).join('').trimEnd() + '\u2026').width <= maxW) lo = mid;
    else hi = mid - 1;
  }
  return { s: parts.slice(0, lo).join('').trimEnd() + '\u2026', px };
}

/**
 * Opaque label strip (background + ink text), e.g. a zone name. `aspect` = width / height of the quad
 * it is mapped onto (2..8). Text direction follows `dir`; alignment is at the start edge.
 */
export function stripTexture(text: string, dir: Dir, aspect: number, bg: string, ink: string, anisotropy: number): CanvasTexture {
  const w = MAX_TEX;
  const h = Math.round(w / Math.min(8, Math.max(2, aspect)));
  const { c, g } = newCanvas(w, h);
  g.fillStyle = bg;
  g.fillRect(0, 0, c.width, c.height);
  const pad = Math.round(h * 0.28);
  g.direction = dir;
  g.textAlign = 'start';
  g.textBaseline = 'middle';
  g.fillStyle = ink;
  const { s } = fitText(g, cleanText(text), c.width - 2 * pad, '600', Math.round(h * 0.54), Math.round(h * 0.36));
  g.fillText(s, dir === 'rtl' ? c.width - pad : pad, c.height * 0.53);
  return toTexture(c, true, anisotropy);
}

export interface Atlas { texture: CanvasTexture; advance: number; ink: number }

/** 4x4 atlas of the Latin digits 0-9 (white on transparent; only alpha is sampled). */
export function digitAtlas(anisotropy: number): Atlas {
  const cell = 128;
  const { c, g } = newCanvas(cell * 4, cell * 4);
  g.font = `700 100px ${FONT_STACK}`;
  g.textAlign = 'center';
  g.textBaseline = 'alphabetic';
  g.direction = 'ltr';
  g.fillStyle = '#ffffff';
  const m = g.measureText('0');
  const asc = m.actualBoundingBoxAscent > 0 ? m.actualBoundingBoxAscent : 72;
  for (let d = 0; d < 10; d++) {
    const cx = (d % 4) * cell + cell / 2;
    const cy = Math.floor(d / 4) * cell + cell / 2 + asc / 2;
    g.fillText(String(d), cx, cy);
  }
  return { texture: toTexture(c, false, anisotropy), advance: (m.width + 4) / cell, ink: asc / cell };
}

export interface Word { texture: CanvasTexture; aspect: number; ink: number; empty: boolean }

/** A single label word (e.g. labels.left) as white-on-transparent alpha mask, height 64 px. */
export function wordTexture(text: string, dir: Dir, anisotropy: number): Word {
  const h = 64;
  const probe = newCanvas(8, 8).g;
  const clean = cleanText(text);
  const fit = fitText(probe, clean, MAX_TEX - 12, '600', 42, 30);
  const s = fit.s;
  const width = Math.ceil(probe.measureText(s).width) + 12;
  const { c, g } = newCanvas(width, h);
  g.font = probe.font;
  g.direction = dir;
  g.textAlign = 'center';
  g.textBaseline = 'middle';
  g.fillStyle = '#ffffff';
  g.fillText(s, c.width / 2, h * 0.52);
  return { texture: toTexture(c, false, anisotropy), aspect: c.width / h, ink: (fit.px * 0.72) / h, empty: clean.length === 0 };
}
