/**
 * L'étoile vole jusqu'au bandeau (version 1.5) : quand la balle cueille l'étoile du trou, une grosse
 * étoile dorée jaillit du green, tournoie en arc avec une traîne d'étincelles et se pose dans le bandeau,
 * qui s'allume à son arrivée. Le gain se voit, comme dans les bons jeux mobiles.
 * Les courbes sont des fonctions pures, testées dans tests/starflight.test.ts.
 */

export interface Pt {
  x: number;
  y: number;
}

/** Durée du vol (ms), nombre d'étincelles de la traîne et leur retard. */
export const STAR_MS = 820;
export const SPARKS = 4;
export const SPARK_LAG = 55;

/** Point du vol : courbe de Bézier qui monte au-dessus du départ avant de filer vers le bandeau. */
export function starArc(a: Pt, b: Pt, k: number): Pt {
  const t = Math.max(0, Math.min(1, k));
  const c = { x: a.x + (b.x - a.x) * 0.25, y: Math.min(a.y, b.y) - 80 - Math.abs(a.y - b.y) * 0.15 };
  const u = 1 - t;
  return { x: u * u * a.x + 2 * u * t * c.x + t * t * b.x, y: u * u * a.y + 2 * u * t * c.y + t * t * b.y };
}

/** Taille de l'étoile : jaillit (×1,8), puis se resserre jusqu'à la taille du bandeau (×0,9). */
export function starScale(k: number): number {
  const t = Math.max(0, Math.min(1, k));
  if (t < 0.18) return 0.4 + (t / 0.18) * 1.4;
  return 1.8 - ((t - 0.18) / 0.82) * 0.9;
}

/** Images clés : position, taille et un tour et demi sur elle-même. `size` atténue les étincelles. */
export function starFrames(a: Pt, b: Pt, size = 1, n = 16): { transform: string; opacity: number }[] {
  const out: { transform: string; opacity: number }[] = [];
  for (let i = 0; i <= n; i++) {
    const k = i / n;
    const p = starArc(a, b, k);
    const s = starScale(k) * size;
    out.push({ transform: `translate(${p.x.toFixed(1)}px, ${p.y.toFixed(1)}px) rotate(${Math.round(k * 540)}deg) scale(${s.toFixed(3)})`, opacity: size < 1 ? (1 - k) * 0.9 : 1 });
  }
  return out;
}

/** Étoiles posées dans le bandeau depuis le lancement (diagnostic des tests de bout en bout). */
export const starStats = { landed: 0 };

/** Lance le vol dans `layer` (couche posée au-dessus du jeu) ; `onLand` est appelé une fois l'étoile posée. */
export function flyStar(layer: HTMLElement, from: Pt, target: HTMLElement | null, onLand: () => void): boolean {
  if (!target || typeof Element.prototype.animate !== 'function') return false;
  const r = target.getBoundingClientRect();
  if (!r.width) return false;
  const to = { x: r.x + r.width / 2, y: r.y + r.height / 2 };
  const parts: HTMLElement[] = [];
  for (let i = 0; i <= SPARKS; i++) {
    const el = document.createElement('i');
    el.className = i === 0 ? 'star-fly' : 'star-fly spark';
    el.textContent = '★';
    el.setAttribute('aria-hidden', 'true');
    layer.append(el);
    parts.push(el);
    const anim = el.animate(starFrames(from, to, i === 0 ? 1 : 0.55 - i * 0.08), {
      duration: STAR_MS,
      delay: i * SPARK_LAG,
      easing: 'cubic-bezier(0.35, 0, 0.7, 0.4)',
      fill: 'both',
    });
    anim.onfinish = anim.oncancel = () => {
      el.remove();
      if (i === 0) {
        starStats.landed++;
        onLand();
      }
    };
  }
  return parts.length > 0;
}
