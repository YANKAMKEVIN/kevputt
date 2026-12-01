import type { App } from '../../game/app';
import { starCount } from '../../save/save';
import { HOLES } from '../../course/course';
import { mainAction } from '../../game/guide';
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
  const main = mainAction(app.save.records);
  const el = h(
    'div',
    { class: 'layer' },
    art,
    h(
      'div',
      { class: 'screen title' },
      h('div', { class: 'logo' }, h('h1', {}, 'KEVPUTT'), h('p', {}, 'le golf des îles suspendues')),
      h('button', { class: 'btn icon title-gear', 'aria-label': 'Réglages', testid: 'settings', onclick: go(() => app.showSettings(() => app.showTitle())) }, '⚙'),
      h(
        'div',
        { class: 'title-main' },
        h(
          'button',
          { class: 'btn primary hero', testid: 'principal', onclick: go(() => app.startRound(main.mode, main.holeIds)) },
          h('span', { class: 'hero-label' }, `▶ ${main.label}`),
          h('small', {}, main.sub),
        ),
      ),
      h(
        'div',
        { class: 'title-more' },
        h('button', { class: 'btn compact', testid: 'play-grand', 'aria-label': 'Grand Parcours, 18 trous', onclick: go(() => app.startGrand()) }, '18 trous'),
        h('button', { class: 'btn compact', testid: 'islands', onclick: go(() => app.showIslands()) }, 'Îles'),
        h('button', { class: 'btn compact', testid: 'players', 'aria-label': `Joueurs : ${app.playerCount}`, onclick: go(() => app.showPlayers()) }, `Joueurs · ${app.playerCount}`),
        h('button', { class: 'btn compact', testid: 'carnet', onclick: go(() => app.showCarnet()) }, 'Carnet'),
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
