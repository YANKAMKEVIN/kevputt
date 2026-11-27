import { describe, expect, it } from 'vitest';
import { checksum, decode, encode, freshSave, memoryStorage, migrate, SAVE_VERSION, SaveStore, starCount, worldDone, worldUnlocked, type KV } from '../src/save/save';
import { recordHole } from '../src/game/progress';

describe('sauvegarde', () => {
  it('aller-retour', () => {
    const d = freshSave(1000);
    d.records.best['verger-1'] = 2;
    d.records.stars['verger-1'] = true;
    d.settings.guide = 'court';
    const back = decode(encode(d));
    expect(back.records.best['verger-1']).toBe(2);
    expect(back.settings.guide).toBe('court');
    expect(back.version).toBe(SAVE_VERSION);
  });

  it('détecte une sauvegarde abîmée et restaure la copie de secours', () => {
    const kv = memoryStorage();
    const st = new SaveStore(kv);
    const d = freshSave();
    d.records.rounds = 3;
    st.save(d);
    d.records.rounds = 4;
    st.save(d);
    kv.setItem('kevputt.save', kv.getItem('kevputt.save')!.replace('"rounds\\":4', '"rounds\\":9'));
    const r = st.load();
    expect(r.source).toBe('secours');
    expect(r.data.records.rounds).toBe(3);
  });

  it('repart à neuf si tout est illisible', () => {
    const kv = memoryStorage();
    kv.setItem('kevputt.save', '{{{');
    kv.setItem('kevputt.save.bak', 'pas du json');
    const r = new SaveStore(kv).load();
    expect(r.source).toBe('neuve');
  });

  it('migre une sauvegarde v1', () => {
    const v1 = { version: 1, createdAt: 5, records: { best: { 'verger-1': 3 }, stars: {}, bestRound: {}, rounds: 1, holesInOne: 0 }, settings: { master: 0.5, music: 0.2, sfx: 0.3, guide: false }, names: ['A'] };
    const d = migrate(v1);
    expect(d.version).toBe(2);
    expect(d.settings.guide).toBe('aucun');
    expect(d.records.shots).toBe(0);
    expect(d.records.best['verger-1']).toBe(3);
    expect(d.names).toHaveLength(4);
  });

  it('refuse une version future, nettoie les valeurs absurdes', () => {
    expect(() => migrate({ version: 99 })).toThrow();
    const d = migrate({ version: 2, records: { best: { 'verger-1': -4, inconnu: 2, 'dunes-6': 3 }, stars: { 'dunes-6': true, x: true } }, settings: { master: 7, quality: 'ultra' } });
    expect(d.records.best).toEqual({ 'dunes-6': 3 });
    expect(d.records.stars).toEqual({ 'dunes-6': true });
    expect(d.settings.master).toBe(0.8);
    expect(d.settings.quality).toBe('auto');
  });

  it('survit à un stockage plein', () => {
    const kv: KV = { getItem: () => null, setItem: () => { throw new Error('quota'); }, removeItem: () => undefined };
    expect(() => new SaveStore(kv).save(freshSave())).not.toThrow();
  });

  it('somme de contrôle sensible', () => {
    expect(checksum('abc')).not.toBe(checksum('abd'));
  });
});

describe('progression', () => {
  it('records, étoiles, trous en un et déblocage des îles', () => {
    const d = freshSave();
    expect(worldUnlocked(d.records, 'verger')).toBe(true);
    expect(worldUnlocked(d.records, 'dunes')).toBe(false);
    const ids = ['verger-1', 'verger-2', 'verger-3', 'verger-4', 'verger-5'];
    for (const id of ids) recordHole(d.records, id, { strokes: 3, star: id === 'verger-2', pickedUp: false, done: true });
    expect(worldDone(d.records, 'verger')).toBe(true);
    expect(worldUnlocked(d.records, 'dunes')).toBe(true);
    expect(starCount(d.records)).toBe(1);
    const o = recordHole(d.records, 'verger-1', { strokes: 1, star: false, pickedUp: false, done: true });
    expect(o).toEqual({ newBest: true, newStar: false, holeInOne: true });
    expect(recordHole(d.records, 'verger-1', { strokes: 4, star: false, pickedUp: false, done: true }).newBest).toBe(false);
    expect(d.records.best['verger-1']).toBe(1);
    expect(d.records.holesInOne).toBe(1);
  });
});
