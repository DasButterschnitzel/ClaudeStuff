// Procedural materials. Every surface pattern (planks, plaster, fabric weave) is computed in GLSL
// from world position and a seeded noise texture generated in textures.js.
import * as THREE from 'three';

const COMMON_GLSL = /* glsl */`
uniform sampler2D uNoise;
uniform float uEnvDiffuse;
varying vec3 vWPos;
varying vec3 vWNormal;
float h12(vec2 p){ vec3 p3 = fract(vec3(p.xyx) * .1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
vec4 nz(vec2 uv){ return texture2D(uNoise, uv); }
// triplanar sample of the noise texture in world space (scale = repeats per metre)
vec4 tri(float scale){
  vec3 n = abs(normalize(vWNormal));
  vec3 w = pow(n, vec3(4.0)); w /= (w.x + w.y + w.z);
  vec3 p = vWPos * scale;
  return nz(p.zy) * w.x + nz(p.xz + 0.37) * w.y + nz(p.xy + 0.71) * w.z;
}
// Baked-in corner occlusion of the known room box (x in [-6,6], y in [0,4.2], z in [-8,8]).
float cornerAO(float k, float r){
  vec3 n = abs(normalize(vWNormal));
  float ao = 1.0;
  if (n.y < 0.5) { ao *= 1.0 - k * exp(-max(vWPos.y, 0.0) / r); ao *= 1.0 - k * exp(-max(4.2 - vWPos.y, 0.0) / r); }
  if (n.x < 0.5) ao *= 1.0 - k * exp(-max(min(vWPos.x + 6.0, 6.0 - vWPos.x), 0.0) / r);
  if (n.z < 0.5) ao *= 1.0 - k * exp(-max(min(vWPos.z + 8.0, 8.0 - vWPos.z), 0.0) / r);
  return ao;
}
vec3 bumpN(vec3 surf_pos, vec3 surf_norm, float h, float faceDir){
  vec3 sx = dFdx(surf_pos); vec3 sy = dFdy(surf_pos);
  vec3 R1 = cross(sy, surf_norm); vec3 R2 = cross(surf_norm, sx);
  float det = dot(sx, R1) * faceDir;
  vec2 dh = vec2(dFdx(h), dFdy(h));
  vec3 g = sign(det) * (dh.x * R1 + dh.y * R2);
  return normalize(abs(det) * surf_norm - g);
}
`;

/**
 * Patch a MeshStandardMaterial / MeshPhysicalMaterial with world-space procedural code.
 * opts.color  : GLSL run after <color_fragment>, may modify diffuseColor.rgb, may declare `float bumpH;`
 * opts.rough  : GLSL run after <roughnessmap_fragment>, may modify roughnessFactor
 * opts.bump   : GLSL expression (float) for the bump height, evaluated after normal_fragment_maps
 */
export function patch(mat, key, ctx, opts = {}) {
  mat.customProgramCacheKey = () => key;
  mat.onBeforeCompile = (shader) => {
    shader.uniforms.uNoise = { value: ctx.noise };
    shader.uniforms.uEnvDiffuse = { value: ctx.envDiffuse };
    Object.assign(shader.uniforms, opts.uniforms || {});
    shader.vertexShader = shader.vertexShader
      .replace('#include <common>', '#include <common>\nvarying vec3 vWPos;\nvarying vec3 vWNormal;')
      .replace('#include <project_vertex>', `#include <project_vertex>
        vec4 wp_ = vec4(transformed, 1.0);
        #ifdef USE_INSTANCING
          wp_ = instanceMatrix * wp_;
        #endif
        vWPos = (modelMatrix * wp_).xyz;
        vWNormal = normalize(mat3(modelMatrix) * objectNormal);`);
    let frag = shader.fragmentShader.replace('#include <common>', '#include <common>\n' + COMMON_GLSL + (opts.header || ''));
    frag = frag.replace('#include <color_fragment>', '#include <color_fragment>\nfloat bumpH = 0.0;\n' + (opts.color || ''));
    frag = frag.replace('#include <roughnessmap_fragment>', '#include <roughnessmap_fragment>\n' + (opts.rough || ''));
    if (opts.bump) {
      frag = frag.replace('#include <normal_fragment_maps>', `#include <normal_fragment_maps>
        normal = bumpN(-vViewPosition, normal, ${opts.bump}, faceDirection);`);
    }
    frag = frag.replace('#include <lights_fragment_maps>', '#include <lights_fragment_maps>\n iblIrradiance *= uEnvDiffuse;');
    shader.fragmentShader = frag;
  };
  return mat;
}

const lin = (hex) => new THREE.Color(hex); // Color() converts sRGB hex to linear working space

export function makeMaterials(ctx) {
  const M = {};

  // ---- Light oak floor: planks run along Z, staggered joints, per-plank tone, grain, seams.
  const plankGLSL = (dirAlongX, width, tintA, tintB, seamDark) => `
    vec2 fp = ${dirAlongX ? 'vec2(vWPos.z, vWPos.x)' : 'vWPos.xz'};
    vec2 dfx = dFdx(fp), dfy = dFdy(fp);
    float W_ = ${width.toFixed(4)};
    float cx = floor((fp.x + 200.0) / W_);
    float colR = h12(vec2(cx, 7.13));
    float L_ = 1.25 + 1.6 * h12(vec2(cx, 3.71));
    float zz = fp.y + colR * 9.0 + 200.0;
    float cz = floor(zz / L_);
    vec2 pid = vec2(cx, cz);
    float r1 = h12(pid * 1.37 + 0.5), r2 = h12(pid * 2.11 + 1.7), r3 = h12(pid * 0.71 + 9.1);
    float u = fract((fp.x + 200.0) / W_);
    float v = fract(zz / L_);
    // textureGrad with derivatives of the continuous coordinate: avoids mip seams where per-plank offsets jump
    vec2 s1 = vec2(2.2, 0.06), s2 = vec2(7.0, 0.21), s3 = vec2(1.1, 0.9);
    float g1 = textureGrad(uNoise, vec2((fp.x + r1 * 13.0), (fp.y + r2 * 31.0)) * s1, dfx * s1, dfy * s1).g;
    float g2 = textureGrad(uNoise, vec2(fp.x + r3 * 5.0, fp.y + r1 * 14.0) * s2, dfx * s2, dfy * s2).b;
    float g3 = textureGrad(uNoise, vec2(fp.x + r2 * 3.0, fp.y) * s3, dfx * s3, dfy * s3).a;
    // flat-sawn planks show arched "cathedral" figure, quarter-sawn ones straight grain with ray flecks
    float flatSawn = step(0.45, r3);
    float figure = sin((g1 * 7.0 + u * (1.0 + 2.0 * r3) + r1 * 6.2832 + flatSawn * abs(u - 0.5) * 2.5) * 6.2832);
    float grain = 0.5 + 0.5 * figure;
    vec2 s4 = vec2(38.0, 0.55), s5 = vec2(22.0, 3.2);
    float fine = textureGrad(uNoise, vec2(fp.x + r1 * 7.0, fp.y + r2 * 5.0) * s4, dfx * s4, dfy * s4).b;
    float flecks = textureGrad(uNoise, vec2(fp.x + r2 * 9.0, fp.y + r3 * 11.0) * s5, dfx * s5, dfy * s5).a;
    vec3 cA = vec3(${tintA.r.toFixed(4)}, ${tintA.g.toFixed(4)}, ${tintA.b.toFixed(4)});
    vec3 cB = vec3(${tintB.r.toFixed(4)}, ${tintB.g.toFixed(4)}, ${tintB.b.toFixed(4)});
    vec3 plank = mix(cA, cB, clamp(r1 * 0.8 + 0.25 * (g3 - 0.5), 0.0, 1.0));
    plank *= 0.9 + 0.12 * r2;
    plank *= mix(0.88, 1.04, mix(g2, grain, 0.35 + 0.4 * flatSawn));
    plank *= 1.0 - 0.13 * smoothstep(0.58, 0.8, fine);
    plank *= 1.0 + (1.0 - flatSawn) * 0.07 * smoothstep(0.7, 0.85, flecks);
    plank *= 0.93 + 0.1 * smoothstep(0.2, 0.8, nz(fp * 0.045).r);
    // scuff marks: at most one short dark stroke per 0.7 m cell
    vec2 sc = floor(fp / 0.7); vec2 sl = fract(fp / 0.7) * 0.7;
    float sh = h12(sc + 17.3);
    if (sh < 0.3) {
      vec2 c0 = (0.2 + 0.6 * vec2(h12(sc + 3.1), h12(sc + 5.7))) * 0.7;
      float ang = h12(sc + 9.9) * 6.2832; vec2 dir = vec2(cos(ang), sin(ang));
      float len = 0.04 + 0.08 * h12(sc + 1.3);
      vec2 d = sl - c0; float t = clamp(dot(d, dir), -len, len);
      float dist = length(d - dir * t);
      float wdt = 0.0012 + 0.0025 * h12(sc + 2.2);
      plank *= 1.0 - (0.08 + 0.12 * h12(sc + 4.4)) * (1.0 - smoothstep(wdt * 0.3, wdt, dist));
    }
    float dEdge = min(u, 1.0 - u) * W_;
    float dEnd = min(v, 1.0 - v) * L_;
    float seam = 1.0 - smoothstep(0.0004, 0.0016, min(dEdge, dEnd));
    plank *= mix(1.0, ${seamDark.toFixed(3)}, seam);
    diffuseColor.rgb = plank${dirAlongX ? '' : ' * cornerAO(0.16, 0.28)'};
    bumpH = 0.00025 * nz(vec2(fp.x * 6.0, fp.y * 0.35)).b;
    float plankRough = 0.0;
    plankRough = 0.07 * (g2 - 0.5) + 0.08 * (r3 - 0.5) + 0.3 * seam;
  `;

  M.floor = patch(new THREE.MeshStandardMaterial({ roughness: 0.42, metalness: 0 }), 'floor', ctx, {
    color: plankGLSL(false, 0.138, lin('#C7A47E'), lin('#B18E68'), 0.5),
    rough: 'roughnessFactor = clamp(roughnessFactor + plankRough, 0.05, 1.0);',
    bump: 'bumpH',
  });

  M.stageTop = patch(new THREE.MeshStandardMaterial({ roughness: 0.5, metalness: 0 }), 'stageTop', ctx, {
    color: plankGLSL(true, 0.118, lin('#8E6A49'), lin('#7A5A3E'), 0.5),
    rough: 'roughnessFactor = clamp(roughnessFactor + plankRough, 0.05, 1.0);',
    bump: 'bumpH',
  });

  // ---- Plaster walls: warm off-white, low-frequency mottling plus fine trowel texture.
  const plaster = (base, key) => patch(new THREE.MeshStandardMaterial({ color: base, roughness: 0.93, metalness: 0 }), key, ctx, {
    color: `
      vec4 a = tri(0.09); vec4 b = tri(0.7); vec4 c = tri(3.1);
      float m = 0.975 + 0.035 * (a.r - 0.5) + 0.02 * (b.g - 0.5) + 0.012 * (c.b - 0.5);
      diffuseColor.rgb *= m * cornerAO(0.2, 0.32);
      bumpH = 0.0011 * c.b + 0.0005 * tri(11.0).a;
    `,
    bump: 'bumpH',
  });
  M.wall = plaster(lin('#EAE2D4'), 'wall');
  M.ceiling = plaster(lin('#EFECE6'), 'ceiling');
  // Render both faces of the shell into shadow maps: with back faces only, light leaks along
  // concave junctions (wall/ceiling) where receiver and occluder back face share the same depth.
  M.wall.shadowSide = THREE.DoubleSide;
  M.ceiling.shadowSide = THREE.DoubleSide;

  // Painted woodwork (skirting, architraves, window frames)
  M.paintWhite = patch(new THREE.MeshStandardMaterial({ color: lin('#ECE9E1'), roughness: 0.45 }), 'paintWhite', ctx, {
    color: 'diffuseColor.rgb *= 0.985 + 0.03 * (tri(2.0).g - 0.5);',
  });
  M.windowFrame = new THREE.MeshStandardMaterial({ color: lin('#F1EFEA'), roughness: 0.35 });
  M.radiator = new THREE.MeshStandardMaterial({ color: lin('#EDEBE6'), roughness: 0.3 });

  // Stage fascia: dark charcoal paint with faint vertical board seams.
  M.fascia = patch(new THREE.MeshStandardMaterial({ color: lin('#3C3E40'), roughness: 0.7 }), 'fascia', ctx, {
    color: `
      float bx = fract((vWPos.x + vWPos.z + 50.0) / 0.15);
      float s = 1.0 - smoothstep(0.0, 0.012, min(bx, 1.0 - bx));
      diffuseColor.rgb *= (1.0 - 0.35 * s) * (0.97 + 0.06 * (tri(1.3).g - 0.5));
      bumpH = -0.0015 * s;
    `,
    bump: 'bumpH',
  });

  // Door leaves: painted soft sage-grey, satin.
  M.door = patch(new THREE.MeshStandardMaterial({ color: lin('#A9B0A5'), roughness: 0.42 }), 'door', ctx, {
    color: 'diffuseColor.rgb *= 0.985 + 0.03 * (tri(1.7).g - 0.5);',
  });
  M.steel = new THREE.MeshStandardMaterial({ color: lin('#C9CCCF'), roughness: 0.32, metalness: 1.0 });
  M.darkMetal = new THREE.MeshStandardMaterial({ color: lin('#36393C'), roughness: 0.55, metalness: 0.6 });
  M.rubber = new THREE.MeshStandardMaterial({ color: lin('#1E1F20'), roughness: 0.8 });

  // Chair upholstery: dark grey-teal fabric with fine weave and sheen.
  M.fabric = patch(new THREE.MeshPhysicalMaterial({
    color: lin('#2E4A50'), roughness: 0.88, metalness: 0,
    sheen: 0.6, sheenRoughness: 0.55, sheenColor: lin('#5E7C82'),
  }), 'fabric', ctx, {
    color: `
      vec4 t = tri(38.0);
      diffuseColor.rgb *= 0.92 + 0.16 * t.b;
      diffuseColor.rgb *= 0.97 + 0.06 * (tri(4.0).g - 0.5);
      bumpH = 0.00025 * t.a;
    `,
    bump: 'bumpH',
  });
  M.chairShell = new THREE.MeshStandardMaterial({ color: lin('#253538'), roughness: 0.55 });
  M.chrome = new THREE.MeshStandardMaterial({ color: lin('#D4D7DA'), roughness: 0.22, metalness: 1.0 });

  // Folding table: light warm-grey laminate top, dark grey edge and frame.
  M.tableTop = patch(new THREE.MeshStandardMaterial({ color: lin('#DCD8CF'), roughness: 0.38 }), 'tableTop', ctx, {
    color: 'diffuseColor.rgb *= 0.985 + 0.03 * (tri(6.0).b - 0.5);',
    rough: 'roughnessFactor += 0.06 * (tri(1.5).g - 0.5);',
  });
  M.tableEdge = new THREE.MeshStandardMaterial({ color: lin('#5A5D60'), roughness: 0.5 });
  M.tableFrame = new THREE.MeshStandardMaterial({ color: lin('#3B3E41'), roughness: 0.45, metalness: 0.7 });

  // Sign: light panel, aluminium frame/pole, dark slate arrow pictogram.
  M.signPanel = new THREE.MeshStandardMaterial({ color: lin('#E7E5DF'), roughness: 0.5 });
  M.signArrow = new THREE.MeshStandardMaterial({ color: lin('#3C4C54'), roughness: 0.55, polygonOffset: true, polygonOffsetFactor: -2, polygonOffsetUnits: -2 });
  M.alu = new THREE.MeshStandardMaterial({ color: lin('#B9BCBF'), roughness: 0.38, metalness: 1.0 });
  M.signBase = new THREE.MeshStandardMaterial({ color: lin('#2D3033'), roughness: 0.6, metalness: 0.4 });

  // Stage curtain: deep slate velvet.
  M.curtain = patch(new THREE.MeshPhysicalMaterial({
    color: lin('#4A5663'), roughness: 0.9, sheen: 1.0, sheenRoughness: 0.4, sheenColor: lin('#8D9AA8'),
  }), 'curtain', ctx, {
    color: 'diffuseColor.rgb *= 0.95 + 0.1 * tri(2.5).g;',
  });

  // Pendant lamp shade (matte white metal) and its diffuser
  M.shade = new THREE.MeshStandardMaterial({ color: lin('#E6E3DC'), roughness: 0.5, metalness: 0.1, side: THREE.DoubleSide });
  M.cord = new THREE.MeshStandardMaterial({ color: lin('#2A2A2A'), roughness: 0.6 });
  M.diffuser = new THREE.MeshStandardMaterial({ color: 0x000000, emissive: lin('#FFF1DC'), emissiveIntensity: 1.0, roughness: 1 });

  // Window glass: faint reflective film so the exterior stays visible.
  M.glass = new THREE.MeshStandardMaterial({ color: lin('#DDE6EA'), roughness: 0.05, metalness: 0.0, transparent: true, opacity: 0.1, depthWrite: false });
  M.plate = new THREE.MeshStandardMaterial({ color: lin('#F3F2EE'), roughness: 0.35 });
  M.red = new THREE.MeshStandardMaterial({ color: lin('#9E2A22'), roughness: 0.35 });
  M.black = new THREE.MeshStandardMaterial({ color: lin('#1C1D1F'), roughness: 0.5 });
  M.clockFace = new THREE.MeshStandardMaterial({ color: lin('#F4F3EF'), roughness: 0.3 });
  // roller shutter: horizontal slats via a procedural groove pattern
  M.shutter = patch(new THREE.MeshStandardMaterial({ color: lin('#A3A6A6'), roughness: 0.5, metalness: 0.2 }), 'shutter', ctx, {
    color: `
      float sy = fract(vWPos.y / 0.075);
      float groove = 1.0 - smoothstep(0.0, 0.12, min(sy, 1.0 - sy));
      diffuseColor.rgb *= 1.0 - 0.6 * groove;
      bumpH = -0.002 * groove + 0.0012 * sin(sy * 3.14159);
    `,
    bump: 'bumpH',
  });
  M.counter = new THREE.MeshStandardMaterial({ color: lin('#9C7A57'), roughness: 0.45 });
  return M;
}
