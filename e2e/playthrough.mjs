/**
 * Parcours complet dans le vrai navigateur, au format téléphone :
 * le robot règle les joueurs, joue les 18 trous du Grand Parcours en glissant
 * le doigt (souris) comme un joueur, vérifie la carte de score, la sauvegarde
 * après rechargement, la récupération d'une sauvegarde abîmée, puis les îles.
 * Usage : npm run build && npm run e2e   (BASE_URL pour viser un autre serveur)
 */
import { chromium } from 'playwright';
import { spawn } from 'node:child_process';
import { existsSync, mkdirSync } from 'node:fs';

const OUT = 'e2e/out';
mkdirSync(OUT, { recursive: true });
const PORT = 4181;
const BASE = process.env.BASE_URL ?? `http://localhost:${PORT}/`;
let server = null;
const log = (...a) => console.log('[e2e]', ...a);
const fail = (m) => {
  throw new Error(m);
};

async function startServer() {
  if (process.env.BASE_URL) return;
  server = spawn('npx', ['vite', 'preview', '--port', String(PORT), '--strictPort'], { stdio: 'ignore' });
  for (let i = 0; i < 60; i++) {
    try {
      if ((await fetch(BASE)).ok) return;
    } catch {
      /* attente */
    }
    await new Promise((r) => setTimeout(r, 500));
  }
  fail('serveur de prévisualisation injoignable');
}

const errors = [];
function watch(page) {
  page.on('pageerror', (e) => errors.push(e.message));
  page.on('console', (m) => {
    if (m.type() === 'error') errors.push(m.text());
  });
}
const waitScreen = (page, name, timeout = 30000) => page.waitForFunction((n) => document.body.dataset.screen === n, name, { timeout });
const click = (page, id) => page.locator(`[data-testid=${id}]`).first().click();
const shot = async (page, name) => {
  await page.waitForTimeout(350); // fin des fondus d'entrée
  await page.screenshot({ path: `${OUT}/${name}.png` });
};
const phase = (page) => page.evaluate(() => window.__kevputt.round()?.phase ?? null);

/** Joue un coup en glissant le doigt depuis le milieu de l'écran. */
async function dragShot(page, angle, power) {
  const vp = page.viewportSize();
  const sx = vp.width / 2;
  const sy = vp.height * 0.55;
  const d = 10 + power * 140;
  const ex = sx - Math.cos(angle) * d;
  const ey = sy - Math.sin(angle) * d;
  await page.mouse.move(sx, sy);
  await page.mouse.down();
  await page.mouse.move((sx + ex) / 2, (sy + ey) / 2, { steps: 3 });
  await page.mouse.move(ex, ey, { steps: 4 });
  await page.mouse.up();
}

let maxSuspense = 0;
let suspenseShot = false;
async function playHole(page, label, snap) {
  const start = Date.now();
  for (let k = 0; k < 14; k++) {
    if (Date.now() - start > 120000) fail(`${label} : trop long`);
    // Attendre que la visée soit possible (fin du survol d'introduction).
    await page.waitForFunction(() => {
      const r = window.__kevputt.round();
      return r && (r.phase === 'holed' || r.phase === 'over' || r.phase === 'aim');
    });
    if ((await phase(page)) !== 'aim') break;
    await page.waitForTimeout(650);
    const s = await page.evaluate(() => window.__kevputt.botShot());
    if (!s) continue;
    const before = await page.evaluate(() => window.__kevputt.round().cards.flat().reduce((a, c) => a + c.strokes, 0));
    await dragShot(page, s.angle, s.power);
    await page.waitForFunction((b) => window.__kevputt.round().cards.flat().reduce((a, c) => a + c.strokes, 0) > b, before, { timeout: 5000 }).catch(() => fail(`${label} : le glissé n'a pas frappé la balle`));
    if (snap && k === 0) {
      await page.waitForTimeout(250);
      await shot(page, snap);
    }
    if (!suspenseShot) {
      // Ralenti de suspense : la caméra s'approche du trou quand la balle y arrive.
      const caught = await page.waitForFunction(() => (window.__kevputt.director()?.suspense ?? 0) > 0.3, null, { timeout: 2500, polling: 16 }).then(() => true).catch(() => false);
      if (caught) {
        suspenseShot = true;
        await page.screenshot({ path: `${OUT}/04a_suspense.png` });
      }
    }
    await page.waitForFunction(() => window.__kevputt.round().phase !== 'rolling', null, { timeout: 60000 });
    const d = await page.evaluate(() => window.__kevputt.director());
    maxSuspense = Math.max(maxSuspense, d?.maxSuspense ?? 0);
  }
  await page.waitForSelector('[data-testid=hole-end]', { timeout: 15000 });
  const score = await page.locator('[data-testid=hole-score]').textContent();
  return score;
}

async function main() {
  await startServer();
  const browser = await chromium.launch(existsSync('/opt/pw-browsers/chromium') && !process.env.CI ? { executablePath: '/opt/pw-browsers/chromium' } : {});
  const ctx = await browser.newContext({ viewport: { width: 390, height: 844 }, deviceScaleFactor: 2, hasTouch: true, isMobile: false });
  const page = await ctx.newPage();
  watch(page);
  await page.goto(BASE);
  await waitScreen(page, 'title');
  await page.waitForTimeout(600);
  await shot(page, '01_titre');

  // Réglages : guide court puis retour.
  await click(page, 'settings');
  await waitScreen(page, 'settings');
  await shot(page, '02_reglages');
  await click(page, 'settings-back');
  await waitScreen(page, 'title');

  // Deux joueurs.
  await click(page, 'players');
  await waitScreen(page, 'players');
  await click(page, 'count-2');
  await page.fill('[data-testid=name-0]', 'Kevin');
  await page.fill('[data-testid=name-1]', 'Robot');
  await shot(page, '03_joueurs');
  await click(page, 'players-ok');
  await waitScreen(page, 'title');

  // Grand Parcours : 18 trous × 2 joueurs.
  await click(page, 'play-grand');
  await waitScreen(page, 'play');
  await page.evaluate(() => window.__kevputt.setSpeed(4));
  // En portrait, pas de place sur les côtés : pas de cortège, la carte du trou reste centrée en haut.
  const cortPortrait = await page.evaluate(() => window.__kevputt.cortege());
  if (cortPortrait.rangs.length) fail(`portrait : cortège inattendu ${JSON.stringify(cortPortrait.rangs)}`);
  const snaps = { 1: '04_trou1', 5: '05_trou5', 7: '06_trou7', 10: '07_trou10', 13: '08_trou13', 14: '09_trou14', 18: '10_trou18' };
  for (let hole = 1; hole <= 18; hole++) {
    for (let p = 0; p < 2; p++) {
      const score = await playHole(page, `trou ${hole} joueur ${p + 1}`, p === 0 ? snaps[hole] : null);
      log(`trou ${hole} joueur ${p + 1} : ${score}`);
      if (hole === 1 && p === 0) await shot(page, '04b_fin_de_trou');
      await click(page, 'next');
    }
  }
  await waitScreen(page, 'results');
  await page.waitForTimeout(1900); // la carte arrive en file, un élément toutes les 300 ms
  await shot(page, '11_carte_de_score');
  const final = await page.locator('[data-testid=final-score]').textContent();
  log('résultat :', final);
  log('suspense le plus fort :', maxSuspense.toFixed(2));
  if (maxSuspense < 0.3) fail(`pas de ralenti près du trou (suspense max ${maxSuspense.toFixed(2)})`);
  // Chaque étoile cueillie a volé jusqu'au bandeau.
  const cueillies = await page.evaluate(() => document.querySelectorAll('[data-testid=scorecard] td').length && [...document.querySelectorAll('[data-testid=scorecard] td')].filter((td) => td.textContent.includes('★')).length);
  const posees = await page.evaluate(() => window.__kevputt.starsLanded());
  log(`étoiles : ${cueillies} cueillies, ${posees} arrivées dans le bandeau`);
  if (cueillies < 1 || posees < cueillies) fail(`étoiles : ${cueillies} cueillies mais ${posees} arrivées dans le bandeau`);
  const rows = await page.locator('[data-testid=scorecard] tr').count();
  if (rows !== 4) fail(`carte de score : ${rows} lignes`);

  // La sauvegarde survit au rechargement.
  await page.reload();
  await waitScreen(page, 'title');
  const best = await page.evaluate(() => Object.keys(window.__kevputt.app.save.records.best).length);
  if (best !== 18) fail(`records après rechargement : ${best}`);
  await click(page, 'carnet');
  await waitScreen(page, 'carnet');
  await shot(page, '12_carnet');
  await click(page, 'back');

  // Sauvegarde principale abîmée : la copie de secours prend le relais.
  await page.evaluate(() => localStorage.setItem('kevputt.save', '{"v":2,"sum":"x","data":"{}"}'));
  await page.reload();
  await waitScreen(page, 'title');
  const src = await page.evaluate(() => window.__kevputt.app.loadSource);
  const best2 = await page.evaluate(() => Object.keys(window.__kevputt.app.save.records.best).length);
  if (src !== 'secours' || best2 < 17) fail(`récupération : ${src} / ${best2}`);
  log('sauvegarde abîmée récupérée depuis la copie de secours');

  // Les îles sont toutes ouvertes ; on lance un trou isolé et on quitte par la pause.
  await click(page, 'islands');
  await waitScreen(page, 'islands');
  await page.waitForTimeout(500);
  await shot(page, '13_iles');
  await click(page, 'hole-16');
  await waitScreen(page, 'play');
  await page.waitForTimeout(1500);
  await click(page, 'overview');
  await page.waitForTimeout(800);
  await shot(page, '14_vue_ensemble');
  await click(page, 'pause');
  await page.waitForSelector('[data-testid=pause-menu]');
  await click(page, 'quit');
  await waitScreen(page, 'title');

  // Paysage (tablette / ordinateur).
  await page.setViewportSize({ width: 1280, height: 760 });
  await click(page, 'play-grand');
  await waitScreen(page, 'play');
  await page.waitForTimeout(1500);
  const fps = await page.evaluate(() => window.__kevputt.fps());
  log(`images/s en paysage : ${fps.toFixed(0)}`);
  await shot(page, '15_paysage');
  // Cortège : les trous 2 et 3 flottent à droite ; la carte du trou, rangée à gauche, ne cache plus le green.
  const cort = await page.evaluate(() => window.__kevputt.cortege());
  if (JSON.stringify(cort.rangs) !== '[1,2]') fail(`paysage : cortège attendu [1,2], obtenu ${JSON.stringify(cort.rangs)}`);
  const carte = await page.locator('[data-testid=banner]').boundingBox();
  if (carte && carte.x + carte.width > cort.ileX0 - 8) fail(`paysage : la carte du trou chevauche le green (${(carte.x + carte.width).toFixed(0)} > ${cort.ileX0.toFixed(0)})`);
  log(`cortège en paysage : îles ${cort.rangs.join(', ')} ; carte du trou ${carte ? 'à gauche du green' : 'déjà repliée'}`);

  if (errors.length) fail(`erreurs console : ${errors.join(' | ')}`);
  await browser.close();
  log('OK — parcours complet vert');
}

main()
  .catch((e) => {
    console.error('[e2e] ÉCHEC', e.message);
    process.exitCode = 1;
  })
  .finally(() => server?.kill());
