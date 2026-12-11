import { describe, expect, it } from 'vitest';
import { carteCote, COTE_MIN, cortege, echelle, etiquette, flotte, paysage } from '../src/render/cortege';

describe('cortège d’îles en paysage', () => {
  it('ne s’affiche qu’en paysage', () => {
    expect(paysage(390, 844)).toBe(false);
    expect(paysage(1280, 760)).toBe(true);
    expect(cortege(390, 844, 0, 390, 64, 1, 2)).toEqual([]);
  });

  it('place le trou joué à gauche et les deux suivants à droite, sans toucher le green', () => {
    const p = cortege(1280, 760, 410, 870, 64, 1, 2);
    expect(p.map((x) => x.rang)).toEqual([-1, 1, 2]);
    for (const x of p) {
      const g = x.x - x.maxW / 2;
      const d = x.x + x.maxW / 2;
      expect(d <= 410 || g >= 870).toBe(true);
      expect(g).toBeGreaterThanOrEqual(0);
      expect(d).toBeLessThanOrEqual(1280);
      expect(x.y - x.maxH / 2).toBeGreaterThanOrEqual(64);
    }
  });

  it('le trou suivant est plus proche et plus net que celui d’après', () => {
    const [, un, deux] = cortege(1280, 760, 410, 870, 64, 1, 2);
    expect(un!.maxH).toBeGreaterThan(deux!.maxH);
    expect(un!.alpha).toBeGreaterThan(deux!.alpha);
  });

  it('respecte le début et la fin de la partie', () => {
    expect(cortege(1280, 760, 410, 870, 64, 0, 2).map((x) => x.rang)).toEqual([1, 2]);
    expect(cortege(1280, 760, 410, 870, 64, 1, 1).map((x) => x.rang)).toEqual([-1, 1]);
    expect(cortege(1280, 760, 410, 870, 64, 1, 0).map((x) => x.rang)).toEqual([-1]);
  });

  it('renonce à un côté trop étroit', () => {
    const etroit = COTE_MIN + 28 - 1;
    expect(cortege(1000, 700, etroit, 1000 - etroit, 64, 1, 2)).toEqual([]);
  });

  it('fait tenir une île haute dans sa place', () => {
    const [p] = cortege(1280, 760, 410, 870, 64, 0, 1);
    const s = echelle(p!, 360, 900);
    expect(360 * s).toBeLessThanOrEqual(p!.maxW + 1e-9);
    expect(900 * s).toBeLessThanOrEqual(p!.maxH + 1e-9);
  });

  it('flotte doucement, et pas du tout en mouvement réduit', () => {
    expect(Math.abs(flotte(3.2, 1, false))).toBeLessThanOrEqual(5);
    expect(flotte(3.2, 1, true)).toBe(0);
    expect(flotte(1, 1, false)).not.toBe(flotte(1, 2, false));
  });

  it('coche le trou joué', () => {
    expect(etiquette(4, -1)).toBe('Trou 4 ✓');
    expect(etiquette(5, 1)).toBe('Trou 5');
  });

  it('range la carte du trou à gauche quand il y a la place', () => {
    const c = carteCote(410, 64)!;
    expect(c.left + c.width).toBeLessThanOrEqual(410 - 28);
    expect(c.width).toBeLessThanOrEqual(360);
    expect(carteCote(200, 64)).toBeNull();
  });
});

describe('caméra en paysage', () => {
  it('sur téléphone couché, montre au moins 380 unités de green et laisse de la place sur les côtés', async () => {
    const { Camera, VUE_PAYSAGE } = await import('../src/render/camera');
    const c = new Camera();
    c.setHole(360, 600);
    c.resize(844, 390);
    const s = c.fitScale();
    expect((390 - c.topPad - c.bottomPad) / s).toBeGreaterThanOrEqual(VUE_PAYSAGE - 1e-6);
    expect((844 - 360 * s) / 2).toBeGreaterThan(240);
  });

  it('ne change rien en portrait ni sur grand écran', async () => {
    const { Camera } = await import('../src/render/camera');
    const c = new Camera();
    c.setHole(360, 600);
    c.resize(390, 844);
    expect(c.fitScale()).toBeCloseTo(Math.min(390 / 396, 1.5));
    c.resize(1280, 760);
    expect(c.fitScale()).toBeCloseTo(1.5 * 0.85);
  });
});
