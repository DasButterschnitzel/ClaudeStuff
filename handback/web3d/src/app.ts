// Orchestration: bridge I/O, scene state, on-demand rendering, gestures, faults and lifecycle.

import {
  Box3, Color, DirectionalLight, HemisphereLight, PCFShadowMap, Raycaster, Scene as Scene3, Vector2, Vector3, WebGLRenderer,
} from 'three';
import { Assets } from './assets';
import { Board } from './board';
import { CameraRig } from './camera';
import { computeLayout, type Layout } from './layout';
import {
  msgFault, msgReady, msgRendered, msgSelect, parseInbound, utf8Length, MAX_OUTBOUND_BYTES,
  type FaultCode, type Scene, type ViewCmd,
} from './protocol';
import { DAY, EVENING, FULL, REDUCED, type Palette, type TierParams } from './style';
import { Tokens } from './tokens';

export interface BridgeLike {
  postMessage(message: string): void;
  onmessage?: ((ev: MessageEvent) => void) | null;
  addEventListener?: (type: 'message', fn: (ev: MessageEvent) => void) => void;
}

export interface TestHook {
  screenPos(id: string): { x: number; y: number } | null;
  token(id: string): { inTray: boolean; form: string; moving: boolean; x: number; y: number; z: number } | null;
  state(): {
    rev: number; animating: boolean; tier: string; dark: boolean; lost: boolean; frames: number; disposed: boolean;
    gpu: { geometries: number; textures: number } | null;
    view: { yawDeg: number; zoom: number; reveal: number };
  };
}

const BUDGET_WINDOW = 30;
const BUDGET_SLOW_MS = 50;
const BUDGET_MAX_SLOW = 8;
const TAP_SLOP_PX = 8;
const TAP_MAX_MS = 600;
const SELECT_MIN_INTERVAL_MS = 120;

class FrameBudget {
  private readonly ring = new Uint8Array(BUDGET_WINDOW);
  private i = 0;
  private filled = 0;
  private slow = 0;
  push(isSlow: boolean): boolean {
    if (this.filled === BUDGET_WINDOW) this.slow -= this.ring[this.i];
    else this.filled++;
    this.ring[this.i] = isSlow ? 1 : 0;
    this.slow += this.ring[this.i];
    this.i = (this.i + 1) % BUDGET_WINDOW;
    return this.slow > BUDGET_MAX_SLOW;
  }
}

export class App {
  private renderer: WebGLRenderer | null = null;
  private info: WebGLRenderer['info'] | null = null;
  private gl: WebGL2RenderingContext | null = null;
  private readonly scene3 = new Scene3();
  private readonly rig = new CameraRig();
  private readonly hemi = new HemisphereLight('#FFF8EC', '#3A4A47', 1.25);
  private readonly sun = new DirectionalLight('#FFF4E0', 2.5);
  private assets: Assets | null = null;
  private board: Board | null = null;
  private tokens: Tokens | null = null;
  private scene: Scene | null = null;
  private layout: Layout | null = null;
  private lastRev = 0;
  private styleKey = '';
  private boardKey = '';
  private portrait = true;
  private raf = 0;
  private dirty = true;
  private lost = false;
  private lossCount = 0;
  private needsRebuild = false;
  private disposed = false;
  private pendingRendered: number | null = null;
  private forcedReduced = false;
  private readonly budget = new FrameBudget();
  private chainAt = -1;
  private readonly sentFaults = new Set<FaultCode>();
  private lastSelectAt = -Infinity;
  private frames = 0;
  private msaa = true;
  private lastEvent: MessageEvent | null = null;
  // Gesture state.
  private readonly pointers = new Map<number, { x: number; y: number }>();
  private drag: { x0: number; y0: number; yaw0: number; t0: number; moved: boolean } | null = null;
  private pinch: { d0: number; zoom0: number } | null = null;

  constructor(private readonly canvas: HTMLCanvasElement, private readonly bridge: BridgeLike) {
    this.sun.target.position.set(0, 0, 0);
    this.scene3.add(this.hemi, this.sun, this.sun.target);
  }

  /** Returns false (after posting webgl2_unavailable) if a WebGL2 renderer cannot be created. */
  start(): boolean {
    this.listen();
    // Our context-loss listeners are registered before three's, so they run first.
    this.canvas.addEventListener('webglcontextlost', this.onContextLost, false);
    this.canvas.addEventListener('webglcontextrestored', this.onContextRestored, false);
    if (!this.createRenderer()) {
      this.fault('webgl2_unavailable');
      return false;
    }
    this.bindInput();
    document.addEventListener('visibilitychange', this.onVisibility);
    window.addEventListener('resize', this.onResize);
    window.addEventListener('pagehide', this.onPageHide);
    window.addEventListener('pageshow', this.onPageShow);
    this.onResize();
    this.renderNow();
    this.send(msgReady());
    return true;
  }

  private createRenderer(): boolean {
    try {
      if (this.gl === null) {
        this.gl = this.canvas.getContext('webgl2', {
          alpha: false, antialias: true, depth: true, stencil: false, premultipliedAlpha: true,
          preserveDrawingBuffer: false, powerPreference: 'default', failIfMajorPerformanceCaveat: false,
        });
      }
      if (this.gl === null) return false;
      const r = new WebGLRenderer({ canvas: this.canvas, context: this.gl, antialias: true });
      r.shadowMap.type = PCFShadowMap;
      r.setClearColor(this.palette().background, 1);
      this.msaa = (this.gl.getParameter(this.gl.SAMPLES) as number) > 0;
      this.renderer = r;
      this.info = r.info;
      return true;
    } catch {
      this.renderer = null;
      return false;
    }
  }

  // ---------------------------------------------------------------- bridge

  private listen(): void {
    const handler = (ev: MessageEvent): void => {
      if (ev === this.lastEvent) return; // same event seen through both delivery paths
      this.lastEvent = ev;
      try {
        this.onInbound(ev.data);
      } catch {
        this.fault('script_error');
      }
    };
    const b = this.bridge;
    if ('onmessage' in b) b.onmessage = handler;
    else if (typeof b.addEventListener === 'function') b.addEventListener('message', handler);
  }

  private send(s: string): void {
    if (utf8Length(s) > MAX_OUTBOUND_BYTES) return;
    try {
      this.bridge.postMessage(s);
    } catch {
      // The app may have torn the bridge down; nothing else to do.
    }
  }

  /** Each fault code is posted once, except context_lost (posted per loss event). */
  fault(code: FaultCode): void {
    if (code !== 'context_lost') {
      if (this.sentFaults.has(code)) return;
      this.sentFaults.add(code);
    }
    this.send(msgFault(this.lastRev, code));
  }

  private onInbound(data: unknown): void {
    if (this.disposed) return;
    const msg = parseInbound(data);
    if (msg === null) return;
    if (msg.kind === 'view') {
      this.view(msg.cmd);
      return;
    }
    const s = msg.scene;
    if (s.rev <= this.lastRev) return;
    this.lastRev = s.rev;
    this.applyScene(s);
  }

  private view(cmd: ViewCmd): void {
    if (this.renderer === null) return;
    this.rig.command(cmd, this.scene?.reducedMotion ?? false);
    this.invalidate();
  }

  // ---------------------------------------------------------------- scene state

  private palette(): Palette {
    const dark = this.scene !== null ? this.scene.dark : window.matchMedia('(prefers-color-scheme: dark)').matches;
    return dark ? EVENING : DAY;
  }

  private tier(): TierParams {
    if (this.forcedReduced) return REDUCED;
    return this.scene === null || this.scene.tier === 'full' ? FULL : REDUCED;
  }

  private applyScene(s: Scene): void {
    const first = this.scene === null;
    this.scene = s;
    this.syncStyle();
    this.relayout(first || s.reducedMotion);
    this.pendingRendered = s.rev;
    this.dirty = true;
    this.invalidate();
  }

  /** Rebuilds assets when tier / evening mode / label words / direction change. */
  private syncStyle(): void {
    const r = this.renderer;
    if (r === null) return;
    const s = this.scene;
    const tier = this.tier();
    const pal = this.palette();
    const key = JSON.stringify([tier === FULL, pal === EVENING, s?.labels.left ?? '', s?.labels.blocked ?? '', s?.dir ?? 'ltr']);
    if (key === this.styleKey && this.assets !== null) return;
    this.styleKey = key;
    const prevTokens = this.tokens;
    this.tokens?.dispose();
    this.board?.dispose();
    this.assets?.dispose();
    this.board = null;
    this.boardKey = '';
    const aniso = Math.min(4, r.capabilities.getMaxAnisotropy());
    this.assets = new Assets(tier, pal, s?.labels ?? { done: '', left: '', blocked: '' }, s?.dir ?? 'ltr', aniso, this.msaa);
    this.tokens = new Tokens(this.scene3, this.assets, s?.dir ?? 'ltr');
    if (prevTokens !== null) this.tokens.adopt(prevTokens);
    this.scene3.background = new Color(pal.background);
    r.setClearColor(pal.background, 1);
    this.hemi.intensity = 1.25 * pal.light;
    this.sun.intensity = 2.5 * pal.light;
    r.shadowMap.enabled = tier.shadows;
    this.sun.castShadow = tier.shadows;
    this.sun.shadow.map?.dispose(); // freed on every style change (e.g. reduced tier has no shadows)
    this.sun.shadow.map = null;
    if (tier.shadows) {
      this.sun.shadow.mapSize.set(tier.shadowMap, tier.shadowMap);
      this.sun.shadow.bias = -0.0004;
      this.sun.shadow.normalBias = 0.02;
      this.sun.shadow.radius = 3;
    }
    this.applyPixelRatio();
    this.dirty = true;
  }

  private relayout(instant: boolean): void {
    const s = this.scene;
    if (s === null || this.assets === null || this.tokens === null) return;
    const layout = computeLayout(s, this.portrait);
    this.layout = layout;
    const bkey = JSON.stringify([layout.structureKey, this.styleKey, s.labels.done]);
    if (bkey !== this.boardKey || this.board === null) {
      this.boardKey = bkey;
      this.board?.dispose();
      this.board = new Board(layout, this.assets, this.palette(), s.labels.done);
      this.scene3.add(this.board.group);
      this.fitCamera();
      this.fitLight(layout);
    }
    this.tokens.setTargets(layout.targets, instant);
    this.dirty = true;
  }

  private fitCamera(): void {
    if (this.layout === null) return;
    const w = Math.max(1, this.canvas.clientWidth);
    const h = Math.max(1, this.canvas.clientHeight);
    this.rig.fit(this.layout.table, this.layout.tray, w / h);
  }

  private fitLight(l: Layout): void {
    const cx = (l.table.x0 + l.table.x1) / 2;
    const cz = (l.table.z0 + l.table.z1) / 2;
    const half = Math.hypot(l.table.x1 - l.table.x0, l.table.z1 - l.table.z0) / 2 + 0.5;
    this.sun.target.position.set(cx, 0, cz);
    this.sun.position.set(cx - half * 0.45, half * 1.1 + 4, cz + half * 0.55);
    const cam = this.sun.shadow.camera;
    cam.left = -half;
    cam.right = half;
    cam.top = half;
    cam.bottom = -half;
    cam.near = 0.5;
    cam.far = half * 4 + 12;
    cam.updateProjectionMatrix();
    this.sun.target.updateMatrixWorld();
  }

  private applyPixelRatio(): void {
    const r = this.renderer;
    if (r === null) return;
    const dpr = Math.min(window.devicePixelRatio || 1, this.tier().maxDpr);
    r.setPixelRatio(dpr);
    r.setSize(Math.max(1, this.canvas.clientWidth), Math.max(1, this.canvas.clientHeight), false);
  }

  // ---------------------------------------------------------------- rendering

  invalidate(): void {
    if (this.raf !== 0 || this.disposed || this.lost || this.renderer === null) return;
    if (document.visibilityState === 'hidden') return;
    this.raf = requestAnimationFrame(this.frame);
  }

  private renderNow(): void {
    if (this.renderer === null || this.lost) return;
    this.renderer.render(this.scene3, this.rig.camera);
  }

  private readonly frame = (): void => {
    this.raf = 0;
    if (this.disposed || this.lost || this.renderer === null || document.visibilityState === 'hidden') return;
    const now = performance.now();
    if (this.needsRebuild) this.rebuildAfterRestore();
    const camMoving = this.rig.update(now);
    const tokens = this.tokens;
    let tokMoving = false;
    if (tokens !== null) {
      if (this.dirty || tokens.hasMotion()) tokens.emit(now);
      tokMoving = tokens.animating(now);
    }
    this.renderer.render(this.scene3, this.rig.camera);
    this.frames++;
    this.dirty = false;
    if (this.chainAt >= 0 && this.budget.push(now - this.chainAt > BUDGET_SLOW_MS) && !this.forcedReduced) {
      this.fault('frame_budget');
      this.forcedReduced = true;
      this.syncStyle();
      this.relayout(true);
    }
    const more = camMoving || tokMoving;
    this.chainAt = more ? now : -1;
    if (this.pendingRendered !== null && this.scene !== null) {
      this.send(msgRendered(this.pendingRendered, this.scene.tokens.length));
      this.pendingRendered = null;
    }
    if (more || this.dirty) this.invalidate();
  };

  // ---------------------------------------------------------------- lifecycle

  private readonly onVisibility = (): void => {
    if (document.visibilityState === 'hidden') {
      if (this.raf !== 0) cancelAnimationFrame(this.raf);
      this.raf = 0;
      this.tokens?.finishAll();
      this.rig.finish();
      this.chainAt = -1;
    } else {
      this.dirty = true;
      this.invalidate();
    }
  };

  private readonly onResize = (): void => {
    if (this.renderer === null) return;
    const w = Math.max(1, this.canvas.clientWidth);
    const h = Math.max(1, this.canvas.clientHeight);
    this.applyPixelRatio();
    const portrait = w / h < 1;
    if (portrait !== this.portrait) {
      this.portrait = portrait;
      this.relayout(true);
    }
    this.fitCamera();
    this.dirty = true;
    this.invalidate();
  };

  private readonly onContextLost = (e: Event): void => {
    this.lossCount++;
    if (this.lossCount === 1) e.preventDefault(); // allow exactly one restore
    else e.stopImmediatePropagation(); // keeps three from requesting another restore
    this.lost = true;
    if (this.raf !== 0) cancelAnimationFrame(this.raf);
    this.raf = 0;
    this.chainAt = -1;
    this.fault('context_lost');
  };

  private readonly onContextRestored = (): void => {
    if (this.lossCount > 1 || this.disposed) return;
    this.lost = false;
    this.needsRebuild = true; // done in the next frame, after three re-initialises its state
    if (this.scene !== null) this.pendingRendered = this.scene.rev;
    this.dirty = true;
    this.invalidate();
  };

  /** GPU objects of the lost context are dropped (not disposed) and rebuilt from the current state. */
  private rebuildAfterRestore(): void {
    this.needsRebuild = false;
    const prev = this.tokens;
    if (this.board !== null) this.board.group.removeFromParent();
    prev?.detach();
    this.board = null;
    this.assets = null;
    this.tokens = null;
    this.styleKey = '';
    this.boardKey = '';
    this.sun.shadow.map = null;
    this.syncStyle();
    if (prev !== null && this.tokens !== null) (this.tokens as Tokens).adopt(prev);
    this.relayout(true);
  }

  private readonly onPageHide = (): void => {
    if (this.disposed) return;
    this.disposed = true;
    if (this.raf !== 0) cancelAnimationFrame(this.raf);
    this.raf = 0;
    this.tokens?.dispose();
    this.board?.dispose();
    this.assets?.dispose();
    this.sun.shadow.map?.dispose();
    this.sun.shadow.map = null;
    this.tokens = null;
    this.board = null;
    this.assets = null;
    this.styleKey = '';
    this.boardKey = '';
    if (this.renderer !== null) {
      this.renderer.renderLists.dispose();
      this.renderer.dispose();
      this.renderer = null;
    }
  };

  private readonly onPageShow = (e: PageTransitionEvent): void => {
    if (!e.persisted || !this.disposed) return;
    this.disposed = false;
    if (!this.createRenderer()) {
      this.fault('webgl2_unavailable');
      return;
    }
    this.syncStyle();
    this.relayout(true);
    this.onResize();
  };

  // ---------------------------------------------------------------- input

  private bindInput(): void {
    const c = this.canvas;
    c.addEventListener('pointerdown', this.onPointerDown);
    c.addEventListener('pointermove', this.onPointerMove);
    c.addEventListener('pointerup', this.onPointerUp);
    c.addEventListener('pointercancel', this.onPointerCancel);
    c.addEventListener('wheel', this.onWheel, { passive: false });
  }

  private readonly onPointerDown = (e: PointerEvent): void => {
    if (this.renderer === null) return;
    try {
      this.canvas.setPointerCapture(e.pointerId);
    } catch {
      // ignore (synthetic pointers)
    }
    this.pointers.set(e.pointerId, { x: e.clientX, y: e.clientY });
    if (this.pointers.size === 1) {
      this.drag = { x0: e.clientX, y0: e.clientY, yaw0: this.rig.state.yaw, t0: performance.now(), moved: false };
      this.pinch = null;
    } else if (this.pointers.size === 2) {
      this.pinch = { d0: this.pointerSpan(), zoom0: this.rig.state.zoom };
      if (this.drag !== null) this.drag.moved = true;
    }
  };

  private pointerSpan(): number {
    const p = Array.from(this.pointers.values());
    return Math.max(1, Math.hypot(p[0].x - p[1].x, p[0].y - p[1].y));
  }

  private readonly onPointerMove = (e: PointerEvent): void => {
    const p = this.pointers.get(e.pointerId);
    if (p === undefined) return;
    p.x = e.clientX;
    p.y = e.clientY;
    if (this.pinch !== null && this.pointers.size >= 2) {
      this.rig.setDirect(this.rig.state.yaw, this.pinch.zoom0 * (this.pinch.d0 / this.pointerSpan()));
      this.invalidate();
      return;
    }
    const d = this.drag;
    if (d === null) return;
    const dx = e.clientX - d.x0;
    const dy = e.clientY - d.y0;
    if (!d.moved && Math.hypot(dx, dy) > TAP_SLOP_PX) d.moved = true;
    if (!d.moved) return;
    const w = Math.max(1, this.canvas.clientWidth);
    // Drag right -> the table turns right (camera orbits left).
    this.rig.setDirect(d.yaw0 - (dx / w) * 1.4, this.rig.state.zoom);
    this.invalidate();
  };

  private readonly onPointerUp = (e: PointerEvent): void => {
    if (!this.pointers.has(e.pointerId)) return;
    this.pointers.delete(e.pointerId);
    const d = this.drag;
    if (this.pointers.size === 0) {
      if (d !== null && !d.moved && performance.now() - d.t0 < TAP_MAX_MS) this.tap(e.clientX, e.clientY);
      this.drag = null;
      this.pinch = null;
    } else if (this.pointers.size === 1) {
      const rest = Array.from(this.pointers.values())[0];
      this.pinch = null;
      this.drag = { x0: rest.x, y0: rest.y, yaw0: this.rig.state.yaw, t0: performance.now(), moved: true };
    }
  };

  private readonly onPointerCancel = (e: PointerEvent): void => {
    this.pointers.delete(e.pointerId);
    if (this.pointers.size === 0) {
      this.drag = null;
      this.pinch = null;
    }
  };

  private readonly onWheel = (e: WheelEvent): void => {
    e.preventDefault();
    if (this.renderer === null) return;
    const dy = Math.max(-200, Math.min(200, e.deltaY));
    this.rig.setDirect(this.rig.state.yaw, this.rig.state.zoom * Math.exp(dy * 0.0015));
    this.invalidate();
  };

  private readonly raycaster = new Raycaster();
  private readonly pickBox = new Box3();
  private readonly pickHit = new Vector3();

  /** Nearest token hit by the ray under the pointer, or null. */
  pick(clientX: number, clientY: number): string | null {
    const tokens = this.tokens;
    if (tokens === null || this.scene === null) return null;
    const rect = this.canvas.getBoundingClientRect();
    if (rect.width <= 0 || rect.height <= 0) return null;
    const ndc = new Vector2(((clientX - rect.left) / rect.width) * 2 - 1, -(((clientY - rect.top) / rect.height) * 2 - 1));
    this.raycaster.setFromCamera(ndc, this.rig.camera);
    const ray = this.raycaster.ray;
    let best: string | null = null;
    let bestD = Infinity;
    for (const id of tokens.ids()) {
      const box = tokens.pickBox(id, this.pickBox);
      if (box === null) continue;
      const hit = ray.intersectBox(box, this.pickHit);
      if (hit === null) continue;
      const d = hit.distanceTo(ray.origin);
      if (d < bestD) {
        bestD = d;
        best = id;
      }
    }
    return best;
  }

  private tap(x: number, y: number): void {
    const id = this.pick(x, y);
    if (id === null || this.lastRev === 0) return;
    const now = performance.now();
    if (now - this.lastSelectAt < SELECT_MIN_INTERVAL_MS) return;
    this.lastSelectAt = now;
    this.send(msgSelect(this.lastRev, id));
  }

  // ---------------------------------------------------------------- test hook (only with window.__HB_TEST__)

  testHook(): TestHook {
    const v = new Vector3();
    return Object.freeze({
      screenPos: (id: string) => {
        if (this.tokens === null || this.tokens.topCentre(id, v) === null) return null;
        v.project(this.rig.camera);
        const rect = this.canvas.getBoundingClientRect();
        return { x: rect.left + ((v.x + 1) / 2) * rect.width, y: rect.top + ((1 - v.y) / 2) * rect.height };
      },
      token: (id: string) => {
        const t = this.tokens?.target(id) ?? null;
        if (t === null || this.tokens === null) return null;
        return { inTray: t.inTray, form: t.form, moving: this.tokens.isMoving(id), x: t.x, y: t.y, z: t.z };
      },
      state: () => ({
        rev: this.lastRev,
        animating: (this.tokens?.animating(performance.now()) ?? false) || this.rig.animating(),
        tier: this.tier() === FULL ? 'full' : 'reduced',
        dark: this.palette() === EVENING,
        lost: this.lost,
        frames: this.frames,
        disposed: this.disposed,
        gpu: this.info === null ? null : { geometries: this.info.memory.geometries, textures: this.info.memory.textures },
        view: { yawDeg: Math.round((this.rig.state.yaw * 180) / Math.PI * 100) / 100, zoom: Math.round(this.rig.state.zoom * 1000) / 1000, reveal: this.rig.state.reveal },
      }),
    });
  }
}
