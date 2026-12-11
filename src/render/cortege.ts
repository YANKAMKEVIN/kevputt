/**
 * Cortège d'îles : en paysage, les côtés de l'écran ne restent plus vides. Le trou qu'on vient de jouer
 * flotte à gauche, en contrebas ; les deux trous suivants attendent à droite, de plus en plus loin.
 * On voit le parcours qui reste, comme sur la carte d'un jeu de golf mobile. Fonctions pures, testées ;
 * scene.ts dessine les îles aux places calculées ici.
 */

/** Écart (en trous) entre le trou en cours et une île du cortège. */
export type Rang = -1 | 1 | 2;

export interface Place {
  rang: Rang;
  /** Centre de l'île à l'écran (px CSS). */
  x: number;
  y: number;
  /** Boîte dans laquelle l'île doit tenir (px CSS). */
  maxW: number;
  maxH: number;
  rot: number;
  alpha: number;
}

/** Largeur minimale d'un côté libre (px) pour y faire flotter une île. */
export const COTE_MIN = 150;
/** Marge entre le green et le cortège (px). */
const ECART = 28;

/** Paysage assez large pour un cortège : l'écran est nettement plus large que haut. */
export function paysage(viewW: number, viewH: number): boolean {
  return viewW >= viewH * 1.15;
}

/**
 * Places des îles voisines. `ileX0` et `ileX1` bornent le green à l'écran, `haut` est la marge du bandeau.
 * `avant` et `apres` disent combien de trous restent de chaque côté dans la partie.
 */
export function cortege(viewW: number, viewH: number, ileX0: number, ileX1: number, haut: number, avant: number, apres: number): Place[] {
  if (!paysage(viewW, viewH)) return [];
  const places: Place[] = [];
  const gauche = ileX0 - ECART;
  const droite = viewW - ileX1 - ECART;
  const libreH = viewH - haut;
  if (avant > 0 && gauche >= COTE_MIN) {
    places.push({ rang: -1, x: gauche * 0.5, y: haut + libreH * 0.7, maxW: gauche * 0.62, maxH: libreH * 0.5, rot: 0.16, alpha: 0.78 });
  }
  if (apres > 0 && droite >= COTE_MIN) {
    const x0 = ileX1 + ECART;
    places.push({ rang: 1, x: x0 + droite * 0.42, y: haut + libreH * 0.56, maxW: droite * 0.58, maxH: libreH * 0.62, rot: -0.12, alpha: 0.92 });
    if (apres > 1) places.push({ rang: 2, x: x0 + droite * 0.8, y: haut + libreH * 0.24, maxW: droite * 0.3, maxH: libreH * 0.34, rot: 0.22, alpha: 0.62 });
  }
  return places;
}

/** Échelle d'une île de taille `w` × `h` (unités du monde) dans sa place. */
export function echelle(p: Place, w: number, h: number): number {
  return Math.min(p.maxW / w, p.maxH / h);
}

/** Flottement doux (px) : chaque île a sa propre phase, rien ne bouge en mouvement réduit. */
export function flotte(t: number, rang: Rang, reduit: boolean): number {
  if (reduit) return 0;
  return Math.sin(t * 0.9 + rang * 1.9) * 5;
}

/** Étiquette de l'île : le numéro du trou, coché s'il est joué. */
export function etiquette(num: number, rang: Rang): string {
  return rang < 0 ? `Trou ${num} ✓` : `Trou ${num}`;
}

/**
 * Carte du trou en paysage : rangée dans le côté gauche, au-dessus du trou joué, pour ne plus cacher le
 * drapeau. `null` quand la place manque : la carte reste alors centrée en haut.
 */
export function carteCote(ileX0: number, haut: number): { left: number; top: number; width: number } | null {
  const largeur = Math.min(360, ileX0 - ECART - 32);
  if (largeur < 200) return null;
  return { left: Math.max(16, (ileX0 - ECART - largeur) / 2), top: haut + 16, width: largeur };
}
