import type { WorldId } from '../course/types';

export type Sfx = 'putt' | 'wall' | 'bumper' | 'sink' | 'water' | 'star' | 'portal' | 'click' | 'cheer' | 'lip';

/** Gammes et tempo de la musique générée pour chaque île. */
const MOODS: Record<WorldId, { root: number; scale: number[]; bpm: number; wave: OscillatorType }> = {
  verger: { root: 60, scale: [0, 2, 4, 7, 9], bpm: 92, wave: 'triangle' },
  dunes: { root: 57, scale: [0, 1, 4, 5, 7, 8], bpm: 84, wave: 'triangle' },
  baie: { root: 55, scale: [0, 3, 5, 7, 10], bpm: 70, wave: 'sine' },
  glacier: { root: 64, scale: [0, 2, 4, 7, 11], bpm: 78, wave: 'sine' },
};

const midi = (n: number): number => 440 * Math.pow(2, (n - 69) / 12);

/**
 * Tout le son est synthétisé (aucun fichier) : bruitages courts et musique
 * douce en boucle. Le contexte audio ne démarre qu'après un geste du joueur.
 */
export class Audio {
  private ctx: AudioContext | null = null;
  private master: GainNode | null = null;
  private sfxBus: GainNode | null = null;
  private musicBus: GainNode | null = null;
  private noise: AudioBuffer | null = null;
  private musicTimer: number | null = null;
  private nextNote = 0;
  private beat = 0;
  private mood: WorldId | null = null;
  volumes = { master: 0.8, music: 0.45, sfx: 0.85 };

  unlock(): void {
    if (this.ctx) {
      if (this.ctx.state === 'suspended') void this.ctx.resume();
      return;
    }
    const AC = (globalThis as unknown as { AudioContext?: typeof AudioContext; webkitAudioContext?: typeof AudioContext }).AudioContext ?? (globalThis as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
    if (!AC) return;
    this.ctx = new AC();
    this.master = this.ctx.createGain();
    this.sfxBus = this.ctx.createGain();
    this.musicBus = this.ctx.createGain();
    this.sfxBus.connect(this.master);
    this.musicBus.connect(this.master);
    this.master.connect(this.ctx.destination);
    const len = this.ctx.sampleRate;
    this.noise = this.ctx.createBuffer(1, len, this.ctx.sampleRate);
    const d = this.noise.getChannelData(0);
    for (let i = 0; i < len; i++) d[i] = Math.random() * 2 - 1;
    this.applyVolumes();
  }

  applyVolumes(): void {
    if (!this.master) return;
    this.master.gain.value = this.volumes.master;
    this.sfxBus!.gain.value = this.volumes.sfx;
    this.musicBus!.gain.value = this.volumes.music * 0.5;
  }

  private tone(freq: number, dur: number, type: OscillatorType, gain: number, when = 0, slide = 0, bus: GainNode | null = this.sfxBus): void {
    if (!this.ctx || !bus) return;
    const t = this.ctx.currentTime + when;
    const o = this.ctx.createOscillator();
    const g = this.ctx.createGain();
    o.type = type;
    o.frequency.setValueAtTime(freq, t);
    if (slide) o.frequency.exponentialRampToValueAtTime(Math.max(30, freq * slide), t + dur);
    g.gain.setValueAtTime(0.0001, t);
    g.gain.exponentialRampToValueAtTime(gain, t + 0.008);
    g.gain.exponentialRampToValueAtTime(0.0001, t + dur);
    o.connect(g).connect(bus);
    o.start(t);
    o.stop(t + dur + 0.05);
  }

  private hiss(dur: number, gain: number, freq: number, q = 1, when = 0, sweepTo = 0): void {
    if (!this.ctx || !this.noise || !this.sfxBus) return;
    const t = this.ctx.currentTime + when;
    const s = this.ctx.createBufferSource();
    s.buffer = this.noise;
    const f = this.ctx.createBiquadFilter();
    f.type = 'bandpass';
    f.frequency.setValueAtTime(freq, t);
    if (sweepTo) f.frequency.exponentialRampToValueAtTime(sweepTo, t + dur);
    f.Q.value = q;
    const g = this.ctx.createGain();
    g.gain.setValueAtTime(0.0001, t);
    g.gain.exponentialRampToValueAtTime(gain, t + 0.01);
    g.gain.exponentialRampToValueAtTime(0.0001, t + dur);
    s.connect(f).connect(g).connect(this.sfxBus);
    s.start(t, Math.random() * 0.5);
    s.stop(t + dur + 0.05);
  }

  play(kind: Sfx, intensity = 1): void {
    if (!this.ctx) return;
    const k = Math.max(0.15, Math.min(1, intensity));
    switch (kind) {
      case 'putt':
        this.hiss(0.05, 0.5 * k, 2500, 2);
        this.tone(900, 0.06, 'square', 0.12 * k, 0, 0.5);
        break;
      case 'wall':
        this.tone(220 + Math.random() * 40, 0.09, 'triangle', 0.35 * k, 0, 0.6);
        this.hiss(0.04, 0.2 * k, 1200, 3);
        break;
      case 'bumper':
        this.tone(320, 0.22, 'sine', 0.4, 0, 2.2);
        this.tone(480, 0.16, 'triangle', 0.15, 0.02, 1.6);
        break;
      case 'lip':
        this.tone(700, 0.08, 'triangle', 0.12, 0, 0.8);
        break;
      case 'sink':
        this.tone(160, 0.18, 'sine', 0.5, 0, 0.5);
        [72, 76, 79, 84].forEach((n, i) => this.tone(midi(n), 0.35, 'triangle', 0.16, 0.12 + i * 0.07));
        break;
      case 'water':
        this.hiss(0.5, 0.5, 900, 0.8, 0, 300);
        this.tone(300, 0.25, 'sine', 0.2, 0, 0.4);
        break;
      case 'star':
        [84, 88, 91, 96].forEach((n, i) => this.tone(midi(n), 0.25, 'sine', 0.14, i * 0.05));
        break;
      case 'portal':
        this.tone(200, 0.4, 'sine', 0.25, 0, 4);
        this.hiss(0.4, 0.2, 400, 4, 0, 3000);
        break;
      case 'click':
        this.tone(660, 0.05, 'triangle', 0.12);
        break;
      case 'cheer':
        for (let i = 0; i < 14; i++) this.hiss(0.08, 0.25, 1800 + Math.random() * 1500, 2, i * 0.06 + Math.random() * 0.03);
        [72, 76, 79, 84, 88].forEach((n, i) => this.tone(midi(n), 0.5, 'triangle', 0.14, 0.1 + i * 0.09));
        break;
    }
  }

  /** Musique d'ambiance générée : arpèges doux sur une gamme propre à l'île. */
  music(world: WorldId | null): void {
    if (this.mood === world) return;
    this.mood = world;
    if (this.musicTimer !== null) {
      clearInterval(this.musicTimer);
      this.musicTimer = null;
    }
    if (!world || !this.ctx) return;
    this.nextNote = this.ctx.currentTime + 0.2;
    this.beat = 0;
    this.musicTimer = setInterval(() => this.schedule(), 120) as unknown as number;
  }

  private schedule(): void {
    if (!this.ctx || !this.mood) return;
    const m = MOODS[this.mood];
    const spb = 60 / m.bpm / 2;
    while (this.nextNote < this.ctx.currentTime + 0.4) {
      const when = this.nextNote - this.ctx.currentTime;
      const bar = Math.floor(this.beat / 8) % 4;
      const chord = [0, 3, 4, 2][bar]!;
      const pos = this.beat % 8;
      // Basse ronde au premier temps.
      if (pos === 0) this.tone(midi(m.root - 24 + m.scale[chord % m.scale.length]!), spb * 7, 'sine', 0.22, when, 0, this.musicBus);
      // Arpège pincé, une note sur deux qui « respire ».
      const pattern = [0, 2, 1, 3, 2, 4, 1, 2];
      if (pos !== 7 && (pos % 2 === 0 || Math.random() < 0.55)) {
        const deg = (chord + pattern[pos]!) % m.scale.length;
        const oct = Math.floor((chord + pattern[pos]!) / m.scale.length) * 12;
        this.tone(midi(m.root + m.scale[deg]! + oct), spb * 1.6, m.wave, 0.07, when, 0, this.musicBus);
      }
      this.nextNote += spb;
      this.beat++;
    }
  }

  vibrate(ms: number | number[], enabled: boolean): void {
    if (enabled && typeof navigator !== 'undefined' && 'vibrate' in navigator) navigator.vibrate(ms);
  }
}
