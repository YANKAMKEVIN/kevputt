import { readFileSync } from 'node:fs';
import { describe, expect, it } from 'vitest';
import { buildFixtures, serialize } from '../natif/outils/fixtures';

/**
 * La version native (Kotlin) se teste contre natif/spec/*.json.
 * Si la physique, les parcours, le caddie, la partie ou la sauvegarde web changent, ce test échoue
 * tant que les fixtures n'ont pas été régénérées (npm run natif:fixtures) : la CI native suit alors.
 */
describe('fixtures de conformité de la version native', () => {
  const built = buildFixtures();
  for (const [name, data] of Object.entries(built)) {
    it(`natif/spec/${name}.json est à jour`, () => {
      const onDisk = readFileSync(new URL(`../natif/spec/${name}.json`, import.meta.url), 'utf8');
      expect(onDisk === serialize(data)).toBe(true);
    });
  }
});
