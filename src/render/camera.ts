import { clamp, lerp, type Vec } from '../core/vec';

/** Hauteur de green (unités du monde) visible au minimum en paysage. */
export const VUE_PAYSAGE = 380;

/**
 * Caméra : échelle « ajuster à la largeur » et suivi vertical en douceur.
 * La vue entière du trou reste accessible (zoom arrière) pour lire le parcours.
 */
export class Camera {
  scale = 1;
  /** Centre visé (monde). */
  x = 0;
  y = 0;
  private tx = 0;
  private ty = 0;
  private holeW = 360;
  private holeH = 600;
  viewW = 360;
  viewH = 640;
  /** Marges réservées (HUD en haut, barre en bas) en pixels CSS. */
  topPad = 64;
  bottomPad = 24;
  overview = false;
  /** Zoom de réalisation (suspense, coup de zoom), appliqué par-dessus l'échelle d'ajustement. */
  zoom = 1;
  /** Secousse en pixels écran. */
  shake: Vec = { x: 0, y: 0 };

  setHole(w: number, h: number): void {
    this.holeW = w;
    this.holeH = h;
  }

  resize(w: number, h: number): void {
    this.viewW = w;
    this.viewH = h;
  }

  fitScale(): number {
    const usableH = this.viewH - this.topPad - this.bottomPad;
    const sw = this.viewW / (this.holeW + 36);
    if (this.overview) return Math.min(sw, usableH / (this.holeH + 60));
    // On montre le trou entier quand c'est lisible, sinon on suit la balle.
    const sh = usableH / (this.holeH + 60);
    const capped = Math.min(sw, 1.5);
    // Téléphone en paysage : on garde au moins ~380 unités de hauteur à l'écran, sinon on ne voit
    // qu'un bout du green et les côtés restent trop étroits pour le cortège et la carte du trou.
    const plancher = this.viewW >= this.viewH * 1.15 ? Math.min(capped * 0.85, usableH / VUE_PAYSAGE) : capped * 0.85;
    return Math.min(capped, Math.max(sh, plancher));
  }

  /** Point à suivre ; `snap` pour se placer sans transition. */
  follow(p: Vec, snap = false): void {
    this.scale = this.fitScale();
    const halfH = (this.viewH - this.topPad - this.bottomPad) / 2 / this.scale;
    const halfW = this.viewW / 2 / this.scale;
    const minY = halfH - 50;
    const maxY = this.holeH + 50 - halfH;
    this.ty = minY > maxY ? this.holeH / 2 : clamp(p.y, minY, maxY);
    const minX = halfW - 30;
    const maxX = this.holeW + 30 - halfW;
    this.tx = minX > maxX ? this.holeW / 2 : clamp(p.x, minX, maxX);
    if (snap) {
      this.x = this.tx;
      this.y = this.ty;
    }
  }

  update(dt: number): void {
    const k = 1 - Math.exp(-dt * 4.5);
    this.x = lerp(this.x, this.tx, k);
    this.y = lerp(this.y, this.ty, k);
  }

  /** Monde → écran (pixels CSS). */
  toScreen(p: Vec): Vec {
    const cy = this.topPad + (this.viewH - this.topPad - this.bottomPad) / 2;
    const k = this.scale * this.zoom;
    return { x: (p.x - this.x) * k + this.viewW / 2 + this.shake.x, y: (p.y - this.y) * k + cy + this.shake.y };
  }

  toWorld(p: Vec): Vec {
    const cy = this.topPad + (this.viewH - this.topPad - this.bottomPad) / 2;
    const k = this.scale * this.zoom;
    return { x: (p.x - this.viewW / 2 - this.shake.x) / k + this.x, y: (p.y - cy - this.shake.y) / k + this.y };
  }
}
