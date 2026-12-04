package dev.kevin.kevputt.presentation.results

import androidx.lifecycle.ViewModel
import dev.kevin.kevputt.domain.course.Course
import dev.kevin.kevputt.domain.course.HoleDef
import dev.kevin.kevputt.domain.game.HoleCard
import dev.kevin.kevputt.domain.game.PlayerSetup
import dev.kevin.kevputt.domain.game.Scoring
import dev.kevin.kevputt.presentation.feedback.GameFeedback
import dev.kevin.kevputt.presentation.navigation.AppNavigator
import dev.kevin.kevputt.presentation.navigation.PlayLaunch
import dev.kevin.kevputt.presentation.navigation.RoundSummary
import dev.kevin.kevputt.presentation.navigation.Route

data class ScoreRow(
    val player: PlayerSetup,
    val cards: List<HoleCard>,
    val total: Int,
)

data class ResultsUiState(
    /** Plusieurs joueurs : le gagnant est annoncé ; seul : son total. */
    val winner: String?,
    val strokes: Int,
    val toPar: String,
    val par: Int,
    val stars: Int,
    val holes: List<HoleDef>,
    val rows: List<ScoreRow>,
    val record: Boolean,
)

sealed interface ResultsEvent {
    data object AgainClicked : ResultsEvent

    data object MenuClicked : ResultsEvent
}

/** Carte de score de fin de partie (le carnet a déjà été mis à jour par la partie). */
class ResultsViewModel(
    private val summary: RoundSummary,
    private val navigator: AppNavigator,
    feedback: GameFeedback,
) : ViewModel() {
    val state: ResultsUiState = toUiState()

    init {
        feedback.music(null)
        val top = summary.totals[summary.ranking.first()]
        if (summary.record || top.strokes <= top.par) feedback.cheer()
    }

    fun onEvent(event: ResultsEvent) {
        when (event) {
            // Rejouer avec les joueurs du moment, comme le web (app.startRound).
            ResultsEvent.AgainClicked -> navigator.replace(Route.Play(PlayLaunch.New(summary.config.mode, summary.config.holeIds)))
            ResultsEvent.MenuClicked -> navigator.home()
        }
    }

    private fun toUiState(): ResultsUiState {
        val first = summary.ranking.first()
        val top = summary.totals[first]
        val players = summary.config.players
        return ResultsUiState(
            winner = if (players.size > 1) players[first].name else null,
            strokes = top.strokes,
            toPar = Scoring.formatToPar(top.strokes - top.par),
            par = top.par,
            stars = top.stars,
            holes = summary.config.holeIds.map(Course::hole),
            rows = players.mapIndexed { i, p -> ScoreRow(p, summary.cards[i], summary.totals[i].strokes) },
            record = summary.record,
        )
    }
}
