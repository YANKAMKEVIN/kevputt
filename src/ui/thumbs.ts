import { WORLDS } from '../course/course';
import type { HoleDef, WorldId } from '../course/types';
import { compiledHole } from '../game/round';
import { renderBackground } from '../render/background';
import { skyVersion } from '../render/skyart';
import { ISLAND_MARGIN, renderIsland } from '../render/island';
import { drawFlag } from '../render/props';
import { PALETTES } from '../render/theme';

/** Vignette d'une île : son fond et un de ses trous en miniature, posé en biais. */
export function islandThumb(canvas: HTMLCanvasElement, world: WorldId, w: number, hgt: number): void {
  const dpr = Math.min(2, window.devicePixelRatio || 1);
  canvas.width = w * dpr;
  canvas.height = hgt * dpr;
  const g = canvas.getContext('2d')!;
  const pal = PALETTES[world];
  g.drawImage(renderBackground(world, pal, w, hgt, dpr), 0, 0);
  const def = WORLDS.find((x) => x.id === world)!.holes[1]!;
  drawHoleTilted(g, def, w * dpr * 0.5, hgt * dpr * 0.55, (hgt * dpr * 1.25) / def.size.h, -1.2);
}

function drawHoleTilted(g: CanvasRenderingContext2D, def: HoleDef, cx: number, cy: number, s: number, rot: number): void {
  const img = renderIsland(compiledHole(def), PALETTES[def.world], s);
  g.save();
  g.translate(cx, cy);
  g.rotate(rot);
  g.drawImage(img, -(def.size.w / 2 + ISLAND_MARGIN) * s, -(def.size.h / 2 + ISLAND_MARGIN) * s);
  g.scale(s, s);
  g.translate(-def.size.w / 2, -def.size.h / 2);
  drawFlag(g, def.cup, 0.6, PALETTES[def.world], 0);
  g.restore();
}

/** Illustration de l'écran titre : quatre îles suspendues dans un ciel doré. */
export function titleArt(canvas: HTMLCanvasElement, w: number, hgt: number, t: number): void {
  const dpr = Math.min(2, window.devicePixelRatio || 1);
  if (canvas.width !== Math.round(w * dpr)) {
    canvas.width = Math.round(w * dpr);
    canvas.height = Math.round(hgt * dpr);
  }
  const g = canvas.getContext('2d')!;
  const key = `${w}x${hgt}:${skyVersion()}`;
  let cache = titleCache.get(key);
  if (!cache) {
    cache = {
      bg: renderBackground('verger', PALETTES.verger, w, hgt, dpr),
      isles: WORLDS.map((wd, i) => {
        const def = wd.holes[i === 0 ? 2 : i === 1 ? 0 : i === 2 ? 4 : 0]!;
        const s = (Math.min(w, hgt * 0.75) * dpr * (i === 0 ? 0.36 : 0.22)) / def.size.w;
        return { img: renderIsland(compiledHole(def), PALETTES[wd.id], s), def, s };
      }),
    };
    titleCache.set(key, cache);
  }
  g.setTransform(1, 0, 0, 1, 0, 0);
  g.drawImage(cache.bg, 0, 0);
  const W = w * dpr;
  const H = hgt * dpr;
  const spots = [
    { x: 0.5, y: 0.6, r: -0.08 },
    { x: 0.16, y: 0.36, r: 0.25 },
    { x: 0.86, y: 0.3, r: -0.3 },
    { x: 0.83, y: 0.78, r: 0.2 },
  ];
  cache.isles.forEach((isl, i) => {
    const sp = spots[i]!;
    const bob = Math.sin(t * 0.8 + i * 1.7) * 6 * dpr;
    g.save();
    g.translate(sp.x * W, sp.y * H + bob);
    g.rotate(sp.r + Math.sin(t * 0.5 + i) * 0.015);
    g.drawImage(isl.img, -(isl.def.size.w / 2 + ISLAND_MARGIN) * isl.s, -(isl.def.size.h / 2 + ISLAND_MARGIN) * isl.s);
    g.scale(isl.s, isl.s);
    g.translate(-isl.def.size.w / 2, -isl.def.size.h / 2);
    drawFlag(g, isl.def.cup, t + i, PALETTES[isl.def.world], 0);
    g.restore();
  });
}
const titleCache = new Map<string, { bg: HTMLCanvasElement; isles: { img: HTMLCanvasElement; def: HoleDef; s: number }[] }>();
