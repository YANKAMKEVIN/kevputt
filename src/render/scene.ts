import { fromAngle, type Vec } from '../core/vec';
import type { WorldId } from '../course/types';
import { zoneAt, type CompiledHole } from '../physics/compile';
import { BALL_R } from '../physics/constants';
import { renderBackground } from './background';
import { skyVersion } from './skyart';
import { Camera } from './camera';
import { disc, pathPoly } from './draw';
import { Fx } from './fx';
import { trailWidth } from './director';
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

  resize(w: number, h: number, devicePixelRatio: number): void {
    this.dpr = Math.min(this.maxDpr, Math.max(1, devicePixelRatio));
    this.canvas.width = Math.round(w * this.dpr);
    this.canvas.height = Math.round(h * this.dpr);
    this.canvas.style.width = `${w}px`;
    this.canvas.style.height = `${h}px`;
    this.cam.resize(w, h);
    this.island = null;
    this.bg = null;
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
