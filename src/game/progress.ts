import { holeById } from '../course/course';
import type { Records } from '../save/save';
import type { HoleCard, RoundState } from './round';
import { totals } from './round';

export interface HoleOutcome {
  newBest: boolean;
  newStar: boolean;
  holeInOne: boolean;
}

/** Inscrit le résultat d'un joueur sur un trou dans le carnet de l'appareil. */
export function recordHole(rec: Records, holeId: string, card: HoleCard): HoleOutcome {
  holeById(holeId);
  const out: HoleOutcome = { newBest: false, newStar: false, holeInOne: false };
  rec.shots += card.strokes;
  if (!card.done) return out;
  if (!card.pickedUp && (rec.best[holeId] === undefined || card.strokes < rec.best[holeId]!)) {
    rec.best[holeId] = card.strokes;
    out.newBest = true;
  }
  if (card.pickedUp && rec.best[holeId] === undefined) rec.best[holeId] = card.strokes;
  if (card.star && !rec.stars[holeId]) {
    rec.stars[holeId] = true;
    out.newStar = true;
  }
  if (card.strokes === 1 && !card.pickedUp) {
    rec.holesInOne++;
    out.holeInOne = true;
  }
  return out;
}

/** Clé de record de parcours : « grand », id d'île, ou rien pour un trou isolé. */
export function roundKey(s: RoundState): string | null {
  if (s.config.mode === 'grand') return 'grand';
  if (s.config.mode === 'ile') return holeById(s.config.holeIds[0]!).world;
  return null;
}

/** Fin de partie : met à jour le nombre de parties et la meilleure carte. Retourne vrai si record. */
export function recordRound(rec: Records, s: RoundState): boolean {
  rec.rounds++;
  const key = roundKey(s);
  if (!key) return false;
  const best = Math.min(...totals(s).map((t) => t.strokes));
  if (rec.bestRound[key] === undefined || best < rec.bestRound[key]!) {
    rec.bestRound[key] = best;
    return true;
  }
  return false;
}
