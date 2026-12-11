import '@fontsource/fredoka/500.css';
import '@fontsource/fredoka/600.css';
import '@fontsource/fredoka/700.css';
import '@fontsource/nunito/400.css';
import '@fontsource/nunito/700.css';
import '@fontsource/nunito/800.css';
import './ui/styles.css';
import { App } from './game/app';
import type { RoundState } from './game/round';
import { initNatif } from './native/natif';
import { loadSkies } from './render/skyart';
import { starStats } from './ui/starflight';
import { currentHole } from './game/round';
import type { HoleDef } from './course/types';

declare global {
  interface Window {
    __kevputt: {
      app: App;
      round: () => RoundState | null;
      botShot: () => { angle: number; power: number } | null;
      setSpeed: (k: number) => void;
      fps: () => number;
      director: () => { suspense: number; maxSuspense: number; zoom: number; trail: number; punch: number } | null;
      starsLanded: () => number;
      hole: () => HoleDef | null;
      cortege: () => { rangs: number[]; ileX0: number; ileX1: number };
    };
  }
}

loadSkies(import.meta.env.BASE_URL);
const app = new App(document.getElementById('app')!);
app.showTitle();

// Accroche pour les tests automatisés (lecture seule + caddie).
window.__kevputt = {
  app,
  round: () => app.play?.state ?? null,
  botShot: () => app.play?.botShot() ?? null,
  setSpeed: (k) => {
    if (app.play) app.play.speed = k;
  },
  fps: () => app.play?.fps ?? 0,
  director: () => app.play?.director() ?? null,
  starsLanded: () => starStats.landed,
  hole: () => (app.play ? currentHole(app.play.state) : null),
  cortege: () => app.play?.cortege() ?? { rangs: [], ileX0: 0, ileX1: 0 },
};
initNatif(app);
