// Deterministic production build: dist/ = index.html + overview.js + overview.css, nothing else.
// Usage: node build.mjs            (prints sizes and sha256 of every dist file)
import { build } from 'esbuild';
import { createHash } from 'node:crypto';
import { copyFileSync, mkdirSync, readFileSync, readdirSync, rmSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = dirname(fileURLToPath(import.meta.url));
const dist = join(root, 'dist');
const THREE_DIR = join(root, 'node_modules', 'three');
const threeVersion = JSON.parse(readFileSync(join(THREE_DIR, 'package.json'), 'utf8')).version;
const threeLicense = readFileSync(join(THREE_DIR, 'LICENSE'), 'utf8').trim();
const CSP = "default-src 'none'; script-src 'self'; style-src 'self'; img-src 'self' data: blob:; connect-src 'none'; font-src 'none'; frame-src 'none'; worker-src 'none'; base-uri 'none'; form-action 'none'";

function fail(msg) {
  console.error(`build: ${msg}`);
  process.exit(1);
}

// three uses the XHTML namespace string only as the namespace argument of
// document.createElementNS(). In an HTML document document.documentElement.namespaceURI is exactly
// that namespace, so the substitution is behaviour-preserving and keeps every URL-shaped string out
// of the shipped bundle (the page makes no network requests either way).
const XHTML_NS = "'http://www.w3.org/1999/xhtml'";
const noUrlLiterals = {
  name: 'three-xhtml-namespace',
  setup(b) {
    b.onLoad({ filter: /[\\/]node_modules[\\/]three[\\/]build[\\/]three\.(core|module)\.js$/ }, (args) => {
      const src = readFileSync(args.path, 'utf8');
      const parts = src.split(XHTML_NS);
      return { contents: parts.join('document.documentElement.namespaceURI'), loader: 'js' };
    });
  },
};

const banner = [
  '/*! Handback overview (WebGL2). Bundles three.js ' + threeVersion + ':',
  threeLicense.replace(/\*\//g, '* /'),
  '*/',
].join('\n');

rmSync(dist, { recursive: true, force: true });
mkdirSync(dist, { recursive: true });

const result = await build({
  absWorkingDir: root,
  entryPoints: ['src/main.ts'],
  outfile: 'dist/overview.js',
  bundle: true,
  format: 'iife',
  platform: 'browser',
  target: ['es2020'],
  minify: true,
  treeShaking: true,
  sourcemap: false,
  legalComments: 'eof',
  charset: 'ascii',
  banner: { js: banner },
  define: { 'process.env.NODE_ENV': '"production"' },
  plugins: [noUrlLiterals],
  logLevel: 'warning',
  metafile: true,
});
if (result.errors.length > 0) fail('esbuild errors');

copyFileSync(join(root, 'src', 'index.html'), join(dist, 'index.html'));
copyFileSync(join(root, 'src', 'overview.css'), join(dist, 'overview.css'));

// ---- policy checks on the output
const files = readdirSync(dist).sort();
const expected = ['index.html', 'overview.css', 'overview.js'];
if (JSON.stringify(files) !== JSON.stringify(expected)) fail(`dist must contain exactly ${expected.join(', ')}; found ${files.join(', ')}`);
const text = Object.fromEntries(files.map((f) => [f, readFileSync(join(dist, f), 'utf8')]));
for (const [f, s] of Object.entries(text)) {
  if (/https?:\/\//i.test(s) || /\/\/[a-z0-9.-]+\.(com|net|org|io|dev)\b/i.test(s)) fail(`${f} contains a URL`);
  if (/sourceMappingURL/.test(s)) fail(`${f} references a source map`);
}
const js = text['overview.js'];
if (/\beval\s*\(/.test(js) || /new\s+Function\s*\(/.test(js) || /\bFunction\s*\(\s*["'`]/.test(js)) fail('overview.js contains eval/Function');
if (/set(Timeout|Interval)\s*\(\s*["'`]/.test(js)) fail('overview.js contains a string timer');
if (!js.includes('Permission is hereby granted')) fail('three.js license text missing from overview.js');
const html = text['index.html'];
if (!html.includes(`content="${CSP}"`)) fail('index.html CSP differs from the required policy');
if (/<style/i.test(html) || /\sstyle\s*=/i.test(html)) fail('index.html has inline styles');
for (const m of html.matchAll(/<script\b([^>]*)>([\s\S]*?)<\/script>/gi)) {
  if (!/\ssrc="overview\.js"/.test(m[1]) || m[2].trim() !== '') fail('index.html has an inline script');
}
if (/\son[a-z]+\s*=/i.test(html)) fail('index.html has inline event handlers');
const lic = readFileSync(join(root, 'THIRD_PARTY_LICENSES.txt'), 'utf8');
if (!lic.includes(threeLicense)) fail('THIRD_PARTY_LICENSES.txt does not contain the three.js LICENSE text');

const summary = {};
for (const f of files) {
  const buf = readFileSync(join(dist, f));
  summary[f] = { bytes: buf.length, sha256: createHash('sha256').update(buf).digest('hex') };
}
console.log(JSON.stringify(summary, null, 2));
