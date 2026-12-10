import { describe, expect, it } from 'vitest';
import { HOLD_MS, SLAM_MS, STAMP_WAIT_S, stampCalm, stampFor, stampFrames, stampRest, stampStart } from '../src/ui/stamp';

describe('tampon du coup', () => {
  it('nomme le coup avec le mot du golf, en capitales', () => {
    expect(stampFor(1, 3)).toMatchObject({ word: 'TROU EN UN', tone: 'ace', mark: '★', sub: 'en 1 coup sur un par 3' });
    expect(stampFor(2, 3)).toMatchObject({ word: 'BIRDIE', tone: 'under', sub: '1 sous le par' });
    expect(stampFor(2, 4)).toMatchObject({ word: 'AIGLE', tone: 'under', sub: '2 sous le par' });
    expect(stampFor(2, 5)?.word).toBe('ALBATROS');
    expect(stampFor(3, 3)).toMatchObject({ word: 'PAR', tone: 'par', mark: '●', sub: 'pile le par' });
    expect(stampFor(4, 3)).toMatchObject({ word: 'BOGEY', tone: 'over', mark: '■', sub: '1 au-dessus du par' });
    expect(stampFor(5, 3)?.word).toBe('DOUBLE BOGEY');
  });

  it('ne fête rien quand la balle est ramassée', () => {
    expect(stampFor(7, 3, true)).toBeNull();
    expect(stampFor(0, 3)).toBeNull();
  });

  it('chaque tonalité a son symbole : la couleur ne porte jamais seule le sens', () => {
    const marks = new Set([stampFor(1, 3), stampFor(2, 3), stampFor(3, 3), stampFor(4, 3)].map((s) => s!.mark));
    expect(marks.size).toBe(4);
  });

  it('apparaît sur le trou mais reste dans l’écran', () => {
    expect(stampStart({ x: 200, y: 400 }, 390, 844)).toEqual({ x: 200, y: 354 });
    const edge = stampStart({ x: 5, y: 10 }, 390, 844);
    expect(edge.x).toBeGreaterThanOrEqual(128);
    expect(edge.y).toBeGreaterThanOrEqual(120);
    const low = stampStart({ x: 385, y: 900 }, 390, 844);
    expect(low.x).toBeLessThanOrEqual(390 - 128);
    expect(low.y).toBeLessThanOrEqual(844 - 58);
  });

  it('se pose centré, au-dessus de la carte de fin de trou', () => {
    const p = stampRest(390, 844);
    expect(p.x).toBe(195);
    expect(p.y / 844).toBeGreaterThan(0.15);
    expect(p.y / 844).toBeLessThan(0.25);
    expect(stampRest(800, 360).y).toBe(96);
  });

  it('claque (×2,6 → ×0,92 → ×1), marque une pause, puis monte', () => {
    const f = stampFrames({ x: 100, y: 500 }, { x: 195, y: 160 });
    expect(f[0]!.opacity).toBe(0);
    expect(f[0]!.transform).toContain('scale(2.6)');
    expect(f[1]!.transform).toContain('scale(0.92)');
    expect(f[3]!.transform).toContain('translate(100.0px, 500.0px)');
    expect(f[f.length - 1]!.transform).toContain('translate(195.0px, 160.0px)');
    expect(f[f.length - 1]!.offset).toBe(1);
    for (let i = 1; i < f.length; i++) expect(f[i]!.offset).toBeGreaterThan(f[i - 1]!.offset);
  });

  it('la carte de fin attend la fin du claquement, pas plus d’une seconde', () => {
    expect(STAMP_WAIT_S).toBeCloseTo((SLAM_MS + HOLD_MS) / 1000);
    expect(STAMP_WAIT_S).toBeLessThan(1);
  });

  it('mouvement réduit : apparaît directement à sa place', () => {
    const f = stampCalm({ x: 195, y: 160 });
    expect(f[0]!.transform).toBe(f[1]!.transform);
    expect(f[0]!.transform).not.toContain('scale(2.6)');
  });
});
