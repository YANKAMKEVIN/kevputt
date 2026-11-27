# KEVPUTT — le golf des îles suspendues

Un mini-golf original en papier découpé, jouable dans le navigateur, sur téléphone comme sur ordinateur.

**18 trous sur 4 îles suspendues dans le ciel**, chacune avec ses règles :

| Île | Trous | Ce qui change |
|---|---|---|
| Le Verger suspendu | 1–5 | Pommiers, bacs à sable, ruisseau et petit pont, colline qui dévie |
| Les Dunes de cuivre | 6–9 | Dunes qui font dériver, tapis volant qui accélère, portes de grès coulissantes, oasis |
| La Baie des Lanternes | 10–14 | De nuit : méduses rebondissantes, phare tournant, portail lumineux, pontons sur l'eau, moulin |
| Le Glacier aux échos | 15–18 | Glace vive, mousse qui freine, toboggan, et le Grand Écho final (par 5) |

## Jouer

- **Toucher / souris** : pose le doigt n'importe où, tire vers l'arrière comme une fronde, relâche. Plus tu tires, plus tu frappes fort. Les pointillés montrent la trajectoire jusqu'au premier rebond.
- **Clavier** : ← → pour viser, ↑ ↓ pour doser, Espace pour frapper.
- **◎** : vue d'ensemble du trou. **Ⅱ** : pause.
- Une balle à l'eau coûte un coup et revient au point de frappe. Après par + 4 coups, la balle est ramassée.
- Chaque trou cache **une étoile** à ramasser au passage (18 en tout).

Modes : **Grand Parcours** (18 trous), **une île** (4 ou 5 trous), **un trou isolé** pour s'entraîner.
**De 1 à 4 joueurs** sur le même appareil, chacun avec sa balle de couleur.

Le **carnet** garde les records par trou (médailles or/argent/bronze), les étoiles, les trous en un et la meilleure carte de chaque parcours. Les îles s'ouvrent une à une.

## Technique

- TypeScript strict, Vite, aucun moteur de jeu : rendu Canvas 2D, son 100 % synthétisé (Web Audio).
- Code modulaire : `core` (vecteurs, hasard), `physics` (simulation à pas fixe 240 Hz, grille spatiale, revêtements rasterisés), `course` (les 18 trous décrits en données), `bot` (caddie : carte de distances + recherche de coups prudente), `game` (partie, scores, progression), `save`, `render` (île pré-rendue une fois par trou, seuls les éléments animés sont redessinés), `input`, `audio`, `ui`.
- **Sauvegarde versionnée** : enveloppe avec somme de contrôle, copie de secours restaurée automatiquement, migrations (v1 → v2), nettoyage des valeurs absurdes, repli en mémoire si le stockage est indisponible.
- **Perf mobile** : île et fond pré-rendus en image, résolution plafonnée (réglage « Économe »), effets en pool borné.
- **Tests** (`npm test`) : physique, validité des 18 trous, **chaque trou joué par le caddie** (un joueur parfait fait le par, un joueur à la main tremblante reste en moyenne sous par + 0,5), sauvegarde, et le Grand Parcours complet simulé à 2 joueurs.
- **Parcours dans le navigateur** (`npm run e2e`) : le robot joue les 18 trous à 2 joueurs en glissant le doigt, vérifie la carte de score, le rechargement, la récupération d'une sauvegarde abîmée, les îles, la pause et le mode paysage.
- **CI** GitHub Actions : types, lint, tests, build, parcours navigateur ; le site n'est publié sur GitHub Pages que si tout est vert.

```bash
npm ci
npm run dev       # jeu en local
npm run ci        # tout vérifier comme la CI
```
