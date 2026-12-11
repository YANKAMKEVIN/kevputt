/**
 * Parcours complet de l'appli Android de KEVPUTT sur un vrai Android (émulateur de la CI ou
 * téléphone branché en USB) : installation, démarrage, polices embarquées, pont natif, menus au
 * doigt, Grand Parcours lancé, vrai coup joué en glissant le doigt, bouton retour (pause, reprise),
 * arrière-plan, paysage, cadence d'images, retour au titre puis sortie de l'appli.
 *
 * Lancer : npm run mobile:test -- [chemin/vers/app.apk]
 * (APK de debug par défaut : il autorise l'inspection de la WebView par adb)
 */
import { back, check, front, diag, finish, homeAndBack, inForeground, launch, measureFps, MIN_FPS, rotate, screenPoint, sh, shot, sleep, tapOn, until, VERSION } from './android-kit.mjs';

const APK = process.argv[2] || 'android/app/build/outputs/apk/debug/app-debug.apk';
const screen = (page) => page.evaluate(() => document.body.dataset.screen);
const paused = (page) => page.evaluate(() => !!document.querySelector('[data-testid=pause-menu]'));
const strokes = (page) => page.evaluate(() => window.__kevputt.round()?.cards.flat().reduce((a, c) => a + c.strokes, 0) ?? 0);

let error = null;
try {
  const t0 = Date.now();
  const page = await launch(APK);
  await until(page, 'le jeu démarre', () => document.body.dataset.screen === 'title' && !!document.querySelector('[data-testid=play-grand]'), 30000);
  check(true, `appli ouverte et écran titre affiché en ${((Date.now() - t0) / 1000).toFixed(1)} s`);
  // Charge la police depuis les fichiers de l'appli (elle n'est téléchargée qu'à son premier usage).
  await page.evaluate(() => document.fonts.load('20px Fredoka').then(() => document.fonts.ready)).catch(() => {});
  check(await page.evaluate(() => document.fonts.check('20px Fredoka') && [...document.fonts].some((f) => f.family.includes('Fredoka') && f.status === 'loaded')), 'polices embarquées chargées (hors ligne)');
  check(await page.evaluate(() => window.Capacitor?.isNativePlatform() && document.documentElement.classList.contains('natif')), 'pont natif Capacitor actif');
  check((await sh('logcat -d -s Capacitor/Console:*')).includes(`KEVPUTT natif prêt v${VERSION}`), `plugin App branché (journal : « natif prêt v${VERSION} »)`);
  check(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1), 'portrait : aucun débordement horizontal');
  await shot('1-titre');

  // Menus au doigt : les îles, puis le bouton retour revient au titre.
  await tapOn(page, '[data-testid=islands]');
  await until(page, 'les îles au toucher', () => document.body.dataset.screen === 'islands');
  await shot('2-iles');
  await back();
  if (await until(page, 'retour depuis les îles : écran titre', () => document.body.dataset.screen === 'title', 8000)) check(true, 'retour depuis les îles : écran titre');
  else await diag('retour depuis les îles');

  // Grand Parcours au doigt
  await tapOn(page, '[data-testid=play-grand]');
  if (!(await until(page, 'la partie démarre au toucher', () => document.body.dataset.screen === 'play' && !!window.__kevputt.round(), 20000))) throw new Error('la partie n’a pas démarré');
  check(await page.evaluate(() => { const c = document.querySelector('[data-testid=game-canvas]'); const d = c.getContext('2d').getImageData(0, 0, c.width, c.height).data; const s = new Set(); for (let i = 0; i < d.length; i += 4 * 97) s.add(((d[i] >> 4) << 8) | ((d[i + 1] >> 4) << 4) | (d[i + 2] >> 4)); return s.size > 30; }), 'trou dessiné à l’écran');

  // Vrai coup : on glisse le doigt vers l'arrière comme un joueur (direction et force du caddie).
  await until(page, 'visée possible', () => window.__kevputt.round()?.phase === 'aim', 30000);
  let hit = false;
  for (let essai = 0; essai < 3 && !hit; essai++) {
    await sleep(1500); // fin du survol d'introduction du trou
    const s = await page.evaluate(() => window.__kevputt.botShot());
    const before = await strokes(page);
    const v = await page.evaluate(() => ({ w: innerWidth, h: innerHeight }));
    const d = 10 + (s?.power ?? 0.5) * 140;
    const a = await screenPoint(page, v.w / 2, v.h * 0.55);
    const b = await screenPoint(page, v.w / 2 - Math.cos(s?.angle ?? -Math.PI / 2) * d, v.h * 0.55 - Math.sin(s?.angle ?? -Math.PI / 2) * d);
    await sh(`input swipe ${a.x} ${a.y} ${b.x} ${b.y} 600`);
    hit = await page.waitForFunction((n) => window.__kevputt.round().cards.flat().reduce((x, c) => x + c.strokes, 0) > n, before, { timeout: 8000 }).then(() => true, () => false);
  }
  check(hit, 'glisser le doigt frappe la balle');
  await shot('3-partie');

  const fps = await measureFps(page);
  check(fps >= MIN_FPS, `cadence en partie : ${fps.toFixed(0)} images/s (minimum ${MIN_FPS} sur l'émulateur sans carte graphique)`);

  // Bouton retour du téléphone : pause, puis reprise. Si l'écran d'accueil d'Android est passé
  // devant (émulateur lent), le retour au premier plan a déjà mis la partie en pause, comme il se
  // doit : on la reprend d'abord pour vérifier que c'est bien le bouton retour qui la met en pause.
  await front();
  if (await paused(page)) {
    await page.evaluate(() => document.querySelector('[data-testid=resume]').click());
    await until(page, 'reprise avant le test du bouton retour', () => !document.querySelector('[data-testid=pause-menu]'), 8000);
  }
  await sh('input keyevent KEYCODE_BACK');
  if (await until(page, 'retour en partie : pause', () => !!document.querySelector('[data-testid=pause-menu]'), 8000)) check(true, "retour en partie : pause (l'appli ne se ferme pas)");
  else await diag('retour en partie');
  await shot('4-pause');
  await back();
  if (await until(page, 'retour en pause : reprise', () => !document.querySelector('[data-testid=pause-menu]'), 8000)) check(true, 'retour en pause : la partie reprend');

  // Arrière-plan (bouton accueil) puis retour dans l'appli
  await homeAndBack();
  await page.waitForFunction(() => !!document.querySelector('[data-testid=pause-menu]'), null, { timeout: 10000 }).catch(() => {});
  if (!check((await screen(page)) === 'play' && (await paused(page)), 'après un passage en arrière-plan : partie conservée, en pause')) await diag('après accueil');

  // Paysage (téléphone tenu à l'horizontale)
  await rotate(page, 1);
  const land = await page.evaluate(() => {
    const inside = (sel) => { const b = document.querySelector(sel)?.getBoundingClientRect(); return !!b && b.width > 0 && b.left >= -1 && b.right <= innerWidth + 1 && b.top >= -1 && b.bottom <= innerHeight + 1; };
    return { w: innerWidth, h: innerHeight, landscape: innerWidth > innerHeight, overflow: document.documentElement.scrollWidth > innerWidth + 1, canvas: inside('[data-testid=game-canvas]'), reprendre: inside('[data-testid=resume]') };
  });
  check(land.landscape && !land.overflow && land.canvas && land.reprendre, `paysage : trou et bouton « Reprendre » entiers à l'écran (${JSON.stringify(land)})`);
  await shot('5-paysage');
  await rotate(page, 0);

  // Quitter la partie depuis la pause, puis sortir de l'appli par le bouton retour
  if (!(await paused(page))) await back();
  await until(page, 'pause avant de quitter', () => !!document.querySelector('[data-testid=quit]'), 8000);
  await tapOn(page, '[data-testid=quit]');
  // Juste après le retour en portrait, l'émulateur logiciel peut avaler le toucher pendant que
  // l'écran se redessine : un second toucher, comme le ferait un joueur, avant de conclure.
  const titled = await page.waitForFunction(() => document.body.dataset.screen === 'title', null, { timeout: 8000 }).then(() => true, () => false);
  if (!titled) {
    console.log('      toucher « Quitter » sans effet (écran encore en rotation) : second toucher');
    await sleep(1500);
    if (await page.evaluate(() => !!document.querySelector('[data-testid=quit]'))) await tapOn(page, '[data-testid=quit]');
  }
  await until(page, 'retour au titre depuis la partie', () => document.body.dataset.screen === 'title', 15000);
  await sleep(800);
  await back();
  await sleep(2500);
  if (!check(!(await inForeground()), "retour depuis le titre : l'appli se ferme")) await diag('retour au titre');
} catch (e) {
  error = e;
}
await finish(error);
