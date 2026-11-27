import { Audio } from '../audio/audio';
import { WORLDS } from '../course/course';
import type { WorldId } from '../course/types';
import { browserStorage, SaveStore, type KV, type SaveData } from '../save/save';
import { clear, h } from '../ui/dom';
import { carnetScreen } from '../ui/screens/carnet';
import { islandsScreen } from '../ui/screens/islands';
import { playersScreen } from '../ui/screens/players';
import { resultsScreen } from '../ui/screens/results';
import { settingsScreen } from '../ui/screens/settings';
import { titleScreen } from '../ui/screens/title';
import { PlayScreen } from './play';
import { allHoleIds, PLAYER_COLORS, type RoundConfig, type RoundMode, type RoundState } from './round';

export type ScreenName = 'title' | 'islands' | 'players' | 'settings' | 'carnet' | 'play' | 'results';

/** Chef d'orchestre : sauvegarde, son, navigation entre écrans. */
export class App {
  readonly store: SaveStore;
  save: SaveData;
  readonly audio = new Audio();
  readonly loadSource: string;
  play: PlayScreen | null = null;
  private current: { dispose?: () => void } | null = null;
  /** Joueurs de la prochaine partie (1 par défaut). */
  playerCount = 1;

  constructor(
    readonly root: HTMLElement,
    kv: KV = browserStorage(),
  ) {
    this.store = new SaveStore(kv);
    const res = this.store.load();
    this.save = res.data;
    this.loadSource = res.source;
    this.applyAudio();
    const unlock = (): void => this.audio.unlock();
    window.addEventListener('pointerdown', unlock, { passive: true });
    window.addEventListener('keydown', unlock);
  }

  persist(): void {
    this.store.save(this.save);
  }

  applyAudio(): void {
    const s = this.save.settings;
    this.audio.volumes = { master: s.master, music: s.music, sfx: s.sfx };
    this.audio.applyVolumes();
  }

  private show(name: ScreenName, el: HTMLElement, dispose?: () => void): void {
    this.current?.dispose?.();
    this.play = null;
    clear(this.root);
    this.root.append(el);
    document.body.dataset.screen = name;
    this.current = { dispose };
  }

  showTitle(): void {
    this.audio.music(null);
    document.body.style.background = '#f7c58c';
    const s = titleScreen(this);
    this.show('title', s.el, s.dispose);
  }

  showIslands(): void {
    this.show('islands', islandsScreen(this));
  }

  showPlayers(): void {
    this.show('players', playersScreen(this));
  }

  showCarnet(): void {
    this.show('carnet', carnetScreen(this));
  }

  /** Réglages : en plein écran, ou par-dessus la partie (pause). */
  showSettings(back: () => void, overlay = false): void {
    const el = settingsScreen(this, () => {
      if (overlay) wrap.remove();
      else back();
    });
    const wrap = h('div', { class: 'overlay', style: 'display:block;padding:0;background:rgba(247,197,140,0.96)' }, el);
    if (overlay) this.root.append(wrap);
    else this.show('settings', el);
  }

  players(): RoundConfig['players'] {
    return Array.from({ length: this.playerCount }, (_, i) => ({ name: this.save.names[i] ?? `Joueur ${i + 1}`, color: PLAYER_COLORS[i]! }));
  }

  startRound(mode: RoundMode, holeIds: string[]): void {
    const play = new PlayScreen(this, { mode, holeIds, players: this.players() });
    this.show('play', play.root, () => play.dispose());
    this.play = play;
    play.mount();
  }

  startGrand(): void {
    this.startRound('grand', allHoleIds());
  }

  startIsland(id: WorldId): void {
    this.startRound('ile', WORLDS.find((w) => w.id === id)!.holes.map((x) => x.id));
  }

  startHole(holeId: string): void {
    this.startRound('trou', [holeId]);
  }

  showResults(st: RoundState): void {
    this.audio.music(null);
    this.show('results', resultsScreen(this, st));
  }
}
