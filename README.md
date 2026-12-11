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

À l'accueil, **un seul gros bouton** reprend le parcours là où tu en es (« Trou 1 », puis « Trou 2 »…). Le tout premier coup est guidé : la balle et le trou restent éclairés, une main montre le geste, puis elle ne revient plus. Chaque fin de trou nomme la performance et annonce ce qui t'attend (île à ouvrir, étoile à cueillir).

- **Toucher / souris** : pose le doigt n'importe où, tire vers l'arrière comme une fronde, relâche. Plus tu tires, plus tu frappes fort. Les pointillés montrent la trajectoire jusqu'au premier rebond.
- **Clavier** : ← → pour viser, ↑ ↓ pour doser, Espace pour frapper.
- **◎** : vue d'ensemble du trou. **Ⅱ** : pause.
- Une balle à l'eau coûte un coup et revient au point de frappe. Après par + 4 coups, la balle est ramassée.
- Chaque trou cache **une étoile** à ramasser au passage (18 en tout).

Modes : **Grand Parcours** (18 trous), **une île** (4 ou 5 trous), **un trou isolé** pour s'entraîner.
**De 1 à 4 joueurs** sur le même appareil, chacun avec sa balle de couleur.

Le **carnet** garde les records par trou (médailles or/argent/bronze), les étoiles, les trous en un et la meilleure carte de chaque parcours. Les îles s'ouvrent une à une.

## Le putt qui claque (v1.4)

- **Traîne** : quand la balle file, un ruban de papier blanc la suit, fin à la queue et large près de la balle. Il s'efface dès qu'elle ralentit.
- **« Va-t-elle rentrer ? »** : quand la balle roule vers le trou, assez lentement pour y tomber, le temps ralentit (jusqu'à 45 %) et la caméra s'approche (+35 %) en glissant vers le drapeau. Une balle qui file droit à pleine vitesse ou qui part ailleurs ne déclenche rien.
- **Balle rentrée** : coup de zoom, secousse, double anneau autour du trou et vibration, plus forts pour un trou en un que pour un birdie, et pour un birdie que pour un par. Les champignons secouent un peu l'écran.
- **Typographie** : espace fine insécable avant « ! ? : ; ». Le « ! » de « Du premier coup ! » ne part plus seul à la ligne.
- **Mouvement réduit** : ni ralenti, ni zoom, ni secousse.

Le code : `src/render/director.ts` (module pur), appliqué par `src/game/play.ts` (temps réel, indépendant du ralenti) et `src/render/camera.ts` (zoom et secousse). Les contrôles : `tests/director.test.ts` et `e2e/playthrough.mjs`, qui exige un vrai ralenti pendant le parcours et capture `04a_suspense.png`.

## L'étoile vole jusqu'au bandeau (v1.5)

- Quand la balle cueille l'étoile d'un trou, une grosse étoile dorée jaillit du green. Elle tournoie (un tour et demi) en arc avec une traîne d'étincelles et se pose dans le bandeau, qui ne s'allume qu'à son arrivée : rebond, halo doré, petit son et vibration.
- L'étoile du bandeau est plus grande et plus dorée une fois cueillie.
- En mouvements réduits, l'étoile s'allume directement, sans vol.

![Avant / après : l'étoile vole jusqu'au bandeau](docs/captures/etoile-avant-apres.webp)

Le code : `src/ui/starflight.ts` (courbes pures et vol). Les contrôles : `tests/starflight.test.ts` et le parcours `e2e/playthrough.mjs`, qui vérifie que chaque étoile cueillie arrive bien dans le bandeau.

## Le tampon du coup (v1.6)

- Quand la balle tombe, le nom du golf claque en gros sur le trou, comme un tampon : TROU EN UN, ALBATROS, AIGLE, BIRDIE, PAR, BOGEY… avec l'écart au par en clair (« 1 sous le par »).
- Il jaillit penché à ×2,6, s'écrase, marque une courte pause sur le trou, puis monte se poser en haut de l'écran pendant que la carte de fin de trou arrive en file. Il part au trou suivant.
- La couleur suit la performance (or pour le trou en un, avec un reflet qui passe ; corail sous le par ; vert au par ; ardoise au-dessus), et un symbole la double toujours : ★, ▲, ●, ■.
- En mouvements réduits, le tampon apparaît directement à sa place. Une balle ramassée n'a pas de tampon.

![Avant / après : le tampon du coup](docs/captures/tampon-avant-apres.webp)

Le code : `src/ui/stamp.ts` (calculs purs et pose). Les contrôles : `tests/stamp.test.ts` et `e2e/grille.mjs`, qui vérifie le mot, que le tampon tient dans l'écran au-dessus de la carte et qu'il s'en va au trou suivant.

## Les ciels peints (v1.7)

Chacun des quatre mondes (verger, dunes, baie de nuit, glacier) a maintenant son ciel peint en papier découpé, au lieu du dégradé dessiné par le code. Le milieu de chaque image reste dégagé pour l'île du trou ; les détails (îles volantes, lune, phare, méduses, aurore) sont repoussés vers les bords. Les images sont dans `public/ciel/` (WebP, 1600 px, moins de 400 Ko, vérifié par `tests/skyart.test.ts`) ; tant qu'une image n'est pas chargée, l'ancien ciel s'affiche.

![Avant / après](docs/captures/ciels-peints-avant-apres.webp)

## L'appli Android

**Installer sur le téléphone :** ouvrir https://github.com/yankamkevin/kevputt/releases/latest/download/kevputt.apk depuis le téléphone, puis ouvrir le fichier téléchargé et autoriser l'installation.

- Plein écran (barres système masquées, un glissement depuis le bord les fait revenir), écran toujours allumé, portrait comme paysage.
- Bouton retour du téléphone : pause en plein coup, puis reprise ; titre depuis les menus et la carte de score ; sortie depuis le titre. Passer à une autre appli met la partie en pause.
- Tout est embarqué (polices, sons synthétisés, décors dessinés) : l'appli marche hors ligne.
- Icône et écran de démarrage tirés d'une capture du premier trou (`mobile/source-icone.png`, `npm run mobile:icones`).

| Fichier | Rôle |
|---|---|
| `capacitor.config.json`, `android/` | projet Android (Capacitor) ; `MainActivity.java` : plein écran et touche retour |
| `src/native/` | bouton retour et mise en arrière-plan dans l'appli |
| `mobile/` | icônes, contrôle du jeu construit (rien chargé depuis Internet), clé de signature |
| `e2e/grille.mjs` | grille de qualité mobile : gros bouton à 75 % de la hauteur, premier coup guidé en moins de 10 s, cibles ≥ 44 px, contrastes ≥ 4,5:1 |
| `e2e/android.mjs` | parcours complet sur un vrai Android (émulateur de la CI ou téléphone en USB) |
| `.github/workflows/android.yml` | construit l'APK, le joue sur émulateur, le publie à chaque fusion dans `main` |

Signature : avec les secrets `ANDROID_KEYSTORE_BASE64` et `ANDROID_KEYSTORE_PASSWORD` (créés par `bash mobile/creer-cle.sh`, la même clé pour tous les jeux), chaque nouvel APK s'installe par-dessus le précédent ; sans eux, l'APK est signé avec une clé de debug jetable.

```bash
npm run mobile:sync   # construit le jeu et le copie dans le projet Android
npm run mobile:apk    # APK de sortie (Android SDK requis)
npm run mobile:test   # parcours sur un téléphone branché en USB ou un émulateur
```

## Appli iOS

Le même jeu existe en appli iPhone et iPad (Capacitor), construite et lancée sur un simulateur iPhone à chaque PR (`.github/workflows/ios.yml`, `e2e/ios.mjs`).

- **Usages d'iOS** : plein écran sans barre d'état, indicateur d'accueil discret (un premier glisser du bas ne quitte pas la partie par mégarde), interface hors de l'encoche et de la barre d'accueil (`env(safe-area-inset-*)`), pas de rebond de la page. Le **glisser depuis le bord gauche** fait ce que fait le bouton retour d'Android ; l'appli ne se ferme jamais d'elle-même (règle de l'App Store). En arrière-plan, la partie se met en pause.
- **Icône et démarrage** : `npm run mobile:icones-ios` (même source que l'icône Android).
- **Version** : `npm run mobile:ios` reprend la version de `package.json` (et le numéro de build, comme le versionCode d'Android).

```bash
npm run mobile:ios      # jeu construit -> ios/ (Mac avec Xcode pour la suite)
open ios/App/App.xcodeproj
```

**Ce qu'il reste à faire de ton côté (Kevin)** : sans compte Apple Developer (99 $ par an), l'appli n'est pas signée ; elle tourne sur le simulateur mais ne s'installe ni sur un vrai iPhone, ni sur TestFlight, ni sur l'App Store. Avec le compte, il faudra créer l'identifiant `dev.kevin.kevputt` dans App Store Connect et ajouter aux secrets du dépôt le certificat de distribution et une clé d'API App Store Connect ; la CI pourra alors publier sur TestFlight.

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
