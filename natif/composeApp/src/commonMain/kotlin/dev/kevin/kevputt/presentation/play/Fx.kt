package dev.kevin.kevputt.presentation.play

import dev.kevin.kevputt.domain.geometry.Vec
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class ParticleKind { DOT, CONFETTI, RING, STAR, SPLASH }

/** Une particule, en unités du monde ; couleur ARGB. */
@Suppress("LongParameterList") // État brut d'une particule, comme l'objet du web.
class Particle(
    val kind: ParticleKind,
    var x: Double,
    var y: Double,
    var vx: Double,
    var vy: Double,
    val max: Double,
    val size: Double,
    val color: Long,
    var rot: Double,
    val vr: Double,
) {
    var life = 0.0
}

/** Petits effets en papier du web : éclats, confettis, anneaux, gerbes d'eau. Pool borné pour le mobile. */
class Fx(
    private val cap: Int = CAP,
    private val random: Random = Random.Default,
) {
    private val ps = ArrayList<Particle>(cap)

    val particles: List<Particle> get() = ps

    val count: Int get() = ps.size

    private fun rnd() = random.nextDouble()

    private fun add(
        kind: ParticleKind,
        at: Vec,
        vx: Double,
        vy: Double,
        max: Double,
        size: Double,
        color: Long,
    ) {
        if (ps.size >= cap) ps.removeAt(0)
        ps += Particle(kind, at.x, at.y, vx, vy, max, size, color, rnd() * ROT_RANGE, (rnd() - 0.5) * SPIN)
    }

    fun burst(
        at: Vec,
        color: Long,
        n: Int = 8,
        speed: Double = 60.0,
    ) {
        repeat(n) {
            val a = rnd() * PI * 2
            val s = speed * (0.4 + rnd() * 0.8)
            add(ParticleKind.DOT, at, cos(a) * s, sin(a) * s, 0.35 + rnd() * 0.3, 1.5 + rnd() * 1.5, color)
        }
    }

    fun ring(
        at: Vec,
        color: Long,
        size: Double = 18.0,
    ) = add(ParticleKind.RING, at, 0.0, 0.0, 0.5, size, color)

    fun confetti(
        at: Vec,
        colors: List<Long>,
        n: Int = 40,
    ) {
        for (i in 0 until n) {
            val a = -PI / 2 + (rnd() - 0.5) * 2.2
            val s = 90 + rnd() * 160
            add(ParticleKind.CONFETTI, at, cos(a) * s, sin(a) * s, 1.2 + rnd() * 0.8, 3 + rnd() * 2.5, colors[i % colors.size])
        }
    }

    fun stars(
        at: Vec,
        n: Int = 7,
    ) {
        for (i in 0 until n) {
            val a = i.toDouble() / n * PI * 2
            add(ParticleKind.STAR, at, cos(a) * STAR_SPEED, sin(a) * STAR_SPEED, 0.7, 5.0, STAR_GOLD)
        }
    }

    fun splash(at: Vec) {
        repeat(SPLASH_DROPS) {
            val a = -PI / 2 + (rnd() - 0.5) * 2.6
            val s = 40 + rnd() * 90
            add(ParticleKind.SPLASH, at, cos(a) * s, sin(a) * s, 0.6 + rnd() * 0.3, 1.5 + rnd() * 2, SPRAY)
        }
        ring(at, WHITE, 22.0)
    }

    fun update(dt: Double) {
        for (p in ps) {
            p.life += dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.rot += p.vr * dt
            if (p.kind == ParticleKind.CONFETTI || p.kind == ParticleKind.SPLASH) {
                p.vy += GRAVITY * dt
                p.vx *= 1 - 1.5 * dt
            } else {
                p.vx *= 1 - 4 * dt
                p.vy *= 1 - 4 * dt
            }
        }
        ps.removeAll { it.life >= it.max }
    }

    fun clear() = ps.clear()

    companion object {
        const val CAP = 260
        const val STAR_GOLD = 0xFFFFCF3FL
        const val SPRAY = 0xFFE9F7FFL
        const val WHITE = 0xFFFFFFFFL
        private const val ROT_RANGE = 6.0
        private const val SPIN = 10.0
        private const val STAR_SPEED = 70.0
        private const val SPLASH_DROPS = 16
        private const val GRAVITY = 260.0
    }
}
