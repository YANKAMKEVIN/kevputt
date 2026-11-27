import { add, rotate, scale, type Vec } from '../core/vec';
import type { Slider, Spinner } from '../course/types';

/** Positions des obstacles mobiles à l'instant t : partagé par la simulation et le rendu. */
export function spinnerAngle(s: Spinner, t: number): number {
  return s.phase + s.speed * t;
}

/** Segments (axe → bout de pale) d'un moulin à l'instant t. */
export function spinnerBlades(s: Spinner, t: number): { a: Vec; b: Vec }[] {
  const base = spinnerAngle(s, t);
  const out: { a: Vec; b: Vec }[] = [];
  for (let i = 0; i < s.arms; i++) {
    const ang = base + (i * Math.PI * 2) / s.arms;
    out.push({ a: s.c, b: add(s.c, rotate({ x: s.len, y: 0 }, ang)) });
  }
  return out;
}

export function sliderOffset(s: Slider, t: number): Vec {
  const k = Math.sin((t / s.period) * Math.PI * 2 + s.phase);
  return scale(s.amp, k);
}

export function sliderVelocity(s: Slider, t: number): Vec {
  const w = (Math.PI * 2) / s.period;
  return scale(s.amp, Math.cos(t * w + s.phase) * w);
}

export function sliderPoly(s: Slider, t: number): Vec[] {
  const o = sliderOffset(s, t);
  return s.poly.map((p) => add(p, o));
}
