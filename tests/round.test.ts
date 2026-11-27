import { describe, expect, it } from 'vitest';
import { advance, allHoleIds, currentCard, currentHole, PLAYER_COLORS, ranking, shoot, startRound, tick, totals, type RoundState } from '../src/game/round';
import { Caddie } from '../src/bot/caddie';
import { compiledHole } from '../src/game/round';
import { maxStrokes, scoreName, medalFor, formatToPar } from '../src/game/scoring';
import { freshSave } from '../src/save/save';
import { recordHole, recordRound } from '../src/game/progress';
import { HOLES, TOTAL_PAR } from '../src/course/course';

const players = (n: number) => Array.from({ length: n }, (_, i) => ({ name: `J${i + 1}`, color: PLAYER_COLORS[i]! }));

function runShot(s: RoundState): ReturnType<typeof tick>['settled'] {
  for (let i = 0; i < 5000; i++) {
    const r = tick(s, 1 / 60);
    if (r.settled) return r.settled;
  }
  throw new Error('coup sans fin');
}

describe('scores', () => {
  it('noms et médailles', () => {
    expect(scoreName(1, 3)).toBe('Trou en un !');
    expect(scoreName(2, 3)).toBe('Birdie !');
    expect(scoreName(3, 5)).toBe('Aigle !');
    expect(scoreName(3, 3)).toBe('Par');
    expect(scoreName(4, 3)).toBe('Bogey');
    expect(scoreName(7, 3)).toBe('+4');
    expect(medalFor(2, 3)).toBe('or');
    expect(medalFor(3, 3)).toBe('argent');
    expect(medalFor(5, 3)).toBe('bronze');
    expect(medalFor(undefined, 3)).toBe(null);
    expect(formatToPar(-2)).toBe('-2');
    expect(maxStrokes(3)).toBe(7);
  });
});

describe('partie', () => {
  it('refuse les configurations invalides', () => {
    expect(() => startRound({ mode: 'grand', holeIds: allHoleIds(), players: [] })).toThrow();
    expect(() => startRound({ mode: 'trou', holeIds: ['nope'], players: players(1) })).toThrow();
  });

  it('un coup compte, une balle à l’eau coûte un coup et revient au point de frappe', () => {
    const s = startRound({ mode: 'trou', holeIds: ['verger-4'], players: players(1) });
    const tee = { ...s.ball.pos };
    // Plein nord depuis le départ : droit dans le ruisseau.
    expect(shoot(s, -Math.PI / 2, 0.7)).toBe(true);
    expect(shoot(s, 0, 1)).toBe(false); // déjà en train de rouler
    expect(runShot(s)).toBe('water');
    expect(currentCard(s).strokes).toBe(2);
    expect(s.ball.pos).toEqual(tee);
    expect(s.phase).toBe('aim');
  });

  it('balle ramassée au nombre maximal de coups', () => {
    const s = startRound({ mode: 'trou', holeIds: ['verger-1'], players: players(1) });
    let r: ReturnType<typeof runShot> = null;
    for (let i = 0; i < 10 && s.phase === 'aim'; i++) {
      shoot(s, Math.PI / 2, 0.05); // petits coups vers l'arrière
      r = runShot(s);
    }
    expect(r).toBe('pickedUp');
    expect(currentCard(s).strokes).toBe(maxStrokes(2));
    expect(currentCard(s).pickedUp).toBe(true);
    expect(advance(s)).toBe('over');
  });

  it('à plusieurs : chacun joue le trou à son tour', () => {
    const s = startRound({ mode: 'ile', holeIds: ['verger-1', 'verger-2'], players: players(3) });
    const order: number[] = [];
    let guard = 0;
    while (s.phase !== 'over' && guard++ < 200) {
      if (s.phase === 'holed') {
        order.push(s.playerIndex);
        advance(s);
        continue;
      }
      const c = new Caddie(compiledHole(currentHole(s)));
      const p = c.plan({ ...s.ball, t: s.holeT }, 0.4);
      shoot(s, p.angle, p.power);
      runShot(s);
    }
    expect(order).toEqual([0, 1, 2, 0, 1, 2]);
    expect(totals(s)).toHaveLength(3);
    expect(ranking(s)).toHaveLength(3);
  });
});

describe('parcours complet automatisé', () => {
  it('le caddie joue le Grand Parcours (18 trous, 2 joueurs) et le carnet se remplit', () => {
    const s = startRound({ mode: 'grand', holeIds: allHoleIds(), players: players(2) });
    const save = freshSave();
    const caddies = new Map<string, Caddie>();
    let guard = 0;
    while (s.phase !== 'over' && guard++ < 2000) {
      if (s.phase === 'holed') {
        recordHole(save.records, currentHole(s).id, currentCard(s));
        advance(s);
        continue;
      }
      const def = currentHole(s);
      if (!caddies.has(def.id)) caddies.set(def.id, new Caddie(compiledHole(def)));
      const p = caddies.get(def.id)!.plan({ ...s.ball, t: s.holeT }, 0.4);
      expect(shoot(s, p.angle, p.power)).toBe(true);
      runShot(s);
    }
    expect(s.phase).toBe('over');
    const t = totals(s);
    for (const x of t) {
      expect(x.par).toBe(TOTAL_PAR);
      expect(x.strokes).toBeLessThanOrEqual(TOTAL_PAR);
    }
    expect(Object.keys(save.records.best)).toHaveLength(HOLES.length);
    expect(recordRound(save.records, s)).toBe(true);
    expect(save.records.bestRound.grand).toBe(Math.min(...t.map((x) => x.strokes)));
    expect(save.records.rounds).toBe(1);
  }, 300000);
});
