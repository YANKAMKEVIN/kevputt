import { rng } from '../core/rng';
import type { WorldId } from '../course/types';
import { disc, shade } from './draw';
import { applyGrain, makeCanvas, type Ctx2D } from './paper';
import { coverRect, paintedSky } from './skyart';
import type { Palette } from './theme';

/**
 * Fond d'une île : ciel, astre, reliefs lointains en couches de papier,
 * nuages et îlots flottants. Rendu une fois par taille d'écran.
 */
export function renderBackground(world: WorldId, pal: Palette, w: number, h: number, dpr: number): HTMLCanvasElement {
  const c = makeCanvas(w * dpr, h * dpr);
  const g = c.getContext('2d')!;
  g.scale(dpr, dpr);
  const art = paintedSky(world);
  if (art) {
    const r = coverRect(art.width, art.height, w, h);
    g.drawImage(art, r.x, r.y, r.w, r.h);
    return c;
  }
  const sky = g.createLinearGradient(0, 0, 0, h);
  sky.addColorStop(0, pal.skyTop);
  sky.addColorStop(1, pal.skyBottom);
  g.fillStyle = sky;
  g.fillRect(0, 0, w, h);
  const r = rng(world.length * 977 + 3);

  if (pal.night) {
    for (let i = 0; i < 120; i++) disc(g, r.next() * w, r.next() * h * 0.7, r.next() * 1.3 + 0.3, `rgba(255,250,220,${0.3 + r.next() * 0.6})`);
    const moon = g.createRadialGradient(w * 0.78, h * 0.16, 2, w * 0.78, h * 0.16, 90);
    moon.addColorStop(0, 'rgba(255,240,200,0.5)');
    moon.addColorStop(1, 'rgba(255,240,200,0)');
    disc(g, w * 0.78, h * 0.16, 90, moon);
    disc(g, w * 0.78, h * 0.16, 26, '#fff1c9');
    disc(g, w * 0.78 + 9, h * 0.16 - 6, 22, pal.skyTop);
  } else {
    const sunY = world === 'glacier' ? h * 0.18 : h * 0.3;
    const sun = g.createRadialGradient(w * 0.24, sunY, 4, w * 0.24, sunY, 170);
    sun.addColorStop(0, 'rgba(255,250,225,0.95)');
    sun.addColorStop(0.25, 'rgba(255,240,200,0.55)');
    sun.addColorStop(1, 'rgba(255,240,200,0)');
    disc(g, w * 0.24, sunY, 170, sun);
    disc(g, w * 0.24, sunY, 34, '#fff6dc');
  }

  // Reliefs lointains : trois couches, de la plus pâle à la plus proche.
  pal.far.forEach((col, i) => {
    const base = h * (0.52 + i * 0.14);
    g.fillStyle = col;
    g.beginPath();
    g.moveTo(0, h);
    const amp = world === 'glacier' ? 70 - i * 12 : world === 'dunes' ? 26 : world === 'baie' ? 10 : 34;
    const freq = world === 'glacier' ? 0.018 : 0.008 + i * 0.003;
    for (let x = 0; x <= w + 10; x += world === 'glacier' ? 34 : 8) {
      let y: number;
      if (world === 'glacier') y = base - Math.abs(Math.sin(x * freq + i * 2.1)) * amp - r.next() * 10;
      else y = base - Math.sin(x * freq + i * 1.7) * amp - Math.sin(x * freq * 2.3 + i) * amp * 0.4;
      g.lineTo(x, y);
    }
    g.lineTo(w, h);
    g.closePath();
    g.save();
    g.shadowColor = 'rgba(0,0,0,0.12)';
    g.shadowBlur = 10;
    g.shadowOffsetY = -2;
    g.fill();
    g.restore();
    if (world === 'glacier') {
      g.save();
      g.clip();
      g.fillStyle = 'rgba(255,255,255,0.35)';
      g.fillRect(0, 0, w, base - amp * 0.7);
      g.restore();
    }
  });
  if (world === 'baie') {
    // Reflets de lune sur la mer et phare lointain.
    for (let i = 0; i < 26; i++) {
      const y = h * 0.6 + r.next() * h * 0.38;
      g.fillStyle = `rgba(255,230,170,${0.15 + r.next() * 0.25})`;
      g.fillRect(w * 0.78 - 20 - r.next() * 30, y, 30 + r.next() * 60, 1.5);
    }
    g.fillStyle = '#151a3d';
    g.fillRect(w * 0.12, h * 0.48, 10, 46);
    g.beginPath();
    g.moveTo(w * 0.12 - 3, h * 0.48);
    g.lineTo(w * 0.12 + 5, h * 0.455);
    g.lineTo(w * 0.12 + 13, h * 0.48);
    g.fill();
    disc(g, w * 0.12 + 5, h * 0.47, 3, '#ffd77a');
  }
  // Nuages en papier.
  for (let i = 0; i < 6; i++) cloud(g, r.next() * w, h * (0.08 + r.next() * 0.5), 18 + r.next() * 26, pal);
  // Îlots flottants avec arbres miniatures.
  for (let i = 0; i < 5; i++) islet(g, r.next() * w, h * (0.15 + r.next() * 0.75), 14 + r.next() * 22, pal, r.next());
  applyGrain(g, w * dpr, h * dpr, 0.12);
  return c;
}

function cloud(g: Ctx2D, x: number, y: number, s: number, pal: Palette): void {
  const col = pal.night ? 'rgba(120,125,190,0.4)' : 'rgba(255,255,255,0.82)';
  g.save();
  g.shadowColor = 'rgba(0,0,0,0.08)';
  g.shadowBlur = 6;
  g.shadowOffsetY = 3;
  // Une seule forme (union des bosses) pour éviter les superpositions translucides.
  g.beginPath();
  g.arc(x, y, s, Math.PI, 0);
  g.arc(x + s * 0.9, y + s * 0.2, s * 0.75, Math.PI * 1.25, Math.PI * 0.5);
  g.lineTo(x - s * 0.9, y + s * 0.9);
  g.arc(x - s * 0.9, y + s * 0.25, s * 0.65, Math.PI * 0.5, Math.PI * 1.7);
  g.closePath();
  g.fillStyle = col;
  g.fill();
  g.restore();
}

function islet(g: Ctx2D, x: number, y: number, s: number, pal: Palette, k: number): void {
  g.save();
  g.globalAlpha = 0.85;
  g.fillStyle = shade(pal.earth, -0.1);
  g.beginPath();
  g.moveTo(x - s, y);
  g.quadraticCurveTo(x, y + s * 1.6, x + s, y);
  g.closePath();
  g.fill();
  g.fillStyle = pal.grassA;
  g.beginPath();
  g.ellipse(x, y, s, s * 0.32, 0, 0, Math.PI * 2);
  g.fill();
  if (k > 0.4) {
    disc(g, x - s * 0.3, y - s * 0.45, s * 0.38, pal.leaf[0]!);
    disc(g, x - s * 0.15, y - s * 0.6, s * 0.28, pal.leaf[1]!);
  }
  g.restore();
}
