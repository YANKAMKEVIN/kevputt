/** Réglages physiques partagés (unités : pixels du monde, secondes). */
export const BALL_R = 6;
export const CUP_R = 10;
export const MAX_SHOT_SPEED = 860;
export const MIN_SHOT_POWER = 0.04;
export const DT = 1 / 240;
/** Durée max d'un coup avant arrêt forcé (sécurité). */
export const MAX_SHOT_TIME = 24;
/** Vitesse au-delà de laquelle la balle saute par-dessus le trou. */
export const CUP_CAPTURE_SPEED = 240;
export const STOP_SPEED = 5;
export const STAR_R = 15;

export interface SurfaceParams {
  /** Décélération constante (frottement de roulement), unités/s². */
  mu: number;
  /** Frottement proportionnel à la vitesse (1/s). */
  drag: number;
}

export const SURFACES = {
  grass: { mu: 130, drag: 0.55 },
  sand: { mu: 620, drag: 2.6 },
  ice: { mu: 18, drag: 0.08 },
  moss: { mu: 260, drag: 1.4 },
  deck: { mu: 115, drag: 0.5 },
} satisfies Record<string, SurfaceParams>;

export const WALL_RESTITUTION = 0.74;
export const WALL_TANGENT_KEEP = 0.96;
export const BUMPER_KICK = 1.25;
export const BUMPER_MAX = 720;
/** En dessous de cette accélération de pente, la balle peut s'arrêter. */
export const SLOPE_STATIC = 110;
