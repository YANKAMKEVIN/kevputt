import { HOLES, holeById } from '../course/course';
import type { HoleDef } from '../course/types';
import type { Vec } from '../core/vec';
import { compileHole, type CompiledHole } from '../physics/compile';
import { DT, MIN_SHOT_POWER } from '../physics/constants';
import { restingBall, step, strike, type BallState, type SimEvent } from '../physics/sim';
import { maxStrokes } from './scoring';

export type RoundMode = 'grand' | 'ile' | 'trou';

export interface PlayerSetup {
  name: string;
  color: string;
}

export interface RoundConfig {
  mode: RoundMode;
  holeIds: string[];
  players: PlayerSetup[];
}

export interface HoleCard {
  strokes: number;
  star: boolean;
  /** Balle ramassée après le nombre maximal de coups. */
  pickedUp: boolean;
  done: boolean;
}

export type Phase = 'aim' | 'rolling' | 'holed' | 'over';

export interface RoundState {
  config: RoundConfig;
  holeIndex: number;
  playerIndex: number;
  /** cards[joueur][trou] */
  cards: HoleCard[][];
  ball: BallState;
  /** Position du dernier coup (retour en cas d'eau). */
  origin: Vec;
  phase: Phase;
  /** Temps du trou partagé (les moulins ne s'arrêtent pas entre joueurs). */
  holeT: number;
}

export const PLAYER_COLORS = ['#ffffff', '#ffd25a', '#ff8fa3', '#8fd3ff'];

const compiled = new Map<string, CompiledHole>();
export function compiledHole(def: HoleDef): CompiledHole {
  let c = compiled.get(def.id);
  if (!c) {
    c = compileHole(def);
    compiled.set(def.id, c);
  }
  return c;
}

export function startRound(config: RoundConfig): RoundState {
  if (config.players.length < 1 || config.players.length > 4) throw new Error('De 1 à 4 joueurs');
  if (config.holeIds.length < 1) throw new Error('Aucun trou');
  config.holeIds.forEach(holeById);
  const first = holeById(config.holeIds[0]!);
  return {
    config,
    holeIndex: 0,
    playerIndex: 0,
    cards: config.players.map(() => config.holeIds.map(() => ({ strokes: 0, star: false, pickedUp: false, done: false }))),
    ball: restingBall(first.tee),
    origin: { ...first.tee },
    phase: 'aim',
    holeT: 0,
  };
}

export function currentHole(s: RoundState): HoleDef {
  return holeById(s.config.holeIds[s.holeIndex]!);
}

export function currentCard(s: RoundState): HoleCard {
  return s.cards[s.playerIndex]![s.holeIndex]!;
}

export function shoot(s: RoundState, angle: number, power: number): boolean {
  if (s.phase !== 'aim' || power < MIN_SHOT_POWER) return false;
  const card = currentCard(s);
  card.strokes++;
  s.origin = { ...s.ball.pos };
  s.ball = strike({ ...s.ball, t: s.holeT }, angle, power);
  s.phase = 'rolling';
  return true;
}

export interface TickResult {
  events: SimEvent[];
  /** Fin du coup ce pas-ci. */
  settled: null | 'stopped' | 'sunk' | 'water' | 'pickedUp';
}

/** Avance la simulation de `dt` secondes (pas fixes). */
export function tick(s: RoundState, dt: number): TickResult {
  const res: TickResult = { events: [], settled: null };
  const h = compiledHole(currentHole(s));
  const steps = Math.max(1, Math.round(dt / DT));
  for (let i = 0; i < steps; i++) {
    s.holeT += DT;
    if (s.phase !== 'rolling') continue;
    s.ball.t = s.holeT - DT;
    step(h, s.ball, res.events);
    if (s.ball.status !== 'rolling') {
      res.settled = settle(s);
      break;
    }
  }
  return res;
}

function settle(s: RoundState): TickResult['settled'] {
  const card = currentCard(s);
  const def = currentHole(s);
  if (s.ball.starTaken) card.star = true;
  if (s.ball.status === 'sunk') {
    card.done = true;
    s.phase = 'holed';
    return 'sunk';
  }
  let out: TickResult['settled'] = 'stopped';
  if (s.ball.status === 'water') {
    card.strokes++;
    s.ball = restingBall(s.origin, s.holeT, s.ball.starTaken);
    out = 'water';
  } else {
    s.ball = restingBall(s.ball.pos, s.holeT, s.ball.starTaken);
  }
  if (card.strokes >= maxStrokes(def.par)) {
    card.strokes = maxStrokes(def.par);
    card.pickedUp = true;
    card.done = true;
    s.phase = 'holed';
    return 'pickedUp';
  }
  s.phase = 'aim';
  return out;
}

/** Passe au joueur suivant, ou au trou suivant quand tout le monde a fini. */
export function advance(s: RoundState): 'nextPlayer' | 'nextHole' | 'over' {
  if (s.phase !== 'holed') throw new Error('Le trou n’est pas terminé');
  const np = s.config.players.length;
  for (let k = 1; k <= np; k++) {
    const p = (s.playerIndex + k) % np;
    if (!s.cards[p]![s.holeIndex]!.done && p !== s.playerIndex) {
      s.playerIndex = p;
      resetBall(s);
      return 'nextPlayer';
    }
  }
  if (s.holeIndex + 1 >= s.config.holeIds.length) {
    s.phase = 'over';
    return 'over';
  }
  s.holeIndex++;
  s.playerIndex = 0;
  s.holeT = 0;
  resetBall(s);
  return 'nextHole';
}

function resetBall(s: RoundState): void {
  const def = currentHole(s);
  s.ball = restingBall(def.tee, s.holeT);
  s.origin = { ...def.tee };
  s.phase = 'aim';
}

export function totals(s: RoundState): { strokes: number; par: number; stars: number }[] {
  return s.cards.map((cards) => {
    let strokes = 0;
    let par = 0;
    let stars = 0;
    cards.forEach((c, i) => {
      if (!c.done) return;
      strokes += c.strokes;
      par += holeById(s.config.holeIds[i]!).par;
      if (c.star) stars++;
    });
    return { strokes, par, stars };
  });
}

/** Classement : moins de coups d'abord, puis plus d'étoiles. */
export function ranking(s: RoundState): number[] {
  const t = totals(s);
  return t
    .map((x, i) => ({ ...x, i }))
    .sort((a, b) => a.strokes - b.strokes || b.stars - a.stars)
    .map((x) => x.i);
}

export function allHoleIds(): string[] {
  return HOLES.map((h) => h.id);
}
