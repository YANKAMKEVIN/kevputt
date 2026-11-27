import { add, closestOnSegment, dist, dot, fromAngle, len, scale, sub, type Vec } from '../core/vec';
import type { CompiledHole } from './compile';
import { segsNear, zoneAt } from './compile';
import {
  BALL_R,
  BUMPER_KICK,
  BUMPER_MAX,
  CUP_CAPTURE_SPEED,
  CUP_R,
  DT,
  MAX_SHOT_SPEED,
  MAX_SHOT_TIME,
  SLOPE_STATIC,
  STAR_R,
  STOP_SPEED,
  SURFACES,
  WALL_RESTITUTION,
  WALL_TANGENT_KEEP,
  type SurfaceParams,
} from './constants';
import { sliderPoly, sliderVelocity, spinnerBlades } from './movers';

export type BallStatus = 'rolling' | 'stopped' | 'sunk' | 'water';

export interface BallState {
  pos: Vec;
  vel: Vec;
  /** Temps du trou (anime moulins et blocs, continue entre les coups). */
  t: number;
  /** Temps écoulé depuis la frappe. */
  shotT: number;
  status: BallStatus;
  starTaken: boolean;
  /** Anti-rebond des portails. */
  portalCooldown: number;
}

export type SimEvent =
  | { kind: 'wall'; force: number; at: Vec }
  | { kind: 'bumper'; at: Vec }
  | { kind: 'portal'; from: Vec; to: Vec }
  | { kind: 'star'; at: Vec }
  | { kind: 'sink'; at: Vec }
  | { kind: 'water'; at: Vec }
  | { kind: 'lip'; at: Vec };

export function restingBall(pos: Vec, t = 0, starTaken = false): BallState {
  return { pos: { ...pos }, vel: { x: 0, y: 0 }, t, shotT: 0, status: 'stopped', starTaken, portalCooldown: 0 };
}

/** Frappe : angle (rad, repère écran) et puissance dans [0,1]. */
export function strike(b: BallState, angle: number, power: number): BallState {
  const p = Math.max(0, Math.min(1, power));
  return { ...b, vel: fromAngle(angle, p * MAX_SHOT_SPEED), shotT: 0, status: 'rolling', pos: { ...b.pos } };
}

function surfaceOf(kind: string | undefined): SurfaceParams {
  if (kind === 'sand') return SURFACES.sand;
  if (kind === 'ice') return SURFACES.ice;
  if (kind === 'moss') return SURFACES.moss;
  if (kind === 'deck') return SURFACES.deck;
  return SURFACES.grass;
}

/** Résout un contact balle/segment ; vObs = vitesse de l'obstacle au point de contact. */
function collideSegment(b: BallState, a: Vec, c: Vec, half: number, vObs: Vec | null, ev: SimEvent[] | null): boolean {
  const q = closestOnSegment(b.pos, a, c);
  const dx = b.pos.x - q.x;
  const dy = b.pos.y - q.y;
  const d = Math.hypot(dx, dy);
  const minD = BALL_R + half;
  if (d >= minD || d < 1e-9) return false;
  const n = { x: dx / d, y: dy / d };
  b.pos = add(q, scale(n, minD + 0.01));
  const rel = vObs ? sub(b.vel, vObs) : b.vel;
  const vn = dot(rel, n);
  if (vn < 0) {
    const tan = sub(rel, scale(n, vn));
    let nv = add(scale(tan, WALL_TANGENT_KEEP), scale(n, -vn * WALL_RESTITUTION));
    if (vObs) nv = add(nv, vObs);
    b.vel = nv;
    if (ev && -vn > 60) ev.push({ kind: 'wall', force: Math.min(1, -vn / 700), at: q });
  } else if (vObs) {
    // L'obstacle rattrape la balle : on lui transmet sa vitesse normale.
    const on = dot(vObs, n);
    if (on > dot(b.vel, n)) b.vel = add(b.vel, scale(n, on - dot(b.vel, n)));
  }
  return true;
}

/** Avance la balle d'un pas fixe. Mute `b` (copie faite par l'appelant si besoin). */
export function step(h: CompiledHole, b: BallState, ev: SimEvent[] | null = null): void {
  const def = h.def;
  b.t += DT;
  if (b.status !== 'rolling') return;
  b.shotT += DT;
  if (b.portalCooldown > 0) b.portalCooldown -= DT;

  const zone = zoneAt(h, b.pos);
  const kind = zone?.kind;
  let ax = 0;
  let ay = 0;
  if ((kind === 'slope' || kind === 'boost') && zone?.dir && zone.strength) {
    ax += zone.dir.x * zone.strength;
    ay += zone.dir.y * zone.strength;
  }
  b.vel.x += ax * DT;
  b.vel.y += ay * DT;
  const surf = surfaceOf(kind);
  const sp = len(b.vel);
  if (sp > 0) {
    const dec = (surf.mu + surf.drag * sp) * DT;
    const ns = Math.max(0, sp - dec);
    b.vel = scale(b.vel, ns / sp);
  }
  b.pos.x += b.vel.x * DT;
  b.pos.y += b.vel.y * DT;

  // Murs fixes.
  for (const i of segsNear(h, b.pos)) {
    const s = h.segs[i]!;
    collideSegment(b, s.a, s.b, 0, null, ev);
  }
  // Blocs coulissants.
  for (const sl of def.sliders) {
    const poly = sliderPoly(sl, b.t);
    const vo = sliderVelocity(sl, b.t);
    for (let i = 0, j = poly.length - 1; i < poly.length; j = i++) collideSegment(b, poly[j]!, poly[i]!, 0, vo, ev);
  }
  // Moulins.
  for (const s of def.spinners) {
    if (dist(b.pos, s.c) > s.len + s.half + BALL_R + 2) continue;
    for (const bl of spinnerBlades(s, b.t)) {
      const q = closestOnSegment(b.pos, bl.a, bl.b);
      const r = sub(q, s.c);
      const vo = { x: -r.y * s.speed, y: r.x * s.speed };
      collideSegment(b, bl.a, bl.b, s.half, vo, ev);
    }
  }
  // Champignons.
  for (const bu of def.bumpers) {
    const d = dist(b.pos, bu.c);
    const minD = bu.r + BALL_R;
    if (d < minD && d > 1e-9) {
      const n = scale(sub(b.pos, bu.c), 1 / d);
      b.pos = add(bu.c, scale(n, minD + 0.01));
      const vn = dot(b.vel, n);
      if (vn < 0) {
        const tan = sub(b.vel, scale(n, vn));
        const out = Math.min(BUMPER_MAX, Math.max(220, -vn * BUMPER_KICK));
        b.vel = add(tan, scale(n, out));
        ev?.push({ kind: 'bumper', at: { ...bu.c } });
      }
    }
  }
  // Portails.
  if (b.portalCooldown <= 0) {
    for (const p of def.portals) {
      if (dist(b.pos, p.a) < p.r) {
        ev?.push({ kind: 'portal', from: { ...p.a }, to: { ...p.b } });
        b.pos = { ...p.b };
        b.portalCooldown = 0.6;
        break;
      }
    }
  }
  // Étoile.
  if (!b.starTaken && dist(b.pos, def.star) < STAR_R) {
    b.starTaken = true;
    ev?.push({ kind: 'star', at: { ...def.star } });
  }
  // Trou.
  const dc = dist(b.pos, def.cup);
  const speed = len(b.vel);
  if (dc < CUP_R - BALL_R * 0.35) {
    if (speed < CUP_CAPTURE_SPEED) {
      b.status = 'sunk';
      b.pos = { ...def.cup };
      b.vel = { x: 0, y: 0 };
      ev?.push({ kind: 'sink', at: { ...def.cup } });
      return;
    }
    // Trop vite : la balle « lèche » le trou et perd de la vitesse.
    b.vel = scale(b.vel, 0.985);
    if (ev && dc < 2) ev.push({ kind: 'lip', at: { ...def.cup } });
  } else if (dc < CUP_R + 4 && speed < 120) {
    // Légère attraction autour des lèvres.
    const pull = scale(sub(def.cup, b.pos), (1 / Math.max(dc, 1)) * 140 * DT);
    b.vel = add(b.vel, pull);
  }
  // Eau.
  if (kind === 'water') {
    b.status = 'water';
    b.vel = { x: 0, y: 0 };
    ev?.push({ kind: 'water', at: { ...b.pos } });
    return;
  }
  // Arrêt.
  const slopeA = kind === 'slope' || kind === 'boost' ? (zone?.strength ?? 0) : 0;
  if ((len(b.vel) < STOP_SPEED && slopeA < SLOPE_STATIC) || b.shotT > MAX_SHOT_TIME) {
    b.status = 'stopped';
    b.vel = { x: 0, y: 0 };
  }
}

export interface ShotResult {
  final: BallState;
  path: Vec[];
  events: SimEvent[];
}

/** Simule un coup jusqu'à l'arrêt. `sampleEvery` : un point de trajectoire tous les n pas. */
export function simulateShot(h: CompiledHole, start: BallState, angle: number, power: number, sampleEvery = 0): ShotResult {
  const b = strike(start, angle, power);
  const path: Vec[] = sampleEvery ? [{ ...b.pos }] : [];
  const events: SimEvent[] = [];
  let n = 0;
  while (b.status === 'rolling') {
    step(h, b, events);
    if (sampleEvery && ++n % sampleEvery === 0) path.push({ ...b.pos });
  }
  if (sampleEvery) path.push({ ...b.pos });
  return { final: b, path, events };
}

/** Trajectoire courte pour le guide de visée (avant le premier contact ou la durée donnée). */
export function previewPath(h: CompiledHole, start: BallState, angle: number, power: number, maxT: number, stopAtBounce = true): Vec[] {
  const b = strike(start, angle, power);
  const out: Vec[] = [{ ...b.pos }];
  const ev: SimEvent[] = [];
  let n = 0;
  while (b.status === 'rolling' && b.shotT < maxT) {
    step(h, b, ev);
    if (++n % 6 === 0) out.push({ ...b.pos });
    if (stopAtBounce && ev.length > 0 && ev.some((e) => e.kind !== 'star')) break;
  }
  out.push({ ...b.pos });
  return out;
}
