import type { App } from '../../game/app';
import { PLAYER_COLORS } from '../../game/round';
import { h } from '../dom';

export function playersScreen(app: App): HTMLElement {
  const list = h('div', { class: 'players' });
  const render = (): void => {
    list.replaceChildren(
      ...Array.from({ length: app.playerCount }, (_, i) =>
        h(
          'div',
          { class: 'player-row' },
          h('span', { class: 'dot', style: `background:${PLAYER_COLORS[i]};width:22px;height:22px` }),
          h('input', {
            type: 'text',
            maxlength: 12,
            value: app.save.names[i] ?? '',
            testid: `name-${i}`,
            'aria-label': `Nom du joueur ${i + 1}`,
            oninput: (e: Event) => {
              app.save.names[i] = (e.target as HTMLInputElement).value.slice(0, 12) || `Joueur ${i + 1}`;
            },
          }),
        ),
      ),
    );
  };
  const counts = h(
    'div',
    { class: 'seg' },
    ...[1, 2, 3, 4].map((n) =>
      h(
        'button',
        {
          class: `btn${app.playerCount === n ? ' on' : ''}`,
          testid: `count-${n}`,
          onclick: (e: Event) => {
            app.playerCount = n;
            counts.querySelectorAll('.btn').forEach((b) => b.classList.remove('on'));
            (e.currentTarget as HTMLElement).classList.add('on');
            render();
          },
        },
        String(n),
      ),
    ),
  );
  render();
  const done = (): void => {
    app.persist();
    app.showTitle();
  };
  return h(
    'div',
    { class: 'screen', style: 'background:linear-gradient(#f7c58c,#fbe7c6)' },
    h('div', { class: 'topbar' }, h('button', { class: 'btn icon', 'aria-label': 'Retour', onclick: done }, '←'), h('h2', {}, 'Joueurs')),
    h(
      'div',
      { class: 'wrap' },
      h(
        'div',
        { class: 'card' },
        h('div', { class: 'field' }, h('label', {}, 'Combien de joueurs ?'), counts),
        h('p', { style: 'margin:0 0 12px;color:var(--ink-soft);font-size:14px' }, 'Chacun joue le trou à son tour sur le même téléphone. Chaque balle a sa couleur.'),
        list,
      ),
      h('button', { class: 'btn primary', testid: 'players-ok', onclick: done }, 'C’est parti'),
    ),
  );
}
