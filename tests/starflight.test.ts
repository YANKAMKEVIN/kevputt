// L'étoile cueillie vole jusqu'au bandeau en tournoyant.
import { describe, expect, it } from 'vitest';
import { starArc, starFrames, starScale } from '../src/ui/starflight';

describe('vol de l’étoile vers le bandeau', () => {
  const a = { x: 300, y: 600 };
  const b = { x: 520, y: 50 };
  it('part de l’étoile cueillie et finit dans le bandeau', () => {
    expect(starArc(a, b, 0)).toEqual(a);
    expect(starArc(a, b, 1)).toEqual(b);
  });
  it('monte au-dessus du bandeau avant d’y plonger', () => {
    const ys = Array.from({ length: 41 }, (_, i) => starArc(a, b, i / 40).y);
    expect(Math.min(...ys)).toBeLessThan(b.y);
  });
  it('jaillit en grand puis se pose à la taille du bandeau', () => {
    expect(starScale(0)).toBeCloseTo(0.4);
    expect(starScale(0.18)).toBeCloseTo(1.8);
    expect(starScale(1)).toBeCloseTo(0.9);
    expect(starScale(0.5)).toBeLessThan(starScale(0.18));
  });
  it('tournoie d’un tour et demi ; les étincelles s’effacent en route', () => {
    const f = starFrames(a, b);
    expect(f.at(-1)!.transform).toContain('rotate(540deg)');
    const sparks = starFrames(a, b, 0.4);
    expect(sparks[0]!.opacity).toBeGreaterThan(sparks.at(-1)!.opacity);
    expect(f.every((x) => x.opacity === 1)).toBe(true);
  });
});
