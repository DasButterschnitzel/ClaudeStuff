// Deterministic tabletop layout. A pure function of the scene data plus the viewport class
// (portrait or landscape): the same input always yields the same positions, and a token keeps
// its zone slot across updates (slots are reserved for finished tokens too).
// This is a schematic board, not a floor plan: positions carry no spatial meaning.

import type { Scene, Token, Zone, Dir } from './protocol';

export const R = 0.4; // disc radius
export const T = 0.09; // disc thickness
export const TILE = 0.78; // task tile side
export const MAX_STACK = 10;
export const SLOT_X = 1.3;
export const SLOT_Z = 1.3;
export const PLATE_PAD = 0.28;
export const LABEL_D = 0.62;
export const PLATE_H = 0.05;
export const TRAY_RIM = 0.14;
export const TRAY_FLOOR_Y = 0.02;
export const TRAY_RIM_H = 0.1;
const GAP_X = 0.45;
const GAP_Z = 0.95;
const MARGIN = 0.7;
const TRAY_P = 0.98;
const TRAY_PAD = 0.3;
const TRAY_GAP = 1.0;
const TRAY_MAX_ROWS = 3;

export type Form = 'stack' | 'flat' | 'standing';
export type Shape = 'disc' | 'tile';
export type PillWord = 'left' | 'blocked';

export interface Rect { x0: number; x1: number; z0: number; z1: number }
export interface PlateBox extends Rect { zoneId: string; name: string }
export interface Pill { count: number; word: PillWord }
export interface Target {
  id: string; n: number; shape: Shape; form: Form; k: number;
  /** Base point: centre of the footprint, on the supporting surface. */
  x: number; y: number; z: number;
  inTray: boolean;
  pill: Pill | null;
}
export interface Layout {
  /** Changes only when static meshes (table, plates, labels, tray) must be rebuilt. */
  structureKey: string;
  dir: Dir;
  plates: PlateBox[];
  table: Rect;
  /** Outer rim of the completed tray; its label band is the front LABEL_D strip. */
  tray: Rect;
  targets: Target[];
  byId: Map<string, Target>;
}

/** Locale-independent, total order (UTF-16 code units). */
function cmpStr(a: string, b: string): number {
  return a < b ? -1 : a > b ? 1 : 0;
}
function cmpZone(a: Zone, b: Zone): number {
  return a.order - b.order || cmpStr(a.id, b.id);
}
function cmpToken(a: Token, b: Token): number {
  return a.n - b.n || cmpStr(a.id, b.id);
}

function clamp(v: number, lo: number, hi: number): number {
  return v < lo ? lo : v > hi ? hi : v;
}

export function computeLayout(scene: Scene, portrait: boolean): Layout {
  const rtl = scene.dir === 'rtl';
  const zones = scene.zones.slice().sort(cmpZone);
  const perZone = new Map<string, Token[]>();
  for (const z of zones) perZone.set(z.id, []);
  for (const t of scene.tokens) perZone.get(t.zone)!.push(t);
  for (const list of perZone.values()) list.sort(cmpToken);

  let maxCount = 1;
  for (const list of perZone.values()) maxCount = Math.max(maxCount, list.length);
  const K = clamp(Math.ceil(Math.sqrt(maxCount * 1.3)), 2, 16);
  const plateW = K * SLOT_X + 2 * PLATE_PAD;
  const plateD = (count: number): number => PLATE_PAD + Math.max(1, Math.ceil(count / K)) * SLOT_Z + LABEL_D;

  const nz = Math.max(1, zones.length);
  const total = scene.tokens.length;
  const trayGeom = (gridW: number) => {
    const perRow = Math.max(1, Math.floor((gridW - 2 * TRAY_RIM - TRAY_PAD) / TRAY_P));
    const rows = clamp(Math.ceil(total / perRow), 1, TRAY_MAX_ROWS);
    return { perRow, rows, depth: TRAY_RIM + TRAY_PAD + rows * TRAY_P + LABEL_D };
  };
  const rowDepths = (cols: number): number[] => {
    const depths: number[] = [];
    for (let i = 0; i < zones.length; i++) {
      const r = Math.floor(i / cols);
      const d = plateD(perZone.get(zones[i].id)!.length);
      depths[r] = Math.max(depths[r] ?? 0, d);
    }
    if (depths.length === 0) depths.push(plateD(0));
    return depths;
  };

  // Pick the column count whose table proportion best suits the viewport class
  // (portrait phones get a deep table, landscape tablets a wide one). Ties -> fewer columns.
  const targetAspect = portrait ? 2.6 : 0.62;
  let cols = 1;
  let best = Infinity;
  for (let c = 1; c <= nz; c++) {
    const gridW = c * plateW + (c - 1) * GAP_X;
    const depths = rowDepths(c);
    const gridD = depths.reduce((a, b) => a + b, 0) + (depths.length - 1) * GAP_Z;
    const depth = gridD + TRAY_GAP + trayGeom(gridW).depth + 2 * MARGIN;
    const score = Math.abs(Math.log(depth / (gridW + 2 * MARGIN) / targetAspect));
    if (score < best - 1e-9) {
      best = score;
      cols = c;
    }
  }

  const gridW = cols * plateW + (cols - 1) * GAP_X;
  const depths = rowDepths(cols);
  const gx0 = -gridW / 2;

  // Build front-to-back coordinates from the far edge (z grows toward the viewer).
  const plates: PlateBox[] = [];
  const targets = new Map<string, Target>();
  const rowFront: number[] = [];
  let z = 0;
  for (let r = 0; r < depths.length; r++) {
    z += depths[r];
    rowFront[r] = z;
    z += GAP_Z;
  }
  const gridFront = rowFront[rowFront.length - 1];

  zones.forEach((zone, i) => {
    const r = Math.floor(i / cols);
    const c = i % cols;
    const slotCol = rtl ? cols - 1 - c : c; // RTL fills the grid right-to-left; geometry is never mirrored
    const x0 = gx0 + slotCol * (plateW + GAP_X);
    const list = perZone.get(zone.id)!;
    const z1 = rowFront[r];
    const z0 = z1 - plateD(list.length);
    plates.push({ zoneId: zone.id, name: zone.name, x0, x1: x0 + plateW, z0, z1 });
    list.forEach((t, j) => {
      const q = Math.floor(j / K);
      const k = j % K;
      const x = rtl ? x0 + plateW - PLATE_PAD - SLOT_X * (k + 0.5) : x0 + PLATE_PAD + SLOT_X * (k + 0.5);
      targets.set(t.id, makeTarget(t, x, PLATE_H, z0 + PLATE_PAD + SLOT_Z * (q + 0.5), false));
    });
  });

  // Completed tray along the near edge; finished tokens lie flat there ordered by item number.
  const tg = trayGeom(gridW);
  const tray: Rect = { x0: gx0, x1: gx0 + gridW, z0: gridFront + TRAY_GAP, z1: gridFront + TRAY_GAP + tg.depth };
  const done = scene.tokens.filter((t) => t.state === 'done').sort(cmpToken);
  const cap = tg.perRow * tg.rows;
  done.forEach((t, i) => {
    const layer = Math.floor(i / cap);
    const j = i % cap;
    const q = Math.floor(j / tg.perRow);
    const c = j % tg.perRow;
    const inner = TRAY_RIM + TRAY_PAD / 2 + TRAY_P * (c + 0.5);
    const x = rtl ? tray.x1 - inner : tray.x0 + inner;
    const zz = tray.z0 + TRAY_RIM + TRAY_PAD / 2 + TRAY_P * (q + 0.5);
    targets.set(t.id, makeTarget(t, x, TRAY_FLOOR_Y + layer * T, zz, true));
  });

  const table: Rect = { x0: gx0 - MARGIN, x1: gx0 + gridW + MARGIN, z0: -MARGIN, z1: tray.z1 + MARGIN };
  // Centre the table on the origin.
  const dz = -(table.z0 + table.z1) / 2;
  const shift = (rc: Rect) => {
    rc.z0 += dz;
    rc.z1 += dz;
  };
  shift(table);
  shift(tray);
  for (const p of plates) shift(p);
  for (const t of targets.values()) t.z += dz;

  const ordered = scene.tokens.map((t) => targets.get(t.id)!);
  const structureKey = JSON.stringify([
    portrait, scene.dir, total, zones.map((zn) => [zn.id, zn.name, perZone.get(zn.id)!.length]),
  ]);
  return { structureKey, dir: scene.dir, plates, table, tray, targets: ordered, byId: targets };
}

function makeTarget(t: Token, x: number, y: number, z: number, inTray: boolean): Target {
  const shape = t.task ? 'tile' : 'disc';
  if (t.state === 'done') return { id: t.id, n: t.n, shape, form: 'flat', k: 1, x, y, z, inTray, pill: null };
  if (t.state === 'blocked') {
    return {
      id: t.id, n: t.n, shape, form: 'standing', k: 1, x, y, z, inTray,
      pill: t.blocked > 0 ? { count: t.blocked, word: 'blocked' } : null,
    };
  }
  return {
    id: t.id, n: t.n, shape, form: 'stack', k: clamp(t.left, 1, MAX_STACK), x, y, z, inTray,
    pill: { count: t.left, word: 'left' },
  };
}
