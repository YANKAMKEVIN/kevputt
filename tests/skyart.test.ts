import { existsSync, statSync } from 'node:fs';
import { describe, expect, it } from 'vitest';
import { WORLDS } from '../src/course/course';
import { coverRect, SKY_WORLDS, skyUrl } from '../src/render/skyart';

describe('ciels peints', () => {
  it('couvre tout l’écran sans déformer, centré', () => {
    const paysage = coverRect(1600, 900, 915, 412);
    expect(paysage.w).toBeGreaterThanOrEqual(915);
    expect(paysage.h).toBeGreaterThanOrEqual(412);
    expect(paysage.w / paysage.h).toBeCloseTo(1600 / 900, 5);
    expect(paysage.x + paysage.w / 2).toBeCloseTo(915 / 2, 5);
    const portrait = coverRect(1600, 900, 412, 915);
    expect(portrait.h).toBeCloseTo(915, 5);
    expect(portrait.w).toBeGreaterThan(412);
    expect(portrait.y).toBeCloseTo(0, 5);
  });

  it('a un ciel pour chaque île, léger pour le téléphone', () => {
    expect([...SKY_WORLDS].sort()).toEqual(WORLDS.map((w) => w.id).sort());
    for (const w of SKY_WORLDS) {
      const file = `public/${skyUrl('', w)}`;
      expect(existsSync(file), file).toBe(true);
      expect(statSync(file).size).toBeLessThan(400_000);
    }
  });
});
