/**
 * Fixtures de conformité : le jeu web (TypeScript) est la référence exécutable.
 * Ce script en tire des cas figés (géométrie des 18 trous, coups simulés, caddie, partie complète,
 * sauvegarde) que la version native Kotlin doit reproduire à l'identique, au bit près.
 * Le test Vitest `tests/fixtures.test.ts` vérifie que les fichiers commités sont à jour :
 * toute évolution du jeu web casse la CI tant que les fixtures (et la version native) ne suivent pas.
 *
 *   npm run natif:fixtures      # régénère natif/spec/*.json
 */
import { HOLES, WORLDS } from '../../src/course/course';
import { hashString, rng } from '../../src/core/rng';
import type { Vec } from '../../src/core/vec';
import { compileHole, isPlayable, zoneAt, type CompiledHole } from '../../src/physics/compile';
import { previewPath, restingBall, simulateShot, type BallState, type SimEvent } from '../../src/physics/sim';
import { buildFlowField, flowDist } from '../../src/bot/flowfield';
import { Caddie } from '../../src/bot/caddie';
import { advance, currentCard, currentHole, ranking, shoot, startRound, tick, totals, PLAYER_COLORS } from '../../src/game/round';
import { recordHole, recordRound } from '../../src/game/progress';
import { checksum, decode, encode, freshSave, migrate, SaveStore, memoryStorage, type SaveData } from '../../src/save/save';

type Json = unknown;

/** Empreinte FNV-1a d'une suite de nombres (grilles trop grosses pour être écrites en clair), au millième. */
function digest(values: ArrayLike<number>): string {
  return checksum(Array.from(values, (v) => (Number.isFinite(v) ? String(Math.round(v * 1000)) : 'x')).join(','));
}

const pts = (p: readonly Vec[]) => p.map((q) => [q.x, q.y]);
const pt = (q: Vec) => [q.x, q.y];

function ball(b: BallState): Json {
  return { pos: pt(b.pos), vel: pt(b.vel), t: b.t, shotT: b.shotT, status: b.status, starTaken: b.starTaken, portalCooldown: b.portalCooldown };
}

function events(ev: SimEvent[]): Json {
  return ev.map((e) => {
    switch (e.kind) {
      case 'wall':
        return ['wall', e.force, ...pt(e.at)];
      case 'portal':
        return ['portal', ...pt(e.from), ...pt(e.to)];
      default:
        return [e.kind, ...pt(e.at)];
    }
  });
}

/** Géométrie des trous : polygones construits, zones triées, grilles de la simulation. */
function geometry(): Json {
  return {
    hashes: ['verger-1', 'baie-12', 'glacier-18', 'é', ''].map((s) => [s, hashString(s)]),
    worlds: WORLDS.map((w) => ({ id: w.id, name: w.name, holes: w.holes.map((h) => h.id) })),
    holes: HOLES.map((def) => {
      const h = compileHole(def);
      const probes: Json[] = [];
      const r = rng(def.seed);
      for (let i = 0; i < 200; i++) {
        const p = { x: r.next() * def.size.w, y: r.next() * def.size.h };
        probes.push([p.x, p.y, zoneAt(h, p)?.kind ?? null, isPlayable(h, p)]);
      }
      return {
        id: def.id,
        num: def.num,
        name: def.name,
        tip: def.tip,
        par: def.par,
        size: [def.size.w, def.size.h],
        seed: def.seed,
        tee: pt(def.tee),
        cup: pt(def.cup),
        star: pt(def.star),
        green: pts(def.green),
        blocks: def.blocks.map(pts),
        zones: h.zones.map((z) => ({ kind: z.kind, poly: pts(z.poly), dir: z.dir ? pt(z.dir) : null, strength: z.strength ?? null })),
        bumpers: def.bumpers.map((b) => [b.c.x, b.c.y, b.r]),
        spinners: def.spinners.map((s) => [s.c.x, s.c.y, s.len, s.arms, s.speed, s.phase, s.half]),
        sliders: def.sliders.map((s) => ({ poly: pts(s.poly), amp: pt(s.amp), period: s.period, phase: s.phase })),
        portals: def.portals.map((p) => [p.a.x, p.a.y, p.b.x, p.b.y, p.r]),
        segs: h.segs.length,
        grid: [h.cols, h.rows, digest(h.segGrid.map((c) => checksumNum(c.join('.'))))],
        zoneGrid: [h.zoneCols, h.zoneRows, digest(h.zoneGrid)],
        probes,
      };
    }),
  };
}

function checksumNum(s: string): number {
  return parseInt(checksum(s), 36);
}

/** Coups simulés : depuis le départ et d'ailleurs, à des instants variés (moulins, portes). */
function shots(h: CompiledHole, r: ReturnType<typeof rng>, n: number): Json[] {
  const def = h.def;
  const out: Json[] = [];
  for (let i = 0; i < n; i++) {
    let start = def.tee;
    if (i % 3 === 2) {
      for (let k = 0; k < 50; k++) {
        const p = { x: r.next() * def.size.w, y: r.next() * def.size.h };
        if (isPlayable(h, p) && zoneAt(h, p)?.kind !== 'water') {
          start = p;
          break;
        }
      }
    }
    const t = i % 4 === 0 ? 0 : r.next() * 30;
    const b = restingBall(start, t, i % 5 === 4);
    const angle = r.next() * Math.PI * 2 - Math.PI;
    const power = 0.04 + r.next() * 0.96;
    const res = simulateShot(h, b, angle, power, 24);
    out.push({ start: pt(start), t, starTaken: b.starTaken, angle, power, final: ball(res.final), path: pts(res.path), events: events(res.events) });
  }
  return out;
}

function physics(): Json {
  return HOLES.map((def) => {
    const h = compileHole(def);
    const r = rng(def.seed ^ 0x2468);
    const preview = [0.2, 0.5, 0.9].map((power, i) => {
      const angle = -Math.PI / 2 + (i - 1) * 0.3;
      return { angle, power, long: pts(previewPath(h, restingBall(def.tee, 3.5), angle, power, 1.1)), court: pts(previewPath(h, restingBall(def.tee), angle, power, 0.3)) };
    });
    return { id: def.id, shots: shots(h, r, 36), preview };
  });
}

/** Caddie : carte des distances et partie « parfaite » de chaque trou (effort 0,5, comme les tests web). */
function caddie(): Json {
  return HOLES.map((def) => {
    const h = compileHole(def);
    const f = buildFlowField(h);
    const c = new Caddie(h);
    const r = rng(def.seed ^ 0x1357);
    const samples: Json[] = [];
    for (let i = 0; i < 60; i++) {
      const p = { x: r.next() * (def.size.w + 40) - 20, y: r.next() * (def.size.h + 40) - 20 };
      samples.push([p.x, p.y, flowDist(f, p)]);
    }
    const plays: Json[] = [];
    let b = restingBall(def.tee);
    let strokes = 0;
    while (strokes < 10) {
      const p = c.plan(b, 0.5);
      strokes++;
      plays.push({ angle: p.angle, power: p.power, score: p.score, final: ball(p.result.final) });
      const fb = p.result.final;
      if (fb.status === 'sunk') break;
      if (fb.status === 'water') strokes++;
      b = restingBall(fb.status === 'water' ? b.pos : fb.pos, fb.t, fb.starTaken);
    }
    return { id: def.id, field: [f.cols, f.rows, digest(f.d)], samples, plays, strokes };
  });
}

/**
 * Une partie complète de l'île du Verger à deux joueurs, coups choisis par le caddie (effort 0,3)
 * puis légèrement faussés, jouée à pas d'images irréguliers : cartes, carnet et classement.
 */
function round(): Json {
  const st = startRound({
    mode: 'ile',
    holeIds: WORLDS[0]!.holes.map((h) => h.id),
    players: [
      { name: 'Kev', color: PLAYER_COLORS[0]! },
      { name: 'Zoé', color: PLAYER_COLORS[1]! },
    ],
  });
  const rec = freshSave(1_700_000_000_000).records;
  const r = rng(77);
  const log: Json[] = [];
  const caddies = new Map<string, Caddie>();
  for (let guard = 0; guard < 400 && st.phase !== 'over'; guard++) {
    if (st.phase === 'aim') {
      const def = currentHole(st);
      let c = caddies.get(def.id);
      if (!c) {
        c = new Caddie(compileHole(def));
        caddies.set(def.id, c);
      }
      const plan = c.plan({ ...st.ball, t: st.holeT }, 0.3);
      const angle = plan.angle + (r.next() - 0.5) * 0.06;
      const power = Math.min(1, plan.power * (1 + (r.next() - 0.5) * 0.1));
      shoot(st, angle, power);
      log.push({ shot: [st.holeIndex, st.playerIndex, angle, power] });
    }
    while (st.phase === 'rolling') {
      const dt = [1 / 60, 1 / 30, 0.05, 1 / 120][Math.floor(r.next() * 4)]!;
      const res = tick(st, dt);
      if (res.settled) log.push({ settled: res.settled, ball: pt(st.ball.pos), holeT: st.holeT, card: { ...currentCard(st) }, events: res.events.length });
    }
    if (st.phase === 'holed') {
      const out = recordHole(rec, currentHole(st).id, currentCard(st));
      const a = advance(st);
      log.push({ outcome: out, advance: a });
    }
  }
  const record = recordRound(rec, st);
  return { log, cards: st.cards, totals: totals(st), ranking: ranking(st), records: rec, record };
}

/** Sauvegarde : enveloppes, migrations et nettoyage, octet pour octet. */
function save(): Json {
  const fresh = freshSave(1_764_500_000_000);
  const played: SaveData = {
    ...freshSave(1_764_400_000_000),
    updatedAt: 1_764_500_123_456,
    records: {
      best: { 'verger-3': 2, 'verger-1': 1, 'dunes-7': 4 },
      stars: { 'verger-1': true, 'baie-13': true },
      bestRound: { verger: 14, grand: 61 },
      rounds: 7,
      holesInOne: 1,
      shots: 213,
    },
    settings: { master: 0.35, music: 0, sfx: 1, guide: 'court', vibration: false, quality: 'basse', calm: true },
    names: ['Kévin', 'Zoé "Z"', 'Joueur 3', 'Ana\\Lu'],
    tutorialSeen: true,
  };
  const raws: Record<string, Json> = {
    v1: { version: 1, createdAt: 1_600_000_000_000, updatedAt: 1_600_000_100_000, records: { best: { 'verger-2': 3 }, stars: {}, bestRound: {}, rounds: 2, holesInOne: 0 }, settings: { master: 0.5, music: 0.2, sfx: 0.9, guide: false, vibration: true, quality: 'auto', calm: false }, names: ['Kev'], tutorialSeen: true },
    v1GuideOui: { version: 1, createdAt: 1_600_000_000_000, updatedAt: 1, records: {}, settings: { guide: true }, names: [] },
    sansVersion: { createdAt: 1_600_000_000_000, updatedAt: 1_600_000_000_001, settings: { guide: 'court' } },
    abime: {
      version: 2,
      createdAt: 1_650_000_000_000,
      updatedAt: 'hier',
      records: { best: { 'verger-1': 0, 'verger-2': 2.5, 'verger-3': 21, 'verger-4': 3, 'lune-1': 2, 'dunes-6': '4' }, stars: { 'verger-1': 'oui', 'verger-2': true, 'mars-1': true }, bestRound: { grand: -3, verger: 12, dunes: 'x' }, rounds: -4, holesInOne: 2.7, shots: '12' },
      settings: { master: 1.5, music: -0.1, sfx: '0.5', guide: 'moyen', vibration: 0, quality: 'ultra', calm: 'oui' },
      names: ['   ', 'Un nom beaucoup trop long', 42, 'Lu', 'En trop'],
      tutorialSeen: 'oui',
    },
    vide: { version: 2, createdAt: 1_650_000_000_000, updatedAt: 1_650_000_000_000 },
    nomsCourts: { version: 2, createdAt: 1_650_000_000_000, updatedAt: 1_650_000_000_000, names: ['A'], records: [] },
  };
  const sanitized: Record<string, Json> = {};
  for (const [k, v] of Object.entries(raws)) sanitized[k] = JSON.stringify(migrate(structuredClone(v) as Record<string, unknown>));
  const refused: Json[] = [
    { case: 'plus récente', text: encodeRaw({ version: 3, createdAt: 1 }) },
    { case: 'records illisibles', text: encodeRaw({ version: 2, createdAt: 1, records: 5 }) },
    { case: 'somme fausse', text: encode(fresh).replace('"sum":"', '"sum":"0') },
    { case: 'pas du JSON', text: '{"v":2,' },
  ].map((c) => {
    let ok = true;
    try {
      decode(c.text as string);
    } catch {
      ok = false;
    }
    return { ...c, ok };
  });
  // Copie de secours : la principale abîmée est remplacée.
  const kv = memoryStorage();
  const store = new SaveStore(kv);
  kv.setItem('kevputt.save.bak', encode(played));
  kv.setItem('kevputt.save', 'abîmé');
  const restored = store.load();
  return {
    checksums: ['', 'a', 'kevputt', 'é😀', JSON.stringify(fresh)].map((s) => [s, checksum(s)]),
    fresh: { data: JSON.stringify(fresh), envelope: encode(fresh) },
    played: { data: JSON.stringify(played), envelope: encode(played) },
    raws,
    sanitized,
    refused,
    backup: { source: restored.source, main: kv.getItem('kevputt.save') },
  };
}

function encodeRaw(d: Record<string, unknown>): string {
  const json = JSON.stringify(d);
  return JSON.stringify({ v: d.version, sum: checksum(json), data: json });
}

export function buildFixtures(): Record<string, Json> {
  return { geometrie: geometry(), physique: physics(), caddie: caddie(), partie: round(), sauvegarde: save() };
}

/** JSON compact, une entrée de premier niveau par ligne (diffs lisibles). */
export function serialize(data: Json): string {
  if (Array.isArray(data)) return `[\n${data.map((d) => JSON.stringify(d)).join(',\n')}\n]\n`;
  if (data && typeof data === 'object') {
    const entries = Object.entries(data as Record<string, Json>).map(([k, v]) => `${JSON.stringify(k)}: ${JSON.stringify(v)}`);
    return `{\n${entries.join(',\n')}\n}\n`;
  }
  return `${JSON.stringify(data)}\n`;
}
