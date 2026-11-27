import { closestOnSegment, dist, type Vec } from '../core/vec';
import type { CompiledHole } from '../physics/compile';
import { isPlayable, zoneAt } from '../physics/compile';
import { BALL_R } from '../physics/constants';

/**
 * Carte des distances « à pied » jusqu'au trou, en contournant murs et eau.
 * Sert au caddie (bot) pour juger qu'une position est meilleure qu'une autre.
 */
export interface FlowField {
  res: number;
  cols: number;
  rows: number;
  d: Float32Array;
}

function clear(h: CompiledHole, p: Vec): boolean {
  if (!isPlayable(h, p)) return false;
  if (zoneAt(h, p)?.kind === 'water') return false;
  for (const s of h.segs) {
    if (Math.abs(s.a.x - p.x) > 80 && Math.abs(s.b.x - p.x) > 80) continue;
    if (dist(p, closestOnSegment(p, s.a, s.b)) < BALL_R + 1) return false;
  }
  return true;
}

export function buildFlowField(h: CompiledHole, res = 6): FlowField {
  const { w, h: hh } = h.def.size;
  const cols = Math.ceil(w / res);
  const rows = Math.ceil(hh / res);
  const n = cols * rows;
  const ok = new Uint8Array(n);
  for (let y = 0; y < rows; y++)
    for (let x = 0; x < cols; x++) ok[y * cols + x] = clear(h, { x: (x + 0.5) * res, y: (y + 0.5) * res }) ? 1 : 0;
  const d = new Float32Array(n).fill(Infinity);
  const idx = (p: Vec): number => Math.min(rows - 1, Math.max(0, Math.floor(p.y / res))) * cols + Math.min(cols - 1, Math.max(0, Math.floor(p.x / res)));
  // Portails : la sortie b « hérite » de la distance de l'entrée a (on va de a vers b).
  const portalFromExit = new Map<number, number[]>();
  for (const p of h.def.portals) {
    const bi = idx(p.b);
    const ai = idx(p.a);
    portalFromExit.set(bi, [...(portalFromExit.get(bi) ?? []), ai]);
  }
  // Dijkstra avec un tas binaire simple.
  const heap: number[] = [];
  const pri: number[] = [];
  const push = (i: number, v: number): void => {
    heap.push(i);
    pri.push(v);
    let k = heap.length - 1;
    while (k > 0) {
      const p = (k - 1) >> 1;
      if (pri[p]! <= pri[k]!) break;
      [heap[p], heap[k]] = [heap[k]!, heap[p]!];
      [pri[p], pri[k]] = [pri[k]!, pri[p]!];
      k = p;
    }
  };
  const pop = (): number => {
    const top = heap[0]!;
    const lastI = heap.pop()!;
    const lastP = pri.pop()!;
    if (heap.length) {
      heap[0] = lastI;
      pri[0] = lastP;
      let k = 0;
      for (;;) {
        const l = 2 * k + 1;
        const r = l + 1;
        let m = k;
        if (l < heap.length && pri[l]! < pri[m]!) m = l;
        if (r < heap.length && pri[r]! < pri[m]!) m = r;
        if (m === k) break;
        [heap[m], heap[k]] = [heap[k]!, heap[m]!];
        [pri[m], pri[k]] = [pri[k]!, pri[m]!];
        k = m;
      }
    }
    return top;
  };
  const src = idx(h.def.cup);
  d[src] = 0;
  push(src, 0);
  const nb = [
    [1, 0, 1],
    [-1, 0, 1],
    [0, 1, 1],
    [0, -1, 1],
    [1, 1, Math.SQRT2],
    [1, -1, Math.SQRT2],
    [-1, 1, Math.SQRT2],
    [-1, -1, Math.SQRT2],
  ] as const;
  while (heap.length) {
    const i = pop();
    const di = d[i]!;
    const x = i % cols;
    const y = (i / cols) | 0;
    for (const [dx, dy, c] of nb) {
      const nx = x + dx;
      const ny = y + dy;
      if (nx < 0 || ny < 0 || nx >= cols || ny >= rows) continue;
      const j = ny * cols + nx;
      if (!ok[j]) continue;
      const nd = di + c * res;
      if (nd < d[j]!) {
        d[j] = nd;
        push(j, nd);
      }
    }
    const entries = portalFromExit.get(i);
    if (entries)
      for (const j of entries)
        if (di + res < d[j]!) {
          d[j] = di + res;
          push(j, di + res);
        }
  }
  return { res, cols, rows, d };
}

export function flowDist(f: FlowField, p: Vec): number {
  const x = Math.floor(p.x / f.res);
  const y = Math.floor(p.y / f.res);
  if (x < 0 || y < 0 || x >= f.cols || y >= f.rows) return 1e6;
  const v = f.d[y * f.cols + x]!;
  if (Number.isFinite(v)) return v;
  // Case bloquée (balle collée à un mur) : on prend le meilleur voisin.
  let best = 1e6;
  for (let dy = -2; dy <= 2; dy++)
    for (let dx = -2; dx <= 2; dx++) {
      const nx = x + dx;
      const ny = y + dy;
      if (nx < 0 || ny < 0 || nx >= f.cols || ny >= f.rows) continue;
      const w = f.d[ny * f.cols + nx]!;
      if (w < best) best = w + Math.hypot(dx, dy) * f.res;
    }
  return best;
}
