package dev.kevin.kevputt.domain.game

import dev.kevin.kevputt.domain.course.Course
import dev.kevin.kevputt.domain.course.HoleDef
import dev.kevin.kevputt.domain.geometry.Vec
import dev.kevin.kevputt.domain.physics.BallState
import dev.kevin.kevputt.domain.physics.BallStatus
import dev.kevin.kevputt.domain.physics.CompiledHole
import dev.kevin.kevputt.domain.physics.Physics
import dev.kevin.kevputt.domain.physics.SimEvent
import dev.kevin.kevputt.domain.physics.Simulation
import dev.kevin.kit.math.JsMath
import kotlin.math.max

enum class RoundMode(
    val code: String,
) {
    GRAND("grand"),
    ILE("ile"),
    TROU("trou"),
    ;

    companion object {
        fun fromCode(code: String?): RoundMode? = entries.firstOrNull { it.code == code }
    }
}

/** Un joueur : son nom et la couleur de sa balle (ARGB). */
data class PlayerSetup(
    val name: String,
    val color: Long,
)

data class RoundConfig(
    val mode: RoundMode,
    val holeIds: List<String>,
    val players: List<PlayerSetup>,
)

/** Carte d'un joueur sur un trou. */
data class HoleCard(
    val strokes: Int = 0,
    val star: Boolean = false,
    /** Balle ramassée après le nombre maximal de coups. */
    val pickedUp: Boolean = false,
    val done: Boolean = false,
)

enum class Phase { AIM, ROLLING, HOLED, OVER }

/** Fin d'un coup pendant un [Round.tick]. */
enum class Settled { STOPPED, SUNK, WATER, PICKED_UP }

class TickResult(
    val events: List<SimEvent>,
    val settled: Settled?,
)

enum class Advance { NEXT_PLAYER, NEXT_HOLE, OVER }

/** Totaux d'un joueur sur les trous terminés. */
data class Totals(
    val strokes: Int,
    val par: Int,
    val stars: Int,
)

/**
 * Une partie : trous, joueurs, cartes, balle en jeu. Même déroulé que le jeu web
 * (tour de chaque joueur, eau = +1 coup, balle ramassée à par + 4, temps du trou partagé).
 */
class Round(
    val config: RoundConfig,
) {
    var holeIndex: Int = 0
        private set
    var playerIndex: Int = 0
        private set

    /** cards[joueur][trou]. */
    private val cards: Array<Array<HoleCard>>
    var ball: BallState
        private set

    /** Position du dernier coup (retour en cas d'eau). */
    var origin: Vec
        private set
    var phase: Phase = Phase.AIM
        private set

    /** Temps du trou partagé (les moulins ne s'arrêtent pas entre joueurs). */
    var holeT: Double = 0.0
        private set

    init {
        require(config.players.size in 1..MAX_PLAYERS) { "De 1 à 4 joueurs" }
        require(config.holeIds.isNotEmpty()) { "Aucun trou" }
        config.holeIds.forEach { Course.hole(it) }
        val first = Course.hole(config.holeIds[0])
        cards = Array(config.players.size) { Array(config.holeIds.size) { HoleCard() } }
        ball = BallState.resting(first.tee)
        origin = first.tee
    }

    val hole: HoleDef get() = Course.hole(config.holeIds[holeIndex])

    val compiled: CompiledHole get() = compiledHole(hole)

    val player: PlayerSetup get() = config.players[playerIndex]

    val card: HoleCard get() = cards[playerIndex][holeIndex]

    fun card(
        player: Int,
        hole: Int,
    ): HoleCard = cards[player][hole]

    /** Copie des cartes (lecture seule pour l'interface). */
    fun cards(): List<List<HoleCard>> = cards.map { it.toList() }

    /** Balle au repos telle qu'elle partirait maintenant (temps du trou à jour). */
    fun ballNow(): BallState = ball.copy(t = holeT)

    fun shoot(
        angle: Double,
        power: Double,
    ): Boolean {
        if (phase != Phase.AIM || power < Physics.MIN_SHOT_POWER) return false
        setCard(card.copy(strokes = card.strokes + 1))
        origin = ball.pos
        ball = Simulation.strike(ball.copy(t = holeT), angle, power)
        phase = Phase.ROLLING
        return true
    }

    /** Avance la simulation de [dt] secondes (pas fixes). */
    fun tick(dt: Double): TickResult {
        val events = ArrayList<SimEvent>()
        val h = compiled
        val steps = max(1, JsMath.round(dt / Physics.DT).toInt())
        for (i in 0 until steps) {
            holeT += Physics.DT
            if (phase != Phase.ROLLING) continue
            ball.t = holeT - Physics.DT
            Simulation.step(h, ball, events)
            if (ball.status != BallStatus.ROLLING) return TickResult(events, settle())
        }
        return TickResult(events, null)
    }

    private fun settle(): Settled {
        val def = hole
        if (ball.starTaken) setCard(card.copy(star = true))
        if (ball.status == BallStatus.SUNK) {
            setCard(card.copy(done = true))
            phase = Phase.HOLED
            return Settled.SUNK
        }
        var out = Settled.STOPPED
        if (ball.status == BallStatus.WATER) {
            setCard(card.copy(strokes = card.strokes + 1))
            ball = BallState.resting(origin, holeT, ball.starTaken)
            out = Settled.WATER
        } else {
            ball = BallState.resting(ball.pos, holeT, ball.starTaken)
        }
        val maxStrokes = Scoring.maxStrokes(def.par)
        if (card.strokes >= maxStrokes) {
            setCard(card.copy(strokes = maxStrokes, pickedUp = true, done = true))
            phase = Phase.HOLED
            return Settled.PICKED_UP
        }
        phase = Phase.AIM
        return out
    }

    /** Joueur qui jouera après celui-ci sur le trou (ou le même si tout le monde a fini). */
    fun nextPlayerIndex(): Int {
        val n = config.players.size
        for (k in 1..n) {
            val p = (playerIndex + k) % n
            if (!cards[p][holeIndex].done) return p
        }
        return playerIndex
    }

    /** Tout le monde a fini le trou en cours. */
    val holeFinishedByAll: Boolean get() = cards.all { it[holeIndex].done }

    val isLastHole: Boolean get() = holeIndex + 1 >= config.holeIds.size

    /** Passe au joueur suivant, ou au trou suivant quand tout le monde a fini. */
    fun advance(): Advance {
        check(phase == Phase.HOLED) { "Le trou n’est pas terminé" }
        val np = config.players.size
        for (k in 1..np) {
            val p = (playerIndex + k) % np
            if (!cards[p][holeIndex].done && p != playerIndex) {
                playerIndex = p
                resetBall()
                return Advance.NEXT_PLAYER
            }
        }
        if (holeIndex + 1 >= config.holeIds.size) {
            phase = Phase.OVER
            return Advance.OVER
        }
        holeIndex++
        playerIndex = 0
        holeT = 0.0
        resetBall()
        return Advance.NEXT_HOLE
    }

    private fun resetBall() {
        val def = hole
        ball = BallState.resting(def.tee, holeT)
        origin = def.tee
        phase = Phase.AIM
    }

    private fun setCard(c: HoleCard) {
        cards[playerIndex][holeIndex] = c
    }

    fun totals(): List<Totals> =
        cards.map { row ->
            var strokes = 0
            var par = 0
            var stars = 0
            row.forEachIndexed { i, c ->
                if (!c.done) return@forEachIndexed
                strokes += c.strokes
                par += Course.hole(config.holeIds[i]).par
                if (c.star) stars++
            }
            Totals(strokes, par, stars)
        }

    /** Classement : moins de coups d'abord, puis plus d'étoiles. */
    fun ranking(): List<Int> {
        val t = totals()
        return t.indices.sortedWith(compareBy<Int> { t[it].strokes }.thenByDescending { t[it].stars })
    }

    /** Photographie de la partie au repos, pour la reprendre plus tard. */
    fun snapshot(): RoundSnapshot? {
        if (phase != Phase.AIM) return null
        return RoundSnapshot(config, holeIndex, playerIndex, cards(), ball.pos, ball.starTaken, origin, holeT)
    }

    /**
     * Photographie de la partie telle qu'elle sera après [advance], prise quand le trou vient d'être
     * terminé : la reprendre ne rejoue pas un trou déjà inscrit au carnet. Null si la partie est finie.
     */
    fun snapshotAfterHole(): RoundSnapshot? {
        check(phase == Phase.HOLED) { "Le trou n’est pas terminé" }
        val np = config.players.size
        for (k in 1..np) {
            val p = (playerIndex + k) % np
            if (!cards[p][holeIndex].done && p != playerIndex) {
                return RoundSnapshot(config, holeIndex, p, cards(), hole.tee, false, hole.tee, holeT)
            }
        }
        if (isLastHole) return null
        val next = Course.hole(config.holeIds[holeIndex + 1])
        return RoundSnapshot(config, holeIndex + 1, 0, cards(), next.tee, false, next.tee, 0.0)
    }

    companion object {
        const val MAX_PLAYERS = 4

        /** Couleurs des balles des joueurs 1 à 4. */
        val PLAYER_COLORS = listOf(0xFFFFFFFF, 0xFFFFD25A, 0xFFFF8FA3, 0xFF8FD3FF)

        /** Un trou compilé une seule fois, même lu depuis plusieurs fils (caddie, vignettes). */
        private val compiledCache: Map<String, Lazy<CompiledHole>> by lazy {
            Course.holes.associate { h -> h.id to lazy { CompiledHole(h) } }
        }

        fun compiledHole(def: HoleDef): CompiledHole = compiledCache[def.id]?.value ?: CompiledHole(def)

        /** Reprend une partie photographiée ; null si la photo ne correspond plus au parcours. */
        fun restore(s: RoundSnapshot): Round? {
            val r = runCatching { Round(s.config) }.getOrNull() ?: return null
            val nP = s.config.players.size
            val nH = s.config.holeIds.size
            if (s.holeIndex !in 0 until nH || s.playerIndex !in 0 until nP) return null
            if (s.cards.size != nP || s.cards.any { it.size != nH }) return null
            if (s.cards[s.playerIndex][s.holeIndex].done) return null
            s.cards.forEachIndexed { p, row -> row.forEachIndexed { h, c -> r.cards[p][h] = c } }
            r.holeIndex = s.holeIndex
            r.playerIndex = s.playerIndex
            r.holeT = s.holeT
            r.origin = s.origin
            r.ball = BallState.resting(s.ball, s.holeT, s.starTaken)
            r.phase = Phase.AIM
            return r
        }
    }
}

/** Partie en cours, au repos entre deux coups : de quoi la reprendre après une fermeture de l'appli. */
data class RoundSnapshot(
    val config: RoundConfig,
    val holeIndex: Int,
    val playerIndex: Int,
    val cards: List<List<HoleCard>>,
    val ball: Vec,
    val starTaken: Boolean,
    val origin: Vec,
    val holeT: Double,
)
