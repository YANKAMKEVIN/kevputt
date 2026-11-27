import type { App } from '../../game/app';
import type { GuideLength, Quality } from '../../save/save';
import { h } from '../dom';

export function settingsScreen(app: App, back: () => void): HTMLElement {
  const s = app.save.settings;
  const slider = (label: string, key: 'master' | 'music' | 'sfx'): HTMLElement =>
    h(
      'div',
      { class: 'field' },
      h('label', {}, label),
      h('input', {
        type: 'range',
        min: 0,
        max: 1,
        step: 0.05,
        value: s[key],
        testid: `vol-${key}`,
        oninput: (e: Event) => {
          s[key] = Number((e.target as HTMLInputElement).value);
          app.applyAudio();
        },
        onchange: () => app.audio.play('click'),
      }),
    );
  const seg = <T extends string>(label: string, options: [T, string][], get: () => T, set: (v: T) => void): HTMLElement => {
    const row = h('div', { class: 'seg' });
    const draw = (): void => {
      row.replaceChildren(
        ...options.map(([v, l]) =>
          h(
            'button',
            {
              class: `btn${get() === v ? ' on' : ''}`,
              onclick: () => {
                set(v);
                draw();
              },
            },
            l,
          ),
        ),
      );
    };
    draw();
    return h('div', { class: 'field' }, h('label', {}, label), row);
  };
  let confirmWipe = false;
  const wipe = h(
    'button',
    {
      class: 'btn small',
      testid: 'wipe',
      onclick: () => {
        if (!confirmWipe) {
          confirmWipe = true;
          wipe.textContent = 'Toucher encore pour tout effacer';
          return;
        }
        app.store.wipe();
        app.save = app.store.load().data;
        back();
      },
    },
    'Effacer la progression',
  );
  const close = (): void => {
    app.persist();
    back();
  };
  return h(
    'div',
    { class: 'screen', style: 'background:transparent', testid: 'settings-screen' },
    h('div', { class: 'topbar' }, h('button', { class: 'btn icon', 'aria-label': 'Retour', testid: 'settings-back', onclick: close }, '←'), h('h2', {}, 'Réglages')),
    h(
      'div',
      { class: 'wrap' },
      h('div', { class: 'card' }, slider('Volume général', 'master'), slider('Musique', 'music'), slider('Bruitages', 'sfx')),
      h(
        'div',
        { class: 'card' },
        seg<GuideLength>('Guide de visée', [['long', 'Long'], ['court', 'Court'], ['aucun', 'Aucun']], () => s.guide, (v) => (s.guide = v)),
        seg<Quality>('Qualité d’image', [['auto', 'Auto'], ['basse', 'Économe'], ['haute', 'Haute']], () => s.quality, (v) => (s.quality = v)),
        seg<'oui' | 'non'>('Vibrations', [['oui', 'Oui'], ['non', 'Non']], () => (s.vibration ? 'oui' : 'non'), (v) => (s.vibration = v === 'oui')),
        seg<'oui' | 'non'>('Animations réduites', [['non', 'Non'], ['oui', 'Oui']], () => (s.calm ? 'oui' : 'non'), (v) => (s.calm = v === 'oui')),
      ),
      h('div', { class: 'card', style: 'text-align:center' }, wipe),
    ),
  );
}
