import { BAIE } from './holes/baie';
import { DUNES } from './holes/dunes';
import { GLACIER } from './holes/glacier';
import { VERGER } from './holes/verger';
import type { HoleDef, WorldDef, WorldId } from './types';

export const WORLDS: WorldDef[] = [
  { id: 'verger', name: 'Le Verger suspendu', subtitle: 'Herbe tendre et pommiers', holes: VERGER },
  { id: 'dunes', name: 'Les Dunes de cuivre', subtitle: 'Sable, tapis et portes de grès', holes: DUNES },
  { id: 'baie', name: 'La Baie des Lanternes', subtitle: 'Méduses, pontons et portails', holes: BAIE },
  { id: 'glacier', name: 'Le Glacier aux échos', subtitle: 'Glace vive et grand final', holes: GLACIER },
];

export const HOLES: HoleDef[] = WORLDS.flatMap((w) => w.holes);
export const TOTAL_PAR = HOLES.reduce((s, h) => s + h.par, 0);

export function holeById(id: string): HoleDef {
  const h = HOLES.find((x) => x.id === id);
  if (!h) throw new Error(`Trou inconnu : ${id}`);
  return h;
}

export function worldOf(id: WorldId): WorldDef {
  return WORLDS.find((w) => w.id === id)!;
}
