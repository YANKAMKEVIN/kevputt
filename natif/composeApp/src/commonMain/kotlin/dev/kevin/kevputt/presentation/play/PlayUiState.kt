package dev.kevin.kevputt.presentation.play

import dev.kevin.kevputt.domain.game.ScoreName

/** Bandeau d'entrée de trou. */
data class BannerUi(
    val num: Int,
    val par: Int,
    val name: String,
    val tip: String,
    /** À plusieurs : à qui de jouer. */
    val player: String?,
    val playerColor: Long,
)

enum class ToastKind { WATER, PICKED_UP }

/** Ce que propose le bouton de fin de trou. */
sealed interface NextStep {
    data class Player(
        val name: String,
    ) : NextStep

    data object Hole : NextStep

    data object Card : NextStep
}

/** Fin de trou : score, records, suite. */
data class HoleEndUi(
    /** Null : balle ramassée. */
    val score: ScoreName?,
    /** Écart au par quand il dépasse le double bogey (« +3 »). */
    val over: Int,
    val strokes: Int,
    val par: Int,
    val newBest: Boolean,
    val newStar: Boolean,
    val next: NextStep,
)

data class PlayUiState(
    val holeNum: Int = 0,
    val holeName: String = "",
    val par: Int = 0,
    val holeIndex: Int = 0,
    val holeCount: Int = 1,
    val multi: Boolean = false,
    val playerName: String = "",
    val playerColor: Long = 0xFFFFFFFFL,
    val strokes: Int = 0,
    val starOn: Boolean = false,
    val banner: BannerUi? = null,
    val toast: ToastKind? = null,
    val holeEnd: HoleEndUi? = null,
    val paused: Boolean = false,
    val overview: Boolean = false,
    /** Le joueur peut viser (balle au repos, pas de pause). */
    val canAim: Boolean = false,
)

sealed interface PlayEvent {
    data object PauseClicked : PlayEvent

    data object ResumeClicked : PlayEvent

    data object SettingsClicked : PlayEvent

    data object QuitClicked : PlayEvent

    data object OverviewToggled : PlayEvent

    data object NextClicked : PlayEvent

    /** Bouton ou geste retour du système. */
    data object BackPressed : PlayEvent

    /** Coup joué par le caddie (action d'accessibilité, parcours automatisés). */
    data object CaddieShot : PlayEvent

    /** L'appli passe en arrière-plan : pause, comme le web. */
    data object Backgrounded : PlayEvent
}
