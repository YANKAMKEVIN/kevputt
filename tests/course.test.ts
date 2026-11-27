import { describe, expect, it } from 'vitest';
import { HOLES, TOTAL_PAR, WORLDS } from '../src/course/course';
import { compileHole, isPlayable, zoneAt } from '../src/physics/compile';
import { buildFlowField, flowDist } from '../src/bot/flowfield';
import { dist, pointInPoly } from '../src/core/vec';
import { CUP_R } from '../src/physics/constants';

describe('les 18 trous', () => {
  it('4 îles, 18 trous numérotés à la suite, ids uniques', () => {
    expect(WORLDS).toHaveLength(4);
    expect(HOLES).toHaveLength(18);
    HOLES.forEach((h, i) => expect(h.num).toBe(i + 1));
    expect(new Set(HOLES.map((h) => h.id)).size).toBe(18);
    expect(TOTAL_PAR).toBe(56);
  });

  for (const def of HOLES) {
    it(`#${def.num} ${def.name} : départ, trou et étoile accessibles`, () => {
      const h = compileHole(def);
      for (const p of [def.tee, def.cup, def.star]) {
        expect(isPlayable(h, p)).toBe(true);
        expect(zoneAt(h, p)?.kind).not.toBe('water');
      }
      expect(def.par).toBeGreaterThanOrEqual(2);
      expect(def.par).toBeLessThanOrEqual(5);
      expect(dist(def.tee, def.cup)).toBeGreaterThan(CUP_R * 10);
      const f = buildFlowField(h);
      expect(flowDist(f, def.tee)).toBeLessThan(5000);
      expect(flowDist(f, def.star)).toBeLessThan(5000);
      // Rien ne déborde du cadre du trou.
      for (const p of def.green) {
        expect(p.x).toBeGreaterThanOrEqual(0);
        expect(p.x).toBeLessThanOrEqual(def.size.w);
        expect(p.y).toBeGreaterThanOrEqual(0);
        expect(p.y).toBeLessThanOrEqual(def.size.h);
      }
      // Les champignons et portails sont dans le green.
      for (const b of def.bumpers) expect(pointInPoly(b.c, def.green)).toBe(true);
      for (const p of def.portals) expect(isPlayable(h, p.b)).toBe(true);
      expect(def.tip.length).toBeGreaterThan(10);
    });
  }
});
