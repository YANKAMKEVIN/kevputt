import type { App } from '../../game/app';
import { starCount } from '../../save/save';
import { HOLES } from '../../course/course';
import { h } from '../dom';
import { titleArt } from '../thumbs';

export function titleScreen(app: App): { el: HTMLElement; dispose: () => void } {
  const art = h('canvas', { class: 'title-art' });
  let raf = 0;
  let alive = true;
  const t0 = performance.now();
  const loop = (): void => {
    if (!alive) return;
    titleArt(art, window.innerWidth, window.innerHeight, (performance.now() - t0) / 1000);
    raf = requestAnimationFrame(loop);
  };
  const go = (fn: () => void) => () => {
    app.audio.unlock();
    app.audio.play('click');
    fn();
  };
  const stars = starCount(app.save.records);
  const el = h(
    'div',
    { class: 'layer' },
    art,
    h(
      'div',
      { class: 'screen title' },
      h('div', { class: 'logo' }, h('h1', {}, 'KEVPUTT'), h('p', {}, 'le golf des îles suspendues')),
      h(
        'div',
        { class: 'menu' },
        h('button', { class: 'btn primary', testid: 'play-grand', onclick: go(() => app.startGrand()) }, '⛳ Grand Parcours · 18 trous'),
        h('button', { class: 'btn gold', testid: 'islands', onclick: go(() => app.showIslands()) }, 'Les îles'),
        h(
          'div',
          { class: 'row' },
          h('button', { class: 'btn', testid: 'players', onclick: go(() => app.showPlayers()) }, `Joueurs · ${app.playerCount}`),
          h('button', { class: 'btn', testid: 'carnet', onclick: go(() => app.showCarnet()) }, 'Carnet'),
        ),
        h('button', { class: 'btn ghost small', testid: 'settings', onclick: go(() => app.showSettings(() => app.showTitle())) }, 'Réglages'),
      ),
      h('div', { class: 'footnote' }, `★ ${stars}/${HOLES.length} étoiles · ${app.save.records.rounds} partie${app.save.records.rounds > 1 ? 's' : ''}`),
    ),
  );
  raf = requestAnimationFrame(loop);
  return {
    el,
    dispose: () => {
      alive = false;
      cancelAnimationFrame(raf);
    },
  };
}
