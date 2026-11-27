import { holeById } from '../src/course/course';
import { hole } from '../src/course/build';
import { P, rect } from '../src/course/shapes';
import type { HoleDef } from '../src/course/types';
import { compileHole } from '../src/physics/compile';
import { restingBall } from '../src/physics/sim';

/** Trou d'essai : un grand rectangle vide, modifiable. */
export function testHole(extra: Partial<HoleDef> = {}): HoleDef {
  return { ...hole('verger', { num: 99, name: 'Essai', tip: '', par: 3, h: 800, green: rect(20, 20, 320, 760), tee: P(180, 700), cup: P(180, 80), star: P(300, 400) }), ...extra };
}

export const compiled = (d: HoleDef) => compileHole(d);
export const ballAt = (x: number, y: number) => restingBall(P(x, y));
export { holeById };
