/**
 * Grille de qualité mobile, vérifiée dans le vrai navigateur sur deux tailles de téléphone :
 * un seul gros bouton à l'accueil (72 à 79 % de la hauteur, au moins 240 × 52), un toucher avant
 * de jouer, premier coup guidé par une main et joué en moins de 10 s, guidage qui ne revient pas,
 * fin de trou en file avec ce qui attend le joueur en dernier, cibles d'au moins 44 px, textes à 4,5:1.
 * Usage : npm run build && node e2e/grille.mjs   (BASE_URL pour viser un autre serveur)
 */
import { chromium } from 'playwright';
import { spawn } from 'node:child_process';
import { existsSync, mkdirSync } from 'node:fs';

const OUT = 'e2e/out';
mkdirSync(OUT, { recursive: true });
const PORT = 47391;
const BASE = process.env.BASE_URL ?? `http://localhost:${PORT}/`;
let server = null;
const log = (...a) => console.log('[grille]', ...a);
const fail = (m) => {
  throw new Error(m);
};
const check = (ok, m) => (ok ? log('✓', m) : fail(m));

async function startServer() {
  if (process.env.BASE_URL) return;
  server = spawn('npx', ['vite', 'preview', '--port', String(PORT), '--strictPort'], { stdio: 'ignore' });
  for (let i = 0; i < 60; i++) {
    try {
      // Le port peut être pris par un autre jeu : on vérifie que c'est bien le nôtre qui répond.
      const res = await fetch(BASE);
      if (res.ok && /kevputt/i.test(await res.text())) return;
    } catch {
      /* attente */
    }
    await new Promise((r) => setTimeout(r, 500));
  }
  fail('serveur de prévisualisation injoignable');
}

const waitScreen = (page, name) => page.waitForFunction((n) => document.body.dataset.screen === n, name, { timeout: 30000 });
const tid = (id) => `[data-testid=${id}]`;

/** Cibles tactiles visibles de moins de 44 px. */
const smallTargets = (page) =>
  page.evaluate(() =>
    [...document.querySelectorAll('button, input, a')]
      .filter((e) => e.offsetParent && !e.disabled)
      .map((e) => ({ t: (e.getAttribute('aria-label') ?? e.textContent ?? e.tagName).trim().slice(0, 24), r: e.getBoundingClientRect() }))
      .filter((x) => x.r.width < 44 || x.r.height < 44)
      .map((x) => `${x.t} ${Math.round(x.r.width)}×${Math.round(x.r.height)}`),
  );

/** Contraste de chaque texte visible sous `root` contre son fond réel (couches alpha composées). */
const lowContrast = (page, root) =>
  page.evaluate((sel) => {
    const parse = (c) => {
      const m = c.match(/[\d.]+/g)?.map(Number) ?? [0, 0, 0, 0];
      return { r: m[0], g: m[1], b: m[2], a: m[3] ?? 1 };
    };
    const over = (top, under) => ({ r: top.r * top.a + under.r * (1 - top.a), g: top.g * top.a + under.g * (1 - top.a), b: top.b * top.a + under.b * (1 - top.a), a: 1 });
    const lum = ({ r, g, b }) => {
      const f = (v) => ((v /= 255) <= 0.03928 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4);
      return 0.2126 * f(r) + 0.7152 * f(g) + 0.0722 * f(b);
    };
    const bgOf = (el) => {
      const layers = [];
      for (let e = el; e; e = e.parentElement) {
        const c = parse(getComputedStyle(e).backgroundColor);
        if (c.a > 0) layers.push(c);
        if (c.a >= 1) break;
      }
      // Sous les couches translucides : le sable du ciel, fond du document.
      let bg = { r: 247, g: 197, b: 140, a: 1 };
      for (const l of layers.reverse()) bg = over(l, bg);
      return bg;
    };
    const bad = [];
    for (const el of document.querySelector(sel).querySelectorAll('*')) {
      const own = [...el.childNodes].some((n) => n.nodeType === 3 && n.textContent.trim());
      // Le logo (très grand, contour sombre, posé sur le décor peint) n'est pas un texte à lire.
      if (!own || !el.offsetParent || el.closest('[disabled], .logo h1')) continue;
      const bg = bgOf(el);
      const fg = over(parse(getComputedStyle(el).color), bg);
      const [a, b] = [lum(fg), lum(bg)].sort((x, y) => y - x);
      const ratio = (a + 0.05) / (b + 0.05);
      if (ratio < 4.5) bad.push(`« ${el.textContent.trim().slice(0, 24)} » ${ratio.toFixed(2)}`);
    }
    return bad;
  }, root);

async function drag(page, from, angle, power) {
  const d = 10 + power * 140;
  await page.mouse.move(from.x, from.y);
  await page.mouse.down();
  await page.mouse.move(from.x - (Math.cos(angle) * d) / 2, from.y - (Math.sin(angle) * d) / 2, { steps: 3 });
  await page.mouse.move(from.x - Math.cos(angle) * d, from.y - Math.sin(angle) * d, { steps: 4 });
  await page.mouse.up();
}

async function run(browser, width, height) {
  const tag = `${width}×${height}`;
  const ctx = await browser.newContext({ viewport: { width, height }, deviceScaleFactor: 2, hasTouch: true });
  const page = await ctx.newPage();
  const errors = [];
  page.on('pageerror', (e) => errors.push(e.message));
  await page.goto(BASE);
  await waitScreen(page, 'title');
  const t0 = Date.now();

  // Accueil : un seul gros bouton d'action, à la bonne hauteur.
  const main = page.locator(tid('principal'));
  await main.waitFor();
  await page.waitForTimeout(700);
  const r = await main.boundingBox();
  const pos = ((r.y + r.height / 2) / height) * 100;
  check(r.width >= 240 && r.height >= 52, `${tag} bouton principal ${Math.round(r.width)} × ${Math.round(r.height)}`);
  check(pos >= 72 && pos <= 79, `${tag} bouton principal à ${pos.toFixed(1)} % de la hauteur`);
  check((await page.locator('.title .btn.primary').count()) === 1, `${tag} un seul bouton de couleur d'action à l'accueil`);
  check((await main.textContent()).includes('Trou 1'), `${tag} le bouton annonce « Trou 1 »`);
  const small = await smallTargets(page);
  check(small.length === 0, `${tag} accueil : cibles ≥ 44 px ${small.join(', ')}`);
  const lc = await lowContrast(page, '.title');
  check(lc.length === 0, `${tag} accueil : contrastes ≥ 4,5:1 ${lc.join(', ')}`);

  // Un toucher, et on joue : la main montre le geste, le reste s'assombrit.
  await main.click();
  await waitScreen(page, 'play');
  await page.waitForSelector(`${tid('coach')}.on`, { timeout: 5000 });
  const hand = await page.locator(tid('main-guide')).boundingBox();
  const ball = await page.evaluate(() => {
    const k = window.__kevputt;
    return k.app.play.scene.cam.toScreen(k.round().ball.pos);
  });
  check(Math.abs(hand.x + hand.width / 2 - ball.x) < 80 && hand.y + hand.height > ball.y - 10, `${tag} la main part de la balle`);
  check((await page.evaluate(() => getComputedStyle(document.querySelector('.coach')).pointerEvents)) === 'none', `${tag} le guidage ne bloque aucun toucher`);
  if (width === 412) await page.screenshot({ path: `${OUT}/00_premier_coup_guide.png` });

  // Premier geste : on tire à travers la main, comme un joueur.
  const s = await page.evaluate(() => window.__kevputt.botShot());
  await drag(page, { x: hand.x + hand.width / 2, y: hand.y + 12 }, s.angle, s.power);
  await page.waitForFunction(() => window.__kevputt.round().cards[0][0].strokes === 1, null, { timeout: 5000 }).catch(() => fail(`${tag} le premier glissé n'a pas frappé la balle`));
  const first = Date.now() - t0;
  check(first < 10000, `${tag} premier geste en ${(first / 1000).toFixed(1)} s (1 écran avant de jouer)`);
  check((await page.locator(`${tid('coach')}.on`).count()) === 0, `${tag} la main disparaît après le premier coup`);
  check(await page.evaluate(() => window.__kevputt.app.save.tutorialSeen), `${tag} guidage mémorisé dans la sauvegarde`);

  // Fin du trou : file d'éléments, bouton à 72–79 %, ce qui attend le joueur en dernier.
  await page.evaluate(() => window.__kevputt.setSpeed(4));
  for (let k = 0; k < 12; k++) {
    await page.waitForFunction(() => window.__kevputt.round().phase !== 'rolling', null, { timeout: 60000 });
    if ((await page.evaluate(() => window.__kevputt.round().phase)) !== 'aim') break;
    await page.waitForTimeout(650);
    const q = await page.evaluate(() => window.__kevputt.botShot());
    if (q) await drag(page, { x: width / 2, y: height * 0.55 }, q.angle, q.power);
    await page.waitForTimeout(300);
  }
  await page.waitForSelector(tid('hole-end'), { timeout: 15000 });
  const delays = await page.evaluate(() => [...document.querySelectorAll('[data-testid=hole-end] .file > .in')].map((e) => ({ id: e.dataset.testid ?? '', d: parseFloat(getComputedStyle(e).animationDelay) })));
  check(delays.length >= 3 && delays.every((x, i) => Math.abs(x.d - i * 0.3) < 0.01), `${tag} fin de trou : ${delays.length} éléments en file, un toutes les 300 ms`);
  check(delays[delays.length - 1].id === 'suite', `${tag} ce qui attend le joueur arrive en dernier`);
  check((await page.locator(tid('exploit')).textContent()).includes('par 2'), `${tag} la phrase nomme la performance`);
  await page.waitForTimeout(delays.length * 300 + 500);
  const nb = await page.locator(tid('next')).boundingBox();
  const npos = ((nb.y + nb.height / 2) / height) * 100;
  check(nb.width >= 240 && nb.height >= 52 && npos >= 72 && npos <= 79, `${tag} « Trou suivant » ${Math.round(nb.width)} × ${Math.round(nb.height)} à ${npos.toFixed(1)} %`);
  const lc2 = await lowContrast(page, tid('hole-end'));
  check(lc2.length === 0, `${tag} fin de trou : contrastes ≥ 4,5:1 ${lc2.join(', ')}`);
  if (width === 412) await page.screenshot({ path: `${OUT}/00_fin_de_trou_file.png` });
  // Tampon du coup : le nom du golf claque sur le trou puis se pose au-dessus de la carte, sans la couvrir.
  const st = await page.locator(tid('stamp')).boundingBox();
  const cardBox = await page.locator(`${tid('hole-end')} .card`).boundingBox();
  const stWord = (await page.locator(`${tid('stamp')} .stamp-word`).textContent()) ?? '';
  check(!!st && /^(TROU EN UN|ALBATROS|AIGLE|BIRDIE|PAR|BOGEY|DOUBLE BOGEY|\+\d+)$/.test(stWord), `${tag} tampon du coup « ${stWord} »`);
  check(!!st && st.x >= 0 && st.x + st.width <= width && st.y >= 0 && st.y + st.height <= cardBox.y + 4, `${tag} le tampon tient dans l'écran, au-dessus de la carte`);

  // Le guidage ne revient pas, ni au trou suivant ni après rechargement.
  await page.locator(tid('next')).click();
  await page.waitForFunction(() => window.__kevputt.round().holeIndex === 1 && window.__kevputt.round().phase === 'aim');
  check((await page.locator(tid('stamp')).count()) === 0, `${tag} le tampon s'en va au trou suivant`);
  await page.waitForTimeout(1500);
  check((await page.locator(`${tid('coach')}.on`).count()) === 0, `${tag} pas de main au trou 2`);
  await page.reload();
  await waitScreen(page, 'title');
  check((await page.locator(tid('principal')).textContent()).includes('Trou 2'), `${tag} après rechargement, le bouton reprend au trou 2`);
  await page.locator(tid('principal')).click();
  await waitScreen(page, 'play');
  await page.waitForTimeout(1800);
  check((await page.locator(`${tid('coach')}.on`).count()) === 0, `${tag} pas de main en reprenant`);
  await page.locator(tid('pause')).click();
  await page.waitForSelector(tid('pause-menu'));
  await page.locator(tid('quit')).click();
  await waitScreen(page, 'title');

  // Écrans secondaires : cibles et contrastes.
  for (const [btn, screen] of [['islands', 'islands'], ['carnet', 'carnet'], ['settings', 'settings'], ['players', 'players']]) {
    await page.locator(tid(btn)).click();
    await waitScreen(page, screen);
    await page.waitForTimeout(450);
    const sm = await smallTargets(page);
    check(sm.length === 0, `${tag} ${screen} : cibles ≥ 44 px ${sm.join(', ')}`);
    const low = await lowContrast(page, '.screen');
    check(low.length === 0, `${tag} ${screen} : contrastes ≥ 4,5:1 ${low.join(', ')}`);
    await page.locator('.topbar .btn.icon').click();
    await waitScreen(page, 'title');
  }
  if (errors.length) fail(`${tag} erreurs : ${errors.join(' | ')}`);
  await ctx.close();
}

async function main() {
  await startServer();
  const browser = await chromium.launch(existsSync('/opt/pw-browsers/chromium') && !process.env.CI ? { executablePath: '/opt/pw-browsers/chromium' } : {});
  try {
    await run(browser, 412, 915);
    await run(browser, 360, 640);
  } finally {
    await browser.close();
  }
  log('OK — grille tenue');
}

main()
  .catch((e) => {
    console.error('[grille] ÉCHEC', e.message);
    process.exitCode = 1;
  })
  .finally(() => server?.kill());
