package dev.kevin.kevputt.domain.game

/** Médaille d'un record de trou. */
enum class Medal { OR, ARGENT, BRONZE }

/** Écart au par d'un nombre de coups sur un trou, façon mini-golf. */
enum class ScoreName {
    HOLE_IN_ONE,
    ALBATROSS,
    EAGLE,
    BIRDIE,
    PAR,
    BOGEY,
    DOUBLE_BOGEY,
    OVER,
}

object Scoring {
    fun scoreName(
        strokes: Int,
        par: Int,
    ): ScoreName {
        if (strokes == 1) return ScoreName.HOLE_IN_ONE
        val d = strokes - par
        return when {
            d <= -3 -> ScoreName.ALBATROSS
            d == -2 -> ScoreName.EAGLE
            d == -1 -> ScoreName.BIRDIE
            d == 0 -> ScoreName.PAR
            d == 1 -> ScoreName.BOGEY
            d == 2 -> ScoreName.DOUBLE_BOGEY
            else -> ScoreName.OVER
        }
    }

    /** Libellé du jeu web (« Trou en un ! », « Birdie ! », « +3 »…). */
    fun scoreLabel(
        strokes: Int,
        par: Int,
    ): String =
        when (scoreName(strokes, par)) {
            ScoreName.HOLE_IN_ONE -> "Trou en un !"
            ScoreName.ALBATROSS -> "Albatros !"
            ScoreName.EAGLE -> "Aigle !"
            ScoreName.BIRDIE -> "Birdie !"
            ScoreName.PAR -> "Par"
            ScoreName.BOGEY -> "Bogey"
            ScoreName.DOUBLE_BOGEY -> "Double bogey"
            ScoreName.OVER -> "+${strokes - par}"
        }

    /** Nombre maximal de coups avant que la balle soit ramassée. */
    fun maxStrokes(par: Int): Int = par + 4

    fun medalFor(
        best: Int?,
        par: Int,
    ): Medal? =
        when {
            best == null -> null
            best < par -> Medal.OR
            best == par -> Medal.ARGENT
            else -> Medal.BRONZE
        }

    fun formatToPar(diff: Int): String =
        when {
            diff == 0 -> "Par"
            diff > 0 -> "+$diff"
            else -> "$diff"
        }
}
