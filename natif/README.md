# KevPutt natif

KevPutt en **Kotlin Multiplatform + Compose Multiplatform** : une seule base de code Kotlin pour Android et iOS,
rendue nativement (Skia), avec les vibrations, les sons et les gestes du système. Même modèle que KevAwalé natif.

L'appli Capacitor (`android/`, `ios/`) reste en place tant que la version native n'a pas fait ses preuves ;
les deux s'installent côte à côte (`dev.kevin.kevputt` et `dev.kevin.kevputt.natif`).

## Essayer

- **Android** : à chaque fusion dans `main`, la CI publie
  [kevputt-natif.apk](https://github.com/yankamkevin/kevputt/releases/download/natif-v1.2.0/kevputt-natif.apk)
  (release R8, signé avec la clé de Kevin si les secrets `ANDROID_KEYSTORE_BASE64` et `ANDROID_KEYSTORE_PASSWORD` existent).
- **iOS** : sans compte Apple Developer, l'appli est compilée et lancée sur simulateur en CI uniquement.
- **Bureau** (développement) : `./gradlew :composeApp:run` ouvre le jeu dans une fenêtre.

## Modules

| Module | Rôle | Plateformes |
|---|---|---|
| `kit:core` | Socle commun aux jeux : maths JavaScript bit pour bit (fdlibm), hasard reproductible (Mulberry32), sauvegarde versionnée, pile d'écrans | JVM, iOS |
| `kit:ui` | Socle commun, Compose : vibrations, sons (SoundPool, AVAudioPlayer), stockage, retour Android, glisser du bord iOS, écran allumé, plein écran | Android, iOS, bureau |
| `core` | Le jeu : domaine (18 trous, physique à 240 Hz, caddie, partie, scores, progression, cas d'usage) et données (sauvegarde, partie en cours) | JVM, iOS |
| `composeApp` | Présentation (ViewModels, caméra, visée, effets) et interface Compose (rendu papier découpé, écrans) | Android, iOS, bureau |
| `androidApp` | Coquille Android : écran de démarrage, bord à bord, signature | Android |
| `iosApp` | Coquille SwiftUI générée par XcodeGen (`project.yml`) | iOS |

Architecture propre (domain / data / presentation / ui / di), MVVM, Koin, écrans en trio
`Screen` / `Content` / `Preview`, textes et pluriels dans `composeResources/values/strings.xml`,
espacements et tailles en jetons (`ui/theme/Spacing.kt`).

## Le jeu web comme spécification

Le jeu web reste la référence. `npm run natif:fixtures` écrit dans `spec/` ce que fait le code TypeScript
(géométrie, trajectoires de la physique, coups du caddie, parties complètes, sauvegarde). Les tests de
conformité Kotlin (`core/src/jvmTest`) exigent le même résultat, au bit près : les fonctions `Math.*` du
moteur JavaScript sont reproduites (`kit:core` `JsMath`). `tests/natif-fixtures.test.ts` vérifie que
`spec/` est à jour.

`npm run natif:sons` rend le synthé WebAudio du jeu en fichiers WAV (mêmes sons, mêmes musiques d'îles).

## Rendu

- L'île de chaque trou et le fond sont pré-rendus une fois en image (comme le web) ; seuls les éléments
  animés (champignons, moulins, portails, drapeau, balle, effets) sont redessinés à chaque image.
- Ombres floues, grain de papier, dégradés : mêmes recettes que le Canvas 2D du web, via un petit pinceau
  (`ui/render/Pen.kt`) au-dessus du `Canvas` Compose.
- Réglage « Qualité d'image » : « Économe » plafonne les images pré-rendues à 1 pixel par point.

## Qualité

- `./gradlew ktlintCheck detekt` : style et analyse statique.
- `./gradlew :core:jvmTest :kit:core:jvmTest koverVerify` : domaine, conformité, couverture ≥ 90 %.
- `./gradlew :composeApp:desktopTest` : ViewModels et parcours d'interface complets (bureau).
- CI (`.github/workflows/natif.yml`) : tout ce qui précède, APK release lancé sur émulateur, parcours
  instrumenté (îles, trou joué par le caddie, pause par le retour système, carte de score, captures),
  tests Kotlin/Native et lancement sur simulateur iPhone.

## Accessibilité

- Chaque trou, médaille et étoile se lit en toutes lettres (jamais la couleur seule).
- Curseurs de volume annoncés en pourcentage, interrupteurs « activé » / « désactivé ».
- Le terrain propose l'action « Coup du caddie » : on peut jouer sans viser au doigt.
- « Animations réduites » raccourcit les survols et les bandeaux.
