import { describe, expect, it } from 'vitest';
import { P, rect, circle } from '../src/course/shapes';
import { simulateShot, restingBall, strike, step, previewPath } from '../src/physics/sim';
import { MAX_SHOT_TIME, CUP_CAPTURE_SPEED, MAX_SHOT_SPEED } from '../src/physics/constants';
import { sliderOffset, spinnerBlades } from '../src/physics/movers';
import { isPlayable } from '../src/physics/compile';
import { compiled, testHole } from './helpers';

const UP = -Math.PI / 2;
const DOWN = Math.PI / 2;

describe('roulement', () => {
  it('la balle finit par s’arrêter sur l’herbe', () => {
    const h = compiled(testHole());
    const r = simulateShot(h, restingBall(P(180, 700)), UP, 0.3);
    expect(r.final.status).toBe('stopped');
    expect(r.final.pos.y).toBeLessThan(700);
    expect(r.final.shotT).toBeLessThan(MAX_SHOT_TIME);
  });
  it('plus de puissance, plus de distance', () => {
    const h = compiled(testHole());
    const a = simulateShot(h, restingBall(P(180, 700)), UP, 0.2).final.pos.y;
    const b = simulateShot(h, restingBall(P(180, 700)), UP, 0.35).final.pos.y;
    expect(b).toBeLessThan(a);
  });
  it('déterministe', () => {
    const h = compiled(testHole({ bumpers: [{ c: P(180, 400), r: 15 }] }));
    const a = simulateShot(h, restingBall(P(170, 700)), UP + 0.05, 0.9);
    const b = simulateShot(h, restingBall(P(170, 700)), UP + 0.05, 0.9);
    expect(a.final.pos).toEqual(b.final.pos);
  });
  it('le sable freine plus que l’herbe, la glace beaucoup moins', () => {
    const run = (kind: 'sand' | 'ice' | null): number => {
      const h = compiled(testHole({ zones: kind ? [{ kind, poly: rect(20, 20, 320, 760) }] : [] }));
      return 700 - simulateShot(h, restingBall(P(180, 700)), UP, 0.25).final.pos.y;
    };
    const grass = run(null);
    expect(run('sand')).toBeLessThan(grass * 0.6);
    expect(run('ice')).toBeGreaterThan(grass * 1.5);
  });
  it('une pente raide empêche de s’arrêter dessus', () => {
    const h = compiled(testHole({ zones: [{ kind: 'slope', poly: rect(20, 300, 320, 200), dir: P(0, 1), strength: 200 }] }));
    const r = simulateShot(h, restingBall(P(180, 520)), UP, 0.15);
    expect(r.final.status).toBe('stopped');
    expect(r.final.pos.y).toBeGreaterThan(495);
  });
  it('un tapis d’élan accélère', () => {
    const plain = simulateShot(compiled(testHole()), restingBall(P(180, 700)), UP, 0.2).final.pos.y;
    const h = compiled(testHole({ zones: [{ kind: 'boost', poly: rect(150, 560, 60, 100), dir: P(0, -1), strength: 900 }] }));
    expect(simulateShot(h, restingBall(P(180, 700)), UP, 0.2).final.pos.y).toBeLessThan(plain - 50);
  });
});

describe('contacts', () => {
  it('rebondit sur la bordure et reste dans le green', () => {
    const h = compiled(testHole());
    const r = simulateShot(h, restingBall(P(180, 700)), DOWN, 1, 2);
    for (const p of r.path) expect(isPlayable(h, p)).toBe(true);
    expect(r.events.some((e) => e.kind === 'wall')).toBe(true);
  });
  it('ne traverse jamais un muret, même à pleine vitesse', () => {
    const h = compiled(testHole({ blocks: [rect(20, 400, 320, 8)] }));
    for (let a = -2.8; a < -0.3; a += 0.1) {
      const r = simulateShot(h, restingBall(P(180, 700)), a, 1, 1);
      expect(r.path.every((p) => p.y > 400)).toBe(true);
    }
  });
  it('le champignon renvoie fort', () => {
    const h = compiled(testHole({ bumpers: [{ c: P(180, 600), r: 15 }] }));
    const r = simulateShot(h, restingBall(P(180, 700)), UP, 0.3);
    expect(r.events.some((e) => e.kind === 'bumper')).toBe(true);
    expect(r.final.pos.y).toBeGreaterThan(700);
  });
  it('le portail téléporte la balle', () => {
    const h = compiled(testHole({ portals: [{ a: P(180, 600), b: P(80, 200), r: 14 }] }));
    const r = simulateShot(h, restingBall(P(180, 700)), UP, 0.3);
    expect(r.events.some((e) => e.kind === 'portal')).toBe(true);
    expect(r.final.pos.y).toBeLessThan(200);
  });
  it('les obstacles mobiles bougent et poussent', () => {
    const s = { c: P(180, 400), len: 50, arms: 2, speed: 2, phase: 0, half: 4 };
    expect(spinnerBlades(s, 0)[0]!.b).not.toEqual(spinnerBlades(s, 0.5)[0]!.b);
    const sl = { poly: rect(150, 390, 60, 20), amp: P(40, 0), period: 2, phase: 0 };
    expect(sliderOffset(sl, 0.5).x).toBeCloseTo(40, 5);
    const h = compiled(testHole({ spinners: [s] }));
    // Balle posée sur la trajectoire de la pale : elle est poussée.
    const b = restingBall(P(180 + 30, 400 + 8));
    b.status = 'rolling';
    for (let i = 0; i < 240 && b.status === 'rolling'; i++) step(h, b);
    expect(Math.hypot(b.pos.x - 210, b.pos.y - 408)).toBeGreaterThan(5);
  });
});

describe('trou, eau, étoile', () => {
  it('une balle lente tombe dans le trou', () => {
    const h = compiled(testHole({ cup: P(180, 600) }));
    const r = simulateShot(h, restingBall(P(180, 700)), UP, 0.22);
    expect(r.final.status).toBe('sunk');
  });
  it('une balle trop rapide saute par-dessus', () => {
    const h = compiled(testHole({ cup: P(180, 600) }));
    const r = simulateShot(h, restingBall(P(180, 700)), UP, 1);
    expect(r.final.status).not.toBe('sunk');
    expect(MAX_SHOT_SPEED).toBeGreaterThan(CUP_CAPTURE_SPEED);
  });
  it('l’eau arrête le coup', () => {
    const h = compiled(testHole({ zones: [{ kind: 'water', poly: rect(20, 500, 320, 50) }] }));
    expect(simulateShot(h, restingBall(P(180, 700)), UP, 0.6).final.status).toBe('water');
  });
  it('un ponton sur l’eau se traverse', () => {
    const h = compiled(testHole({ zones: [{ kind: 'water', poly: rect(20, 500, 320, 50) }, { kind: 'deck', poly: rect(150, 490, 60, 70) }] }));
    expect(simulateShot(h, restingBall(P(180, 700)), UP, 0.6).final.status).toBe('stopped');
  });
  it('ramasse l’étoile au passage', () => {
    const h = compiled(testHole({ star: P(180, 600) }));
    const r = simulateShot(h, restingBall(P(180, 700)), UP, 0.4);
    expect(r.final.starTaken).toBe(true);
    expect(r.events.filter((e) => e.kind === 'star')).toHaveLength(1);
  });
  it('aperçu de visée court et dans le green', () => {
    const h = compiled(testHole({ blocks: [circle(180, 500, 20)] }));
    const p = previewPath(h, restingBall(P(180, 700)), UP, 1, 1.1);
    expect(p.length).toBeGreaterThan(3);
    expect(p[p.length - 1]!.y).toBeGreaterThan(500);
    expect(strike(restingBall(P(0, 0)), 0, 2).vel.x).toBe(MAX_SHOT_SPEED);
  });
});
