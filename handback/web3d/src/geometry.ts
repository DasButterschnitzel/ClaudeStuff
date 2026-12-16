// Original procedural geometry. Every token geometry is built in a "coin frame": centred on the
// origin, flat faces at y = +/-T/2, and the text "up" direction on the top face pointing to -z.

import { BoxGeometry, BufferGeometry, CircleGeometry, CylinderGeometry, ExtrudeGeometry, PlaneGeometry, Shape } from 'three';
import { R, T, TILE } from './layout';

const BEVEL = 0.012;

/** Round token disc, slightly tapered so the individual discs of a stack read as separate coins. */
export function discGeometry(segments: number): BufferGeometry {
  return new CylinderGeometry(R, R * 0.93, T, segments, 1);
}

/** Square task tile (slightly tapered square frustum) with flat-shaded faces. */
export function tileGeometry(): BufferGeometry {
  const half = (TILE / 2) * Math.SQRT2;
  const g = new CylinderGeometry(half, half * 0.93, T, 4, 1);
  g.rotateY(Math.PI / 4);
  const flat = g.toNonIndexed();
  g.dispose();
  flat.computeVertexNormals();
  return flat;
}

function extrude(shape: Shape, curveSegments: number, bevelSegments: number): BufferGeometry {
  const depth = T - 2 * BEVEL;
  const g = new ExtrudeGeometry(shape, {
    depth, curveSegments, bevelEnabled: bevelSegments > 0, bevelThickness: BEVEL, bevelSize: BEVEL,
    bevelOffset: 0, bevelSegments: Math.max(1, bevelSegments),
  });
  g.translate(0, 0, -depth / 2);
  g.rotateX(-Math.PI / 2); // extrusion axis -> +y; shape "up" -> -z (text up)
  return g;
}

/**
 * Blocked token: a disc with a flat-cut corner (upper right when standing), so it is recognisable
 * by silhouette alone, without colour.
 */
export function clippedDiscGeometry(segments: number, bevelSegments: number): BufferGeometry {
  const r = R - BEVEL;
  const dirAngle = Math.PI / 4;
  const cut = 0.6 * r; // distance of the cut chord from the centre
  const half = Math.acos(cut / r);
  const s = new Shape();
  const a0 = dirAngle + half;
  const a1 = dirAngle - half + Math.PI * 2;
  s.moveTo(Math.cos(a0) * r, Math.sin(a0) * r);
  s.absarc(0, 0, r, a0, a1, false);
  s.closePath();
  return extrude(s, Math.max(8, Math.round(segments / 2)), bevelSegments);
}

/** Blocked task: a square tile with a notched (chamfered) upper-right corner. */
export function notchedTileGeometry(bevelSegments: number): BufferGeometry {
  const h = TILE / 2 - BEVEL;
  const c = TILE * 0.3;
  const s = new Shape();
  s.moveTo(-h, -h);
  s.lineTo(h, -h);
  s.lineTo(h, h - c);
  s.lineTo(h - c, h);
  s.lineTo(-h, h);
  s.closePath();
  return extrude(s, 1, bevelSegments);
}

export function unitBox(): BufferGeometry {
  return new BoxGeometry(1, 1, 1);
}

/** Unit quad lying flat (normal +y, texture up toward -z). */
export function flatQuad(): BufferGeometry {
  const g = new PlaneGeometry(1, 1);
  g.rotateX(-Math.PI / 2);
  return g;
}

/** Unit quad in the xy plane (used with explicit per-instance orientation). */
export function quad(): BufferGeometry {
  return new PlaneGeometry(1, 1);
}

export function capGeometry(segments: number): BufferGeometry {
  return new CircleGeometry(0.5, Math.max(10, Math.round(segments / 2)));
}
