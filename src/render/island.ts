import { rng } from '../core/rng';
import { polyBounds, type Vec } from '../core/vec';
import type { HoleDef, Zone } from '../course/types';
import type { CompiledHole } from '../physics/compile';
import { CUP_R } from '../physics/constants';
import { disc, fillPoly, pathPoly, roundInfo, shade, strokePoly } from './draw';
import { applyGrain, makeCanvas, type Ctx2D } from './paper';
import type { Palette } from './theme';
import { drawRoundBlock } from './props';

/** Marge (unités monde) autour du trou dans la couche pré-rendue. */
export const ISLAND_MARGIN = 60;
export const ISLAND_DEPTH = 30;

/**
 * Pré-rend toute la partie fixe d'un trou (île, revêtements, murets, décor)
 * dans une image. Rendu une fois par trou et par taille d'écran : le jeu ne
 * redessine ensuite que la balle et les éléments animés.
 */
export function renderIsland(h: CompiledHole, pal: Palette, pxPerUnit: number): HTMLCanvasElement {
  const def = h.def;
  const W = def.size.w + ISLAND_MARGIN * 2;
  const H = def.size.h + ISLAND_MARGIN * 2 + ISLAND_DEPTH;
  const c = makeCanvas(W * pxPerUnit, H * pxPerUnit);
  const g = c.getContext('2d')!;
  g.scale(pxPerUnit, pxPerUnit);
  g.translate(ISLAND_MARGIN, ISLAND_MARGIN);
  g.lineCap = 'round';
  g.lineJoin = 'round';

  drawBody(g, def, pal);
  drawTop(g, def, pal);
  g.save();
  pathPoly(g, def.green);
  g.clip();
  for (const z of h.zones) drawZone(g, z, pal, def.seed);
  drawInnerShade(g, def, pal);
  drawTeeAndCup(g, def, pal);
  g.restore();
  drawRails(g, def, pal);
  for (const b of def.blocks) drawBlock(g, b, pal, def);
  g.save();
  g.setTransform(1, 0, 0, 1, 0, 0);
  applyGrain(g, c.width, c.height, 0.1, 'source-atop');
  g.restore();
  return c;
}

function drawBody(g: Ctx2D, def: HoleDef, pal: Palette): void {
  // Ombre portée de l'île sur le ciel.
  g.save();
  g.shadowColor = pal.night ? 'rgba(5,6,25,0.55)' : 'rgba(70,40,30,0.32)';
  g.shadowBlur = 26;
  g.shadowOffsetX = 10;
  g.shadowOffsetY = 26;
  fillPoly(g, def.green, pal.earthDark, 0, ISLAND_DEPTH);
  g.restore();
  // Tranche de terre en couches de papier.
  for (let d = ISLAND_DEPTH - 2; d > 0; d -= 2) {
    const k = d / ISLAND_DEPTH;
    fillPoly(g, def.green, shade(pal.earth, -0.25 * k), 0, d);
  }
  // Strates.
  g.save();
  g.globalAlpha = 0.35;
  strokePoly(g, def.green, pal.earthDark, 1.2, 0, ISLAND_DEPTH * 0.45);
  strokePoly(g, def.green, pal.earthDark, 1, 0, ISLAND_DEPTH * 0.75);
  g.restore();
  // Petites racines qui pendent sous l'île.
  const r = rng(def.seed ^ 0x55);
  const bb = polyBounds(def.green);
  g.save();
  g.strokeStyle = pal.earthDark;
  g.lineWidth = 1.4;
  for (let i = 0; i < 14; i++) {
    const x = bb.minX + 20 + r.next() * (bb.maxX - bb.minX - 40);
    const y = bottomAt(def.green, x);
    if (y === null) continue;
    const l = 8 + r.next() * 16;
    g.beginPath();
    g.moveTo(x, y + ISLAND_DEPTH - 2);
    g.quadraticCurveTo(x + (r.next() - 0.5) * 10, y + ISLAND_DEPTH + l * 0.6, x + (r.next() - 0.5) * 8, y + ISLAND_DEPTH + l);
    g.stroke();
  }
  g.restore();
}

/** Ordonnée la plus basse du contour pour une abscisse (approximation). */
function bottomAt(poly: readonly Vec[], x: number): number | null {
  let best: number | null = null;
  for (let i = 0, j = poly.length - 1; i < poly.length; j = i++) {
    const a = poly[j]!;
    const b = poly[i]!;
    if ((a.x <= x && b.x >= x) || (b.x <= x && a.x >= x)) {
      const t = Math.abs(b.x - a.x) < 1e-6 ? 0 : (x - a.x) / (b.x - a.x);
      const y = a.y + (b.y - a.y) * t;
      if (best === null || y > best) best = y;
    }
  }
  return best;
}

function drawTop(g: Ctx2D, def: HoleDef, pal: Palette): void {
  fillPoly(g, def.green, pal.grassA);
  g.save();
  pathPoly(g, def.green);
  g.clip();
  // Bandes de tonte diagonales.
  g.fillStyle = pal.grassB;
  const span = def.size.w + def.size.h;
  for (let k = -def.size.h; k < span; k += 56) {
    g.beginPath();
    g.moveTo(k, 0);
    g.lineTo(k + 28, 0);
    g.lineTo(k + 28 - def.size.h * 0.6, def.size.h);
    g.lineTo(k - def.size.h * 0.6, def.size.h);
    g.closePath();
    g.fill();
  }
  // Brins d'herbe clairs.
  const r = rng(def.seed);
  g.strokeStyle = pal.grassEdge;
  g.globalAlpha = 0.35;
  g.lineWidth = 1;
  for (let i = 0; i < 160; i++) {
    const x = r.next() * def.size.w;
    const y = r.next() * def.size.h;
    g.beginPath();
    g.moveTo(x, y);
    g.lineTo(x + (r.next() - 0.5) * 2, y - 3 - r.next() * 2);
    g.stroke();
  }
  g.restore();
}

function drawZone(g: Ctx2D, z: Zone, pal: Palette, seed: number): void {
  const r = rng(seed ^ Math.round(z.poly[0]!.x * 31 + z.poly[0]!.y * 17));
  const bb = polyBounds(z.poly);
  switch (z.kind) {
    case 'sand': {
      g.save();
      g.shadowColor = 'rgba(80,50,20,0.25)';
      g.shadowBlur = 4;
      g.shadowOffsetY = 1.5;
      fillPoly(g, z.poly, pal.sand);
      g.restore();
      g.save();
      pathPoly(g, z.poly);
      g.clip();
      strokePoly(g, z.poly, pal.sandDot, 5);
      g.fillStyle = pal.sandDot;
      const n = ((bb.maxX - bb.minX) * (bb.maxY - bb.minY)) / 60;
      for (let i = 0; i < n; i++) g.fillRect(bb.minX + r.next() * (bb.maxX - bb.minX), bb.minY + r.next() * (bb.maxY - bb.minY), 1.2, 1.2);
      // Traces de râteau.
      g.globalAlpha = 0.35;
      g.strokeStyle = pal.sandDot;
      g.lineWidth = 0.8;
      for (let y = bb.minY + 6; y < bb.maxY; y += 6) {
        g.beginPath();
        for (let x = bb.minX; x <= bb.maxX; x += 6) g.lineTo(x, y + Math.sin(x * 0.08 + y) * 1.4);
        g.stroke();
      }
      g.restore();
      break;
    }
    case 'water': {
      fillPoly(g, z.poly, pal.water);
      g.save();
      pathPoly(g, z.poly);
      g.clip();
      const grd = g.createLinearGradient(0, bb.minY, 0, bb.maxY);
      grd.addColorStop(0, 'rgba(255,255,255,0.12)');
      grd.addColorStop(1, 'rgba(0,0,40,0.18)');
      g.fillStyle = grd;
      g.fillRect(bb.minX, bb.minY, bb.maxX - bb.minX, bb.maxY - bb.minY);
      g.strokeStyle = pal.waterLight;
      g.globalAlpha = 0.5;
      g.lineWidth = 1.4;
      const n = ((bb.maxX - bb.minX) * (bb.maxY - bb.minY)) / 1800;
      for (let i = 0; i < n; i++) {
        const x = bb.minX + r.next() * (bb.maxX - bb.minX);
        const y = bb.minY + r.next() * (bb.maxY - bb.minY);
        g.beginPath();
        g.arc(x, y, 5 + r.next() * 4, Math.PI * 1.15, Math.PI * 1.85);
        g.stroke();
      }
      g.globalAlpha = 0.85;
      g.lineWidth = 3;
      g.strokeStyle = 'rgba(255,255,255,0.7)';
      pathPoly(g, z.poly);
      g.stroke();
      g.restore();
      break;
    }
    case 'ice': {
      fillPoly(g, z.poly, pal.ice);
      g.save();
      pathPoly(g, z.poly);
      g.clip();
      g.globalAlpha = 0.55;
      g.fillStyle = pal.iceLine;
      for (let k = bb.minX - 200; k < bb.maxX; k += 70) {
        g.beginPath();
        g.moveTo(k, bb.maxY);
        g.lineTo(k + 18, bb.maxY);
        g.lineTo(k + 18 + 160, bb.minY);
        g.lineTo(k + 160, bb.minY);
        g.closePath();
        g.fill();
      }
      g.globalAlpha = 0.5;
      g.strokeStyle = shade(pal.ice, -0.2);
      g.lineWidth = 0.8;
      for (let i = 0; i < 10; i++) {
        let x = bb.minX + r.next() * (bb.maxX - bb.minX);
        let y = bb.minY + r.next() * (bb.maxY - bb.minY);
        g.beginPath();
        g.moveTo(x, y);
        for (let s = 0; s < 4; s++) {
          x += (r.next() - 0.5) * 30;
          y += (r.next() - 0.5) * 30;
          g.lineTo(x, y);
        }
        g.stroke();
      }
      g.restore();
      strokePoly(g, z.poly, 'rgba(255,255,255,0.8)', 2);
      break;
    }
    case 'moss': {
      fillPoly(g, z.poly, pal.moss);
      g.save();
      pathPoly(g, z.poly);
      g.clip();
      for (let i = 0; i < 90; i++) {
        const x = bb.minX + r.next() * (bb.maxX - bb.minX);
        const y = bb.minY + r.next() * (bb.maxY - bb.minY);
        disc(g, x, y, 1 + r.next() * 2.2, r.next() < 0.5 ? shade(pal.moss, 0.18) : shade(pal.moss, -0.15));
      }
      g.restore();
      break;
    }
    case 'deck': {
      g.save();
      g.shadowColor = 'rgba(0,0,30,0.45)';
      g.shadowBlur = 6;
      g.shadowOffsetY = 4;
      fillPoly(g, z.poly, pal.deck);
      g.restore();
      g.save();
      pathPoly(g, z.poly);
      g.clip();
      g.strokeStyle = pal.deckLine;
      g.lineWidth = 1;
      const horizontal = bb.maxX - bb.minX > bb.maxY - bb.minY;
      if (horizontal) for (let x = bb.minX; x < bb.maxX; x += 11) line(g, x, bb.minY, x, bb.maxY);
      else for (let y = bb.minY; y < bb.maxY; y += 11) line(g, bb.minX, y, bb.maxX, y);
      g.restore();
      strokePoly(g, z.poly, pal.deckLine, 1.5);
      break;
    }
    case 'slope': {
      g.save();
      pathPoly(g, z.poly);
      g.clip();
      const d = z.dir ?? { x: 0, y: 1 };
      const cx = (bb.minX + bb.maxX) / 2;
      const cy = (bb.minY + bb.maxY) / 2;
      const ext = Math.max(bb.maxX - bb.minX, bb.maxY - bb.minY) / 2;
      const grd = g.createLinearGradient(cx - d.x * ext, cy - d.y * ext, cx + d.x * ext, cy + d.y * ext);
      grd.addColorStop(0, 'rgba(255,255,230,0.28)');
      grd.addColorStop(1, 'rgba(40,30,10,0.22)');
      g.fillStyle = grd;
      g.fillRect(bb.minX, bb.minY, bb.maxX - bb.minX, bb.maxY - bb.minY);
      // Courbes de niveau perpendiculaires à la pente.
      g.strokeStyle = 'rgba(255,255,255,0.22)';
      g.lineWidth = 1;
      for (let k = -ext; k <= ext; k += 16) {
        const px = cx + d.x * k;
        const py = cy + d.y * k;
        line(g, px - d.y * ext * 1.5, py + d.x * ext * 1.5, px + d.y * ext * 1.5, py - d.x * ext * 1.5);
      }
      g.restore();
      break;
    }
    case 'boost': {
      g.save();
      g.shadowColor = 'rgba(40,10,10,0.3)';
      g.shadowBlur = 3;
      g.shadowOffsetY = 1.5;
      fillPoly(g, z.poly, pal.boost);
      g.restore();
      g.save();
      pathPoly(g, z.poly);
      g.clip();
      strokePoly(g, z.poly, pal.boostLine, 5);
      g.setLineDash([2, 4]);
      strokePoly(g, z.poly, shade(pal.boost, 0.3), 12);
      g.restore();
      break;
    }
  }
}

function line(g: Ctx2D, x0: number, y0: number, x1: number, y1: number): void {
  g.beginPath();
  g.moveTo(x0, y0);
  g.lineTo(x1, y1);
  g.stroke();
}

function drawInnerShade(g: Ctx2D, def: HoleDef, _pal: Palette): void {
  g.save();
  g.globalAlpha = 0.22;
  strokePoly(g, def.green, '#1d1a12', 16, 0, 3);
  g.restore();
}

function drawTeeAndCup(g: Ctx2D, def: HoleDef, pal: Palette): void {
  // Tapis de départ.
  g.save();
  g.translate(def.tee.x, def.tee.y);
  g.shadowColor = 'rgba(0,0,0,0.25)';
  g.shadowBlur = 3;
  g.shadowOffsetY = 1.5;
  g.fillStyle = shade(pal.grassA, -0.25);
  roundRectPath(g, -16, -12, 32, 24, 6);
  g.fill();
  g.restore();
  g.save();
  g.translate(def.tee.x, def.tee.y);
  g.strokeStyle = 'rgba(255,255,255,0.55)';
  g.lineWidth = 1.2;
  g.setLineDash([3, 3]);
  roundRectPath(g, -13, -9, 26, 18, 4);
  g.stroke();
  g.restore();
  // Trou : anneau clair puis cuvette sombre.
  disc(g, def.cup.x, def.cup.y + 1, CUP_R + 3.5, shade(pal.grassA, 0.25));
  const grd = g.createRadialGradient(def.cup.x, def.cup.y - 3, 1, def.cup.x, def.cup.y, CUP_R);
  grd.addColorStop(0, '#0d0b10');
  grd.addColorStop(1, '#2d2630');
  disc(g, def.cup.x, def.cup.y, CUP_R, grd);
  g.save();
  g.beginPath();
  g.arc(def.cup.x, def.cup.y, CUP_R, 0.15 * Math.PI, 0.85 * Math.PI);
  g.strokeStyle = 'rgba(255,255,255,0.35)';
  g.lineWidth = 1.5;
  g.stroke();
  g.restore();
}

export function roundRectPath(g: Ctx2D, x: number, y: number, w: number, h: number, r: number): void {
  g.beginPath();
  g.moveTo(x + r, y);
  g.arcTo(x + w, y, x + w, y + h, r);
  g.arcTo(x + w, y + h, x, y + h, r);
  g.arcTo(x, y + h, x, y, r);
  g.arcTo(x, y, x + w, y, r);
  g.closePath();
}

function drawRails(g: Ctx2D, def: HoleDef, pal: Palette): void {
  g.save();
  g.globalAlpha = 0.3;
  strokePoly(g, def.green, '#000', 9, 0, 4);
  g.restore();
  strokePoly(g, def.green, shade(pal.rail, -0.25), 9, 0, 2);
  strokePoly(g, def.green, pal.rail, 8);
  strokePoly(g, def.green, pal.railTop, 2.2, 0, -1.5);
}

function drawBlock(g: Ctx2D, poly: Vec[], pal: Palette, def: HoleDef): void {
  const round = roundInfo(poly);
  if (round) {
    drawRoundBlock(g, round.c, round.r, pal, def.world, def.seed);
    return;
  }
  const hgt = 10;
  g.save();
  g.shadowColor = 'rgba(0,0,0,0.3)';
  g.shadowBlur = 6;
  g.shadowOffsetY = 5;
  fillPoly(g, poly, pal.blockSide, 0, hgt * 0.4);
  g.restore();
  for (let d = hgt * 0.4; d > 0; d -= 1.5) fillPoly(g, poly, pal.blockSide, 0, d - hgt * 0.4 + 2);
  fillPoly(g, poly, pal.block, 0, -hgt * 0.3);
  fillPoly(g, poly, pal.blockTop, 0, -hgt * 0.6);
  g.save();
  g.globalAlpha = 0.6;
  strokePoly(g, poly, shade(pal.blockTop, 0.4), 1.4, 0, -hgt * 0.6 - 0.5);
  g.restore();
}
