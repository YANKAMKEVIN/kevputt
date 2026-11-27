import { hole } from '../build';
import { bar, circle, dir, ellipse, P, rect, roundRect, rounded } from '../shapes';
import type { HoleDef } from '../types';

/** Île 2 — Les Dunes de cuivre : dunes qui roulent, tapis volants, portes de grès. */
export const DUNES: HoleDef[] = [
  hole('dunes', {
    num: 6,
    name: 'Dune bleue',
    tip: 'Les dunes font dériver la balle. Laisse-les travailler pour toi.',
    par: 3,
    h: 640,
    green: roundRect(40, 40, 280, 560, 44),
    tee: P(92, 552),
    cup: P(262, 112),
    star: P(292, 330),
    blocks: [bar(P(40, 424), P(232, 424), 10), bar(P(128, 240), P(320, 240), 10)],
    zones: [
      { kind: 'slope', poly: rect(40, 256, 280, 156), dir: dir(-1, 0), strength: 80 },
      { kind: 'sand', poly: ellipse(200, 520, 40, 22) },
      { kind: 'sand', poly: ellipse(150, 120, 40, 26) },
    ],
  }),
  hole('dunes', {
    num: 7,
    name: 'Le Tapis du marchand',
    tip: 'Le tapis volant accélère tout ce qui passe dessus.',
    par: 2,
    h: 700,
    green: rounded(
      [P(100, 560), P(150, 560), P(150, 180), P(80, 180), P(80, 40), P(280, 40), P(280, 180), P(210, 180), P(210, 560), P(260, 560), P(260, 670), P(100, 670)],
      22,
      5,
    ),
    tee: P(180, 620),
    cup: P(180, 98),
    star: P(104, 64),
    zones: [
      { kind: 'boost', poly: rect(150, 300, 60, 130), dir: dir(0, -1), strength: 900 },
      { kind: 'sand', poly: ellipse(240, 140, 30, 22) },
      { kind: 'sand', poly: ellipse(120, 140, 30, 22) },
    ],
    blocks: [circle(180, 150, 9, 10)],
  }),
  hole('dunes', {
    num: 8,
    name: 'Les Portes coulissantes',
    tip: 'Attends que la porte s’ouvre. Le tempo compte.',
    par: 3,
    h: 640,
    green: roundRect(80, 40, 200, 560, 44),
    tee: P(180, 552),
    cup: P(180, 100),
    star: P(112, 172),
    sliders: [
      { poly: rect(130, 384, 100, 24), amp: P(50, 0), period: 3, phase: 0 },
      { poly: rect(130, 240, 100, 24), amp: P(50, 0), period: 2.4, phase: Math.PI },
    ],
    zones: [{ kind: 'sand', poly: ellipse(240, 470, 30, 20) }],
  }),
  hole('dunes', {
    num: 9,
    name: 'L’Oasis',
    tip: 'Fais le tour de l’oasis. Le tapis de gauche est un raccourci.',
    par: 3,
    h: 700,
    green: roundRect(30, 40, 300, 620, 84),
    tee: P(180, 612),
    cup: P(180, 96),
    star: P(300, 232),
    blocks: [bar(P(108, 172), P(252, 172), 8), circle(200, 330, 14)],
    zones: [
      { kind: 'water', poly: ellipse(180, 360, 88, 128, 26) },
      { kind: 'boost', poly: rect(40, 300, 44, 110), dir: dir(0, -1), strength: 520 },
      { kind: 'sand', poly: ellipse(296, 380, 26, 70) },
      { kind: 'slope', poly: rect(30, 520, 300, 50), dir: dir(0, 1), strength: 60 },
    ],
  }),
];
