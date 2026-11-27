import { rng } from '../core/rng';

/** Textures procédurales générées une seule fois (grain du papier, tramages). */
export type Canvas2D = HTMLCanvasElement | OffscreenCanvas;
export type Ctx2D = CanvasRenderingContext2D | OffscreenCanvasRenderingContext2D;

export function makeCanvas(w: number, h: number): HTMLCanvasElement {
  const c = document.createElement('canvas');
  c.width = Math.max(1, Math.ceil(w));
  c.height = Math.max(1, Math.ceil(h));
  return c;
}

let grain: HTMLCanvasElement | null = null;

/** Grain de papier : bruit doux, à poser en « multiply » à faible opacité. */
export function paperGrain(): HTMLCanvasElement {
  if (grain) return grain;
  const s = 256;
  const c = makeCanvas(s, s);
  const g = c.getContext('2d')!;
  const img = g.createImageData(s, s);
  const r = rng(7);
  for (let i = 0; i < s * s; i++) {
    const n = 200 + r.next() * 55;
    img.data[i * 4] = n;
    img.data[i * 4 + 1] = n - 4;
    img.data[i * 4 + 2] = n - 10;
    img.data[i * 4 + 3] = 255;
  }
  g.putImageData(img, 0, 0);
  // Fibres : quelques traits fins.
  g.globalAlpha = 0.08;
  g.strokeStyle = '#6b5a4a';
  for (let i = 0; i < 70; i++) {
    const x = r.next() * s;
    const y = r.next() * s;
    const a = r.next() * Math.PI;
    const l = 6 + r.next() * 18;
    g.beginPath();
    g.moveTo(x, y);
    g.lineTo(x + Math.cos(a) * l, y + Math.sin(a) * l);
    g.stroke();
  }
  grain = c;
  return c;
}

/** Ajoute le grain sur toute la surface d'un contexte. */
export function applyGrain(g: Ctx2D, w: number, h: number, alpha = 0.18, mode: GlobalCompositeOperation = 'multiply'): void {
  const pat = g.createPattern(paperGrain() as CanvasImageSource, 'repeat');
  if (!pat) return;
  g.save();
  g.globalCompositeOperation = mode;
  g.globalAlpha = alpha;
  g.fillStyle = pat;
  g.fillRect(0, 0, w, h);
  g.restore();
}
