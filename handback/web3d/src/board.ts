// Static meshes for one layout: felt table, zone plates with their name strips, and the completed tray.

import { Group, InstancedMesh, Matrix4, Mesh, MeshStandardMaterial, Quaternion, Texture, Vector3 } from 'three';
import type { Assets } from './assets';
import { LABEL_D, PLATE_H, TRAY_FLOOR_Y, TRAY_RIM, TRAY_RIM_H, type Layout, type Rect } from './layout';
import type { Palette } from './style';
import { stripTexture } from './textures';

const INSET = 0.07;
const TABLE_RIM = 0.14;

export class Board {
  readonly group = new Group();
  private readonly textures: Texture[] = [];
  private readonly materials: MeshStandardMaterial[] = [];
  private readonly instanced: InstancedMesh[] = [];

  constructor(layout: Layout, assets: Assets, pal: Palette, doneLabel: string) {
    const { table, tray } = layout;
    // Felt slab (top at y = 0) and an off-white rim around it.
    this.box(assets, 'felt', table.x0, table.x1, -0.32, 0, table.z0, table.z1);
    this.box(assets, 'rim', table.x0 - TABLE_RIM, table.x0, -0.32, 0.05, table.z0 - TABLE_RIM, table.z1 + TABLE_RIM);
    this.box(assets, 'rim', table.x1, table.x1 + TABLE_RIM, -0.32, 0.05, table.z0 - TABLE_RIM, table.z1 + TABLE_RIM);
    this.box(assets, 'rim', table.x0, table.x1, -0.32, 0.05, table.z0 - TABLE_RIM, table.z0);
    this.box(assets, 'rim', table.x0, table.x1, -0.32, 0.05, table.z1, table.z1 + TABLE_RIM);

    // Zone plates: one instanced draw.
    if (layout.plates.length > 0) {
      const plates = new InstancedMesh(assets.box, assets.plate, layout.plates.length);
      plates.receiveShadow = true;
      const m = new Matrix4();
      const q = new Quaternion();
      layout.plates.forEach((p, i) => {
        m.compose(
          new Vector3((p.x0 + p.x1) / 2, PLATE_H / 2, (p.z0 + p.z1) / 2), q,
          new Vector3(p.x1 - p.x0, PLATE_H, p.z1 - p.z0),
        );
        plates.setMatrixAt(i, m);
      });
      plates.instanceMatrix.needsUpdate = true;
      this.instanced.push(plates);
      this.group.add(plates);
      for (const p of layout.plates) this.label(assets, pal, p, PLATE_H, p.name, layout.dir);
    }

    // Completed tray: dark floor, off-white rim, and a front band carrying labels.done.
    const t = tray;
    this.box(assets, 'trayFloor', t.x0, t.x1, 0, TRAY_FLOOR_Y, t.z0, t.z1);
    this.box(assets, 'rim', t.x0, t.x0 + TRAY_RIM, 0, TRAY_RIM_H, t.z0, t.z1);
    this.box(assets, 'rim', t.x1 - TRAY_RIM, t.x1, 0, TRAY_RIM_H, t.z0, t.z1);
    this.box(assets, 'rim', t.x0, t.x1, 0, TRAY_RIM_H, t.z0, t.z0 + TRAY_RIM);
    this.box(assets, 'rim', t.x0, t.x1, 0, TRAY_RIM_H, t.z1 - LABEL_D, t.z1);
    this.label(assets, pal, t, TRAY_RIM_H, doneLabel, layout.dir);
  }

  private box(a: Assets, mat: 'felt' | 'rim' | 'trayFloor', x0: number, x1: number, y0: number, y1: number, z0: number, z1: number): void {
    const mesh = new Mesh(a.box, a[mat]);
    mesh.position.set((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2);
    mesh.scale.set(x1 - x0, y1 - y0, z1 - z0);
    mesh.receiveShadow = true;
    mesh.matrixAutoUpdate = false;
    mesh.updateMatrix();
    this.group.add(mesh);
  }

  /** Name strip on the front band of a plate or of the tray, aligned to the reading start edge. */
  private label(a: Assets, pal: Palette, r: Rect, y: number, text: string, dir: 'ltr' | 'rtl'): void {
    const depth = LABEL_D - 2 * INSET;
    const width = Math.min(r.x1 - r.x0 - 2 * INSET, depth * 8);
    if (width <= 0.05) return;
    const tex = stripTexture(text, dir, width / depth, pal.label, pal.ink, a.anisotropy);
    // Lit like the rim it sits on, so the strip and the band read as one surface.
    const mat = new MeshStandardMaterial({ map: tex, roughness: 0.7, metalness: 0 });
    this.textures.push(tex);
    this.materials.push(mat);
    const mesh = new Mesh(a.flatQuad, mat);
    const cx = dir === 'rtl' ? r.x1 - INSET - width / 2 : r.x0 + INSET + width / 2;
    mesh.position.set(cx, y + 0.003, r.z1 - LABEL_D / 2);
    mesh.receiveShadow = true;
    mesh.scale.set(width, 1, depth);
    mesh.matrixAutoUpdate = false;
    mesh.updateMatrix();
    this.group.add(mesh);
  }

  dispose(): void {
    for (const t of this.textures) t.dispose();
    for (const m of this.materials) m.dispose();
    for (const i of this.instanced) i.dispose();
    this.group.removeFromParent();
    this.group.clear();
  }
}
