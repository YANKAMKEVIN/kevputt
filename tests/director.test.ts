// Réalisation du putt : traîne, ralenti et zoom de suspense près du trou, coup de zoom et secousse.
import { describe, expect, it } from 'vitest';
import { decay, focusPoint, pushTrail, shakeOffset, sinkKick, suspense, SUSPENSE_R, timeScale, trailWidth, zoomFor } from '../src/render/director';
import { frTypo } from '../src/ui/dom';
import { BALL_R, CUP_CAPTURE_SPEED } from '../src/physics/constants';

const cup = { x: 100, y: 100 };

describe('suspense près du trou', () => {
  it('monte quand la balle roule doucement vers le trou', () => {
    const s = suspense({ x: 100, y: 140 }, { x: 0, y: -150 }, cup, true);
    expect(s).toBeGreaterThan(0.5);
    expect(s).toBeLessThanOrEqual(1);
  });

  it('plus la balle est proche, plus il est fort', () => {
    const far = suspense({ x: 100, y: 170 }, { x: 0, y: -150 }, cup, true);
    const near = suspense({ x: 100, y: 120 }, { x: 0, y: -150 }, cup, true);
    expect(near).toBeGreaterThan(far);
  });

  it('nul si la balle est arrêtée, loin, part ailleurs ou file trop vite', () => {
    expect(suspense({ x: 100, y: 140 }, { x: 0, y: -150 }, cup, false)).toBe(0);
    expect(suspense({ x: 100, y: 100 + SUSPENSE_R + 5 }, { x: 0, y: -150 }, cup, true)).toBe(0);
    expect(suspense({ x: 100, y: 140 }, { x: 150, y: 0 }, cup, true)).toBe(0);
    expect(suspense({ x: 100, y: 140 }, { x: 0, y: 150 }, cup, true)).toBe(0);
    expect(suspense({ x: 100, y: 140 }, { x: 0, y: -600 }, cup, true)).toBe(0);
    expect(suspense({ x: 100, y: 140 }, { x: 0, y: -2 }, cup, true)).toBe(0);
  });

  it('au plus fort pour une balle assez lente pour tomber', () => {
    const catchable = suspense({ x: 100, y: 130 }, { x: 0, y: -(CUP_CAPTURE_SPEED - 30) }, cup, true);
    const fast = suspense({ x: 100, y: 130 }, { x: 0, y: -380 }, cup, true);
    expect(catchable).toBeGreaterThan(fast);
  });

  it('reste entre 0 et 1 partout', () => {
    for (let y = 90; y < 200; y += 7)
      for (let vy = -500; vy <= 500; vy += 50) {
        const s = suspense({ x: 103, y }, { x: 10, y: vy }, cup, true);
        expect(s).toBeGreaterThanOrEqual(0);
        expect(s).toBeLessThanOrEqual(1);
      }
  });
});

describe('ralenti et zoom', () => {
  it('le temps ralentit jusqu’à 45 % au plus fort, jamais en mouvement réduit', () => {
    expect(timeScale(0)).toBe(1);
    expect(timeScale(1)).toBeCloseTo(0.45, 5);
    expect(timeScale(2)).toBeCloseTo(0.45, 5);
    expect(timeScale(1, true)).toBe(1);
  });

  it('la caméra s’approche (+35 %) et ajoute le coup de zoom', () => {
    expect(zoomFor(0, 0)).toBe(1);
    expect(zoomFor(1, 0)).toBeCloseTo(1.35, 5);
    expect(zoomFor(0, 0.2)).toBeCloseTo(1.2, 5);
    expect(zoomFor(1, 0.2, true)).toBe(1);
  });

  it('la caméra glisse de la balle vers le trou', () => {
    const b = { x: 100, y: 200 };
    expect(focusPoint(b, cup, 0)).toEqual(b);
    const f = focusPoint(b, cup, 1);
    expect(f.y).toBeCloseTo(140, 5);
    expect(f.y).toBeGreaterThan(cup.y);
  });

  it('coup de zoom et secousse retombent en moins d’une demi-seconde', () => {
    let v = 0.2;
    for (let i = 0; i < 30; i++) v = decay(v, 1 / 60);
    expect(v).toBe(0);
    expect(decay(1, 0)).toBe(1);
  });

  it('secousse : nulle sans amplitude, bornée sinon, et qui bouge', () => {
    expect(shakeOffset(1, 0)).toEqual({ x: 0, y: 0 });
    const a = shakeOffset(0.1, 8);
    const b = shakeOffset(0.13, 8);
    expect(Math.abs(a.x)).toBeLessThanOrEqual(8);
    expect(Math.abs(a.y)).toBeLessThanOrEqual(8);
    expect(a).not.toEqual(b);
  });
});

describe('balle dans le trou', () => {
  it('un trou en un claque plus fort qu’un birdie, lui-même plus fort qu’un par', () => {
    const ace = sinkKick(1, 3);
    const birdie = sinkKick(2, 3);
    const par = sinkKick(3, 3);
    expect(ace.punch).toBeGreaterThan(birdie.punch);
    expect(birdie.punch).toBeGreaterThan(par.punch);
    expect(ace.shake).toBeGreaterThan(birdie.shake);
    expect(ace.vibe.length).toBeGreaterThan(birdie.vibe.length);
    expect(par.vibe).toEqual([24]);
    expect(sinkKick(1, 2).punch).toBe(ace.punch);
  });
});

describe('traîne', () => {
  it('se remplit quand la balle file, se limite, et se vide quand elle ralentit', () => {
    let t: { x: number; y: number }[] = [];
    for (let i = 0; i < 30; i++) t = pushTrail(t, { x: i * 5, y: 0 }, 400);
    expect(t).toHaveLength(14);
    expect(t.at(-1)).toEqual({ x: 145, y: 0 });
    for (let i = 0; i < 5; i++) t = pushTrail(t, { x: 150, y: 0 }, 50);
    expect(t).toHaveLength(9);
  });

  it('ignore les positions presque identiques', () => {
    const t = pushTrail([{ x: 0, y: 0 }], { x: 1, y: 0 }, 400);
    expect(t).toHaveLength(1);
  });

  it('ruban fin à la queue, large près de la balle', () => {
    expect(trailWidth(0, 10, BALL_R)).toBe(0);
    expect(trailWidth(9, 10, BALL_R)).toBeCloseTo(BALL_R * 1.6, 5);
    expect(trailWidth(5, 10, BALL_R)).toBeLessThan(trailWidth(8, 10, BALL_R));
    expect(trailWidth(0, 1, BALL_R)).toBe(0);
  });
});

describe('typographie des titres', () => {
  it('le « ! » ne part jamais seul à la ligne', () => {
    expect(frTypo('Du premier coup !')).toBe('Du premier coup !');
    expect(frTypo('Robot gagne !')).not.toMatch(/ !/);
    expect(frTypo('Prêt ? Go : « oui »')).toBe('Prêt ? Go : « oui »');
    expect(frTypo('Bravo')).toBe('Bravo');
  });
});
