// Test fixtures: the 3-zone / 4-token scene from the spec and helpers to derive revisions.

export const IDS = {
  chairs: '3f1c9a52-7d4e-4b8a-9c21-5e6f7a8b9c01',
  signs: '8a2b4c6d-1e3f-4a5b-8c7d-9e0f1a2b3c04',
  table: 'c0ffee00-1234-4abc-8def-0123456789ab',
  key: '5b6c7d8e-9f0a-4b1c-8d2e-3f4a5b6c7d8e',
};

export const ZONES = {
  living: 'a1b2c3d4-0000-4000-8000-000000000001',
  hall: 'a1b2c3d4-0000-4000-8000-000000000002',
  kitchen: 'a1b2c3d4-0000-4000-8000-000000000003',
};

const BASE_TOKENS = {
  chairs: { n: 1, zone: 'living', left: 3, blocked: 0, total: 12, state: 'open', task: false },
  signs: { n: 2, zone: 'hall', left: 0, blocked: 1, total: 2, state: 'blocked', task: false },
  table: { n: 3, zone: 'living', left: 0, blocked: 0, total: 1, state: 'done', task: false },
  key: { n: 4, zone: 'kitchen', left: 1, blocked: 0, total: 1, state: 'open', task: true },
};

export const NAMES = {
  en: ['Living room · shelf', 'Hallway', 'Kitchen'],
  // Arabic, Hebrew, Hebrew with digits.
  rtl: ['غرفة المعيشة · الرف', 'מסדרון', 'מטבח 2'],
  // Thai, Chinese, Japanese.
  mixed: ['ห้องครัว', '客厅 · 书架', '玄関'],
};

export const LABELS = {
  en: { done: 'Done', left: 'left', blocked: 'blocked' },
  ar: { done: 'تم', left: 'متبقي', blocked: 'محجوب' },
};

/** Builds a scene object; `patch` overrides token fields, e.g. { chairs: { left: 0, state: 'done' } }. */
export function sceneObj(rev, { dir = 'ltr', reducedMotion = false, tier = 'full', dark = false, names = NAMES.en, labels = LABELS.en, patch = {} } = {}) {
  const zoneKeys = ['living', 'hall', 'kitchen'];
  return {
    v: 1,
    rev,
    dir,
    reducedMotion,
    tier,
    dark,
    zones: zoneKeys.map((k, i) => ({ id: ZONES[k], name: names[i], order: i })),
    tokens: Object.entries(BASE_TOKENS).map(([k, t]) => {
      const merged = { ...t, ...(patch[k] ?? {}) };
      return {
        id: IDS[k], n: merged.n, zone: ZONES[merged.zone], left: merged.left, blocked: merged.blocked,
        total: merged.total, state: merged.state, task: merged.task,
      };
    }),
    labels,
  };
}

export const scene = (rev, opts) => JSON.stringify(sceneObj(rev, opts));
export const CHAIRS_DONE = { chairs: { left: 0, state: 'done' } };

/** Maximum-size scene: 48 zones, 240 tokens (tall 10-disc stacks, tasks, blocked, done). */
export function stressScene(rev, { doneMod = 3, dir = 'ltr' } = {}) {
  const zones = Array.from({ length: 48 }, (_, i) => ({ id: `a1b2c3d4-0000-4000-8000-${String(i).padStart(12, '0')}`, name: `Zone ${i + 1} · shelf ${String.fromCharCode(65 + (i % 26))}`, order: i }));
  const tokens = Array.from({ length: 240 }, (_, i) => {
    const state = i % doneMod === 0 ? 'done' : i % 7 === 0 ? 'blocked' : 'open';
    return {
      id: `${(0x10000000 + i).toString(16)}-0000-4000-8000-000000000000`, n: i + 1, zone: zones[i % 48].id,
      left: state === 'open' ? 10 + (i % 5) : 0, blocked: state === 'blocked' ? 2 : 0, total: 20, state, task: i % 5 === 0,
    };
  });
  return JSON.stringify({ v: 1, rev, dir, reducedMotion: false, tier: 'full', dark: false, zones, tokens, labels: LABELS.en });
}
