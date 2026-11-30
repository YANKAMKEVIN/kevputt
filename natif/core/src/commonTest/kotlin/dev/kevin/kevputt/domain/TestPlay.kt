package dev.kevin.kevputt.domain

import dev.kevin.kevputt.domain.bot.Caddie
import dev.kevin.kevputt.domain.game.Phase
import dev.kevin.kevputt.domain.game.Round
import dev.kevin.kevputt.domain.game.Settled
import kotlin.math.atan2

/** Joue le coup du caddie pour le joueur courant et laisse la balle s'arrêter. */
fun Round.playCaddieShot(effort: Double = 0.6): Settled {
    val plan = Caddie(compiled).plan(ballNow(), effort)
    check(shoot(plan.angle, plan.power)) { "coup refusé" }
    repeat(MAX_TICKS) {
        val r = tick(1.0 / 60)
        if (r.settled != null) return r.settled
    }
    error("la balle ne s'arrête pas")
}

/** Petit coup vers la coupe : la balle s'arrête en jeu, la partie reste au repos. */
fun Round.playShortShot(): Settled {
    val d = hole.cup - ball.pos
    check(shoot(atan2(d.y, d.x), SHORT_POWER)) { "coup refusé" }
    repeat(MAX_TICKS) {
        val r = tick(1.0 / 60)
        if (r.settled != null) return r.settled
    }
    error("la balle ne s'arrête pas")
}

/** Joue le trou en cours jusqu'à ce que le joueur courant l'ait terminé. */
fun Round.finishHoleForCurrentPlayer(effort: Double = 0.6): Settled {
    var last: Settled
    do {
        last = playCaddieShot(effort)
    } while (phase == Phase.AIM)
    return last
}

private const val MAX_TICKS = 60 * 40
private const val SHORT_POWER = 0.08
