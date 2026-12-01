import { HOLES, WORLDS } from '../course/course';
import type { HoleDef } from '../course/types';
import type { Records } from '../save/save';
import type { RoundMode, RoundState } from './round';

/** Main fantôme (tracé SVG 64 × 64, l'index pointe vers le haut). */
export const HAND_PATH =
  'M24 30V12a5 5 0 0110 0v14l12.6 3.2A6 6 0 0151 35.6L49 50a8 8 0 01-8 7H30.5a8 8 0 01-6.4-3.2L13.6 39.7a4.4 4.4 0 016.8-5.5L24 38z';

/** Premier trou qui n'a encore aucun score : c'est là que le joueur en est. */
export function nextHole(rec: Records): HoleDef | null {
  return HOLES.find((x) => rec.best[x.id] === undefined) ?? null;
}

export interface MainAction {
  /** Texte du gros bouton de l'accueil. */
  label: string;
  /** Ligne d'accompagnement sous le bouton. */
  sub: string;
  mode: RoundMode;
  holeIds: string[];
}

/**
 * Le seul gros bouton de l'accueil : il reprend le parcours là où le joueur s'est arrêté.
 * Une île entamée se termine en trous isolés (sa carte de record ne vaut que jouée en entier).
 */
export function mainAction(rec: Records): MainAction {
  const next = nextHole(rec);
  if (!next) return { label: 'Grand Parcours', sub: '18 trous · bats ta meilleure carte', mode: 'grand', holeIds: HOLES.map((x) => x.id) };
  const world = WORLDS.find((w) => w.id === next.world)!;
  const i = world.holes.findIndex((x) => x.id === next.id);
  const rest = world.holes.slice(i).map((x) => x.id);
  return { label: `Trou ${next.num}`, sub: `${world.name} · ${next.name}`, mode: i === 0 ? 'ile' : 'trou', holeIds: rest };
}

/** La main guide le tout premier coup : premier trou, aucun coup joué, jamais vue. */
export function needsGuide(tutorialSeen: boolean, st: RoundState): boolean {
  if (tutorialSeen || st.phase !== 'aim') return false;
  return st.config.holeIds[st.holeIndex] === HOLES[0]!.id && st.cards[st.playerIndex]![st.holeIndex]!.strokes === 0;
}
