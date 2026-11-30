package dev.kevin.kevputt.presentation.play

import dev.kevin.kevputt.domain.geometry.clamp
import kotlin.math.atan2
import kotlin.math.hypot

/** Visée : angle (rad, repère écran) et puissance dans [0, 1]. */
data class AimInput(
    val angle: Double,
    val power: Double,
)

/**
 * Visée « fronde » du web : on pose le doigt n'importe où, on tire vers l'arrière, la balle part
 * à l'opposé. Distances en dp (pixels CSS du web).
 */
class AimController {
    private var startX = 0.0
    private var startY = 0.0
    private var active = false

    var aim: AimInput? = null
        private set

    var enabled = false
        set(on) {
            field = on
            if (!on) cancel()
        }

    /** Doigt posé ; faux si la visée est fermée (balle qui roule, pause…). */
    fun down(
        x: Double,
        y: Double,
    ): Boolean {
        if (!enabled || active) return false
        active = true
        startX = x
        startY = y
        return true
    }

    fun move(
        x: Double,
        y: Double,
    ) {
        if (!enabled || !active) return
        val dx = startX - x
        val dy = startY - y
        val d = hypot(dx, dy)
        aim = if (d < DEAD_ZONE) null else AimInput(atan2(dy, dx), clamp((d - DEAD_ZONE) / (FULL_PULL - DEAD_ZONE), MIN_POWER, 1.0))
    }

    /** Doigt levé : le coup à jouer, ou null (tirage trop court, visée fermée). */
    fun up(
        x: Double,
        y: Double,
    ): AimInput? {
        if (!active) return null
        move(x, y)
        val a = aim
        cancel()
        return if (enabled) a else null
    }

    fun cancel() {
        active = false
        aim = null
    }

    val isActive: Boolean get() = active

    companion object {
        /** Distance de tirage (dp) pour la pleine puissance. */
        const val FULL_PULL = 150.0
        const val DEAD_ZONE = 10.0
        private const val MIN_POWER = 0.02
    }
}
