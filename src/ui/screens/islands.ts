import type { App } from '../../game/app';
import { WORLDS } from '../../course/course';
import { medalFor } from '../../game/scoring';
import { worldUnlocked } from '../../save/save';
import { h } from '../dom';
import { islandThumb } from '../thumbs';

export function islandsScreen(app: App): HTMLElement {
  const rec = app.save.records;
  const cards = WORLDS.map((w, wi) => {
    const open = worldUnlocked(rec, w.id);
    const art = h('canvas');
    requestAnimationFrame(() => islandThumb(art, w.id, Math.max(280, art.clientWidth || 340), 150));
    const stars = w.holes.filter((x) => rec.stars[x.id]).length;
    const best = rec.bestRound[w.id];
    return h(
      'div',
      { class: 'card island', testid: `island-${w.id}` },
      h('div', { class: 'island-art' }, art, open ? null : h('div', { class: 'lock' }, `🔒 Termine « ${WORLDS[wi - 1]?.name} » pour ouvrir cette île`)),
      h(
        'div',
        { class: 'island-body' },
        h('h3', {}, `${wi + 1}. ${w.name}`),
        h('div', { class: 'sub' }, `${w.subtitle} · ★ ${stars}/${w.holes.length}${best ? ` · record ${best}` : ''}`),
        h(
          'div',
          { class: 'holes' },
          ...w.holes.map((ho) => {
            const m = medalFor(rec.best[ho.id], ho.par);
            return h(
              'button',
              { class: 'btn hole-btn', disabled: !open, testid: `hole-${ho.num}`, title: ho.name, onclick: () => app.startHole(ho.id) },
              String(ho.num),
              h('small', {}, m ? h('span', { class: `medal ${m}` }) : `par ${ho.par}`, rec.stars[ho.id] ? ' ★' : ''),
            );
          }),
        ),
        h('div', { class: 'island-actions' }, h('button', { class: 'btn primary', disabled: !open, testid: `play-${w.id}`, onclick: () => app.startIsland(w.id) }, `Jouer l’île (${w.holes.length} trous)`)),
      ),
    );
  });
  return h(
    'div',
    { class: 'screen', style: 'background:linear-gradient(#f7c58c,#fbe7c6)' },
    h('div', { class: 'topbar' }, h('button', { class: 'btn icon', 'aria-label': 'Retour', testid: 'back', onclick: () => app.showTitle() }, '←'), h('h2', {}, 'Les îles')),
    h('div', { class: 'wrap islands' }, ...cards),
  );
}
