import { norm, polyBounds, pointInPoly, type Vec } from '../core/vec';
import type { HoleDef, SurfaceKind, Zone } from '../course/types';
import { BALL_R } from './constants';

export interface Segment {
  a: Vec;
  b: Vec;
}

/**
 * Trou « compilé » pour la simulation : segments indexés dans une grille,
 * revêtements rasterisés pour une lecture en O(1) à chaque pas.
 */
export interface CompiledHole {
  def: HoleDef;
  segs: Segment[];
  cell: number;
  cols: number;
  rows: number;
  /** Indices de segments par case. */
  segGrid: number[][];
  zoneRes: number;
  zoneCols: number;
  zoneRows: number;
  /** Index de zone +1 par case (0 = herbe). */
  zoneGrid: Int16Array;
  zones: Zone[];
}

function edges(poly: readonly Vec[], out: Segment[]): void {
  for (let i = 0, j = poly.length - 1; i < poly.length; j = i++) out.push({ a: poly[j]!, b: poly[i]! });
}

/** Ordre de priorité quand plusieurs zones se chevauchent : la dernière gagne. */
const PRIORITY: Record<SurfaceKind, number> = { moss: 0, sand: 1, ice: 1, slope: 2, boost: 3, water: 4, deck: 5 };

export function compileHole(def: HoleDef): CompiledHole {
  const segs: Segment[] = [];
  edges(def.green, segs);
  for (const b of def.blocks) edges(b, segs);
  const cell = 32;
  const cols = Math.ceil(def.size.w / cell) + 1;
  const rows = Math.ceil(def.size.h / cell) + 1;
  const segGrid: number[][] = Array.from({ length: cols * rows }, () => []);
  const pad = BALL_R + 4;
  segs.forEach((s, i) => {
    const x0 = Math.max(0, Math.floor((Math.min(s.a.x, s.b.x) - pad) / cell));
    const x1 = Math.min(cols - 1, Math.floor((Math.max(s.a.x, s.b.x) + pad) / cell));
    const y0 = Math.max(0, Math.floor((Math.min(s.a.y, s.b.y) - pad) / cell));
    const y1 = Math.min(rows - 1, Math.floor((Math.max(s.a.y, s.b.y) + pad) / cell));
    for (let y = y0; y <= y1; y++) for (let x = x0; x <= x1; x++) segGrid[y * cols + x]!.push(i);
  });
  const zones: Zone[] = def.zones
    .map((z) => ({ ...z, dir: z.dir ? norm(z.dir) : undefined }))
    .sort((a, b) => PRIORITY[a.kind] - PRIORITY[b.kind]);
  const zoneRes = 4;
  const zoneCols = Math.ceil(def.size.w / zoneRes) + 1;
  const zoneRows = Math.ceil(def.size.h / zoneRes) + 1;
  const zoneGrid = new Int16Array(zoneCols * zoneRows);
  zones.forEach((z, zi) => {
    const bb = polyBounds(z.poly);
    const x0 = Math.max(0, Math.floor(bb.minX / zoneRes));
    const x1 = Math.min(zoneCols - 1, Math.ceil(bb.maxX / zoneRes));
    const y0 = Math.max(0, Math.floor(bb.minY / zoneRes));
    const y1 = Math.min(zoneRows - 1, Math.ceil(bb.maxY / zoneRes));
    for (let y = y0; y <= y1; y++)
      for (let x = x0; x <= x1; x++) {
        if (pointInPoly({ x: (x + 0.5) * zoneRes, y: (y + 0.5) * zoneRes }, z.poly)) zoneGrid[y * zoneCols + x] = zi + 1;
      }
  });
  return { def, segs, cell, cols, rows, segGrid, zoneRes, zoneCols, zoneRows, zoneGrid, zones };
}

export function zoneAt(h: CompiledHole, p: Vec): Zone | null {
  const x = Math.floor(p.x / h.zoneRes);
  const y = Math.floor(p.y / h.zoneRes);
  if (x < 0 || y < 0 || x >= h.zoneCols || y >= h.zoneRows) return null;
  const i = h.zoneGrid[y * h.zoneCols + x]!;
  return i > 0 ? h.zones[i - 1]! : null;
}

export function segsNear(h: CompiledHole, p: Vec): readonly number[] {
  const x = Math.floor(p.x / h.cell);
  const y = Math.floor(p.y / h.cell);
  if (x < 0 || y < 0 || x >= h.cols || y >= h.rows) return EMPTY;
  return h.segGrid[y * h.cols + x]!;
}
const EMPTY: number[] = [];

/** Vrai si la position est jouable : dans le green, hors obstacles fixes. */
export function isPlayable(h: CompiledHole, p: Vec): boolean {
  if (!pointInPoly(p, h.def.green)) return false;
  return !h.def.blocks.some((b) => pointInPoly(p, b));
}
