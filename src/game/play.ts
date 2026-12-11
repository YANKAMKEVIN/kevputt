import { Caddie } from '../bot/caddie';
import { holeById } from '../course/course';
import { carteCote } from '../render/cortege';
import { dist, type Vec } from '../core/vec';
import { AimController, type AimInput } from '../input/aim';
import { previewPath } from '../physics/sim';
import type { SimEvent } from '../physics/sim';
import { Scene, type AimView } from '../render/scene';
import { decay, focusPoint, pushTrail, shakeOffset, sinkKick, suspense, timeScale, zoomFor } from '../render/director';
import { frTypo, h } from '../ui/dom';
import type { App } from './app';
import { HAND_PATH, needsGuide } from './guide';
import { holeLine, holeNext, holeTitle } from './praise';
import { recordHole } from './progress';
import { flyStar } from '../ui/starflight';
import { showStamp, stampFor, STAMP_WAIT_S } from '../ui/stamp';
import { advance, compiledHole, currentCard, currentHole, shoot, startRound, tick, type RoundConfig, type RoundState } from './round';

/** Écran de jeu : boucle, HUD, bannières, fin de trou. */
export class PlayScreen {
  readonly root: HTMLElement;
  readonly state: RoundState;
  private scene: Scene;
  private aim: AimController;
  private canvas: HTMLCanvasElement;
  private hud: HTMLElement;
  private layer: HTMLElement;
  private raf = 0;
  private last = 0;
  private sink = 0;
  private bumperHits: number[] = [];
  private previewKey = '';
  private preview: Vec[] = [];
  private paused = false;
  private closePause: (() => void) | null = null;
  private holeEndShown = false;
  /** Tampon du coup (BIRDIE…) posé sur le trou, et l'attente avant la carte de fin. */
  private stamp: HTMLElement | null = null;
  private endWait = 0;
  private intro = 0;
  /** Accélération du temps (tests automatisés). */
  speed = 1;
  private caddies = new Map<string, Caddie>();
  private frames = 0;
  private fpsT = 0;
  fps = 60;
  private disposed = false;
  /** Premier coup guidé : voile, main fantôme et consigne. */
  private coach: HTMLElement | null = null;
  private coachKey = '';
  /** Réalisation : suspense lissé, coup de zoom, secousse, traîne. */
  private sus = 0;
  private punch = 0;
  private shakeAmp = 0;
  private clock = 0;
  private trail: Vec[] = [];
  /** L'étoile cueillie vole vers le bandeau : il ne s'allume qu'à son arrivée. */
  private starFlying = false;
  /** Suspense le plus fort du trou en cours (diagnostic des tests). */
  maxSuspense = 0;
  private readonly reduced = typeof matchMedia === 'function' && matchMedia('(prefers-reduced-motion: reduce)').matches;

  constructor(
    private readonly app: App,
    config: RoundConfig,
  ) {
    this.state = startRound(config);
    this.canvas = h('canvas', { class: 'game', testid: 'game-canvas' });
    this.hud = h('div', { class: 'hud', testid: 'hud' });
    this.layer = h('div', { class: 'layer ui' });
    this.root = h('div', { class: 'layer' }, this.canvas, this.hud, this.layer);
    this.scene = new Scene(this.canvas);
    this.scene.maxDpr = app.save.settings.quality === 'basse' ? 1 : app.save.settings.quality === 'haute' ? 2.5 : 2;
    this.scene.reduit = this.reduced;
    this.aim = new AimController(this.canvas);
    this.aim.onShoot = (a) => this.shoot(a);
    this.aim.onAimStart = () => this.app.audio.unlock();
  }

  mount(): void {
    window.addEventListener('resize', this.onResize);
    this.onResize();
    this.beginHole();
    this.last = performance.now();
    this.raf = requestAnimationFrame(this.frame);
  }

  dispose(): void {
    this.disposed = true;
    cancelAnimationFrame(this.raf);
    window.removeEventListener('resize', this.onResize);
    this.aim.dispose();
  }

  private onResize = (): void => {
    this.scene.resize(window.innerWidth, window.innerHeight, window.devicePixelRatio || 1);
    this.scene.cam.follow(this.state.ball.pos, true);
  };

  private beginHole(): void {
    const def = currentHole(this.state);
    this.scene.setHole(compiledHole(def));
    const ids = this.state.config.holeIds;
    const i = this.state.holeIndex;
    this.scene.setVoisins(
      ([-1, 1, 2] as const).filter((r) => ids[i + r] !== undefined).map((rang) => ({ def: holeById(ids[i + rang]!), rang })),
    );
    this.scene.cam.overview = false;
    this.sink = 0;
    this.endWait = 0;
    this.stamp?.remove();
    this.stamp = null;
    this.holeEndShown = false;
    this.trail = [];
    this.sus = 0;
    this.maxSuspense = 0;
    this.bumperHits = def.bumpers.map(() => 9);
    this.app.audio.music(def.world);
    document.body.style.background = this.scene.pal.skyTop;
    // Survol : on part du trou, on redescend vers le départ.
    this.scene.cam.follow(def.cup, true);
    this.scene.cam.follow(this.state.ball.pos);
    this.aim.pointKeyAimAt(Math.atan2(def.cup.y - def.tee.y, def.cup.x - def.tee.x));
    this.renderHud();
    this.showBanner();
    this.intro = this.app.save.settings.calm ? 0.2 : 1.1;
  }

  private showBanner(): void {
    const def = currentHole(this.state);
    const st = this.state;
    const multi = st.config.players.length > 1;
    const player = st.config.players[st.playerIndex]!;
    const b = h(
      'div',
      { class: 'banner', testid: 'banner' },
      h(
        'div',
        { class: 'card' },
        h('div', { class: 'meta' }, `Trou ${def.num} · Par ${def.par}`),
        h('h2', {}, def.name),
        multi ? h('div', { class: 'player-chip', style: 'margin-top:6px' }, h('span', { class: 'dot', style: `background:${player.color}` }), `Au tour de ${player.name}`) : null,
        h('p', {}, def.tip),
      ),
    );
    this.layer.append(b);
    this.placeBanner(b);
    // Disparaît tout seul, ou dès que le joueur pose le doigt pour viser.
    const hide = (): void => {
      b.classList.add('gone');
      setTimeout(() => b.remove(), 300);
      this.canvas.removeEventListener('pointerdown', hide);
    };
    this.canvas.addEventListener('pointerdown', hide);
    setTimeout(hide, this.app.save.settings.calm ? 1600 : 3200);
  }

  /** Diagnostic des tests : îles du cortège affichées et bornes du green. */
  cortege(): { rangs: number[]; ileX0: number; ileX1: number } {
    const b = this.scene.ileBornes();
    return { rangs: this.scene.places.map((p) => p.rang), ileX0: b.x0, ileX1: b.x1 };
  }

  /** En paysage, la carte du trou se range dans le côté gauche pour ne plus cacher le drapeau. */
  private placeBanner(b: HTMLElement): void {
    const cam = this.scene.cam;
    const cote = cam.viewW >= cam.viewH * 1.15 ? carteCote(this.scene.ileBornes().x0, cam.topPad) : null;
    b.classList.toggle('cote', !!cote);
    if (cote) Object.assign(b.style, { left: `${cote.left}px`, top: `${cote.top}px`, width: `${cote.width}px` });
  }

  private renderHud(): void {
    const st = this.state;
    const def = currentHole(st);
    const card = currentCard(st);
    const p = st.config.players[st.playerIndex]!;
    const multi = st.config.players.length > 1;
    const got = (card.star || st.ball.starTaken) && !this.starFlying;
    this.hud.replaceChildren(
      h('button', { class: 'btn icon', 'aria-label': 'Pause', testid: 'pause', onclick: () => this.pause() }, 'Ⅱ'),
      h(
        'div',
        { class: 'hud-main' },
        h('div', { class: 'hud-num' }, String(def.num)),
        h(
          'div',
          { class: 'hud-name' },
          h('b', {}, def.name),
          multi ? h('span', { class: 'player-chip' }, h('span', { class: 'dot', style: `background:${p.color}` }), p.name) : h('span', {}, `Par ${def.par} · trou ${st.holeIndex + 1}/${st.config.holeIds.length}`),
        ),
        h('div', { class: `hud-star${got ? ' on' : ''}`, title: 'Étoile du trou', testid: 'hud-star' }, got ? '★' : '☆'),
        h('div', { class: 'hud-strokes', testid: 'strokes' }, String(card.strokes), h('small', {}, 'coups')),
      ),
      h('button', { class: 'btn icon', 'aria-label': 'Vue d’ensemble', testid: 'overview', onclick: () => this.toggleOverview() }, '◎'),
    );
  }

  private toggleOverview(): void {
    this.scene.cam.overview = !this.scene.cam.overview;
    this.app.audio.play('click');
  }

  private shoot(a: AimInput): void {
    if (this.paused || this.state.phase !== 'aim') return;
    if (shoot(this.state, a.angle, a.power)) {
      this.app.audio.play('putt', 0.4 + a.power * 0.6);
      this.app.audio.vibrate(12, this.app.save.settings.vibration);
      this.scene.cam.overview = false;
      this.renderHud();
      // Le premier coup est joué : le guidage a rempli son rôle, il ne reviendra plus.
      if (!this.app.save.tutorialSeen) {
        this.app.save.tutorialSeen = true;
        this.app.persist();
      }
    }
  }

  /** Montre le geste du premier coup tant que le joueur n'a pas le doigt posé ; suit la balle à l'écran. */
  private updateCoach(): void {
    const st = this.state;
    const want = !this.paused && this.aim.enabled && !this.aim.dragging && !this.aim.aim && needsGuide(this.app.save.tutorialSeen, st);
    if (!want) {
      this.coach?.classList.remove('on');
      return;
    }
    if (!this.coach) {
      const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
      svg.setAttribute('viewBox', '0 0 64 64');
      svg.setAttribute('class', 'coach-hand');
      svg.setAttribute('aria-hidden', 'true');
      svg.dataset.testid = 'main-guide';
      const path = document.createElementNS('http://www.w3.org/2000/svg', 'path');
      path.setAttribute('d', HAND_PATH);
      svg.append(path);
      this.coach = h('div', { class: 'coach', testid: 'coach' }, h('div', { class: 'coach-veil' }), svg, h('div', { class: 'coach-note' }, 'Tire en arrière, puis lâche'));
      this.layer.prepend(this.coach);
    }
    const def = currentHole(st);
    const b = this.scene.cam.toScreen(st.ball.pos);
    const c = this.scene.cam.toScreen(def.cup);
    const d = Math.hypot(b.x - c.x, b.y - c.y) || 1;
    const key = `${Math.round(b.x)},${Math.round(b.y)},${Math.round(c.x)},${Math.round(c.y)}`;
    if (key !== this.coachKey) {
      this.coachKey = key;
      const s = this.coach.style;
      s.setProperty('--bx', `${Math.round(b.x)}px`);
      s.setProperty('--by', `${Math.round(b.y)}px`);
      s.setProperty('--cx', `${Math.round(c.x)}px`);
      s.setProperty('--cy', `${Math.round(c.y)}px`);
      // La main part de la balle et recule à l'opposé du trou.
      s.setProperty('--dx', `${Math.round(((b.x - c.x) / d) * 96)}px`);
      s.setProperty('--dy', `${Math.round(((b.y - c.y) / d) * 96)}px`);
    }
    this.coach.classList.add('on');
  }

  /** Coup joué par le caddie (tests et démonstration). */
  botShot(): AimInput | null {
    if (this.state.phase !== 'aim') return null;
    const def = currentHole(this.state);
    let c = this.caddies.get(def.id);
    if (!c) {
      c = new Caddie(compiledHole(def));
      this.caddies.set(def.id, c);
    }
    const plan = c.plan({ ...this.state.ball, t: this.state.holeT }, 0.6);
    return { angle: plan.angle, power: plan.power };
  }

  private frame = (now: number): void => {
    if (this.disposed) return;
    const rawDt = Math.min(0.05, (now - this.last) / 1000);
    this.last = now;
    this.frames++;
    this.fpsT += rawDt;
    if (this.fpsT > 1) {
      this.fps = this.frames / this.fpsT;
      this.frames = 0;
      this.fpsT = 0;
    }
    if (!this.paused) {
      this.direct(rawDt);
      this.update(rawDt * this.speed * timeScale(this.sus, this.reduced));
    }
    this.draw();
    this.raf = requestAnimationFrame(this.frame);
  };

  private update(dt: number): void {
    const st = this.state;
    if (this.intro > 0) this.intro -= dt;
    this.aim.setEnabled(st.phase === 'aim' && !this.paused && this.intro <= 0.5);
    this.aim.update(dt, false);
    const res = tick(st, dt);
    for (const e of res.events) this.onEvent(e);
    this.bumperHits = this.bumperHits.map((x) => x + dt);
    if (res.settled === 'water') this.toast('À l’eau ! +1 coup');
    if (res.settled === 'pickedUp') this.toast('Balle ramassée');
    if (res.settled) this.renderHud();
    if (st.phase === 'holed') {
      this.sink = Math.min(1, this.sink + dt * 2.2);
      this.endWait += dt;
      // La carte attend que le tampon ait claqué sur le trou avant d'arriver.
      if (this.sink >= 1 && this.endWait >= (this.stamp ? STAMP_WAIT_S : 0) && !this.holeEndShown) {
        this.holeEndShown = true;
        this.holeEnd();
      }
    }
    if (this.intro <= 0.5 || st.phase !== 'aim') this.scene.cam.follow(focusPoint(st.ball.pos, currentHole(st).cup, this.sus));
    this.scene.cam.update(dt / Math.max(1, this.speed) / timeScale(this.sus, this.reduced));
    this.scene.fx.update(dt);
    this.updateCoach();
  }

  /** Réalisation en temps réel (indépendante du ralenti) : suspense, zoom, secousse, traîne. */
  private direct(rawDt: number): void {
    const st = this.state;
    const cup = currentHole(st).cup;
    const target = suspense(st.ball.pos, st.ball.vel, cup, st.phase === 'rolling');
    // Monte vite, retombe en douceur.
    const k = 1 - Math.exp(-rawDt * (target > this.sus ? 10 : 4));
    this.sus += (target - this.sus) * k;
    if (this.sus < 0.003) this.sus = 0;
    this.maxSuspense = Math.max(this.maxSuspense, this.sus);
    this.punch = decay(this.punch, rawDt);
    this.shakeAmp = decay(this.shakeAmp, rawDt, 11);
    this.clock += rawDt;
    const cam = this.scene.cam;
    cam.zoom = zoomFor(this.sus, this.punch, this.reduced);
    cam.shake = this.reduced ? { x: 0, y: 0 } : shakeOffset(this.clock, this.shakeAmp);
    const sp = Math.hypot(st.ball.vel.x, st.ball.vel.y);
    this.trail = st.phase === 'rolling' ? pushTrail(this.trail, st.ball.pos, sp) : [];
  }

  /** État de la réalisation (tests de bout en bout). */
  director(): { suspense: number; maxSuspense: number; zoom: number; trail: number; punch: number } {
    return { suspense: this.sus, maxSuspense: this.maxSuspense, zoom: this.scene.cam.zoom, trail: this.trail.length, punch: this.punch };
  }

  private onEvent(e: SimEvent): void {
    const a = this.app.audio;
    const fx = this.scene.fx;
    switch (e.kind) {
      case 'wall':
        a.play('wall', e.force);
        if (e.force > 0.3) fx.burst(e.at, '#fff8ec', 5, 50 * e.force);
        break;
      case 'bumper': {
        a.play('bumper');
        fx.ring(e.at, this.scene.pal.bumperTop, 22);
        const i = currentHole(this.state).bumpers.findIndex((b) => dist(b.c, e.at) < 1);
        if (i >= 0) this.bumperHits[i] = 0;
        a.vibrate(15, this.app.save.settings.vibration);
        this.shakeAmp = Math.max(this.shakeAmp, 3);
        break;
      }
      case 'portal':
        a.play('portal');
        fx.ring(e.from, '#9fe8ff', 20);
        fx.ring(e.to, '#9fe8ff', 20);
        break;
      case 'star': {
        a.play('star');
        fx.stars(e.at);
        a.vibrate(10, this.app.save.settings.vibration);
        const r = this.canvas.getBoundingClientRect();
        const p = this.scene.cam.toScreen(e.at);
        const land = (): void => {
          this.starFlying = false;
          if (this.disposed) return;
          this.renderHud();
          this.hud.querySelector('.hud-star')?.classList.add('land');
          a.play('star');
        };
        this.starFlying = !this.reduced && flyStar(this.layer, { x: r.x + p.x, y: r.y + p.y }, this.hud.querySelector('.hud-star'), land);
        if (!this.starFlying) land();
        else this.renderHud();
        break;
      }
      case 'sink': {
        a.play('sink');
        const kick = sinkKick(currentCard(this.state).strokes, currentHole(this.state).par);
        this.punch = Math.max(this.punch, kick.punch);
        this.shakeAmp = Math.max(this.shakeAmp, kick.shake);
        a.vibrate(kick.vibe, this.app.save.settings.vibration);
        fx.ring(e.at, '#fff8ec', 26);
        fx.ring(e.at, '#f2b544', 40);
        fx.confetti(e.at, ['#e5604f', '#f2b544', '#6fa94f', '#8fd3ff', '#fff8ec'], currentCard(this.state).strokes === 1 ? 90 : 36);
        this.slamStamp(e.at);
        break;
      }
      case 'water':
        a.play('water');
        fx.splash(e.at);
        break;
      case 'lip':
        a.play('lip');
        break;
    }
  }

  private draw(): void {
    const st = this.state;
    const aimIn = this.aim.aim;
    let aim: AimView | null = null;
    if (aimIn && st.phase === 'aim') {
      const guide = this.app.save.settings.guide;
      if (guide !== 'aucun') {
        const key = `${aimIn.angle.toFixed(3)}:${aimIn.power.toFixed(3)}:${guide}`;
        if (key !== this.previewKey) {
          this.previewKey = key;
          this.preview = previewPath(compiledHole(currentHole(st)), { ...st.ball, t: st.holeT }, aimIn.angle, aimIn.power, guide === 'long' ? 1.1 : 0.3);
        }
      } else this.preview = [];
      aim = { angle: aimIn.angle, power: aimIn.power, preview: this.preview };
    }
    this.scene.draw({
      t: st.holeT,
      ball: st.ball.pos,
      sink: this.sink,
      starTaken: st.ball.starTaken || currentCard(st).star,
      aim,
      bumperHits: this.bumperHits,
      ballColor: st.config.players[st.playerIndex]!.color,
      hideBall: false,
    });
  }

  /** Le nom du golf claque sur le trou, puis monte se poser au-dessus de la carte de fin. */
  private slamStamp(at: Vec): void {
    const card = currentCard(this.state);
    const s = stampFor(card.strokes, currentHole(this.state).par, card.pickedUp);
    if (!s) return;
    const r = this.canvas.getBoundingClientRect();
    const lr = this.layer.getBoundingClientRect();
    const p = this.scene.cam.toScreen(at);
    this.stamp?.remove();
    this.stamp = showStamp(this.layer, s, { x: r.x - lr.x + p.x, y: r.y - lr.y + p.y }, this.reduced);
  }

  private toast(text: string): void {
    const t = h('div', { class: 'toast', testid: 'toast' }, text);
    this.layer.append(t);
    setTimeout(() => t.remove(), 1600);
  }

  private holeEnd(): void {
    const st = this.state;
    const def = currentHole(st);
    const card = currentCard(st);
    const out = recordHole(this.app.save.records, def.id, card);
    this.app.persist();
    if (out.holeInOne) this.app.audio.play('cheer');
    const next = (): void => {
      overlay.remove();
      this.stamp?.remove();
      this.stamp = null;
      const r = advance(st);
      if (r === 'over') this.app.showResults(st);
      else this.beginHole();
    };
    const gains: string[] = [];
    if (out.newBest) gains.push('Nouveau record sur ce trou');
    if (out.newStar) gains.push('Étoile gagnée ★');
    const lastPlayer = st.cards.every((c) => c[st.holeIndex]!.done);
    const lastHole = st.holeIndex + 1 >= st.config.holeIds.length;
    const btnLabel = !lastPlayer ? `Au tour de ${st.config.players[nextPlayerIndex(st)]!.name}` : lastHole ? 'Voir la carte' : 'Trou suivant';
    // Les éléments arrivent en file ; ce qui attend le joueur vient en dernier.
    let i = 0;
    const line = (cls: string, text: string, testid?: string): HTMLElement => h('div', { class: `in ${cls}`, style: `--i:${i++}`, testid }, text);
    const overlay = h(
      'div',
      { class: 'overlay end', testid: 'hole-end' },
      h(
        'div',
        { class: `card file${this.app.save.settings.calm ? ' calm' : ''}` },
        line('result-big', frTypo(holeTitle(card, def.par, def.num + this.app.save.records.shots)), 'hole-score'),
        line('perf', holeLine(card, def.par), 'exploit'),
        ...gains.map((g) => line('gain', g)),
        line('suite', holeNext(this.app.save.records, def, card, out), 'suite'),
        h('button', { class: 'btn primary', testid: 'next', onclick: next }, btnLabel),
      ),
    );
    this.layer.append(overlay);
  }

  /** État lu par le bouton retour de l'appli Android. */
  status(): { paused: boolean; finished: boolean } {
    return { paused: this.paused, finished: this.state.phase === 'over' };
  }

  /** Reprise depuis le menu de pause (bouton « Reprendre » ou bouton retour du téléphone). */
  resumePlay(): void {
    this.closePause?.();
  }

  pause(): void {
    if (this.paused || this.disposed) return;
    this.paused = true;
    this.app.audio.play('click');
    const close = (): void => {
      ov.remove();
      this.closePause = null;
      this.paused = false;
      this.last = performance.now();
    };
    this.closePause = close;
    const ov = h(
      'div',
      { class: 'overlay', testid: 'pause-menu' },
      h(
        'div',
        { class: 'card stack' },
        h('h2', { style: 'text-align:center' }, 'Pause'),
        h('button', { class: 'btn primary', testid: 'resume', onclick: close }, 'Reprendre'),
        h('button', { class: 'btn', onclick: () => this.app.showSettings(() => undefined, true) }, 'Réglages'),
        h(
          'button',
          {
            class: 'btn',
            testid: 'quit',
            onclick: () => {
              close();
              this.app.showTitle();
            },
          },
          'Quitter la partie',
        ),
      ),
    );
    this.layer.append(ov);
  }

  get holeName(): string {
    return holeById(this.state.config.holeIds[this.state.holeIndex]!).name;
  }
}

function nextPlayerIndex(st: RoundState): number {
  const n = st.config.players.length;
  for (let k = 1; k <= n; k++) {
    const p = (st.playerIndex + k) % n;
    if (!st.cards[p]![st.holeIndex]!.done) return p;
  }
  return st.playerIndex;
}
