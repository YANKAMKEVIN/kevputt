import { describe, expect, it } from 'vitest';
import { closestOnSegment, dist, norm, pointInPoly, polyArea, rotate, v } from '../src/core/vec';
import { hashString, rng } from '../src/core/rng';
import { rect, rounded, circle, bar } from '../src/course/shapes';

describe('vecteurs', () => {
  it('projette sur un segment avec bornes', () => {
    expect(closestOnSegment(v(5, 5), v(0, 0), v(10, 0))).toEqual({ x: 5, y: 0 });
    expect(closestOnSegment(v(-5, 3), v(0, 0), v(10, 0))).toEqual({ x: 0, y: 0 });
    expect(closestOnSegment(v(50, 3), v(0, 0), v(10, 0))).toEqual({ x: 10, y: 0 });
  });
  it('point dans polygone', () => {
    const sq = rect(0, 0, 10, 10);
    expect(pointInPoly(v(5, 5), sq)).toBe(true);
    expect(pointInPoly(v(15, 5), sq)).toBe(false);
  });
  it('normalise, tourne, mesure', () => {
    expect(dist(norm(v(3, 4)), v(0.6, 0.8))).toBeLessThan(1e-9);
    expect(dist(rotate(v(1, 0), Math.PI / 2), v(0, 1))).toBeLessThan(1e-9);
    expect(Math.abs(polyArea(rect(0, 0, 10, 10)))).toBe(100);
  });
});

describe('formes', () => {
  it('arrondit sans dépasser la forme', () => {
    const r = rounded(rect(0, 0, 100, 50), 20);
    expect(r.length).toBeGreaterThan(4);
    for (const p of r) {
      expect(p.x).toBeGreaterThanOrEqual(-1e-9);
      expect(p.x).toBeLessThanOrEqual(100 + 1e-9);
    }
    expect(Math.abs(polyArea(r))).toBeLessThan(5000);
  });
  it('disque et barre', () => {
    expect(circle(0, 0, 10, 12)).toHaveLength(12);
    expect(Math.abs(polyArea(bar(v(0, 0), v(100, 0), 5)))).toBeCloseTo(1000, 3);
  });
});

describe('hasard déterministe', () => {
  it('même graine, même suite', () => {
    const a = rng(42);
    const b = rng(42);
    for (let i = 0; i < 50; i++) expect(a.next()).toBe(b.next());
  });
  it('bornes et hachage', () => {
    const r = rng(1);
    for (let i = 0; i < 200; i++) {
      const x = r.int(2, 5);
      expect(x).toBeGreaterThanOrEqual(2);
      expect(x).toBeLessThanOrEqual(5);
    }
    expect(hashString('a')).not.toBe(hashString('b'));
  });
});
