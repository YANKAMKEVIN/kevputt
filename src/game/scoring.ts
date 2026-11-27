/** Noms des scores relatifs au par, façon mini-golf. */
export function scoreName(strokes: number, par: number): string {
  if (strokes === 1) return 'Trou en un !';
  const d = strokes - par;
  if (d <= -3) return 'Albatros !';
  if (d === -2) return 'Aigle !';
  if (d === -1) return 'Birdie !';
  if (d === 0) return 'Par';
  if (d === 1) return 'Bogey';
  if (d === 2) return 'Double bogey';
  return `+${d}`;
}

/** Nombre maximal de coups avant que la balle soit ramassée. */
export function maxStrokes(par: number): number {
  return par + 4;
}

export type Medal = 'or' | 'argent' | 'bronze' | null;

export function medalFor(best: number | undefined, par: number): Medal {
  if (best === undefined) return null;
  if (best < par) return 'or';
  if (best === par) return 'argent';
  return 'bronze';
}

export function formatToPar(diff: number): string {
  return diff === 0 ? 'Par' : diff > 0 ? `+${diff}` : `${diff}`;
}
