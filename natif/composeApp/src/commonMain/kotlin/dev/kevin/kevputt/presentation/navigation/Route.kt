package dev.kevin.kevputt.presentation.navigation

import dev.kevin.kevputt.domain.game.HoleCard
import dev.kevin.kevputt.domain.game.RoundConfig
import dev.kevin.kevputt.domain.game.RoundMode
import dev.kevin.kevputt.domain.game.Totals

/** Comment une partie démarre. */
sealed interface PlayLaunch {
    /** Nouvelle partie : Grand Parcours, une île ou un trou. */
    data class New(
        val mode: RoundMode,
        val holeIds: List<String>,
    ) : PlayLaunch

    /** Reprend la partie mise de côté. */
    data object Resume : PlayLaunch
}

/** Carte de fin de partie, figée pour l'écran des résultats. */
data class RoundSummary(
    val config: RoundConfig,
    val cards: List<List<HoleCard>>,
    val totals: List<Totals>,
    val ranking: List<Int>,
    val record: Boolean,
)

/** Les écrans du jeu (mêmes que le web). */
sealed interface Route {
    data object Title : Route

    data object Islands : Route

    data object Players : Route

    data object Carnet : Route

    data object Settings : Route

    data class Play(
        val launch: PlayLaunch,
    ) : Route

    data class Results(
        val summary: RoundSummary,
    ) : Route
}

/** Une entrée de la pile : un écran et son identifiant unique (durée de vie de ses ViewModels). */
data class Entry(
    val id: Long,
    val route: Route,
)
