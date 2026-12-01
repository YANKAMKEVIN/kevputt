import { readFileSync } from 'node:fs';
import { describe, expect, it } from 'vitest';
import { PLAYER_COLORS } from '../src/game/round';
import { type Deficiency, contrast, deltaE, hex, simulate } from './support/vision';

const css = readFileSync(new URL('../src/ui/styles.css', import.meta.url), 'utf8');
const token = (name: string) => {
  const m = css.match(new RegExp(`--${name}:\\s*(#[0-9a-fA-F]{6})`));
  if (!m) throw new Error(`jeton introuvable : ${name}`);
  return hex(m[1]!);
};
const rule = (sel: string) => {
  const m = css.match(new RegExp(`${sel.replace(/[.]/g, '\\.')} \\{[^}]*background: (#[0-9a-fA-F]{6})`));
  if (!m) throw new Error(`règle introuvable : ${sel}`);
  return hex(m[1]!);
};
const VISIONS: Deficiency[] = ['protanopie', 'deutéranopie', 'tritanopie'];

describe('palette : lisibilité', () => {
  it('les textes sur le papier tiennent 4,5:1 (brun-violet sur crème, jamais noir sur blanc)', () => {
    for (const bg of ['paper', 'paper-2'] as const) {
      for (const fg of ['ink', 'ink-soft', 'accent-ink', 'good-ink'] as const) {
        expect(contrast(token(fg), token(bg)), `${fg} sur ${bg}`).toBeGreaterThanOrEqual(4.5);
      }
    }
    expect(css).not.toMatch(/--paper:\s*#fff(fff)?\b/i);
    expect(css).not.toMatch(/--ink:\s*#000(000)?\b/i);
  });
  it('texte blanc sur la couleur d’action, encre sur le bouton sélectionné', () => {
    expect(contrast(hex('#ffffff'), token('action'))).toBeGreaterThanOrEqual(4.5);
    expect(contrast(token('paper'), token('ink'))).toBeGreaterThanOrEqual(4.5);
  });
});

describe('palette : daltonisme', () => {
  it('les trois médailles restent distinctes (ΔE ≥ 10) et ont chacune leur forme', () => {
    const medals = { or: rule('.medal.or'), argent: rule('.medal.argent'), bronze: rule('.medal.bronze') };
    const names = Object.keys(medals) as (keyof typeof medals)[];
    for (const v of VISIONS) {
      for (let i = 0; i < names.length; i++) {
        for (let j = i + 1; j < names.length; j++) {
          expect(deltaE(simulate(medals[names[i]!], v), simulate(medals[names[j]!], v)), `${names[i]} / ${names[j]} en ${v}`).toBeGreaterThanOrEqual(10);
        }
      }
    }
    expect(css).toMatch(/\.medal\.or \{[^}]*border: 2px solid/);
    expect(css).toMatch(/\.medal\.bronze \{[^}]*rotate/);
  });
  it('les balles des joueurs restent distinctes (ΔE ≥ 10)', () => {
    for (const v of VISIONS) {
      for (let i = 0; i < PLAYER_COLORS.length; i++) {
        for (let j = i + 1; j < PLAYER_COLORS.length; j++) {
          expect(deltaE(simulate(hex(PLAYER_COLORS[i]!), v), simulate(hex(PLAYER_COLORS[j]!), v)), `joueurs ${i + 1} / ${j + 1} en ${v}`).toBeGreaterThanOrEqual(10);
        }
      }
    }
  });
  it('sous le par et au-dessus : une forme en plus de la couleur', () => {
    expect(css).toMatch(/\.sc\.under \{[^}]*border-radius: 99px/);
    expect(css).toMatch(/\.sc\.over \{[^}]*border-radius: 3px/);
  });
});
