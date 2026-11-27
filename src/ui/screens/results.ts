import type { App } from '../../game/app';
import { holeById } from '../../course/course';
import { recordRound } from '../../game/progress';
import { ranking, totals, type RoundState } from '../../game/round';
import { formatToPar } from '../../game/scoring';
import { h } from '../dom';

export function resultsScreen(app: App, st: RoundState): HTMLElement {
  const record = recordRound(app.save.records, st);
  app.persist();
  const t = totals(st);
  const order = ranking(st);
  const winner = st.config.players[order[0]!]!;
  const multi = st.config.players.length > 1;
  const top = t[order[0]!]!;
  const holes = st.config.holeIds.map(holeById);
  if (record || top.strokes <= top.par) app.audio.play('cheer');
  const table = h(
    'table',
    { class: 'scorecard', testid: 'scorecard' },
    h('tr', {}, h('th', {}, ''), ...holes.map((x) => h('th', {}, String(x.num))), h('th', {}, 'Total')),
    h('tr', {}, h('td', { class: 'name' }, 'Par'), ...holes.map((x) => h('td', {}, String(x.par))), h('td', {}, String(top.par))),
    ...st.config.players.map((p, pi) =>
      h(
        'tr',
        {},
        h('td', { class: 'name' }, h('span', { class: 'dot', style: `background:${p.color};width:9px;height:9px;margin-right:4px` }), p.name),
        ...holes.map((x, i) => {
          const c = st.cards[pi]![i]!;
          return h('td', { class: c.strokes < x.par ? 'under' : c.strokes > x.par ? 'over' : '' }, `${c.strokes}${c.star ? '★' : ''}`);
        }),
        h('td', {}, h('b', {}, String(t[pi]!.strokes))),
      ),
    ),
  );
  return h(
    'div',
    { class: 'screen', style: 'background:linear-gradient(#f7c58c,#fbe7c6)', testid: 'results' },
    h(
      'div',
      { class: 'wrap' },
      h(
        'div',
        { class: 'card', style: 'text-align:center' },
        h('div', { class: 'result-big', testid: 'final-score' }, multi ? `${winner.name} gagne !` : `${top.strokes} coups`),
        h('div', { class: 'result-sub' }, `${formatToPar(top.strokes - top.par)} · par ${top.par} · ★ ${top.stars}/${holes.length}`, record ? h('div', { style: 'color:var(--accent);font-weight:800;margin-top:6px' }, 'Nouveau record de parcours !') : null),
        h('div', { class: 'sc-scroll' }, table),
      ),
      h('button', { class: 'btn primary', testid: 'again', onclick: () => app.startRound(st.config.mode, st.config.holeIds) }, 'Rejouer'),
      h('button', { class: 'btn', testid: 'menu', onclick: () => app.showTitle() }, 'Menu'),
    ),
  );
}
