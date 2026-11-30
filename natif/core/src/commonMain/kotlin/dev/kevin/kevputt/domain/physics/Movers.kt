package dev.kevin.kevputt.domain.physics

import dev.kevin.kevputt.domain.course.Slider
import dev.kevin.kevputt.domain.course.Spinner
import dev.kevin.kevputt.domain.geometry.Vec
import dev.kevin.kit.math.JsMath
import kotlin.math.PI

/** Positions des obstacles mobiles à l'instant t : partagé par la simulation et le rendu. */
object Movers {
    fun spinnerAngle(
        s: Spinner,
        t: Double,
    ): Double = s.phase + s.speed * t

    /** Segments (axe → bout de pale) d'un moulin à l'instant t. */
    fun spinnerBlades(
        s: Spinner,
        t: Double,
    ): List<Segment> {
        val base = spinnerAngle(s, t)
        return List(s.arms) { i ->
            val ang = base + (i * PI * 2) / s.arms
            Segment(s.c, s.c + Vec(s.len, 0.0).rotated(ang))
        }
    }

    fun sliderOffset(
        s: Slider,
        t: Double,
    ): Vec {
        val k = JsMath.sin((t / s.period) * PI * 2 + s.phase)
        return s.amp * k
    }

    fun sliderVelocity(
        s: Slider,
        t: Double,
    ): Vec {
        val w = (PI * 2) / s.period
        return s.amp * (JsMath.cos(t * w + s.phase) * w)
    }

    fun sliderPoly(
        s: Slider,
        t: Double,
    ): List<Vec> {
        val o = sliderOffset(s, t)
        return s.poly.map { it + o }
    }
}
