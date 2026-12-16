// Token visuals, transitions and per-frame instance emission.
// Each token is drawn in a "coin frame" (origin at the centre of its bottom disc, stack axis +y,
// printed-text up = -z). Standing (blocked) tokens are the same frame rotated 90 degrees about x,
// so the printed face looks toward the viewer side of the table.

import { Box3, Matrix4, Object3D, Vector3 } from 'three';
import { Assets, Pool } from './assets';
import { R, T, TILE, type Form, type Pill, type Shape, type Target } from './layout';
import type { Dir } from './protocol';

export const SLIDE_MS = 400;
/** Blocked tokens stand on edge, leaning back slightly so the printed face catches light and stays legible. */
const STAND_ANGLE = (72 * Math.PI) / 180;

export interface Visual {
  shape: Shape; form: Form; k: number; x: number; y: number; z: number; tilt: number;
  pill: Pill | null; n: number; inTray: boolean;
}

// t0 is NaN until the motion's first drawn frame: a transition starts at the frame that first shows
// it, not when the scene message arrived, so its progress depends only on frame times.
interface Motion { from: Visual; t0: number; dur: number; lift: number }

function progress(m: Motion, now: number): number {
  return Number.isNaN(m.t0) ? 0 : Math.min(1, Math.max(0, (now - m.t0) / m.dur));
}

interface Rec {
  id: string;
  to: Visual;
  motion: Motion | null;
  // Last drawn state, used for picking and the test hook.
  frame: Matrix4;
  kTop: number;
  shape: Shape;
  standing: boolean;
}

export function visualOf(t: Target): Visual {
  return {
    shape: t.shape, form: t.form, k: t.k, x: t.x, y: t.y, z: t.z,
    tilt: t.form === 'standing' ? 1 : 0, pill: t.pill, n: t.n, inTray: t.inTray,
  };
}

function ease(u: number): number {
  return u < 0.5 ? 4 * u * u * u : 1 - Math.pow(-2 * u + 2, 3) / 2;
}
function lerp(a: number, b: number, e: number): number {
  return a + (b - a) * e;
}
function halfHeight(shape: Shape): number {
  return shape === 'tile' ? TILE / 2 : R;
}

const NUM_H = 0.24; // visual height of the item number
const PILL_H = 0.2;
const PILL_TEXT = 0.12;
const PILL_Z = 0.25; // pill centre on the top face, toward the viewer edge
const NUM_Z_WITH_PILL = -0.09;

export class Tokens {
  private readonly recs = new Map<string, Rec>();
  private order: string[] = [];
  private drawnAt = 0; // time of the last emitted frame
  private readonly body: Record<'disc' | 'tile' | 'clipDisc' | 'clipTile', Pool>;
  private readonly outlineDisc: Pool;
  private readonly outlineTile: Pool;
  private readonly pillRect: Pool;
  private readonly pillCap: Pool;
  private readonly glyphs: Pool;
  private readonly wordLeft: Pool;
  private readonly wordBlocked: Pool;
  private readonly pools: Pool[];
  private readonly m = new Matrix4();
  private readonly f = new Matrix4();
  private readonly g = new Matrix4();
  private readonly flatRot = new Matrix4().makeRotationX(-Math.PI / 2);
  private readonly tmp = new Vector3();

  constructor(parent: Object3D, private readonly a: Assets, private readonly dir: Dir) {
    this.body = {
      disc: new Pool(parent, a.disc, a.token, { cast: true, receive: true }),
      tile: new Pool(parent, a.tile, a.token, { cast: true, receive: true }),
      clipDisc: new Pool(parent, a.clipDisc, a.token, { cast: true, receive: true }),
      clipTile: new Pool(parent, a.clipTile, a.token, { cast: true, receive: true }),
    };
    this.outlineDisc = new Pool(parent, a.clipDisc, a.outline, {});
    this.outlineTile = new Pool(parent, a.clipTile, a.outline, {});
    this.pillRect = new Pool(parent, a.quad, a.pill, { order: 1 });
    this.pillCap = new Pool(parent, a.cap, a.pill, { order: 1 });
    this.glyphs = new Pool(parent, a.quad, a.glyph, { glyph: true, order: 2 });
    this.wordLeft = new Pool(parent, a.quad, a.wordLeftMat, { order: 2 });
    this.wordBlocked = new Pool(parent, a.quad, a.wordBlockedMat, { order: 2 });
    this.pools = [
      this.body.disc, this.body.tile, this.body.clipDisc, this.body.clipTile, this.outlineDisc, this.outlineTile,
      this.pillRect, this.pillCap, this.glyphs, this.wordLeft, this.wordBlocked,
    ];
  }

  /**
   * Applies new targets. Tokens whose visual changed slide from where they were last drawn
   * (unless `instant`); the slide starts at the next emitted frame. Returns true if any motion started.
   */
  setTargets(targets: Target[], instant: boolean): boolean {
    let moving = false;
    const seen = new Set<string>();
    for (const t of targets) {
      seen.add(t.id);
      const to = visualOf(t);
      const rec = this.recs.get(t.id);
      if (rec === undefined) {
        this.recs.set(t.id, { id: t.id, to, motion: null, frame: new Matrix4(), kTop: to.k, shape: to.shape, standing: to.tilt > 0.5 });
        continue;
      }
      if (instant || sameVisual(rec.to, to)) {
        if (instant) rec.motion = null;
        rec.to = to;
        continue;
      }
      const from = this.snapshot(rec, this.drawnAt);
      const dist = Math.hypot(to.x - from.x, to.z - from.z);
      // Long moves arc high enough to clear the tallest tokens on the way (10-disc stack / standing token).
      rec.motion = { from, t0: Number.NaN, dur: SLIDE_MS, lift: dist > 0.2 ? Math.min(1.4, 0.35 + dist * 0.12) : 0 };
      rec.to = to;
      moving = true;
    }
    for (const id of Array.from(this.recs.keys())) if (!seen.has(id)) this.recs.delete(id);
    this.order = targets.map((t) => t.id);
    return moving;
  }

  /** Jumps every running motion to its end (used when the page is hidden). */
  finishAll(): void {
    for (const r of this.recs.values()) r.motion = null;
  }

  /** True while any motion record exists (including one that ends this frame and still needs drawing). */
  hasMotion(): boolean {
    for (const r of this.recs.values()) if (r.motion !== null) return true;
    return false;
  }

  animating(now: number): boolean {
    for (const r of this.recs.values()) if (r.motion !== null && progress(r.motion, now) < 1) return true;
    return false;
  }

  /** Visual drawn at `now` (frozen at the motion's midpoint switch for discrete properties). */
  private snapshot(rec: Rec, now: number): Visual {
    const mo = rec.motion;
    if (mo === null) return { ...rec.to };
    const u = progress(mo, now);
    if (u >= 1) return { ...rec.to };
    const e = ease(u);
    const A = mo.from;
    const B = rec.to;
    const base = e < 0.5 ? A : B;
    return {
      ...base,
      x: lerp(A.x, B.x, e), y: lerp(A.y, B.y, e), z: lerp(A.z, B.z, e), tilt: lerp(A.tilt, B.tilt, e),
      k: Math.min(A.k, B.k) || 1,
    };
  }

  /** Writes all instance buffers for time `now`. */
  emit(now: number): void {
    this.drawnAt = now;
    for (const p of this.pools) p.begin();
    for (const id of this.order) {
      const rec = this.recs.get(id);
      if (rec === undefined) continue;
      const mo = rec.motion;
      if (mo !== null && Number.isNaN(mo.t0)) mo.t0 = now;
      if (mo !== null && progress(mo, now) >= 1) rec.motion = null;
      if (rec.motion === null) {
        const v = rec.to;
        this.frameOf(this.f, v.x, v.y, v.z, v.tilt, v.shape);
        this.stack(v, this.f, 0, v.k, 1);
        this.decor(rec, v, this.f, v.k);
        continue;
      }
      const m = rec.motion;
      const e = ease(progress(m, now));
      const A = m.from;
      const B = rec.to;
      const shown = e < 0.5 ? A : B;
      const inPlace = Math.abs(A.x - B.x) + Math.abs(A.z - B.z) + Math.abs(A.y - B.y) < 1e-3 && A.tilt === B.tilt;
      if (inPlace) {
        this.frameOf(this.f, B.x, B.y, B.z, B.tilt, shown.shape);
        const lo = Math.min(A.k, B.k);
        const hi = Math.max(A.k, B.k);
        this.stack(shown, this.f, 0, lo, 1);
        this.stack(shown, this.f, lo, hi, A.k > B.k ? 1 - e : e);
        this.decor(rec, shown, this.f, e < 0.5 ? A.k : B.k);
        continue;
      }
      // Moving: the top kMove discs of A travel (with a small arc) and become the bottom of B.
      const kMove = Math.max(1, Math.min(A.k, B.k));
      const offA = Math.max(0, A.k - kMove);
      const y = lerp(A.y + offA * T, B.y, e) + m.lift * Math.sin(Math.PI * e);
      const tilt = lerp(A.tilt, B.tilt, e);
      this.frameOf(this.f, lerp(A.x, B.x, e), y, lerp(A.z, B.z, e), tilt, shown.shape);
      this.stack(shown, this.f, 0, kMove, 1);
      if (offA > 0) {
        this.frameOf(this.g, A.x, A.y, A.z, A.tilt, A.shape);
        this.stack(A, this.g, 0, offA, Math.max(0, 1 - 2 * e));
      }
      if (B.k > kMove) {
        this.frameOf(this.g, B.x, B.y, B.z, B.tilt, B.shape);
        this.stack(B, this.g, kMove, B.k, Math.max(0, 2 * e - 1));
      }
      // A moving token already shows its destination's badge (e.g. none once it is done).
      if (e >= 0.5 && B.k > kMove) this.decor(rec, B, this.g, B.k);
      else this.decor(rec, shown.pill === B.pill ? shown : { ...shown, pill: B.pill }, this.f, kMove);
    }
    for (const p of this.pools) p.end();
  }

  private frameOf(out: Matrix4, x: number, y: number, z: number, tilt: number, shape: Shape): Matrix4 {
    const a = tilt * STAND_ANGLE;
    const cy = y + halfHeight(shape) * Math.sin(a) + (T / 2) * Math.cos(a);
    out.makeRotationX(a);
    out.setPosition(x, cy, z);
    return out;
  }

  private stack(v: Visual, frame: Matrix4, i0: number, i1: number, scale: number): void {
    if (scale <= 0.001 || i1 <= i0) return;
    const standing = v.form === 'standing';
    const pool = standing ? (v.shape === 'tile' ? this.body.clipTile : this.body.clipDisc) : this.body[v.shape];
    for (let i = i0; i < i1; i++) {
      this.m.makeScale(scale, scale, scale).setPosition(0, i * T, 0).premultiply(frame);
      pool.push(this.m.elements);
    }
    if (standing) {
      const outline = v.shape === 'tile' ? this.outlineTile : this.outlineDisc;
      // Inverted hull: wider than the token but thinner, so it never pokes through the printed face.
      this.m.makeScale(1.1 * scale, 0.85 * scale, 1.1 * scale).premultiply(frame);
      outline.push(this.m.elements);
    }
  }

  /** Item number on the top face plus the count pill; records the pick frame. */
  private decor(rec: Rec, v: Visual, frame: Matrix4, kTop: number): void {
    rec.frame.copy(frame);
    rec.kTop = kTop;
    rec.shape = v.shape;
    rec.standing = v.tilt > 0.5;
    const top = (kTop - 1) * T + T / 2;
    const atlas = this.a.atlas;
    const pill = v.pill;
    // Item number.
    const digits = String(v.n);
    let gs = NUM_H / atlas.ink;
    let adv = atlas.advance * gs;
    const maxW = v.shape === 'tile' ? 0.62 : 0.58;
    if (digits.length * adv > maxW) {
      const s = maxW / (digits.length * adv);
      gs *= s;
      adv *= s;
    }
    const nz = pill !== null ? NUM_Z_WITH_PILL : 0;
    this.text(frame, digits, 0, top + 0.002, nz, gs, adv);
    if (pill === null) return;

    // Count pill: digits + label word, ordered by reading direction.
    const word = pill.word === 'left' ? this.a.wordLeft : this.a.wordBlocked;
    const wordPool = pill.word === 'left' ? this.wordLeft : this.wordBlocked;
    const cd = String(pill.count);
    const pgs = PILL_TEXT / atlas.ink;
    const padv = atlas.advance * pgs;
    const dw = cd.length * padv;
    let wh = PILL_TEXT / word.ink;
    let ww = wh * word.aspect;
    if (ww > 0.8) {
      wh *= 0.8 / ww;
      ww = 0.8;
    }
    const hasWord = !word.empty;
    const gap = hasWord ? 0.05 : 0;
    const cw = dw + gap + (hasWord ? ww : 0);
    const py = top + 0.003;
    this.place(frame, 0, py, PILL_Z, cw, PILL_H);
    this.pillRect.push(this.m.elements);
    this.place(frame, -cw / 2, py, PILL_Z, PILL_H, PILL_H);
    this.pillCap.push(this.m.elements);
    this.place(frame, cw / 2, py, PILL_Z, PILL_H, PILL_H);
    this.pillCap.push(this.m.elements);
    const rtl = this.dir === 'rtl';
    const xd = rtl ? cw / 2 - dw / 2 : -cw / 2 + dw / 2;
    this.text(frame, cd, xd, py + 0.002, PILL_Z, pgs, padv);
    if (hasWord) {
      const xw = rtl ? -cw / 2 + ww / 2 : cw / 2 - ww / 2;
      this.place(frame, xw, py + 0.002, PILL_Z, ww, wh);
      wordPool.push(this.m.elements);
    }
  }

  private text(frame: Matrix4, digits: string, cx: number, y: number, z: number, gs: number, adv: number): void {
    const x0 = cx - (digits.length * adv) / 2;
    for (let i = 0; i < digits.length; i++) {
      this.place(frame, x0 + adv * (i + 0.5), y, z, gs, gs);
      this.glyphs.push(this.m.elements, digits.charCodeAt(i) - 48);
    }
  }

  /** this.m = frame * translate(x,y,z) * (lie flat on the face) * scale(w,h). */
  private place(frame: Matrix4, x: number, y: number, z: number, w: number, h: number): void {
    this.m.makeScale(w, h, 1).premultiply(this.flatRot);
    this.m.setPosition(x, y, z);
    this.m.premultiply(frame);
  }

  /** World-space pick box of a token as last drawn (generous, for touch). */
  pickBox(id: string, out: Box3): Box3 | null {
    const r = this.recs.get(id);
    if (r === undefined) return null;
    const h = r.shape === 'tile' ? TILE / 2 : R;
    const depthPad = r.standing ? 0.22 : 0.06;
    out.makeEmpty();
    for (let i = 0; i < 8; i++) {
      this.tmp.set(i & 1 ? h + 0.06 : -h - 0.06, i & 2 ? (r.kTop - 1) * T + T / 2 + depthPad : -T / 2 - depthPad, i & 4 ? h + 0.06 : -h - 0.06);
      out.expandByPoint(this.tmp.applyMatrix4(r.frame));
    }
    return out;
  }

  /** Centre of the printed top face (world), as last drawn. */
  topCentre(id: string, out: Vector3): Vector3 | null {
    const r = this.recs.get(id);
    if (r === undefined) return null;
    return out.set(0, (r.kTop - 1) * T + T / 2, 0).applyMatrix4(r.frame);
  }

  ids(): readonly string[] {
    return this.order;
  }

  target(id: string): Visual | null {
    return this.recs.get(id)?.to ?? null;
  }

  isMoving(id: string): boolean {
    return this.recs.get(id)?.motion != null;
  }

  dispose(): void {
    for (const p of this.pools) p.dispose();
  }

  /** Removes the meshes from the scene without touching GPU state (used after a context loss). */
  detach(): void {
    for (const p of this.pools) p.mesh.removeFromParent();
  }

  /** Transfers token state (targets and running motions) from a previous instance after a rebuild. */
  adopt(prev: Tokens): void {
    for (const [id, r] of prev.recs) this.recs.set(id, { ...r, frame: r.frame.clone() });
    this.order = prev.order.slice();
    this.drawnAt = prev.drawnAt;
  }
}

function sameVisual(a: Visual, b: Visual): boolean {
  return a.shape === b.shape && a.form === b.form && a.k === b.k && a.x === b.x && a.y === b.y && a.z === b.z
    && a.tilt === b.tilt && a.n === b.n && a.inTray === b.inTray
    && (a.pill === b.pill || (a.pill !== null && b.pill !== null && a.pill.count === b.pill.count && a.pill.word === b.pill.word));
}
