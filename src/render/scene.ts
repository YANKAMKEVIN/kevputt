import { fromAngle, type Vec } from '../core/vec';
import type { HoleDef, WorldId } from '../course/types';
import { compileHole, zoneAt, type CompiledHole } from '../physics/compile';
import { BALL_R } from '../physics/constants';
import { renderBackground } from './background';
import { skyVersion } from './skyart';
import { Camera } from './camera';
import { disc, pathPoly } from './draw';
import { Fx } from './fx';
import { trailWidth } from './director';
import { cortege, echelle, etiquette, flotte, type Place, type Rang } from './cortege';
import type { Ctx2D } from './paper';
import { ISLAND_MARGIN, renderIsland } from './island';
import { drawBall, drawBumper, drawFlag, drawPortal, drawSlider, drawSpinner, drawStar } from './props';
import { PALETTES, type Palette } from './theme';

export interface AimView {
  angle: number;
  power: number;
  preview: Vec[];
}

export interface SceneState {
  t: number;
  ball: Vec;
  /** 0 → 1 pendant que la balle tombe dans le trou. */
  sink: number;
  starTaken: boolean;
  aim: AimView | null;
  /** Âge (s) du dernier choc par champignon. */
  bumperHits: number[];
  ballColor: string;
  hideBall: boolean;
  /** Dernières positions de la balle (traîne), de la plus ancienne à la plus récente. */
  trail?: Vec[];
}

/** Compose fond, île pré-rendue et éléments animés. Ne garde que des caches. */
export class Scene {
  readonly cam = new Camera();
  readonly fx = new Fx();
  private g: CanvasRenderingContext2D;
  private hole: CompiledHole | null = null;
  pal: Palette = PALETTES.verger;
  private world: WorldId = 'verger';
  private island: HTMLCanvasElement | null = null;
  private islandScale = 0;
  private bg: HTMLCanvasElement | null = null;
  private bgKey = '';
  private dpr = 1;
  /** Plafond de résolution (qualité mobile). */
  maxDpr = 2;
  /** Îles voisines du cortège (paysage) et leurs rendus en cache. */
  private voisins: { def: HoleDef; rang: Rang }[] = [];
  private voisinsCache = new Map<string, { img: HTMLCanvasElement; s: number }>();
  /** Places du cortège à la dernière image (lues par play.ts et les tests). */
  places: Place[] = [];
  reduit = false;

  constructor(readonly canvas: HTMLCanvasElement) {
    this.g = canvas.getContext('2d', { alpha: false })!;
  }

  setHole(h: CompiledHole): void {
    this.hole = h;
    this.world = h.def.world;
    this.pal = PALETTES[this.world];
    this.island = null;
    this.cam.setHole(h.def.size.w, h.def.size.h);
  }

  /** Trou joué et trous à venir, qui flottent sur les côtés en paysage. */
  setVoisins(v: { def: HoleDef; rang: Rang }[]): void {
    this.voisins = v;
  }

  /** Bornes du green à l'écran, sans zoom de réalisation ni secousse. */
  ileBornes(): { x0: number; x1: number } {
    const c = this.cam;
    const w = this.hole?.def.size.w ?? 360;
    return { x0: c.viewW / 2 - c.x * c.scale, x1: c.viewW / 2 + (w - c.x) * c.scale };
  }

  resize(w: number, h: number, devicePixelRatio: number): void {
    this.dpr = Math.min(this.maxDpr, Math.max(1, devicePixelRatio));
    this.canvas.width = Math.round(w * this.dpr);
    this.canvas.height = Math.round(h * this.dpr);
    this.canvas.style.width = `${w}px`;
    this.canvas.style.height = `${h}px`;
    this.cam.resize(w, h);
    this.island = null;
    this.bg = null;
    this.voisinsCache.clear();
  }

  private ensureCaches(): void {
    const key = `${this.world}:${this.cam.viewW}x${this.cam.viewH}@${this.dpr}:${skyVersion()}`;
    if (!this.bg || this.bgKey !== key) {
      this.bg = renderBackground(this.world, this.pal, this.cam.viewW, this.cam.viewH, this.dpr);
      this.bgKey = key;
    }
    const want = this.cam.scale * this.dpr;
    if (this.hole && (!this.island || Math.abs(want - this.islandScale) > 0.02)) {
      this.islandScale = want;
      this.island = renderIsland(this.hole, this.pal, want);
    }
  }

  draw(s: SceneState): void {
    const h = this.hole;
    if (!h) return;
    const g = this.g;
    this.ensureCaches();
    const cam = this.cam;
    g.setTransform(1, 0, 0, 1, 0, 0);
    g.drawImage(this.bg!, 0, 0);
    this.drawCortege(s.t);
    const o = cam.toScreen({ x: 0, y: 0 });
    const k = cam.scale * cam.zoom * this.dpr;
    g.setTransform(k, 0, 0, k, o.x * this.dpr, o.y * this.dpr);
    g.drawImage(this.island!, -ISLAND_MARGIN, -ISLAND_MARGIN, this.island!.width / this.islandScale, this.island!.height / this.islandScale);
    const def = h.def;
    // Revêtements animés (clip sur le green).
    g.save();
    pathPoly(g, def.green);
    g.clip();
    for (const z of h.zones) {
      if (z.kind !== 'boost' && z.kind !== 'slope' && z.kind !== 'water') continue;
      g.save();
      pathPoly(g, z.poly);
      g.clip();
      if (z.kind === 'water') this.drawShimmer(z.poly, s.t);
      else this.drawChevrons(z.poly, z.dir ?? { x: 0, y: -1 }, s.t, z.kind === 'boost');
      g.restore();
    }
    g.restore();
    for (const p of def.portals) drawPortal(g, p, s.t, this.pal);
    def.bumpers.forEach((b, i) => drawBumper(g, b, s.t, s.bumperHits[i] ?? 9, this.pal, def.world));
    if (!s.starTaken) drawStar(g, def.star, s.t);
    if (s.aim) this.drawAim(s.ball, s.aim);
    if (s.trail && s.trail.length > 2 && !s.hideBall) drawTrail(g, s.trail, s.ball);
    if (!s.hideBall) drawBall(g, s.ball, s.sink, s.ballColor);
    for (const sl of def.sliders) drawSlider(g, sl, s.t, this.pal);
    for (const sp of def.spinners) drawSpinner(g, sp, s.t, this.pal);
    drawFlag(g, def.cup, s.t, this.pal, Math.min(1, s.sink * 1.4));
    this.fx.draw(g);
  }

  /** Les îles voisines flottent dans les côtés libres, chacune avec son drapeau et son numéro. */
  private drawCortege(t: number): void {
    const cam = this.cam;
    const { x0, x1 } = this.ileBornes();
    const avant = this.voisins.some((v) => v.rang < 0) ? 1 : 0;
    const apres = this.voisins.filter((v) => v.rang > 0).length;
    this.places = this.voisins.length ? cortege(cam.viewW, cam.viewH, x0, x1, cam.topPad, avant, apres) : [];
    const g = this.g;
    const d = this.dpr;
    for (const p of this.places) {
      const v = this.voisins.find((x) => x.rang === p.rang);
      if (!v) continue;
      const def = v.def;
      const sc = echelle(p, def.size.w, def.size.h);
      const key = `${def.id}@${(sc * d).toFixed(3)}`;
      let c = this.voisinsCache.get(key);
      if (!c) {
        c = { img: renderIsland(compileHole(def), PALETTES[def.world], sc * d), s: sc * d };
        this.voisinsCache.set(key, c);
      }
      const y = p.y + flotte(t, p.rang, this.reduit);
      g.save();
      g.globalAlpha = p.alpha;
      g.setTransform(d, 0, 0, d, 0, 0);
      g.translate(p.x, y);
      g.rotate(p.rot + (this.reduit ? 0 : Math.sin(t * 0.5 + p.rang) * 0.012));
      g.drawImage(c.img, -(def.size.w / 2 + ISLAND_MARGIN) * sc, -(def.size.h / 2 + ISLAND_MARGIN) * sc, c.img.width / d, c.img.height / d);
      g.save();
      g.scale(sc, sc);
      g.translate(-def.size.w / 2, -def.size.h / 2);
      drawFlag(g, def.cup, t + p.rang, PALETTES[def.world], 0);
      g.restore();
      g.rotate(-p.rot);
      this.drawEtiquette(etiquette(def.num, p.rang), (def.size.h / 2) * sc + 26, p.rang < 0, p.x, cam.viewW);
      g.restore();
    }
  }

  private drawEtiquette(txt: string, dy: number, joue: boolean, x: number, viewW: number): void {
    const g = this.g;
    g.font = "600 15px 'Fredoka', sans-serif";
    const w = g.measureText(txt).width + 22;
    // L'étiquette reste entière dans l'écran, même pour une île posée près du bord.
    g.translate(Math.max(w / 2 + 8, Math.min(viewW - w / 2 - 8, x)) - x, 0);
    g.globalAlpha = 1;
    g.fillStyle = 'rgba(70,40,30,0.18)';
    roundRect(g, -w / 2 + 2, dy - 14 + 3, w, 28, 14);
    g.fill();
    g.fillStyle = '#fff7e8';
    roundRect(g, -w / 2, dy - 14, w, 28, 14);
    g.fill();
    g.fillStyle = joue ? '#3f7d3a' : '#3b2a22';
    g.textAlign = 'center';
    g.textBaseline = 'middle';
    g.fillText(txt, 0, dy + 1);
  }

  private drawChevrons(poly: Vec[], dir: Vec, t: number, strong: boolean): void {
    const g = this.g;
    let cx = 0;
    let cy = 0;
    for (const p of poly) {
      cx += p.x;
      cy += p.y;
    }
    cx /= poly.length;
    cy /= poly.length;
    const ang = Math.atan2(dir.y, dir.x);
    g.translate(cx, cy);
    g.rotate(ang);
    const speed = strong ? 60 : 18;
    const gap = strong ? 22 : 34;
    const off = (t * speed) % gap;
    g.strokeStyle = strong ? 'rgba(255,230,140,0.9)' : 'rgba(255,255,255,0.35)';
    g.lineWidth = strong ? 3.5 : 2.5;
    g.lineCap = 'round';
    for (let x = -200 + off; x < 200; x += gap) {
      for (let y = -240; y <= 240; y += strong ? 400 : 40) {
        const yy = strong ? 0 : y;
        g.beginPath();
        g.moveTo(x - 7, yy - 9);
        g.lineTo(x, yy);
        g.lineTo(x - 7, yy + 9);
        g.stroke();
        if (strong) break;
      }
    }
  }

  private drawShimmer(poly: Vec[], t: number): void {
    const g = this.g;
    let minX = Infinity;
    let maxX = -Infinity;
    let minY = Infinity;
    let maxY = -Infinity;
    for (const p of poly) {
      minX = Math.min(minX, p.x);
      maxX = Math.max(maxX, p.x);
      minY = Math.min(minY, p.y);
      maxY = Math.max(maxY, p.y);
    }
    g.strokeStyle = 'rgba(255,255,255,0.35)';
    g.lineWidth = 1.2;
    const h = this.hole!;
    for (let y = minY + 10; y < maxY; y += 22) {
      g.beginPath();
      let pen = false;
      for (let x = minX; x <= maxX; x += 8) {
        const yy = y + Math.sin(x * 0.06 + t * 1.6 + y) * 2.2;
        // On ne fait pas miroiter les pontons posés sur l'eau.
        if (zoneAt(h, { x, y: yy })?.kind !== 'water') {
          pen = false;
          continue;
        }
        if (pen) g.lineTo(x, yy);
        else g.moveTo(x, yy);
        pen = true;
      }
      g.stroke();
    }
  }

  private drawAim(ball: Vec, aim: AimView): void {
    const g = this.g;
    // Guide de trajectoire : pointillés qui s'estompent.
    aim.preview.forEach((p, i) => {
      if (i % 2) return;
      const a = 1 - i / Math.max(1, aim.preview.length);
      disc(g, p.x, p.y, 1.8, `rgba(255,255,255,${0.85 * a})`);
    });
    // Flèche de puissance.
    const len = 22 + aim.power * 70;
    const d = fromAngle(aim.angle);
    const tip = { x: ball.x + d.x * len, y: ball.y + d.y * len };
    const col = aim.power < 0.5 ? `rgb(${Math.round(120 + aim.power * 2 * 135)},210,90)` : `rgb(255,${Math.round(210 - (aim.power - 0.5) * 2 * 150)},70)`;
    g.save();
    g.lineCap = 'round';
    g.strokeStyle = 'rgba(0,0,0,0.25)';
    g.lineWidth = 7;
    g.beginPath();
    g.moveTo(ball.x + d.x * (BALL_R + 3) + 1.5, ball.y + d.y * (BALL_R + 3) + 2.5);
    g.lineTo(tip.x + 1.5, tip.y + 2.5);
    g.stroke();
    g.strokeStyle = col;
    g.lineWidth = 5;
    g.beginPath();
    g.moveTo(ball.x + d.x * (BALL_R + 3), ball.y + d.y * (BALL_R + 3));
    g.lineTo(tip.x, tip.y);
    g.stroke();
    g.fillStyle = col;
    g.beginPath();
    g.moveTo(tip.x + d.x * 9, tip.y + d.y * 9);
    g.lineTo(tip.x - d.y * 7, tip.y + d.x * 7);
    g.lineTo(tip.x + d.y * 7, tip.y - d.x * 7);
    g.closePath();
    g.fill();
    g.restore();
    // Anneau de puissance autour de la balle.
    g.beginPath();
    g.arc(ball.x, ball.y, BALL_R + 7, -Math.PI / 2, -Math.PI / 2 + aim.power * Math.PI * 2);
    g.strokeStyle = 'rgba(255,255,255,0.9)';
    g.lineWidth = 2.5;
    g.stroke();
  }
}

/** Traîne de la balle : ruban blanc qui s'affine vers la queue et s'efface. */
function drawTrail(g: Ctx2D, trail: Vec[], ball: Vec): void {
  const pts = [...trail, ball];
  const n = pts.length;
  g.save();
  g.lineCap = 'round';
  for (let i = 1; i < n; i++) {
    const a = pts[i - 1]!;
    const b = pts[i]!;
    g.strokeStyle = `rgba(255,252,240,${(0.5 * i) / n})`;
    g.lineWidth = Math.max(0.6, trailWidth(i, n, BALL_R));
    g.beginPath();
    g.moveTo(a.x, a.y);
    g.lineTo(b.x, b.y);
    g.stroke();
  }
  g.restore();
}

function roundRect(g: Ctx2D, x: number, y: number, w: number, h: number, r: number): void {
  g.beginPath();
  g.moveTo(x + r, y);
  g.arcTo(x + w, y, x + w, y + h, r);
  g.arcTo(x + w, y + h, x, y + h, r);
  g.arcTo(x, y + h, x, y, r);
  g.arcTo(x, y, x + w, y, r);
  g.closePath();
}
