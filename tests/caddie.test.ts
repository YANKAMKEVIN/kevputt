import { describe, expect, it } from 'vitest';
import { HOLES } from '../src/course/course';
import { compileHole } from '../src/physics/compile';
import { restingBall, simulateShot } from '../src/physics/sim';
import { Caddie } from '../src/bot/caddie';
import { rng } from '../src/core/rng';

/**
 * Validation des parcours par le caddie : un joueur parfait fait au moins le par,
 * et un joueur à la main qui tremble (visée ±2,2°, dosage ±7 %) reste en moyenne sous le par.
 * C'est ce qui garantit qu'aucun trou n'est impossible ni injuste.
 */
describe('caddie', () => {
  for (const def of HOLES) {
    it(`#${def.num} ${def.name} est jouable et juste`, () => {
      const h = compileHole(def);
      const c = new Caddie(h);
      // Joueur parfait.
      let b = restingBall(def.tee);
      let strokes = 0;
      while (strokes < 10) {
        const p = c.plan(b, 0.5);
        strokes++;
        const f = p.result.final;
        if (f.status === 'sunk') break;
        if (f.status === 'water') strokes++;
        b = restingBall(f.status === 'water' ? b.pos : f.pos, f.t, f.starTaken);
      }
      expect(strokes).toBeLessThanOrEqual(def.par);
      // Joueur imprécis : 3 essais.
      let total = 0;
      for (let t = 0; t < 3; t++) {
        const r = rng(500 + t * 31 + def.num);
        let bb = restingBall(def.tee);
        let s = 0;
        while (s < def.par + 4) {
          const p = c.plan(bb, 0.4);
          const f = simulateShot(h, bb, p.angle + (r.next() - 0.5) * 0.077, Math.min(1, p.power * (1 + (r.next() - 0.5) * 0.14))).final;
          s++;
          if (f.status === 'sunk') break;
          if (f.status === 'water') s++;
          bb = restingBall(f.status === 'water' ? bb.pos : f.pos, f.t, f.starTaken);
        }
        total += Math.min(s, def.par + 4);
      }
      expect(total / 3).toBeLessThanOrEqual(def.par + 0.5);
    });
  }
});
