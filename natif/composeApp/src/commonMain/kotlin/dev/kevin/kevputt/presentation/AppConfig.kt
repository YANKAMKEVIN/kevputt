package dev.kevin.kevputt.presentation

/** Réglages de lancement (parcours automatisés). */
data class AppConfig(
    /**
     * Mode des parcours automatisés : temps de jeu accéléré, bandeaux brefs, et la boucle d'images
     * s'arrête quand rien ne bouge (l'interface devient « au repos » pour les tests).
     */
    val fast: Boolean = false,
    val version: String = "",
) {
    /** Accélération du temps de jeu (le web a la même accroche, `setSpeed`). */
    val speed: Double get() = if (fast) FAST_SPEED else 1.0

    private companion object {
        const val FAST_SPEED = 4.0
    }
}
