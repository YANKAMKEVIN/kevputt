package dev.kevin.kevputt.domain.physics

/** Réglages physiques partagés avec le jeu web (unités : pixels du monde, secondes). */
object Physics {
    const val BALL_R = 6.0
    const val CUP_R = 10.0
    const val MAX_SHOT_SPEED = 860.0
    const val MIN_SHOT_POWER = 0.04
    const val DT = 1.0 / 240

    /** Durée max d'un coup avant arrêt forcé (sécurité). */
    const val MAX_SHOT_TIME = 24.0

    /** Vitesse au-delà de laquelle la balle saute par-dessus le trou. */
    const val CUP_CAPTURE_SPEED = 240.0
    const val STOP_SPEED = 5.0
    const val STAR_R = 15.0

    const val WALL_RESTITUTION = 0.74
    const val WALL_TANGENT_KEEP = 0.96
    const val BUMPER_KICK = 1.25
    const val BUMPER_MAX = 720.0

    /** En dessous de cette accélération de pente, la balle peut s'arrêter. */
    const val SLOPE_STATIC = 110.0
}

/** Frottement d'un revêtement : décélération constante [mu] et frottement visqueux [drag]. */
data class SurfaceParams(
    val mu: Double,
    val drag: Double,
) {
    companion object {
        val GRASS = SurfaceParams(130.0, 0.55)
        val SAND = SurfaceParams(620.0, 2.6)
        val ICE = SurfaceParams(18.0, 0.08)
        val MOSS = SurfaceParams(260.0, 1.4)
        val DECK = SurfaceParams(115.0, 0.5)
    }
}
