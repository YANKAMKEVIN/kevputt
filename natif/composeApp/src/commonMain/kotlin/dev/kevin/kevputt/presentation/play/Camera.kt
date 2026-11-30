package dev.kevin.kevputt.presentation.play

import dev.kevin.kevputt.domain.geometry.Vec
import dev.kevin.kevputt.domain.geometry.clamp
import dev.kevin.kevputt.domain.geometry.lerp
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

/**
 * Caméra du jeu web : échelle « ajuster à la largeur » et suivi vertical en douceur, en points
 * d'écran (dp, l'équivalent des pixels CSS). La vue d'ensemble montre le trou entier.
 */
class Camera {
    var scale = 1.0
        private set

    /** Centre visé (monde). */
    var x = 0.0
        private set
    var y = 0.0
        private set
    private var tx = 0.0
    private var ty = 0.0
    private var holeW = 360.0
    private var holeH = 600.0
    var viewW = 360.0
        private set
    var viewH = 640.0
        private set

    /** Marges réservées (barre du haut, bas de l'écran). */
    var topPad = TOP_PAD
    var bottomPad = BOTTOM_PAD
    var overview = false

    fun setHole(
        w: Double,
        h: Double,
    ) {
        holeW = w
        holeH = h
    }

    fun resize(
        w: Double,
        h: Double,
    ) {
        viewW = w
        viewH = h
    }

    fun fitScale(): Double {
        val usableH = viewH - topPad - bottomPad
        val sw = viewW / (holeW + SIDE_MARGIN)
        if (overview) return min(sw, usableH / (holeH + END_MARGIN))
        // On montre le trou entier quand c'est lisible, sinon on suit la balle.
        val sh = usableH / (holeH + END_MARGIN)
        val capped = min(sw, MAX_SCALE)
        return min(capped, max(sh, capped * MIN_FIT))
    }

    /** Point à suivre ; `snap` pour se placer sans transition. */
    fun follow(
        p: Vec,
        snap: Boolean = false,
    ) {
        scale = fitScale()
        val halfH = (viewH - topPad - bottomPad) / 2 / scale
        val halfW = viewW / 2 / scale
        val minY = halfH - SLACK_Y
        val maxY = holeH + SLACK_Y - halfH
        ty = if (minY > maxY) holeH / 2 else clamp(p.y, minY, maxY)
        val minX = halfW - SLACK_X
        val maxX = holeW + SLACK_X - halfW
        tx = if (minX > maxX) holeW / 2 else clamp(p.x, minX, maxX)
        if (snap) {
            x = tx
            y = ty
        }
    }

    fun update(dt: Double) {
        val k = 1 - exp(-dt * FOLLOW_RATE)
        x = lerp(x, tx, k)
        y = lerp(y, ty, k)
    }

    /** Vrai tant que la caméra glisse vers sa cible. */
    val isMoving: Boolean get() = abs(x - tx) > SETTLED || abs(y - ty) > SETTLED

    /** Monde → écran (dp). */
    fun toScreen(p: Vec): Vec {
        val cy = topPad + (viewH - topPad - bottomPad) / 2
        return Vec((p.x - x) * scale + viewW / 2, (p.y - y) * scale + cy)
    }

    fun toWorld(p: Vec): Vec {
        val cy = topPad + (viewH - topPad - bottomPad) / 2
        return Vec((p.x - viewW / 2) / scale + x, (p.y - cy) / scale + y)
    }

    private companion object {
        const val TOP_PAD = 64.0
        const val BOTTOM_PAD = 24.0
        const val SIDE_MARGIN = 36.0
        const val END_MARGIN = 60.0
        const val MAX_SCALE = 1.5
        const val MIN_FIT = 0.85
        const val SLACK_Y = 50.0
        const val SLACK_X = 30.0
        const val FOLLOW_RATE = 4.5
        const val SETTLED = 0.05
    }
}
