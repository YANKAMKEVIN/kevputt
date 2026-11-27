import { rng } from '../core/rng';
import type { Vec } from '../core/vec';
import type { Bumper, Portal, Slider, Spinner, WorldId } from '../course/types';
import { BALL_R } from '../physics/constants';
import { sliderPoly, spinnerAngle } from '../physics/movers';
import { disc, fillPoly, shade, star, strokePoly } from './draw';
import type { Ctx2D } from './paper';
import type { Palette } from './theme';

/** Obstacle rond : arbre, cactus, rocher-lanterne ou cristal selon l'île. */
export function drawRoundBlock(g: Ctx2D, c: Vec, r: number, pal: Palette, world: WorldId, seed: number): void {
  const rr = rng(seed ^ Math.round(c.x * 13 + c.y * 7));
  // Socle et ombre.
  g.save();
  g.shadowColor = 'rgba(0,0,0,0.32)';
  g.shadowBlur = 8;
  g.shadowOffsetX = 4;
  g.shadowOffsetY = 7;
  disc(g, c.x, c.y + 2, r, pal.blockSide);
  g.restore();
  if (world === 'verger') {
    // Pommier : feuillage en couches de papier, quelques pommes.
    const layers = [pal.leaf[0]!, pal.leaf[1]!, pal.leaf[2]!];
    layers.forEach((col, i) => {
      const k = 1 - i * 0.22;
      const off = -i * 3;
      for (let j = 0; j < 6; j++) {
        const a = (j / 6) * Math.PI * 2 + i;
        disc(g, c.x + Math.cos(a) * r * 0.42 * k, c.y + off + Math.sin(a) * r * 0.42 * k, r * 0.62 * k, col);
      }
    });
    for (let i = 0; i < Math.max(2, Math.round(r / 7)); i++) {
      const a = rr.next() * Math.PI * 2;
      const d = rr.next() * r * 0.6;
      disc(g, c.x + Math.cos(a) * d, c.y - 5 + Math.sin(a) * d, Math.max(2.2, r * 0.13), pal.leaf[3]!);
      disc(g, c.x + Math.cos(a) * d - 0.8, c.y - 5.8 + Math.sin(a) * d, 0.9, 'rgba(255,255,255,0.7)');
    }
  } else if (world === 'dunes') {
    // Rocher de grès strié.
    disc(g, c.x, c.y, r, pal.block);
    disc(g, c.x - r * 0.12, c.y - r * 0.18, r * 0.8, pal.blockTop);
    g.save();
    g.strokeStyle = shade(pal.block, -0.15);
    g.lineWidth = 1.2;
    for (let i = 1; i <= 3; i++) {
      g.beginPath();
      g.arc(c.x - r * 0.12, c.y - r * 0.18, r * 0.8 * (i / 3.5), 0.1 * Math.PI, 0.9 * Math.PI);
      g.stroke();
    }
    g.restore();
    disc(g, c.x - r * 0.35, c.y - r * 0.45, r * 0.18, 'rgba(255,255,255,0.35)');
  } else if (world === 'baie') {
    // Rocher sombre coiffé d'une lanterne.
    disc(g, c.x, c.y, r, pal.block);
    disc(g, c.x - r * 0.15, c.y - r * 0.2, r * 0.75, pal.blockTop);
    const glow = g.createRadialGradient(c.x, c.y - r * 0.3, 1, c.x, c.y - r * 0.3, r * 1.6);
    glow.addColorStop(0, 'rgba(255,204,102,0.55)');
    glow.addColorStop(1, 'rgba(255,204,102,0)');
    disc(g, c.x, c.y - r * 0.3, r * 1.6, glow);
    g.fillStyle = '#e7553f';
    g.beginPath();
    g.ellipse(c.x, c.y - r * 0.35, r * 0.28, r * 0.36, 0, 0, Math.PI * 2);
    g.fill();
    disc(g, c.x, c.y - r * 0.35, r * 0.14, '#ffe08a');
  } else {
    // Cristal de glace à facettes.
    disc(g, c.x, c.y, r, pal.block);
    const n = 6;
    for (let i = 0; i < n; i++) {
      const a0 = (i / n) * Math.PI * 2 - Math.PI / 2;
      const a1 = ((i + 1) / n) * Math.PI * 2 - Math.PI / 2;
      fillPoly(
        g,
        [
          { x: c.x, y: c.y - r * 0.15 },
          { x: c.x + Math.cos(a0) * r * 0.92, y: c.y + Math.sin(a0) * r * 0.92 },
          { x: c.x + Math.cos(a1) * r * 0.92, y: c.y + Math.sin(a1) * r * 0.92 },
        ],
        i % 2 ? pal.blockTop : shade(pal.blockTop, 0.35),
      );
    }
    disc(g, c.x - r * 0.3, c.y - r * 0.4, r * 0.12, '#fff');
  }
}

export function drawSpinner(g: Ctx2D, s: Spinner, t: number, pal: Palette): void {
  const base = spinnerAngle(s, t);
  for (let pass = 0; pass < 2; pass++) {
    for (let i = 0; i < s.arms; i++) {
      const a = base + (i * Math.PI * 2) / s.arms;
      g.save();
      g.translate(s.c.x + (pass ? 0 : 3), s.c.y + (pass ? 0 : 5));
      g.rotate(a);
      if (pass === 0) {
        g.fillStyle = 'rgba(0,0,0,0.25)';
        g.fillRect(0, -s.half - 1, s.len, s.half * 2 + 2);
      } else {
        g.fillStyle = shade(pal.rail, -0.2);
        g.fillRect(0, -s.half, s.len, s.half * 2);
        // Toile de la pale.
        g.fillStyle = i % 2 ? pal.accent : pal.railTop;
        g.beginPath();
        g.moveTo(s.len * 0.25, -s.half);
        g.lineTo(s.len, -s.half - 8);
        g.lineTo(s.len, -s.half);
        g.closePath();
        g.fill();
        g.fillStyle = pal.railTop;
        g.fillRect(2, -s.half, s.len - 2, 1.4);
      }
      g.restore();
    }
  }
  disc(g, s.c.x, s.c.y, s.half + 5, shade(pal.block, -0.2));
  disc(g, s.c.x, s.c.y - 1, s.half + 3, pal.accent);
  disc(g, s.c.x - 1, s.c.y - 2, 2, 'rgba(255,255,255,0.7)');
}

export function drawSlider(g: Ctx2D, s: Slider, t: number, pal: Palette): void {
  const poly = sliderPoly(s, t);
  g.save();
  g.shadowColor = 'rgba(0,0,0,0.3)';
  g.shadowBlur = 6;
  g.shadowOffsetY = 6;
  fillPoly(g, poly, pal.blockSide, 0, 3);
  g.restore();
  fillPoly(g, poly, pal.block, 0, 0);
  fillPoly(g, poly, pal.blockTop, 0, -3);
  // Bandes d'avertissement.
  g.save();
  const [a, b, c2] = [poly[0]!, poly[1]!, poly[2]!];
  g.beginPath();
  g.moveTo(a.x, a.y - 3);
  poly.forEach((p) => g.lineTo(p.x, p.y - 3));
  g.closePath();
  g.clip();
  g.strokeStyle = pal.accent;
  g.lineWidth = 4;
  const w = Math.hypot(b.x - a.x, b.y - a.y);
  for (let k = 0; k < w + 30; k += 12) {
    g.beginPath();
    g.moveTo(a.x + k, a.y - 6);
    g.lineTo(a.x + k - 14, c2.y + 2);
    g.stroke();
  }
  g.restore();
  strokePoly(g, poly, shade(pal.blockTop, 0.4), 1.2, 0, -3.5);
}

export function drawBumper(g: Ctx2D, bu: Bumper, t: number, hitAge: number, pal: Palette, world: WorldId): void {
  const pulse = hitAge < 0.35 ? 1 + Math.sin((hitAge / 0.35) * Math.PI) * 0.25 : 1 + Math.sin(t * 2 + bu.c.x) * 0.03;
  const r = bu.r * pulse;
  disc(g, bu.c.x + 3, bu.c.y + 5, r, 'rgba(0,0,0,0.22)');
  if (world === 'baie') {
    // Méduse lumineuse.
    const glow = g.createRadialGradient(bu.c.x, bu.c.y, 1, bu.c.x, bu.c.y, r * 2.2);
    glow.addColorStop(0, 'rgba(232,137,196,0.5)');
    glow.addColorStop(1, 'rgba(232,137,196,0)');
    disc(g, bu.c.x, bu.c.y, r * 2.2, glow);
  }
  disc(g, bu.c.x, bu.c.y, r, pal.bumper);
  disc(g, bu.c.x - r * 0.1, bu.c.y - r * 0.15, r * 0.72, pal.bumperTop);
  disc(g, bu.c.x, bu.c.y, r * 0.3, pal.bumper);
  for (let i = 0; i < 5; i++) {
    const a = (i / 5) * Math.PI * 2 + t * 0.5;
    disc(g, bu.c.x + Math.cos(a) * r * 0.55, bu.c.y + Math.sin(a) * r * 0.55, r * 0.09, '#fff');
  }
}

export function drawPortal(g: Ctx2D, p: Portal, t: number, pal: Palette): void {
  for (const [pos, k] of [
    [p.a, 1],
    [p.b, -1],
  ] as const) {
    const glow = g.createRadialGradient(pos.x, pos.y, 1, pos.x, pos.y, p.r * 2.2);
    glow.addColorStop(0, 'rgba(160,230,255,0.75)');
    glow.addColorStop(1, 'rgba(120,160,255,0)');
    disc(g, pos.x, pos.y, p.r * 2.2, glow);
    disc(g, pos.x, pos.y, p.r, '#1b1640');
    g.save();
    g.translate(pos.x, pos.y);
    g.rotate(t * 2.4 * k);
    g.strokeStyle = k > 0 ? pal.accent : '#9fe8ff';
    g.lineWidth = 2;
    for (let i = 0; i < 3; i++) {
      g.beginPath();
      g.arc(0, 0, p.r * (0.35 + i * 0.22), i * 2, i * 2 + Math.PI * 1.2);
      g.stroke();
    }
    g.restore();
  }
}

export function drawStar(g: Ctx2D, at: Vec, t: number): void {
  const bob = Math.sin(t * 3) * 2;
  disc(g, at.x + 2, at.y + 6, 6, 'rgba(0,0,0,0.18)');
  g.save();
  star(g, at.x, at.y - 4 + bob, 10, 0.48, -Math.PI / 2 + Math.sin(t * 1.5) * 0.15);
  g.fillStyle = '#ffcf3f';
  g.fill();
  g.strokeStyle = '#d68a12';
  g.lineWidth = 1.5;
  g.stroke();
  g.restore();
  disc(g, at.x - 3, at.y - 8 + bob, 1.6, 'rgba(255,255,255,0.9)');
}

export function drawFlag(g: Ctx2D, cup: Vec, t: number, pal: Palette, lowered: number): void {
  const h = 46 * (1 - lowered);
  if (h < 2) return;
  const x = cup.x + 0.5;
  const y = cup.y;
  g.save();
  g.strokeStyle = 'rgba(0,0,0,0.2)';
  g.lineWidth = 2.5;
  g.beginPath();
  g.moveTo(x + 2, y + 1);
  g.lineTo(x + 2 + h * 0.5, y + 1 + h * 0.15);
  g.stroke();
  g.strokeStyle = '#f4ecd8';
  g.lineWidth = 2.2;
  g.beginPath();
  g.moveTo(x, y);
  g.lineTo(x, y - h);
  g.stroke();
  g.fillStyle = pal.flag;
  g.beginPath();
  g.moveTo(x, y - h);
  for (let i = 0; i <= 8; i++) {
    const u = i / 8;
    g.lineTo(x + u * 24, y - h + 1 + Math.sin(t * 5 - u * 4) * 2.4 * u);
  }
  for (let i = 8; i >= 0; i--) {
    const u = i / 8;
    g.lineTo(x + u * 24, y - h + 15 + Math.sin(t * 5 - u * 4) * 2.4 * u - u * 2);
  }
  g.closePath();
  g.fill();
  g.restore();
}

export function drawBall(g: Ctx2D, p: Vec, sink: number, color = '#ffffff'): void {
  const r = BALL_R * (1 - sink * 0.5);
  disc(g, p.x + 2.2, p.y + 3, r * 0.95, `rgba(0,0,0,${0.28 * (1 - sink)})`);
  const grd = g.createRadialGradient(p.x - r * 0.4, p.y - r * 0.45, 0.5, p.x, p.y, r);
  grd.addColorStop(0, '#ffffff');
  grd.addColorStop(0.55, color);
  grd.addColorStop(1, shade(color.startsWith('#') ? color : '#ffffff', -0.32));
  disc(g, p.x, p.y, r, grd);
}
