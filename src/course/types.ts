import type { Vec } from '../core/vec';

export type WorldId = 'verger' | 'dunes' | 'baie' | 'glacier';

/** Revêtements : chacun change la façon dont la balle roule. */
export type SurfaceKind = 'sand' | 'ice' | 'water' | 'slope' | 'boost' | 'moss' | 'deck';

export interface Zone {
  kind: SurfaceKind;
  poly: Vec[];
  /** Direction (pente, tapis d'élan), normalisée au chargement. */
  dir?: Vec;
  /** Accélération en unités/s² (pente, tapis). */
  strength?: number;
}

/** Champignon rebondissant. */
export interface Bumper {
  c: Vec;
  r: number;
}

/** Moulin : pales qui tournent autour d'un axe. */
export interface Spinner {
  c: Vec;
  /** Longueur d'une pale depuis l'axe. */
  len: number;
  /** Nombre de pales réparties (1 à 4). */
  arms: number;
  /** Vitesse angulaire (rad/s), signe = sens. */
  speed: number;
  phase: number;
  /** Demi-épaisseur de la pale. */
  half: number;
}

/** Bloc qui coulisse d'avant en arrière. */
export interface Slider {
  /** Polygone au repos (position moyenne). */
  poly: Vec[];
  /** Amplitude du déplacement (vecteur). */
  amp: Vec;
  period: number;
  phase: number;
}

/** Paire de portails : la balle entre par `a` et ressort par `b` avec la même vitesse. */
export interface Portal {
  a: Vec;
  b: Vec;
  r: number;
}

export interface HoleDef {
  id: string;
  num: number;
  world: WorldId;
  name: string;
  /** Une phrase d'ambiance affichée au départ. */
  tip: string;
  par: number;
  size: { w: number; h: number };
  tee: Vec;
  cup: Vec;
  star: Vec;
  /** Contour du green : la balle reste à l'intérieur. */
  green: Vec[];
  /** Obstacles fixes (murets, rochers) : la balle reste à l'extérieur. */
  blocks: Vec[][];
  zones: Zone[];
  bumpers: Bumper[];
  spinners: Spinner[];
  sliders: Slider[];
  portals: Portal[];
  seed: number;
}

export interface WorldDef {
  id: WorldId;
  name: string;
  subtitle: string;
  holes: HoleDef[];
}
