import type { ScreenName } from '../game/app';

export type BackAction = 'pause' | 'resume' | 'title' | 'exit' | 'none';

const MENUS: ScreenName[] = ['islands', 'players', 'settings', 'carnet', 'results'];

/** Que fait le bouton retour du téléphone sur cet écran ? En partie : pause, puis reprise ;
 * partie finie, menus et carte de score : retour au titre ; titre : sortie de l'appli. */
export function backAction(screen: string | undefined, paused: boolean, finished: boolean): BackAction {
  if (screen === 'play') return finished ? 'title' : paused ? 'resume' : 'pause';
  if (screen === 'title') return 'exit';
  return (MENUS as string[]).includes(screen ?? '') ? 'title' : 'none';
}
