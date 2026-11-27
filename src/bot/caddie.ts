import type { CompiledHole } from '../physics/compile';
import { simulateShot, type BallState, type ShotResult } from '../physics/sim';
import { MIN_SHOT_POWER } from '../physics/constants';
import { buildFlowField, flowDist, type FlowField } from './flowfield';

export interface Shot {
  angle: number;
  power: number;
}

export interface Plan extends Shot {
  score: number;
  result: ShotResult;
}

/** Note d'un résultat de coup : plus bas = meilleur. */
export function rate(f: FlowField, start: BallState, r: ShotResult): number {
  const fb = r.final;
  if (fb.status === 'sunk') return -10000 + fb.shotT;
  if (fb.status === 'water') return flowDist(f, start.pos) + 300;
  let s = flowDist(f, fb.pos);
  // Une balle qui ne s'arrête jamais (pente) est un mauvais pari.
  if (fb.shotT > 20) s += 200;
  return s;
}

/**
 * Le caddie : cherche le meilleur coup par échantillonnage grossier puis affinage.
 * Déterministe : même trou + même état = même coup.
 */
export class Caddie {
  readonly field: FlowField;
  constructor(readonly hole: CompiledHole) {
    this.field = buildFlowField(hole);
  }

  distance(b: BallState): number {
    return flowDist(this.field, b.pos);
  }

  private eval(start: BallState, angle: number, power: number): Plan {
    const result = simulateShot(this.hole, start, angle, power);
    return { angle, power, score: rate(this.field, start, result), result };
  }

  plan(start: BallState, effort = 1): Plan {
    const nA = Math.round(120 * effort);
    const powers = [0.1, 0.16, 0.22, 0.3, 0.38, 0.47, 0.57, 0.68, 0.8, 0.92, 1];
    const all: Plan[] = [];
    for (let i = 0; i < nA; i++) {
      const a = (i / nA) * Math.PI * 2;
      for (const p of powers) all.push(this.eval(start, a, p));
    }
    all.sort((x, y) => x.score - y.score);
    // Affinage autour des meilleurs candidats.
    const seeds = all.slice(0, 8);
    const refined: Plan[] = [...seeds];
    const da = (Math.PI * 2) / nA;
    for (const s of seeds) {
      for (let k = -3; k <= 3; k++)
        for (let m = -2; m <= 2; m++) {
          if (!k && !m) continue;
          refined.push(this.eval(start, s.angle + (k * da) / 3.5, Math.max(MIN_SHOT_POWER, Math.min(1, s.power + m * 0.025))));
        }
    }
    refined.sort((x, y) => x.score - y.score);
    // Prudence : on préfère un coup qui reste bon si la main tremble un peu.
    let best = refined[0]!;
    let bestRobust = Infinity;
    for (const c of refined.slice(0, 14)) {
      const r = this.robustness(start, c);
      if (r < bestRobust) {
        bestRobust = r;
        best = c;
      }
    }
    return best;
  }

  /** Note moyenne du coup et de quatre variantes légèrement ratées. */
  private robustness(start: BallState, c: Plan): number {
    const da = 1.4 * (Math.PI / 180);
    const variants: [number, number][] = [
      [da, 1],
      [-da, 1],
      [0, 1.05],
      [0, 0.95],
    ];
    let sum = Math.min(c.score, 400);
    for (const [a, k] of variants) sum += Math.min(this.eval(start, c.angle + a, Math.min(1, c.power * k)).score, 400);
    return sum / (variants.length + 1);
  }
}
