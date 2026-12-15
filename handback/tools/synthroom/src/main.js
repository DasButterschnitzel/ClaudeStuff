// Browser entry: progressive accumulation renderer for the synthetic hall.
// Each pass renders the scene with one jittered sample of every area light (window sky, sun disc,
// pendant shades) plus three "bounce" lights placed on room surfaces (an instant-radiosity style
// approximation of indirect light). Passes are averaged in a float buffer, which yields soft
// shadows, antialiasing and smooth indirect light. A final pass applies exposure, vignette,
// ACES tone mapping, sRGB encoding, a touch of lens CA, sharpening and sensor grain.
import * as THREE from 'three';
import { Reflector } from 'three/addons/objects/Reflector.js';
import { makeNoiseTexture, makeExteriorTexture, halton, rng } from './textures.js';
import { makeMaterials } from './materials.js';
import { buildHall, HALL, WINDOWS, PENDANTS, STAGE } from './scene.js';

const LIGHTING = {
  day: {
    exposure: 0.7,
    sun: { color: '#FFF1DD', intensity: 26.0, dir: [-0.80, -0.50, -0.33], spread: 0.025 },
    sky: { color: '#E4ECF4', intensity: 26.0 },
    pendant: { color: '#FFE2BC', intensity: 9.0, emissive: 9.0 },
    ambient: { color: '#FBF4EA', intensity: 2.2 },
    floorFill: { color: '#F2D9B8', intensity: 2.4 },
    envDiffuse: 0.16, envIntensity: 1.0, floorGloss: 0.55,
    exterior: 'day', wb: [1.0, 1.0, 1.0],
  },
  dusk: {
    exposure: 0.95,
    sun: { color: '#FF9A55', intensity: 2.4, dir: [-0.93, -0.16, -0.33], spread: 0.03 },
    sky: { color: '#9AA8C8', intensity: 4.0 },
    pendant: { color: '#FFC98A', intensity: 19.0, emissive: 16.0 },
    ambient: { color: '#FFE2C2', intensity: 0.6 },
    floorFill: { color: '#F0C89A', intensity: 0.45 },
    envDiffuse: 0.12, envIntensity: 0.6, floorGloss: 0.6,
    exterior: 'dusk', wb: [0.92, 0.97, 1.08],
  },
};

let renderer = null, canvas = null;
let noiseTex = null;

function ensureRenderer(W, H) {
  if (!renderer) {
    canvas = document.createElement('canvas');
    document.body.appendChild(canvas);
    renderer = new THREE.WebGLRenderer({ canvas, antialias: false, preserveDrawingBuffer: true, alpha: false });
    renderer.setPixelRatio(1);
    renderer.shadowMap.enabled = true;
    renderer.shadowMap.type = THREE.PCFShadowMap;
    renderer.toneMapping = THREE.ACESFilmicToneMapping;
    renderer.outputColorSpace = THREE.SRGBColorSpace;
    noiseTex = makeNoiseTexture(1234, 512);
  }
  renderer.setSize(W, H, false);
}

function makeEnvironment(L) {
  // Unlit proxy of the hall used only for specular reflections / a faint ambient term.
  const s = new THREE.Scene();
  const { x0, x1, z0, z1, h } = HALL;
  const mats = [
    new THREE.MeshBasicMaterial({ color: new THREE.Color(0.30, 0.28, 0.25), side: THREE.BackSide }), // +x (window wall)
    new THREE.MeshBasicMaterial({ color: new THREE.Color(0.55, 0.50, 0.44), side: THREE.BackSide }), // -x
    new THREE.MeshBasicMaterial({ color: new THREE.Color(0.40, 0.39, 0.36), side: THREE.BackSide }), // ceiling
    new THREE.MeshBasicMaterial({ color: new THREE.Color(0.30, 0.20, 0.11), side: THREE.BackSide }), // floor
    new THREE.MeshBasicMaterial({ color: new THREE.Color(0.42, 0.39, 0.35), side: THREE.BackSide }), // +z
    new THREE.MeshBasicMaterial({ color: new THREE.Color(0.10, 0.11, 0.12), side: THREE.BackSide }), // -z (curtain)
  ];
  const k = L === LIGHTING.dusk ? 0.35 : 1.0;
  mats.forEach(m => m.color.multiplyScalar(k));
  const room = new THREE.Mesh(new THREE.BoxGeometry(x1 - x0, h, z1 - z0), mats);
  room.position.set(0, h / 2, 0);
  s.add(room);
  const winMat = new THREE.MeshBasicMaterial({ color: L === LIGHTING.dusk ? new THREE.Color(0.9, 0.55, 0.4) : new THREE.Color(6, 6.4, 7), side: THREE.DoubleSide });
  for (const w of WINDOWS) {
    const m = new THREE.Mesh(new THREE.PlaneGeometry(w.w, w.y1 - w.y0), winMat);
    m.rotation.y = -Math.PI / 2; m.position.set(x1 - 0.01, (w.y0 + w.y1) / 2, w.zc); s.add(m);
  }
  const lampMat = new THREE.MeshBasicMaterial({ color: new THREE.Color(1, 0.85, 0.65).multiplyScalar(L.pendant.emissive) });
  for (const p of PENDANTS) {
    const m = new THREE.Mesh(new THREE.CircleGeometry(0.22, 24), lampMat);
    m.rotation.x = Math.PI / 2; m.position.set(p.x, p.y, p.z); s.add(m);
  }
  const pm = new THREE.PMREMGenerator(renderer);
  const rt = pm.fromScene(s, 0.02, 0.1, 50, { position: new THREE.Vector3(0, 1.6, 0), size: 256 });
  pm.dispose();
  return rt.texture;
}

function spot(color, angle, penumbra, decay, mapSize) {
  const l = new THREE.SpotLight(new THREE.Color(color), 1, 0, angle, penumbra, decay);
  l.castShadow = true;
  l.shadow.mapSize.set(mapSize, mapSize);
  l.shadow.camera.near = 0.05; l.shadow.camera.far = 30;
  l.shadow.bias = -0.0004; l.shadow.normalBias = 0.025; l.shadow.radius = 2.0;
  return l;
}

function buildRig(scene, L) {
  const rig = {};
  const sun = new THREE.DirectionalLight(new THREE.Color(L.sun.color), L.sun.intensity);
  sun.castShadow = true;
  sun.shadow.mapSize.set(2048, 2048);
  const sc = sun.shadow.camera; sc.left = -15; sc.right = 15; sc.top = 15; sc.bottom = -15; sc.near = 1; sc.far = 90;
  sun.shadow.bias = -0.0003; sun.shadow.normalBias = 0.03; sun.shadow.radius = 1.5;
  scene.add(sun); scene.add(sun.target);
  rig.sun = sun;
  rig.sky = WINDOWS.map(() => { const l = spot(L.sky.color, 1.22, 1.0, 2, 1024); scene.add(l); scene.add(l.target); return l; });
  rig.pendant = spot(L.pendant.color, 1.2, 0.75, 2, 1024); scene.add(rig.pendant); scene.add(rig.pendant.target);
  rig.floor = spot(L.floorFill.color, 1.35, 1.0, 1, 512); scene.add(rig.floor); scene.add(rig.floor.target);
  // "ambient" bounce: omni lights sampled through the room volume, with cube shadows (acts like AO'd fill)
  rig.amb = [0, 1].map(() => {
    const l = new THREE.PointLight(new THREE.Color(L.ambient.color), 1, 0, 1);
    l.castShadow = true; l.shadow.mapSize.set(256, 256); l.shadow.camera.near = 0.05; l.shadow.camera.far = 30;
    l.shadow.bias = -0.002; l.shadow.normalBias = 0.03; l.shadow.radius = 2.5;
    scene.add(l); return l;
  });
  return rig;
}

// Cranley-Patterson rotated Halton so each light gets its own decorrelated sequence.
function seqFactory(seed) {
  const r = rng(seed);
  const offs = Array.from({ length: 16 }, () => r());
  return (i, dim) => { const b = [2, 3, 5, 7, 11, 13, 17, 19, 23, 29, 31, 37, 41, 43, 47, 53][dim]; return (halton(i + 1, b) + offs[dim]) % 1; };
}

function setRig(rig, L, i, seq) {
  const { x0, x1, z0, z1, h } = HALL;
  // sun: jitter inside a small cone (sun disc + atmospheric haze)
  {
    const d = new THREE.Vector3(...L.sun.dir).normalize();
    const u = new THREE.Vector3().crossVectors(d, new THREE.Vector3(0, 1, 0)).normalize();
    const v = new THREE.Vector3().crossVectors(u, d).normalize();
    const r = Math.sqrt(seq(i, 0)) * L.sun.spread, a = seq(i, 1) * Math.PI * 2;
    const dj = d.clone().addScaledVector(u, r * Math.cos(a)).addScaledVector(v, r * Math.sin(a)).normalize();
    rig.sun.target.position.set(0, 2.1, 0);
    rig.sun.position.copy(dj).multiplyScalar(-40).add(rig.sun.target.position);
    rig.sun.intensity = L.sun.intensity;
  }
  // window sky: a spot light jittered over each opening, aimed into the room and slightly down
  WINDOWS.forEach((w, k) => {
    const l = rig.sky[k];
    const y = w.y0 + 0.05 + (w.y1 - w.y0 - 0.1) * seq(i, 2 + k * 2);
    const z = w.zc - w.w / 2 + 0.05 + (w.w - 0.1) * seq(i, 3 + k * 2);
    l.position.set(x1 - 0.02, y, z);
    l.target.position.set(x1 - 1.0, y - 0.42, z);
    l.intensity = L.sky.intensity * (w.w * (w.y1 - w.y0)) / 3.9;
  });
  // pendants: cycle through the six lamps, jitter over the diffuser disc
  {
    const p = PENDANTS[i % PENDANTS.length];
    const r = Math.sqrt(seq(i, 6)) * 0.17, a = seq(i, 7) * Math.PI * 2;
    rig.pendant.position.set(p.x + r * Math.cos(a), p.y - 0.005, p.z + r * Math.sin(a));
    rig.pendant.target.position.set(p.x + r * Math.cos(a), 0, p.z + r * Math.sin(a));
    rig.pendant.intensity = L.pendant.intensity * PENDANTS.length;
  }
  // bounce: floor (pointing up), half the samples biased to the sunlit side near the windows
  {
    const bias = (i % 2) === 0;
    const x = bias ? 1.0 + 4.6 * seq(i, 10) : x0 + 0.4 + (x1 - x0 - 0.8) * seq(i, 10);
    const z = z0 + 0.4 + (z1 - z0 - 0.8) * seq(i, 11);
    const y = (x > STAGE.x0 - 0.1 && x < STAGE.x1 + 0.1 && z < STAGE.z1 + 0.1) ? STAGE.h + 0.12 : 0.12;
    rig.floor.position.set(x, y, z); rig.floor.target.position.set(x, h, z);
    rig.floor.intensity = L.floorFill.intensity * 10;
  }
  // ambient bounce: two omni lights per pass, stratified through the free volume of the hall
  rig.amb.forEach((l, k) => {
    const x = x0 + 0.9 + (x1 - x0 - 1.8) * Math.pow(seq(i, 12 + k * 2), 0.8); // denser toward the windows (+x)
    const z = z0 + 0.9 + (z1 - z0 - 1.8) * seq(i, 13 + k * 2);
    const yMin = (x > STAGE.x0 - 0.2 && x < STAGE.x1 + 0.2 && z < STAGE.z1 + 0.2) ? STAGE.h + 0.6 : 0.9;
    const lo = k === 0 ? Math.max(yMin, 2.5) : yMin;
    const hi = k === 0 ? h - 0.4 : h - 0.8;
    const y = lo + (hi - lo) * seq(i, 8 + k);
    l.position.set(x, y, z);
    l.intensity = L.ambient.intensity * 10 / rig.amb.length;
  });
}

// Glossy varnish layer of the hall floor: a planar reflection added on top of the lit floor with
// Schlick Fresnel, modulated per plank. The lookup is jittered every pass (anisotropic, mostly
// vertical in screen space) so accumulation turns the mirror image into a soft glossy reflection.
function makeFloorReflection(W, H, noise, strength) {
  const shader = {
    name: 'FloorGloss',
    uniforms: { color: { value: null }, tDiffuse: { value: null }, textureMatrix: { value: null }, uJitter: { value: new THREE.Vector2() }, uStrength: { value: strength }, uNoise: { value: noise } },
    vertexShader: `
      uniform mat4 textureMatrix; varying vec4 vUv; varying vec3 vW;
      void main(){ vUv = textureMatrix * vec4(position, 1.0); vW = (modelMatrix * vec4(position, 1.0)).xyz; gl_Position = projectionMatrix * modelViewMatrix * vec4(position, 1.0); }`,
    fragmentShader: `
      uniform sampler2D tDiffuse; uniform vec2 uJitter; uniform float uStrength; uniform sampler2D uNoise;
      varying vec4 vUv; varying vec3 vW;
      float h12(vec2 p){ vec3 p3 = fract(vec3(p.xyx) * .1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
      void main(){
        vec2 fp = vW.xz;
        float W_ = 0.138;
        float cx = floor((fp.x + 200.0) / W_);
        float L_ = 1.25 + 1.6 * h12(vec2(cx, 3.71));
        float zz = fp.y + h12(vec2(cx, 7.13)) * 9.0 + 200.0;
        vec2 pid = vec2(cx, floor(zz / L_));
        float u = fract((fp.x + 200.0) / W_), v = fract(zz / L_);
        float seam = 1.0 - smoothstep(0.0006, 0.002, min(min(u, 1.0 - u) * W_, min(v, 1.0 - v) * L_));
        float gloss = (0.55 + 0.45 * h12(pid * 0.71 + 9.1)) * (0.75 + 0.5 * texture2D(uNoise, fp * 0.05).r) * (1.0 - seam);
        vec3 V = normalize(cameraPosition - vW);
        float F = 0.04 + 0.96 * pow(1.0 - clamp(V.y, 0.0, 1.0), 5.0);
        vec2 uv = vUv.xy / vUv.w + uJitter;
        vec3 refl = texture2D(tDiffuse, uv).rgb;
        gl_FragColor = vec4(refl * F * gloss * uStrength, 1.0);
      }`,
  };
  const geo = new THREE.PlaneGeometry(HALL.x1 - HALL.x0, HALL.z1 - HALL.z0);
  const r = new Reflector(geo, { textureWidth: Math.round(W / 3), textureHeight: Math.round(H / 3), clipBias: 0.003, multisample: 0, shader });
  r.rotation.x = -Math.PI / 2;
  r.position.y = 0.0008;
  r.material.transparent = true;
  r.material.blending = THREE.AdditiveBlending;
  r.material.depthWrite = false;
  r.userData.noOcclude = true;
  r.renderOrder = 10;
  return r;
}

function fsQuad(material) {
  const g = new THREE.BufferGeometry();
  g.setAttribute('position', new THREE.Float32BufferAttribute([-1, -1, 0, 3, -1, 0, -1, 3, 0], 3));
  g.setAttribute('uv', new THREE.Float32BufferAttribute([0, 0, 2, 0, 0, 2], 2));
  const m = new THREE.Mesh(g, material); m.frustumCulled = false;
  const s = new THREE.Scene(); s.add(m);
  return s;
}
const orthoCam = new THREE.OrthographicCamera(-1, 1, 1, -1, 0, 1);

function makeCamera(c, W, H) {
  const cam = new THREE.PerspectiveCamera(c.vfovDeg, W / H, 0.05, 60);
  cam.position.set(...c.pos);
  const yaw = THREE.MathUtils.degToRad(c.yawDeg), pitch = THREE.MathUtils.degToRad(c.pitchDeg);
  const dir = new THREE.Vector3(Math.sin(yaw) * Math.cos(pitch), Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
  cam.lookAt(cam.position.clone().add(dir));
  cam.rotateZ(THREE.MathUtils.degToRad(c.rollDeg || 0));
  cam.updateMatrixWorld(true);
  cam.updateProjectionMatrix();
  return cam;
}

function project(cam, p) {
  const v = p.clone().project(cam);
  const camSpace = p.clone().applyMatrix4(cam.matrixWorldInverse);
  return { x: (v.x + 1) / 2, y: (1 - v.y) / 2, inFront: camSpace.z < 0 };
}

function visibility(scene, cam, p, objectId) {
  const origin = cam.position.clone();
  const dir = p.clone().sub(origin); const dist = dir.length(); dir.normalize();
  const rc = new THREE.Raycaster(origin, dir, 0.01, dist + 0.5);
  const hits = rc.intersectObjects(scene.children, true).filter(hh => hh.object.isMesh && !hh.object.userData.noOcclude && hh.object.visible);
  const first = hits[0];
  if (!first) return { onObject: true, pointOccluded: false, firstHit: null };
  const pointOccluded = first.distance < dist - 0.02;
  const hitId = first.object.userData.objectId || null;
  let onObject;
  if (objectId) onObject = hitId === objectId || !pointOccluded;
  else onObject = !pointOccluded || first.distance > dist - 0.06;
  return { onObject, pointOccluded, firstHit: hitId, hitName: first.object.geometry.type, hitDist: first.distance, dist };
}

const nextFrame = () => new Promise(r => setTimeout(r, 0));

window.renderShot = async function (cfg) {
  const t0 = performance.now();
  const W = cfg.width, H = cfg.height;
  ensureRenderer(W, H);
  const L = LIGHTING[cfg.lighting];
  const ctx = { noise: noiseTex, envDiffuse: L.envDiffuse };
  const M = makeMaterials(ctx);
  M.diffuser.emissiveIntensity = L.pendant.emissive;
  const exteriorTex = makeExteriorTexture(31337, L.exterior);
  const { scene, objects, landmarks } = buildHall(M, { variant: cfg.variant, exteriorTex });
  scene.environment = makeEnvironment(L);
  scene.environmentIntensity = L.envIntensity;
  scene.background = new THREE.Color(0, 0, 0);
  const rig = buildRig(scene, L);
  const refl = makeFloorReflection(W, H, noiseTex, L.floorGloss);
  scene.add(refl);
  M.floor.envMapIntensity = 0.35;
  const cam = makeCamera(cfg.camera, W, H);
  if (cfg.isolate) {
    const keep = new Set(cfg.isolate.split('+'));
    const groups = { sun: [rig.sun], sky: rig.sky, pendant: [rig.pendant], floor: [rig.floor], amb: rig.amb };
    for (const [k, ls] of Object.entries(groups)) if (!keep.has(k)) ls.forEach(l => { l.visible = false; });
    if (!keep.has('env')) scene.environmentIntensity = 0;
  }

  const rtPass = new THREE.WebGLRenderTarget(W, H, { type: THREE.HalfFloatType, depthBuffer: true });
  const acc = [0, 1].map(() => new THREE.WebGLRenderTarget(W, H, { type: THREE.FloatType, depthBuffer: false }));
  const accMat = new THREE.ShaderMaterial({
    uniforms: { tPrev: { value: null }, tCur: { value: null }, uFirst: { value: 1 } },
    vertexShader: 'varying vec2 vUv; void main(){ vUv = uv; gl_Position = vec4(position.xy, 0.0, 1.0); }',
    fragmentShader: 'uniform sampler2D tPrev; uniform sampler2D tCur; uniform float uFirst; varying vec2 vUv; void main(){ vec4 c = texture2D(tCur, vUv); gl_FragColor = (uFirst > 0.5 ? c : texture2D(tPrev, vUv) + c); }',
    depthTest: false, depthWrite: false, toneMapped: false,
  });
  const accScene = fsQuad(accMat);
  const seq = seqFactory(cfg.seed);
  const N = cfg.passes;
  let cur = 0;
  for (let i = 0; i < N; i++) {
    setRig(rig, L, i, seq);
    // sub-pixel jitter (box filter, mean zero)
    const jx = ((0.5 + (i + 1) * 0.7548776662) % 1) - 0.5, jy = ((0.5 + (i + 1) * 0.5698402910) % 1) - 0.5; // R2 sequence
    cam.setViewOffset(W, H, jx, jy, W, H);
    { // glossy blur kernel for the floor reflection (gaussian-ish, stretched vertically)
      const a = ((i * 0.618034) % 1) * Math.PI * 2;
      const rr = Math.sqrt(-2 * Math.log(1 - ((i * 0.7548776662 + 0.31) % 1) * 0.999));
      refl.material.uniforms.uJitter.value.set(Math.cos(a) * rr * 0.004, Math.sin(a) * rr * 0.016);
    }
    renderer.setRenderTarget(rtPass);
    renderer.render(scene, cam);
    accMat.uniforms.tPrev.value = acc[cur].texture;
    accMat.uniforms.tCur.value = rtPass.texture;
    accMat.uniforms.uFirst.value = i === 0 ? 1 : 0;
    renderer.setRenderTarget(acc[1 - cur]);
    renderer.render(accScene, orthoCam);
    cur = 1 - cur;
    if (i % 4 === 3) { renderer.getContext().finish(); await nextFrame(); }
  }
  cam.clearViewOffset();
  cam.updateProjectionMatrix();

  // final: exposure, white balance, vignette, CA, ACES, sRGB, sharpening, grain
  const post = new THREE.ShaderMaterial({
    uniforms: {
      tAcc: { value: acc[cur].texture }, uScale: { value: 1 / N }, uExposure: { value: L.exposure * (cfg.exposureMul || 1) },
      uRes: { value: new THREE.Vector2(W, H) }, uSeed: { value: cfg.seed % 997 }, uWB: { value: new THREE.Vector3(...L.wb) },
      uGrain: { value: cfg.grain ?? 0.022 }, uVig: { value: cfg.vignette ?? 0.32 },
    },
    vertexShader: 'varying vec2 vUv; void main(){ vUv = uv; gl_Position = vec4(position.xy, 0.0, 1.0); }',
    fragmentShader: /* glsl */`
      uniform sampler2D tAcc; uniform float uScale; uniform float uExposure; uniform vec2 uRes; uniform float uSeed;
      uniform vec3 uWB; uniform float uGrain; uniform float uVig;
      varying vec2 vUv;
      float hh(vec2 p){ vec3 p3 = fract(vec3(p.xyx) * .1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
      float vnoise(vec2 p){ vec2 i = floor(p), f = fract(p); f = f*f*(3.0-2.0*f);
        return mix(mix(hh(i), hh(i+vec2(1,0)), f.x), mix(hh(i+vec2(0,1)), hh(i+vec2(1,1)), f.x), f.y); }
      vec3 S(vec2 uv){ return min(texture2D(tAcc, uv).rgb * uScale, vec3(3.0)); }
      void main(){
        vec2 uv = vUv; vec2 c = uv - 0.5; vec2 px = 1.0 / uRes;
        vec3 col = S(uv);
        // mild unsharp mask (phone pipelines sharpen)
        vec3 blur = (S(uv + vec2(px.x,0.0)) + S(uv - vec2(px.x,0.0)) + S(uv + vec2(0.0,px.y)) + S(uv - vec2(0.0,px.y))) * 0.25;
        col = max(col + 0.35 * (col - blur), 0.0);
        // slight corner softness of a small phone lens
        col = mix(col, blur, smoothstep(0.35, 1.0, dot(c, c) * 2.2) * 0.7);
        col *= uExposure * uWB;
        float aspect = uRes.x / uRes.y;
        vec2 cc = c * vec2(aspect, 1.0) / length(vec2(aspect, 1.0)) * 2.0;
        float r2 = dot(cc, cc);
        col *= 1.0 - uVig * smoothstep(0.05, 1.1, r2);
        gl_FragColor = vec4(col, 1.0);
        #include <tonemapping_fragment>
        #include <colorspace_fragment>
        // phone-style finishing: gentle S-curve and a touch more saturation
        gl_FragColor.rgb = mix(gl_FragColor.rgb, smoothstep(0.0, 1.0, gl_FragColor.rgb), 0.16);
        float l0 = dot(gl_FragColor.rgb, vec3(0.2126, 0.7152, 0.0722));
        gl_FragColor.rgb = max(mix(vec3(l0), gl_FragColor.rgb, 1.06), 0.0);
        float l = dot(gl_FragColor.rgb, vec3(0.299, 0.587, 0.114));
        vec2 gp = gl_FragCoord.xy / 1.35 + uSeed * 17.0;
        float gL = vnoise(gp) + vnoise(gp * 1.9 + 13.1) - 1.0;
        vec3 gC = vec3(vnoise(gp * 0.7 + 3.0), vnoise(gp * 0.7 + 7.0), vnoise(gp * 0.7 + 11.0)) - 0.5;
        float amt = uGrain * (1.15 - 0.75 * l);
        gl_FragColor.rgb += amt * (gL + 0.35 * gC);
        gl_FragColor.rgb = clamp(gl_FragColor.rgb, 0.0, 1.0);
      }`,
    depthTest: false, depthWrite: false,
  });
  renderer.setRenderTarget(null);
  renderer.render(fsQuad(post), orthoCam);
  renderer.getContext().finish();
  const jpeg = canvas.toDataURL('image/jpeg', cfg.quality ?? 0.86);

  // ---- ground truth
  const items = [];
  for (const o of objects) {
    const pr = project(cam, o.point);
    const inFrame = o.present && pr.inFront && pr.x >= 0 && pr.x <= 1 && pr.y >= 0 && pr.y <= 1;
    let vis = { onObject: false, pointOccluded: false };
    if (inFrame) vis = visibility(scene, cam, o.point, o.id);
    items.push({
      id: o.id, kind: o.kind, present: o.present,
      x: inFrame ? +pr.x.toFixed(4) : null, y: inFrame ? +pr.y.toFixed(4) : null,
      inFrame, visible: inFrame && vis.onObject, pointOccluded: inFrame ? vis.pointOccluded : null, occludedBy: inFrame && !vis.onObject ? (vis.firstHit || 'room') : null,
      ...(o.stacked !== null && o.stacked !== undefined ? { stackLevel: o.stacked } : {}),
      world: o.point.toArray().map(v => +v.toFixed(3)),
      _raw: [pr.x, pr.y],
    });
  }
  const lms = [];
  for (const l of landmarks) {
    const pr = project(cam, l.point);
    const inFrame = pr.inFront && pr.x >= 0 && pr.x <= 1 && pr.y >= 0 && pr.y <= 1;
    let vis = { onObject: false };
    if (inFrame) vis = visibility(scene, cam, l.point, null);
    lms.push({ id: l.id, description: l.description, x: inFrame ? +pr.x.toFixed(4) : null, y: inFrame ? +pr.y.toFixed(4) : null, inFrame, visible: inFrame && vis.onObject, world: l.point.toArray().map(v => +v.toFixed(3)), _raw: [pr.x, pr.y] });
  }

  // ---- debug overlay (dots at the projected points)
  const img = new Image(); img.src = jpeg; await img.decode();
  const dc = document.createElement('canvas'); dc.width = W; dc.height = H;
  const g = dc.getContext('2d');
  g.drawImage(img, 0, 0);
  const dot = (x, y, col, label, hollow) => {
    const px = x * W, py = y * H;
    g.lineWidth = 3; g.strokeStyle = '#000'; g.beginPath(); g.arc(px, py, 9, 0, Math.PI * 2); g.stroke();
    g.lineWidth = 2; g.strokeStyle = col; g.beginPath(); g.arc(px, py, 9, 0, Math.PI * 2); g.stroke();
    if (!hollow) { g.fillStyle = col; g.beginPath(); g.arc(px, py, 3.5, 0, Math.PI * 2); g.fill(); }
    g.font = 'bold 15px sans-serif'; g.lineWidth = 4; g.strokeStyle = '#000'; g.strokeText(label, px + 11, py - 9); g.fillStyle = col; g.fillText(label, px + 11, py - 9);
  };
  for (const it of items) if (it.inFrame) dot(it.x, it.y, it.kind === 'chair' ? '#00E5FF' : it.kind === 'sign' ? '#FF4FD8' : '#7CFF4F', it.id.replace('chair-', 'c'), !it.visible);
  for (const l of lms) if (l.inFrame) dot(l.x, l.y, '#FF5A36', l.id, !l.visible);
  const debug = dc.toDataURL('image/jpeg', 0.85);

  // dispose GPU resources
  rtPass.dispose(); acc.forEach(a => a.dispose());
  scene.traverse(o => { if (o.isMesh) { o.geometry.dispose(); } });
  Object.values(M).forEach(m => m.dispose && m.dispose());
  scene.environment.dispose(); exteriorTex.dispose();
  for (const l of [rig.sun, ...rig.sky, rig.pendant, rig.floor, ...rig.amb]) l.shadow.dispose();
  renderer.renderLists.dispose();

  const cp = cam.position.toArray().map(v => +v.toFixed(3));
  return {
    jpeg, debug, items, landmarks: lms, ms: Math.round(performance.now() - t0),
    camera: { position: cp, yawDeg: cfg.camera.yawDeg, pitchDeg: cfg.camera.pitchDeg, rollDeg: cfg.camera.rollDeg || 0, vfovDeg: cfg.camera.vfovDeg, aspect: +(W / H).toFixed(4) },
    gl: (() => { const gl = renderer.getContext(); const e = gl.getExtension('WEBGL_debug_renderer_info'); return { version: gl.getParameter(gl.VERSION), renderer: e ? gl.getParameter(e.UNMASKED_RENDERER_WEBGL) : 'unknown' }; })(),
  };
};
window.__ready = true;
