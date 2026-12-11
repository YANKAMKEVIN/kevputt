import type { WorldId } from '../course/types';

/**
 * Ciels peints (papier découpé) de chaque île, dans `public/ciel/<île>.webp`.
 * Tant qu'une image n'est pas chargée (ou si elle manque), le fond reste peint au code.
 */
export const SKY_WORLDS: readonly WorldId[] = ['verger', 'dunes', 'baie', 'glacier'];

const images = new Map<WorldId, CanvasImageSource & { width: number; height: number }>();
let version = 0;

/** Change à chaque ciel chargé : les caches de fond s'en servent pour se refaire. */
export const skyVersion = (): number => version;

export const paintedSky = (world: WorldId) => images.get(world) ?? null;

export const skyUrl = (base: string, world: WorldId): string => `${base}ciel/${world}.webp`;

/** Cadrage « cover » : l'image remplit w × h sans déformation, centrée. */
export function coverRect(iw: number, ih: number, w: number, h: number): { x: number; y: number; w: number; h: number } {
  const k = Math.max(w / iw, h / ih);
  const dw = iw * k;
  const dh = ih * k;
  return { x: (w - dw) / 2, y: (h - dh) / 2, w: dw, h: dh };
}

/** Charge les ciels en tâche de fond (navigateur seulement). */
export function loadSkies(base: string, onLoad: () => void = () => {}): void {
  if (typeof Image === 'undefined') return;
  for (const world of SKY_WORLDS) {
    const img = new Image();
    img.decoding = 'async';
    img.onload = () => {
      images.set(world, img);
      version++;
      onLoad();
    };
    img.src = skyUrl(base, world);
  }
}
