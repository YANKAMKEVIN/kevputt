import { HOLES, WORLDS } from '../course/course';
import type { WorldId } from '../course/types';

/**
 * Sauvegarde versionnée : enveloppe { v, sum, data } avec somme de contrôle,
 * copie de secours restaurée si la principale est abîmée, migrations successives.
 */
export const SAVE_VERSION = 2;
const KEY = 'kevputt.save';
const BAK = 'kevputt.save.bak';

export type GuideLength = 'long' | 'court' | 'aucun';
export type Quality = 'auto' | 'basse' | 'haute';

export interface Settings {
  master: number;
  music: number;
  sfx: number;
  guide: GuideLength;
  vibration: boolean;
  quality: Quality;
  /** Animations réduites (accessibilité). */
  calm: boolean;
}

export interface Records {
  /** Meilleur score par trou. */
  best: Record<string, number>;
  /** Étoiles ramassées (trou → vrai). */
  stars: Record<string, boolean>;
  /** Meilleure carte par parcours (« grand » ou id d'île). */
  bestRound: Record<string, number>;
  rounds: number;
  holesInOne: number;
  shots: number;
}

export interface SaveData {
  version: number;
  createdAt: number;
  updatedAt: number;
  records: Records;
  settings: Settings;
  /** Noms des joueurs mémorisés pour la partie à plusieurs. */
  names: string[];
  /** A vu l'explication du premier trou. */
  tutorialSeen: boolean;
}

export interface KV {
  getItem(k: string): string | null;
  setItem(k: string, v: string): void;
  removeItem(k: string): void;
}

export function memoryStorage(): KV {
  const m = new Map<string, string>();
  return {
    getItem: (k) => m.get(k) ?? null,
    setItem: (k, v) => void m.set(k, v),
    removeItem: (k) => void m.delete(k),
  };
}

export function browserStorage(): KV {
  try {
    const ls = globalThis.localStorage;
    ls.setItem('__kevputt__', '1');
    ls.removeItem('__kevputt__');
    return ls;
  } catch {
    return memoryStorage();
  }
}

export function defaultSettings(): Settings {
  return { master: 0.8, music: 0.45, sfx: 0.85, guide: 'long', vibration: true, quality: 'auto', calm: false };
}

export function freshSave(now = Date.now()): SaveData {
  return {
    version: SAVE_VERSION,
    createdAt: now,
    updatedAt: now,
    records: { best: {}, stars: {}, bestRound: {}, rounds: 0, holesInOne: 0, shots: 0 },
    settings: defaultSettings(),
    names: ['Kev', 'Joueur 2', 'Joueur 3', 'Joueur 4'],
    tutorialSeen: false,
  };
}

/** FNV-1a. */
export function checksum(str: string): string {
  let h = 0x811c9dc5;
  for (let i = 0; i < str.length; i++) {
    h ^= str.charCodeAt(i);
    h = Math.imul(h, 0x01000193);
  }
  return (h >>> 0).toString(36);
}

type Migration = (d: Record<string, unknown>) => Record<string, unknown>;

export const MIGRATIONS: Record<number, Migration> = {
  // v1 → v2 : le guide de visée devient une longueur (et non plus oui/non) ; compteur de coups ajouté.
  1: (d) => {
    const settings = { ...(d.settings as Record<string, unknown>) };
    settings.guide = settings.guide === false ? 'aucun' : 'long';
    const records = { shots: 0, ...(d.records as Record<string, unknown>) };
    return { ...d, settings, records, version: 2 };
  },
};

export function migrate(raw: Record<string, unknown>): SaveData {
  let d = raw;
  let v = typeof d.version === 'number' ? d.version : 1;
  if (v > SAVE_VERSION) throw new Error(`Sauvegarde d'une version plus récente (${v})`);
  while (v < SAVE_VERSION) {
    const m = MIGRATIONS[v];
    if (!m) throw new Error(`Migration manquante depuis la version ${v}`);
    d = m(d);
    v = d.version as number;
  }
  return sanitize(d);
}

/** Valide et répare ce qui peut l'être (valeurs hors bornes, trous inconnus). */
export function sanitize(d: Record<string, unknown>): SaveData {
  const base = freshSave(typeof d.createdAt === 'number' ? d.createdAt : Date.now());
  const r = (d.records ?? {}) as Partial<Records>;
  if (typeof r !== 'object') throw new Error('Records corrompus');
  const ids = new Set(HOLES.map((h) => h.id));
  const best: Record<string, number> = {};
  for (const [k, v] of Object.entries(r.best ?? {})) if (ids.has(k) && Number.isInteger(v) && v >= 1 && v <= 20) best[k] = v;
  const stars: Record<string, boolean> = {};
  for (const [k, v] of Object.entries(r.stars ?? {})) if (ids.has(k) && v === true) stars[k] = true;
  const bestRound: Record<string, number> = {};
  for (const [k, v] of Object.entries(r.bestRound ?? {})) if (typeof v === 'number' && v > 0) bestRound[k] = v;
  const s = { ...base.settings, ...((d.settings ?? {}) as Partial<Settings>) };
  const vol = (x: unknown, dflt: number): number => (typeof x === 'number' && x >= 0 && x <= 1 ? x : dflt);
  const settings: Settings = {
    master: vol(s.master, 0.8),
    music: vol(s.music, 0.45),
    sfx: vol(s.sfx, 0.85),
    guide: (['long', 'court', 'aucun'] as const).includes(s.guide) ? s.guide : 'long',
    vibration: s.vibration !== false,
    quality: (['auto', 'basse', 'haute'] as const).includes(s.quality) ? s.quality : 'auto',
    calm: s.calm === true,
  };
  const names = Array.isArray(d.names) ? (d.names as unknown[]).map((n, i) => (typeof n === 'string' && n.trim() ? n.slice(0, 12) : base.names[i]!)) : base.names;
  while (names.length < 4) names.push(base.names[names.length]!);
  const num = (x: unknown): number => (typeof x === 'number' && x >= 0 ? Math.floor(x) : 0);
  return {
    version: SAVE_VERSION,
    createdAt: base.createdAt,
    updatedAt: typeof d.updatedAt === 'number' ? d.updatedAt : base.updatedAt,
    records: { best, stars, bestRound, rounds: num(r.rounds), holesInOne: num(r.holesInOne), shots: num(r.shots) },
    settings,
    names: names.slice(0, 4),
    tutorialSeen: d.tutorialSeen === true,
  };
}

export function encode(data: SaveData): string {
  const json = JSON.stringify(data);
  return JSON.stringify({ v: data.version, sum: checksum(json), data: json });
}

export function decode(text: string): SaveData {
  const env = JSON.parse(text) as { v?: number; sum?: string; data?: string };
  if (typeof env.data !== 'string' || env.sum !== checksum(env.data)) throw new Error('Somme de contrôle invalide');
  return migrate(JSON.parse(env.data) as Record<string, unknown>);
}

export interface LoadResult {
  data: SaveData;
  source: 'principale' | 'secours' | 'neuve';
}

export class SaveStore {
  constructor(private readonly kv: KV) {}

  load(): LoadResult {
    const main = this.kv.getItem(KEY);
    if (main) {
      try {
        return { data: decode(main), source: 'principale' };
      } catch {
        /* on tente la copie de secours */
      }
    }
    const bak = this.kv.getItem(BAK);
    if (bak) {
      try {
        const data = decode(bak);
        this.kv.setItem(KEY, bak);
        return { data, source: 'secours' };
      } catch {
        /* sauvegarde neuve */
      }
    }
    return { data: freshSave(), source: 'neuve' };
  }

  save(data: SaveData): void {
    data.updatedAt = Date.now();
    const text = encode(data);
    try {
      const prev = this.kv.getItem(KEY);
      if (prev) this.kv.setItem(BAK, prev);
      this.kv.setItem(KEY, text);
    } catch {
      /* quota plein : la partie continue en mémoire */
    }
  }

  wipe(): void {
    this.kv.removeItem(KEY);
    this.kv.removeItem(BAK);
  }
}

/** Une île est terminée quand chacun de ses trous a un meilleur score. */
export function worldDone(rec: Records, id: WorldId): boolean {
  return WORLDS.find((w) => w.id === id)!.holes.every((h) => rec.best[h.id] !== undefined);
}

export function worldUnlocked(rec: Records, id: WorldId): boolean {
  const i = WORLDS.findIndex((w) => w.id === id);
  return i <= 0 || worldDone(rec, WORLDS[i - 1]!.id);
}

export function starCount(rec: Records): number {
  return Object.keys(rec.stars).length;
}
