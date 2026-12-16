// Camera rig: fixed pitch, yaw within +/-35 degrees, bounded zoom, and an optional "reveal" view
// that focuses the completed tray. Framing is fitted to the layout so the whole table is visible.

import { PerspectiveCamera, Plane, Ray, Vector2, Vector3 } from 'three';
import type { Rect } from './layout';

export const YAW_LIMIT = (35 * Math.PI) / 180;
export const YAW_STEP = (15 * Math.PI) / 180;
export const ZOOM_MIN = 0.45;
export const ZOOM_MAX = 1.5;
const ZOOM_STEP = 1.25;
const TWEEN_MS = 320;

interface Fit { target: Vector3; dist: number; pitch: number }
export interface RigState { yaw: number; zoom: number; reveal: number }

function clamp(v: number, lo: number, hi: number): number {
  return v < lo ? lo : v > hi ? hi : v;
}

export class CameraRig {
  readonly camera = new PerspectiveCamera(36, 1, 0.1, 400);
  state: RigState = { yaw: 0, zoom: 1, reveal: 0 };
  private goal: RigState = { yaw: 0, zoom: 1, reveal: 0 };
  private tween: { from: RigState; t0: number } | null = null;
  private tableFit: Fit = { target: new Vector3(), dist: 20, pitch: 0.9 };
  private trayFit: Fit = { target: new Vector3(), dist: 10, pitch: 1.1 };
  private readonly probe = new PerspectiveCamera(36, 1, 0.1, 400);

  /** Re-fits both views for a layout and viewport aspect. */
  fit(table: Rect, tray: Rect, aspect: number): void {
    this.camera.aspect = aspect;
    this.camera.updateProjectionMatrix();
    this.probe.aspect = aspect;
    this.probe.updateProjectionMatrix();
    const portrait = aspect < 1;
    this.tableFit = this.solve(table, 1.1, portrait ? 0.98 : 0.86, portrait ? 0.9 : 0.94, 0.9);
    this.trayFit = this.solve(tray, 0.4, 1.18, 0.86, 0.8);
    this.apply();
  }

  /** Finds target + distance so the box projects inside the margins, centred on screen. */
  private solve(r: Rect, height: number, pitch: number, mx: number, my: number): Fit {
    const pts: Vector3[] = [];
    for (const x of [r.x0, r.x1]) for (const z of [r.z0, r.z1]) for (const y of [0, height]) pts.push(new Vector3(x, y, z));
    const target = new Vector3((r.x0 + r.x1) / 2, 0, (r.z0 + r.z1) / 2);
    const cam = this.probe;
    const ndc = new Vector3();
    const place = (d: number) => {
      cam.position.set(target.x, target.y + d * Math.sin(pitch), target.z + d * Math.cos(pitch));
      cam.lookAt(target);
      cam.updateMatrixWorld(true);
    };
    const extents = (d: number) => {
      place(d);
      let x0 = Infinity; let x1 = -Infinity; let y0 = Infinity; let y1 = -Infinity; let behind = false;
      for (const p of pts) {
        ndc.copy(p).applyMatrix4(cam.matrixWorldInverse);
        if (ndc.z > -cam.near) behind = true;
        ndc.copy(p).project(cam);
        x0 = Math.min(x0, ndc.x); x1 = Math.max(x1, ndc.x); y0 = Math.min(y0, ndc.y); y1 = Math.max(y1, ndc.y);
      }
      return { x0, x1, y0, y1, behind };
    };
    const fits = (d: number) => {
      const e = extents(d);
      return !e.behind && e.x0 >= -mx && e.x1 <= mx && e.y0 >= -my && e.y1 <= my;
    };
    const search = () => {
      let lo = 0.5;
      let hi = 400;
      for (let i = 0; i < 48; i++) {
        const mid = (lo + hi) / 2;
        if (fits(mid)) hi = mid; else lo = mid;
      }
      return hi;
    };
    const plane = new Plane(new Vector3(0, 1, 0), 0);
    const ray = new Ray();
    let d = search();
    for (let iter = 0; iter < 4; iter++) {
      const e = extents(d);
      const c = new Vector2((e.x0 + e.x1) / 2, (e.y0 + e.y1) / 2);
      ray.origin.copy(cam.position);
      ray.direction.set(c.x, c.y, 0.5).unproject(cam).sub(cam.position).normalize();
      const hit = ray.intersectPlane(plane, new Vector3());
      if (hit === null) break;
      target.x = hit.x;
      target.z = hit.z;
      d = search();
    }
    return { target, dist: d, pitch };
  }

  /** Sets a new goal; the tween starts at the next update() (the next drawn frame). */
  command(cmd: 'reset' | 'rotateLeft' | 'rotateRight' | 'zoomIn' | 'zoomOut' | 'reveal', instant: boolean): void {
    const g = { ...this.goal };
    switch (cmd) {
      case 'reset': g.yaw = 0; g.zoom = 1; g.reveal = 0; break;
      case 'rotateLeft': g.yaw = clamp(g.yaw + YAW_STEP, -YAW_LIMIT, YAW_LIMIT); break;
      case 'rotateRight': g.yaw = clamp(g.yaw - YAW_STEP, -YAW_LIMIT, YAW_LIMIT); break;
      case 'zoomIn': g.zoom = clamp(g.zoom / ZOOM_STEP, ZOOM_MIN, ZOOM_MAX); break;
      case 'zoomOut': g.zoom = clamp(g.zoom * ZOOM_STEP, ZOOM_MIN, ZOOM_MAX); break;
      case 'reveal': g.reveal = g.reveal > 0.5 ? 0 : 1; break;
    }
    this.goal = g;
    if (instant) {
      this.tween = null;
      this.state = { ...g };
    } else {
      this.tween = { from: { ...this.state }, t0: Number.NaN };
    }
    this.apply();
  }

  /** Direct manipulation from gestures (no tween). */
  setDirect(yaw: number, zoom: number): void {
    this.tween = null;
    this.state = { yaw: clamp(yaw, -YAW_LIMIT, YAW_LIMIT), zoom: clamp(zoom, ZOOM_MIN, ZOOM_MAX), reveal: this.state.reveal };
    this.goal = { ...this.state };
    this.apply();
  }

  /** Advances the tween; returns true while still animating. */
  update(now: number): boolean {
    if (this.tween === null) return false;
    if (Number.isNaN(this.tween.t0)) this.tween.t0 = now;
    const u = Math.min(1, Math.max(0, (now - this.tween.t0) / TWEEN_MS));
    const e = u < 0.5 ? 2 * u * u : 1 - Math.pow(-2 * u + 2, 2) / 2;
    const f = this.tween.from;
    const g = this.goal;
    this.state = { yaw: f.yaw + (g.yaw - f.yaw) * e, zoom: f.zoom + (g.zoom - f.zoom) * e, reveal: f.reveal + (g.reveal - f.reveal) * e };
    if (u >= 1) this.tween = null;
    this.apply();
    return this.tween !== null;
  }

  finish(): void {
    if (this.tween === null) return;
    this.tween = null;
    this.state = { ...this.goal };
    this.apply();
  }

  animating(): boolean {
    return this.tween !== null;
  }

  apply(): void {
    const s = this.state;
    const a = this.tableFit;
    const b = this.trayFit;
    const r = s.reveal;
    const tx = a.target.x + (b.target.x - a.target.x) * r;
    const tz = a.target.z + (b.target.z - a.target.z) * r;
    const pitch = a.pitch + (b.pitch - a.pitch) * r;
    const dist = (a.dist + (b.dist - a.dist) * r) * s.zoom;
    const c = this.camera;
    c.position.set(
      tx + dist * Math.cos(pitch) * Math.sin(s.yaw),
      dist * Math.sin(pitch),
      tz + dist * Math.cos(pitch) * Math.cos(s.yaw),
    );
    c.up.set(0, 1, 0);
    c.lookAt(tx, 0, tz);
    c.near = Math.max(0.05, dist * 0.02);
    c.far = dist * 4 + 50;
    c.updateProjectionMatrix();
    c.updateMatrixWorld(true);
  }
}
