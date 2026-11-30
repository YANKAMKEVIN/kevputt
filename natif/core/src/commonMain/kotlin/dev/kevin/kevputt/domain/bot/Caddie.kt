package dev.kevin.kevputt.domain.bot

import dev.kevin.kevputt.domain.physics.BallState
import dev.kevin.kevputt.domain.physics.BallStatus
import dev.kevin.kevputt.domain.physics.CompiledHole
import dev.kevin.kevputt.domain.physics.Physics
import dev.kevin.kevputt.domain.physics.ShotResult
import dev.kevin.kevputt.domain.physics.Simulation
import dev.kevin.kit.math.JsMath
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min

/** Un coup : angle (rad) et puissance dans [0, 1]. */
data class Shot(
    val angle: Double,
    val power: Double,
)

/** Coup candidat avec sa note (plus bas = meilleur) et son résultat simulé. */
class Plan(
    val angle: Double,
    val power: Double,
    val score: Double,
    val result: ShotResult,
) {
    val shot: Shot get() = Shot(angle, power)
}

/**
 * Le caddie : cherche le meilleur coup par échantillonnage grossier puis affinage.
 * Déterministe : même trou + même état = même coup (identique au jeu web).
 */
class Caddie(
    val hole: CompiledHole,
) {
    val field: FlowField = FlowField.build(hole)

    fun distance(b: BallState): Double = field.distance(b.pos)

    private fun eval(
        start: BallState,
        angle: Double,
        power: Double,
    ): Plan {
        val result = Simulation.simulateShot(hole, start, angle, power)
        return Plan(angle, power, rate(field, start, result), result)
    }

    fun plan(
        start: BallState,
        effort: Double = 1.0,
    ): Plan {
        val nA = JsMath.round(120 * effort).toInt()
        val all = ArrayList<Plan>(nA * POWERS.size)
        for (i in 0 until nA) {
            val a = (i.toDouble() / nA) * PI * 2
            for (p in POWERS) all.add(eval(start, a, p))
        }
        val sorted = all.sortedWith(compareBy { it.score })
        // Affinage autour des meilleurs candidats.
        val seeds = sorted.take(8)
        val refined = ArrayList<Plan>(seeds)
        val da = (PI * 2) / nA
        for (s in seeds) {
            for (k in -3..3) {
                for (m in -2..2) {
                    if (k == 0 && m == 0) continue
                    refined.add(eval(start, s.angle + (k * da) / 3.5, max(Physics.MIN_SHOT_POWER, min(1.0, s.power + m * 0.025))))
                }
            }
        }
        val ranked = refined.sortedWith(compareBy { it.score })
        // Prudence : on préfère un coup qui reste bon si la main tremble un peu.
        var best = ranked[0]
        var bestRobust = Double.POSITIVE_INFINITY
        for (c in ranked.take(14)) {
            val r = robustness(start, c)
            if (r < bestRobust) {
                bestRobust = r
                best = c
            }
        }
        return best
    }

    /** Note moyenne du coup et de quatre variantes légèrement ratées. */
    private fun robustness(
        start: BallState,
        c: Plan,
    ): Double {
        val da = 1.4 * (PI / 180)
        val variants = listOf(da to 1.0, -da to 1.0, 0.0 to 1.05, 0.0 to 0.95)
        var sum = min(c.score, 400.0)
        for ((a, k) in variants) sum += min(eval(start, c.angle + a, min(1.0, c.power * k)).score, 400.0)
        return sum / (variants.size + 1)
    }

    companion object {
        private val POWERS = doubleArrayOf(0.1, 0.16, 0.22, 0.3, 0.38, 0.47, 0.57, 0.68, 0.8, 0.92, 1.0)

        /** Note d'un résultat de coup : plus bas = meilleur. */
        fun rate(
            f: FlowField,
            start: BallState,
            r: ShotResult,
        ): Double {
            val fb = r.final
            if (fb.status == BallStatus.SUNK) return -10000 + fb.shotT
            if (fb.status == BallStatus.WATER) return f.distance(start.pos) + 300
            var s = f.distance(fb.pos)
            // Une balle qui ne s'arrête jamais (pente) est un mauvais pari.
            if (fb.shotT > 20) s += 200
            return s
        }
    }
}
