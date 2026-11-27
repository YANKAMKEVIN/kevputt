import type { App } from '../../game/app';
import { HOLES, TOTAL_PAR, WORLDS } from '../../course/course';
import { medalFor } from '../../game/scoring';
import { starCount } from '../../save/save';
import { h } from '../dom';

export function carnetScreen(app: App): HTMLElement {
  const r = app.save.records;
  const golds = HOLES.filter((x) => medalFor(r.best[x.id], x.par) === 'or').length;
  return h(
    'div',
    { class: 'screen', style: 'background:linear-gradient(#f7c58c,#fbe7c6)', testid: 'carnet-screen' },
    h('div', { class: 'topbar' }, h('button', { class: 'btn icon', 'aria-label': 'Retour', testid: 'back', onclick: () => app.showTitle() }, '←'), h('h2', {}, 'Carnet')),
    h(
      'div',
      { class: 'wrap' },
      h(
        'div',
        { class: 'card stat-grid' },
        h('div', {}, h('b', {}, `${starCount(r)}`), h('span', {}, `étoiles / ${HOLES.length}`)),
        h('div', {}, h('b', {}, `${r.holesInOne}`), h('span', {}, 'trous en un')),
        h('div', {}, h('b', {}, r.bestRound.grand ? String(r.bestRound.grand) : '—'), h('span', {}, `Grand Parcours (par ${TOTAL_PAR})`)),
        h('div', {}, h('b', {}, `${golds}`), h('span', {}, 'médailles d’or')),
        h('div', {}, h('b', {}, `${r.rounds}`), h('span', {}, 'parties')),
        h('div', {}, h('b', {}, `${r.shots}`), h('span', {}, 'coups joués')),
      ),
      ...WORLDS.map((w) =>
        h(
          'div',
          { class: 'card' },
          h('h3', { style: 'margin-bottom:8px' }, w.name),
          h(
            'table',
            { class: 'scorecard' },
            h('tr', {}, h('th', {}, 'Trou'), h('th', {}, 'Par'), h('th', {}, 'Record'), h('th', {}, '★')),
            ...w.holes.map((x) => {
              const b = r.best[x.id];
              const m = medalFor(b, x.par);
              return h(
                'tr',
                {},
                h('td', { class: 'name' }, `${x.num}. ${x.name}`),
                h('td', {}, String(x.par)),
                h('td', {}, m ? h('span', { class: `medal ${m}` }) : '', b ? ` ${b}` : '—'),
                h('td', {}, r.stars[x.id] ? '★' : '·'),
              );
            }),
          ),
        ),
      ),
    ),
  );
}
