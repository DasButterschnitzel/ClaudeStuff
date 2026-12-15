// Shared GPU assets (geometries, materials, text textures) for one style (tier + palette + labels).
// Rebuilt as a whole when the tier, the evening mode or the label words change; disposed on pagehide.

import {
  BackSide, BufferGeometry, Color, InstancedBufferAttribute, InstancedMesh, DynamicDrawUsage, Material,
  MeshBasicMaterial, MeshStandardMaterial, Object3D, ShaderMaterial, Texture,
} from 'three';
import type { Dir, Labels } from './protocol';
import type { Palette, TierParams } from './style';
import {
  capGeometry, clippedDiscGeometry, discGeometry, flatQuad, notchedTileGeometry, quad, tileGeometry, unitBox,
} from './geometry';
import { digitAtlas, wordTexture, type Atlas, type Word } from './textures';

const INK_VERTEX = /* glsl */ `
uniform float grid;
varying vec2 vUv;
#ifdef GLYPH_ATLAS
attribute float glyph;
#endif
void main() {
#ifdef GLYPH_ATLAS
  vec2 cell = vec2(mod(glyph, grid), grid - 1.0 - floor(glyph / grid));
  vUv = (uv + cell) / grid;
#else
  vUv = uv;
#endif
  gl_Position = projectionMatrix * modelViewMatrix * instanceMatrix * vec4(position, 1.0);
}`;

const INK_FRAGMENT = /* glsl */ `
uniform sampler2D map;
uniform vec3 ink;
uniform float cutoff;
varying vec2 vUv;
void main() {
  float a = texture2D(map, vUv).a;
  if (a < cutoff) discard;
  gl_FragColor = vec4(ink, a);
  #include <colorspace_fragment>
}`;

/** Ink text on an alpha mask. Opaque pass with alpha-to-coverage (MSAA) instead of blending. */
function inkMaterial(map: Texture, grid: number, ink: Color, msaa: boolean): ShaderMaterial {
  return new ShaderMaterial({
    uniforms: {
      map: { value: map }, ink: { value: ink }, grid: { value: grid }, cutoff: { value: msaa ? 0.04 : 0.45 },
    },
    defines: grid > 1 ? { GLYPH_ATLAS: '' } : {},
    vertexShader: INK_VERTEX,
    fragmentShader: INK_FRAGMENT,
    alphaToCoverage: msaa,
    polygonOffset: true,
    polygonOffsetFactor: -2,
    polygonOffsetUnits: -4,
  });
}

export class Assets {
  readonly disc: BufferGeometry;
  readonly tile: BufferGeometry;
  readonly clipDisc: BufferGeometry;
  readonly clipTile: BufferGeometry;
  readonly box: BufferGeometry;
  readonly flatQuad: BufferGeometry;
  readonly quad: BufferGeometry;
  readonly cap: BufferGeometry;

  readonly token: MeshStandardMaterial;
  readonly outline: MeshBasicMaterial;
  readonly felt: MeshStandardMaterial;
  readonly plate: MeshStandardMaterial;
  readonly trayFloor: MeshStandardMaterial;
  readonly rim: MeshStandardMaterial;
  readonly pill: MeshBasicMaterial;
  readonly glyph: ShaderMaterial;
  readonly wordLeftMat: ShaderMaterial;
  readonly wordBlockedMat: ShaderMaterial;

  readonly atlas: Atlas;
  readonly wordLeft: Word;
  readonly wordBlocked: Word;
  private readonly owned: { dispose(): void }[] = [];

  constructor(readonly tier: TierParams, readonly pal: Palette, labels: Labels, readonly dir: Dir, readonly anisotropy: number, msaa: boolean) {
    const g = <G extends BufferGeometry>(x: G): G => {
      this.owned.push(x);
      return x;
    };
    const m = <M extends Material>(x: M): M => {
      this.owned.push(x);
      return x;
    };
    const bevel = tier.shadows ? 2 : 1;
    this.disc = g(discGeometry(tier.segments));
    this.tile = g(tileGeometry());
    this.clipDisc = g(clippedDiscGeometry(tier.segments, bevel));
    this.clipTile = g(notchedTileGeometry(bevel));
    this.box = g(unitBox());
    this.flatQuad = g(flatQuad());
    this.quad = g(quad());
    this.cap = g(capGeometry(tier.segments));

    this.token = m(new MeshStandardMaterial({ color: pal.token, roughness: 0.52, metalness: 0 }));
    this.outline = m(new MeshBasicMaterial({ color: pal.ink, side: BackSide }));
    this.felt = m(new MeshStandardMaterial({ color: pal.felt, roughness: 0.97, metalness: 0 }));
    this.plate = m(new MeshStandardMaterial({ color: pal.plate, roughness: 0.92, metalness: 0 }));
    this.trayFloor = m(new MeshStandardMaterial({ color: pal.trayFloor, roughness: 0.97, metalness: 0 }));
    this.rim = m(new MeshStandardMaterial({ color: pal.rim, roughness: 0.7, metalness: 0 }));
    this.pill = m(new MeshBasicMaterial({ color: pal.pill, polygonOffset: true, polygonOffsetFactor: -1, polygonOffsetUnits: -2 }));

    this.atlas = digitAtlas(anisotropy);
    this.owned.push(this.atlas.texture);
    this.wordLeft = wordTexture(labels.left, dir, anisotropy);
    this.wordBlocked = wordTexture(labels.blocked, dir, anisotropy);
    this.owned.push(this.wordLeft.texture, this.wordBlocked.texture);
    const ink = new Color(pal.ink);
    this.glyph = m(inkMaterial(this.atlas.texture, 4, ink, msaa));
    this.wordLeftMat = m(inkMaterial(this.wordLeft.texture, 1, ink, msaa));
    this.wordBlockedMat = m(inkMaterial(this.wordBlocked.texture, 1, ink, msaa));
  }

  dispose(): void {
    for (const o of this.owned) o.dispose();
    this.owned.length = 0;
  }
}

export interface PoolOpts { cast?: boolean; receive?: boolean; glyph?: boolean; order?: number }

/** Growable InstancedMesh wrapper: buffers are reused frame to frame and only grow (doubling). */
export class Pool {
  mesh: InstancedMesh;
  n = 0;
  private cap = 0;
  private attr: InstancedBufferAttribute | null = null;
  private geo: BufferGeometry;

  constructor(private readonly parent: Object3D, private readonly base: BufferGeometry, private readonly mat: Material, private readonly opts: PoolOpts) {
    this.geo = base;
    this.mesh = this.create(16);
  }

  private create(cap: number): InstancedMesh {
    let geo = this.base;
    if (this.opts.glyph) {
      geo = this.base.clone();
      const a = new InstancedBufferAttribute(new Float32Array(cap), 1);
      a.setUsage(DynamicDrawUsage);
      geo.setAttribute('glyph', a);
      this.attr = a;
    }
    const mesh = new InstancedMesh(geo, this.mat, cap);
    mesh.instanceMatrix.setUsage(DynamicDrawUsage);
    mesh.frustumCulled = false;
    mesh.castShadow = this.opts.cast === true;
    mesh.receiveShadow = this.opts.receive === true;
    mesh.renderOrder = this.opts.order ?? 0;
    mesh.count = 0;
    mesh.visible = false;
    this.parent.add(mesh);
    this.cap = cap;
    this.geo = geo;
    return mesh;
  }

  begin(): void {
    this.n = 0;
  }

  push(e: ArrayLike<number>, glyph = 0): void {
    if (this.n >= this.cap) this.grow();
    const arr = this.mesh.instanceMatrix.array as Float32Array;
    const o = this.n * 16;
    for (let i = 0; i < 16; i++) arr[o + i] = e[i];
    if (this.attr !== null) (this.attr.array as Float32Array)[this.n] = glyph;
    this.n++;
  }

  private grow(): void {
    const old = this.mesh;
    const oldAttr = this.attr;
    const oldGeo = this.geo;
    const next = this.create(this.cap * 2);
    (next.instanceMatrix.array as Float32Array).set(old.instanceMatrix.array as Float32Array);
    if (oldAttr !== null && this.attr !== null) (this.attr.array as Float32Array).set(oldAttr.array as Float32Array);
    this.parent.remove(old);
    old.dispose();
    if (this.opts.glyph) oldGeo.dispose();
    this.mesh = next;
  }

  end(): void {
    const m = this.mesh;
    m.count = this.n;
    m.visible = this.n > 0;
    if (this.n === 0) return;
    const im = m.instanceMatrix;
    im.clearUpdateRanges();
    im.addUpdateRange(0, this.n * 16);
    im.needsUpdate = true;
    if (this.attr !== null) {
      this.attr.clearUpdateRanges();
      this.attr.addUpdateRange(0, this.n);
      this.attr.needsUpdate = true;
    }
  }

  dispose(): void {
    this.parent.remove(this.mesh);
    this.mesh.dispose();
    if (this.opts.glyph) this.geo.dispose();
  }
}
