import { hole } from '../build';
import { bar, circle, dir, ellipse, P, rect, roundRect } from '../shapes';
import type { HoleDef } from '../types';

/** Île 4 — Le Glacier aux échos : glace vive, mousse qui freine, grand final. */
export const GLACIER: HoleDef[] = [
  hole('glacier', {
    num: 15,
    name: 'Patinoire',
    tip: 'Sur la glace, la balle ne s’arrête presque plus. Frappe doucement.',
    par: 2,
    h: 640,
    green: roundRect(70, 40, 220, 560, 96),
    tee: P(180, 540),
    cup: P(180, 120),
    star: P(104, 224),
    blocks: [circle(132, 336, 18), circle(232, 404, 18)],
    zones: [
      { kind: 'ice', poly: rect(60, 30, 240, 580) },
      { kind: 'moss', poly: ellipse(180, 128, 64, 44) },
    ],
  }),
  hole('glacier', {
    num: 16,
    name: 'Les Stalactites',
    tip: 'Les couloirs gelés renvoient tout. Utilise les rebonds.',
    par: 4,
    h: 680,
    green: roundRect(40, 40, 280, 600, 40),
    tee: P(90, 592),
    cup: P(272, 100),
    star: P(62, 410),
    blocks: [bar(P(40, 482), P(240, 482), 9), bar(P(120, 342), P(320, 342), 9), bar(P(40, 202), P(240, 202), 9), circle(180, 412, 10), circle(180, 272, 10)],
    zones: [
      { kind: 'ice', poly: rect(40, 352, 280, 120) },
      { kind: 'ice', poly: rect(40, 212, 280, 120) },
      { kind: 'moss', poly: ellipse(272, 104, 40, 30) },
    ],
  }),
  hole('glacier', {
    num: 17,
    name: 'Le Toboggan',
    tip: 'Le toboggan propulse vers le haut. Les champignons de givre amortissent.',
    par: 3,
    h: 700,
    green: roundRect(40, 40, 280, 620, 56),
    tee: P(270, 610),
    cup: P(180, 122),
    star: P(64, 470),
    blocks: [bar(P(110, 520), P(320, 520), 9)],
    zones: [
      { kind: 'slope', poly: rect(40, 300, 280, 130), dir: dir(0, -1), strength: 190 },
      { kind: 'ice', poly: rect(40, 50, 280, 240) },
      { kind: 'moss', poly: ellipse(180, 128, 46, 30) },
      { kind: 'sand', poly: ellipse(180, 470, 46, 24) },
    ],
    bumpers: [
      { c: P(76, 80), r: 14 },
      { c: P(284, 80), r: 14 },
    ],
  }),
  hole('glacier', {
    num: 18,
    name: 'Le Grand Écho',
    tip: 'Le final : porte, glace, moulin et sable. Garde ton calme.',
    par: 5,
    h: 900,
    green: roundRect(30, 40, 300, 820, 60),
    tee: P(180, 812),
    cup: P(110, 110),
    star: P(300, 84),
    blocks: [bar(P(30, 600), P(250, 600), 9), bar(P(110, 400), P(330, 400), 9), bar(P(30, 190), P(250, 190), 9)],
    sliders: [{ poly: rect(130, 676, 100, 22), amp: P(70, 0), period: 3.2, phase: 0 }],
    spinners: [{ c: P(180, 296), len: 52, arms: 3, speed: 1.3, phase: 0, half: 4 }],
    bumpers: [
      { c: P(110, 500), r: 15 },
      { c: P(214, 520), r: 15 },
    ],
    zones: [
      { kind: 'ice', poly: rect(30, 410, 300, 180) },
      { kind: 'sand', poly: ellipse(176, 120, 40, 20) },
      { kind: 'moss', poly: ellipse(110, 110, 34, 24) },
    ],
  }),
];
