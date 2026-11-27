import { len, norm, sub, v, type Vec } from '../core/vec';

/** Outils de construction des trous (en unités monde). */
export const P = (x: number, y: number): Vec => v(x, y);

export function rect(x: number, y: number, w: number, h: number): Vec[] {
  return [P(x, y), P(x + w, y), P(x + w, y + h), P(x, y + h)];
}

export function circle(cx: number, cy: number, r: number, n = 18): Vec[] {
  const out: Vec[] = [];
  for (let i = 0; i < n; i++) {
    const a = (i / n) * Math.PI * 2;
    out.push(P(cx + Math.cos(a) * r, cy + Math.sin(a) * r));
  }
  return out;
}

export function ellipse(cx: number, cy: number, rx: number, ry: number, n = 22): Vec[] {
  const out: Vec[] = [];
  for (let i = 0; i < n; i++) {
    const a = (i / n) * Math.PI * 2;
    out.push(P(cx + Math.cos(a) * rx, cy + Math.sin(a) * ry));
  }
  return out;
}

/** Arrondit chaque coin d'un polygone (rayon borné par la moitié des arêtes voisines). */
export function rounded(poly: Vec[], r: number, steps = 4): Vec[] {
  const out: Vec[] = [];
  const n = poly.length;
  for (let i = 0; i < n; i++) {
    const p = poly[i]!;
    const a = poly[(i - 1 + n) % n]!;
    const b = poly[(i + 1) % n]!;
    const da = sub(a, p);
    const db = sub(b, p);
    const rr = Math.min(r, len(da) / 2, len(db) / 2);
    if (rr < 1) {
      out.push(p);
      continue;
    }
    const na = norm(da);
    const nb = norm(db);
    const p0 = P(p.x + na.x * rr, p.y + na.y * rr);
    const p1 = P(p.x + nb.x * rr, p.y + nb.y * rr);
    // Bézier quadratique p0 → p (contrôle) → p1.
    for (let k = 0; k <= steps; k++) {
      const t = k / steps;
      const u = 1 - t;
      out.push(P(u * u * p0.x + 2 * u * t * p.x + t * t * p1.x, u * u * p0.y + 2 * u * t * p.y + t * t * p1.y));
    }
  }
  return out;
}

export function roundRect(x: number, y: number, w: number, h: number, r: number): Vec[] {
  return rounded(rect(x, y, w, h), r, 5);
}

/** Bande épaisse le long d'un segment (muret, ponton). */
export function bar(a: Vec, b: Vec, half: number): Vec[] {
  const d = norm(sub(b, a));
  const n = P(-d.y * half, d.x * half);
  return [P(a.x + n.x, a.y + n.y), P(b.x + n.x, b.y + n.y), P(b.x - n.x, b.y - n.y), P(a.x - n.x, a.y - n.y)];
}

export const dir = (x: number, y: number): Vec => norm(v(x, y));
