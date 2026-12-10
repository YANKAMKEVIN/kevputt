/**
 * Le tampon du coup (version 1.6) : quand la balle tombe, le nom du golf — BIRDIE, AIGLE, TROU EN UN… —
 * claque en gros sur le trou, comme un tampon encreur sur la carte, puis monte se poser en haut de l'écran
 * pendant que la carte de fin de trou arrive. Le joueur lit son exploit sans rien lire d'autre.
 * La couleur suit la performance, mais une forme la double toujours (étoile, chevrons, rond, carré).
 * Les calculs sont des fonctions pures, testées dans tests/stamp.test.ts.
 */
import { scoreName } from '../game/scoring';
import type { Pt } from './starflight';

export type StampTone = 'ace' | 'under' | 'par' | 'over';

export interface Stamp {
  /** Le mot du golf, en capitales : « BIRDIE », « TROU EN UN ». */
  word: string;
  /** Écart au par en clair : « 1 sous le par ». */
  sub: string;
  tone: StampTone;
  /** Symbole qui double la couleur (jamais d'information portée par la couleur seule). */
  mark: string;
}

const MARKS: Record<StampTone, string> = { ace: '★', under: '▲', par: '●', over: '■' };

/** Le tampon d'un trou terminé ; null quand la balle a été ramassée (rien à fêter). */
export function stampFor(strokes: number, par: number, pickedUp = false): Stamp | null {
  if (pickedUp || strokes < 1) return null;
  const d = strokes - par;
  const tone: StampTone = strokes === 1 ? 'ace' : d < 0 ? 'under' : d === 0 ? 'par' : 'over';
  const word = scoreName(strokes, par).replace(/\s*!$/, '').toLocaleUpperCase('fr-FR');
  const sub = strokes === 1 ? `en 1 coup sur un par ${par}` : d === 0 ? 'pile le par' : d < 0 ? `${-d} sous le par` : `${d} au-dessus du par`;
  return { word, sub, tone, mark: MARKS[tone] };
}

/** Durées (ms) : le claquement, la pause sur le trou, la montée jusqu'en haut. */
export const SLAM_MS = 320;
export const HOLD_MS = 420;
export const RISE_MS = 520;
/** Temps (s) que la carte de fin de trou attend pour laisser voir le tampon. */
export const STAMP_WAIT_S = (SLAM_MS + HOLD_MS) / 1000;

/** Où le tampon apparaît : sur le trou, gardé dans l'écran (marges en px). */
export function stampStart(cup: Pt, w: number, h: number, halfW = 120, halfH = 50): Pt {
  const clamp = (v: number, lo: number, hi: number): number => (hi < lo ? (lo + hi) / 2 : Math.max(lo, Math.min(hi, v)));
  return { x: clamp(cup.x, halfW + 8, w - halfW - 8), y: clamp(cup.y - 46, halfH + 70, h - halfH - 8) };
}

/** Où il se pose : centré, au-dessus de la carte de fin de trou (19 % de la hauteur, sous le bandeau). */
export function stampRest(w: number, h: number): Pt {
  return { x: w / 2, y: Math.max(96, h * 0.19) };
}

/** Images clés : jaillit de ×2,6 penché, écrase à ×0,92, se cale, puis glisse jusqu'à sa place. */
export function stampFrames(from: Pt, to: Pt, tilt = -6): { transform: string; opacity: number; offset: number }[] {
  const total = SLAM_MS + HOLD_MS + RISE_MS;
  const at = (ms: number): number => Math.round((ms / total) * 1000) / 1000;
  const t = (p: Pt, s: number, r: number): string => `translate(${p.x.toFixed(1)}px, ${p.y.toFixed(1)}px) translate(-50%, -50%) rotate(${r}deg) scale(${s})`;
  return [
    { offset: 0, transform: t(from, 2.6, tilt - 10), opacity: 0 },
    { offset: at(SLAM_MS * 0.6), transform: t(from, 0.92, tilt), opacity: 1 },
    { offset: at(SLAM_MS), transform: t(from, 1, tilt), opacity: 1 },
    { offset: at(SLAM_MS + HOLD_MS), transform: t(from, 1, tilt), opacity: 1 },
    { offset: 1, transform: t(to, 0.86, tilt / 2), opacity: 1 },
  ];
}

/** Version calme (mouvement réduit) : le tampon apparaît directement à sa place. */
export function stampCalm(to: Pt, tilt = -6): { transform: string; opacity: number; offset: number }[] {
  const t = `translate(${to.x.toFixed(1)}px, ${to.y.toFixed(1)}px) translate(-50%, -50%) rotate(${tilt / 2}deg) scale(0.86)`;
  return [
    { offset: 0, transform: t, opacity: 0 },
    { offset: 1, transform: t, opacity: 1 },
  ];
}

/** Pose le tampon dans `layer` ; renvoie l'élément (à retirer au trou suivant). */
export function showStamp(layer: HTMLElement, s: Stamp, cup: Pt, reduced: boolean): HTMLElement {
  const el = document.createElement('div');
  el.className = `stamp ${s.tone}`;
  el.dataset.testid = 'stamp';
  el.setAttribute('role', 'status');
  const mark = document.createElement('span');
  mark.className = 'stamp-mark';
  mark.setAttribute('aria-hidden', 'true');
  mark.textContent = s.mark;
  const word = document.createElement('span');
  word.className = 'stamp-word';
  word.textContent = s.word;
  const sub = document.createElement('span');
  sub.className = 'stamp-sub';
  sub.textContent = s.sub;
  el.append(mark, word, sub);
  layer.append(el);
  const r = layer.getBoundingClientRect();
  const to = stampRest(r.width, r.height);
  const from = stampStart(cup, r.width, r.height);
  const frames = reduced ? stampCalm(to) : stampFrames(from, to);
  if (typeof el.animate === 'function') el.animate(frames, { duration: reduced ? 200 : SLAM_MS + HOLD_MS + RISE_MS, easing: 'cubic-bezier(.2,.8,.3,1)', fill: 'forwards' });
  else el.style.transform = frames[frames.length - 1]!.transform;
  return el;
}
