import type { HoleDef, WorldId } from './types';
import { hashString } from '../core/rng';

type HoleInput = Omit<HoleDef, 'blocks' | 'zones' | 'bumpers' | 'spinners' | 'sliders' | 'portals' | 'seed' | 'id' | 'world' | 'size'> &
  Partial<Pick<HoleDef, 'blocks' | 'zones' | 'bumpers' | 'spinners' | 'sliders' | 'portals'>> & { h: number };

/** Construit un trou avec des valeurs par défaut (largeur fixe 360, portrait). */
export function hole(world: WorldId, input: HoleInput): HoleDef {
  const { h, ...rest } = input;
  const id = `${world}-${input.num}`;
  return {
    blocks: [],
    zones: [],
    bumpers: [],
    spinners: [],
    sliders: [],
    portals: [],
    ...rest,
    id,
    world,
    size: { w: 360, h },
    seed: hashString(id),
  };
}
