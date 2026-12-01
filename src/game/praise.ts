import { HOLES, WORLDS } from '../course/course';
import type { HoleDef } from '../course/types';
import { worldDone, type Records } from '../save/save';
import type { HoleOutcome } from './progress';
import type { HoleCard } from './round';
import { scoreName } from './scoring';

/** Titres de fin de trou : ils changent d'un trou à l'autre, selon la qualité du coup. */
export const HOLE_TITLES = {
  ace: ['Trou en un !', 'Du premier coup !', 'Coup de maître !'],
  under: ['Magnifique !', 'Quel toucher !', 'En beauté !', 'Sous le par !'],
  par: ['Bien joué !', 'Dans le par !', 'Solide !', 'Propre et net !'],
  over: ['Dans le trou !', 'C’est rentré !', 'Trou bouclé !'],
  picked: ['Balle ramassée'],
} as const;

export type HoleTier = keyof typeof HOLE_TITLES;

export function holeTier(card: HoleCard, par: number): HoleTier {
  if (card.pickedUp) return 'picked';
  if (card.strokes === 1) return 'ace';
  return card.strokes < par ? 'under' : card.strokes === par ? 'par' : 'over';
}

/** `turn` fait tourner les variantes (numéro du trou + nombre de coups joués au carnet). */
export function holeTitle(card: HoleCard, par: number, turn: number): string {
  const list = HOLE_TITLES[holeTier(card, par)];
  return list[Math.abs(Math.trunc(turn)) % list.length]!;
}

const coups = (n: number): string => `${n} coup${n > 1 ? 's' : ''}`;

/** Une phrase qui nomme la performance, avec le mot du golf. */
export function holeLine(card: HoleCard, par: number): string {
  if (card.pickedUp) return `${coups(card.strokes)} sans trouver le trou : la balle est ramassée, on passe au suivant.`;
  const name = scoreName(card.strokes, par).replace(/ !$/, '');
  if (card.strokes === 1) return `Un seul coup pour un par ${par}.`;
  return `${name} : ${coups(card.strokes)} pour un par ${par}.`;
}

/** Ce qui attend le joueur, affiché en dernier. */
export function holeNext(rec: Records, def: HoleDef, card: HoleCard, out: HoleOutcome): string {
  const wi = WORLDS.findIndex((w) => w.id === def.world);
  const world = WORLDS[wi]!;
  const left = world.holes.filter((x) => rec.best[x.id] === undefined).length;
  const after = WORLDS[wi + 1];
  const last = world.holes[world.holes.length - 1]!.id === def.id;
  if (after && left === 0 && last && out.newBest && worldDone(rec, world.id)) return `Nouvelle île ouverte : ${after.name}.`;
  if (after && left > 0) return `Encore ${left} trou${left > 1 ? 's' : ''} pour ouvrir ${after.name}.`;
  if (!rec.stars[def.id] && !card.star) return 'L’étoile de ce trou reste à cueillir.';
  const stars = Object.keys(rec.stars).length;
  if (stars < HOLES.length) return `${stars} étoile${stars > 1 ? 's' : ''} sur ${HOLES.length} : les autres t’attendent.`;
  return 'Toutes les étoiles sont à toi. Reste à battre tes records.';
}

/** Titres de la carte de score. */
export const ROUND_TITLES = ['Belle carte !', 'Parcours bouclé !', 'Quel parcours !', 'Carte rendue !', 'Dix-neuvième trou !', 'Bravo, golfeur !', 'Chapeau bas !', 'Du grand art !'] as const;

export function roundTitle(turn: number): string {
  return ROUND_TITLES[Math.abs(Math.trunc(turn)) % ROUND_TITLES.length]!;
}

export function roundLine(strokes: number, par: number, stars: number, holes: number): string {
  const d = strokes - par;
  const rel = d === 0 ? 'pile dans le par' : d < 0 ? `${-d} sous le par` : `${d} au-dessus du par`;
  return `${coups(strokes)}, ${rel}, ${stars} étoile${stars > 1 ? 's' : ''} sur ${holes}.`;
}

export function roundNext(rec: Records): string {
  const todo = HOLES.find((x) => rec.best[x.id] === undefined);
  if (todo) return `La suite t’attend : trou ${todo.num}, ${todo.name}.`;
  const stars = Object.keys(rec.stars).length;
  if (stars < HOLES.length) return `Il te reste ${HOLES.length - stars} étoile${HOLES.length - stars > 1 ? 's' : ''} à cueillir.`;
  const golds = HOLES.filter((x) => rec.best[x.id]! < x.par).length;
  if (golds < HOLES.length) return `${golds} médailles d’or sur ${HOLES.length} : les autres sont à ta portée.`;
  return 'Tout est en or. Le Grand Parcours n’attend que ton record.';
}
