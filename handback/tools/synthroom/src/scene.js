// Geometry of the synthetic community hall. Units: metres, Y up.
// Room interior: x in [-6, 6] (12 m wide), z in [-8, 8] (16 m deep), y in [0, 4.2].
// Stage along the short wall z = -8; entrance double door in the short wall z = +8;
// windows in the long wall x = +6 (image-left when standing on the stage).
import * as THREE from 'three';
import { RoundedBoxGeometry } from 'three/addons/geometries/RoundedBoxGeometry.js';
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js';
import { rng } from './textures.js';

export const HALL = { x0: -6, x1: 6, z0: -8, z1: 8, h: 4.2, t: 0.3 };
export const STAGE = { x0: -4, x1: 4, z0: -8, z1: -5, h: 0.6 };
export const STEPS = { x0: 1.9, x1: 2.9 };
export const WINDOWS = [{ zc: 0.0, w: 1.6 }, { zc: 5.0, w: 1.6 }].map(w => ({ ...w, y0: 0.95, y1: 3.4 }));
export const DOOR = { xc: 0, w: 1.8, h: 2.2 };
export const PENDANTS = [];
for (const x of [-2.7, 2.7]) for (const z of [-3.0, 1.0, 5.0]) PENDANTS.push({ x, z, y: 3.22 });
export const BEAMS = [-5.0, -1.0, 3.0, 7.0];

const ARCH = 0.07; // architrave width

function boxMM(x0, x1, y0, y1, z0, z1, mat) {
  const g = new THREE.BoxGeometry(x1 - x0, y1 - y0, z1 - z0);
  const m = new THREE.Mesh(g, mat);
  m.position.set((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2);
  return m;
}

function tubeGeo(a, b, r, seg = 12) {
  const dir = new THREE.Vector3().subVectors(b, a);
  const len = dir.length();
  const g = new THREE.CylinderGeometry(r, r, len, seg, 1, false);
  const q = new THREE.Quaternion().setFromUnitVectors(new THREE.Vector3(0, 1, 0), dir.clone().normalize());
  g.applyQuaternion(q);
  const mid = a.clone().add(b).multiplyScalar(0.5);
  g.translate(mid.x, mid.y, mid.z);
  return g;
}
function sphereGeo(p, r) {
  const g = new THREE.SphereGeometry(r, 12, 8);
  g.translate(p.x, p.y, p.z);
  return g;
}
const V = (x, y, z) => new THREE.Vector3(x, y, z);

function shadowAll(obj, cast = true, receive = true) {
  obj.traverse(o => { if (o.isMesh) { o.castShadow = cast; o.receiveShadow = receive; } });
  return obj;
}

// ---------------------------------------------------------------- chair
// Local frame: seat centred on the origin in x/z, front of the chair towards local -z.
export const CHAIR_SEAT_TOP = 0.46;
function buildChairGeometries() {
  const seat = new RoundedBoxGeometry(0.46, 0.055, 0.44, 4, 0.022);
  seat.translate(0, CHAIR_SEAT_TOP - 0.0275, 0);
  // seat shell (hard underside)
  const shell = new THREE.BoxGeometry(0.44, 0.012, 0.42);
  shell.translate(0, CHAIR_SEAT_TOP - 0.058, 0);

  const back = new RoundedBoxGeometry(0.45, 0.27, 0.045, 4, 0.02);
  // curve the backrest so its edges wrap forward slightly
  const pos = back.attributes.position;
  for (let i = 0; i < pos.count; i++) {
    const x = pos.getX(i);
    pos.setZ(i, pos.getZ(i) - 0.28 * x * x);
  }
  back.computeVertexNormals();
  back.rotateX(0.17);
  back.translate(0, 0.765, 0.255);

  const r = 0.0105;
  const parts = [];
  const sx = 0.245;
  for (const s of [-1, 1]) {
    const fFoot = V(s * (sx + 0.012), 0.012, -0.215), fTop = V(s * sx, 0.405, -0.19);
    const bFoot = V(s * (sx + 0.012), 0.012, 0.255), bSeat = V(s * sx, 0.405, 0.205), bTop = V(s * sx, 0.9, 0.29);
    parts.push(tubeGeo(fFoot, fTop, r), tubeGeo(bFoot, bSeat, r), tubeGeo(bSeat, bTop, r), tubeGeo(fTop, bSeat, r));
    parts.push(sphereGeo(fTop, r), sphereGeo(bSeat, r), sphereGeo(bTop, r));
  }
  parts.push(tubeGeo(V(-sx, 0.405, -0.19), V(sx, 0.405, -0.19), r * 0.9));
  parts.push(tubeGeo(V(-sx, 0.405, 0.205), V(sx, 0.405, 0.205), r * 0.9));
  const frame = mergeGeometries(parts.map(p => p.toNonIndexed ? p.toNonIndexed() : p));
  const feet = [];
  for (const s of [-1, 1]) for (const z of [-0.215, 0.255]) {
    const f = new THREE.CylinderGeometry(0.014, 0.015, 0.014, 10);
    f.translate(s * (sx + 0.012), 0.007, z);
    feet.push(f.toNonIndexed());
  }
  return { seat, shell, back, frame, feet: mergeGeometries(feet) };
}

function makeChair(id, M, geos) {
  const g = new THREE.Group();
  g.name = id;
  const add = (geo, mat) => { const m = new THREE.Mesh(geo, mat); m.userData.objectId = id; g.add(m); return m; };
  add(geos.seat, M.fabric);
  add(geos.shell, M.chairShell);
  add(geos.back, M.fabric);
  add(geos.frame, M.chrome);
  add(geos.feet, M.rubber);
  shadowAll(g);
  return g;
}

// ---------------------------------------------------------------- table (1.8 m x 0.75 m)
export const TABLE_TOP_Y = 0.74;
function makeTable(id, M) {
  const g = new THREE.Group(); g.name = id;
  const L = 1.8, Wd = 0.75, T = 0.032;
  // local frame: long axis along local z
  const top = new RoundedBoxGeometry(Wd, T, L, 2, 0.008);
  const topM = new THREE.Mesh(top, M.tableTop); topM.position.y = TABLE_TOP_Y - T / 2; g.add(topM);
  const edge = boxMM(-Wd / 2 + 0.004, Wd / 2 - 0.004, TABLE_TOP_Y - T - 0.004, TABLE_TOP_Y - T + 0.002, -L / 2 + 0.004, L / 2 - 0.004, M.tableEdge);
  g.add(edge);
  // aprons
  for (const s of [-1, 1]) g.add(boxMM(s * 0.33 - 0.012, s * 0.33 + 0.012, TABLE_TOP_Y - T - 0.05, TABLE_TOP_Y - T, -0.82, 0.82, M.tableFrame));
  // folding leg frames near each end
  const legs = [];
  for (const zc of [-0.7, 0.7]) {
    for (const s of [-1, 1]) legs.push(tubeGeo(V(s * 0.3, 0.0, zc + 0.02 * Math.sign(zc)), V(s * 0.3, TABLE_TOP_Y - T - 0.01, zc), 0.0125, 10));
    legs.push(tubeGeo(V(-0.3, TABLE_TOP_Y - T - 0.03, zc), V(0.3, TABLE_TOP_Y - T - 0.03, zc), 0.011, 10));
    legs.push(tubeGeo(V(-0.3, 0.16, zc + 0.006 * Math.sign(zc)), V(0.3, 0.16, zc + 0.006 * Math.sign(zc)), 0.009, 10));
    // fold brace from leg frame to the apron
    for (const s of [-1, 1]) legs.push(tubeGeo(V(s * 0.3, 0.42, zc), V(s * 0.33, TABLE_TOP_Y - T - 0.04, zc * 0.55), 0.006, 8));
  }
  const legM = new THREE.Mesh(mergeGeometries(legs.map(x => x.toNonIndexed())), M.tableFrame); g.add(legM);
  const feet = [];
  for (const zc of [-0.7, 0.7]) for (const s of [-1, 1]) { const f = new THREE.CylinderGeometry(0.016, 0.016, 0.02, 10); f.translate(s * 0.3, 0.01, zc + 0.02 * Math.sign(zc)); feet.push(f.toNonIndexed()); }
  g.add(new THREE.Mesh(mergeGeometries(feet), M.rubber));
  g.traverse(o => { if (o.isMesh) o.userData.objectId = id; });
  shadowAll(g);
  return g;
}

// ---------------------------------------------------------------- floor-stand sign with arrow pictogram
export const SIGN_PANEL_CENTER_Y = 1.08;
function arrowShape() {
  const s = new THREE.Shape();
  // arrow pointing +x, centred
  s.moveTo(-0.15, -0.035); s.lineTo(0.035, -0.035); s.lineTo(0.035, -0.1); s.lineTo(0.16, 0);
  s.lineTo(0.035, 0.1); s.lineTo(0.035, 0.035); s.lineTo(-0.15, 0.035); s.closePath();
  return s;
}
function makeSign(id, M, arrowAngle) {
  const g = new THREE.Group(); g.name = id;
  const pw = 0.56, ph = 0.78, pd = 0.022;
  const cy = SIGN_PANEL_CENTER_Y;
  // base plate with a soft bevel
  const base = new THREE.CylinderGeometry(0.17, 0.19, 0.022, 40); base.translate(0, 0.011, 0);
  g.add(new THREE.Mesh(base, M.signBase));
  const pole = new THREE.CylinderGeometry(0.014, 0.014, cy - ph / 2 - 0.02, 16); pole.translate(0, (cy - ph / 2 - 0.02) / 2 + 0.02, 0);
  g.add(new THREE.Mesh(pole, M.alu));
  // frame profile
  const frame = new RoundedBoxGeometry(pw, ph, pd, 2, 0.006); frame.translate(0, cy, 0);
  g.add(new THREE.Mesh(frame, M.alu));
  // light panel faces (both sides)
  for (const s of [-1, 1]) {
    const face = new THREE.PlaneGeometry(pw - 0.05, ph - 0.05);
    if (s < 0) face.rotateY(Math.PI);
    face.translate(0, cy, s * (pd / 2 + 0.0008));
    g.add(new THREE.Mesh(face, M.signPanel));
    const ag = new THREE.ShapeGeometry(arrowShape());
    ag.rotateZ(arrowAngle);
    if (s < 0) ag.rotateY(Math.PI);
    ag.translate(0, cy + 0.02, s * (pd / 2 + 0.0018));
    g.add(new THREE.Mesh(ag, M.signArrow));
  }
  g.traverse(o => { if (o.isMesh) o.userData.objectId = id; });
  shadowAll(g);
  return g;
}

// ---------------------------------------------------------------- layout
const CHAIR_X = [-1.5, -0.9, -0.3, 0.3, 0.9, 1.5];
const ROW_Z = [-1.0, -0.1];
// chair-1..6: front row (nearest the stage), left to right as seen facing the stage; chair-7..12: back row.
export function chairLayout(variant) {
  const r = rng(variant === 'after' ? 9091 : 4242);
  const out = [];
  for (let row = 0; row < 2; row++) for (let k = 0; k < 6; k++) {
    const id = `chair-${row * 6 + k + 1}`;
    const j = variant === 'after' ? 0.035 : 0.012, ja = variant === 'after' ? 0.05 : 0.02;
    out.push({ id, x: CHAIR_X[k] + (r() - 0.5) * 2 * j, z: ROW_Z[row] + (r() - 0.5) * 2 * j, rotY: (r() - 0.5) * 2 * ja, y: 0 });
  }
  if (variant === 'after') {
    // chair-7, chair-8, chair-9 (back row, stage-right end) were stacked near the wall at x = -6.
    const stack = { x: -5.38, z: 2.75, rotY: -Math.PI / 2 + 0.05 };
    const ids = ['chair-7', 'chair-8', 'chair-9'];
    ids.forEach((id, i) => {
      const c = out.find(o => o.id === id);
      c.x = stack.x - 0.014 * i; c.z = stack.z + 0.004 * i; c.y = 0.078 * i; c.rotY = stack.rotY + 0.012 * i;
      c.stacked = i;
    });
  }
  return out;
}
export const TABLE = { x: -6 + 0.02 + 0.375 + 0.03, z: -0.5, rotY: 0.012 };
export const SIGNS = {
  'sign-entrance': { x: 1.8, z: 6.55, rotY: Math.PI + 0.42, arrow: Math.PI / 2 },
  'sign-stage': { x: 1.5, z: -3.15, rotY: -0.3, arrow: Math.PI },
};

export function buildHall(M, opts) {
  const { variant, exteriorTex } = opts;
  const scene = new THREE.Scene();
  const room = new THREE.Group(); room.name = 'room'; scene.add(room);
  const { x0, x1, z0, z1, h, t } = HALL;

  // shell
  room.add(boxMM(x0 - t, x1 + t, -0.25, 0, z0 - t, z1 + t, M.floor));
  room.add(boxMM(x0 - t, x1 + t, h, h + t, z0 - t, z1 + t, M.ceiling));
  // x = -6 wall, with the serving-hatch opening
  const HATCH = { z0: 4.3, z1: 6.1, y0: 0.98, y1: 2.08 };
  room.add(boxMM(x0 - t, x0, 0, h, z0 - t, HATCH.z0, M.wall));
  room.add(boxMM(x0 - t, x0, 0, h, HATCH.z1, z1 + t, M.wall));
  room.add(boxMM(x0 - t, x0, 0, HATCH.y0, HATCH.z0, HATCH.z1, M.wall));
  room.add(boxMM(x0 - t, x0, HATCH.y1, h, HATCH.z0, HATCH.z1, M.wall));
  room.add(boxMM(x0 - t, x1 + t, 0, h, z0 - t, z0, M.wall)); // stage back wall
  // window wall x = +6 with two openings
  room.add(boxMM(x1, x1 + t, 0, WINDOWS[0].y0, z0 - t, z1 + t, M.wall));
  room.add(boxMM(x1, x1 + t, WINDOWS[0].y1, h, z0 - t, z1 + t, M.wall));
  let zPrev = z0 - t;
  for (const w of WINDOWS) {
    room.add(boxMM(x1, x1 + t, w.y0, w.y1, zPrev, w.zc - w.w / 2, M.wall));
    zPrev = w.zc + w.w / 2;
  }
  room.add(boxMM(x1, x1 + t, WINDOWS[0].y0, WINDOWS[0].y1, zPrev, z1 + t, M.wall));
  // entrance wall z = +8 with the double door opening
  const dx0 = DOOR.xc - DOOR.w / 2, dx1 = DOOR.xc + DOOR.w / 2;
  room.add(boxMM(x0 - t, dx0, 0, h, z1, z1 + t, M.wall));
  room.add(boxMM(dx1, x1 + t, 0, h, z1, z1 + t, M.wall));
  room.add(boxMM(dx0, dx1, DOOR.h, h, z1, z1 + t, M.wall));

  // ceiling beams
  for (const bz of BEAMS) room.add(boxMM(x0, x1, h - 0.26, h, bz - 0.12, bz + 0.12, M.ceiling));

  // skirting boards
  const sk = 0.1, st = 0.016;
  room.add(boxMM(x0, x0 + st, 0, sk, z0, z1, M.paintWhite));
  room.add(boxMM(x1 - st, x1, 0, sk, z0, z1, M.paintWhite));
  room.add(boxMM(x0, dx0 - ARCH, 0, sk, z1 - st, z1, M.paintWhite));
  room.add(boxMM(dx1 + ARCH, x1, 0, sk, z1 - st, z1, M.paintWhite));
  room.add(boxMM(x0, STAGE.x0, 0, sk, z0, z0 + st, M.paintWhite));
  room.add(boxMM(STAGE.x1, x1, 0, sk, z0, z0 + st, M.paintWhite));

  // windows: frames, glass, sills, radiators
  const glassMeshes = [];
  for (const w of WINDOWS) {
    const za = w.zc - w.w / 2, zb = w.zc + w.w / 2;
    const fx0 = x1 + 0.1, fx1 = x1 + 0.17, fw = 0.065;
    room.add(boxMM(fx0, fx1, w.y0, w.y0 + fw, za, zb, M.windowFrame));
    room.add(boxMM(fx0, fx1, w.y1 - fw, w.y1, za, zb, M.windowFrame));
    room.add(boxMM(fx0, fx1, w.y0, w.y1, za, za + fw, M.windowFrame));
    room.add(boxMM(fx0, fx1, w.y0, w.y1, zb - fw, zb, M.windowFrame));
    room.add(boxMM(fx0, fx1, w.y0, w.y1, w.zc - 0.03, w.zc + 0.03, M.windowFrame));
    for (const ty of [w.y0 + 0.82, w.y0 + 1.66]) room.add(boxMM(fx0, fx1, ty - 0.03, ty + 0.03, za, zb, M.windowFrame));
    const glass = boxMM(x1 + 0.13, x1 + 0.136, w.y0, w.y1, za, zb, M.glass);
    glass.userData.noOcclude = true; glass.castShadow = false; glass.receiveShadow = false;
    glassMeshes.push(glass); room.add(glass);
    // inner sill board
    room.add(boxMM(x1 - 0.06, x1 + 0.1, w.y0 - 0.03, w.y0, za - 0.06, zb + 0.06, M.paintWhite));
    // radiator below the window: body + vertical fins
    const rz0 = w.zc - 0.62, rz1 = w.zc + 0.62;
    const fins = [];
    for (let zf = rz0 + 0.02; zf < rz1 - 0.01; zf += 0.05) {
      const f = new THREE.BoxGeometry(0.03, 0.58, 0.022); f.translate(x1 - 0.085, 0.45, zf); fins.push(f.toNonIndexed());
    }
    room.add(new THREE.Mesh(mergeGeometries(fins), M.radiator));
    room.add(boxMM(x1 - 0.075, x1 - 0.03, 0.17, 0.73, rz0, rz1, M.radiator));
    room.add(boxMM(x1 - 0.05, x1, 0.09, 0.13, rz1 - 0.08, rz1 - 0.04, M.steel)); // pipe stub
  }

  // stage, steps, curtain
  room.add(boxMM(STAGE.x0, STAGE.x1, 0, STAGE.h - 0.03, STAGE.z0, STAGE.z1, M.fascia));
  room.add(boxMM(STAGE.x0 - 0.02, STAGE.x1 + 0.02, STAGE.h - 0.03, STAGE.h, STAGE.z0, STAGE.z1 + 0.025, M.stageTop));
  const s1z = STAGE.z1 + 0.3, s2z = STAGE.z1 + 0.6;
  room.add(boxMM(STEPS.x0, STEPS.x1, 0, 0.38, STAGE.z1, s1z, M.fascia));
  room.add(boxMM(STEPS.x0 - 0.01, STEPS.x1 + 0.01, 0.38, 0.4, STAGE.z1, s1z + 0.02, M.stageTop));
  room.add(boxMM(STEPS.x0, STEPS.x1, 0, 0.18, s1z, s2z, M.fascia));
  room.add(boxMM(STEPS.x0 - 0.01, STEPS.x1 + 0.01, 0.18, 0.2, s1z, s2z + 0.02, M.stageTop));
  {
    const cw = STAGE.x1 - STAGE.x0, ch = 3.32;
    const cg = new THREE.PlaneGeometry(cw, ch, 480, 2);
    const p = cg.attributes.position;
    const rr = rng(77);
    const ph = Array.from({ length: 64 }, () => rr() * Math.PI * 2);
    for (let i = 0; i < p.count; i++) {
      const x = p.getX(i);
      const k = (x + cw / 2) / 0.26;
      const base = Math.floor(k);
      const fr = k - base;
      const a = 0.045 + 0.015 * Math.sin(ph[base % 64]);
      p.setZ(i, a * Math.sin(fr * Math.PI * 2 + ph[(base * 7) % 64] * 0.15) + 0.012 * Math.sin(x * 2.3 + 1.0));
    }
    cg.computeVertexNormals();
    const cm = new THREE.Mesh(cg, M.curtain);
    cm.position.set(0, STAGE.h + 0.01 + ch / 2, z0 + 0.14);
    room.add(cm);
    room.add(boxMM(STAGE.x0 - 0.1, STAGE.x1 + 0.1, STAGE.h + 0.01 + ch, h - 0.26, z0, z0 + 0.25, M.fascia));
  }

  // entrance: architrave, door leaves, vision panels, push bars, kick plates
  const az = z1 - 0.025;
  room.add(boxMM(dx0 - ARCH, dx0, 0, DOOR.h + ARCH, az, z1, M.paintWhite));
  room.add(boxMM(dx1, dx1 + ARCH, 0, DOOR.h + ARCH, az, z1, M.paintWhite));
  room.add(boxMM(dx0 - ARCH, dx1 + ARCH, DOOR.h, DOOR.h + ARCH, az, z1, M.paintWhite));
  const lz0 = z1 + 0.08, lz1 = z1 + 0.125;
  const visionMat = new THREE.MeshBasicMaterial({ color: new THREE.Color(1.6, 1.62, 1.6) });
  for (const s of [-1, 1]) {
    const lx0 = s < 0 ? dx0 + 0.004 : DOOR.xc + 0.003, lx1 = s < 0 ? DOOR.xc - 0.003 : dx1 - 0.004;
    room.add(boxMM(lx0, lx1, 0.012, DOOR.h - 0.004, lz0, lz1, M.door));
    const vx = DOOR.xc + s * 0.52;
    room.add(boxMM(vx - 0.1, vx + 0.1, 1.08, 2.0, lz0 - 0.006, lz0, M.steel));
    const vp = boxMM(vx - 0.08, vx + 0.08, 1.1, 1.98, lz0 - 0.009, lz0 - 0.005, visionMat);
    vp.userData.noOcclude = true; vp.castShadow = false; room.add(vp);
    room.add(boxMM(lx0 + 0.03, lx1 - 0.03, 0.02, 0.26, lz0 - 0.003, lz0, M.steel));
    const bx0 = DOOR.xc + s * 0.1, bx1 = DOOR.xc + s * 0.82;
    room.add(new THREE.Mesh(tubeGeo(V(Math.min(bx0, bx1), 1.0, lz0 - 0.075), V(Math.max(bx0, bx1), 1.0, lz0 - 0.075), 0.016, 16), M.steel));
    for (const bx of [bx0, bx1]) room.add(boxMM(bx - 0.02, bx + 0.02, 0.97, 1.03, lz0 - 0.08, lz0, M.steel));
  }
  // radiators on the solid long wall (x = -6)
  for (const zc of [-3.2, 1.8]) {
    const fins = [];
    for (let zf = zc - 0.6; zf < zc + 0.6; zf += 0.05) { const f = new THREE.BoxGeometry(0.03, 0.58, 0.022); f.translate(x0 + 0.085, 0.45, zf); fins.push(f.toNonIndexed()); }
    room.add(new THREE.Mesh(mergeGeometries(fins), M.radiator));
    room.add(boxMM(x0 + 0.03, x0 + 0.075, 0.17, 0.73, zc - 0.62, zc + 0.62, M.radiator));
  }
  // serving hatch to the kitchen with a closed roller shutter and a wooden counter (x = -6 wall)
  {
    const hz0 = HATCH.z0, hz1 = HATCH.z1, hy0 = HATCH.y0, hy1 = HATCH.y1;
    room.add(boxMM(x0 - 0.14, x0 - 0.1, hy0, hy1, hz0, hz1, M.shutter));
    room.add(boxMM(x0 - 0.2, x0 - 0.1, hy1 - 0.16, hy1, hz0, hz1, M.paintWhite)); // shutter box
    for (const zz of [hz0, hz1]) room.add(boxMM(x0 - 0.06, x0 + 0.02, hy0, hy1 + 0.07, zz - (zz === hz0 ? 0.07 : 0), zz + (zz === hz1 ? 0.07 : 0), M.paintWhite));
    room.add(boxMM(x0 - 0.06, x0 + 0.02, hy1, hy1 + 0.07, hz0 - 0.07, hz1 + 0.07, M.paintWhite));
    room.add(boxMM(x0 - 0.3, x0 + 0.22, hy0 - 0.035, hy0, hz0 - 0.1, hz1 + 0.1, M.counter));
  }
  // fire extinguisher on a wall bracket beside the entrance
  {
    const ex = 1.62, ez = z1 - 0.11;
    const body = new THREE.Mesh(new THREE.CylinderGeometry(0.075, 0.075, 0.5, 24), M.red); body.position.set(ex, 0.55, ez); room.add(body);
    const top = new THREE.Mesh(new THREE.SphereGeometry(0.075, 24, 12, 0, Math.PI * 2, 0, Math.PI / 2), M.red); top.position.set(ex, 0.8, ez); room.add(top);
    const valve = new THREE.Mesh(new THREE.CylinderGeometry(0.02, 0.025, 0.08, 12), M.black); valve.position.set(ex, 0.89, ez); room.add(valve);
    room.add(boxMM(ex - 0.03, ex + 0.05, 0.92, 0.935, ez - 0.01, ez + 0.01, M.black));
    room.add(boxMM(ex - 0.03, ex + 0.03, 0.62, 0.92, z1 - 0.025, z1, M.darkMetal));
    const hose = new THREE.Mesh(new THREE.CylinderGeometry(0.008, 0.008, 0.34, 8), M.black); hose.position.set(ex + 0.08, 0.7, ez); hose.rotation.z = 0.12; room.add(hose);
  }
  // wall clock above the doors: plain face with tick marks, no numerals
  {
    const cz = z1 - 0.03, cy = 3.05, cxp = DOOR.xc;
    const rim = new THREE.Mesh(new THREE.CylinderGeometry(0.17, 0.17, 0.04, 48), M.black); rim.rotation.x = Math.PI / 2; rim.position.set(cxp, cy, cz); room.add(rim);
    const face = new THREE.Mesh(new THREE.CircleGeometry(0.155, 48), M.clockFace); face.rotation.y = Math.PI; face.position.set(cxp, cy, cz - 0.021); room.add(face);
    const ticks = [];
    for (let k = 0; k < 12; k++) { const a = k / 12 * Math.PI * 2; const tg = new THREE.BoxGeometry(0.008, k % 3 === 0 ? 0.03 : 0.018, 0.002); tg.translate(0, 0.13, 0); tg.rotateZ(a); ticks.push(tg.toNonIndexed()); }
    const tm = new THREE.Mesh(mergeGeometries(ticks), M.black); tm.position.set(cxp, cy, cz - 0.023); room.add(tm);
    const hand = (len, wdt, ang) => { const hg = new THREE.BoxGeometry(wdt, len, 0.002); hg.translate(0, len / 2 - 0.015, 0); const hm = new THREE.Mesh(hg, M.black); hm.rotation.z = ang; hm.position.set(cxp, cy, cz - 0.025); room.add(hm); };
    hand(0.09, 0.008, -2.1); hand(0.125, 0.005, 0.9);
  }
  // light switch plates and sockets
  room.add(boxMM(1.28, 1.366, 1.1, 1.186, z1 - 0.01, z1, M.plate));
  room.add(boxMM(1.39, 1.476, 1.1, 1.186, z1 - 0.01, z1, M.plate));
  for (const zz of [-3.5, 2.0, 6.0]) room.add(boxMM(x0, x0 + 0.01, 0.28, 0.366, zz, zz + 0.146, M.plate));
  for (const zz of [-3.0, 6.2]) room.add(boxMM(x1 - 0.01, x1, 0.28, 0.366, zz, zz + 0.146, M.plate));
  // smoke detectors
  for (const zz of [-2.9, 4.9]) {
    const sd = new THREE.Mesh(new THREE.CylinderGeometry(0.06, 0.065, 0.035, 24), M.plate);
    sd.position.set(0, h - 0.0175, zz); room.add(sd);
  }

  // pendant lights
  const shadeProfile = [[0.035, 0], [0.07, -0.008], [0.13, -0.035], [0.18, -0.08], [0.215, -0.135], [0.232, -0.18], [0.235, -0.2]].map(([r, y]) => new THREE.Vector2(r, y));
  const shadeGeo = new THREE.LatheGeometry(shadeProfile, 48);
  const diffGeo = new THREE.CircleGeometry(0.225, 40); diffGeo.rotateX(Math.PI / 2);
  for (const p of PENDANTS) {
    const top = p.y + 0.2;
    const cord = new THREE.Mesh(new THREE.CylinderGeometry(0.004, 0.004, h - top, 6), M.cord);
    cord.position.set(p.x, (h + top) / 2, p.z); room.add(cord);
    const cap = new THREE.Mesh(new THREE.CylinderGeometry(0.05, 0.05, 0.02, 20), M.shade);
    cap.position.set(p.x, h - 0.01, p.z); room.add(cap);
    const sh = new THREE.Mesh(shadeGeo, M.shade); sh.position.set(p.x, top, p.z); room.add(sh);
    const d = new THREE.Mesh(diffGeo, M.diffuser); d.position.set(p.x, p.y + 0.01, p.z); d.castShadow = false; room.add(d);
  }
  shadowAll(room);
  for (const g of glassMeshes) { g.castShadow = false; g.receiveShadow = false; }
  room.traverse(o => { if (o.isMesh && o.material === M.diffuser) o.castShadow = false; if (o.isMesh && o.material === visionMat) { o.castShadow = false; } });

  // exterior seen through the windows (unlit HDR backdrop)
  const ext = new THREE.Mesh(new THREE.PlaneGeometry(70, 14), new THREE.MeshBasicMaterial({ map: exteriorTex }));
  ext.rotation.y = -Math.PI / 2; ext.position.set(x1 + 7, 5.0, 0);
  ext.material.map.repeat.set(2.2, 1);
  ext.userData.noOcclude = true;
  scene.add(ext);

  // ---- movable objects
  const objects = [];
  const geos = buildChairGeometries();
  for (const c of chairLayout(variant)) {
    const ch = makeChair(c.id, M, geos);
    ch.position.set(c.x, c.y, c.z); ch.rotation.y = c.rotY;
    scene.add(ch);
    ch.updateMatrixWorld(true);
    objects.push({ id: c.id, kind: 'chair', group: ch, present: true, stacked: c.stacked ?? null, point: new THREE.Vector3(0, CHAIR_SEAT_TOP, 0).applyMatrix4(ch.matrixWorld) });
  }
  for (const [id, s] of Object.entries(SIGNS)) {
    const present = !(variant === 'after' && id === 'sign-entrance');
    const sg = makeSign(id, M, s.arrow);
    sg.position.set(s.x, 0, s.z); sg.rotation.y = s.rotY; sg.updateMatrixWorld(true);
    if (present) scene.add(sg);
    objects.push({ id, kind: 'sign', group: sg, present, point: new THREE.Vector3(0, SIGN_PANEL_CENTER_Y, 0).applyMatrix4(sg.matrixWorld) });
  }
  {
    const tb = makeTable('table', M);
    tb.position.set(TABLE.x, 0, TABLE.z); tb.rotation.y = TABLE.rotY; tb.updateMatrixWorld(true);
    scene.add(tb);
    objects.push({ id: 'table', kind: 'table', group: tb, present: true, point: new THREE.Vector3(0, TABLE_TOP_Y, 0).applyMatrix4(tb.matrixWorld) });
  }

  const w2 = WINDOWS[1];
  const landmarks = [
    { id: 'lm-1', description: 'Entrance door frame (architrave), top-left outer corner as seen from the stage', point: V(dx1 + ARCH, DOOR.h + ARCH, az) },
    { id: 'lm-2', description: 'Entrance door frame (architrave), top-right outer corner as seen from the stage', point: V(dx0 - ARCH, DOOR.h + ARCH, az) },
    { id: 'lm-3', description: 'Stage front-left top corner as seen facing the stage (stage-right end, x = -4)', point: V(STAGE.x0 - 0.02, STAGE.h, STAGE.z1 + 0.025) },
    { id: 'lm-4', description: 'Window opening top corner, entrance-side, of the window nearer the entrance (long wall)', point: V(x1, w2.y1, w2.zc + w2.w / 2) },
  ];

  return { scene, objects, landmarks };
}
