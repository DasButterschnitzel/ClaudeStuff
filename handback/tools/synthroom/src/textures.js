// Procedural, seeded texture generation. No external images are used anywhere.
import * as THREE from 'three';

// mulberry32: tiny deterministic PRNG.
export function rng(seed) {
  let a = seed >>> 0;
  return function () {
    a |= 0; a = (a + 0x6D2B79F5) | 0;
    let t = Math.imul(a ^ (a >>> 15), 1 | a);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

// Radical inverse (Halton) for low-discrepancy jitter sequences.
export function halton(i, base) {
  let f = 1, r = 0;
  while (i > 0) { f /= base; r += f * (i % base); i = Math.floor(i / base); }
  return r;
}

// Periodic value noise on an integer lattice of `period` cells, sampled on a size x size grid.
function periodicValueNoise(size, period, rand) {
  const lat = new Float32Array(period * period);
  for (let i = 0; i < lat.length; i++) lat[i] = rand();
  const out = new Float32Array(size * size);
  for (let y = 0; y < size; y++) {
    const fy = (y / size) * period; const iy = Math.floor(fy); const ty = fy - iy;
    const sy = ty * ty * (3 - 2 * ty);
    const y0 = iy % period, y1 = (iy + 1) % period;
    for (let x = 0; x < size; x++) {
      const fx = (x / size) * period; const ix = Math.floor(fx); const tx = fx - ix;
      const sx = tx * tx * (3 - 2 * tx);
      const x0 = ix % period, x1 = (ix + 1) % period;
      const a = lat[y0 * period + x0], b = lat[y0 * period + x1];
      const c = lat[y1 * period + x0], d = lat[y1 * period + x1];
      out[y * size + x] = (a + (b - a) * sx) * (1 - sy) + (c + (d - c) * sx) * sy;
    }
  }
  return out;
}

function fbm(size, basePeriod, octaves, rand) {
  const acc = new Float32Array(size * size);
  let amp = 1, total = 0, period = basePeriod;
  for (let o = 0; o < octaves; o++) {
    const n = periodicValueNoise(size, period, rand);
    for (let i = 0; i < acc.length; i++) acc[i] += n[i] * amp;
    total += amp; amp *= 0.5; period *= 2;
    if (period > size) break;
  }
  // normalise to 0..1 using actual range so the full byte range is used
  let mn = Infinity, mx = -Infinity;
  for (let i = 0; i < acc.length; i++) { const v = acc[i] / total; acc[i] = v; if (v < mn) mn = v; if (v > mx) mx = v; }
  for (let i = 0; i < acc.length; i++) acc[i] = (acc[i] - mn) / (mx - mn);
  return acc;
}

// RGBA tileable noise: R = coarse fbm, G = medium fbm, B = fine fbm, A = white-ish fine noise.
export function makeNoiseTexture(seed = 1234, size = 512) {
  const r = rng(seed);
  const c0 = fbm(size, 4, 6, r);
  const c1 = fbm(size, 16, 5, r);
  const c2 = fbm(size, 64, 3, r);
  const c3 = fbm(size, 128, 2, r);
  const data = new Uint8Array(size * size * 4);
  for (let i = 0; i < size * size; i++) {
    data[i * 4 + 0] = Math.round(c0[i] * 255);
    data[i * 4 + 1] = Math.round(c1[i] * 255);
    data[i * 4 + 2] = Math.round(c2[i] * 255);
    data[i * 4 + 3] = Math.round(c3[i] * 255);
  }
  const tex = new THREE.DataTexture(data, size, size, THREE.RGBAFormat, THREE.UnsignedByteType);
  tex.wrapS = tex.wrapT = THREE.RepeatWrapping;
  tex.magFilter = THREE.LinearFilter;
  tex.minFilter = THREE.LinearMipmapLinearFilter;
  tex.generateMipmaps = true;
  tex.anisotropy = 8;
  tex.colorSpace = THREE.NoColorSpace;
  tex.needsUpdate = true;
  return tex;
}

// Exterior view seen through the windows: soft sky, distant hedge/tree line, all blurred.
// Returned as a linear-space float texture so it can be emissive and HDR.
export function makeExteriorTexture(seed, mode) {
  const W = 512, H = 512;
  const r = rng(seed);
  const tree = fbm(W, 6, 6, r);
  const leaf = fbm(W, 32, 4, r);
  const data = new Float32Array(W * H * 4);
  const dusk = mode === 'dusk';
  for (let y = 0; y < H; y++) {
    const v = y / (H - 1); // DataTexture row 0 = bottom (uv.y = 0)
    for (let x = 0; x < W; x++) {
      const i = y * W + x;
      // sky gradient (linear RGB, HDR)
      let sr, sg, sb;
      if (!dusk) {
        sr = 2.6 + 1.2 * v; sg = 2.9 + 1.1 * v; sb = 3.3 + 1.0 * v;
      } else {
        const t = Math.min(1, Math.max(0, (v - 0.25) / 0.75));
        sr = 1.6 * (1 - t) + 0.35 * t; sg = 0.75 * (1 - t) + 0.42 * t; sb = 0.45 * (1 - t) + 0.75 * t;
      }
      // tree line: height varies along x
      const hLine = 0.36 + 0.24 * tree[x] + 0.05 * leaf[i];
      const inTree = v < hLine;
      const edge = Math.min(1, Math.max(0, (hLine - v) / 0.06));
      let tr, tg, tb;
      const l = 0.55 + 0.45 * leaf[i];
      if (!dusk) { tr = 0.42 * l; tg = 0.55 * l; tb = 0.36 * l; } else { tr = 0.10 * l; tg = 0.10 * l; tb = 0.10 * l; }
      // ground band (lawn / path) at the very bottom
      if (v < 0.12) {
        const g = 0.8 + 0.2 * leaf[i];
        if (!dusk) { tr = 0.55 * g; tg = 0.66 * g; tb = 0.42 * g; } else { tr = 0.09 * g; tg = 0.09 * g; tb = 0.1 * g; }
      }
      const k = inTree || v < 0.12 ? (v < 0.12 ? 1 : edge) : 0;
      data[i * 4 + 0] = sr * (1 - k) + tr * k;
      data[i * 4 + 1] = sg * (1 - k) + tg * k;
      data[i * 4 + 2] = sb * (1 - k) + tb * k;
      data[i * 4 + 3] = 1;
    }
  }
  const half = new Uint16Array(data.length);
  for (let i = 0; i < data.length; i++) half[i] = THREE.DataUtils.toHalfFloat(data[i]);
  const tex = new THREE.DataTexture(half, W, H, THREE.RGBAFormat, THREE.HalfFloatType);
  tex.wrapS = THREE.RepeatWrapping; tex.wrapT = THREE.ClampToEdgeWrapping;
  tex.magFilter = THREE.LinearFilter; tex.minFilter = THREE.LinearFilter;
  tex.generateMipmaps = false;
  tex.colorSpace = THREE.NoColorSpace;
  tex.flipY = false;
  tex.needsUpdate = true;
  return tex;
}
