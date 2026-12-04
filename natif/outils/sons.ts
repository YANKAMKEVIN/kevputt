/**
 * Banque de sons de la version native, rendue hors ligne depuis le synthé du jeu web
 * (src/audio/audio.ts) : mêmes oscillateurs, mêmes bruits filtrés, même musique d'île.
 * L'appli native joue ces fichiers avec les lecteurs du système (SoundPool, AVAudioPlayer) :
 * aucune synthèse en direct, donc aucun coût processeur pendant la partie.
 * Le hasard du synthé (hauteur des chocs, notes qui « respirent ») est tiré d'un mulberry32
 * à graine fixe : le rendu est reproductible.
 *
 *   npm run natif:sons      # régénère natif/composeApp/src/commonMain/composeResources/files/sons/*.wav
 */
import { mkdirSync, writeFileSync } from 'node:fs';
import { OfflineAudioContext } from 'node-web-audio-api';
import { Audio, type Sfx } from '../../src/audio/audio';
import { rng } from '../../src/core/rng';
import type { WorldId } from '../../src/course/types';

const RATE = 44100;
/** La musique (sinus et triangles doux) se contente de 22 kHz : deux fois moins lourde. */
const MUSIC_RATE = 22050;
const OUT = new URL('../composeApp/src/commonMain/composeResources/files/sons/', import.meta.url);

interface Internals {
  ctx: unknown;
  master: unknown;
  sfxBus: unknown;
  musicBus: unknown;
  noise: unknown;
  mood: WorldId | null;
  nextNote: number;
  beat: number;
  schedule(): void;
}

/** Monte le graphe du jeu web (bus à gain 1 : les volumes sont appliqués à la lecture) sur un contexte hors ligne. */
function rig(seconds: number, rate: number, clock?: { now: number }): { a: Audio; i: Internals; ctx: OfflineAudioContext } {
  const ctx = new OfflineAudioContext(1, Math.ceil(seconds * rate), rate);
  const a = new Audio();
  const i = a as unknown as Internals;
  const master = ctx.createGain();
  const sfxBus = ctx.createGain();
  const musicBus = ctx.createGain();
  sfxBus.connect(master);
  musicBus.connect(master);
  master.connect(ctx.destination);
  const noise = ctx.createBuffer(1, rate, rate);
  const d = noise.getChannelData(0);
  for (let k = 0; k < rate; k++) d[k] = Math.random() * 2 - 1;
  // L'horloge du synthé : celle du contexte, ou une horloge pilotée pour programmer toute la musique d'un coup.
  const view = clock
    ? new Proxy(ctx, {
        get: (target, prop) => {
          if (prop === 'currentTime') return clock.now;
          const v = Reflect.get(target, prop, target) as unknown;
          return typeof v === 'function' ? (v as (...args: unknown[]) => unknown).bind(target) : v;
        },
      })
    : ctx;
  Object.assign(i, { ctx: view, master, sfxBus, musicBus, noise });
  return { a, i, ctx };
}

function wav(samples: Float32Array, rate: number): Buffer {
  const buf = Buffer.alloc(44 + samples.length * 2);
  buf.write('RIFF', 0);
  buf.writeUInt32LE(36 + samples.length * 2, 4);
  buf.write('WAVEfmt ', 8);
  buf.writeUInt32LE(16, 16);
  buf.writeUInt16LE(1, 20);
  buf.writeUInt16LE(1, 22);
  buf.writeUInt32LE(rate, 24);
  buf.writeUInt32LE(rate * 2, 28);
  buf.writeUInt16LE(2, 32);
  buf.writeUInt16LE(16, 34);
  buf.write('data', 36);
  buf.writeUInt32LE(samples.length * 2, 40);
  samples.forEach((v, k) => buf.writeInt16LE(Math.round(Math.max(-1, Math.min(1, v)) * 32767), 44 + k * 2));
  return buf;
}

/** Retire le silence final (seuil -66 dB) pour des fichiers courts. */
function trim(s: Float32Array): Float32Array {
  let end = s.length;
  while (end > 1 && Math.abs(s[end - 1] ?? 0) < 0.0005) end--;
  return s.slice(0, Math.min(s.length, end + Math.round(RATE * 0.01)));
}

function seeded<T>(name: string, run: () => Promise<T>): Promise<T> {
  const real = Math.random;
  const r = rng([...name].reduce((h, c) => (h * 31 + c.charCodeAt(0)) >>> 0, 7));
  Math.random = r.next;
  return run().finally(() => {
    Math.random = real;
  });
}

async function sfx(name: string, kind: Sfx, seconds: number): Promise<void> {
  await seeded(name, async () => {
    const { a, ctx } = rig(seconds, RATE);
    a.play(kind, 1);
    const out = await ctx.startRendering();
    writeFileSync(new URL(`${name}.wav`, OUT), wav(trim(out.getChannelData(0)), RATE));
  });
}

/** Nombre de mesures d'une boucle de musique (deux tours de la grille d'accords). */
const MUSIC_BARS = 8;

/** Musique d'une île : la boucle du jeu web sur 8 mesures, sans couture (la résonance finale revient au début). */
async function music(world: WorldId, bpm: number): Promise<void> {
  await seeded(`musique_${world}`, async () => {
    const spb = 60 / bpm / 2;
    const beats = MUSIC_BARS * 8;
    const loopSeconds = beats * spb;
    const tail = 3;
    const clock = { now: 0 };
    const { i, ctx } = rig(loopSeconds + tail, MUSIC_RATE, clock);
    i.mood = world;
    i.nextNote = 0;
    i.beat = 0;
    // Le synthé programme jusqu'à « maintenant + 0,4 s » : on avance l'horloge juste avant la fin de la boucle.
    clock.now = loopSeconds - 0.4 - 1e-9;
    i.schedule();
    const out = (await ctx.startRendering()).getChannelData(0);
    const loopLen = Math.round(loopSeconds * MUSIC_RATE);
    const loop = out.slice(0, loopLen);
    for (let k = loopLen; k < out.length; k++) loop[k % loopLen] = (loop[k % loopLen] ?? 0) + (out[k] ?? 0);
    writeFileSync(new URL(`musique_${world}.wav`, OUT), wav(loop, MUSIC_RATE));
  });
}

/** Variantes du choc contre un muret (le web tire la hauteur au hasard à chaque fois). */
export const WALL_VARIANTS = 3;

async function main(): Promise<void> {
  mkdirSync(OUT, { recursive: true });
  await sfx('putt', 'putt', 0.3);
  for (let k = 0; k < WALL_VARIANTS; k++) await sfx(`mur_${k}`, 'wall', 0.3);
  await sfx('champignon', 'bumper', 0.5);
  await sfx('levre', 'lip', 0.3);
  await sfx('trou', 'sink', 0.9);
  await sfx('eau', 'water', 0.8);
  await sfx('etoile', 'star', 0.6);
  await sfx('portail', 'portal', 0.7);
  await sfx('clic', 'click', 0.2);
  await sfx('bravo', 'cheer', 1.4);
  await music('verger', 92);
  await music('dunes', 84);
  await music('baie', 70);
  await music('glacier', 78);
  console.log('sons rendus dans natif/composeApp/src/commonMain/composeResources/files/sons');
}

void main();
