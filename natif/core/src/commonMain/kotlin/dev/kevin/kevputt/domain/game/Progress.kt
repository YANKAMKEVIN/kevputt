package dev.kevin.kevputt.domain.game

import dev.kevin.kevputt.domain.course.Course
import dev.kevin.kevputt.domain.course.WorldId
import dev.kevin.kevputt.domain.model.Records

data class HoleOutcome(
    val newBest: Boolean = false,
    val newStar: Boolean = false,
    val holeInOne: Boolean = false,
)

/** Inscriptions au carnet de l'appareil, mêmes règles que le jeu web. */
object Progress {
    /** Inscrit le résultat d'un joueur sur un trou. */
    fun recordHole(
        rec: Records,
        holeId: String,
        card: HoleCard,
    ): Pair<Records, HoleOutcome> {
        Course.hole(holeId)
        var r = rec.copy(shots = rec.shots + card.strokes)
        if (!card.done) return r to HoleOutcome()
        var newBest = false
        var newStar = false
        var holeInOne = false
        val prev = r.best[holeId]
        if (!card.pickedUp && (prev == null || card.strokes < prev)) {
            r = r.copy(best = r.best + (holeId to card.strokes))
            newBest = true
        }
        if (card.pickedUp && r.best[holeId] == null) r = r.copy(best = r.best + (holeId to card.strokes))
        if (card.star && holeId !in r.stars) {
            r = r.copy(stars = r.stars + holeId)
            newStar = true
        }
        if (card.strokes == 1 && !card.pickedUp) {
            r = r.copy(holesInOne = r.holesInOne + 1)
            holeInOne = true
        }
        return r to HoleOutcome(newBest, newStar, holeInOne)
    }

    /** Clé de record de parcours : « grand », id d'île, ou rien pour un trou isolé. */
    fun roundKey(config: RoundConfig): String? =
        when (config.mode) {
            RoundMode.GRAND -> "grand"
            RoundMode.ILE -> Course.hole(config.holeIds[0]).world.code
            RoundMode.TROU -> null
        }

    /** Fin de partie : compte la partie et met à jour la meilleure carte. Vrai si record. */
    fun recordRound(
        rec: Records,
        round: Round,
    ): Pair<Records, Boolean> {
        var r = rec.copy(rounds = rec.rounds + 1)
        val key = roundKey(round.config) ?: return r to false
        val best = round.totals().minOf { it.strokes }
        val prev = r.bestRound[key]
        if (prev == null || best < prev) {
            r = r.copy(bestRound = r.bestRound + (key to best))
            return r to true
        }
        return r to false
    }

    /** Une île est terminée quand chacun de ses trous a un meilleur score. */
    fun worldDone(
        rec: Records,
        id: WorldId,
    ): Boolean = Course.world(id).holes.all { rec.best[it.id] != null }

    fun worldUnlocked(
        rec: Records,
        id: WorldId,
    ): Boolean {
        val i = Course.worlds.indexOfFirst { it.id == id }
        return i <= 0 || worldDone(rec, Course.worlds[i - 1].id)
    }
}
