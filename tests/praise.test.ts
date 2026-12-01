import { describe, expect, it } from 'vitest';
import { HOLES, WORLDS } from '../src/course/course';
import { mainAction, needsGuide, nextHole } from '../src/game/guide';
import { HOLE_TITLES, holeLine, holeNext, holeTier, holeTitle, ROUND_TITLES, roundLine, roundNext, roundTitle } from '../src/game/praise';
import { shoot, startRound, type HoleCard } from '../src/game/round';
import { freshSave } from '../src/save/save';

const card = (strokes: number, extra: Partial<HoleCard> = {}): HoleCard => ({ strokes, star: false, pickedUp: false, done: true, ...extra });
const players = [{ name: 'Kev', color: '#fff' }];

describe('gros bouton de l’accueil', () => {
  it('nouveau joueur : trou 1, première île entière', () => {
    const a = mainAction(freshSave().records);
    expect(a.label).toBe('Trou 1');
    expect(a.mode).toBe('ile');
    expect(a.holeIds).toEqual(WORLDS[0]!.holes.map((x) => x.id));
  });
  it('île entamée : on reprend au premier trou sans score, en trous isolés', () => {
    const rec = freshSave().records;
    rec.best[HOLES[0]!.id] = 2;
    rec.best[HOLES[1]!.id] = 3;
    const a = mainAction(rec);
    expect(a.label).toBe('Trou 3');
    expect(a.mode).toBe('trou');
    expect(a.holeIds[0]).toBe(HOLES[2]!.id);
    expect(a.holeIds).toHaveLength(WORLDS[0]!.holes.length - 2);
  });
  it('île finie : la suivante commence en entier ; tout fini : Grand Parcours', () => {
    const rec = freshSave().records;
    for (const x of WORLDS[0]!.holes) rec.best[x.id] = x.par;
    expect(mainAction(rec).mode).toBe('ile');
    expect(mainAction(rec).holeIds[0]).toBe(WORLDS[1]!.holes[0]!.id);
    for (const x of HOLES) rec.best[x.id] = x.par;
    expect(nextHole(rec)).toBeNull();
    expect(mainAction(rec)).toMatchObject({ label: 'Grand Parcours', mode: 'grand' });
    expect(mainAction(rec).holeIds).toHaveLength(18);
  });
});

describe('guidage du premier coup', () => {
  it('seulement au premier trou, avant le premier coup, et jamais deux fois', () => {
    const st = startRound({ mode: 'ile', holeIds: WORLDS[0]!.holes.map((x) => x.id), players });
    expect(needsGuide(false, st)).toBe(true);
    expect(needsGuide(true, st)).toBe(false);
    shoot(st, -Math.PI / 2, 0.3);
    expect(needsGuide(false, st)).toBe(false);
    const autre = startRound({ mode: 'trou', holeIds: [HOLES[4]!.id], players });
    expect(needsGuide(false, autre)).toBe(false);
  });
});

describe('fin de trou', () => {
  it('au moins 8 titres de réussite, tous différents', () => {
    const wins = [...HOLE_TITLES.ace, ...HOLE_TITLES.under, ...HOLE_TITLES.par, ...HOLE_TITLES.over];
    expect(new Set(wins).size).toBe(wins.length);
    expect(wins.length).toBeGreaterThanOrEqual(8);
    expect(ROUND_TITLES.length).toBeGreaterThanOrEqual(6);
    expect(new Set(ROUND_TITLES).size).toBe(ROUND_TITLES.length);
  });
  it('le titre suit la qualité du coup et varie d’un trou à l’autre', () => {
    expect(holeTier(card(1), 3)).toBe('ace');
    expect(holeTier(card(2), 3)).toBe('under');
    expect(holeTier(card(3), 3)).toBe('par');
    expect(holeTier(card(5), 3)).toBe('over');
    expect(holeTier(card(7, { pickedUp: true }), 3)).toBe('picked');
    const seen = new Set([0, 1, 2, 3].map((t) => holeTitle(card(3), 3, t)));
    expect(seen.size).toBe(HOLE_TITLES.par.length);
    expect(holeTitle(card(7, { pickedUp: true }), 3, 5)).toBe('Balle ramassée');
    expect(roundTitle(3)).not.toBe(roundTitle(4));
  });
  it('la phrase nomme la performance', () => {
    expect(holeLine(card(1), 2)).toBe('Un seul coup pour un par 2.');
    expect(holeLine(card(2), 3)).toBe('Birdie : 2 coups pour un par 3.');
    expect(holeLine(card(3), 3)).toBe('Par : 3 coups pour un par 3.');
    expect(holeLine(card(4), 3)).toBe('Bogey : 4 coups pour un par 3.');
    expect(holeLine(card(7, { pickedUp: true }), 3)).toContain('ramassée');
    expect(roundLine(14, 15, 3, 5)).toBe('14 coups, 1 sous le par, 3 étoiles sur 5.');
    expect(roundLine(15, 15, 1, 5)).toBe('15 coups, pile dans le par, 1 étoile sur 5.');
    expect(roundLine(18, 15, 0, 5)).toBe('18 coups, 3 au-dessus du par, 0 étoile sur 5.');
  });
  it('ce qui attend le joueur : île à ouvrir, île ouverte, étoile, puis records', () => {
    const rec = freshSave().records;
    const out = { newBest: true, newStar: false, holeInOne: false };
    const w0 = WORLDS[0]!.holes;
    rec.best[w0[0]!.id] = 2;
    expect(holeNext(rec, w0[0]!, card(2), out)).toBe(`Encore ${w0.length - 1} trous pour ouvrir ${WORLDS[1]!.name}.`);
    for (const x of w0) rec.best[x.id] = x.par;
    expect(holeNext(rec, w0[w0.length - 1]!, card(3), out)).toBe(`Nouvelle île ouverte : ${WORLDS[1]!.name}.`);
    expect(holeNext(rec, w0[0]!, card(2), { ...out, newBest: false })).toBe('L’étoile de ce trou reste à cueillir.');
    rec.stars[w0[0]!.id] = true;
    expect(holeNext(rec, w0[0]!, card(2), out)).toContain('1 étoile sur 18');
    expect(roundNext(rec)).toBe(`La suite t’attend : trou ${w0.length + 1}, ${WORLDS[1]!.holes[0]!.name}.`);
    for (const x of HOLES) {
      rec.best[x.id] = x.par;
      rec.stars[x.id] = true;
    }
    expect(holeNext(rec, HOLES[17]!, card(5, { star: true }), out)).toContain('records');
    expect(roundNext(rec)).toContain('médailles d’or');
    for (const x of HOLES) rec.best[x.id] = x.par - 1;
    expect(roundNext(rec)).toContain('Grand Parcours');
  });
});
