import type { App } from '../../game/app';
import { holeById } from '../../course/course';
import { recordRound } from '../../game/progress';
import { ranking, totals, type RoundState } from '../../game/round';
import { mainAction, nextHole } from '../../game/guide';
import { roundLine, roundNext, roundTitle } from '../../game/praise';
import { frTypo, h } from '../dom';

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
          return h('td', {}, h('span', { class: `sc ${c.strokes < x.par ? 'under' : c.strokes > x.par ? 'over' : ''}` }, String(c.strokes)), c.star ? '★' : '');
        }),
        h('td', {}, h('b', {}, String(t[pi]!.strokes))),
      ),
    ),
  );
  // Tant que le parcours n'est pas fini, le gros bouton mène au trou suivant ; sinon on rejoue.
  const main = mainAction(app.save.records);
  const onward = nextHole(app.save.records) !== null && st.config.mode !== 'grand';
  let i = 0;
  const line = (cls: string, kid: string | HTMLElement, testid?: string): HTMLElement => h('div', { class: `in ${cls}`, style: `--i:${i++}`, testid }, kid);
  return h(
    'div',
    { class: 'screen', style: 'background:linear-gradient(#f7c58c,#fbe7c6)', testid: 'results' },
    h(
      'div',
      { class: 'wrap' },
      h(
        'div',
        { class: `card file${app.save.settings.calm ? ' calm' : ''}`, style: 'text-align:center' },
        line('result-big', frTypo(multi ? `${winner.name} gagne !` : roundTitle(app.save.records.rounds + top.strokes)), 'final-score'),
        line('perf', roundLine(top.strokes, top.par, top.stars, holes.length), 'exploit'),
        record ? line('gain', 'Nouveau record de parcours !') : null,
        line('sc-scroll', table),
        line('suite', roundNext(app.save.records), 'suite'),
      ),
      onward
        ? h('button', { class: 'btn primary', testid: 'continue', onclick: () => app.startRound(main.mode, main.holeIds) }, `▶ ${main.label}`)
        : h('button', { class: 'btn primary', testid: 'again', onclick: () => app.startRound(st.config.mode, st.config.holeIds) }, 'Rejouer'),
      onward ? h('button', { class: 'btn', testid: 'again', onclick: () => app.startRound(st.config.mode, st.config.holeIds) }, 'Rejouer') : null,
      h('button', { class: 'btn', testid: 'menu', onclick: () => app.showTitle() }, 'Menu'),
    ),
  );
}
