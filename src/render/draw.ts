import type { Vec } from '../core/vec';
import type { Ctx2D } from './paper';

/** Primitives de dessin partagées. */
export function pathPoly(g: Ctx2D, poly: readonly Vec[], dx = 0, dy = 0): void {
  g.beginPath();
  poly.forEach((p, i) => (i ? g.lineTo(p.x + dx, p.y + dy) : g.moveTo(p.x + dx, p.y + dy)));
  g.closePath();
}

export function fillPoly(g: Ctx2D, poly: readonly Vec[], color: string | CanvasGradient | CanvasPattern, dx = 0, dy = 0): void {
  pathPoly(g, poly, dx, dy);
  g.fillStyle = color;
  g.fill();
}

export function strokePoly(g: Ctx2D, poly: readonly Vec[], color: string, width: number, dx = 0, dy = 0): void {
  pathPoly(g, poly, dx, dy);
  g.strokeStyle = color;
  g.lineWidth = width;
  g.lineJoin = 'round';
  g.stroke();
}

export function disc(g: Ctx2D, x: number, y: number, r: number, color: string | CanvasGradient): void {
  g.beginPath();
  g.arc(x, y, r, 0, Math.PI * 2);
  g.fillStyle = color;
  g.fill();
}

export function star(g: Ctx2D, x: number, y: number, r: number, inner = 0.45, rot = -Math.PI / 2): void {
  g.beginPath();
  for (let i = 0; i < 10; i++) {
    const rr = i % 2 ? r * inner : r;
    const a = rot + (i * Math.PI) / 5;
    const px = x + Math.cos(a) * rr;
    const py = y + Math.sin(a) * rr;
    if (i) g.lineTo(px, py);
    else g.moveTo(px, py);
  }
  g.closePath();
}

/** Est-ce que le polygone ressemble à un disque ? (rend arbres et rochers ronds). */
export function roundInfo(poly: readonly Vec[]): { c: Vec; r: number } | null {
  if (poly.length < 10) return null;
  let cx = 0;
  let cy = 0;
  for (const p of poly) {
    cx += p.x;
    cy += p.y;
  }
  cx /= poly.length;
  cy /= poly.length;
  const rs = poly.map((p) => Math.hypot(p.x - cx, p.y - cy));
  const r = rs.reduce((a, b) => a + b, 0) / rs.length;
  return rs.every((x) => Math.abs(x - r) < r * 0.08) ? { c: { x: cx, y: cy }, r } : null;
}

export function shade(hex: string, k: number): string {
  const n = parseInt(hex.slice(1), 16);
  const f = (c: number): number => Math.max(0, Math.min(255, Math.round(k >= 0 ? c + (255 - c) * k : c * (1 + k))));
  const r = f((n >> 16) & 255);
  const g = f((n >> 8) & 255);
  const b = f(n & 255);
  return `rgb(${r},${g},${b})`;
}
