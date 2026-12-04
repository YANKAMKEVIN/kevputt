package dev.kevin.kevputt.domain.geometry

import dev.kevin.kit.math.JsMath

/**
 * Vecteur 2D du monde (unités : pixels du jeu web, y vers le bas).
 * Toutes les opérations reproduisent l'ordre de calcul du jeu web pour donner les mêmes bits.
 */
data class Vec(
    val x: Double,
    val y: Double,
) {
    operator fun plus(o: Vec): Vec = Vec(x + o.x, y + o.y)

    operator fun minus(o: Vec): Vec = Vec(x - o.x, y - o.y)

    operator fun times(s: Double): Vec = Vec(x * s, y * s)

    infix fun dot(o: Vec): Double = x * o.x + y * o.y

    infix fun cross(o: Vec): Double = x * o.y - y * o.x

    val length: Double get() = JsMath.hypot(x, y)

    fun normalized(): Vec {
        val l = JsMath.hypot(x, y)
        return if (l > 1e-9) Vec(x / l, y / l) else ZERO
    }

    fun rotated(angle: Double): Vec {
        val c = JsMath.cos(angle)
        val s = JsMath.sin(angle)
        return Vec(x * c - y * s, x * s + y * c)
    }

    companion object {
        val ZERO = Vec(0.0, 0.0)

        fun fromAngle(
            angle: Double,
            length: Double = 1.0,
        ): Vec = Vec(JsMath.cos(angle) * length, JsMath.sin(angle) * length)
    }
}

fun dist(
    a: Vec,
    b: Vec,
): Double = JsMath.hypot(a.x - b.x, a.y - b.y)

fun lerp(
    a: Double,
    b: Double,
    t: Double,
): Double = a + (b - a) * t

fun clamp(
    x: Double,
    lo: Double,
    hi: Double,
): Double =
    if (x < lo) {
        lo
    } else if (x > hi) {
        hi
    } else {
        x
    }

/** Point le plus proche de [p] sur le segment [a, b]. */
fun closestOnSegment(
    p: Vec,
    a: Vec,
    b: Vec,
): Vec {
    val abx = b.x - a.x
    val aby = b.y - a.y
    val l2 = abx * abx + aby * aby
    if (l2 < 1e-12) return a
    val t = clamp(((p.x - a.x) * abx + (p.y - a.y) * aby) / l2, 0.0, 1.0)
    return Vec(a.x + abx * t, a.y + aby * t)
}

/** Point dans un polygone (règle pair-impair). */
fun pointInPoly(
    p: Vec,
    poly: List<Vec>,
): Boolean {
    var inside = false
    var j = poly.size - 1
    for (i in poly.indices) {
        val a = poly[i]
        val b = poly[j]
        if ((a.y > p.y) != (b.y > p.y) && p.x < ((b.x - a.x) * (p.y - a.y)) / (b.y - a.y) + a.x) inside = !inside
        j = i
    }
    return inside
}

/** Boîte englobante d'un polygone. */
data class Bounds(
    val minX: Double,
    val minY: Double,
    val maxX: Double,
    val maxY: Double,
) {
    val width: Double get() = maxX - minX
    val height: Double get() = maxY - minY
}

fun polyBounds(poly: List<Vec>): Bounds {
    var minX = Double.POSITIVE_INFINITY
    var minY = Double.POSITIVE_INFINITY
    var maxX = Double.NEGATIVE_INFINITY
    var maxY = Double.NEGATIVE_INFINITY
    for (p in poly) {
        if (p.x < minX) minX = p.x
        if (p.y < minY) minY = p.y
        if (p.x > maxX) maxX = p.x
        if (p.y > maxY) maxY = p.y
    }
    return Bounds(minX, minY, maxX, maxY)
}

/** Aire signée (positive = sens horaire en repère écran). */
fun polyArea(poly: List<Vec>): Double {
    var s = 0.0
    var j = poly.size - 1
    for (i in poly.indices) {
        s += poly[j] cross poly[i]
        j = i
    }
    return s / 2
}

/** Distance d'un point au contour d'un polygone. */
fun distToPoly(
    p: Vec,
    poly: List<Vec>,
): Double {
    var best = Double.POSITIVE_INFINITY
    var j = poly.size - 1
    for (i in poly.indices) {
        val d = dist(p, closestOnSegment(p, poly[j], poly[i]))
        if (d < best) best = d
        j = i
    }
    return best
}
