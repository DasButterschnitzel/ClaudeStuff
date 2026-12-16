// Shared font setup for headless-Chromium renders: one Noto family per script (OFL-1.1, pinned in package-lock.json).
import { existsSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';

const FS = join(dirname(fileURLToPath(import.meta.url)), 'node_modules', '@fontsource');

export const SCRIPT_FONT = {
  Latn: 'noto-sans', Cyrl: 'noto-sans', Grek: 'noto-sans', Arab: 'noto-sans-arabic', Armn: 'noto-sans-armenian',
  Beng: 'noto-sans-bengali', Deva: 'noto-sans-devanagari', Ethi: 'noto-sans-ethiopic', Geor: 'noto-sans-georgian',
  Gujr: 'noto-sans-gujarati', Guru: 'noto-sans-gurmukhi', Hebr: 'noto-sans-hebrew', Knda: 'noto-sans-kannada',
  Khmr: 'noto-sans-khmer', Laoo: 'noto-sans-lao', Mlym: 'noto-sans-malayalam', Mymr: 'noto-sans-myanmar',
  Sinh: 'noto-sans-sinhala', Taml: 'noto-sans-tamil', Telu: 'noto-sans-telugu', Thai: 'noto-sans-thai',
  Hans: 'noto-sans-sc', Hant: 'noto-sans-tc', Jpan: 'noto-sans-jp', Kore: 'noto-sans-kr',
};
export const familyName = (pkg) => pkg.split('-').map((w) => w[0].toUpperCase() + w.slice(1)).join(' ')
  .replace('Noto Sans Sc', 'Noto Sans SC').replace('Noto Sans Tc', 'Noto Sans TC').replace('Noto Sans Hk', 'Noto Sans HK')
  .replace('Noto Sans Jp', 'Noto Sans JP').replace('Noto Sans Kr', 'Noto Sans KR');

export function fontLinks(script, play) {
  let pkg = SCRIPT_FONT[script] ?? 'noto-sans';
  if (play === 'zh-HK') pkg = 'noto-sans-hk';
  if (play === 'ur') pkg = 'noto-nastaliq-urdu';
  const pkgs = [...new Set(['noto-sans', pkg])];
  const links = pkgs.flatMap((p) => ['400', '700'].map((w) => join(FS, p, `${w}.css`)).filter(existsSync))
    .map((f) => `<link rel="stylesheet" href="${pathToFileURL(f)}">`).join('\n');
  const stack = [familyName(pkg), 'Noto Sans'].map((f) => `"${f}"`).join(', ');
  return { links, stack };
}


/**
 * Line breaking and line height per script. Nastaliq (ur) and scripts with tall stacks need more room; clipping a
 * line box cuts their glyphs (seen in the first ur feature graphic). Hyphenation only where the browser has
 * dictionaries and the convention exists; Korean breaks between words, not syllables.
 */
const TALL = ['Mymr', 'Sinh', 'Khmr', 'Laoo', 'Thai', 'Taml', 'Mlym', 'Knda', 'Telu', 'Beng', 'Deva', 'Gujr', 'Guru',
  'Ethi', 'Arab', 'Hebr', 'Geor', 'Armn', 'Tibt'];
export function scriptText(script, play) {
  const lineHeight = play === 'ur' ? 2.0 : TALL.includes(script) ? 1.4 : 1.2;
  const hyphens = ['Latn', 'Cyrl', 'Grek'].includes(script) ? 'auto' : 'manual';
  const wordBreak = script === 'Kore' ? 'keep-all' : 'normal';
  return { lineHeight, css: `line-height:${lineHeight};hyphens:${hyphens};word-break:${wordBreak};overflow-wrap:normal;` };
}
