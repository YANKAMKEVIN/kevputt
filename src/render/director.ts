/**
 * Réalisation du putt, façon jeu de golf mobile : la balle laisse une traîne quand elle file, le temps
 * ralentit et la caméra s'approche quand elle roule vers le trou (« va-t-elle rentrer ? »), un coup de zoom
 * et une secousse saluent la balle qui tombe. Fonctions pures, testées ; play.ts et camera.ts les appliquent.
 */
import type { Vec } from '../core/vec';

/** Rayon (unités du monde) dans lequel le suspense commence. */
export const SUSPENSE_R = 80;

/**
 * Intensité du suspense (0 … 1) : la balle roule, assez près du trou, se dirige vers lui et n'est pas
 * trop rapide (une balle qui file droit sur le trou à pleine vitesse n'a pas besoin de ralenti).
 */
export function suspense(pos: Vec, vel: Vec, cup: Vec, rolling: boolean): number {
  if (!rolling) return 0;
  const dx = cup.x - pos.x;
  const dy = cup.y - pos.y;
  const d = Math.hypot(dx, dy);
  const sp = Math.hypot(vel.x, vel.y);
  if (d > SUSPENSE_R || d < 1 || sp < 4) return 0;
  const toward = (dx * vel.x + dy * vel.y) / (d * sp);
  if (toward < 0.75) return 0;
  const near = 1 - d / SUSPENSE_R;
  const slowEnough = sp > 420 ? 0 : sp < 220 ? 1 : (420 - sp) / 200;
  const aim = (toward - 0.75) / 0.25;
  return Math.max(0, Math.min(1, Math.sqrt(near) * slowEnough * aim));
}

/** Vitesse du temps selon le suspense : jusqu'à 45 % au plus fort. */
export function timeScale(s: number, reduced = false): number {
  if (reduced) return 1;
  return 1 - 0.55 * Math.max(0, Math.min(1, s));
}

/** Zoom de la caméra : approche jusqu'à +35 % pendant le suspense, plus le coup de zoom en cours. */
export function zoomFor(s: number, punch: number, reduced = false): number {
  if (reduced) return 1;
  return 1 + 0.35 * Math.max(0, Math.min(1, s)) + Math.max(0, punch);
}

/** Point visé par la caméra : glisse de la balle vers le trou quand le suspense monte. */
export function focusPoint(ball: Vec, cup: Vec, s: number): Vec {
  const k = 0.6 * Math.max(0, Math.min(1, s));
  return { x: ball.x + (cup.x - ball.x) * k, y: ball.y + (cup.y - ball.y) * k };
}

/** Coup de zoom et secousse qui retombent (exponentielle, ~0,35 s). */
export function decay(v: number, dt: number, rate = 10): number {
  const n = v * Math.exp(-dt * rate);
  return n < 0.002 ? 0 : n;
}

/** Secousse de caméra (pixels écran) d'amplitude `amp` : déterministe à t donné, sans dérive. */
export function shakeOffset(t: number, amp: number): Vec {
  if (amp <= 0) return { x: 0, y: 0 };
  return { x: Math.sin(t * 71.3) * amp, y: Math.cos(t * 57.1 + 1.3) * amp * 0.8 };
}

/** Réaction à la balle dans le trou : coup de zoom, secousse et vibration, plus forts pour un trou en un. */
export function sinkKick(strokes: number, par: number): { punch: number; shake: number; vibe: number[] } {
  if (strokes === 1) return { punch: 0.22, shake: 9, vibe: [20, 40, 30, 40, 60] };
  if (strokes < par) return { punch: 0.16, shake: 6, vibe: [18, 40, 36] };
  return { punch: 0.1, shake: 3, vibe: [24] };
}

/** Garde les dernières positions de la balle (traîne) ; vide quand la balle s'arrête. */
export function pushTrail(trail: Vec[], p: Vec, speed: number, max = 14): Vec[] {
  if (speed < 120) return trail.length ? trail.slice(1) : trail;
  const last = trail[trail.length - 1];
  if (last && Math.hypot(last.x - p.x, last.y - p.y) < 2) return trail;
  const next = [...trail, { x: p.x, y: p.y }];
  return next.length > max ? next.slice(next.length - max) : next;
}

/** Largeur (unités du monde) du ruban de traîne au point `i` sur `n` : fine à la queue, large près de la balle. */
export function trailWidth(i: number, n: number, ballR: number): number {
  if (n <= 1) return 0;
  return ballR * 1.6 * (i / (n - 1)) ** 1.4;
}
