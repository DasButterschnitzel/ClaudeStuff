// Bridge protocol between the Handback app (Kotlin owns every decision) and this page.
// Inbound messages are validated strictly; anything unexpected is ignored without side effects.

export const PROTOCOL_VERSION = 1;
export const MAX_INBOUND_BYTES = 64 * 1024;
export const MAX_OUTBOUND_BYTES = 512;
export const MAX_ZONES = 48;
export const MAX_TOKENS = 240;
export const MAX_TEXT = 120;
export const MAX_ZONE_ID = 64;
export const MAX_REV = 2147483647; // Kotlin Int
export const MAX_COUNT = 1000000;
export const MAX_N = 999999;

export type Dir = 'ltr' | 'rtl';
export type Tier = 'full' | 'reduced';
export type TokenState = 'open' | 'done' | 'blocked';
export type ViewCmd = 'reset' | 'rotateLeft' | 'rotateRight' | 'zoomIn' | 'zoomOut' | 'reveal';
export type FaultCode = 'webgl2_unavailable' | 'context_lost' | 'frame_budget' | 'script_error';

export interface Zone { id: string; name: string; order: number }
export interface Token {
  id: string; n: number; zone: string; left: number; blocked: number; total: number;
  state: TokenState; task: boolean;
}
export interface Labels { done: string; left: string; blocked: string }
export interface Scene {
  rev: number; dir: Dir; reducedMotion: boolean; tier: Tier; dark: boolean;
  zones: Zone[]; tokens: Token[]; labels: Labels;
}
export type Inbound = { kind: 'scene'; scene: Scene } | { kind: 'view'; cmd: ViewCmd };

const SCENE_KEYS = ['v', 'rev', 'dir', 'reducedMotion', 'tier', 'dark', 'zones', 'tokens', 'labels'] as const;
const VIEW_KEYS = ['v', 'type', 'cmd'] as const;
const ZONE_KEYS = ['id', 'name', 'order'] as const;
const TOKEN_KEYS = ['id', 'n', 'zone', 'left', 'blocked', 'total', 'state', 'task'] as const;
const LABEL_KEYS = ['done', 'left', 'blocked'] as const;
const VIEW_CMDS: readonly string[] = ['reset', 'rotateLeft', 'rotateRight', 'zoomIn', 'zoomOut', 'reveal'];
const TOKEN_STATES: readonly string[] = ['open', 'done', 'blocked'];
// Same shape the Kotlin parser accepts for `select` tokens.
const TOKEN_ID = /^[0-9a-f-]{36}$/;

type Obj = Record<string, unknown>;

function isObj(x: unknown): x is Obj {
  return typeof x === 'object' && x !== null && !Array.isArray(x);
}

function hasExactKeys(o: Obj, keys: readonly string[]): boolean {
  const own = Object.keys(o);
  if (own.length !== keys.length) return false;
  for (const k of own) if (keys.indexOf(k) < 0) return false;
  return true;
}

function isInt(x: unknown, min: number, max: number): x is number {
  return typeof x === 'number' && Number.isInteger(x) && x >= min && x <= max;
}

function isText(x: unknown, min: number, max: number): x is string {
  return typeof x === 'string' && x.length >= min && x.length <= max;
}

let encoder: TextEncoder | null = null;
export function utf8Length(s: string): number {
  if (encoder === null) encoder = new TextEncoder();
  return encoder.encode(s).length;
}

/** Parses one inbound string. Returns null for anything that is not exactly a valid message. */
export function parseInbound(data: unknown): Inbound | null {
  if (typeof data !== 'string') return null;
  // Each UTF-16 unit is at least one UTF-8 byte, so this cheap check is a safe early exit.
  if (data.length > MAX_INBOUND_BYTES || utf8Length(data) > MAX_INBOUND_BYTES) return null;
  let raw: unknown;
  try {
    raw = JSON.parse(data);
  } catch {
    return null;
  }
  if (!isObj(raw)) return null;
  if (raw.v !== PROTOCOL_VERSION) return null;
  if ('type' in raw) return parseView(raw);
  return parseScene(raw);
}

function parseView(o: Obj): Inbound | null {
  if (!hasExactKeys(o, VIEW_KEYS)) return null;
  if (o.type !== 'view') return null;
  if (typeof o.cmd !== 'string' || VIEW_CMDS.indexOf(o.cmd) < 0) return null;
  return { kind: 'view', cmd: o.cmd as ViewCmd };
}

function parseScene(o: Obj): Inbound | null {
  if (!hasExactKeys(o, SCENE_KEYS)) return null;
  if (!isInt(o.rev, 1, MAX_REV)) return null;
  if (o.dir !== 'ltr' && o.dir !== 'rtl') return null;
  if (typeof o.reducedMotion !== 'boolean' || typeof o.dark !== 'boolean') return null;
  if (o.tier !== 'full' && o.tier !== 'reduced') return null;
  if (!Array.isArray(o.zones) || o.zones.length > MAX_ZONES) return null;
  if (!Array.isArray(o.tokens) || o.tokens.length > MAX_TOKENS) return null;
  const lab = o.labels;
  if (!isObj(lab) || !hasExactKeys(lab, LABEL_KEYS)) return null;
  if (!isText(lab.done, 0, MAX_TEXT) || !isText(lab.left, 0, MAX_TEXT) || !isText(lab.blocked, 0, MAX_TEXT)) return null;

  const zones: Zone[] = [];
  const zoneIds = new Set<string>();
  for (const z of o.zones as unknown[]) {
    if (!isObj(z) || !hasExactKeys(z, ZONE_KEYS)) return null;
    if (!isText(z.id, 1, MAX_ZONE_ID) || zoneIds.has(z.id)) return null;
    if (!isText(z.name, 0, MAX_TEXT)) return null;
    if (!isInt(z.order, -MAX_REV - 1, MAX_REV)) return null;
    zoneIds.add(z.id);
    zones.push({ id: z.id, name: z.name, order: z.order });
  }

  const tokens: Token[] = [];
  const tokenIds = new Set<string>();
  for (const t of o.tokens as unknown[]) {
    if (!isObj(t) || !hasExactKeys(t, TOKEN_KEYS)) return null;
    if (typeof t.id !== 'string' || !TOKEN_ID.test(t.id) || tokenIds.has(t.id)) return null;
    if (!isInt(t.n, 0, MAX_N)) return null;
    if (typeof t.zone !== 'string' || !zoneIds.has(t.zone)) return null;
    if (!isInt(t.left, 0, MAX_COUNT) || !isInt(t.blocked, 0, MAX_COUNT) || !isInt(t.total, 0, MAX_COUNT)) return null;
    if (typeof t.state !== 'string' || TOKEN_STATES.indexOf(t.state) < 0) return null;
    if (typeof t.task !== 'boolean') return null;
    tokenIds.add(t.id);
    tokens.push({
      id: t.id, n: t.n, zone: t.zone, left: t.left, blocked: t.blocked, total: t.total,
      state: t.state as TokenState, task: t.task,
    });
  }

  return {
    kind: 'scene',
    scene: {
      rev: o.rev, dir: o.dir, reducedMotion: o.reducedMotion, tier: o.tier, dark: o.dark,
      zones, tokens, labels: { done: lab.done, left: lab.left, blocked: lab.blocked },
    },
  };
}

// Outbound builders: exact key sets and order, as the Kotlin parser expects.
export function msgReady(): string {
  return JSON.stringify({ v: PROTOCOL_VERSION, type: 'ready', rev: 0 });
}
export function msgRendered(rev: number, tokens: number): string {
  return JSON.stringify({ v: PROTOCOL_VERSION, type: 'rendered', rev, tokens });
}
export function msgSelect(rev: number, token: string): string {
  return JSON.stringify({ v: PROTOCOL_VERSION, type: 'select', rev, token });
}
export function msgFault(rev: number, code: FaultCode): string {
  return JSON.stringify({ v: PROTOCOL_VERSION, type: 'fault', rev, code });
}
